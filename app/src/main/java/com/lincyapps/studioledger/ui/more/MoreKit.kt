package com.lincyapps.studioledger.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.lincyapps.studioledger.data.ExpenseCategory
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg

/*
 * Bold v2 building blocks shared by the More-tab screens (white 18 dp cards on Paper, AccentTiles,
 * Gloock section titles). Kept here so the shared component files stay untouched.
 */

/** White 18 dp card on Paper, no border. Pressable when [onClick] is set. */
@Composable
internal fun WhiteCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Studio.radius.card))
            .background(Studio.colors.card)
            .then(if (onClick != null) Modifier.pressable(onClickLabel, onClick = onClick) else Modifier),
        content = content,
    )
}

/** Gloock section title over a white card with 16 dp padding. */
@Composable
internal fun TitledCard(title: String, action: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    SectionTitle(title, action = action)
    WhiteCard { Column(Modifier.padding(Studio.space.md), content = content) }
}

/** Gloock section title with optional meta text and trailing action. */
@Composable
internal fun SectionTitle(title: String, modifier: Modifier = Modifier, meta: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(top = Studio.space.xl, bottom = Studio.space.xs).heightIn(min = Studio.space.touch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            if (meta != null) Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (action != null) action()
    }
}

/** A tappable settings row: accent tile, title, subtitle, optional badge, chevron. */
@Composable
internal fun NavTile(icon: ImageVector, accent: Accent, title: String, subtitle: String?, badge: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = Studio.size.rowMin)
            .pressable(onClickLabel = "Open $title", onClick = onClick)
            .padding(horizontal = Studio.space.md, vertical = Studio.space.sm)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccentTile(icon, accent)
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (badge != null) {
            Spacer(Modifier.width(Studio.space.xs))
            CountBadge(badge, accent)
        }
        Spacer(Modifier.width(Studio.space.xxs))
        Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Small accent pill with a count or a word. */
@Composable
internal fun CountBadge(text: String, accent: Accent, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(Studio.radius.pill)).background(accent.bg())
            .padding(horizontal = Studio.space.xs, vertical = Studio.space.xxs),
    ) { Text(text, style = Studio.type.pill, color = accent.fg()) }
}

/** Hairline between rows inside one card, indented past the tile. */
@Composable
internal fun TileDivider() = HorizontalDivider(
    Modifier.padding(start = Studio.space.md + Studio.size.avatar + Studio.space.sm),
    thickness = Studio.size.hairline, color = MaterialTheme.colorScheme.outlineVariant,
)

/** Whole-row switch (one tap target, announced as a switch). */
@Composable
internal fun SwitchTile(title: String, subtitle: String?, checked: Boolean, icon: ImageVector? = null, accent: Accent? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = Studio.size.rowCompact)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = Studio.space.md, vertical = Studio.space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null && accent != null) {
            AccentTile(icon, accent)
            Spacer(Modifier.width(Studio.space.sm))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(Studio.space.sm))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Small field label above chips / pickers. */
@Composable
internal fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier.padding(bottom = Studio.space.xs))
}

/** Vertical stack spacing used inside cards. */
internal val CardGap = Arrangement.spacedBy(Studio.space.sm)

// ---------------- expense categories ----------------

internal fun ExpenseCategory.accent(): Accent = when (this) {
    ExpenseCategory.KIT -> Accents.rose
    ExpenseCategory.TRAVEL -> Accents.peacock
    ExpenseCategory.ASSISTANT -> Accents.plum
    ExpenseCategory.STAY -> Accents.haldi
    ExpenseCategory.MARKETING -> Accents.clay
    ExpenseCategory.RENT -> Accents.slate
    ExpenseCategory.OTHER -> Accents.slate
}

internal fun ExpenseCategory.icon(): ImageVector = when (this) {
    ExpenseCategory.KIT -> Icons.Outlined.Brush
    ExpenseCategory.TRAVEL -> Icons.Outlined.DirectionsCar
    ExpenseCategory.ASSISTANT -> Icons.Outlined.Groups
    ExpenseCategory.STAY -> Icons.Outlined.Hotel
    ExpenseCategory.MARKETING -> Icons.Outlined.Campaign
    ExpenseCategory.RENT -> Icons.Outlined.Storefront
    ExpenseCategory.OTHER -> Icons.Outlined.MoreHoriz
}

internal fun plural(n: Int, one: String, many: String = one + "s") = "$n " + if (n == 1) one else many

/** "Today", "Yesterday", "N days ago" or "Never" for a backup timestamp (epoch millis, 0 = never). */
internal fun backupAgo(lastBackupAt: Long, now: Long = System.currentTimeMillis()): String {
    if (lastBackupAt <= 0L) return "Never"
    val days = ((now - lastBackupAt) / 86_400_000L).coerceAtLeast(0)
    return when (days) {
        0L -> "Today"
        1L -> "Yesterday"
        else -> "$days days ago"
    }
}
