package com.lincyapps.studioledger.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import com.lincyapps.studioledger.data.AppData
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillLine
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.DiscountMode
import com.lincyapps.studioledger.data.PayKind
import com.lincyapps.studioledger.data.PayMethod
import com.lincyapps.studioledger.data.Payment
import com.lincyapps.studioledger.domain.AmountInWords
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.domain.PayStatus
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Single-page A4 PDF renderer for invoices, quotations and payment receipts.
 *
 * Every section is written once as a function of a [Pen]. A pen without a canvas only measures,
 * so the FitEngine can try the tier ladder (Normal → Compact → Dense → uniform scale → collapse
 * trailing lines) with exactly the same code that later draws the page.
 */
object PdfGenerator {

    const val PAGE_W = 595
    const val PAGE_H = 842
    private const val MARGIN = 28f
    private const val CW = PAGE_W - 2 * MARGIN   // 539
    private const val CH = PAGE_H - 2 * MARGIN   // 786
    private const val MIN_SCALE = 0.72f

    /** How the bill was fitted on its page. [collapsedLines] > 0 means trailing lines were merged into one row. */
    data class FitResult(val tier: String, val scale: Float, val collapsedLines: Int) {
        val tooManyLines: Boolean get() = collapsedLines > 0
    }

    // ---------------------------------------------------------------- public API

    fun bill(context: Context, data: AppData, bill: Bill): File = billWithInfo(context, data, bill).first

    fun billWithInfo(context: Context, data: AppData, bill: Bill): Pair<File, FitResult> {
        initFonts(context)
        val assets = Assets.load(data, bill)
        try {
            val s = BillSpec(data, bill, assets)
            val plan = fit(s)
            val doc = PdfDocument()
            val file: File
            try {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
                val c = page.canvas
                pageChrome(c, s.accent)
                c.save()
                c.translate(MARGIN, MARGIN)
                if (plan.scale < 1f) {
                    c.translate((CW - CW * plan.scale) / 2f, 0f)
                    c.scale(plan.scale, plan.scale)
                }
                renderBill(Pen(c), s, plan.tier, plan.keep, CH / plan.scale)
                c.restore()
                when (bill.status) {
                    BillStatus.DRAFT -> watermark(c, "DRAFT", MUTED)
                    BillStatus.VOID -> watermark(c, "VOID", RED)
                    else -> Unit
                }
                doc.finishPage(page)
                val type = if (bill.type == BillType.QUOTATION) "Quotation" else "Invoice"
                file = outFile(context, type, bill.number, s.client?.name.orEmpty())
                FileOutputStream(file).use { doc.writeTo(it) }
            } finally {
                doc.close()
            }
            return file to FitResult(plan.tier.name, plan.scale, bill.lines.size - plan.keep)
        } finally {
            assets.recycle()
        }
    }

    fun receipt(context: Context, data: AppData, bill: Bill, payment: Payment): File {
        initFonts(context)
        val assets = Assets.load(data, bill)
        try {
            val s = BillSpec(data, bill, assets)
            val doc = PdfDocument()
            val file: File
            try {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
                val c = page.canvas
                pageChrome(c, s.accent)
                c.save()
                c.translate(MARGIN, MARGIN)
                renderReceipt(Pen(c), s, payment, CH)
                c.restore()
                if (bill.status == BillStatus.VOID) watermark(c, "VOID", RED)
                doc.finishPage(page)
                file = outFile(context, "Receipt", payment.receiptNo ?: bill.number, s.client?.name.orEmpty())
                FileOutputStream(file).use { doc.writeTo(it) }
            } finally {
                doc.close()
            }
            return file
        } finally {
            assets.recycle()
        }
    }

