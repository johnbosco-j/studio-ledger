package com.lincyapps.studioledger.ui.clients

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.lincyapps.studioledger.data.LookPhoto
import com.lincyapps.studioledger.data.PhotoConsent
import com.lincyapps.studioledger.data.PhotoTag
import com.lincyapps.studioledger.data.Repository
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.fg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId

// ---------------- bitmap loading (downsampled, cached) ----------------

private object PhotoCache {
    // ~24 MB of decoded bitmaps
    private val cache = object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            runCatching { value.asAndroidBitmap().allocationByteCount }.getOrDefault(value.width * value.height * 4)
    }
    fun get(key: String): ImageBitmap? = cache.get(key)
    fun put(key: String, v: ImageBitmap) { cache.put(key, v) }
}

/** Loading state for a stored photo. [Missing] covers a record whose file was deleted or can't be decoded. */
private sealed interface PhotoLoad {
    data object Loading : PhotoLoad
    data object Missing : PhotoLoad
    data class Ready(val bitmap: ImageBitmap) : PhotoLoad
}

/**
 * Decodes [file] so its longer side is roughly [reqPx] (power-of-two inSampleSize). Call off the main thread.
 * Thumbnails use RGB_565 to halve memory. Returns null if the file is gone or unreadable.
 */
private fun decodeSampled(file: File, reqPx: Int, thumb: Boolean): ImageBitmap? = runCatching {
    if (!file.isFile) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    val target = reqPx.coerceAtLeast(1)
    while (longest / (sample * 2) >= target) sample *= 2
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sample
        if (thumb) inPreferredConfig = Bitmap.Config.RGB_565
    }
    BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
}.getOrNull()

@Composable
private fun rememberPhoto(file: File, reqPx: Int, thumb: Boolean = false): PhotoLoad {
    val key = file.name + "@" + reqPx + if (thumb) "t" else ""
    val state by produceState<PhotoLoad>(PhotoCache.get(key)?.let { PhotoLoad.Ready(it) } ?: PhotoLoad.Loading, key) {
        if (value !is PhotoLoad.Ready) {
            val bmp = withContext(Dispatchers.IO) { decodeSampled(file, reqPx, thumb)?.also { PhotoCache.put(key, it) } }
            value = if (bmp != null) PhotoLoad.Ready(bmp) else PhotoLoad.Missing
        }
    }
    return state
}

private fun photoAccent(tag: PhotoTag): Accent = when (tag) {
    PhotoTag.REFERENCE -> Accents.peacock
    PhotoTag.TRIAL -> Accents.haldi
    PhotoTag.FINAL -> Accents.sindoor
    PhotoTag.BEFORE_AFTER -> Accents.plum
    PhotoTag.OTHER -> Accents.slate
}

internal fun consentAccent(c: PhotoConsent): Accent = when (c) {
    PhotoConsent.YES -> Accents.mehendi
    PhotoConsent.PRIVATE -> Accents.haldi
    PhotoConsent.NO -> Accents.sindoor
    PhotoConsent.ASK -> Accents.slate
}

/** Small consent label shown next to the gallery and in the viewer. */
@Composable
internal fun ConsentLabel(c: PhotoConsent, modifier: Modifier = Modifier) {
    val text = when (c) {
        PhotoConsent.YES -> "OK to post"
        PhotoConsent.PRIVATE -> "Private only"
        PhotoConsent.NO -> "No photos"
        PhotoConsent.ASK -> "Consent not asked"
    }
    StatusPill(text, consentAccent(c).fg(), modifier)
}

// ---------------- grid ----------------

/**
 * Private look photos, 3 per row, emitted as one LazyColumn item per row so only visible rows are
 * composed and decoded (a client with hundreds of photos stays light on memory).
 */
internal fun LazyListScope.photoGridItems(repo: Repository, photos: List<LookPhoto>, onOpen: (LookPhoto) -> Unit) {
    val rows = photos.chunked(3)
    itemsIndexed(rows, key = { _, chunk -> "ph-" + chunk.first().id }) { row, chunk ->
        PhotoGridRow(repo, chunk, row, onOpen)
    }
}

