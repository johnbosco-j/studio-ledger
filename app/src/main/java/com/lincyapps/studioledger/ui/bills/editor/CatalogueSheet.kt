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
    val counts = remember(lines) { lines.filter { it.serviceId != null }.groupBy { it.serviceId!! }.mapValues { e -> e.value.sumOf { it.qty } } }
    val q = query.trim()

    val shownServices = if (category == PACKAGES) emptyList() else active.filter {
        (category == ALL || it.category == category) && (q.isEmpty() || it.name.contains(q, true) || it.category.contains(q, true) || it.description.contains(q, true))
    }
    val shownPackages = if (category == ALL || category == PACKAGES) packages.filter { q.isEmpty() || it.name.contains(q, true) || it.description.contains(q, true) } else emptyList()
    val grouped = shownServices.groupBy { it.category }
    val nameOf = remember(services) { services.associate { it.id to it.name } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Add from catalogue", style = MaterialTheme.typography.titleLarge)
                    val added = counts.values.sum()
                    Text(
                        if (added > 0) "$added on this bill · tap again to add more" else "Tap to add · tap again for more qty",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onDismiss) { Text("Done") }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                singleLine = true,
                placeholder = { Text("Search services & packages") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, "Clear") } }) else null,
                shape = MaterialTheme.shapes.large,
            )
            if (categories.size > 2) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(categories, key = { it }) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
            } else Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 560.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (active.isEmpty() && packages.isEmpty()) {
                    item(key = "empty") {
                        EmptyCatalogue("Your catalogue is empty", "Add services under More › Services, or use \"Add custom item\".")
                    }
                } else if (shownServices.isEmpty() && shownPackages.isEmpty()) {
                    item(key = "nomatch") { EmptyCatalogue("No matches", "Try another word or category.") }
                }
                if (shownPackages.isNotEmpty()) {
                    item(key = "h-packages") { GroupHeader(PACKAGES) }
                    items(shownPackages, key = { "p-" + it.id }) { p ->
                        val meta = p.components.mapNotNull { c -> nameOf[c.serviceId]?.let { if (c.qty > 1) "$it ×${c.qty}" else it } }.joinToString(", ")
                            .ifBlank { p.description }
                        CatalogueRow(p.name, meta, p.ratePaise, counts[p.id] ?: 0) { onAddPackage(p) }
                    }
                }
                grouped.forEach { (cat, list) ->
                    if (category == ALL) item(key = "h-$cat") { GroupHeader(cat) }
                    items(list, key = { "s-" + it.id }) { s ->
                        val meta = listOfNotNull(
                            s.durationMin?.let { m -> if (m >= 60) "${m / 60} h" + (if (m % 60 > 0) " ${m % 60} min" else "") else "$m min" },
                            s.description.ifBlank { null },
                        ).joinToString(" · ")
                        CatalogueRow(s.name, meta, s.ratePaise, counts[s.id] ?: 0) { onAddService(s) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(text: String) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp),
    )
}

@Composable
private fun EmptyCatalogue(title: String, hint: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Outlined.Inventory2, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CatalogueRow(name: String, meta: String, ratePaise: Long, count: Int, onClick: () -> Unit) {
    val selected = count > 0
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            MoneyText(ratePaise, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.width(12.dp))
            AnimatedContent(
                targetState = count,
                transitionSpec = { (scaleIn() + fadeIn()) togetherWith fadeOut() },
                label = "count",
            ) { c ->
                Box(
                    Modifier.size(30.dp).clip(CircleShape)
                        .background(if (c > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    if (c > 0) Text(c.toString(), color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge.merge(MoneyStyle))
                    else Icon(Icons.Outlined.Add, contentDescription = "Add", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
