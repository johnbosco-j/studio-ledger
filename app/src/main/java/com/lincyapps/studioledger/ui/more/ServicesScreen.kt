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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.fg
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.staggerIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.BackHand
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

private fun durationText(min: Int?): String? = when {
    min == null || min <= 0 -> null
    min < 60 -> "$min min"
    min % 60 == 0 -> "${min / 60} hr"
    else -> "${min / 60} hr ${min % 60} min"
}

/** Category options for the service sheet: the standard list plus "Add-ons" and any custom ones in use. */
private fun categoryOptions(services: List<ServiceItem>): List<String> =
    (SERVICE_CATEGORIES + ADD_ONS + services.map { it.category }).filter { it.isNotBlank() }.distinct()

private const val ADD_ONS = "Add-ons"

private fun categoryIcon(cat: String): ImageVector = when (cat.lowercase()) {
    "makeup" -> Icons.Outlined.Brush
    "hair" -> Icons.Outlined.ContentCut
    "draping" -> Icons.Outlined.Checkroom
    "mehendi" -> Icons.Outlined.Spa
    "nails" -> Icons.Outlined.BackHand
    "skin" -> Icons.Outlined.Face
    "grooming" -> Icons.Outlined.Face
    "add-ons" -> Icons.Outlined.AddCircleOutline
    else -> Icons.Outlined.Star
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }
    var editService by remember { mutableStateOf<ServiceItem?>(null) }
    var editPackage by remember { mutableStateOf<ServicePackage?>(null) }
    val services = remember(data.services) { data.services.filterNot { it.isAddOn } }
    val addOns = remember(data.services) { data.services.filter { it.isAddOn }.sortedWith(compareBy({ it.sortOrder }, { it.name.lowercase() })) }
    val nextOrder = (data.services.maxOfOrNull { it.sortOrder } ?: 0) + 1

    val grouped = remember(services) {
        val order = SERVICE_CATEGORIES
        services.groupBy { it.category }
            .toList()
            .sortedBy { (cat, _) -> order.indexOf(cat).let { if (it < 0) order.size else it } }
            .map { (cat, list) -> cat to list.sortedWith(compareBy({ it.sortOrder }, { it.name.lowercase() })) }
    }
    val newService = { ServiceItem(id = "", name = "", sortOrder = nextOrder) }
    val newAddOn = { ServiceItem(id = "", name = "", category = ADD_ONS, sortOrder = nextOrder, isAddOn = true) }
    val newPackage = { ServicePackage(id = "", name = "") }
    val listPad = PaddingValues(start = Studio.space.gutter, end = Studio.space.gutter, top = Studio.space.xs, bottom = Studio.space.listBottom)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                BackTopBar("Services & add-ons", onBack = { nav.popBackStack() })
                PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Services ${services.size}") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Add-ons ${addOns.size}") })
                    Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Packages ${data.packages.size}") })
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    when (tab) {
                        0 -> editService = newService()
                        1 -> editService = newAddOn()
                        else -> editPackage = newPackage()
                    }
                },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(when (tab) { 0 -> "Add service"; 1 -> "Add add-on"; else -> "Add package" }) },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()), contentAlignment = Alignment.TopCenter) {
            val listMod = Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth()
            when (tab) {
                0 -> if (services.isEmpty()) {
                    IllustratedEmpty(
                        Icons.Outlined.Spa, Accents.sindoor, "No services yet",
                        "Add the services you offer with their usual price. They show up when you build bills.",
                        Modifier.padding(top = Studio.space.xxl),
                    ) { Button(onClick = { editService = newService() }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Add service") } }
                } else {
                    LazyColumn(listMod, contentPadding = listPad, verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                        var idx = 0
                        grouped.forEach { (cat, list) ->
                            item(key = "cat-$cat") { CategoryHeader(cat, list.size) }
                            list.forEach { s ->
                                val i = idx++
                                item(key = s.id) {
                                    ServiceRow(s, Modifier.staggerIn(i, s.id), onClick = { editService = s }, onToggle = { repo.upsertService(s.copy(active = it)) })
                                }
                            }
                        }
                    }
                }
                1 -> if (addOns.isEmpty()) {
                    IllustratedEmpty(
                        Icons.Outlined.AddCircleOutline, Accents.plum, "No add-ons yet",
                        "Add extras like travel, early-morning start or lashes. They show as one-tap chips on bills.",
                        Modifier.padding(top = Studio.space.xxl),
                    ) { Button(onClick = { editService = newAddOn() }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Add add-on") } }
                } else {
                    LazyColumn(listMod, contentPadding = listPad, verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                        item(key = "addon-intro") {
                            Row(Modifier.padding(vertical = Studio.space.xs, horizontal = Studio.space.xxs), verticalAlignment = Alignment.CenterVertically) {
                                AccentTile(Icons.Outlined.TouchApp, Accents.plum, size = Studio.size.chip)
                                Spacer(Modifier.width(Studio.space.sm))
                                Text("Shown as one-tap chips on bills, so extras are never forgotten.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        addOns.forEachIndexed { i, s ->
                            item(key = s.id) {
                                ServiceRow(s, Modifier.staggerIn(i, s.id), onClick = { editService = s }, onToggle = { repo.upsertService(s.copy(active = it)) })
                            }
                        }
                    }
                }
                else -> if (data.packages.isEmpty()) {
                    IllustratedEmpty(
                        Icons.Outlined.Inventory2, Accents.peacock, "No packages yet",
                        "Bundle services, like bridal makeup with hair and draping, at a special price.",
                        Modifier.padding(top = Studio.space.xxl),
                    ) { Button(onClick = { editPackage = newPackage() }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Add package") } }
                } else {
                    val byId = data.services.associateBy { it.id }
                    LazyColumn(listMod, contentPadding = listPad, verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                        itemsIndexed(data.packages, key = { _, p -> p.id }) { i, p -> PackageCard(p, byId, Modifier.staggerIn(i, p.id)) { editPackage = p } }
                    }
                }
            }
        }
    }

    editService?.let { s -> ServiceSheet(s, categoryOptions(data.services), onDismiss = { editService = null }) }
    editPackage?.let { p -> PackageSheet(p, data.services, onDismiss = { editPackage = null }) }
}

@Composable
private fun CategoryHeader(cat: String, count: Int) {
    val accent = Accents.category(cat)
    Row(
        Modifier.fillMaxWidth().padding(top = Studio.space.md, bottom = Studio.space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccentTile(categoryIcon(cat), accent, size = Studio.size.chip)
        Spacer(Modifier.width(Studio.space.sm))
        Text(cat, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f).semantics { heading() })
        CountBadge(count.toString(), accent)
    }
}

@Composable
private fun ServiceRow(s: ServiceItem, modifier: Modifier = Modifier, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    val accent = Accents.category(s.category)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    WhiteCard(modifier, onClick = onClick, onClickLabel = "Edit ${s.name}") {
        Row(
            Modifier.heightIn(min = Studio.size.rowMin).padding(start = Studio.space.md, end = Studio.space.xs, top = Studio.space.sm, bottom = Studio.space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AccentTile(categoryIcon(s.category), accent)
            Spacer(Modifier.width(Studio.space.sm))
            Column(Modifier.weight(1f)) {
                Text(s.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, color = if (s.active) MaterialTheme.colorScheme.onSurface else muted)
                Text(
                    Money.format(s.ratePaise), style = Studio.type.moneyS,
                    color = if (s.active) accent.fg() else muted,
                )
                val sub = listOfNotNull(durationText(s.durationMin), if (!s.active) "Hidden from bills" else null, s.description.ifBlank { null }).joinToString(" · ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(Studio.space.xs))
            Switch(
                checked = s.active, onCheckedChange = onToggle,
                modifier = Modifier.semantics { contentDescription = if (s.active) "Shown on bills: ${s.name}" else "Hidden from bills: ${s.name}" },
            )
        }
    }
}

@Composable
private fun PackageCard(p: ServicePackage, byId: Map<String, ServiceItem>, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val sum = p.components.sumOf { c -> (byId[c.serviceId]?.ratePaise ?: 0L) * c.qty }
    WhiteCard(modifier, onClick = onClick, onClickLabel = "Edit ${p.name}") {
        Column(Modifier.padding(Studio.space.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AccentTile(Icons.Outlined.Inventory2, Accents.peacock)
                Spacer(Modifier.width(Studio.space.sm))
                Text(p.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(Studio.space.xs))
                BasicText(
                    Money.format(p.ratePaise), maxLines = 1,
                    style = Studio.type.figureM.copy(color = Accents.peacock.fg()),
                    autoSize = TextAutoSize.StepBased(minFontSize = Studio.type.moneyS.fontSize, maxFontSize = Studio.type.figureM.fontSize),
                    modifier = Modifier.widthIn(max = Studio.size.chart),
                )
            }
            if (p.description.isNotBlank()) Text(p.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Studio.space.xs))
            if (p.components.isNotEmpty()) {
                Spacer(Modifier.height(Studio.space.xs))
                Text(
                    p.components.joinToString(" · ") { c -> (byId[c.serviceId]?.name ?: "Removed service") + if (c.qty > 1) " ×${c.qty}" else "" },
                    style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            }
            if (sum > p.ratePaise && p.ratePaise > 0) {
                Spacer(Modifier.height(Studio.space.xs))
                CountBadge("Client saves ${Money.format(sum - p.ratePaise)}", Accents.mehendi)
            }
        }
    }
}

// ---------------- service sheet ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceSheet(initial: ServiceItem, categories: List<String>, onDismiss: () -> Unit) {
    val repo = LocalRepo.current
    val context = LocalContext.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isNew = initial.id.isEmpty()
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category) }
    var price by remember { mutableStateOf(initial.ratePaise) }
    var duration by remember { mutableStateOf(initial.durationMin?.toString().orEmpty()) }
    var desc by remember { mutableStateOf(initial.description) }
    var addOn by remember { mutableStateOf(initial.isAddOn) }
    var nameErr by remember { mutableStateOf<String?>(null) }
    var durErr by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(horizontal = Studio.space.lg).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Studio.space.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when { isNew && addOn -> "New add-on"; isNew -> "New service"; addOn -> "Edit add-on"; else -> "Edit service" },
                    style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f),
                )
                if (!isNew) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.DeleteOutline, "Delete ${initial.name}", tint = MaterialTheme.colorScheme.error) }
            }
            Spacer(Modifier.height(Studio.space.sm))
            Field(name, { name = it; nameErr = null }, "Service name *", error = nameErr, placeholder = "e.g. HD Bridal Makeup")
            Spacer(Modifier.height(Studio.space.sm))
            Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(Studio.space.xxs))
            ChoiceChips(categories, category, { it }, { category = it })
            Spacer(Modifier.height(Studio.space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                MoneyField(price, { price = it }, "Price", Modifier.weight(1f))
                Field(duration, { duration = it.filter(Char::isDigit).take(4); durErr = null }, "Duration", Modifier.weight(1f), keyboard = KeyboardType.Number, suffix = "min", error = durErr)
            }
            Spacer(Modifier.height(Studio.space.sm))
            Field(desc, { desc = it }, "Description (optional)", singleLine = false, minLines = 2)
            Spacer(Modifier.height(Studio.space.xs))
            Row(
                Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)
                    .toggleable(value = addOn, role = Role.Switch, onValueChange = { addOn = it }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccentTile(Icons.Outlined.AddCircleOutline, Accents.plum)
                Spacer(Modifier.width(Studio.space.sm))
                Column(Modifier.weight(1f)) {
                    Text("Add-on", style = MaterialTheme.typography.titleMedium)
                    Text("Shown as a one-tap chip on bills", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = addOn, onCheckedChange = null)
            }
            Spacer(Modifier.height(Studio.space.lg))
            Button(
                onClick = {
                    nameErr = if (name.isBlank()) "Give it a name, like \"Travel\" or \"HD makeup\"" else null
                    val d = duration.toIntOrNull()
                    durErr = if (duration.isNotBlank() && (d == null || d !in 1..1440)) "1 to 1440 minutes" else null
                    if (nameErr == null && durErr == null) {
                        repo.upsertService(
                            initial.copy(id = initial.id.ifEmpty { newId() }, name = name.trim(), category = category, ratePaise = price, durationMin = d, description = desc.trim(), isAddOn = addOn),
                        )
                        context.toast(if (addOn) (if (isNew) "Add-on added" else "Add-on saved") else (if (isNew) "Service added" else "Service saved"))
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch),
            ) { Text(if (isNew) (if (addOn) "Add add-on" else "Add service") else "Save changes") }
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
        Column(Modifier.padding(horizontal = Studio.space.lg).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Studio.space.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (isNew) "New package" else "Edit package", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                if (!isNew) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.DeleteOutline, "Delete ${initial.name}", tint = MaterialTheme.colorScheme.error) }
            }
            Spacer(Modifier.height(Studio.space.sm))
            Field(name, { name = it; nameErr = null }, "Package name *", error = nameErr, placeholder = "e.g. Bridal Glam Package")
            Spacer(Modifier.height(Studio.space.xs))
            MoneyField(price, { price = it }, "Package price")
            Spacer(Modifier.height(Studio.space.xs))
            Field(desc, { desc = it }, "Description (optional)", singleLine = false, minLines = 2)
            Spacer(Modifier.height(Studio.space.md))
            Text("Included services", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(Studio.space.xxs))
            if (services.isEmpty()) {
                Text("Add services first to build a package.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            sorted.forEachIndexed { i, s ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                val q = qty[s.id] ?: 0
                Row(Modifier.fillMaxWidth().padding(vertical = Studio.space.xxs), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.name, style = MaterialTheme.typography.bodyMedium, color = if (q > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(Money.format(s.ratePaise), style = MaterialTheme.typography.bodySmall.merge(MoneyStyle), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { if (q <= 1) qty.remove(s.id) else qty[s.id] = q - 1 }, enabled = q > 0) { Icon(Icons.Outlined.Remove, "One less ${s.name}") }
                    Text(q.toString(), style = MaterialTheme.typography.titleSmall.merge(MoneyStyle), textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = Studio.space.xl),
                        color = if (q > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = { qty[s.id] = (q + 1).coerceAtMost(99) }) { Icon(Icons.Outlined.Add, "One more ${s.name}", tint = MaterialTheme.colorScheme.primary) }
                }
            }
            Spacer(Modifier.height(Studio.space.sm))
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Studio.space.sm)) {
                    Row { Text("Services separately", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium); MoneyText(sum, style = MaterialTheme.typography.bodyMedium) }
                    Row { Text("Package price", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium); MoneyText(price, style = MaterialTheme.typography.bodyMedium) }
                    if (sum > 0 && price > 0) {
                        Spacer(Modifier.height(Studio.space.xxs))
                        when {
                            sum > price -> Text("You save ${Money.format(sum - price)} (${((sum - price) * 100 / sum)}% off)", color = Studio.colors.paid, style = MaterialTheme.typography.titleSmall)
                            sum < price -> Text("Package costs ${Money.format(price - sum)} more than the services separately", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            else -> Text("Same as booking separately", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (price == 0L && sum > 0) {
                        TextButton(onClick = { price = sum }, contentPadding = PaddingValues(0.dp)) { Text("Use ${Money.format(sum)} as package price") }
                    }
                }
            }
            Spacer(Modifier.height(Studio.space.lg))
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
                modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch),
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