@Composable
private fun PhotoGridRow(repo: Repository, chunk: List<LookPhoto>, row: Int, onOpen: (LookPhoto) -> Unit) {
    val density = LocalDensity.current
    val widthDp = LocalConfiguration.current.screenWidthDp.coerceAtMost(Studio.space.maxContent.value.toInt())
    val cellPx = with(density) { (widthDp / 3).coerceAtLeast(96).dp.roundToPx() }
    Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
        chunk.forEachIndexed { col, p ->
            PhotoThumb(repo, p, cellPx, Modifier.weight(1f).staggerIn(row * 3 + col, p.id)) { onOpen(p) }
        }
        repeat(3 - chunk.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun PhotoThumb(repo: Repository, p: LookPhoto, reqPx: Int, modifier: Modifier, onClick: () -> Unit) {
    val load = rememberPhoto(repo.photoFile(p), reqPx, thumb = true)
    val desc = listOf("${p.tag.label} photo", dateOf(p.createdAt), if (load is PhotoLoad.Missing) "file missing" else "")
        .filter { it.isNotBlank() }.joinToString(", ")
    Box(
        modifier.aspectRatio(1f).clip(RoundedCornerShape(Studio.radius.tile)).background(MaterialTheme.colorScheme.surfaceVariant)
            .pressable(onClickLabel = "Open photo", onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        when (load) {
            is PhotoLoad.Ready -> Image(load.bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            PhotoLoad.Loading -> CircularProgressIndicator(Modifier.size(Studio.size.icon), strokeWidth = Studio.size.hairline * 2)
            PhotoLoad.Missing -> Icon(Icons.Outlined.BrokenImage, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(Modifier.align(Alignment.BottomStart).padding(Studio.space.xxs)) {
            Surface(shape = RoundedCornerShape(Studio.radius.pill), color = Color.Black.copy(alpha = 0.55f)) {
                Text(
                    p.tag.label, style = Studio.type.pill, color = Color.White, maxLines = 1,
                    modifier = Modifier.padding(horizontal = Studio.space.xs, vertical = Studio.space.xxs / 2),
                )
            }
        }
    }
}

private fun dateOf(millis: Long): String =
    if (millis <= 0) "" else Dates.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay())

// ---------------- add flow ----------------

/** After picking, choose a tag for the batch; then the import runs on IO with a progress indicator. */
@Composable
internal fun PhotoTagDialog(count: Int, onDismiss: () -> Unit, onSave: (PhotoTag) -> Unit) {
    var tag by remember { mutableStateOf(PhotoTag.FINAL) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (count == 1) "Tag this photo" else "Tag $count photos") },
        text = {
            Column {
                Text("Photos stay private on this phone.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Studio.space.sm))
                ChoiceChips(PhotoTag.entries, tag, { it.label }, { tag = it })
            }
        },
        confirmButton = { TextButton(onClick = { onSave(tag) }) { Text(if (count == 1) "Save photo" else "Save $count photos") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Blocking progress dialog while photos are copied in. */
@Composable
internal fun PhotoImportProgress(done: Int, total: Int) {
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(shape = RoundedCornerShape(Studio.radius.card), color = Studio.colors.card) {
            Row(Modifier.padding(Studio.space.xl), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(progress = { if (total == 0) 0f else done.toFloat() / total })
                Spacer(Modifier.width(Studio.space.md))
                Text("Saving photos… $done of $total", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f, fill = false))
            }
        }
    }
}

// ---------------- viewer ----------------

/** Copies the photo into cache/share and opens the share sheet (image/jpeg via FileProvider). */
private suspend fun sharePhoto(ctx: Context, file: File) {
    if (!withContext(Dispatchers.IO) { file.isFile }) {
        Toast.makeText(ctx, "This photo's file is missing, so it can't be shared. Delete it and add it again.", Toast.LENGTH_LONG).show()
        return
    }
    val out = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
            val dest = File(dir, "look-" + file.name)
            file.copyTo(dest, overwrite = true)
            dest
        }.getOrNull()
    }
    if (out == null) {
        Toast.makeText(ctx, "Couldn't prepare the photo. Free up some space and try again.", Toast.LENGTH_SHORT).show()
        return
    }
    val uri: Uri = runCatching { FileProvider.getUriForFile(ctx, ctx.packageName + ".files", out) }.getOrElse {
        Toast.makeText(ctx, "Couldn't share this photo. Try again.", Toast.LENGTH_SHORT).show()
        return
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        ctx.startActivity(Intent.createChooser(send, "Share photo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(ctx, "No app found to share photos", Toast.LENGTH_SHORT).show()
    }
}

/** Full-screen viewer with pinch-zoom, tag, products and note editing, share and delete. */
@Composable
internal fun PhotoViewer(repo: Repository, photo: LookPhoto, consent: PhotoConsent, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val reqPx = with(density) { LocalConfiguration.current.screenHeightDp.coerceAtLeast(640).toDp().roundToPx() }
    val load = rememberPhoto(repo.photoFile(photo), reqPx)
    var tag by remember(photo.id) { mutableStateOf(photo.tag) }
    var products by remember(photo.id) { mutableStateOf(photo.productsUsed) }
    var note by remember(photo.id) { mutableStateOf(photo.note) }
    var confirmDelete by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val dirty = tag != photo.tag || products != photo.productsUsed || note != photo.note

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black)) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Studio.space.xxs), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Close photo", tint = Color.White) }
                Column(Modifier.weight(1f)) {
                    Text(photo.tag.label, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    dateOf(photo.createdAt).takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
                    }
                }
                IconButton(onClick = { scope.launch { sharePhoto(ctx, repo.photoFile(photo)) } }, enabled = load !is PhotoLoad.Missing) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share photo", tint = if (load is PhotoLoad.Missing) Color.White.copy(alpha = 0.38f) else Color.White)
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete photo", tint = Color.White)
                }
            }
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .pointerInput(photo.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            offset = if (scale == 1f) Offset.Zero else offset + pan
                        }
                    }
                    .pointerInput(photo.id) {
                        detectTapGestures(onDoubleTap = { if (scale > 1f) { scale = 1f; offset = Offset.Zero } else scale = 2.5f })
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (load is PhotoLoad.Ready) {
                    Image(
                        load.bitmap, contentDescription = "${photo.tag.label} photo. Pinch or double-tap to zoom.",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y
                        },
                    )
                } else if (load is PhotoLoad.Missing) {
                    Column(Modifier.padding(Studio.space.xl), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.BrokenImage, contentDescription = null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(Studio.size.icon * 2))
                        Spacer(Modifier.height(Studio.space.sm))
                        Text("Photo file missing", style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center)
                        Text(
                            "It may have been removed from this phone. Delete this entry, then add the photo again.",
                            style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.75f), textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    CircularProgressIndicator(color = Color.White)
                }
            }
            Surface(
                color = Studio.colors.card,
                shape = RoundedCornerShape(topStart = Studio.radius.sheet, topEnd = Studio.radius.sheet),
            ) {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = Studio.size.chart * 2).verticalScroll(rememberScrollState())
                        .navigationBarsPadding().padding(Studio.space.md),
                    verticalArrangement = Arrangement.spacedBy(Studio.space.xs),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Details", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        ConsentLabel(consent)
                    }
                    ChoiceChips(PhotoTag.entries, tag, { it.label }, { tag = it })
                    Field(products, { products = it }, "Products used", singleLine = false, placeholder = "Foundation, lipstick, lashes…")
                    Field(note, { note = it }, "Note", singleLine = false)
                    Button(
                        onClick = {
                            repo.updatePhoto(photo.copy(tag = tag, productsUsed = products.trim(), note = note.trim()))
                            Toast.makeText(ctx, "Photo details saved", Toast.LENGTH_SHORT).show()
                        },
                        enabled = dirty,
                        modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch),
                    ) { Text("Save details") }
                }
            }
        }
        if (confirmDelete) {
            ConfirmDialog(
                title = "Delete this photo?", text = "It will be removed from this phone. You can't undo this.",
                confirm = "Delete", destructive = true,
                onDismiss = { confirmDelete = false },
                onConfirm = { onDismiss(); repo.deletePhoto(photo.id) },
            )
        }
    }
}
