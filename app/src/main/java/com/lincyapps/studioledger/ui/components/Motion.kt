package com.lincyapps.studioledger.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Depth
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg
import com.lincyapps.studioledger.ui.theme.isNight
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ------------------------------------------------------------ reduced motion

/** True when the user turned animations off (Developer options / Accessibility "Remove animations"). */
@Composable
fun reducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)
    }
}

// ------------------------------------------------------------ press feedback

/**
 * Tap target with a spring scale-down on press and optional haptic tick.
 * Use instead of .clickable on cards/tiles. Keeps ripple and accessibility role.
 */
fun Modifier.pressable(
    onClickLabel: String? = null,
    haptic: Boolean = true,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val reduce = reducedMotion()
    val s by animateFloatAsState(if (pressed && !reduce) 0.97f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "press")
    val h = LocalHapticFeedback.current
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = source, indication = androidx.compose.material3.ripple(), role = role, onClickLabel = onClickLabel) {
            if (haptic) h.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/** Haptic helper for confirmations (save, issue, payment). */
@Composable
fun rememberHaptics(): Haptics {
    val h = LocalHapticFeedback.current
    return remember(h) { Haptics { h.performHapticFeedback(HapticFeedbackType.LongPress) } }
}

fun interface Haptics { fun confirm() }

// ------------------------------------------------------------ staggered entrance

/**
 * Fades and lifts an item in on first appearance, delayed by its index (capped) so lists cascade.
 * Pass a stable [key] so it doesn't replay on recomposition. Skipped when motion is reduced.
 */
fun Modifier.staggerIn(index: Int, key: Any = index): Modifier = composed {
    val reduce = reducedMotion()
    val progress = remember(key) { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(key) {
        if (!reduce && progress.value < 1f) {
            delay((index.coerceAtMost(8) * 45L))
            progress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
    }
    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 24.dp.toPx()
    }
}

// ------------------------------------------------------------ hero card

/**
 * The one focus card per screen: sindoor→maroon gradient, haldi glow, faint zari motif, coloured shadow.
 * Content should use Gradients.onHero / onHeroSoft colours.
 */
@Composable
fun HeroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    brush: Brush? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Studio.radius.hero)
    val b = brush ?: if (isNight()) Gradients.heroNight else Gradients.hero
    Box(
        modifier
            .fillMaxWidth()
            .shadow(Depth.heroElevation, shape, ambientColor = Depth.heroShadow, spotColor = Depth.heroShadow)
            .clip(shape)
            .background(b)
            .then(if (onClick != null) Modifier.pressable(onClickLabel, onClick = onClick) else Modifier),
    ) {
        Canvas(Modifier.matchParentSize()) {
            // haldi glow, top-right
            drawCircle(
                Brush.radialGradient(listOf(Gradients.glow.copy(alpha = 0.45f), Color.Transparent), center = Offset(size.width * 0.92f, size.height * 0.05f), radius = size.width * 0.6f),
                radius = size.width * 0.6f, center = Offset(size.width * 0.92f, size.height * 0.05f),
            )
            zariMotif(Offset(size.width * 0.88f, size.height * 0.82f), size.minDimension * 0.55f, Gradients.zari.copy(alpha = 0.16f))
        }
        content()
    }
}

/** Original rangoli/zari-like motif: concentric scalloped rings with dots. Decorative only. */
fun DrawScope.zariMotif(center: Offset, radius: Float, color: Color) {
    val stroke = Stroke(width = 1.4f * density)
    for (ring in 1..3) {
        val r = radius * ring / 3f
        drawCircle(color, r, center, style = stroke)
        val petals = 8 * ring
        val path = Path()
        for (i in 0..petals) {
            val a = (2 * PI * i / petals).toFloat()
            val x = center.x + cos(a) * r
            val y = center.y + sin(a) * r
            if (i == 0) path.moveTo(x, y)
            else {
                val mid = (2 * PI * (i - 0.5) / petals).toFloat()
                path.quadraticTo(center.x + cos(mid) * (r + radius / 9f), center.y + sin(mid) * (r + radius / 9f), x, y)
            }
            drawCircle(color, 1.8f * density, Offset(center.x + cos(a) * (r - radius / 14f), center.y + sin(a) * (r - radius / 14f)))
        }
        drawPath(path, color, style = stroke)
    }
}

// ------------------------------------------------------------ accents

/** Rounded square icon tile tinted by a category/occasion accent. */
@Composable
fun AccentTile(icon: ImageVector, accent: Accent, modifier: Modifier = Modifier, size: Dp = Studio.size.avatar) {
    Box(modifier.size(size).clip(RoundedCornerShape(Studio.radius.tile)).background(accent.bg()), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = accent.fg(), modifier = Modifier.size(size * 0.5f))
    }
}

/** Thin coloured spine on the leading edge of a row/card (occasion / category colour). */
@Composable
fun AccentSpine(accent: Accent, modifier: Modifier = Modifier) {
    Box(modifier.width(Studio.size.statusBar).fillMaxHeight().clip(RoundedCornerShape(Studio.radius.pill)).background(accent.fg()))
}

// ------------------------------------------------------------ empty-state illustration

/**
 * Original spot illustration: gradient blob, zari ring, icon and two sparkles.
 * Used for empty states and onboarding so they feel designed, not blank.
 */
