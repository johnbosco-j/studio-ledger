package com.lincyapps.studioledger.ui.bookings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.Booking
import com.lincyapps.studioledger.data.BookingEvent
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.OCCASIONS
import com.lincyapps.studioledger.data.SOURCES
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.notify.Reminders
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ClientPickerSheet
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.DateField
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.KV
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.components.TimeField
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material.icons.outlined.EventNote

private data class CatalogueOption(val label: String, val sub: String, val ratePaise: Long, val serviceId: String?)

private fun newEvent(date: Long, occasion: String = "Bridal", venue: String = "") =
    BookingEvent(id = newId(), occasion = occasion, date = date, venue = venue)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookingEditScreen(nav: NavHostController, bookingId: String?, date: Long?, clientId: String?) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val ctx = LocalContext.current

    val existing = remember(bookingId) { repo.booking(bookingId) }
    val initial = remember(bookingId) {
        existing ?: Booking(
            id = newId(), clientId = clientId.orEmpty(), status = BookingStatus.CONFIRMED,
            events = listOf(newEvent(date ?: Dates.today())),
        )
    }
    var draft by remember(bookingId) { mutableStateOf(initial) }
    var wantsTrial by remember(bookingId) { mutableStateOf(existing?.let { it.trialDate != null || it.trialFeePaise > 0 } ?: false) }
    var showPicker by remember { mutableStateOf(false) }
    var errors by remember { mutableStateOf<List<String>>(emptyList()) }
    var rateKeys by remember { mutableStateOf(mapOf<String, Int>()) }
    var customTag by remember { mutableStateOf("") }
    var confirmDiscard by remember { mutableStateOf(false) }
    var removeEventId by remember { mutableStateOf<String?>(null) }

    val client: Client? = data.clients.firstOrNull { it.id == draft.clientId }
    val dirty = draft != initial
    val total = draft.estimatedTotal()

    val catalogue = remember(data.packages, data.services) {
        data.packages.map { CatalogueOption(it.name, "Package", it.ratePaise, null) } +
            data.services.filter { it.active }.sortedBy { it.sortOrder }.map { CatalogueOption(it.name, it.category, it.ratePaise, it.id) }
    }

    fun updateEvent(id: String, f: (BookingEvent) -> BookingEvent) {
        draft = draft.copy(events = draft.events.map { if (it.id == id) f(it) else it })
        errors = emptyList()
    }

    fun conflictsFor(e: BookingEvent): List<String> {
        val clients = data.clients.associateBy { it.id }
        return data.bookings
            .filter { it.id != draft.id && it.status != BookingStatus.CANCELLED }
            .flatMap { b -> b.events.filter { it.date == e.date }.map { b to it } }
            .sortedBy { it.second.startMin ?: Int.MAX_VALUE }
            .map { (b, ev) ->
                val who = clients[b.clientId]?.name ?: "Another client"
                val time = Dates.timeRange(ev.startMin, ev.endMin).ifBlank { "time not set" }
                "$who · ${ev.occasion} · $time"
            }
    }

    fun exit() { if (dirty) confirmDiscard = true else nav.popBackStack() }

    fun save() {
        val errs = mutableListOf<String>()
        if (client == null) errs += "Choose a client for this booking."
        if (draft.events.isEmpty()) errs += "Add at least one event day."
        draft.events.forEach { e ->
            val s = e.startMin; val en = e.endMin
            if (s != null && en != null && en <= s) errs += "${e.occasion} on ${Dates.short(e.date)}: end time must be after the start time."
            if (e.peopleCount !in 1..99) errs += "${e.occasion} on ${Dates.short(e.date)}: people must be between 1 and 99."
        }
        if (wantsTrial && draft.trialDate == null && draft.trialFeePaise == 0L) errs += "Add a trial date or fee, or switch the trial off."
        if (errs.isNotEmpty()) {
            errors = errs
            Toast.makeText(ctx, errs.first(), Toast.LENGTH_SHORT).show()
            return
        }
        val final = draft.copy(
            title = draft.title.trim(),
            staffNames = draft.staffNames.trim(),
            notes = draft.notes.trim(),
            events = draft.events
                .map { it.copy(venue = it.venue.trim(), packageName = it.packageName.trim()) }
                .sortedWith(compareBy({ it.date }, { it.startMin ?: Int.MAX_VALUE })),
            tags = draft.tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
        ).let { if (wantsTrial) it.copy(trialNotes = it.trialNotes.trim()) else it.copy(trialDate = null, trialFeePaise = 0, trialPaid = false, trialNotes = "") }
        repo.upsertBooking(final)
        Reminders.rescheduleAll(ctx, repo.data.value)
        Toast.makeText(ctx, if (existing == null) "Booking added" else "Booking updated", Toast.LENGTH_SHORT).show()
        if (existing != null) {
            nav.popBackStack()
        } else {
            val cur = nav.currentBackStackEntry?.destination?.id
            nav.navigate(Routes.bookingDetail(final.id)) {
                if (cur != null) popUpTo(cur) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    BackHandler(enabled = dirty) { confirmDiscard = true }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BackTopBar(if (existing == null) "New booking" else "Edit booking", onBack = { exit() }, actions = {
                TextButton(onClick = { save() }) { Text("Save") }
            })
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = Studio.elevation.floating) {
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        .padding(horizontal = Studio.space.lg, vertical = Studio.space.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Estimated total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FitMoney(total, style = Studio.type.figureL, color = Studio.colors.figure)
                    }
                    Spacer(Modifier.width(Studio.space.sm))
                    Button(onClick = { save() }, modifier = Modifier.heightIn(min = Studio.space.touch)) {
                        Icon(Icons.Outlined.Check, null, Modifier.size(Studio.size.iconSmall))
                        Spacer(Modifier.width(Studio.space.xs))
                        Text(if (existing == null) "Save booking" else "Save changes")
                    }
                }
            }
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Studio.space.gutter, end = Studio.space.gutter, top = pad.calculateTopPadding() + Studio.space.xs, bottom = pad.calculateBottomPadding() + Studio.space.listBottom),
            verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
        ) {
            if (errors.isNotEmpty()) {
                item(key = "errors") {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Accents.sindoor.bg()).padding(Studio.space.md)
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                        Icon(Icons.Outlined.ErrorOutline, null, tint = Accents.sindoor.fg())
                        Spacer(Modifier.width(Studio.space.sm))
                        Column(Modifier.weight(1f)) { errors.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Accents.sindoor.fg()) } }
                    }
                }
            }

            // ---------- client ----------
            item(key = "client") {
                SectionCard(title = "Client") {
                    if (client != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(client.name, size = 44)
                            Spacer(Modifier.width(Studio.space.sm))
                            Column(Modifier.weight(1f)) {
                                Text(client.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val sub = listOf(client.phone, client.city).filter { it.isNotBlank() }.joinToString("  ·  ")
                                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { showPicker = true }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Change") }
                        }
                    } else {
                        OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch), shape = RoundedCornerShape(Studio.radius.tile)) {
                            Icon(Icons.Outlined.PersonAdd, null, Modifier.size(Studio.size.iconSmall))
                            Spacer(Modifier.width(Studio.space.xs))
                            Text("Choose or add client")
                        }
                        if (errors.any { it.startsWith("Choose a client") }) {
                            Spacer(Modifier.height(Studio.space.xs))
                            Text("A booking needs a client.", color = Studio.colors.owed, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // ---------- basics ----------
            item(key = "basics") {
                SectionCard(title = "Booking") {
                    Field(draft.title, { draft = draft.copy(title = it) }, "Title (optional)", placeholder = "e.g. Ananya's wedding")
                    Spacer(Modifier.height(Studio.space.sm))
                    Text("Status", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Studio.space.xs))
                    ChoiceChips(BookingStatus.entries.toList(), draft.status, { it.label }, { draft = draft.copy(status = it) })
                }
            }

            // ---------- events ----------
            item(key = "eventsHeader") {
                SectionTitle("Event days", meta = if (draft.events.size == 1) "1 day" else "${draft.events.size} days")
            }
            itemsIndexed(draft.events, key = { _, e -> e.id }) { index, e ->
                EventEditor(
                    index = index,
                    event = e,
                    canRemove = draft.events.size > 1,
                    conflicts = conflictsFor(e),
                    catalogue = catalogue,
                    rateKey = rateKeys[e.id] ?: 0,
                    onChange = { f -> updateEvent(e.id, f) },
                    onPick = { opt ->
                        updateEvent(e.id) { it.copy(packageName = opt.label, serviceId = opt.serviceId, ratePaise = opt.ratePaise) }
                        rateKeys = rateKeys + (e.id to (rateKeys[e.id] ?: 0) + 1)
                    },
                    onRemove = { removeEventId = e.id },
                    modifier = Modifier.animateItem().staggerIn(index + 2, e.id),
                )
            }
            item(key = "addEvent") {
                OutlinedButton(
                    onClick = {
                        val last = draft.events.maxByOrNull { it.date }
                        val ev = newEvent(date = (last?.date ?: date ?: Dates.today()) + if (last != null) 1 else 0, occasion = "Reception", venue = last?.venue.orEmpty())
                        draft = draft.copy(events = draft.events + ev)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch),
                    shape = RoundedCornerShape(Studio.radius.card),
                ) {
                    Icon(Icons.Outlined.Add, null, Modifier.size(Studio.size.iconSmall))
                    Spacer(Modifier.width(Studio.space.xs))
                    Text("Add another day")
                }
            }

            // ---------- trial ----------
            item(key = "trial") {
                SectionCard(title = "Trial") {
                    SwitchRow("Client wants a trial", "Book a trial look before the big day", wantsTrial) { wantsTrial = it }
                    AnimatedVisibility(wantsTrial) {
                        Column(Modifier.padding(top = Studio.space.xs), verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                            // Stacked, not side by side: two fields in a row are unreadable at 320 dp / 200% font.
                            DateField(draft.trialDate, { draft = draft.copy(trialDate = it) }, "Trial date", Modifier.fillMaxWidth(), clearable = true)
                            MoneyField(draft.trialFeePaise, { draft = draft.copy(trialFeePaise = it) }, "Trial fee", Modifier.fillMaxWidth())
                            SwitchRow("Trial fee paid", null, draft.trialPaid) { draft = draft.copy(trialPaid = it) }
                            SwitchRow("Deduct trial fee from final bill", "Added as a trial credit on the invoice", draft.trialDeduct) { draft = draft.copy(trialDeduct = it) }
                            Field(draft.trialNotes, { draft = draft.copy(trialNotes = it) }, "Trial notes", singleLine = false, minLines = 2, placeholder = "Look references, skin notes, preferences")
                        }
                    }
                }
            }

            // ---------- tags ----------
            item(key = "tags") {
                SectionCard(title = "Tags") {
                    val all = (PRESET_TAGS + draft.tags).distinct()
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs), verticalArrangement = Arrangement.spacedBy(Studio.space.xxs)) {
                        all.forEach { t ->
                            val on = t in draft.tags
                            FilterChip(
                                selected = on,
                                onClick = { draft = draft.copy(tags = if (on) draft.tags - t else draft.tags + t) },
                                label = { Text(t) },
                                leadingIcon = if (on) ({ Icon(Icons.Outlined.Check, null, Modifier.size(Studio.size.iconSmall)) }) else null,
                            )
                        }
                    }
                    Spacer(Modifier.height(Studio.space.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customTag, onValueChange = { customTag = it.take(30) },
                            label = { Text("Custom tag") }, singleLine = true, modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.small,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        )
                        Spacer(Modifier.width(Studio.space.xs))
                        FilledTonalIconButton(
                            enabled = customTag.isNotBlank(),
                            modifier = Modifier.size(Studio.space.touch),
                            onClick = {
                                val t = customTag.trim()
                                if (t.isNotEmpty() && t !in draft.tags) draft = draft.copy(tags = draft.tags + t)
                                customTag = ""
                            },
                        ) { Icon(Icons.Outlined.Add, "Add tag") }
                    }
                }
            }

            // ---------- details ----------
            item(key = "details") {
                SectionCard(title = "More details") {
                    Field(draft.staffNames, { draft = draft.copy(staffNames = it) }, "Staff / artists", placeholder = "e.g. Meera, Kavya")
                    Spacer(Modifier.height(Studio.space.sm))
                    Text("Source", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Studio.space.xs))
                    ChoiceChips(SOURCES, draft.source.ifBlank { null }, { it }, { s -> draft = draft.copy(source = if (draft.source == s) "" else s) })
                    Spacer(Modifier.height(Studio.space.sm))
                    Field(draft.notes, { draft = draft.copy(notes = it) }, "Notes", singleLine = false, minLines = 3, placeholder = "Outfit colours, jewellery, special requests…")
                }
            }

            // ---------- summary ----------
            item(key = "summary") {
                SectionCard(title = "Summary") {
                    if (draft.events.isEmpty()) {
                        Text("No events yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    draft.events.sortedBy { it.date }.forEach { e ->
                        val label = "${e.occasion} · ${Dates.short(e.date)}" + if (e.peopleCount > 1) "  (${e.peopleCount} × ${Money.format(e.ratePaise)})" else ""
                        KV(label, Money.format(e.totalPaise()))
                    }
                    HorizontalDivider(Modifier.padding(vertical = Studio.space.xs), color = MaterialTheme.colorScheme.outlineVariant)
                    KV("Estimated package total", Money.format(total), bold = true)
                    if (wantsTrial && draft.trialFeePaise > 0) {
                        KV("Trial fee" + if (draft.trialPaid) " (paid)" else "", Money.format(draft.trialFeePaise))
                        if (draft.trialPaid && draft.trialDeduct) {
                            KV("Trial credit on final bill", "−" + Money.format(draft.trialFeePaise))
                            KV("Expected balance", Money.format((total - draft.trialFeePaise).coerceAtLeast(0)), bold = true)
                        }
                    }
                    Spacer(Modifier.height(Studio.space.xxs))
                    Text(
                        "Final amounts, discounts and GST are set on the invoice.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showPicker) {
        ClientPickerSheet(
            clients = data.clients,
            onDismiss = { showPicker = false },
            onPick = { c -> draft = draft.copy(clientId = c.id); errors = emptyList(); showPicker = false },
            onCreate = { name, phone -> Client(id = newId(), name = name, phone = phone).also { repo.upsertClient(it) } },
        )
    }
    if (confirmDiscard) {
        ConfirmDialog(
            title = "Discard changes?", text = "Your edits to this booking will be lost.", confirm = "Discard", destructive = true,
            onDismiss = { confirmDiscard = false }, onConfirm = { nav.popBackStack() },
        )
    }
    removeEventId?.let { rid ->
        val ev = draft.events.firstOrNull { it.id == rid }
        ConfirmDialog(
            title = "Remove this day?",
            text = ev?.let { "${it.occasion} on ${Dates.format(it.date)} will be removed from the booking." } ?: "This event will be removed.",
            confirm = "Remove day", destructive = true,
            onDismiss = { removeEventId = null },
            onConfirm = { draft = draft.copy(events = draft.events.filterNot { it.id == rid }) },
        )
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = Studio.space.xxs), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(Studio.space.sm))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventEditor(
    index: Int,
    event: BookingEvent,
    canRemove: Boolean,
    conflicts: List<String>,
    catalogue: List<CatalogueOption>,
    rateKey: Int,
    onChange: ((BookingEvent) -> BookingEvent) -> Unit,
    onPick: (CatalogueOption) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    val accent = Accents.occasion(event.occasion)
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card).height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
        Box(Modifier.width(Studio.size.statusBar * 2).fillMaxHeight().background(accent.fg()))
        Column(Modifier.weight(1f).padding(Studio.space.md), verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AccentTile(Icons.Outlined.EventNote, accent)
                Spacer(Modifier.width(Studio.space.sm))
                Column(Modifier.weight(1f)) {
                    Text("Day ${index + 1}", style = MaterialTheme.typography.labelLarge, color = accent.fg())
                    Text(Dates.day(event.date), style = MaterialTheme.typography.headlineSmall)
                }
                if (canRemove) IconButton(onClick = onRemove) { Icon(Icons.Outlined.DeleteOutline, "Remove day ${index + 1}", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }

            OccasionChips(event.occasion) { o -> onChange { it.copy(occasion = o) } }

            DateField(event.date, { d -> if (d != null) onChange { it.copy(date = d) } }, "Date")

            if (conflicts.isNotEmpty()) {
                Box(Modifier.clip(RoundedCornerShape(Studio.radius.tile)).background(Accents.haldi.bg())) {
                    Row(Modifier.fillMaxWidth().padding(Studio.space.sm)) {
                        Icon(Icons.Outlined.WarningAmber, null, tint = Accents.haldi.fg(), modifier = Modifier.size(Studio.size.icon))
                        Spacer(Modifier.width(Studio.space.sm))
                        Column {
                            Text(
                                if (conflicts.size == 1) "You already have a booking on this date" else "You already have ${conflicts.size} bookings on this date",
                                style = MaterialTheme.typography.labelLarge, color = Accents.haldi.fg(),
                            )
                            conflicts.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface) }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                TimeField(event.startMin, { m -> onChange { it.copy(startMin = m) } }, "Start", Modifier.weight(1f))
                TimeField(event.endMin, { m -> onChange { it.copy(endMin = m) } }, "Ready by", Modifier.weight(1f))
            }
            val s = event.startMin; val en = event.endMin
            if (s != null && en != null && en <= s) {
                Text("Ready-by time must be after the start time.", style = MaterialTheme.typography.bodySmall, color = Studio.colors.owed)
            }

            Field(event.venue, { v -> onChange { it.copy(venue = v) } }, "Venue", leading = Icons.Outlined.Place, placeholder = "Hall, hotel or home address")

            Box {
                Field(
                    event.packageName, { v -> onChange { it.copy(packageName = v) } }, "Package / service",
                    leading = Icons.Outlined.Inventory2, placeholder = "e.g. HD Bridal Makeup",
                )
            }
            if (catalogue.isNotEmpty()) {
                Box {
                    TextButton(onClick = { menu = true }, contentPadding = PaddingValues(horizontal = Studio.space.xxs), modifier = Modifier.heightIn(min = Studio.space.touch)) {
                        Text("Pick from your services & packages")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, modifier = Modifier.widthIn(min = Studio.size.chart + Studio.space.xxxl * 2.5f)) {
                        catalogue.forEach { opt ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(opt.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(opt.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Spacer(Modifier.width(Studio.space.sm))
                                        Text(Money.format(opt.ratePaise), style = MaterialTheme.typography.labelLarge)
                                    }
                                },
                                onClick = { onPick(opt); menu = false },
                            )
                        }
                    }
                }
            }

            // Rate gets the full width; the stepper sits on its own row so neither is squeezed at 320 dp.
            key(event.id, rateKey) {
                MoneyField(event.ratePaise, { p -> onChange { it.copy(ratePaise = p) } }, "Rate per person", Modifier.fillMaxWidth())
            }
            PeopleStepper(event.peopleCount) { n -> onChange { it.copy(peopleCount = n) } }

            Box(Modifier.clip(RoundedCornerShape(Studio.radius.tile)).background(accent.bg())) {
                Column(Modifier.fillMaxWidth().padding(horizontal = Studio.space.md, vertical = Studio.space.sm)) {
                    Text(
                        if (event.peopleCount > 1) "Event total · ${event.peopleCount} × ${Money.format(event.ratePaise)}" else "Event total",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FitMoney(event.totalPaise(), style = Studio.type.figureM, color = accent.fg(), modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun PeopleStepper(count: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("People", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = { onChange((count - 1).coerceAtLeast(1)) }, enabled = count > 1, modifier = Modifier.size(Studio.space.touch)) {
                Icon(Icons.Outlined.Remove, "Fewer people", Modifier.size(Studio.size.iconSmall))
            }
            Text("$count", style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = Studio.space.xxl).padding(horizontal = Studio.space.xxs).semantics { contentDescription = "$count ${if (count == 1) "person" else "people"}" }, color = if (count > 1) MaterialTheme.colorScheme.primary else Color.Unspecified, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            FilledTonalIconButton(onClick = { onChange((count + 1).coerceAtMost(99)) }, enabled = count < 99, modifier = Modifier.size(Studio.space.touch)) {
                Icon(Icons.Outlined.Add, "More people", Modifier.size(Studio.size.iconSmall))
            }
        }
    }
}

/** Form section: Gloock title above a white borderless card. */
@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        SectionTitle(title)
        WhiteCard(content = content)
    }
}

/** Occasion chips, each tinted with its occasion colour so the calendar and form agree. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OccasionChips(selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs), verticalArrangement = Arrangement.spacedBy(Studio.space.xxs)) {
        OCCASIONS.forEach { o ->
            val a = Accents.occasion(o)
            val on = o == selected
            FilterChip(
                selected = on,
                onClick = { onSelect(o) },
                label = { Text(o) },
                leadingIcon = { StatusDot(a.fg()) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = a.bg(),
                    selectedLabelColor = a.fg(),
                    selectedLeadingIconColor = a.fg(),
                ),
            )
        }
    }
}
