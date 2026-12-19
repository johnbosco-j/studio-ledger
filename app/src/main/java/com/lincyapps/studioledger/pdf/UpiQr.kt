package com.lincyapps.studioledger.pdf

import android.graphics.Bitmap
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** Builds a scannable UPI payment QR on the phone (no internet). */
object UpiQr {
    /** upi://pay link. [amountPaise] null = payer enters the amount. */
    fun link(upiId: String, payeeName: String, amountPaise: Long?, note: String?): String {
        val b = StringBuilder("upi://pay?pa=").append(Uri.encode(upiId.trim(), "@."))
        if (payeeName.isNotBlank()) b.append("&pn=").append(Uri.encode(payeeName.trim()))
        if (amountPaise != null && amountPaise > 0) b.append("&am=").append("%d.%02d".format(amountPaise / 100, amountPaise % 100))
        b.append("&cu=INR")
        if (!note.isNullOrBlank()) b.append("&tn=").append(Uri.encode(note.take(40)))
        return b.toString()
    }

    fun bitmap(content: String, sizePx: Int = 480): Bitmap? = runCatching {
        val hints = mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
        val m = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val px = IntArray(m.width * m.height)
        for (y in 0 until m.height) for (x in 0 until m.width) px[y * m.width + x] = if (m.get(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        Bitmap.createBitmap(px, m.width, m.height, Bitmap.Config.ARGB_8888)
    }.getOrNull()
}
