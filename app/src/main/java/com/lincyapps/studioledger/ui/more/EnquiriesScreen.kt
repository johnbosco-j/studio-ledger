package com.lincyapps.studioledger.ui.more

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Booking
import com.lincyapps.studioledger.data.BookingEvent
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.Enquiry
import com.lincyapps.studioledger.data.EnquiryStatus
import com.lincyapps.studioledger.data.OCCASIONS
import com.lincyapps.studioledger.data.SOURCES
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.DateField
import com.lincyapps.studioledger.ui.components.EmptyState
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.components.SectionCard
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.enquiryStatusColor
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Danger
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import com.lincyapps.studioledger.ui.theme.Success

// =====================================================================
// Enquiries list
// =====================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnquiriesScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var filter by rememberSaveable { mutableStateOf<String?>(null) } // EnquiryStatus name, null = all
    val today = Dates.today()
    val all = data.enquiries
    val counts = remember(all) { EnquiryStatus.entries.associateWith { s -> all.count { it.status == s } } }
    val won = counts[EnquiryStatus.WON] ?: 0
    val closedLost = counts[EnquiryStatus.LOST] ?: 0
    val rate = if (all.isEmpty()) 0 else (won * 100 / all.size)

    val grouped = remember(all, filter) {
        EnquiryStatus.entries
            .filter { filter == null || it.name == filter }
            .map { s ->
                s to all.filter { it.status == s }.sortedWith(
                    compareBy<Enquiry> { it.followUpDate ?: Long.MAX_VALUE }.thenByDescending { it.createdAt },
                )
            }
            .filter { it.second.isNotEmpty() }
    }

    Scaffold(
        topBar = {
            BackTopBar("Enquiries", onBack = { nav.popBackStack() }, actions = {
                TextButton(onClick = { nav.go(Routes.enquiryEdit()) }) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("New enquiry")
                }
            })
        },
    ) { pad ->
        if (all.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(pad), verticalArrangement = Arrangement.Center) {
                EmptyState(
                    Icons.Outlined.PersonSearch, "No enquiries yet",
                    "Log every lead from Instagram, WhatsApp or walk-ins, set a follow-up date and convert it to a quote or booking in one tap.",
                ) { Button(onClick = { nav.go(Routes.enquiryEdit()) }) { Text("Add first enquiry") } }
            }
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 8.dp, bottom = pad.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "metric") {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(Icons.AutoMirrored.Outlined.TrendingUp, Success)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Conversion rate", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$rate%", style = MaterialTheme.typography.headlineSmall.merge(MoneyStyle))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("$won won · $closedLost lost", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${all.size} total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { rate / 100f }, modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = Success, trackColor = MaterialTheme.colorScheme.surfaceContainerLowest, drawStopIndicator = {},
                        )
                    }
                }
            }
            item(key = "filters") {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("All ${all.size}") })
                    EnquiryStatus.entries.forEach { s ->
                        FilterChip(selected = filter == s.name, onClick = { filter = if (filter == s.name) null else s.name }, label = { Text("${s.label} ${counts[s] ?: 0}") })
                    }
                }
            }
            if (grouped.isEmpty()) {
                item(key = "none") {
                    Text("Nothing here yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                }
            }
            grouped.forEach { (status, list) ->
                item(key = "h-${status.name}") {
                    Row(Modifier.padding(top = 8.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(status.label, style = MaterialTheme.typography.titleSmall, color = enquiryStatusColor(status))
                        Spacer(Modifier.width(8.dp))
                        Text("${list.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(list, key = { it.id }) { e ->
                    EnquiryCard(e, today, onClick = { nav.go(Routes.enquiryEdit(e.id)) }, onCall = { Share.call(context, e.phone) })
                }
            }
        }
    }
}

@Composable
private fun EnquiryCard(e: Enquiry, today: Long, onClick: () -> Unit, onCall: () -> Unit) {
    Surface(
        onClick = onClick, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(e.name, size = 40)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = listOf(e.occasion, e.source).filter { it.isNotBlank() }.joinToString(" · ")
                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                StatusPill(e.status.label, enquiryStatusColor(e.status))
                if (e.phone.isNotBlank()) IconButton(onClick = onCall) { Icon(Icons.Outlined.Call, "Call", tint = MaterialTheme.colorScheme.primary) }
            }
            val hasMeta = e.desiredDate != null || e.budgetPaise != null || e.followUpDate != null
            if (hasMeta) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    e.desiredDate?.let { Meta(Icons.Outlined.Event, Dates.format(it)) }
                    e.budgetPaise?.takeIf { it > 0 }?.let { Meta(Icons.Outlined.CurrencyRupee, Money.format(it, symbol = false)) }
                    e.followUpDate?.let {
                        val open = e.status == EnquiryStatus.NEW || e.status == EnquiryStatus.FOLLOW_UP
                        val overdue = open && it < today
                        val due = open && it == today
                        Meta(
                            Icons.Outlined.NotificationsActive,
                            when { overdue -> "Overdue ${Dates.short(it)}"; due -> "Today"; else -> Dates.short(it) },
                            color = if (overdue) Danger else if (due) MaterialTheme.colorScheme.primary else null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Meta(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: androidx.compose.ui.graphics.Color? = null) {
    val c = color ?: MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = c, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.bodySmall.merge(MoneyStyle), color = c)
    }
}

// =====================================================================
// Enquiry editor
// =====================================================================

private fun digits10(phone: String) = phone.filter { it.isDigit() }.takeLast(10)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnquiryEditScreen(nav: NavHostController, enquiryId: String?) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val existing = remember(enquiryId) { repo.enquiry(enquiryId) }
    val id = remember(enquiryId) { existing?.id ?: newId() }
    val saved = data.enquiries.firstOrNull { it.id == id }
    val isSaved = saved != null

    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(existing?.phone.orEmpty()) }
    var occasion by rememberSaveable { mutableStateOf(existing?.occasion ?: "") }
    var desired by rememberSaveable { mutableStateOf(existing?.desiredDate) }
    var budget by rememberSaveable { mutableStateOf(existing?.budgetPaise ?: 0L) }
    var source by rememberSaveable { mutableStateOf(existing?.source ?: "Instagram") }
    var followUp by rememberSaveable { mutableStateOf(existing?.followUpDate ?: if (existing == null) Dates.today() + 1 else null) }
    var status by rememberSaveable { mutableStateOf(existing?.status ?: EnquiryStatus.NEW) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmLost by remember { mutableStateOf(false) }

    fun current(): Enquiry {
        val base = repo.enquiry(id) ?: Enquiry(id = id, name = "")
        return base.copy(
            name = name.trim(), phone = phone.trim(), occasion = occasion, desiredDate = desired,
            budgetPaise = budget.takeIf { it > 0 }, source = source, followUpDate = followUp, status = status, notes = notes.trim(),
        )
    }

    fun validate(): Boolean {
        nameError = if (name.isBlank()) "Please enter the client's name" else null
        val d = phone.filter { it.isDigit() }
        phoneError = if (phone.isNotBlank() && d.length < 10) "Phone number looks too short" else null
        return nameError == null && phoneError == null
    }

    fun save(silent: Boolean = false): Enquiry? {
        if (!validate()) { context.toast("Please fix the highlighted fields"); return null }
        val e = current()
        repo.upsertEnquiry(e)
        if (!silent) context.toast(if (isSaved) "Enquiry updated" else "Enquiry saved")
        return repo.enquiry(id)
    }

    /** Find a client by phone (last 10 digits) or exact name; create one if none. */
    fun ensureClient(e: Enquiry): String {
        val d = repo.data.value
        e.clientId?.let { cid -> if (d.clients.any { it.id == cid }) return cid }
        val p10 = digits10(e.phone)
        val match = (if (p10.length == 10) d.clients.firstOrNull { digits10(it.phone) == p10 } else null)
            ?: d.clients.firstOrNull { it.name.trim().equals(e.name.trim(), ignoreCase = true) }
        if (match != null) return match.id
        val c = Client(id = newId(), name = e.name.trim(), phone = e.phone.trim(), source = e.source, notes = e.notes)
        repo.upsertClient(c)
        return c.id
    }

    fun convertToQuote() {
        val e = save(silent = true) ?: return
        repo.bill(e.linkedBillId)?.let { b ->
            context.toast("Opening the linked quotation")
            nav.go(if (b.status == com.lincyapps.studioledger.data.BillStatus.DRAFT) Routes.billEdit(billId = b.id, type = b.type) else Routes.billDetail(b.id))
            return
        }
        val clientId = ensureClient(e)
        val quote = repo.blankBill(BillType.QUOTATION, clientId).copy(title = e.occasion)
        repo.saveBill(quote)
        repo.upsertEnquiry(e.copy(status = EnquiryStatus.QUOTED, linkedBillId = quote.id, clientId = clientId))
        status = EnquiryStatus.QUOTED
        context.toast("Quotation draft created")
        nav.go(Routes.billEdit(billId = quote.id, type = BillType.QUOTATION))
    }

    fun convertToBooking() {
        if (desired == null) { context.toast("Pick the desired date first, then convert", long = true); return }
        val e = save(silent = true) ?: return
        repo.booking(e.linkedBookingId)?.let { bk ->
            context.toast("Opening the linked booking")
            nav.go(Routes.bookingDetail(bk.id))
            return
        }
        val clientId = ensureClient(e)
        val booking = Booking(
            id = newId(), clientId = clientId, title = e.occasion, status = BookingStatus.CONFIRMED,
            events = listOf(BookingEvent(id = newId(), occasion = e.occasion.ifBlank { "Bridal" }, date = e.desiredDate ?: Dates.today())),
            source = e.source, notes = e.notes,
        )
        repo.upsertBooking(booking)
        repo.upsertEnquiry(e.copy(status = EnquiryStatus.WON, linkedBookingId = booking.id, clientId = clientId))
        status = EnquiryStatus.WON
        context.toast("Booking created — add time, venue and price")
        nav.go(Routes.bookingEdit(id = booking.id))
    }

    Scaffold(
        topBar = {
            BackTopBar(if (isSaved) "Enquiry" else "New enquiry", onBack = { nav.popBackStack() }, actions = {
                if (isSaved) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.DeleteOutline, "Delete") }
                TextButton(onClick = { if (save() != null && !isSaved) nav.popBackStack() }) { Text("Save") }
            })
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (isSaved) {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(name.ifBlank { "?" }, size = 44)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(name.ifBlank { "Unnamed" }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "Added ${Dates.format(java.time.Instant.ofEpochMilli(saved!!.createdAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay())}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(status.label, enquiryStatusColor(status))
                    }
                    if (phone.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { Share.call(context, phone) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.Call, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Call")
                            }
                            OutlinedButton(onClick = { Share.whatsappText(context, phone, "Hi ${name.trim().split(" ").first()}, ") }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.AutoMirrored.Outlined.Chat, null, modifier = Modifier.size(18.dp), tint = Success); Spacer(Modifier.width(6.dp)); Text("WhatsApp")
                            }
                        }
                    }
                }
            }

            SectionCard(title = "Contact") {
                Field(name, { name = it; if (nameError != null) nameError = null }, "Name *", error = nameError)
                Spacer(Modifier.height(10.dp))
                Field(
                    phone, { phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16); if (phoneError != null) phoneError = null },
                    "Phone", keyboard = KeyboardType.Phone, leading = Icons.Outlined.Phone, error = phoneError,
                )
            }

            SectionCard(title = "Occasion") {
                ChoiceChips(OCCASIONS, occasion.ifBlank { null }, { it }, { occasion = if (occasion == it) "" else it })
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DateField(desired, { desired = it }, "Desired date", Modifier.weight(1f), clearable = true)
                    MoneyField(budget, { budget = it }, "Budget", Modifier.weight(1f))
                }
            }

            SectionCard(title = "Source") {
                ChoiceChips(SOURCES, source, { it }, { source = it })
            }

            SectionCard(title = "Status & follow-up") {
                ChoiceChips(EnquiryStatus.entries.toList(), status, { it.label }, { status = it })
                Spacer(Modifier.height(12.dp))
                DateField(followUp, { followUp = it }, "Follow-up date", clearable = true)
                val open = status == EnquiryStatus.NEW || status == EnquiryStatus.FOLLOW_UP
                followUp?.let {
                    if (open && it < Dates.today()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Follow-up is overdue", color = Danger, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            SectionCard(title = "Notes") {
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it }, modifier = Modifier.fillMaxWidth(), minLines = 3,
                    placeholder = { Text("Look references, number of people, venue, special requests…") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), shape = MaterialTheme.shapes.small,
                )
            }

            if (isSaved) {
                SectionCard(title = "Next step") {
                    val linkedBill = saved?.linkedBillId?.let { repo.bill(it) }
                    val linkedBooking = saved?.linkedBookingId?.let { repo.booking(it) }
                    FilledTonalButton(onClick = { convertToQuote() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.RequestQuote, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                        Text(if (linkedBill != null) "Open quotation ${linkedBill.number ?: "(draft)"}" else "Convert to quotation")
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { convertToBooking() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.EventAvailable, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                        Text(if (linkedBooking != null) "Open booking" else "Convert to booking")
                    }
                    if (status != EnquiryStatus.LOST && status != EnquiryStatus.WON) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { confirmLost = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.ThumbDown, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Mark lost")
                        }
                    }
                }
            } else {
                Button(onClick = { if (save() != null) nav.popBackStack() }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Save enquiry") }
            }
            Spacer(Modifier.navigationBarsPadding())
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete enquiry?", text = "This removes ${name.ifBlank { "this enquiry" }} from your pipeline. Linked quotations and bookings are kept.",
            confirm = "Delete", destructive = true, onDismiss = { confirmDelete = false },
            onConfirm = { repo.deleteEnquiry(id); context.toast("Enquiry deleted"); nav.popBackStack() },
        )
    }
    if (confirmLost) {
        ConfirmDialog(
            title = "Mark as lost?", text = "The enquiry moves to Lost and drops out of your follow-ups.",
            confirm = "Mark lost", onDismiss = { confirmLost = false },
            onConfirm = {
                if (validate()) {
                    status = EnquiryStatus.LOST
                    repo.upsertEnquiry(current().copy(status = EnquiryStatus.LOST))
                    context.toast("Marked as lost")
                }
            },
        )
    }
}
