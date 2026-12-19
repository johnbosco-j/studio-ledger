package com.lincyapps.studioledger.backup

import android.content.Context
import android.net.Uri
import com.lincyapps.studioledger.data.AppData
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.Repository
import com.lincyapps.studioledger.domain.BillCalculator
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Backup (zip: data.json + brand/ images), restore and CSV export.
 * All functions do blocking IO — call them from Dispatchers.IO.
 */
object BackupManager {

    private const val DATA_ENTRY = "data.json"
    private const val BRAND_DIR = "brand/"
    private const val MAX_ENTRY_BYTES = 50L * 1024 * 1024

    data class BackupResult(val clients: Int, val bills: Int, val bookings: Int, val images: Int)

    fun backupFileName(today: LocalDate = LocalDate.now()) = "StudioLedger_backup_" + today.format(DateTimeFormatter.BASIC_ISO_DATE) + ".zip"
    fun csvFileName(kind: String, today: LocalDate = LocalDate.now()) = "StudioLedger_${kind}_" + today.format(DateTimeFormatter.BASIC_ISO_DATE) + ".csv"

    /** Writes a zip backup to [uri]. */
    fun writeBackup(context: Context, repo: Repository, uri: Uri): BackupResult {
        val snapshot = repo.data.value
        val json = repo.json.encodeToString(AppData.serializer(), snapshot)
        var images = 0
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: context.contentResolver.openOutputStream(uri)
            ?: error("Couldn't open the file for writing")
        ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(DATA_ENTRY))
            zip.write(json.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            repo.brandDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") }?.forEach { f ->
                zip.putNextEntry(ZipEntry(BRAND_DIR + f.name))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                images++
            }
        }
        return BackupResult(snapshot.clients.size, snapshot.bills.size, snapshot.bookings.size, images)
    }

    /**
     * Restores from a zip made by [writeBackup] (or a bare data.json). Validates everything before
     * replacing current data. Returns the restored data. Throws with a friendly message on failure.
     */
    fun restore(context: Context, repo: Repository, uri: Uri): AppData {
        val cr = context.contentResolver
        var jsonText: String? = null
        val images = LinkedHashMap<String, ByteArray>()

        val input = BufferedInputStream(cr.openInputStream(uri) ?: error("Couldn't open the selected file"))
        input.use { ins ->
            ins.mark(4)
            val sig = ByteArray(2)
            val n = ins.read(sig)
            ins.reset()
            val isZip = n == 2 && sig[0] == 'P'.code.toByte() && sig[1] == 'K'.code.toByte()
            if (isZip) {
                ZipInputStream(ins).use { zip ->
                    var e = zip.nextEntry
                    while (e != null) {
                        if (!e.isDirectory) {
                            val name = e.name.replace('\\', '/')
                            when {
                                name == DATA_ENTRY || name.endsWith("/$DATA_ENTRY") -> jsonText = readCapped(zip).toString(Charsets.UTF_8)
                                name.startsWith(BRAND_DIR) -> {
                                    // only keep the bare file name (prevents zip path traversal)
                                    val fileName = File(name).name
                                    if (fileName.isNotBlank() && !fileName.startsWith(".")) images[fileName] = readCapped(zip)
                                }
                            }
                        }
                        zip.closeEntry()
                        e = zip.nextEntry
                    }
                }
            } else {
                jsonText = readCapped(ins).toString(Charsets.UTF_8)
            }
        }

        val text = jsonText ?: error("This file isn't a Studio Ledger backup (data.json missing)")
        val parsed = runCatching { repo.json.decodeFromString(AppData.serializer(), text) }
            .getOrElse { throw IllegalStateException("The backup file is damaged or from an unknown app") }

        // Replace brand images (the backup is the full truth: old images go too)
        val dir = repo.brandDir
        dir.listFiles()?.forEach { if (it.isFile) it.delete() }
        images.forEach { (name, bytes) -> File(dir, name).writeBytes(bytes) }

        fun fix(path: String?): String? {
            if (path.isNullOrBlank()) return null
            val f = File(dir, File(path).name)
            return if (f.exists()) f.absolutePath else null
        }
        val fixed = parsed.copy(profile = parsed.profile.copy(logoPath = fix(parsed.profile.logoPath), signaturePath = fix(parsed.profile.signaturePath)))
        repo.importJson(repo.json.encodeToString(AppData.serializer(), fixed))
        return repo.data.value
    }

    private fun readCapped(ins: java.io.InputStream): ByteArray {
        val bos = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val r = ins.read(buf)
            if (r < 0) break
            total += r
            if (total > MAX_ENTRY_BYTES) error("Backup file is too large")
            bos.write(buf, 0, r)
        }
        return bos.toByteArray()
    }

    // ---------------- CSV ----------------

    private fun csv(v: Any?): String {
        val s = v?.toString().orEmpty()
        val needs = s.any { it == ',' || it == '"' || it == '\n' || it == '\r' } || s.startsWith(" ") || s.endsWith(" ")
        // guard against spreadsheet formula injection
        val safe = if (s.isNotEmpty() && s[0] in "=+@") "'$s" else s
        return if (needs || safe != s) "\"" + safe.replace("\"", "\"\"") + "\"" else s
    }

    private fun row(vararg cells: Any?) = cells.joinToString(",") { csv(it) } + "\r\n"

    private fun rupees(paise: Long): String {
        val neg = paise < 0
        val a = Math.abs(paise)
        return (if (neg) "-" else "") + (a / 100) + "." + (a % 100).toString().padStart(2, '0')
    }

    private val isoDate = DateTimeFormatter.ISO_LOCAL_DATE
    private fun date(epochDay: Long) = LocalDate.ofEpochDay(epochDay).format(isoDate)

    /** Writes bills.csv. Returns the number of rows written. */
    fun writeBillsCsv(context: Context, data: AppData, uri: Uri, range: LongRange? = null): Int {
        val clients = data.clients.associateBy { it.id }
        val bills = data.bills.filter { range == null || it.issueDate in range }.sortedWith(compareBy<Bill>({ it.issueDate }, { it.number ?: "" }))
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: context.contentResolver.openOutputStream(uri) ?: error("Couldn't open the file for writing")
        out.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF")
            w.write(row("number", "type", "date", "client", "phone", "subtotal", "discount", "taxable", "cgst", "sgst", "igst", "grandTotal", "paid", "balance", "status"))
            bills.forEach { b ->
                val t = BillCalculator.compute(b, data.profile.stateCode)
                val c = clients[b.clientId]
                val status = when (b.status) {
                    BillStatus.ISSUED -> if (b.type == com.lincyapps.studioledger.data.BillType.INVOICE) "ISSUED (${t.payStatus.label})" else "ISSUED"
                    else -> b.status.name
                }
                w.write(row(
                    b.number ?: "DRAFT", b.type.name, date(b.issueDate), c?.name.orEmpty(), c?.phone.orEmpty(),
                    rupees(t.subtotal), rupees(t.discountTotal), rupees(t.taxable), rupees(t.cgst), rupees(t.sgst), rupees(t.igst),
                    rupees(t.grandTotal), rupees(t.paidTotal), rupees(t.balance), status,
                ))
            }
        }
        return bills.size
    }

    /** Writes payments.csv. Returns the number of rows written. */
    fun writePaymentsCsv(context: Context, data: AppData, uri: Uri, range: LongRange? = null): Int {
        val clients = data.clients.associateBy { it.id }
        val rows = data.bills.flatMap { b -> b.payments.map { b to it } }
            .filter { (_, p) -> range == null || p.date in range }
            .sortedWith(compareBy({ it.second.date }, { it.second.receiptNo ?: "" }))
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: context.contentResolver.openOutputStream(uri) ?: error("Couldn't open the file for writing")
        out.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF")
            w.write(row("receiptNo", "date", "billNumber", "client", "amount", "method", "upiApp", "reference", "kind"))
            rows.forEach { (b, p) ->
                w.write(row(
                    p.receiptNo.orEmpty(), date(p.date), b.number ?: "DRAFT", clients[b.clientId]?.name.orEmpty(), rupees(p.amountPaise),
                    p.method.label, p.upiApp.orEmpty(), p.reference, p.kind.label,
                ))
            }
        }
        return rows.size
    }
}
