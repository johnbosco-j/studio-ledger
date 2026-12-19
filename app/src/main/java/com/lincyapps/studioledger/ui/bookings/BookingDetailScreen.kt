package com.lincyapps.studioledger.ui.bookings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.AdvanceOutcome
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Booking
import com.lincyapps.studioledger.data.BookingEvent
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.data.Expense
import com.lincyapps.studioledger.data.PayKind
import com.lincyapps.studioledger.data.PayMethod
import com.lincyapps.studioledger.data.Payment
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.notify.Reminders
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.HeroCard
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.KV
import com.lincyapps.studioledger.ui.components.MoneyText
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.SuccessBurst
import com.lincyapps.studioledger.ui.components.bookingStatusColor
import com.lincyapps.studioledger.ui.components.payStatusColor
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookingDetailScreen(nav: NavHostController, bookingId: String) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    // Keep showing the last known booking while the screen animates out after a delete.
    val lastSeen = remember(bookingId) { arrayOfNulls<Booking>(1) }
    val booking = (data.bookings.firstOrNull { it.id == bookingId } ?: lastSeen[0])?.also { lastSeen[0] = it }

    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showCancel by remember { mutableStateOf(false) }
    var showComplete by remember { mutableStateOf(false) }
    var showMessages by remember { mutableStateOf(false) }
    var moveEvent by remember { mutableStateOf<BookingEvent?>(null) }
    var burst by remember { mutableStateOf<String?>(null) }

    if (booking == null) {
        Scaffold(topBar = { BackTopBar("Booking", onBack = { nav.popBackStack() }) }) { pad ->
            IllustratedEmpty(
                Icons.Outlined.EventBusy, Accents.slate, "Booking not found", "It may have been deleted.",
                Modifier.padding(pad),
            ) { Button(onClick = { nav.popBackStack() }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Go back") } }
        }
        return
    }

    val client = data.clients.firstOrNull { it.id == booking.clientId }
    val invoice = invoiceOf(data, booking.id)
    val quote = quoteOf(data, booking.id)
    val invTotals = invoice?.let { repo.totalsOf(it) }
    val phone = client?.phone.orEmpty()
    val cancelled = booking.status == BookingStatus.CANCELLED
    val expenses = remember(data.expenses, booking.id) { data.expenses.filter { it.bookingId == booking.id }.sortedByDescending { it.date } }
    val spent = expenses.sumOf { it.amountPaise }
    val paid = invTotals?.paidTotal ?: if (booking.trialPaid) booking.trialFeePaise else 0L
    val paidOnInvoice = invTotals?.paidExcludingTrial ?: 0L
    val gutter = Studio.space.gutter

    fun setStatus(s: BookingStatus, msg: String, celebrate: Boolean = false) {
        repo.upsertBooking(booking.copy(status = s))
        Reminders.rescheduleAll(ctx, repo.data.value)
        if (celebrate) burst = msg else Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }

    fun createInvoice() {
        val id = repo.invoiceFromBooking(booking.id)
        if (id == null) Toast.makeText(ctx, "Could not create the invoice. Try again.", Toast.LENGTH_SHORT).show()
        else nav.go(Routes.billEdit(billId = id))
    }

    fun createQuote() {
        val q = repo.blankBill(BillType.QUOTATION, booking.clientId).copy(
            bookingId = booking.id,
            title = booking.title.ifBlank { booking.events.minByOrNull { it.date }?.occasion.orEmpty() },
            lines = eventLines(booking),
            notes = booking.notes.ifBlank { data.profile.defaultQuoteNotes },
        )
        repo.saveBill(q)
        nav.go(Routes.billEdit(billId = q.id, type = BillType.QUOTATION))
    }

    fun openInvoice(b: Bill) = nav.go(if (b.status == BillStatus.DRAFT) Routes.billEdit(billId = b.id, type = b.type) else Routes.billDetail(b.id))

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                BackTopBar("Booking", onBack = { nav.popBackStack() }, actions = {
                    IconButton(onClick = { nav.go(Routes.bookingEdit(id = booking.id)) }) { Icon(Icons.Outlined.Edit, "Edit booking") }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "More options") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("Share details") }, leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                onClick = { menu = false; Share.shareText(ctx, bookingConfirmationText(data, booking)) },
                            )
                            if (!cancelled) {
                                DropdownMenuItem(
                                    text = { Text("Cancel booking") }, leadingIcon = { Icon(Icons.Outlined.Block, null) },
                                    onClick = { menu = false; showCancel = true },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Delete booking", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { menu = false; confirmDelete = true },
                            )
                        }
                    }
                })
            },
        ) { pad ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = gutter, end = gutter, top = pad.calculateTopPadding() + Studio.space.xxs, bottom = pad.calculateBottomPadding() + Studio.space.listBottom),
                verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
            ) {
                // ---------- allergy banner ----------
                val allergies = client?.allergies.orEmpty().trim()
                if (allergies.isNotBlank()) {
                    item(key = "allergy") {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Accents.sindoor.bg())
                                .padding(Studio.space.md).staggerIn(0, "allergy"),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(Icons.Outlined.WarningAmber, null, tint = Accents.sindoor.fg())
                            Spacer(Modifier.width(Studio.space.sm))
                            Text("Allergies: $allergies", style = MaterialTheme.typography.titleSmall, color = Accents.sindoor.fg(), modifier = Modifier.weight(1f))
                        }
                    }
                }

                // ---------- hero ----------
                item(key = "hero") {
                    BookingHero(
                        booking = booking, clientName = client?.name ?: "Unknown client",
                        invoice = invoice, total = invTotals?.grandTotal, balance = invTotals?.balance, paid = paid,
                        modifier = Modifier.staggerIn(1, "hero"),
                        onClick = invoice?.let { { openInvoice(it) } },
                    )
                }

                // ---------- client + messages ----------
                item(key = "client") {
                    WhiteCard(Modifier.staggerIn(2, "client")) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.tile))
                                .then(if (client != null) Modifier.pressable(onClickLabel = "Open client") { nav.go(Routes.clientDetail(client.id)) } else Modifier),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(client?.name ?: "?", size = 44)
                            Spacer(Modifier.width(Studio.space.sm))
                            Column(Modifier.weight(1f)) {
                                Text(client?.name ?: "Unknown client", style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (phone.isNotBlank()) Text(phone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (phone.isNotBlank()) {
                                IconButton(onClick = { Share.call(ctx, phone) }) { Icon(Icons.Outlined.Call, "Call ${client?.name.orEmpty()}", tint = MaterialTheme.colorScheme.primary) }
                                IconButton(onClick = { Share.whatsappText(ctx, phone, "Hi ${firstName(client)}, ") }) {
                                    Icon(Icons.AutoMirrored.Outlined.Chat, "Message ${client?.name.orEmpty()} on WhatsApp", tint = Studio.colors.paid)
                                }
                            }
                        }
                        if (booking.tags.isNotEmpty() || booking.staffNames.isNotBlank() || booking.source.isNotBlank()) {
                            Spacer(Modifier.height(Studio.space.sm))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs), verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                                booking.tags.forEach { Tag(it) }
                                if (booking.staffNames.isNotBlank()) Tag("Staff: " + booking.staffNames)
                                if (booking.source.isNotBlank()) Tag("Via " + booking.source)
                            }
                        }
                        Spacer(Modifier.height(Studio.space.md))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs), verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                            Button(onClick = { showMessages = true }, modifier = Modifier.heightIn(min = Studio.space.touch)) {
                                Icon(Icons.AutoMirrored.Outlined.Chat, null, Modifier.size(Studio.size.iconSmall))
                                Spacer(Modifier.width(Studio.space.xs))
                                Text("Send message")
                            }
                            if (client != null) {
                                OutlinedButton(onClick = { nav.go(Routes.clientDetail(client.id)) }, modifier = Modifier.heightIn(min = Studio.space.touch)) {
                                    Icon(Icons.Outlined.PhotoLibrary, null, Modifier.size(Studio.size.iconSmall))
                                    Spacer(Modifier.width(Studio.space.xs))
                                    Text("Look photos")
                                }
                            }
                        }
                    }
                }

                // ---------- cancellation summary ----------
                if (cancelled) {
                    item(key = "cancelled") {
                        CancellationCard(booking, Modifier.staggerIn(3, "cancelled")) { setStatus(BookingStatus.CONFIRMED, "Booking restored") }
                    }
                }

                // ---------- schedule timeline ----------
                item(key = "schedule-h") { SectionTitle("Schedule", meta = "${booking.events.size} day" + if (booking.events.size != 1) "s" else "") }
                item(key = "schedule") {
                    WhiteCard(Modifier.staggerIn(4, "schedule")) {
                        val events = booking.events.sortedWith(compareBy({ it.date }, { it.startMin ?: Int.MAX_VALUE }))
                        if (events.isEmpty()) QuietLine(Icons.Outlined.EventBusy, Accents.slate, "No event days yet. Edit the booking to add one.")
                        events.forEachIndexed { i, e ->
                            TimelineEvent(
                                e, isLast = i == events.lastIndex, canMove = !cancelled,
                                onMaps = { Share.maps(ctx, e.venue) }, onMove = { moveEvent = e },
                            )
                        }
                    }
                }

                // ---------- date changes ----------
                if (booking.dateChanges.isNotEmpty()) {
                    item(key = "changes-h") { SectionTitle("Date changes", meta = if (booking.dateChanges.size == 1) "1 change" else "${booking.dateChanges.size} changes") }
                    item(key = "changes") {
                        WhiteCard {
                            booking.dateChanges.sortedByDescending { it.date }.forEachIndexed { i, c ->
                                if (i > 0) HorizontalDivider(Modifier.padding(vertical = Studio.space.xs), color = MaterialTheme.colorScheme.outlineVariant)
                                Row(verticalAlignment = Alignment.Top) {
                                    AccentTile(Icons.Outlined.History, Accents.peacock, size = Studio.size.chip)
                                    Spacer(Modifier.width(Studio.space.sm))
                                    Column(Modifier.weight(1f)) {
                                        FlowRow(verticalArrangement = Arrangement.Center) {
                                            Text(Dates.short(c.fromDay), style = MaterialTheme.typography.titleSmall)
                                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, "moved to", Modifier.align(Alignment.CenterVertically).padding(horizontal = Studio.space.xxs).size(Studio.size.iconSmall * 0.8f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(Dates.format(c.toDay), style = MaterialTheme.typography.titleSmall)
                                        }
                                        if (c.reason.isNotBlank()) Text(c.reason, style = MaterialTheme.typography.bodyMedium)
                                        Text("Changed on ${Dates.format(java.time.Instant.ofEpochMilli(c.date).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay())}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // ---------- trial ----------
                if (booking.trialDate != null || booking.trialFeePaise > 0) {
                    item(key = "trial-h") { SectionTitle("Trial") }
                    item(key = "trial") {
                        WhiteCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AccentTile(Icons.Outlined.Face, Accents.rose)
                                Spacer(Modifier.width(Studio.space.sm))
                                Text(booking.trialDate?.let { Dates.day(it) } ?: "Date not set", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                if (booking.trialFeePaise > 0) {
                                    StatusPill(if (booking.trialPaid) "Paid" else "Unpaid", if (booking.trialPaid) Studio.colors.paid else Studio.colors.owed)
                                }
                            }
                            Spacer(Modifier.height(Studio.space.xs))
                            if (booking.trialFeePaise > 0) KV("Trial fee", Money.format(booking.trialFeePaise))
                            if (booking.trialFeePaise > 0) KV("Deduct from final bill", if (booking.trialDeduct) "Yes" else "No")
                            if (booking.trialNotes.isNotBlank()) {
                                Spacer(Modifier.height(Studio.space.xs))
                                Text(booking.trialNotes, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                // ---------- money ----------
                item(key = "money-h") { SectionTitle("Money") }
                item(key = "money") {
                    WhiteCard {
                        KV("Estimated package total", Money.format(booking.estimatedTotal()))
                        if (invoice != null && invTotals != null) {
                            HorizontalDivider(Modifier.padding(vertical = Studio.space.xs), color = MaterialTheme.colorScheme.outlineVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Invoice " + (invoice.number ?: "(draft)"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                if (invoice.status == BillStatus.DRAFT) StatusPill("Draft", MaterialTheme.colorScheme.onSurfaceVariant)
                                else StatusPill(invTotals.payStatus.label, payStatusColor(invTotals.payStatus))
                            }
                            Spacer(Modifier.height(Studio.space.xxs))
                            KV("Invoice total", Money.format(invTotals.grandTotal), bold = true)
                            if (invTotals.trialCredit > 0) KV("Trial credit", "−" + Money.format(invTotals.trialCredit))
                            KV("Paid", Money.format(invTotals.paidExcludingTrial), valueColor = Studio.colors.paid)
                            KV("Balance", Money.format(invTotals.balance), bold = true, valueColor = if (invTotals.balance > 0) Studio.colors.owed else Studio.colors.paid)
                            Spacer(Modifier.height(Studio.space.xs))
                            FilledTonalButton(onClick = { openInvoice(invoice) }, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) {
                                Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null, Modifier.size(Studio.size.iconSmall))
                                Spacer(Modifier.width(Studio.space.xs))
                                Text(if (invoice.status == BillStatus.DRAFT) "Continue invoice draft" else "Open invoice")
                            }
                        } else {
                            Spacer(Modifier.height(Studio.space.xxs))
                            Text("No invoice yet. Create one to record the advance and payments.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (quote != null) {
                            Spacer(Modifier.height(Studio.space.xs))
                            OutlinedButton(onClick = { openInvoice(quote) }, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) {
                                Icon(Icons.Outlined.RequestQuote, null, Modifier.size(Studio.size.iconSmall))
                                Spacer(Modifier.width(Studio.space.xs))
                                Text("Open quotation " + (quote.number ?: "(draft)"))
                            }
                        }
                    }
                }

                // ---------- expenses + profit ----------
                item(key = "exp-h") {
                    SectionTitle("Expenses", meta = if (expenses.isEmpty()) null else Money.format(spent), action = "Add expense") {
                        nav.go(Routes.expenseEdit(bookingId = booking.id))
                    }
                }
                item(key = "exp") {
                    WhiteCard {
                        if (expenses.isEmpty()) {
                            QuietLine(Icons.Outlined.ShoppingBag, Accents.clay, "No costs linked yet. Add travel, kit or assistant costs to see your profit.")
                        } else {
                            expenses.forEachIndexed { i, e -> ExpenseRow(e, Modifier.staggerIn(i, e.id)) { nav.go(Routes.expenseEdit(id = e.id, bookingId = booking.id)) } }
                        }
                        HorizontalDivider(Modifier.padding(vertical = Studio.space.sm), color = MaterialTheme.colorScheme.outlineVariant)
                        val profit = paid - spent
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Profit on this booking", style = MaterialTheme.typography.titleSmall)
                                Text("${Money.format(paid)} paid − ${Money.format(spent)} spent", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.width(Studio.space.xs))
                            // Auto-sizes and is capped to half the row so ₹99,99,99,999 never clips at 320 dp.
                            BasicText(
                                (if (profit < 0) "−" else "") + Money.format(kotlin.math.abs(profit)),
                                style = Studio.type.figureM.copy(color = if (profit >= 0) Studio.colors.paid else Studio.colors.owed, textAlign = TextAlign.End),
                                maxLines = 1, softWrap = false,
                                autoSize = TextAutoSize.StepBased(minFontSize = Studio.type.moneyXS.fontSize, maxFontSize = Studio.type.figureM.fontSize),
                                modifier = Modifier.weight(1f, fill = false).semantics { contentDescription = (if (profit < 0) "Loss " else "Profit ") + Money.format(kotlin.math.abs(profit)) },
                            )
                        }
                    }
                }

                // ---------- notes ----------
                if (booking.notes.isNotBlank()) {
                    item(key = "notes-h") { SectionTitle("Notes") }
                    item(key = "notes") {
                        WhiteCard {
                            Row(verticalAlignment = Alignment.Top) {
                                AccentTile(Icons.Outlined.StickyNote2, Accents.haldi, size = Studio.size.chip)
                                Spacer(Modifier.width(Studio.space.sm))
                                Text(booking.notes, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // ---------- actions ----------
                item(key = "actions-h") { SectionTitle("Actions") }
                item(key = "actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                        if (invoice == null) {
                            ActionRow(Icons.AutoMirrored.Outlined.ReceiptLong, Accents.sindoor, "Create invoice", "One line per event, trial credit included") { createInvoice() }
                        }
                        if (quote == null) {
                            ActionRow(Icons.Outlined.RequestQuote, Accents.plum, "Create quotation", "Send a price quote for these dates") { createQuote() }
                        }
                        when (booking.status) {
                            BookingStatus.COMPLETED -> {}
                            BookingStatus.CANCELLED -> ActionRow(Icons.Outlined.Restore, Accents.peacock, "Restore booking", "Move it back to confirmed") {
                                setStatus(BookingStatus.CONFIRMED, "Booking restored")
                            }
                            else -> ActionRow(Icons.Outlined.CheckCircle, Accents.mehendi, "Mark complete", "The event is done") { showComplete = true }
                        }
                        if (!cancelled) {
                            ActionRow(Icons.Outlined.Block, Accents.sindoor, "Cancel booking", "Keeps the record, frees the date", destructive = true) { showCancel = true }
                        }
                        ActionRow(Icons.Outlined.DeleteOutline, Accents.sindoor, "Delete booking", "Remove it permanently", destructive = true) { confirmDelete = true }
                    }
                }
            }
        }

        SuccessBurst(message = burst.orEmpty(), visible = burst != null, onDone = { burst = null })
    }

    if (showCancel) {
        CancelBookingSheet(
            paidPaise = paidOnInvoice, hasInvoice = invoice != null,
            onDismiss = { showCancel = false },
            onConfirm = { reason, outcome, refund ->
                showCancel = false
                repo.cancelBooking(booking.id, reason, outcome, refund)
                Reminders.rescheduleAll(ctx, repo.data.value)
                Toast.makeText(ctx, "Booking cancelled", Toast.LENGTH_SHORT).show()
            },
        )
    }
    moveEvent?.let { ev ->
        MoveDateDialog(
            event = ev, onDismiss = { moveEvent = null },
            onConfirm = { day, reason ->
                moveEvent = null
                repo.moveEvent(booking.id, ev.id, day, reason)
                Reminders.rescheduleAll(ctx, repo.data.value)
                Toast.makeText(ctx, "${ev.occasion.ifBlank { "Event" }} moved to ${Dates.format(day)}", Toast.LENGTH_SHORT).show()
            },
        )
    }
    if (showMessages) {
        val choices = remember(data, booking, invoice) {
            listOf(MessageChoice("auto-details", "Booking details", bookingConfirmationText(data, booking), auto = true)) +
                data.templates.map { it.toChoice(repo.fillTemplate(it, client, booking, invoice)) }
        }
        MessageSheet(
            choices = choices, clientName = client?.name ?: "the client", hasPhone = phone.isNotBlank(),
            onDismiss = { showMessages = false },
            onManage = { showMessages = false; nav.go(Routes.TEMPLATES) },
            onSend = { text -> showMessages = false; Share.whatsappText(ctx, phone, text) },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete booking?",
            text = "This booking will be removed permanently." + if (invoice != null || quote != null) " Linked bills stay in Bills." else "",
            confirm = "Delete booking", destructive = true,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                nav.popBackStack()
                repo.deleteBooking(booking.id)
                Reminders.rescheduleAll(ctx, repo.data.value)
                Toast.makeText(ctx, "Booking deleted", Toast.LENGTH_SHORT).show()
            },
        )
    }
    if (showComplete) {
        CompleteDialog(
            invoice = invoice,
            balance = invTotals?.balance ?: 0L,
            onDismiss = { showComplete = false },
            onComplete = { method ->
                showComplete = false
                val bal = invTotals?.balance ?: 0L
                if (method != null && invoice != null && invoice.status == BillStatus.ISSUED && bal > 0) {
                    repo.addPayment(invoice.id, Payment(id = newId(), date = Dates.today(), amountPaise = bal, kind = PayKind.FINAL, method = method, note = "Final payment"))
                    setStatus(BookingStatus.COMPLETED, "${Money.format(bal)} received · booking done", celebrate = true)
                } else {
                    setStatus(BookingStatus.COMPLETED, "Booking complete", celebrate = true)
                }
            },
        )
    }
}

// ---------------- pieces ----------------

/** The screen's one focus: who, what, and the money still to collect (or the total). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookingHero(
    booking: Booking, clientName: String, invoice: Bill?, total: Long?, balance: Long?, paid: Long,
    modifier: Modifier, onClick: (() -> Unit)?,
) {
    val issued = invoice != null && invoice.status == BillStatus.ISSUED && balance != null
    val (label, figure) = when {
        booking.status == BookingStatus.CANCELLED -> "Booking value" to (total ?: booking.estimatedTotal())
        issued && (balance ?: 0L) > 0 -> "Balance to collect" to (balance ?: 0L)
        issued -> "Paid in full" to (total ?: 0L)
        total != null -> "Invoice total (draft)" to total
        else -> "Package total" to booking.estimatedTotal()
    }
    val occasions = booking.events.map { it.occasion }.distinct().joinToString(" · ")
    HeroCard(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$clientName. ${occasions.ifBlank { "Booking" }}. ${booking.status.label}. $label ${Money.format(figure)}."
        },
        onClick = onClick, onClickLabel = "Open invoice",
    ) {
        Column(Modifier.padding(Studio.space.xl)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(Studio.radius.pill)).background(Gradients.onHero.copy(alpha = 0.18f)).padding(horizontal = Studio.space.sm, vertical = Studio.space.xxs)) {
                    Text(booking.status.label, style = Studio.type.pill, color = Gradients.onHero, maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.width(Studio.space.xs))
                Text(booking.dateSpan(), style = MaterialTheme.typography.labelLarge, color = Gradients.onHeroSoft, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(Studio.space.sm))
            // Two lines max, shrinking to fit, so a 60-character name never breaks into a tall stack.
            BasicText(
                clientName,
                style = MaterialTheme.typography.headlineMedium.copy(color = Gradients.onHero),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = MaterialTheme.typography.titleMedium.fontSize, maxFontSize = MaterialTheme.typography.headlineMedium.fontSize),
            )
            if (occasions.isNotBlank() || booking.title.isNotBlank()) {
                Text(
                    listOf(booking.title, occasions).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium, color = Gradients.onHeroSoft,
                )
            }
            Spacer(Modifier.height(Studio.space.lg))
            Text(label, style = MaterialTheme.typography.titleSmall, color = Gradients.onHeroSoft)
            BasicText(
                Money.format(figure),
                style = Studio.type.figureHero.copy(color = Gradients.onHero),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = Studio.type.moneyS.fontSize, maxFontSize = Studio.type.figureHero.fontSize),
            )
            if (total != null || paid > 0) {
                Spacer(Modifier.height(Studio.space.md))
                Box(Modifier.fillMaxWidth().height(Studio.size.hairline).background(Gradients.onHero.copy(alpha = 0.22f)))
                Spacer(Modifier.height(Studio.space.sm))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xxl), verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                    HeroMini("Total", total ?: booking.estimatedTotal())
                    HeroMini("Paid", paid)
                }
            }
        }
    }
}

@Composable
private fun HeroMini(label: String, paise: Long) {
    Column {
        BasicText(
            Money.format(paise), style = Studio.type.figureM.copy(color = Gradients.onHero), maxLines = 1, softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = Studio.type.moneyXS.fontSize, maxFontSize = Studio.type.figureM.fontSize),
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = Gradients.onHeroSoft)
    }
}

/** One event on the vertical timeline: occasion-coloured node and rail, details, and "Change date". */
@Composable
private fun TimelineEvent(e: BookingEvent, isLast: Boolean, canMove: Boolean, onMaps: () -> Unit, onMove: () -> Unit) {
    val accent = Accents.occasion(e.occasion)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(Modifier.width(Studio.size.avatar).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(Studio.size.avatar).clip(CircleShape).background(accent.bg()), contentAlignment = Alignment.Center) {
                BasicText(
                    Dates.short(e.date).substringBefore(" "), style = Studio.type.figureM.copy(color = accent.fg(), textAlign = TextAlign.Center),
                    maxLines = 1, softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = MaterialTheme.typography.labelSmall.fontSize, maxFontSize = Studio.type.figureM.fontSize),
                )
            }
            if (!isLast) {
                Box(Modifier.width(Studio.size.statusBar).weight(1f).clip(RoundedCornerShape(Studio.radius.pill)).background(accent.fg().copy(alpha = 0.35f)))
            }
        }
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f).then(if (isLast) Modifier else Modifier.padding(bottom = Studio.space.lg))) {
            Text(Dates.day(e.date), style = MaterialTheme.typography.labelLarge, color = accent.fg())
            Text(listOf(e.occasion, e.packageName).filter { it.isNotBlank() }.joinToString(" – ").ifBlank { "Event" }, style = MaterialTheme.typography.titleMedium)
            val time = Dates.timeRange(e.startMin, e.endMin)
            if (time.isNotBlank()) Text(time, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (e.venue.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Place, null, Modifier.size(Studio.size.iconSmall * 0.9f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(Studio.space.xxs))
                    Text(e.venue, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (e.peopleCount > 1) "${e.peopleCount} people × ${Money.format(e.ratePaise)}" else "1 person",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                )
                MoneyText(e.totalPaise(), style = Studio.type.moneyS)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xxs)) {
                if (canMove) {
                    TextButton(onClick = onMove, contentPadding = PaddingValues(horizontal = Studio.space.xs), modifier = Modifier.heightIn(min = Studio.space.touch)) {
                        Icon(Icons.Outlined.EventRepeat, null, Modifier.size(Studio.size.iconSmall))
                        Spacer(Modifier.width(Studio.space.xxs))
                        Text("Change date")
                    }
                }
                if (e.venue.isNotBlank()) {
                    TextButton(onClick = onMaps, contentPadding = PaddingValues(horizontal = Studio.space.xs), modifier = Modifier.heightIn(min = Studio.space.touch)) {
                        Icon(Icons.Outlined.Directions, null, Modifier.size(Studio.size.iconSmall))
                        Spacer(Modifier.width(Studio.space.xxs))
                        Text("Get directions")
                    }
                }
            }
        }
    }
}

@Composable
private fun CancellationCard(b: Booking, modifier: Modifier, onRestore: () -> Unit) {
    WhiteCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AccentTile(Icons.Outlined.Block, Accents.slate)
            Spacer(Modifier.width(Studio.space.sm))
            Column(Modifier.weight(1f)) {
                Text("Booking cancelled", style = MaterialTheme.typography.titleMedium)
                val on = b.cancelledAt?.let { Dates.format(java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()) }
                if (on != null) Text("On $on", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(Studio.space.sm))
        KV("Reason", b.cancelReason.ifBlank { "Not given" })
        KV("Advance", b.advanceOutcome.label)
        if (b.advanceOutcome == AdvanceOutcome.REFUNDED) KV("Refunded", Money.format(b.refundPaise), bold = true, valueColor = Studio.colors.owed)
        Spacer(Modifier.height(Studio.space.xs))
        OutlinedButton(onClick = onRestore, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) {
            Icon(Icons.Outlined.Restore, null, Modifier.size(Studio.size.iconSmall))
            Spacer(Modifier.width(Studio.space.xs))
            Text("Restore booking")
        }
    }
}

@Composable
private fun ExpenseRow(e: Expense, modifier: Modifier, onClick: () -> Unit) {
    val accent = expenseAccent(e.category)
    Row(
        modifier.fillMaxWidth().heightIn(min = Studio.space.touch).clip(RoundedCornerShape(Studio.radius.tile))
            .pressable(onClickLabel = "Edit expense", onClick = onClick).padding(vertical = Studio.space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccentTile(Icons.Outlined.ShoppingBag, accent, size = Studio.size.chip)
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            Text(e.note.ifBlank { e.category.label }, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${e.category.label} · ${Dates.short(e.date)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(Studio.space.xs))
        Text(Money.format(e.amountPaise), style = Studio.type.moneyS, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun Tag(text: String) {
    Box(Modifier.clip(RoundedCornerShape(Studio.radius.pill)).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = Studio.space.sm, vertical = Studio.space.xxs)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun ActionRow(icon: ImageVector, accent: com.lincyapps.studioledger.ui.theme.Accent, title: String, sub: String, destructive: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = Studio.size.rowCompact).clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card)
            .pressable(onClickLabel = title, onClick = onClick).padding(horizontal = Studio.space.md, vertical = Studio.space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccentTile(icon, accent)
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Mark complete; if the issued invoice has a balance, offer to record it as the final payment. */
@Composable
private fun CompleteDialog(invoice: Bill?, balance: Long, onDismiss: () -> Unit, onComplete: (PayMethod?) -> Unit) {
    val canPay = invoice != null && invoice.status == BillStatus.ISSUED && balance > 0
    var method by remember { mutableStateOf(PayMethod.CASH) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.CheckCircle, null, tint = Studio.colors.paid) },
        title = { Text("Mark booking complete?") },
        text = {
            Column {
                if (canPay) {
                    Text("${invoice?.number?.let { "Invoice $it" } ?: "The invoice"} still has ${Money.format(balance)} to collect. Record it as the final payment received today?")
                    Spacer(Modifier.height(Studio.space.sm))
                    Text("Paid by", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Studio.space.xs))
                    ChoiceChips(PayMethod.entries.toList(), method, { it.label }, { method = it })
                    Spacer(Modifier.height(Studio.space.xs))
                    // Third choice lives here, not beside the dialog buttons, so the button row never overflows at 320 dp.
                    TextButton(onClick = { onComplete(null) }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Complete without payment") }
                } else if (invoice != null && invoice.status == BillStatus.DRAFT) {
                    Text("The invoice is still a draft. Issue it from Bills to record payments.")
                } else {
                    Text("The booking will move to Completed.")
                }
            }
        },
        confirmButton = {
            if (canPay) TextButton(onClick = { onComplete(method) }) { Text("Record payment") }
            else TextButton(onClick = { onComplete(null) }) { Text("Mark complete") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not yet") } },
    )
}

