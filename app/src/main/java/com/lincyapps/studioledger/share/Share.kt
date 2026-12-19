package com.lincyapps.studioledger.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.core.content.FileProvider
import com.lincyapps.studioledger.data.AppData
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import java.io.File
import java.io.FileOutputStream

object Share {

    /** Digits only, with 91 prefixed to 10-digit Indian numbers. Empty if none. */
    fun waNumber(phone: String?): String {
        val d = phone.orEmpty().filter { it.isDigit() }
        return when {
            d.length == 10 -> "91$d"
            d.length == 11 && d.startsWith("0") -> "91" + d.drop(1)
            else -> d
        }
    }

    private fun uri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, context.packageName + ".files", file)

    /** Share a PDF. If [whatsapp] is true, targets WhatsApp (or WhatsApp Business), falling back to the chooser. */
    fun sharePdf(context: Context, file: File, whatsapp: Boolean = false, caption: String? = null) {
        val u = uri(context, file)
        val base = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, u)
            if (caption != null) putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (whatsapp) {
            for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
                try {
                    context.startActivity(Intent(base).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return
                } catch (_: ActivityNotFoundException) { }
            }
            Toast.makeText(context, "WhatsApp is not installed — choose another app", Toast.LENGTH_SHORT).show()
        }
        context.startActivity(Intent.createChooser(base, "Share ${file.nameWithoutExtension}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Open WhatsApp chat with prefilled text (wa.me). */
    fun whatsappText(context: Context, phone: String?, text: String) {
        val n = waNumber(phone)
        val url = "https://wa.me/" + n + "?text=" + Uri.encode(text)
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            shareText(context, text)
        }
    }

    fun shareText(context: Context, text: String) {
        val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
        context.startActivity(Intent.createChooser(i, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun call(context: Context, phone: String) {
        if (phone.isBlank()) return
        try { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.filter { it.isDigit() || it == '+' })).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: ActivityNotFoundException) { }
    }

    fun maps(context: Context, query: String) {
        if (query.isBlank()) return
        try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(query))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: ActivityNotFoundException) { Toast.makeText(context, "No maps app found", Toast.LENGTH_SHORT).show() }
    }

    /** Print an existing PDF file on A4. */
    fun printPdf(context: Context, file: File, jobName: String) {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(old: PrintAttributes?, new: PrintAttributes?, cancel: CancellationSignal?, cb: LayoutResultCallback, extras: Bundle?) {
                if (cancel?.isCanceled == true) { cb.onLayoutCancelled(); return }
                cb.onLayoutFinished(PrintDocumentInfo.Builder(file.name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(1).build(), true)
            }
            override fun onWrite(pages: Array<out PageRange>?, dest: ParcelFileDescriptor, cancel: CancellationSignal?, cb: WriteResultCallback) {
                try {
                    file.inputStream().use { input -> FileOutputStream(dest.fileDescriptor).use { input.copyTo(it) } }
                    cb.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) { cb.onWriteFailed(e.message) }
            }
        }
        pm.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
    }
}

/** Plain-text WhatsApp messages (original wording). */
object WhatsAppText {
    fun bill(data: AppData, bill: Bill): String {
        val c = data.clients.firstOrNull { it.id == bill.clientId }
        val t = BillCalculator.compute(bill, data.profile.stateCode)
        val kind = if (bill.type == BillType.QUOTATION) "quotation" else "invoice"
        val biz = data.profile.name.ifBlank { "us" }
        val sb = StringBuilder()
        sb.append("Hi ").append(c?.name?.split(" ")?.firstOrNull().orEmpty().ifBlank { "there" }).append(",\n")
        sb.append("Here is your ").append(kind)
        bill.number?.let { sb.append(" ").append(it) }
        sb.append(" from ").append(biz).append(".\n\n")
        bill.lines.forEachIndexed { i, l ->
            val lt = t.lines[i]
            sb.append("• ").append(l.description)
            if (l.qty > 1) sb.append(" × ").append(l.qty)
            sb.append(" — ").append(Money.format(lt.net)).append("\n")
        }
        sb.append("\nTotal: ").append(Money.format(t.grandTotal))
        if (bill.type == BillType.INVOICE) {
            sb.append(" | Paid: ").append(Money.format(t.paidTotal)).append(" | Balance: ").append(Money.format(t.balance)).append("\n")
            if (t.balance <= 0) sb.append("Fully paid ✔\n")
            else {
                sb.append("Kindly clear the balance")
                bill.dueDate?.let { sb.append(" by ").append(Dates.format(it)) }
                sb.append(".")
                if (data.profile.upiId.isNotBlank()) sb.append(" UPI: ").append(data.profile.upiId)
                sb.append("\n")
            }
        } else {
            sb.append("\n")
            bill.dueDate?.let { sb.append("This quote is valid until ").append(Dates.format(it)).append(".\n") }
        }
        sb.append("\nThank you!")
        if (data.profile.name.isNotBlank()) sb.append("\n— ").append(data.profile.name)
        return sb.toString()
    }

    fun balanceReminder(data: AppData, bill: Bill): String {
        val c = data.clients.firstOrNull { it.id == bill.clientId }
        val t = BillCalculator.compute(bill, data.profile.stateCode)
        val sb = StringBuilder("Hi ").append(c?.name?.split(" ")?.firstOrNull().orEmpty().ifBlank { "there" })
        sb.append(", a gentle reminder that ").append(Money.format(t.balance)).append(" is pending")
        if (bill.title.isNotBlank()) sb.append(" for ").append(bill.title)
        bill.number?.let { sb.append(" (").append(it).append(")") }
        sb.append(".")
        if (data.profile.upiId.isNotBlank()) sb.append(" UPI: ").append(data.profile.upiId).append(".")
        sb.append(" Thank you!")
        return sb.toString()
    }
}