    /** Render page 0 of a PDF into a white bitmap [widthPx] wide (A4 aspect). */
    fun renderPreview(file: File, widthPx: Int): Bitmap {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                renderer.openPage(0).use { page ->
                    val w = widthPx.coerceIn(200, 3000)
                    val h = (w.toLong() * page.height / page.width.coerceAtLeast(1)).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bmp
                }
            }
        }
    }

    /** Lines sharing description, details, rate and discount merged (qty summed, max 999). Used by the "Group" action. */
    fun groupSimilarLines(bill: Bill): Bill {
        val out = ArrayList<BillLine>()
        val index = HashMap<String, Int>()
        for (l in bill.lines) {
            if (l.lineDiscMode == DiscountMode.FLAT) { out += l; continue } // flat discounts are per line
            val k = listOf(l.description.trim().lowercase(), l.subText.trim().lowercase(), l.ratePaise, l.lineDiscMode, l.lineDiscValue, l.hsnSac).joinToString("|")
            val i = index[k]
            if (i != null && out[i].qty + l.qty <= 999) out[i] = out[i].copy(qty = out[i].qty + l.qty)
            else { index[k] = out.size; out += l }
        }
        return bill.copy(lines = out)
    }

    // ---------------------------------------------------------------- tiers & fitting

    private data class Tier(
        val name: String,
        val body: Float, val sub: Float, val pad: Float, val logo: Float,
        val bizName: Float, val title: Float, val small: Float, val fine: Float, val notes: Float,
        val notesMax: Int, val termsMax: Int, val payRows: Int, val inlineSub: Boolean, val wordsMax: Int,
        val gap: Float, val grand: Float, val sig: Float,
    )

    private val NORMAL = Tier("Normal", 9.5f, 7.5f, 6.5f, 56f, 18f, 16f, 8f, 7f, 7.5f, 8, 6, 4, false, 3, 18f, 12f, 44f)
    private val COMPACT = Tier("Compact", 8.5f, 7f, 3f, 48f, 16f, 14.5f, 7.5f, 6.5f, 7f, 4, 4, 2, false, 2, 10f, 11f, 34f)
    private val DENSE = Tier("Dense", 7.5f, 6.5f, 2f, 40f, 14f, 13f, 7f, 6f, 6.5f, 2, 2, 0, true, 2, 7f, 10f, 28f)

    private data class Plan(val tier: Tier, val scale: Float, val keep: Int)

    private fun measure(s: BillSpec, t: Tier, keep: Int): Float = renderBill(Pen(null), s, t, keep, CH)

    private fun fit(s: BillSpec): Plan {
        val n = s.bill.lines.size
        for (t in listOf(NORMAL, COMPACT, DENSE)) {
            if (measure(s, t, n) <= CH) return Plan(t, 1f, n)
        }
        val h = measure(s, DENSE, n)
        val sc = CH / h
        if (sc >= MIN_SCALE) return Plan(DENSE, sc, n)
        // Hard cap: keep as many leading lines as fit at MIN_SCALE, collapse the rest into one row.
        val limit = CH / MIN_SCALE
        var lo = 0
        var hi = n - 1
        var best = 0
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            if (measure(s, DENSE, mid) <= limit) { best = mid; lo = mid + 1 } else hi = mid - 1
        }
        val hk = measure(s, DENSE, best)
        return Plan(DENSE, min(1f, CH / hk), best)
    }

    // ---------------------------------------------------------------- data for a render

    private class Assets(val logo: Bitmap?, val signature: Bitmap?, val clientSignature: Bitmap? = null, val upiQr: Bitmap? = null, val qrGenerated: Boolean = false) {
        fun recycle() { logo?.recycle(); signature?.recycle(); clientSignature?.recycle(); upiQr?.recycle() }

        companion object {
            fun load(data: AppData, bill: Bill): Assets {
                val prof = data.profile
                // UPI QR: the uploaded photo wins; otherwise generate one from the UPI ID with the amount due.
                var generated = false
                val qr = if (!data.settings.showUpi) null else decode(prof.upiQrPath, 600) ?: run {
                    if (prof.upiId.isBlank()) null else {
                        val t = com.lincyapps.studioledger.domain.BillCalculator.compute(bill, prof.stateCode)
                        val due = when {
                            bill.type == com.lincyapps.studioledger.data.BillType.QUOTATION -> null
                            t.balance > 0 -> t.balance
                            else -> null
                        }
                        generated = true
                        UpiQr.bitmap(UpiQr.link(prof.upiId, prof.name, due, bill.number))
                    }
                }
                return Assets(
                    decode(prof.logoPath, 360),
                    if (data.settings.showSignature) decode(prof.signaturePath, 480) else null,
                    decode(bill.clientSignaturePath, 480),
                    qr, generated,
                )
            }

            private fun decode(path: String?, maxPx: Int): Bitmap? = runCatching {
                if (path.isNullOrBlank()) return null
                val f = File(path)
                if (!f.exists()) return null
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, o)
                if (o.outWidth <= 0 || o.outHeight <= 0) return null
                var sample = 1
                while (max(o.outWidth, o.outHeight) / (sample * 2) >= maxPx) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            }.getOrNull()
        }
    }

    private class BillSpec(val data: AppData, val bill: Bill, val assets: Assets) {
        val profile = data.profile
        val settings = data.settings
        val client = data.clients.firstOrNull { it.id == bill.clientId }
        val totals = BillCalculator.compute(bill, profile.stateCode)
        val accent: Int = (profile.accentColor.toInt() or 0xFF000000.toInt())
        val isQuote = bill.type == BillType.QUOTATION
        val booking = data.bookings.firstOrNull { it.id == bill.bookingId }
        val sourceQuote = data.bills.firstOrNull { it.id == bill.sourceQuoteId }
        val anyLineDisc = totals.lines.any { it.discount > 0 }
        val docTitle = when {
            isQuote -> "QUOTATION"
            bill.gstEnabled -> "TAX INVOICE"
            else -> "INVOICE"
        }
    }

    // ---------------------------------------------------------------- colours & helpers

    private val INK = 0xFF1F2430.toInt()
    private val INK2 = 0xFF3D4350.toInt()
    private val MUTED = 0xFF6B7180.toInt()
    private val FAINT = 0xFF9AA0AC.toInt()
    private val RULE = 0xFFE7E0DB.toInt()
    private val ZEBRA = 0xFFFAF6F3.toInt()
    private val BOX_BG = 0xFFFDFBFA.toInt()
    private val GREEN = 0xFF1E8E5A.toInt()
    private val AMBER = 0xFFC77700.toInt()
    private val RED = 0xFFC0392B.toInt()
    private val GREY = 0xFF7A808C.toInt()
    private val BLUE = 0xFF2F6FB5.toInt()

    // Brand faces (bundled, OFL): Bricolage Grotesque for text, Gloock for the display lines.
    // Fall back to system faces if a font can't load.
    private var REGULAR: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private var BOLD: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private var ITALIC: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
    private var MEDIUM: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private var SERIF_BI: Typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
    private var DISPLAY: Typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    @Volatile private var fontsReady = false

    private fun initFonts(context: Context) {
        if (fontsReady) return
        runCatching {
            val reg = androidx.core.content.res.ResourcesCompat.getFont(context, com.lincyapps.studioledger.R.font.bricolage_regular)
            val bold = androidx.core.content.res.ResourcesCompat.getFont(context, com.lincyapps.studioledger.R.font.bricolage_bold)
            val disp = androidx.core.content.res.ResourcesCompat.getFont(context, com.lincyapps.studioledger.R.font.gloock_regular)
            if (reg != null) { REGULAR = reg; MEDIUM = reg; ITALIC = Typeface.create(reg, Typeface.ITALIC) }
            if (bold != null) BOLD = bold
            if (disp != null) { DISPLAY = disp; SERIF_BI = disp }
        }
        fontsReady = true
    }

    private fun alpha(c: Int, a: Float): Int = (c and 0x00FFFFFF) or ((a * 255).toInt().coerceIn(0, 255) shl 24)
    private fun m(p: Long) = Money.format(p, alwaysDecimals = true)

    private enum class F { REG, BOLD, MED, ITAL, SERIF, DISPLAY }

    /** Draws when [c] is non-null; otherwise only measures. All functions return heights in pt. */
    private class Pen(val c: Canvas?) {
        fun paint(size: Float, font: F = F.REG, color: Int = INK, spacing: Float = 0f, tnum: Boolean = false) =
            TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                textSize = size
                this.color = color
                typeface = when (font) { F.REG -> REGULAR; F.BOLD -> BOLD; F.MED -> MEDIUM; F.ITAL -> ITALIC; F.SERIF -> SERIF_BI; F.DISPLAY -> DISPLAY }
                letterSpacing = spacing
                if (tnum) fontFeatureSettings = "tnum"
            }

        fun layout(text: CharSequence, p: TextPaint, width: Float, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL, maxLines: Int = Int.MAX_VALUE): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, p, width.toInt().coerceAtLeast(1))
                .setAlignment(align)
                .setIncludePad(false)
                .setLineSpacing(0f, 1.05f)
                .setMaxLines(maxLines.coerceAtLeast(1))
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()

        fun draw(l: StaticLayout, x: Float, y: Float) {
            val cv = c ?: return
            cv.save(); cv.translate(x, y); l.draw(cv); cv.restore()
        }

        fun text(
            s: CharSequence, size: Float, x: Float, y: Float, w: Float, font: F = F.REG, color: Int = INK,
            align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL, maxLines: Int = Int.MAX_VALUE,
            spacing: Float = 0f, tnum: Boolean = false,
        ): Float {
            if (s.isEmpty()) return 0f
            val l = layout(s, paint(size, font, color, spacing, tnum), w, align, maxLines)
            draw(l, x, y)
            return l.height.toFloat()
        }

        fun width(s: String, size: Float, font: F = F.REG, spacing: Float = 0f) = paint(size, font, INK, spacing).measureText(s)

        fun rect(l: Float, t: Float, r: Float, b: Float, color: Int, radius: Float = 0f) {
            val cv = c ?: return
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
            if (radius > 0) cv.drawRoundRect(RectF(l, t, r, b), radius, radius, p) else cv.drawRect(l, t, r, b, p)
        }

        fun stroke(l: Float, t: Float, r: Float, b: Float, color: Int, width: Float, radius: Float = 0f) {
            val cv = c ?: return
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = width }
            cv.drawRoundRect(RectF(l, t, r, b), radius, radius, p)
        }

        fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, width: Float) {
            val cv = c ?: return
            cv.drawLine(x1, y1, x2, y2, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; strokeWidth = width })
        }

        fun bitmap(b: Bitmap, dst: RectF) {
            c?.drawBitmap(b, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        /** Rounded status pill; right edge at [right]. Returns height. */
        fun pill(label: String, color: Int, right: Float, top: Float, size: Float): Float {
            val tw = width(label, size, F.BOLD, 0.08f)
            val ph = size + 6f
            val l = right - tw - 14f
            rect(l, top, right, top + ph, alpha(color, 0.12f), ph / 2)
            stroke(l, top, right, top + ph, alpha(color, 0.55f), 0.6f, ph / 2)
            text(label, size, l, top + 2.6f, tw + 14f, F.BOLD, color, Layout.Alignment.ALIGN_CENTER, 1, 0.08f)
            return ph
        }
    }

    private fun pageChrome(c: Canvas, accent: Int) {
        c.drawColor(Color.WHITE)
        c.drawRect(0f, 0f, PAGE_W.toFloat(), 5f, Paint().apply { color = accent })
    }

    private fun watermark(c: Canvas, text: String, color: Int) {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 132f; typeface = BOLD; this.color = alpha(color, 0.08f)
            textAlign = Paint.Align.CENTER; letterSpacing = 0.12f
        }
        c.save()
        c.rotate(-32f, PAGE_W / 2f, PAGE_H / 2f)
        c.drawText(text, PAGE_W / 2f, PAGE_H / 2f + 44f, p)
        c.restore()
    }

    private fun outFile(context: Context, type: String, number: String?, client: String): File {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val name = listOf(type, number ?: "DRAFT", client.ifBlank { "Client" }).joinToString("_") { sanitize(it) }
        return File(dir, "$name.pdf")
    }

    internal fun sanitize(s: String): String =
        s.trim().replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_').take(40).ifEmpty { "x" }

    // ---------------------------------------------------------------- sections

    private val L = Layout.Alignment.ALIGN_NORMAL
    private val R = Layout.Alignment.ALIGN_OPPOSITE
    private val C = Layout.Alignment.ALIGN_CENTER

    /** Business header + title + accent rule. */
    private fun header(p: Pen, s: BillSpec, t: Tier, y0: Float, title: String, subtitle: String?): Float {
        val prof = s.profile
        var textX = 0f
        var logoH = 0f
        s.assets.logo?.let { logo ->
            val r = min(t.logo / logo.width, t.logo / logo.height)
            val w = logo.width * r
            val h = logo.height * r
            p.bitmap(logo, RectF(0f, y0, w, y0 + h))
            textX = w + 12f
            logoH = h
        }
        val rightW = 180f
        val leftW = CW - textX - rightW - 12f
        var y = y0
        y += p.text(prof.name.ifBlank { "Your Studio" }, t.bizName + 2f, textX, y, leftW, F.DISPLAY, s.accent, maxLines = 2)
        if (prof.tagline.isNotBlank()) {
            y += 1f
            y += p.text(prof.tagline, t.small + 0.5f, textX, y, leftW, F.ITAL, MUTED, maxLines = 1)
        }
        y += 5f
        val place = listOf(prof.city, prof.stateName).filter { it.isNotBlank() }.joinToString(", ")
        val addr = listOf(prof.address.replace("\n", ", "), place).filter { it.isNotBlank() }.joinToString(", ")
        if (addr.isNotBlank()) y += p.text(addr, t.small, textX, y, leftW, color = INK2, maxLines = 2)
        val phones = listOf(prof.phone, prof.altPhone).filter { it.isNotBlank() }.joinToString(" / ")
        val contact = listOf(phones, prof.email).filter { it.isNotBlank() }.joinToString("   ·   ")
        if (contact.isNotBlank()) y += p.text(contact, t.small, textX, y, leftW, color = INK2, maxLines = 1)

        var ry = y0 + 1f
        ry += p.text(title, t.title + 2f, CW - rightW, ry, rightW, F.DISPLAY, INK, R, 1, 0.04f)
        if (!subtitle.isNullOrBlank()) {
            ry += 2f
            ry += p.text(subtitle, t.small + 0.5f, CW - rightW, ry, rightW, F.BOLD, s.accent, R, 1, tnum = true)
        }
        if (prof.gstin.isNotBlank()) {
            ry += 3f
            ry += p.text("GSTIN  " + prof.gstin.uppercase(), t.small, CW - rightW, ry, rightW, F.MED, INK2, R, 1, 0.03f)
        }
        val h = maxOf(y - y0, logoH, ry - y0)
        val ruleY = y0 + h + if (t === NORMAL) 12f else 7f
        p.rect(0f, ruleY, CW, ruleY + 2f, s.accent)
        return ruleY + 2f - y0
    }

    private fun sectionLabel(p: Pen, text: String, t: Tier, x: Float, y: Float, w: Float, color: Int): Float =
        p.text(text.uppercase(), t.fine, x, y, w, F.BOLD, color, maxLines = 1, spacing = 0.12f)

    private fun kv(p: Pen, label: String, value: String, t: Tier, x: Float, y: Float, w: Float, valueColor: Int = INK, bold: Boolean = true): Float {
        val lw = min(82f, w * 0.45f)
        val lh = p.text(label, t.small, x, y, lw, color = MUTED, maxLines = 1)
        val vh = p.text(value, t.small + 0.5f, x + lw, y, w - lw, if (bold) F.MED else F.REG, valueColor, R, 2, tnum = true)
        return max(lh, vh) + if (t.pad >= 5f) 3.5f else 2f
    }

    /** Two equal-height bordered boxes side by side. Each content lambda returns its height. */
    private fun boxes(p: Pen, y0: Float, t: Tier, left: (Pen, Float, Float, Float) -> Float, right: (Pen, Float, Float, Float) -> Float): Float {
        val gap = 10f
        val bw = (CW - gap) / 2f
        val pad = if (t === NORMAL) 10f else if (t === COMPACT) 8f else 6f
        val m = Pen(null)
        val h = max(left(m, pad, y0 + pad, bw - 2 * pad), right(m, bw + gap + pad, y0 + pad, bw - 2 * pad)) + 2 * pad
        for (x in listOf(0f, bw + gap)) {
            p.rect(x, y0, x + bw, y0 + h, BOX_BG, 5f)
            p.stroke(x, y0, x + bw, y0 + h, RULE, 1f, 5f)
        }
        left(p, pad, y0 + pad, bw - 2 * pad)
        right(p, bw + gap + pad, y0 + pad, bw - 2 * pad)
        return h
    }

    private fun billToBlock(p: Pen, s: BillSpec, t: Tier, x: Float, y0: Float, w: Float, label: String): Float {
        val cl = s.client
        var y = y0
        y += sectionLabel(p, label, t, x, y, w, s.accent) + 3f
        y += p.text(cl?.name?.ifBlank { null } ?: "Walk-in client", t.body + 1.5f, x, y, w, F.BOLD, INK, maxLines = 1)
        if (cl != null) {
            y += 1.5f
            val contact = listOf(cl.phone, cl.email).filter { it.isNotBlank() }.joinToString("  ·  ")
            if (contact.isNotBlank()) y += p.text(contact, t.small, x, y, w, color = INK2, maxLines = 1)
            val addr = listOf(cl.address.replace("\n", ", "), cl.city).filter { it.isNotBlank() }.joinToString(", ")
            if (addr.isNotBlank() && s.bill.location.isBlank()) y += p.text(addr, t.small, x, y, w, color = INK2, maxLines = 2)
            if (cl.gstin.isNotBlank()) y += p.text("GSTIN: " + cl.gstin.uppercase(), t.small, x, y, w, F.MED, INK2, maxLines = 1)
        }
        if (s.bill.location.isNotBlank()) y += p.text("Location: " + s.bill.location.replace("\n", ", "), t.small, x, y, w, F.MED, INK2, maxLines = 2)
        if (s.bill.gstEnabled) {
            val code = s.bill.placeOfSupplyStateCode.ifBlank { cl?.stateCode.orEmpty() }.ifBlank { s.profile.stateCode }
            if (code.isNotBlank()) {
                val name = GST_STATES[code.padStart(2, '0')]
                y += p.text("Place of supply: " + (name?.let { "$it ($code)" } ?: code), t.small, x, y, w, color = INK2, maxLines = 1)
            }
        }
        return y - y0
    }

    private fun statusPill(s: BillSpec): Pair<String, Int> = when {
        s.bill.status == BillStatus.VOID -> "VOID" to GREY
        s.isQuote -> (if (s.bill.status == BillStatus.CONVERTED) "ACCEPTED" else "QUOTE") to GREY
        else -> when (s.totals.payStatus) {
            PayStatus.PAID -> "PAID" to GREEN
            PayStatus.PARTIAL -> "PARTIAL" to AMBER
            PayStatus.UNPAID -> "UNPAID" to RED
            PayStatus.OVERPAID -> "OVERPAID" to BLUE
        }
    }

    private fun detailsBlock(p: Pen, s: BillSpec, t: Tier, x: Float, y0: Float, w: Float): Float {
        val b = s.bill
        var y = y0
        val (pl, pc) = statusPill(s)
        val ph = p.pill(pl, pc, x + w, y0 - 2f, t.fine)
        y += sectionLabel(p, "Details", t, x, y, w - 70f, s.accent) + 3f
        y = max(y, y0 + ph - 2f)
        y += kv(p, if (s.isQuote) "Quotation No." else "Invoice No.", b.number ?: "DRAFT", t, x, y, w, if (b.number == null) MUTED else INK)
        y += kv(p, "Date", Dates.format(b.issueDate), t, x, y, w)
        b.dueDate?.let { y += kv(p, if (s.isQuote) "Valid until" else "Due date", Dates.format(it), t, x, y, w) }
        if (b.title.isNotBlank()) y += kv(p, "Occasion", b.title, t, x, y, w)
        if (b.startMin != null || b.readyByMin != null) {
            val txt = listOfNotNull(b.startMin?.let { "Start " + Dates.time(it) }, b.readyByMin?.let { "Ready by " + Dates.time(it) }).joinToString("  →  ")
            y += kv(p, "Getting ready", txt, t, x, y, w)
        }
        val evs = s.booking?.events.orEmpty()
        val ev = evs.minByOrNull { it.date }
        if (ev != null) {
            val evText = Dates.format(ev.date) + if (evs.size > 1) "  (+${evs.size - 1})" else ""
            y += kv(p, "Event date", evText, t, x, y, w)
        }
        s.sourceQuote?.number?.let { y += kv(p, "Quotation ref.", it, t, x, y, w) }
        return y - y0
    }

    /** Items table. Returns height. */
    private fun itemsTable(p: Pen, s: BillSpec, t: Tier, y0: Float, keep: Int): Float {
        val lines = s.bill.lines
        val showDisc = true   // artists asked for the discount column on every bill
        val numW = 24f; val qtyW = 36f; val rateW = 72f; val discW = if (showDisc) 56f else 0f; val amtW = 80f
        val descW = CW - numW - qtyW - rateW - discW - amtW
        val xNum = 0f; val xDesc = numW; val xQty = xDesc + descW; val xRate = xQty + qtyW; val xDisc = xRate + rateW; val xAmt = xDisc + discW
        val cp = 6f // cell padding
        var y = y0

        // header
        val hp = max(t.pad, 4f)
        val hs = t.fine + 0.5f
        val hh = p.layout("A", p.paint(hs, F.BOLD), 50f).height + 2 * hp
        p.rect(0f, y, CW, y + hh, alpha(s.accent, 0.10f), 3f)
        fun hdr(text: String, x: Float, w: Float, a: Layout.Alignment) = p.text(text, hs, x + cp, y + hp, w - 2 * cp, F.BOLD, INK2, a, 1, 0.08f)
        hdr("#", xNum, numW, C)
        hdr("DESCRIPTION", xDesc, descW, L)
        hdr("QTY", xQty, qtyW, C)
        hdr("RATE", xRate, rateW, R)
        if (showDisc) hdr("DISC.", xDisc, discW, R)
        hdr("AMOUNT", xAmt, amtW, R)
        y += hh

        val shown = keep.coerceIn(0, lines.size)
        for (i in 0 until shown) {
            val l = lines[i]
            val lt = s.totals.lines[i]
            val sub = buildString {
                append(l.subText.trim())
                if (s.bill.gstEnabled && l.hsnSac.isNotBlank()) { if (isNotEmpty()) append(" · "); append("SAC ").append(l.hsnSac) }
            }
            val m = Pen(null)
            fun descBlock(pen: Pen, yy: Float): Float {
                if (t.inlineSub) {
                    val sb = SpannableStringBuilder(l.description)
                    if (sub.isNotEmpty()) {
                        val st = sb.length
                        sb.append("  ·  ").append(sub)
                        sb.setSpan(ForegroundColorSpan(MUTED), st, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sb.setSpan(AbsoluteSizeSpan(t.sub.toInt().coerceAtLeast(6)), st, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    return pen.text(sb, t.body, xDesc + cp, yy, descW - 2 * cp, F.MED, INK, maxLines = 1)
                }
                var h = pen.text(l.description, t.body, xDesc + cp, yy, descW - 2 * cp, F.MED, INK, maxLines = 3)
                if (sub.isNotEmpty()) { h += 1.5f; h += pen.text(sub, t.sub, xDesc + cp, yy + h, descW - 2 * cp, color = MUTED, maxLines = 3) }
                return h
            }
            val numH = p.layout("0", p.paint(t.body), 40f).height.toFloat()
            val rowH = max(descBlock(m, 0f), numH) + 2 * t.pad
            if (i % 2 == 1) p.rect(0f, y, CW, y + rowH, ZEBRA)
            val ty = y + t.pad
            p.text("${i + 1}", t.body - 0.5f, xNum + cp, ty, numW - 2 * cp, color = FAINT, align = C, maxLines = 1, tnum = true)
            descBlock(p, ty)
            p.text(l.qty.toString(), t.body, xQty + 2f, ty, qtyW - 4f, color = INK, align = C, maxLines = 1, tnum = true)
            if (l.ratePaise == 0L) {
                p.text("—", t.body, xRate + cp, ty, rateW - 2 * cp, color = FAINT, align = R, maxLines = 1)
                p.text("Complimentary", t.sub + 0.5f, xAmt + 2f, ty + 1f, amtW - cp - 2f, F.ITAL, GREEN, R, 1)
            } else {
                p.text(m(l.ratePaise), t.body, xRate + 2f, ty, rateW - cp - 2f, color = INK2, align = R, maxLines = 1, tnum = true)
                p.text(m(lt.net), t.body, xAmt + 2f, ty, amtW - cp - 2f, F.MED, INK, R, 1, tnum = true)
            }
            if (showDisc && lt.discount > 0) {
                val dt = if (l.lineDiscMode == DiscountMode.PCT) Money.bpToText(l.lineDiscValue) + "%" else "−" + m(lt.discount)
                p.text(dt, t.body - 0.5f, xDisc + 2f, ty, discW - cp - 2f, color = RED, align = R, maxLines = 1, tnum = true)
            }
            y += rowH
            p.line(0f, y, CW, y, RULE, 0.5f)
        }
        if (shown < lines.size) {
            val rest = lines.size - shown
            val amount = s.totals.lines.drop(shown).sumOf { it.net }
            val rowH = p.layout("0", p.paint(t.body), 40f).height + 2 * t.pad
            if (shown % 2 == 1) p.rect(0f, y, CW, y + rowH, ZEBRA)
            val ty = y + t.pad
            p.text("+ $rest more item${if (rest == 1) "" else "s"} (${m(amount)})", t.body, xDesc + cp, ty, descW + qtyW + rateW + discW - 2 * cp, F.ITAL, MUTED, maxLines = 1)
            p.text(m(amount), t.body, xAmt + 2f, ty, amtW - cp - 2f, F.MED, INK, R, 1, tnum = true)
            y += rowH
            p.line(0f, y, CW, y, RULE, 0.5f)
        }
        if (lines.isEmpty()) {
            val rowH = p.text("No items added yet.", t.body, xDesc + cp, y + t.pad + 2f, descW, F.ITAL, FAINT, maxLines = 1) + 2 * t.pad + 4f
            y += rowH
            p.line(0f, y, CW, y, RULE, 0.5f)
        }
        return y - y0
    }

    /** Totals (right) with words / payment info / mini payments list (left). */
    private fun totalsBand(p: Pen, s: BillSpec, t: Tier, y0: Float): Float {
        val tt = s.totals
        val b = s.bill
        val totW = 220f
        val tx = CW - totW
        val rp = if (t === NORMAL) 2.5f else if (t === COMPACT) 1.8f else 1.2f
        val size = t.body - 0.5f
        var y = y0
        fun row(label: String, value: String, color: Int = INK2, valueColor: Int = INK, font: F = F.REG) {
            val lh = p.text(label, size, tx + 6f, y + rp, totW * 0.58f, font, color, maxLines = 1)
            val vh = p.text(value, size, tx + totW * 0.42f, y + rp, totW * 0.58f - 6f, if (font == F.REG) F.MED else font, valueColor, R, 1, tnum = true)
            y += max(lh, vh) + 2 * rp
        }
        row("Subtotal", m(tt.subtotal))
        run {
            val lbl = if (b.discountMode == DiscountMode.PCT && tt.billDiscount > 0) "Discount (${Money.bpToText(b.discountValue)}%)" else "Discount"
            row(lbl, if (tt.billDiscount > 0) "−" + m(tt.billDiscount) else m(0), valueColor = if (tt.billDiscount > 0) RED else INK2)
        }
        if (b.gstEnabled && b.gstRateBp > 0) {
            row(if (b.gstInclusive) "Taxable value (incl. GST)" else "Taxable value", m(tt.taxable))
            if (tt.intraState) {
                val half = Money.bpToText(b.gstRateBp / 2L)
                row("CGST @ $half%", m(tt.cgst))
                row("SGST @ $half%", m(tt.sgst))
            } else {
                row("IGST @ ${Money.bpToText(b.gstRateBp.toLong())}%", m(tt.igst))
            }
        }
        if (tt.roundOff != 0L) row("Round off", (if (tt.roundOff > 0) "+" else "−") + m(kotlin.math.abs(tt.roundOff)))

        // Grand total on accent tint
        y += 3f
        val gp = rp + 3f
        val gh = p.layout("₹0", p.paint(t.grand, F.BOLD), 100f).height + 2 * gp
        p.rect(tx, y, CW, y + gh, alpha(s.accent, 0.12f), 4f)
        p.text("Grand Total", t.grand, tx + 8f, y + gp, totW * 0.5f, F.BOLD, INK, maxLines = 1)
        p.text(m(tt.grandTotal), t.grand + 2f, tx + totW * 0.35f, y + gp - 1f, totW * 0.65f - 8f, F.DISPLAY, s.accent, R, 1, tnum = true)
        y += gh + 3f

        if (s.isQuote && s.settings.advancePercent in 1..100 && tt.grandTotal > 0) {
            val adv = com.lincyapps.studioledger.domain.BillCalculator.roundToRupee(tt.grandTotal * s.settings.advancePercent / 100)
            row("Advance to confirm (${s.settings.advancePercent}%)", m(adv), font = F.BOLD)
        }
        if (!s.isQuote) {
            if (tt.trialCredit > 0) row("Trial credit", "−" + m(tt.trialCredit), valueColor = GREEN)
            val received = b.payments.filter { it.kind != PayKind.TRIAL_CREDIT && it.amountPaise > 0 }
            val refunded = -b.payments.filter { it.amountPaise < 0 }.sumOf { it.amountPaise }
            if (received.isNotEmpty()) {
                val adv = received.filter { it.kind == PayKind.ADVANCE }
                val rest = received.filter { it.kind != PayKind.ADVANCE }
                fun methods(l: List<com.lincyapps.studioledger.data.Payment>) = l.map { it.upiApp?.takeIf { a -> it.method == com.lincyapps.studioledger.data.PayMethod.UPI && a.isNotBlank() } ?: it.method.label }.distinct().joinToString(", ")
                if (adv.isNotEmpty()) row("Advance received (${methods(adv)})", "−" + m(adv.sumOf { it.amountPaise }), valueColor = GREEN)
                if (rest.isNotEmpty()) row(if (adv.isNotEmpty()) "Paid later (${methods(rest)})" else "Paid (${methods(rest)})", "−" + m(rest.sumOf { it.amountPaise }), valueColor = GREEN)
            }
            if (refunded > 0) row("Refunded", "+" + m(refunded), valueColor = RED)
            p.line(tx, y + 1f, CW, y + 1f, RULE, 0.6f)
            y += 2f
            val bs = t.body + 0.5f
            if (tt.balance > 0) {
                val h1 = p.text("Balance Due", bs, tx + 6f, y + rp + 1f, totW * 0.5f, F.BOLD, RED, maxLines = 1)
                p.text(m(tt.balance), bs, tx + totW * 0.4f, y + rp + 1f, totW * 0.6f - 6f, F.BOLD, RED, R, 1, tnum = true)
                y += h1 + 2 * rp + 2f
            } else if (tt.grandTotal > 0 && tt.balance == 0L) {
                val h1 = p.text("Balance Due", bs, tx + 6f, y + rp + 1f, totW * 0.5f, F.BOLD, INK2, maxLines = 1)
                p.text("FULLY PAID", bs, tx + totW * 0.4f, y + rp + 1f, totW * 0.6f - 6f, F.BOLD, GREEN, R, 1, 0.06f)
                y += h1 + 2 * rp + 2f
            } else if (tt.balance < 0) {
                row("Excess received", m(-tt.balance), valueColor = BLUE, font = F.BOLD)
            }
        }
        val rightH = y - y0

        // ---- left column
        val lw = CW - totW - 18f
        var ly = y0 + 2f
        val sectGap = if (t === NORMAL) 9f else 6f
        if (s.settings.showAmountInWords) {
            ly += sectionLabel(p, "Amount in words", t, 0f, ly, lw, MUTED) + 2f
            ly += p.text(AmountInWords.rupees(tt.grandTotal), t.small + 0.5f, 0f, ly, lw, F.ITAL, INK, maxLines = t.wordsMax)
            ly += sectGap
        }
        val prof = s.profile
        val qr = s.assets.upiQr
        val showPay = s.settings.showUpi && (prof.upiId.isNotBlank() || prof.bankDetails.isNotBlank() || qr != null) && !(tt.balance <= 0 && !s.isQuote && tt.grandTotal > 0)
        if (showPay) {
            ly += sectionLabel(p, "Payment details", t, 0f, ly, lw, MUTED) + 2f
        }
        // QR sits on the left of the payment text; the text column narrows beside it.
        val qrSize = when { qr == null || !showPay -> 0f; t === NORMAL -> 78f; t === COMPACT -> 62f; else -> 50f }
        val qrTop = ly
        if (qrSize > 0f && qr != null) {
            p.rect(0f, qrTop, qrSize, qrTop + qrSize, 0xFFFFFFFF.toInt(), 4f)
            p.stroke(0f, qrTop, qrSize, qrTop + qrSize, RULE, 0.8f, 4f)
            p.bitmap(qr, RectF(3f, qrTop + 3f, qrSize - 3f, qrTop + qrSize - 3f))
        }
        val px = if (qrSize > 0f) qrSize + 10f else 0f
        val pw = lw - px
        if (showPay) {
            if (qrSize > 0f) {
                val cap = if (s.assets.qrGenerated && tt.balance > 0 && !s.isQuote) "Scan to pay ${m(tt.balance)}" else "Scan to pay with any UPI app"
                ly += p.text(cap, t.small + 0.5f, px, ly, pw, F.BOLD, s.accent, maxLines = 2) + 2f
            }
            if (prof.upiId.isNotBlank()) {
                val sb = SpannableStringBuilder("UPI  ")
                sb.setSpan(ForegroundColorSpan(MUTED), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.append(prof.upiId.trim())
                ly += p.text(sb, t.small + 0.5f, px, ly, pw, F.MED, INK, maxLines = 1)
            }
            if (prof.bankDetails.isNotBlank()) {
                ly += 1f
                ly += p.text(prof.bankDetails.trim(), t.small, px, ly, pw, color = INK2, maxLines = if (t === DENSE) 2 else 3)
            }
            ly = max(ly, qrTop + qrSize)
            ly += sectGap
        }
        val pays = b.payments
        if (!s.isQuote && t.payRows > 0 && pays.isNotEmpty()) {
            ly += sectionLabel(p, "Payments received", t, 0f, ly, lw, MUTED) + 2f
            val show = if (pays.size > t.payRows) t.payRows - 1 else pays.size
            pays.sortedBy { it.date }.take(show.coerceAtLeast(1)).forEach { py ->
                val what = if (py.kind == PayKind.TRIAL_CREDIT) "Trial credit" else
                    py.method.label + (if (py.method == PayMethod.UPI && !py.upiApp.isNullOrBlank()) " · ${py.upiApp}" else "") +
                        (py.receiptNo?.let { "  ·  $it" } ?: "")
                val h1 = p.text(Dates.format(py.date), t.small, 0f, ly, 62f, color = MUTED, maxLines = 1, tnum = true)
                p.text(what, t.small, 64f, ly, lw - 64f - 70f, color = INK2, maxLines = 1)
                p.text(m(py.amountPaise), t.small, lw - 70f, ly, 70f, F.MED, INK, R, 1, tnum = true)
                ly += h1 + 1.5f
            }
            val hidden = pays.size - show.coerceAtLeast(1)
            if (hidden > 0) ly += p.text("+ $hidden more", t.small, 0f, ly, lw, F.ITAL, MUTED, maxLines = 1)
        }
        val leftH = ly - y0
        return max(rightH, leftH)
    }

    private fun notesTerms(p: Pen, s: BillSpec, t: Tier, y0: Float): Float {
        val notes = s.bill.notes.trim()
        val terms = s.bill.terms.trim()
        if (notes.isEmpty() && terms.isEmpty()) return 0f
        val both = notes.isNotEmpty() && terms.isNotEmpty()
        val gap = 16f
        val w = if (both) (CW - gap) / 2f else CW
        fun block(label: String, body: String, x: Float, max: Int): Float {
            var y = y0
            y += sectionLabel(p, label, t, x, y, w, MUTED) + 2f
            y += p.text(body, t.notes, x, y, w, color = INK2, maxLines = max)
            return y - y0
        }
        var h = 0f
        var x = 0f
        if (notes.isNotEmpty()) { h = max(h, block("Notes", notes, x, t.notesMax)); x += w + gap }
        if (terms.isNotEmpty()) h = max(h, block("Terms & conditions", terms, x, t.termsMax))
        return h
    }

    /** Footer measured/drawn at [y0]: thank-you note, optional client signature, owner signature. */
    private fun footer(p: Pen, s: BillSpec, t: Tier, y0: Float): Float {
        val prof = s.profile
        val colW = 160f
        val client = s.assets.clientSignature
        val sigBoxW = 130f * (t.sig / 44f)

        /** One signature column: image (if any) above a rule, label, then a small caption. */
        fun sigColumn(x: Float, bmp: Bitmap?, label: String, caption: String?): Float {
            var ry = y0
            if (bmp != null) {
                val r = min(sigBoxW / bmp.width, t.sig / bmp.height)
                val w = bmp.width * r
                val h = bmp.height * r
                val cx = x + colW / 2f
                p.bitmap(bmp, RectF(cx - w / 2f, ry + (t.sig - h), cx + w / 2f, ry + t.sig))
                ry += t.sig + 3f
            } else ry += t.sig * 0.6f
            p.line(x + 12f, ry, x + colW - 12f, ry, INK2, 0.6f)
            ry += 4f
            ry += p.text(label, t.small, x, ry, colW, F.MED, INK, C, 1)
            if (!caption.isNullOrBlank()) ry += p.text(caption, t.fine + 0.5f, x, ry, colW, color = MUTED, align = C, maxLines = 1)
            return ry - y0
        }

        val signer = prof.signerName.ifBlank { prof.name }
        val ownerH = sigColumn(CW - colW, s.assets.signature, "Authorised signatory", signer.ifBlank { null })
        val leftW: Float
        val clientH: Float
        if (client != null) {
            val signed = s.bill.clientSignedAt?.let { "Signed on " + java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.ENGLISH).format(java.util.Date(it)) }
            val who = s.client?.name?.ifBlank { null }
            clientH = sigColumn(0f, client, "Client signature", listOfNotNull(who, signed).joinToString(" · ").ifBlank { null })
            leftW = CW - 2 * colW - 24f
        } else {
            clientH = 0f
            leftW = CW - colW - 20f
        }
        // thank-you note: left column, or the centre when the client has signed
        val lx = if (client != null) colW + 12f else 0f
        var ly = y0 + 8f
        ly += p.text("Thank you!", t.body + 5f, lx, ly, leftW, F.DISPLAY, s.accent, align = if (client != null) C else L, maxLines = 1)
        if (prof.footerNote.isNotBlank()) {
            ly += 3f
            ly += p.text(prof.footerNote.trim(), t.small, lx, ly, leftW, color = MUTED, align = if (client != null) C else L, maxLines = 2)
        }

        var y = y0 + maxOf(ownerH, clientH, ly - y0) + 10f
        p.line(0f, y, CW, y, RULE, 0.5f)
        y += 4f
        y += p.text("Computer-generated document  ·  " + com.lincyapps.studioledger.Credits.PDF_LINE, 6.5f, 0f, y, CW, color = FAINT, align = C, maxLines = 1)
        return y - y0
    }

    // ---------------------------------------------------------------- page compositions

    /** Lays out (and draws if the pen has a canvas) the whole bill. Returns total content height. */
    private fun renderBill(p: Pen, s: BillSpec, t: Tier, keep: Int, pageH: Float): Float {
        var y = 0f
        y += header(p, s, t, y, s.docTitle, null)
        y += t.gap
        y += boxes(p, y, t,
            { pen, x, yy, w -> billToBlock(pen, s, t, x, yy, w, if (s.isQuote) "Prepared for" else "Bill to") },
            { pen, x, yy, w -> detailsBlock(pen, s, t, x, yy, w) },
        )
        y += t.gap
        y += itemsTable(p, s, t, y, keep)
        y += t.gap * 0.8f
        y += totalsBand(p, s, t, y)
        val nt = notesTerms(Pen(null), s, t, 0f)
        if (nt > 0) {
            y += t.gap
            y += notesTerms(p, s, t, y)
        }
        val fh = footer(Pen(null), s, t, 0f)
        val footerTop = max(y + t.gap, pageH - fh)
        footer(p, s, t, footerTop)
        return y + t.gap + fh
    }

    private fun renderReceipt(p: Pen, s: BillSpec, pay: Payment, pageH: Float) {
        val t = NORMAL
        val b = s.bill
        val tt = s.totals
        var y = 0f
        y += header(p, s, t, y, "PAYMENT RECEIPT", pay.receiptNo)
        y += t.gap
        y += boxes(p, y, t,
            { pen, x, yy, w -> billToBlock(pen, s, t, x, yy, w, "Received from") },
            { pen, x, yy, w ->
                var h = 0f
                val ph = pen.pill("RECEIVED", GREEN, x + w, yy - 2f, t.fine)
                h += sectionLabel(pen, "Receipt", t, x, yy, w - 80f, s.accent) + 3f
                h = max(h, ph - 2f)
                h += kv(pen, "Receipt No.", pay.receiptNo ?: "—", t, x, yy + h, w)
                h += kv(pen, "Date", Dates.format(pay.date), t, x, yy + h, w)
                h += kv(pen, if (s.isQuote) "Against quotation" else "Against invoice", b.number ?: "DRAFT", t, x, yy + h, w)
                if (b.title.isNotBlank()) h += kv(pen, "Occasion", b.title, t, x, yy + h, w)
                h
            },
        )
        y += t.gap + 4f

        // Amount hero
        val pad = 16f
        val m0 = Pen(null)
        fun hero(pen: Pen, yy: Float): Float {
            var h = 0f
            h += sectionLabel(pen, "Amount received", t, pad, yy + h, CW - 2 * pad, s.accent) + 4f
            h += pen.text(m(pay.amountPaise), 30f, pad, yy + h, CW - 2 * pad, F.BOLD, INK, maxLines = 1, tnum = true)
            h += 4f
            h += pen.text(AmountInWords.rupees(pay.amountPaise), 9.5f, pad, yy + h, CW - 2 * pad, F.ITAL, INK2, maxLines = 2)
            return h
        }
        val hh = hero(m0, 0f) + 2 * pad
        p.rect(0f, y, CW, y + hh, alpha(s.accent, 0.08f), 8f)
        p.rect(0f, y, 4f, y + hh, s.accent, 2f)
        hero(p, y + pad)
        y += hh + t.gap + 4f

        // Payment details | invoice summary
        val idx = b.payments.indexOfFirst { it.id == pay.id }
        val upTo = if (idx >= 0) b.payments.take(idx + 1) else b.payments + pay
        val paidToDate = upTo.sumOf { it.amountPaise }
        val balanceAfter = tt.grandTotal - paidToDate
        y += boxes(p, y, t,
            { pen, x, yy, w ->
                var h = sectionLabel(pen, "Payment details", t, x, yy, w, s.accent) + 4f
                val mode = pay.method.label + if (pay.method == PayMethod.UPI && !pay.upiApp.isNullOrBlank()) " · ${pay.upiApp}" else ""
                h += kv(pen, "Mode", mode, t, x, yy + h, w)
                h += kv(pen, "Type", pay.kind.label, t, x, yy + h, w)
                if (pay.reference.isNotBlank()) h += kv(pen, "Reference", pay.reference, t, x, yy + h, w)
                if (pay.note.isNotBlank()) h += kv(pen, "Note", pay.note, t, x, yy + h, w, bold = false)
                h
            },
            { pen, x, yy, w ->
                var h = sectionLabel(pen, if (s.isQuote) "Quotation summary" else "Invoice summary", t, x, yy, w, s.accent) + 4f
                h += kv(pen, if (s.isQuote) "Quotation total" else "Invoice total", m(tt.grandTotal), t, x, yy + h, w)
                h += kv(pen, "Paid to date", m(paidToDate), t, x, yy + h, w, GREEN)
                h += 2f
                pen.line(x, yy + h, x + w, yy + h, RULE, 0.6f)
                h += 4f
                h += if (balanceAfter > 0) kv(pen, "Balance after this payment", m(balanceAfter), t, x, yy + h, w, RED)
                else kv(pen, "Balance after this payment", "FULLY PAID", t, x, yy + h, w, GREEN)
                h
            },
        )
        y += t.gap

        val fh = footer(Pen(null), s, t, 0f)
        footer(p, s, t, max(y + t.gap, pageH - fh))
    }

    /** GST state codes → names (for "Place of supply"). */
    private val GST_STATES = mapOf(
        "01" to "Jammu & Kashmir", "02" to "Himachal Pradesh", "03" to "Punjab", "04" to "Chandigarh",
        "05" to "Uttarakhand", "06" to "Haryana", "07" to "Delhi", "08" to "Rajasthan", "09" to "Uttar Pradesh",
        "10" to "Bihar", "11" to "Sikkim", "12" to "Arunachal Pradesh", "13" to "Nagaland", "14" to "Manipur",
        "15" to "Mizoram", "16" to "Tripura", "17" to "Meghalaya", "18" to "Assam", "19" to "West Bengal",
        "20" to "Jharkhand", "21" to "Odisha", "22" to "Chhattisgarh", "23" to "Madhya Pradesh", "24" to "Gujarat",
        "26" to "Dadra & Nagar Haveli and Daman & Diu", "27" to "Maharashtra", "29" to "Karnataka", "30" to "Goa",
        "31" to "Lakshadweep", "32" to "Kerala", "33" to "Tamil Nadu", "34" to "Puducherry",
        "35" to "Andaman & Nicobar Islands", "36" to "Telangana", "37" to "Andhra Pradesh", "38" to "Ladakh",
    )
}
