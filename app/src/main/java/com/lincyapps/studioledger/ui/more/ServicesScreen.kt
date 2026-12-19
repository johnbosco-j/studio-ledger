package com.lincyapps.studioledger.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.PackageComponent
import com.lincyapps.studioledger.data.SERVICE_CATEGORIES
import com.lincyapps.studioledger.data.ServiceItem
import com.lincyapps.studioledger.data.ServicePackage
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.EmptyState
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.MoneyText
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import com.lincyapps.studioledger.ui.theme.Success

private fun durationText(min: Int?): String? = when {
    min == null || min <= 0 -> null
    min < 60 -> "$min min"
    min % 60 == 0 -> "${min / 60} hr"
    else -> "${min / 60} hr ${min % 60} min"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }
    var editService by remember { mutableStateOf<ServiceItem?>(null) }
    var editPackage by remember { mutableStateOf<ServicePackage?>(null) }

    val grouped = remember(data.services) {
        val order = SERVICE_CATEGORIES
        data.services.groupBy { it.category }
            .toList()
            .sortedBy { (cat, _) -> order.indexOf(cat).let { if (it < 0) order.size else it } }
            .map { (cat, list) -> cat to list.sortedWith(compareBy({ it.sortOrder }, { it.name.lowercase() })) }
    }

    Scaffold(
        topBar = {
            Column {
                BackTopBar("Services & packages", onBack = { nav.popBackStack() })
                PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Services ${data.services.size}") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Packages ${data.packages.size}") })
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (tab == 0) editService = ServiceItem(id = "", name = "", sortOrder = (data.services.maxOfOrNull { it.sortOrder } ?: 0) + 1)
                    else editPackage = ServicePackage(id = "", name = "")
                },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(if (tab == 0) "Add service" else "Add package") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { pad ->
        if (tab == 0) {
            if (data.services.isEmpty()) {
                Column(Modifier.fillMaxSize().padding(pad), verticalArrangement = Arrangement.Center) {
                    EmptyState(Icons.Outlined.Spa, "No services yet", "Add the services you offer with their usual price — they show up when you build bills.") {
                        Button(onClick = { editService = ServiceItem(id = "", name = "") }) { Text("Add a service") }
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 8.dp, bottom = pad.calculateBottomPadding() + 112.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    grouped.forEach { (cat, list) ->
                        item(key = "cat-$cat") {
                            Row(Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(cat, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("${list.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        items(list, key = { it.id }) { s ->
                            ServiceRow(s, onClick = { editService = s }, onToggle = { repo.upsertService(s.copy(active = it)) })
                        }
                    }
                }
            }
        } else {
            if (data.packages.isEmpty()) {
                Column(Modifier.fillMaxSize().padding(pad), verticalArrangement = Arrangement.Center) {
                    EmptyState(Icons.Outlined.Inventory2, "No packages yet", "Bundle services (e.g. Bridal makeup + hair + draping) at a special price.") {
                        Button(onClick = { editPackage = ServicePackage(id = "", name = "") }) { Text("Create a package") }
                    }
                }
            } else {
                val byId = data.services.associateBy { it.id }
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 12.dp, bottom = pad.calculateBottomPadding() + 112.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(data.packages, key = { it.id }) { p -> PackageCard(p, byId) { editPackage = p } }
                }
            }
        }
    }

    editService?.let { s -> ServiceSheet(s, onDismiss = { editService = null }) }
    editPackage?.let { p -> PackageSheet(p, data.services, onDismiss = { editPackage = null }) }
}

@Composable
private fun ServiceRow(s: ServiceItem, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    Surface(
        onClick = onClick, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    s.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (s.active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val sub = listOfNotNull(durationText(s.durationMin), if (!s.active) "Hidden from bills" else null, s.description.ifBlank { null }).joinToString(" · ")
                if (sub.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                    if (s.durationMin != null) { Icon(Icons.Outlined.Schedule, null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(4.dp)) }
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(8.dp))
            MoneyText(s.ratePaise, style = MaterialTheme.typography.titleSmall, color = if (s.active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            Switch(checked = s.active, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun PackageCard(p: ServicePackage, byId: Map<String, ServiceItem>, onClick: () -> Unit) {
    val sum = p.components.sumOf { c -> (byId[c.serviceId]?.ratePaise ?: 0L) * c.qty }
    Surface(
        onClick = onClick, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                MoneyText(p.ratePaise, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (p.description.isNotBlank()) Text(p.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (p.components.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    p.components.joinToString(" · ") { c -> (byId[c.serviceId]?.name ?: "Removed service") + if (c.qty > 1) " ×${c.qty}" else "" },
                    style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            }
            if (sum > p.ratePaise && p.ratePaise > 0) {
                Spacer(Modifier.height(8.dp))
                Text("Client saves ${Money.format(sum - p.ratePaise)} vs ${Money.format(sum)} separately", style = MaterialTheme.typography.labelMedium, color = Success)
            }
        }
    }
}

// ---------------- service sheet ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceSheet(initial: ServiceItem, onDismiss: () -> Unit) {
    val repo = LocalRepo.current
    val context = LocalContext.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isNew = initial.id.isEmpty()
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category) }
    var price by remember { mutableStateOf(initial.ratePaise) }
    var duration by remember { mutableStateOf(initial.durationMin?.toString().orEmpty()) }
    var desc by remember { mutableStateOf(initial.description) }
    var nameErr by remember { mutableStateOf<String?>(null) }
    var durErr by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(horizontal = 20.dp).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (isNew) "New service" else "Edit service", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (!isNew) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error) }
            }
            Spacer(Modifier.height(12.dp))
            Field(name, { name = it; nameErr = null }, "Service name *", error = nameErr, placeholder = "e.g. HD Bridal Makeup")
            Spacer(Modifier.height(12.dp))
            Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            ChoiceChips(SERVICE_CATEGORIES, category, { it }, { category = it })
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MoneyField(price, { price = it }, "Price", Modifier.weight(1f))
                Field(duration, { duration = it.filter(Char::isDigit).take(4); durErr = null }, "Duration", Modifier.weight(1f), keyboard = KeyboardType.Number, suffix = "min", error = durErr)
            }
            Spacer(Modifier.height(12.dp))
            Field(desc, { desc = it }, "Description (optional)", singleLine = false, minLines = 2)
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    nameErr = if (name.isBlank()) "Give the service a name" else null
                    val d = duration.toIntOrNull()
                    durErr = if (duration.isNotBlank() && (d == null || d !in 1..1440)) "1 to 1440 minutes" else null
                    if (nameErr == null && durErr == null) {
                        repo.upsertService(
                            initial.copy(id = initial.id.ifEmpty { newId() }, name = name.trim(), category = category, ratePaise = price, durationMin = d, description = desc.trim()),
                        )
                        context.toast(if (isNew) "Service added" else "Service updated")
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(if (isNew) "Add service" else "Save changes") }
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            "Delete service?", "\"${initial.name}\" will be removed from your catalogue. Existing bills are not affected.",
            confirm = "Delete", destructive = true, onDismiss = { confirmDelete = false },
            onConfirm = { repo.deleteService(initial.id); context.toast("Service deleted"); onDismiss() },
        )
    }
}

