package com.lincyapps.studioledger.ui.bookings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.ui.components.reducedMotion
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.data.ExpenseCategory
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.bookingStatusColor
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg

/* Shared "Wedding night" building blocks for the booking screens. */

/** Accent for an expense category (kept local so the bookings screens colour-code expenses consistently). */
internal fun expenseAccent(c: ExpenseCategory): Accent = when (c) {
    ExpenseCategory.KIT -> Accents.rose
    ExpenseCategory.TRAVEL -> Accents.peacock
    ExpenseCategory.ASSISTANT -> Accents.plum
    ExpenseCategory.STAY -> Accents.haldi
    ExpenseCategory.MARKETING -> Accents.clay
    ExpenseCategory.RENT -> Accents.slate
    ExpenseCategory.OTHER -> Accents.slate
}

/** White 18 dp card on Paper, no border. */
@Composable
internal fun WhiteCard(modifier: Modifier = Modifier, padding: Dp = Studio.space.md, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card).padding(padding),
        content = content,
    )
}

/**
 * Gloock section title with optional meta and action, like Home. Title and meta stack in a column so
 * neither is squeezed to an ellipsis by the action at 320 dp / 200% font scale.
 */
@Composable
internal fun SectionTitle(title: String, modifier: Modifier = Modifier, meta: String? = null, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().heightIn(min = Studio.space.touch), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            if (meta != null) {
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (action != null) TextButton(onClick = onAction, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text(action, maxLines = 1) }
    }
}

@Composable
internal fun StatusDot(color: Color, size: Dp = Studio.space.xs) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

/** Small accent tile + quiet one-liner for empty sub-sections. */
@Composable
internal fun QuietLine(icon: ImageVector, accent: Accent, text: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AccentTile(icon, accent, size = Studio.size.chip)
        Spacer(Modifier.width(Studio.space.sm))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
    }
}

/**
 * Agenda card in the Home "TodayCard" style: an occasion-coloured time block, the client and occasion,
 * a status pill, and quick call / WhatsApp buttons.
 */
@Composable
internal fun AgendaCard(item: AgendaItem, onClick: () -> Unit, modifier: Modifier = Modifier, showDate: Boolean = false) {
    val ctx = LocalContext.current
    val e = item.event
    val accent = Accents.occasion(e.occasion)
    val cancelled = item.booking.status == BookingStatus.CANCELLED
    val name = item.client?.name ?: "Unknown client"
    val time = Dates.time(e.startMin)
    Row(
        modifier.fillMaxWidth().heightIn(min = Studio.size.rowMin)
            .clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card)
            .pressable(onClickLabel = "Open booking", onClick = onClick)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(Studio.size.timeColumn + Studio.space.md).fillMaxHeight().background(accent.bg()),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = Studio.space.xs, vertical = Studio.space.sm)) {
                if (showDate) {
                    BasicText(
                        Dates.short(e.date),
                        style = MaterialTheme.typography.labelSmall.copy(color = accent.fg(), textAlign = TextAlign.Center),
                        maxLines = 1, softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = MaterialTheme.typography.labelSmall.fontSize),
                    )
                }
                // Auto-sizes so "10:30" never clips or wraps in the time block at 200% font scale.
                BasicText(
                    time.substringBefore(" ").ifBlank { "All" },
                    style = Studio.type.figureM.copy(color = accent.fg(), textAlign = TextAlign.Center),
                    maxLines = 1, softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = MaterialTheme.typography.labelMedium.fontSize, maxFontSize = Studio.type.figureM.fontSize),
                )
                BasicText(
                    time.substringAfter(" ", "").ifBlank { "day" },
                    style = MaterialTheme.typography.labelSmall.copy(color = accent.fg(), textAlign = TextAlign.Center),
                    maxLines = 1, softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = MaterialTheme.typography.labelSmall.fontSize),
                )
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = Studio.space.sm, vertical = Studio.space.sm)) {
            Text(
                name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                color = if (cancelled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            val sub = listOf(e.occasion, e.packageName).filter { it.isNotBlank() }.joinToString(" · ")
            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (e.venue.isNotBlank() || e.peopleCount > 1) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Studio.space.xxs)) {
                    if (e.venue.isNotBlank()) {
                        Icon(Icons.Outlined.Place, null, Modifier.size(Studio.size.iconSmall * 0.8f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(e.venue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    }
                    if (e.peopleCount > 1) {
                        Icon(Icons.Outlined.Groups, null, Modifier.size(Studio.size.iconSmall * 0.8f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${e.peopleCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            StatusPill(item.booking.status.label, bookingStatusColor(item.booking.status), Modifier.padding(top = Studio.space.xxs))
        }
        val phone = item.client?.phone.orEmpty()
        if (phone.isNotBlank()) {
            Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                IconButton(onClick = { Share.call(ctx, phone) }) { Icon(Icons.Outlined.Call, "Call $name", tint = MaterialTheme.colorScheme.primary) }
                IconButton(onClick = { Share.whatsappText(ctx, phone, "Hi ${firstName(item.client)}, ") }) {
                    Icon(Icons.AutoMirrored.Outlined.Chat, "Message $name on WhatsApp", tint = Studio.colors.paid)
                }
            }
        }
    }
}

/**
 * Live money total that shrinks to fit its width (₹99,99,99,999 at 320 dp / 200% font) instead of clipping,
 * and slides when the value changes unless animations are off.
 */
@Composable
internal fun FitMoney(paise: Long, style: TextStyle, color: Color, modifier: Modifier = Modifier, minSize: TextUnit = 14.sp, textAlign: TextAlign = TextAlign.Start) {
    val reduce = reducedMotion()
    AnimatedContent(
        targetState = paise, modifier = modifier,
        transitionSpec = {
            if (reduce) EnterTransition.None togetherWith ExitTransition.None
            else {
                val up = targetState > initialState
                (slideInVertically { if (up) it / 2 else -it / 2 } + fadeIn()) togetherWith (slideOutVertically { if (up) -it / 2 else it / 2 } + fadeOut())
            }
        },
        label = "fitMoney",
    ) { v ->
        BasicText(
            Money.format(v),
            style = style.merge(MoneyStyle).copy(color = color, textAlign = textAlign),
            maxLines = 1, softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = minSize, maxFontSize = style.fontSize),
        )
    }
}
