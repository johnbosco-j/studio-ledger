package com.lincyapps.studioledger.ui.bills.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lincyapps.studioledger.data.DiscountMode
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Accents
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.lincyapps.studioledger.ui.bills.FitText
import com.lincyapps.studioledger.ui.bills.isNarrow

/** None / % / ₹ toggle plus the matching value field. Value is bp for PCT, paise for FLAT. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DiscountEditor(
    mode: DiscountMode,
    value: Long,
    onChange: (DiscountMode, Long) -> Unit,
    modifier: Modifier = Modifier,
    maxFlat: Long? = null,
) {
    val modes = listOf(DiscountMode.NONE to "None", DiscountMode.PCT to "%", DiscountMode.FLAT to "₹")
    val toggle: @Composable () -> Unit = {
        SingleChoiceSegmentedButtonRow(Modifier.widthIn(max = 180.dp)) {
            modes.forEachIndexed { i, (m, label) ->
                SegmentedButton(
                    selected = mode == m,
                    onClick = { if (mode != m) onChange(m, 0L) },
                    shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                    icon = {},
                ) { Text(label, maxLines = 1) }
            }
        }
    }
    // Cramped (320 dp / big text): toggle above the field so the field keeps full width.
    if (isNarrow()) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
            toggle()
            DiscountValue(mode, value, onChange, maxFlat, Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            toggle()
            Spacer(Modifier.width(Studio.space.sm))
            DiscountValue(mode, value, onChange, maxFlat, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DiscountValue(mode: DiscountMode, value: Long, onChange: (DiscountMode, Long) -> Unit, maxFlat: Long?, modifier: Modifier) {
        Column(modifier) {
            when (mode) {
                DiscountMode.NONE -> Text(
                    "No discount", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DiscountMode.PCT -> {
                    var text by remember { mutableStateOf(if (value == 0L) "" else Money.bpToText(value)) }
                    var err by remember { mutableStateOf<String?>(null) }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { t ->
                            val clean = t.filter { it.isDigit() || it == '.' }.take(6)
                            text = clean
                            val bp = if (clean.isEmpty()) 0L else Money.parseBp(clean)
                            err = when {
                                bp == null -> "Enter a number, like 10"
                                bp > 10000 -> "Enter 100 or less"
                                else -> null
                            }
                            if (bp != null) onChange(DiscountMode.PCT, bp.coerceIn(0, 10000))
                        },
                        label = { Text("Discount") },
                        suffix = { Text("%") },
                        singleLine = true,
                        isError = err != null,
                        supportingText = err?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                DiscountMode.FLAT -> {
                    MoneyField(value, { onChange(DiscountMode.FLAT, it) }, "Discount")
                    if (maxFlat != null && value > maxFlat) {
                        Text("More than the amount. Lower it to ${Money.format(maxFlat)} or less.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = Studio.space.sm, top = Studio.space.xxs))
                    }
                }
            }
        }
}

/** Compact − qty + stepper, 1..999. */
@Composable
internal fun QtyStepper(qty: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = Studio.colors.sunken,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((qty - 1).coerceAtLeast(1)) }, enabled = qty > 1, modifier = Modifier.size(Studio.space.touch)) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(Studio.size.iconSmall))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = Studio.size.chip)) {
                Text("Qty", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                Text(qty.toString(), style = MaterialTheme.typography.titleMedium.merge(MoneyStyle), textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
            }
            IconButton(onClick = { onChange((qty + 1).coerceAtMost(999)) }, enabled = qty < 999, modifier = Modifier.size(Studio.space.touch)) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase quantity", modifier = Modifier.size(Studio.size.iconSmall))
            }
        }
    }
}

/** Label + supporting text + switch row. */
@Composable
internal fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String? = null) {
    Row(modifier.fillMaxWidth().padding(vertical = Studio.space.xxs), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(Studio.space.sm))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Small tinted info banner. */
@Composable
internal fun InfoBanner(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.tertiary) {
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small, color = color.copy(alpha = 0.10f)) {
        Row(Modifier.padding(horizontal = Studio.space.sm, vertical = Studio.space.sm), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Info, null, tint = color, modifier = Modifier.size(Studio.size.iconSmall))
            Spacer(Modifier.width(Studio.space.sm))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        }
    }
}

/** Totals row with optional emphasis. */
@Composable
internal fun TotalRow(label: String, value: String, modifier: Modifier = Modifier, strong: Boolean = false, color: Color = Color.Unspecified) {
    Row(modifier.fillMaxWidth().padding(vertical = Studio.space.xxs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (strong) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(Studio.space.xs))
        // Money shrinks rather than wrapping mid-figure (₹99,99,99,999 at 200% text).
        FitText(
            value, (if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium).merge(MoneyStyle),
            color = color, modifier = Modifier.weight(1.4f, fill = false), textAlign = TextAlign.End,
        )
    }
}

// ---------------------------------------------------------------- v2 helpers

/** Accent for a service category; null (custom line) is slate. */
internal fun categoryAccent(category: String?): Accent = if (category == null) Accents.slate else Accents.category(category)

internal fun categoryIcon(category: String?): ImageVector = when (category?.lowercase()) {
    "makeup" -> Icons.Outlined.Brush
    "hair" -> Icons.Outlined.ContentCut
    "draping" -> Icons.Outlined.Checkroom
    "mehendi" -> Icons.Outlined.Spa
    "nails" -> Icons.Outlined.PanTool
    "skin", "grooming" -> Icons.Outlined.Face
    "add-ons" -> Icons.Outlined.AutoAwesome
    else -> Icons.Outlined.Inventory2
}

/** White 18 dp card with a sentence-case title; no border (v2). */
@Composable
internal fun EditorSection(modifier: Modifier = Modifier, title: String? = null, trailing: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card).padding(Studio.space.md)) {
        if (title != null || trailing != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
                else Spacer(Modifier.weight(1f))
                trailing?.invoke()
            }
            Spacer(Modifier.height(Studio.space.xs))
        }
        content()
    }
}
