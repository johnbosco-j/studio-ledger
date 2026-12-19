package com.lincyapps.studioledger.ui.bills.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lincyapps.studioledger.data.BillLine
import com.lincyapps.studioledger.data.ServiceItem
import com.lincyapps.studioledger.data.ServicePackage
import com.lincyapps.studioledger.ui.components.MoneyText
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.SpotIllustration
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.ui.bills.FitText
import com.lincyapps.studioledger.ui.bills.isNarrow
import com.lincyapps.studioledger.ui.components.reducedMotion

private const val ALL = "All"
private const val PACKAGES = "Packages"

/**
 * Catalogue picker: search, category chips, services grouped by category, and packages.
 * Tapping adds a line; tapping again increments its quantity. A badge shows the qty already on the bill.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CatalogueSheet(
    services: List<ServiceItem>,
    packages: List<ServicePackage>,
    lines: List<BillLine>,
    onDismiss: () -> Unit,
    onAddService: (ServiceItem) -> Unit,
    onAddPackage: (ServicePackage) -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ALL) }

    val active = remember(services) { services.filter { it.active }.sortedWith(compareBy({ it.sortOrder }, { it.name.lowercase() })) }
    val categories = remember(active, packages) {
        buildList {
            add(ALL)
            addAll(active.map { it.category }.distinct().sortedBy { c -> com.lincyapps.studioledger.data.SERVICE_CATEGORIES.indexOf(c).let { if (it < 0) 99 else it } })
            if (packages.isNotEmpty()) add(PACKAGES)
        }
    }
    val counts = remember(lines) {
        lines.mapNotNull { l -> l.serviceId?.let { it to l.qty } }.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
    }
    val q = query.trim()

    val shownServices = if (category == PACKAGES) emptyList() else active.filter {
        (category == ALL || it.category == category) && (q.isEmpty() || it.name.contains(q, true) || it.category.contains(q, true) || it.description.contains(q, true))
    }
    val shownPackages = if (category == ALL || category == PACKAGES) packages.filter { q.isEmpty() || it.name.contains(q, true) || it.description.contains(q, true) } else emptyList()
    val grouped = shownServices.groupBy { it.category }
    val nameOf = remember(services) { services.associate { it.id to it.name } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = Studio.colors.card) {
        Column(Modifier.navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = Studio.space.lg, end = Studio.space.sm), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Add a service", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    val added = counts.values.sum()
                    Text(
                        if (added > 0) "$added on this bill. Tap again to add one more." else "Tap to add. Tap again to add one more.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onDismiss) { Text("Done") }
            }
            Spacer(Modifier.height(Studio.space.sm))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = Studio.space.md),
                singleLine = true,
                placeholder = { Text("Search services & packages") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, "Clear search") } }) else null,
                shape = MaterialTheme.shapes.large,
            )
            if (categories.size > 2) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Studio.space.md, vertical = Studio.space.xs),
                    horizontalArrangement = Arrangement.spacedBy(Studio.space.xs),
                ) {
                    items(categories, key = { it }) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
            } else Spacer(Modifier.height(Studio.space.xs))

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 560.dp),
                contentPadding = PaddingValues(start = Studio.space.md, end = Studio.space.md, bottom = Studio.space.xl),
                verticalArrangement = Arrangement.spacedBy(Studio.space.xs),
            ) {
                if (active.isEmpty() && packages.isEmpty()) {
                    item(key = "empty") {
                        EmptyCatalogue("Your service list is empty", "Add services under More › Services, or close this and tap \"Custom item\".")
                    }
                } else if (shownServices.isEmpty() && shownPackages.isEmpty()) {
                    item(key = "nomatch") { EmptyCatalogue("No matches", "Try another word or category.") }
                }
                if (shownPackages.isNotEmpty()) {
                    item(key = "h-packages") { GroupHeader(PACKAGES) }
                    items(shownPackages, key = { "p-" + it.id }) { p ->
                        val meta = p.components.mapNotNull { c -> nameOf[c.serviceId]?.let { if (c.qty > 1) "$it ×${c.qty}" else it } }.joinToString(", ")
                            .ifBlank { p.description }
                        CatalogueRow(p.name, meta, p.ratePaise, counts[p.id] ?: 0, "Makeup") { onAddPackage(p) }
                    }
                }
                grouped.forEach { (cat, list) ->
                    if (category == ALL) item(key = "h-$cat") { GroupHeader(cat) }
                    items(list, key = { "s-" + it.id }) { s ->
                        val meta = listOfNotNull(
                            s.durationMin?.let { m -> if (m >= 60) "${m / 60} h" + (if (m % 60 > 0) " ${m % 60} min" else "") else "$m min" },
                            s.description.ifBlank { null },
                        ).joinToString(" · ")
                        CatalogueRow(s.name, meta, s.ratePaise, counts[s.id] ?: 0, if (s.isAddOn) "Add-ons" else s.category) { onAddService(s) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() }.padding(top = Studio.space.xs, bottom = Studio.space.xxs, start = Studio.space.xxs),
    )
}

@Composable
private fun EmptyCatalogue(title: String, hint: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = Studio.space.xxl), horizontalAlignment = Alignment.CenterHorizontally) {
        SpotIllustration(Icons.Outlined.Inventory2, Accents.sindoor, size = Studio.size.chart / 2)
        Spacer(Modifier.height(Studio.space.sm))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CatalogueRow(name: String, meta: String, ratePaise: Long, count: Int, category: String?, onClick: () -> Unit) {
    val selected = count > 0
    val still = reducedMotion()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Studio.radius.card),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Studio.colors.sunken,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val narrow = isNarrow()
        Row(Modifier.padding(horizontal = Studio.space.sm, vertical = Studio.space.sm), verticalAlignment = Alignment.CenterVertically) {
            AccentTile(categoryIcon(category), categoryAccent(category))
            Spacer(Modifier.width(Studio.space.sm))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                // Cramped: price moves under the name so the name isn't squeezed to a few letters.
                if (narrow) FitText(Money.format(ratePaise), MaterialTheme.typography.titleSmall.merge(MoneyStyle))
                if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (!narrow) {
                Spacer(Modifier.width(Studio.space.sm))
                MoneyText(ratePaise, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.width(Studio.space.sm))
            AnimatedContent(
                targetState = count,
                transitionSpec = { if (still) EnterTransition.None togetherWith ExitTransition.None else (scaleIn() + fadeIn()) togetherWith fadeOut() },
                label = "count",
            ) { c ->
                Box(
                    // Grows with the font so "12" at 200% text isn't clipped by a fixed 32 dp circle.
                    Modifier.sizeIn(minWidth = Studio.size.chip, minHeight = Studio.size.chip).clip(CircleShape)
                        .background(if (c > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    if (c > 0) Text(
                        c.toString(), color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge.merge(MoneyStyle),
                        maxLines = 1, softWrap = false,
                        modifier = Modifier.padding(horizontal = Studio.space.xs).semantics { contentDescription = "$c on this bill" },
                    )
                    else Icon(Icons.Outlined.Add, contentDescription = "Add", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Studio.size.iconSmall))
                }
            }
        }
    }
}
