package com.lincyapps.studioledger.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as ACanvas
import android.graphics.Color as AColor
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.lincyapps.studioledger.ui.theme.Studio
import java.io.File
import kotlin.math.max
import kotlin.math.min

/** Ink colour for signatures on paper (deep blue-black, like a pen). */
private const val SIGNATURE_INK = 0xFF1B2A4A.toInt()

/**
 * Bottom sheet with a finger-drawing pad. Saves a tightly cropped, transparent PNG via [onSave].
 * [title] e.g. "Draw your signature" or "Client signature".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignaturePadSheet(title: String, hint: String, onDismiss: () -> Unit, onSave: (Bitmap) -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val strokePx = with(LocalDensity.current) { 3.dp.toPx() }
    val ink = Color(SIGNATURE_INK)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(horizontal = Studio.space.gutter).navigationBarsPadding().padding(bottom = Studio.space.md)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(Studio.space.sm))
            Box(
                Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(Studio.radius.card)).background(Color.White)
                    .semantics { contentDescription = "Signature area. Draw with your finger." }
                    .onSizeChanged { size = it }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { current = listOf(it) },
                            onDrag = { ch, _ -> current = current + ch.position },
                            onDragEnd = { if (current.size > 1) strokes.add(current); current = emptyList() },
                            onDragCancel = { current = emptyList() },
                        )
                    },
            ) {
                Canvas(Modifier.matchParentSize()) {
                    // baseline guide
                    drawLine(Color(0x22000000), Offset(size.width * 0.06f, size.height * 0.75f), Offset(size.width * 0.94f, size.height * 0.75f), 1.5f)
                    (strokes + listOf(current)).forEach { pts ->
                        if (pts.size > 1) {
                            val p = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                            drawPath(p, ink, style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
                if (strokes.isEmpty() && current.isEmpty()) {
                    Text("Sign here", color = Color(0x55000000), style = MaterialTheme.typography.titleMedium, modifier = Modifier.align(Alignment.Center))
                }
            }
            Spacer(Modifier.height(Studio.space.sm))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { strokes.clear() }, enabled = strokes.isNotEmpty()) { Text("Clear") }
                TextButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }, enabled = strokes.isNotEmpty()) { Text("Undo") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
            Button(
                enabled = strokes.isNotEmpty(), onClick = { renderSignature(strokes, strokePx)?.let(onSave) },
                modifier = Modifier.fillMaxWidth().height(Studio.size.fab),
            ) { Text("Use this signature") }
        }
    }
}

/** Renders strokes into a transparent bitmap cropped to the ink, at 2x for sharp printing. */
fun renderSignature(strokes: List<List<Offset>>, strokePx: Float): Bitmap? {
    val all = strokes.flatten()
    if (all.isEmpty()) return null
    val pad = strokePx * 2
    val minX = all.minOf { it.x } - pad; val minY = all.minOf { it.y } - pad
    val maxX = all.maxOf { it.x } + pad; val maxY = all.maxOf { it.y } + pad
    val scale = 2f
    val w = max(1, ((maxX - minX) * scale).toInt()); val h = max(1, ((maxY - minY) * scale).toInt())
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = ACanvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = SIGNATURE_INK; style = Paint.Style.STROKE; strokeWidth = strokePx * scale
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    strokes.forEach { pts ->
        val p = android.graphics.Path()
        pts.forEachIndexed { i, o ->
            val x = (o.x - minX) * scale; val y = (o.y - minY) * scale
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        c.drawPath(p, paint)
    }
    return bmp
}

/**
 * Turns a photo of a signature on paper into clean ink on transparency:
 * light (paper) pixels become transparent, darker pixels become pen ink with alpha by darkness.
 */
fun cleanSignaturePhoto(src: Bitmap): Bitmap {
    val w = src.width; val h = src.height
    val px = IntArray(w * h)
    src.getPixels(px, 0, w, 0, 0, w, h)
    // paper brightness estimate: 90th percentile of luma
    val lumas = IntArray(256)
    for (c in px) lumas[((AColor.red(c) * 299 + AColor.green(c) * 587 + AColor.blue(c) * 114) / 1000)]++
    var acc = 0; var paper = 255
    for (l in 255 downTo 0) { acc += lumas[l]; if (acc >= px.size / 10) { paper = l; break } }
    val ink = paper - 70
    for (i in px.indices) {
        val c = px[i]
        val l = (AColor.red(c) * 299 + AColor.green(c) * 587 + AColor.blue(c) * 114) / 1000
        val a = when {
            l >= paper - 25 -> 0
            l <= ink -> 255
            else -> ((paper - 25 - l) * 255 / max(1, paper - 25 - ink))
        }
        px[i] = (min(255, a) shl 24) or (SIGNATURE_INK and 0x00FFFFFF)
    }
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    out.setPixels(px, 0, w, 0, 0, w, h)
    return out
}

fun saveSignaturePng(bmp: Bitmap, file: File): String? = runCatching {
    file.parentFile?.mkdirs()
    val tmp = File(file.parentFile, file.name + ".tmp")
    tmp.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    if (!tmp.renameTo(file)) { tmp.copyTo(file, overwrite = true); tmp.delete() }
    file.absolutePath
}.getOrNull()
