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
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val modes = listOf(DiscountMode.NONE to "None", DiscountMode.PCT to "%", DiscountMode.FLAT to "₹")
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
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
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
                            val bp = Money.parseBp(clean)
                            err = when {
                                bp == null -> "Enter a number"
                                bp > 10000 -> "Max 100%"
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
                        Text("More than the amount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 12.dp, top = 2.dp))
                    }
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
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((qty - 1).coerceAtLeast(1)) }, enabled = qty > 1, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(18.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(36.dp)) {
                Text("Qty", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(qty.toString(), style = MaterialTheme.typography.titleMedium.merge(MoneyStyle), textAlign = TextAlign.Center)
            }
            IconButton(onClick = { onChange((qty + 1).coerceAtMost(999)) }, enabled = qty < 999, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase quantity", modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Label + supporting text + switch row. */
@Composable
internal fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String? = null) {
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Small tinted info banner. */
@Composable
internal fun InfoBanner(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.tertiary) {
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small, color = color.copy(alpha = 0.10f)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Info, null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** Totals row with optional emphasis. */
@Composable
internal fun TotalRow(label: String, value: String, modifier: Modifier = Modifier, strong: Boolean = false, color: Color = Color.Unspecified) {
    Row(modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (strong) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(value, style = (if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium).merge(MoneyStyle), color = color)
    }
}