@Composable
fun SpotIllustration(icon: ImageVector, accent: Accent, modifier: Modifier = Modifier, size: Dp = 132.dp) {
    val fg = accent.fg()
    val bg = accent.bg()
    val gold = Gradients.zari
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2, this.size.height / 2)
            drawCircle(bg, this.size.minDimension * 0.46f, c)
            zariMotif(c, this.size.minDimension * 0.44f, fg.copy(alpha = 0.22f))
            fun sparkle(o: Offset, r: Float, col: Color) {
                val p = Path().apply {
                    moveTo(o.x, o.y - r); quadraticTo(o.x, o.y, o.x + r, o.y); quadraticTo(o.x, o.y, o.x, o.y + r)
                    quadraticTo(o.x, o.y, o.x - r, o.y); quadraticTo(o.x, o.y, o.x, o.y - r); close()
                }
                drawPath(p, col)
            }
            sparkle(Offset(this.size.width * 0.82f, this.size.height * 0.2f), 9f * density, gold)
            sparkle(Offset(this.size.width * 0.16f, this.size.height * 0.78f), 6f * density, fg.copy(alpha = 0.7f))
        }
        Box(Modifier.size(size * 0.42f).clip(CircleShape).background(fg), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.22f))
        }
    }
}

/** Empty state with illustration, title, one-line hint and a primary action. */
@Composable
fun IllustratedEmpty(icon: ImageVector, accent: Accent, title: String, hint: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(horizontal = Studio.space.xxl, vertical = Studio.space.xl), horizontalAlignment = Alignment.CenterHorizontally) {
        SpotIllustration(icon, accent)
        Spacer(Modifier.height(Studio.space.md))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Studio.space.xs))
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) { Spacer(Modifier.height(Studio.space.lg)); action() }
    }
}

// ------------------------------------------------------------ success moment

/**
 * A short celebratory overlay after the main action (bill issued, payment saved):
 * gold sparks burst around a check that pops in with a spring. Auto-dismisses.
 * Announced to TalkBack via a live region. With reduced motion it shows the check only.
 */
@Composable
fun SuccessBurst(message: String, visible: Boolean, onDone: () -> Unit) {
    if (!visible) return
    val reduce = reducedMotion()
    val haptics = rememberHaptics()
    val done by rememberUpdatedState(onDone)
    val pop = remember { Animatable(if (reduce) 1f else 0f) }
    val burst = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) {
        haptics.confirm()
        if (!reduce) {
            pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
        }
        delay(if (reduce) 900 else 1000)
        done()
    }
    LaunchedEffect(Unit) { if (!reduce) burst.animateTo(1f, tween(900, easing = LinearEasing)) }
    val sparkColors = listOf(Gradients.zari, Gradients.glow, Color(0xFFFF8FA6), Color.White)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f * (1f - burst.value * 0.3f))).clickable(enabled = false) {}
            .semantics { liveRegion = LiveRegionMode.Polite; contentDescription = message },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(260.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            val t = burst.value
            for (i in 0 until 18) {
                val a = (2 * PI * i / 18 + i * 0.3).toFloat()
                val dist = size.minDimension * (0.18f + 0.32f * t) * (0.8f + (i % 3) * 0.12f)
                val alpha = (1f - t).coerceIn(0f, 1f)
                drawCircle(sparkColors[i % sparkColors.size].copy(alpha = alpha), (5f - 2f * t) * density, Offset(c.x + cos(a) * dist, c.y + sin(a) * dist))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(88.dp).scale(pop.value).shadow(Depth.heroElevation, CircleShape, ambientColor = Depth.heroShadow, spotColor = Depth.heroShadow)
                    .clip(CircleShape).background(Gradients.hero),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(44.dp)) }
            Spacer(Modifier.height(Studio.space.md))
            Box(Modifier.clip(RoundedCornerShape(Studio.radius.pill)).background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(horizontal = Studio.space.lg, vertical = Studio.space.xs)) {
                Text(message, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

// ------------------------------------------------------------ swipe actions

data class SwipeAction(val label: String, val icon: ImageVector, val accent: Accent, val onTrigger: () -> Unit)

/**
 * Row that reveals an action when swiped. The row springs back after triggering (nothing is deleted by a swipe).
 * [start] = swipe right, [end] = swipe left. Every swipe action must also exist as a visible button elsewhere
 * (swipes are shortcuts, not the only way).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeRow(start: SwipeAction? = null, end: SwipeAction? = null, content: @Composable () -> Unit) {
    val h = LocalHapticFeedback.current
    val startA by rememberUpdatedState(start)
    val endA by rememberUpdatedState(end)
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { v ->
            when (v) {
                SwipeToDismissBoxValue.StartToEnd -> { startA?.let { h.performHapticFeedback(HapticFeedbackType.LongPress); it.onTrigger() } }
                SwipeToDismissBoxValue.EndToStart -> { endA?.let { h.performHapticFeedback(HapticFeedbackType.LongPress); it.onTrigger() } }
                else -> {}
            }
            false // always spring back
        },
        positionalThreshold = { it * 0.35f },
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = start != null,
        enableDismissFromEndToStart = end != null,
        backgroundContent = {
            val dir = state.dismissDirection
            val a = if (dir == SwipeToDismissBoxValue.StartToEnd) start else if (dir == SwipeToDismissBoxValue.EndToStart) end else null
            if (a != null) {
                Row(
                    Modifier.fillMaxSize().background(a.accent.fg()).padding(horizontal = Studio.space.xl),
                    horizontalArrangement = if (dir == SwipeToDismissBoxValue.StartToEnd) androidx.compose.foundation.layout.Arrangement.Start else androidx.compose.foundation.layout.Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(a.icon, null, tint = Color.White)
                    Spacer(Modifier.width(Studio.space.xs))
                    Text(a.label, color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        },
    ) { content() }
}
