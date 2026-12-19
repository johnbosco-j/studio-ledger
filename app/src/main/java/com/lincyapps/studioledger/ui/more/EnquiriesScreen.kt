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
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.enquiryStatusColor
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg
import com.lincyapps.studioledger.ui.components.AccentSpine
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.staggerIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.lincyapps.studioledger.ui.theme.MoneyStyle

// =====================================================================
// Enquiries list
// =====================================================================

internal fun EnquiryStatus.accent(): Accent = when (this) {
    EnquiryStatus.NEW -> Accents.peacock
    EnquiryStatus.FOLLOW_UP -> Accents.haldi
    EnquiryStatus.QUOTED -> Accents.plum
    EnquiryStatus.WON -> Accents.mehendi
    EnquiryStatus.LOST -> Accents.slate
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { BackTopBar("Enquiries", onBack = { nav.popBackStack() }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { nav.go(Routes.enquiryEdit()) },
                icon = { Icon(Icons.Outlined.Add, null) }, text = { Text("New enquiry") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()), contentAlignment = Alignment.TopCenter) {
            if (all.isEmpty()) {
                IllustratedEmpty(
                    Icons.Outlined.PersonSearch, Accents.haldi, "No enquiries yet",
                    "Log every lead from Instagram, WhatsApp or walk-ins. Set a follow-up date and turn it into a quote or booking in one tap.",
                    Modifier.padding(top = Studio.space.xxl),
                ) { Button(onClick = { nav.go(Routes.enquiryEdit()) }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Add enquiry") } }
                return@Box
            }
            LazyColumn(
                Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth(),
                contentPadding = PaddingValues(start = Studio.space.gutter, end = Studio.space.gutter, top = Studio.space.xs, bottom = Studio.space.listBottom),
                verticalArrangement = Arrangement.spacedBy(Studio.space.xs),
            ) {
                item(key = "metric") {
                    WhiteCard(Modifier.staggerIn(0, "metric")) {
                        Column(Modifier.padding(Studio.space.md)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AccentTile(Icons.AutoMirrored.Outlined.TrendingUp, Accents.mehendi)
                                Spacer(Modifier.width(Studio.space.sm))
                                Column(Modifier.weight(1f)) {
                                    Text("$rate%", style = Studio.type.figureL, color = Studio.colors.figure)
                                    Text("of enquiries became bookings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.height(Studio.space.sm))
                            LinearProgressIndicator(
                                progress = { rate / 100f }, modifier = Modifier.fillMaxWidth().height(Studio.space.xs),
                                color = Accents.mehendi.fg(), trackColor = Accents.mehendi.bg(), drawStopIndicator = {},
                            )
                            Spacer(Modifier.height(Studio.space.xs))
                            Text("$won won · $closedLost lost · ${all.size} total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item(key = "pipeline") {
                    Column(Modifier.staggerIn(1, "pipeline")) {
                        SectionTitle("Pipeline", meta = filter?.let { f -> EnquiryStatus.entries.firstOrNull { it.name == f } }?.let { "Showing ${it.label.lowercase()}" } ?: "Tap a stage to filter", action = {
                            if (filter != null) TextButton(onClick = { filter = null }) { Text("Show all") }
                        })
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs), verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                            EnquiryStatus.entries.forEach { st ->
                                StageTile(st, counts[st] ?: 0, selected = filter == st.name) { filter = if (filter == st.name) null else st.name }
                            }
                        }
                    }
                }
                if (grouped.isEmpty()) {
                    item(key = "none") {
                        Text("No enquiries at this stage. Tap Show all to see the rest.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(Studio.space.md))
                    }
                }
                var idx = 2
                grouped.forEach { (status, list) ->
                    item(key = "h-${status.name}") {
                        SectionTitle(status.label, meta = plural(list.size, "enquiry", "enquiries"))
                    }
                    list.forEach { e ->
                        val i = idx++
                        item(key = e.id) {
                            EnquiryCard(e, today, Modifier.staggerIn(i, e.id), onClick = { nav.go(Routes.enquiryEdit(e.id)) }, onCall = { Share.call(context, e.phone) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageTile(status: EnquiryStatus, count: Int, selected: Boolean, onClick: () -> Unit) {
    val accent = status.accent()
    val shape = RoundedCornerShape(Studio.radius.card)
    Column(
        Modifier.widthIn(min = Studio.size.rowMin + Studio.space.md).clip(shape)
            .background(accent.bg())
            .then(if (selected) Modifier.border(Studio.space.xxs / 2, accent.fg(), shape) else Modifier)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = Studio.space.sm, vertical = Studio.space.xs),
    ) {
        Text(count.toString(), style = Studio.type.figureL, color = accent.fg())
        Text(status.label, style = MaterialTheme.typography.labelMedium, color = accent.fg())
    }
}

@Composable
private fun EnquiryCard(e: Enquiry, today: Long, modifier: Modifier = Modifier, onClick: () -> Unit, onCall: () -> Unit) {
    val accent = e.status.accent()
    WhiteCard(modifier, onClick = onClick, onClickLabel = "Open enquiry") {
        Row(Modifier.height(IntrinsicSize.Min)) {
            AccentSpine(accent, Modifier.padding(vertical = Studio.space.sm))
            Column(Modifier.weight(1f).padding(start = Studio.space.sm, end = Studio.space.xxs, top = Studio.space.sm, bottom = Studio.space.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(e.name, size = 40)
                    Spacer(Modifier.width(Studio.space.sm))
                    Column(Modifier.weight(1f)) {
                        Text(e.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val sub = listOf(e.occasion, e.source).filter { it.isNotBlank() }.joinToString(" · ")
                        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (e.phone.isNotBlank()) IconButton(onClick = onCall) { Icon(Icons.Outlined.Call, "Call ${e.name}", tint = MaterialTheme.colorScheme.primary) }
                }
                val hasMeta = e.desiredDate != null || (e.budgetPaise ?: 0) > 0 || e.followUpDate != null
                Spacer(Modifier.height(Studio.space.xs))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.md), verticalArrangement = Arrangement.spacedBy(Studio.space.xxs)) {
                    StatusPill(e.status.label, accent.fg())
                    if (hasMeta) {
                        e.desiredDate?.let { Meta(Icons.Outlined.Event, Dates.format(it)) }
                        e.budgetPaise?.takeIf { it > 0 }?.let { Meta(Icons.Outlined.CurrencyRupee, Money.format(it, symbol = false)) }
                        e.followUpDate?.let {
                            val open = e.status == EnquiryStatus.NEW || e.status == EnquiryStatus.FOLLOW_UP
                            val overdue = open && it < today
                            val due = open && it == today
                            Meta(
                                Icons.Outlined.NotificationsActive,
                                when { overdue -> "Overdue ${Dates.short(it)}"; due -> "Call today"; else -> Dates.short(it) },
                                color = if (overdue) Studio.colors.owed else if (due) MaterialTheme.colorScheme.primary else null,
                            )
                        }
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
        Icon(icon, null, tint = c, modifier = Modifier.size(Studio.size.iconSmall))
        Spacer(Modifier.width(Studio.space.xxs))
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
        nameError = if (name.isBlank()) "Enter the client's name" else null
        val d = phone.filter { it.isDigit() }
        phoneError = if (phone.isNotBlank() && d.length < 10) "Enter a 10-digit mobile number" else null
        return nameError == null && phoneError == null
    }

    fun save(silent: Boolean = false): Enquiry? {
        if (!validate()) { context.toast("Fix the fields marked in red, then save"); return null }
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
                if (isSaved) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.DeleteOutline, "Delete enquiry") }
                TextButton(onClick = { if (save() != null && !isSaved) nav.popBackStack() }) { Text("Save") }
            })
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = Studio.space.gutter).padding(top = Studio.space.xs, bottom = Studio.space.listBottom),
        ) {
            if (isSaved) {
                WhiteCard { Column(Modifier.padding(Studio.space.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(name.ifBlank { "?" }, size = 44)
                        Spacer(Modifier.width(Studio.space.sm))
                        Column(Modifier.weight(1f)) {
                            Text(name.ifBlank { "Unnamed" }, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            saved?.createdAt?.takeIf { it > 0 }?.let { at ->
                                Text(
                                    "Added ${Dates.format(java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay())}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        StatusPill(status.label, status.accent().fg())
                    }
                    if (phone.isNotBlank()) {
                        Spacer(Modifier.height(Studio.space.sm))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs), verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                            OutlinedButton(onClick = { Share.call(context, phone) }, modifier = Modifier.weight(1f).heightIn(min = Studio.space.touch)) {
                                Icon(Icons.Outlined.Call, null, modifier = Modifier.size(Studio.size.iconSmall)); Spacer(Modifier.width(Studio.space.xxs)); Text("Call")
                            }
                            OutlinedButton(
                                onClick = { Share.whatsappText(context, phone, name.trim().split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotBlank() }?.let { "Hi $it, " } ?: "Hi, ") },
                                modifier = Modifier.weight(1f).heightIn(min = Studio.space.touch),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Chat, null, modifier = Modifier.size(Studio.size.iconSmall), tint = Studio.colors.paid); Spacer(Modifier.width(Studio.space.xxs)); Text("WhatsApp")
                            }
                        }
                    }
                } }
            }

            TitledCard("Contact") {
                Field(name, { name = it; if (nameError != null) nameError = null }, "Name *", error = nameError)
                Spacer(Modifier.height(Studio.space.xs))
                Field(
                    phone, { phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16); if (phoneError != null) phoneError = null },
                    "Phone", keyboard = KeyboardType.Phone, leading = Icons.Outlined.Phone, error = phoneError,
                )
            }

            TitledCard("Occasion") {
                ChoiceChips(OCCASIONS, occasion.ifBlank { null }, { it }, { occasion = if (occasion == it) "" else it })
                Spacer(Modifier.height(Studio.space.sm))
                // Stacked: side by side, the labels and ₹ amounts clip on small phones at large text.
                DateField(desired, { desired = it }, "Event date", clearable = true)
                Spacer(Modifier.height(Studio.space.xs))
                MoneyField(budget, { budget = it }, "Client's budget")
            }

            TitledCard("Source") {
                ChoiceChips(SOURCES, source, { it }, { source = it })
            }

            TitledCard("Status & follow-up") {
                ChoiceChips(EnquiryStatus.entries.toList(), status, { it.label }, { status = it })
                Spacer(Modifier.height(Studio.space.sm))
                DateField(followUp, { followUp = it }, "Follow-up date", clearable = true)
                val open = status == EnquiryStatus.NEW || status == EnquiryStatus.FOLLOW_UP
                followUp?.let {
                    if (open && it < Dates.today()) {
                        Spacer(Modifier.height(Studio.space.xxs))
                        Text("Follow-up is overdue", color = Studio.colors.owed, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            TitledCard("Notes") {
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it }, modifier = Modifier.fillMaxWidth(), minLines = 3,
                    placeholder = { Text("Look references, number of people, venue, special requests…") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), shape = MaterialTheme.shapes.small,
                )
            }

            if (isSaved) {
                TitledCard("Next step") {
                    val linkedBill = saved?.linkedBillId?.let { repo.bill(it) }
                    val linkedBooking = saved?.linkedBookingId?.let { repo.booking(it) }
                    FilledTonalButton(onClick = { convertToQuote() }, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) {
                        Icon(Icons.Outlined.RequestQuote, null, modifier = Modifier.size(Studio.size.iconSmall)); Spacer(Modifier.width(Studio.space.xs))
                        Text(if (linkedBill != null) "Open quotation ${linkedBill.number ?: "(draft)"}" else "Convert to quotation")
                    }
                    Spacer(Modifier.height(Studio.space.xs))
                    Button(onClick = { convertToBooking() }, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) {
                        Icon(Icons.Outlined.EventAvailable, null, modifier = Modifier.size(Studio.size.iconSmall)); Spacer(Modifier.width(Studio.space.xs))
                        Text(if (linkedBooking != null) "Open booking" else "Convert to booking")
                    }
                    if (status != EnquiryStatus.LOST && status != EnquiryStatus.WON) {
                        Spacer(Modifier.height(Studio.space.xs))
                        OutlinedButton(onClick = { confirmLost = true }, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) {
                            Icon(Icons.Outlined.ThumbDown, null, modifier = Modifier.size(Studio.size.iconSmall)); Spacer(Modifier.width(Studio.space.xs)); Text("Mark lost")
                        }
                    }
                }
            } else {
                Button(onClick = { if (save() != null) nav.popBackStack() }, modifier = Modifier.fillMaxWidth().padding(top = Studio.space.xl).heightIn(min = Studio.space.touch)) { Text("Save enquiry") }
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