// ---------------- package sheet ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PackageSheet(initial: ServicePackage, services: List<ServiceItem>, onDismiss: () -> Unit) {
    val repo = LocalRepo.current
    val context = LocalContext.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isNew = initial.id.isEmpty()
    var name by remember { mutableStateOf(initial.name) }
    var price by remember { mutableStateOf(initial.ratePaise) }
    var desc by remember { mutableStateOf(initial.description) }
    val qty = remember { mutableStateMapOf<String, Int>().apply { initial.components.forEach { put(it.serviceId, it.qty) } } }
    var nameErr by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val byId = services.associateBy { it.id }
    val sum = qty.entries.sumOf { (id, q) -> (byId[id]?.ratePaise ?: 0L) * q }
    val sorted = remember(services) { services.sortedWith(compareBy({ SERVICE_CATEGORIES.indexOf(it.category) }, { it.sortOrder })) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(horizontal = 20.dp).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (isNew) "New package" else "Edit package", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (!isNew) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error) }
            }
            Spacer(Modifier.height(12.dp))
            Field(name, { name = it; nameErr = null }, "Package name *", error = nameErr, placeholder = "e.g. Bridal Glam Package")
            Spacer(Modifier.height(10.dp))
            MoneyField(price, { price = it }, "Package price")
            Spacer(Modifier.height(10.dp))
            Field(desc, { desc = it }, "Description (optional)", singleLine = false, minLines = 2)
            Spacer(Modifier.height(16.dp))
            Text("Included services", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            if (services.isEmpty()) {
                Text("Add services first to build a package.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            sorted.forEachIndexed { i, s ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                val q = qty[s.id] ?: 0
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.name, style = MaterialTheme.typography.bodyMedium, color = if (q > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(Money.format(s.ratePaise), style = MaterialTheme.typography.bodySmall.merge(MoneyStyle), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { if (q <= 1) qty.remove(s.id) else qty[s.id] = q - 1 }, enabled = q > 0) { Icon(Icons.Outlined.Remove, "Less") }
                    Text(q.toString(), style = MaterialTheme.typography.titleSmall.merge(MoneyStyle), textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 24.dp),
                        color = if (q > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = { qty[s.id] = (q + 1).coerceAtMost(99) }) { Icon(Icons.Outlined.Add, "More", tint = MaterialTheme.colorScheme.primary) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row { Text("Services separately", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium); MoneyText(sum, style = MaterialTheme.typography.bodyMedium) }
                    Row { Text("Package price", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium); MoneyText(price, style = MaterialTheme.typography.bodyMedium) }
                    if (sum > 0 && price > 0) {
                        Spacer(Modifier.height(4.dp))
                        when {
                            sum > price -> Text("You save ${Money.format(sum - price)} (${((sum - price) * 100 / sum)}% off)", color = Success, style = MaterialTheme.typography.titleSmall)
                            sum < price -> Text("Package costs ${Money.format(price - sum)} more than the services separately", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            else -> Text("Same as booking separately", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (price == 0L && sum > 0) {
                        TextButton(onClick = { price = sum }, contentPadding = PaddingValues(0.dp)) { Text("Use ${Money.format(sum)} as package price") }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    nameErr = if (name.isBlank()) "Give the package a name" else null
                    when {
                        nameErr != null -> {}
                        price <= 0L -> context.toast("Enter a package price")
                        else -> {
                            val comps = sorted.mapNotNull { s -> qty[s.id]?.takeIf { it > 0 }?.let { PackageComponent(s.id, it) } }
                            repo.upsertPackage(initial.copy(id = initial.id.ifEmpty { newId() }, name = name.trim(), ratePaise = price, description = desc.trim(), components = comps))
                            context.toast(if (isNew) "Package created" else "Package updated")
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(if (isNew) "Create package" else "Save changes") }
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            "Delete package?", "\"${initial.name}\" will be removed. Existing bills are not affected.",
            confirm = "Delete", destructive = true, onDismiss = { confirmDelete = false },
            onConfirm = { repo.deletePackage(initial.id); context.toast("Package deleted"); onDismiss() },
        )
    }
}
