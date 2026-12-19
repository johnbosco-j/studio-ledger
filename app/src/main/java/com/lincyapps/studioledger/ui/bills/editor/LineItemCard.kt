package com.lincyapps.studioledger.ui.bills.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.components.AccentTile
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    category: String? = null,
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

    val accent = categoryAccent(category)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Studio.radius.card),
        color = Studio.colors.card,
    ) {
        Column(Modifier.padding(start = Studio.space.md, end = Studio.space.xxs, top = Studio.space.md, bottom = Studio.space.xs)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = Studio.space.xs).semantics { contentDescription = "Item ${index + 1}" + (category?.let { ", $it" } ?: "") }) {
                    AccentTile(categoryIcon(category), accent)
                }
                Spacer(Modifier.width(Studio.space.sm))
                Column(Modifier.weight(1f)) {
                    Field(
                        value = line.description,
                        onChange = { onChange(line.copy(description = it)) },
                        label = "Item / service",
                        modifier = Modifier.focusRequester(focus),
                        error = if (showErrors && line.description.isBlank()) "Add a description" else null,
                    )
                    Spacer(Modifier.height(Studio.space.xs))
                    Field(
                        value = line.subText,
                        onChange = { onChange(line.copy(subText = it)) },
                        label = "Details (optional)",
                        placeholder = "Venue, timing, what's included",
                        singleLine = false,
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.padding(top = Studio.space.xxs)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove item", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(Studio.space.sm))
            Row(Modifier.padding(start = Studio.size.avatar + Studio.space.sm, end = Studio.space.xs), verticalAlignment = Alignment.CenterVertically) {
                QtyStepper(line.qty, { onChange(line.copy(qty = it)) })
                Spacer(Modifier.width(Studio.space.sm))
                MoneyField(
                    paise = line.ratePaise,
                    onChange = { onChange(line.copy(ratePaise = it.coerceAtMost(10_00_000_00L))) },
                    label = "Rate",
                    modifier = Modifier.weight(1f),
                )
            }

            AnimatedVisibility(visible = expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(Modifier.padding(start = Studio.size.avatar + Studio.space.sm, end = Studio.space.xs, top = Studio.space.sm)) {
                    DateField(
                        epochDay = line.eventDate,
                        onChange = { onChange(line.copy(eventDate = it)) },
                        label = "Event date (optional)",
                        clearable = true,
                    )
                    Spacer(Modifier.height(Studio.space.sm))
                    Text("Item discount", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Studio.space.xs))
                    DiscountEditor(
                        mode = line.lineDiscMode,
                        value = line.lineDiscValue,
                        onChange = { m, v -> onChange(line.copy(lineDiscMode = m, lineDiscValue = v)) },
                        maxFlat = totals.gross,
                    )
                }
            }

            Spacer(Modifier.height(Studio.space.xs))
            HorizontalDivider(Modifier.padding(start = Studio.size.avatar + Studio.space.sm, end = Studio.space.xs), color = Studio.colors.rule)
            Row(Modifier.fillMaxWidth().padding(start = Studio.size.avatar), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMoveUp, enabled = index > 0) { Icon(Icons.Outlined.ArrowUpward, "Move up", modifier = Modifier.size(Studio.size.iconSmall)) }
                IconButton(onClick = onMoveDown, enabled = index < count - 1) { Icon(Icons.Outlined.ArrowDownward, "Move down", modifier = Modifier.size(Studio.size.iconSmall)) }
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Less" else extrasLabel(line))
                    Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, modifier = Modifier.size(Studio.size.iconSmall))
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = Studio.space.sm)) {
                    if (totals.discount > 0) {
                        Text(
                            Money.format(totals.gross),
                            style = MaterialTheme.typography.labelSmall.merge(MoneyStyle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }
                    if (totals.net == 0L && line.description.isNotBlank()) {
                        Text("Complimentary", style = MaterialTheme.typography.titleSmall, color = Studio.colors.paid)
                    } else {
                        AnimatedMoney(totals.net, style = Studio.type.figureM, color = Studio.colors.figure)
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
