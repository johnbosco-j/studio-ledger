package com.lincyapps.studioledger.ui.bills.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.lincyapps.studioledger.data.BillLine
import com.lincyapps.studioledger.data.DiscountMode
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.ui.components.AnimatedMoney
import com.lincyapps.studioledger.ui.components.DateField
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import kotlinx.coroutines.delay

/** One editable bill line rendered as a card. */
@Composable
internal fun LineItemCard(
    index: Int,
    count: Int,
    line: BillLine,
    showErrors: Boolean,
    requestFocus: Boolean,
    onFocusHandled: () -> Unit,
    onChange: (BillLine) -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totals = BillCalculator.line(line)
    val hasExtras = line.lineDiscMode != DiscountMode.NONE || line.eventDate != null
    var expanded by rememberSaveable(line.id) { mutableStateOf(hasExtras) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            delay(120)
            runCatching { focus.requestFocus() }
            onFocusHandled()
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.padding(top = 14.dp).size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Field(
                        value = line.description,
                        onChange = { onChange(line.copy(description = it)) },
                        label = "Item / service",
                        modifier = Modifier.focusRequester(focus),
                        error = if (showErrors && line.description.isBlank()) "Add a description" else null,
                    )
                    Spacer(Modifier.height(8.dp))
                    Field(
                        value = line.subText,
                        onChange = { onChange(line.copy(subText = it)) },
                        label = "Details (optional)",
                        placeholder = "Venue, timing, what's included",
                        singleLine = false,
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.padding(top = 6.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove item", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.padding(start = 36.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                QtyStepper(line.qty, { onChange(line.copy(qty = it)) })
                Spacer(Modifier.width(10.dp))
                MoneyField(
                    paise = line.ratePaise,
                    onChange = { onChange(line.copy(ratePaise = it.coerceAtMost(10_00_000_00L))) },
                    label = "Rate",
                    modifier = Modifier.weight(1f),
                )
            }

            AnimatedVisibility(visible = expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(Modifier.padding(start = 36.dp, end = 8.dp, top = 10.dp)) {
                    DateField(
                        epochDay = line.eventDate,
                        onChange = { onChange(line.copy(eventDate = it)) },
                        label = "Event date (optional)",
                        clearable = true,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Item discount", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    DiscountEditor(
                        mode = line.lineDiscMode,
                        value = line.lineDiscValue,
                        onChange = { m, v -> onChange(line.copy(lineDiscMode = m, lineDiscValue = v)) },
                        maxFlat = totals.gross,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(Modifier.padding(start = 36.dp, end = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(start = 26.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMoveUp, enabled = index > 0) { Icon(Icons.Outlined.ArrowUpward, "Move up", modifier = Modifier.size(20.dp)) }
                IconButton(onClick = onMoveDown, enabled = index < count - 1) { Icon(Icons.Outlined.ArrowDownward, "Move down", modifier = Modifier.size(20.dp)) }
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Less" else extrasLabel(line))
                    Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 10.dp)) {
                    if (totals.discount > 0) {
                        Text(
                            Money.format(totals.gross),
                            style = MaterialTheme.typography.labelSmall.merge(MoneyStyle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }
                    if (totals.net == 0L && line.description.isNotBlank()) {
                        Text("Complimentary", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                    } else {
                        AnimatedMoney(totals.net, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

private fun extrasLabel(l: BillLine): String {
    val parts = buildList {
        if (l.eventDate != null) add(Dates.short(l.eventDate))
        when (l.lineDiscMode) {
            DiscountMode.PCT -> add("−" + Money.bpToText(l.lineDiscValue) + "%")
            DiscountMode.FLAT -> add("−" + Money.format(l.lineDiscValue))
            DiscountMode.NONE -> {}
        }
    }
    return if (parts.isEmpty()) "Date & discount" else parts.joinToString(" · ")
}
