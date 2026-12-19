package com.lincyapps.studioledger.ui.more

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/** Short toast helper. */
internal fun Context.toast(msg: String, long: Boolean = false) =
    Toast.makeText(this, msg, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()

/** Indian states / UTs with their 2-digit GST state codes. */
internal val INDIAN_STATES: List<Pair<String, String>> = listOf(
    "01" to "Jammu and Kashmir", "02" to "Himachal Pradesh", "03" to "Punjab", "04" to "Chandigarh",
    "05" to "Uttarakhand", "06" to "Haryana", "07" to "Delhi", "08" to "Rajasthan", "09" to "Uttar Pradesh",
    "10" to "Bihar", "11" to "Sikkim", "12" to "Arunachal Pradesh", "13" to "Nagaland", "14" to "Manipur",
    "15" to "Mizoram", "16" to "Tripura", "17" to "Meghalaya", "18" to "Assam", "19" to "West Bengal",
    "20" to "Jharkhand", "21" to "Odisha", "22" to "Chhattisgarh", "23" to "Madhya Pradesh", "24" to "Gujarat",
    "26" to "Dadra and Nagar Haveli and Daman and Diu", "27" to "Maharashtra", "29" to "Karnataka", "30" to "Goa",
    "31" to "Lakshadweep", "32" to "Kerala", "33" to "Tamil Nadu", "34" to "Puducherry",
    "35" to "Andaman and Nicobar Islands", "36" to "Telangana", "37" to "Andhra Pradesh", "38" to "Ladakh",
)

internal fun stateNameFor(code: String): String? = INDIAN_STATES.firstOrNull { it.first == code }?.second

internal val GSTIN_REGEX = Regex("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$")

/**
 * Copy a picked image into [dir]/[fileName] as PNG, downscaled so the longest side is at most [maxPx].
 * Returns the absolute path, or null on failure. Runs on IO.
 */
internal suspend fun importBrandImage(context: Context, uri: Uri, dir: File, fileName: String, maxPx: Int = 600): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val cr = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return@runCatching null
            val longest = max(decoded.width, decoded.height)
            val scaled = if (longest > maxPx) {
                val f = maxPx.toFloat() / longest
                Bitmap.createScaledBitmap(decoded, (decoded.width * f).roundToInt().coerceAtLeast(1), (decoded.height * f).roundToInt().coerceAtLeast(1), true)
            } else decoded
            dir.mkdirs()
            val out = File(dir, fileName)
            val tmp = File(dir, "$fileName.tmp")
            tmp.outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (!tmp.renameTo(out)) { tmp.copyTo(out, overwrite = true); tmp.delete() }
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            out.absolutePath
        }.getOrNull()
    }

/** Loads a bitmap from an absolute file path off the main thread. [stamp] forces a reload when the file changes. */
@Composable
internal fun rememberFileBitmap(path: String?, stamp: Any? = null): ImageBitmap? {
    val bmp by produceState<ImageBitmap?>(null, path, stamp) {
        value = if (path.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching { val f = File(path); if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null }.getOrNull()
        }
    }
    return bmp
}

/** Rupees with 2 decimals, no grouping, for CSV/plain output. */
internal fun rupees2(paise: Long): String {
    val neg = paise < 0
    val a = Math.abs(paise)
    return (if (neg) "-" else "") + (a / 100).toString() + "." + (a % 100).toString().padStart(2, '0')
}

/** Small tinted rounded icon tile used in list rows. */
@Composable
internal fun IconTile(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.primary, size: Int = 40) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size((size * 0.55f).dp)) }
}

/** Uppercase small group label. */
@Composable
internal fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
    )
}

/** A label + supporting text block used in settings rows. */
@Composable
internal fun RowTexts(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (!subtitle.isNullOrBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Horizontal row with spacing; small convenience. */
@Composable
internal fun HRow(modifier: Modifier = Modifier, gap: Int = 12, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap.dp), verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
internal fun HSpace(w: Int) = Spacer(Modifier.width(w.dp))
