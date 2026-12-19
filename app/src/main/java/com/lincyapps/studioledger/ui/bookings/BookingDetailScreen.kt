package com.lincyapps.studioledger.ui.bookings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Booking
import com.lincyapps.studioledger.data.BookingStatus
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
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.EmptyState
import com.lincyapps.studioledger.ui.components.KV
import com.lincyapps.studioledger.ui.components.MoneyText
import com.lincyapps.studioledger.ui.components.SectionCard
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.bookingStatusColor
import com.lincyapps.studioledger.ui.components.payStatusColor
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Danger
import com.lincyapps.studioledger.ui.theme.Success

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
    var confirmCancel by remember { mutableStateOf(false) }
    var showComplete by remember { mutableStateOf(false) }

    if (booking == null) {
        Scaffold(topBar = { BackTopBar("Booking", onBack = { nav.popBackStack() }) }) { pad ->
            EmptyState(
                Icons.Outlined.EventBusy, "Booking not found", "It may have been deleted.",
                Modifier.padding(pad),
            ) { Button(onClick = { nav.popBackStack() }) { Text("Go back") } }
        }
        return
    }

    val client = data.clients.firstOrNull { it.id == booking.clientId }
    val invoice = invoiceOf(data, booking.id)
    val quote = quoteOf(data, booking.id)
    val invTotals = invoice?.let { repo.totalsOf(it) }
    val statusColor = bookingStatusColor(booking.status)
    val phone = client?.phone.orEmpty()

    fun setStatus(s: BookingStatus, msg: String) {
        repo.upsertBooking(booking.copy(status = s))
        Reminders.rescheduleAll(ctx, repo.data.value)
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }

    fun createInvoice() {
        val id = repo.invoiceFromBooking(booking.id)
        if (id == null) Toast.makeText(ctx, "Could not create the invoice", Toast.LENGTH_SHORT).show()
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BackTopBar("Booking", onBack = { nav.popBackStack() }, actions = {
                IconButton(onClick = { nav.go(Routes.bookingEdit(id = booking.id)) }) { Icon(Icons.Outlined.Edit, "Edit booking") }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "More") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Share details") }, leadingIcon = { Icon(Icons.Outlined.Share, null) },
                            onClick = { menu = false; Share.shareText(ctx, bookingConfirmationText(data, booking)) },
                        )
                        if (booking.status != BookingStatus.CANCELLED) {
                            DropdownMenuItem(
                                text = { Text("Cancel booking") }, leadingIcon = { Icon(Icons.Outlined.Block, null) },
                                onClick = { menu = false; confirmCancel = true },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 4.dp, bottom = pad.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---------- header ----------
            item(key = "header") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(booking.status.label, statusColor)
                            Spacer(Modifier.weight(1f))
                            Text(booking.dateSpan(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(booking.displayTitle(client), style = MaterialTheme.typography.headlineSmall)
                        val occ = booking.events.map { it.occasion }.distinct().joinToString(" · ")
                        if (occ.isNotBlank()) {
                            Text(
                                occ + "  ·  ${booking.events.size} day" + (if (booking.events.size != 1) "s" else ""),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            onClick = { client?.let { nav.go(Routes.clientDetail(it.id)) } },
                            shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Avatar(client?.name ?: "?", size = 42)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(client?.name ?: "Unknown client", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (phone.isNotBlank()) Text(phone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (phone.isNotBlank()) {
                                    IconButton(onClick = { Share.call(ctx, phone) }) { Icon(Icons.Outlined.Call, "Call", tint = MaterialTheme.colorScheme.primary) }
                                    IconButton(onClick = { Share.whatsappText(ctx, phone, "Hi ${firstName(client)}, ") }) {
                                        Icon(Icons.AutoMirrored.Outlined.Chat, "WhatsApp", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        if (booking.tags.isNotEmpty() || booking.staffNames.isNotBlank() || booking.source.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                booking.tags.forEach { Tag(it) }
                                if (booking.staffNames.isNotBlank()) Tag("Staff: " + booking.staffNames)
                                if (booking.source.isNotBlank()) Tag("Via " + booking.source)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { Share.whatsappText(ctx, phone, bookingConfirmationText(data, booking)) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Chat, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Send confirmation on WhatsApp")
                        }
                    }
                }
            }

            // ---------- events timeline ----------
            item(key = "events") {
                SectionCard(title = "Schedule") {
                    val events = booking.events.sortedWith(compareBy({ it.date }, { it.startMin ?: Int.MAX_VALUE }))
                    if (events.isEmpty()) Text("No events added.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    events.forEachIndexed { i, e ->
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            Column(Modifier.width(20.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Spacer(Modifier.height(6.dp))
                                Box(Modifier.size(10.dp).clip(CircleShape).background(statusColor))
                                if (i < events.lastIndex) {
                                    Box(Modifier.width(2.dp).weight(1f).background(MaterialTheme.colorScheme.outlineVariant))
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f).padding(bottom = if (i < events.lastIndex) 16.dp else 0.dp)) {
                                Text(Dates.day(e.date), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    listOf(e.occasion, e.packageName).filter { it.isNotBlank() }.joinToString(" – "),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                val time = Dates.timeRange(e.startMin, e.endMin)
                                if (time.isNotBlank()) Text(time, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (e.venue.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Place, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(4.dp))
                                        Text(e.venue, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        TextButton(onClick = { Share.maps(ctx, e.venue) }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                                            Icon(Icons.Outlined.Directions, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Maps")
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (e.peopleCount > 1) "${e.peopleCount} people × ${Money.format(e.ratePaise)}" else "1 person",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    MoneyText(e.totalPaise(), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }
            }

            // ---------- trial ----------
            if (booking.trialDate != null || booking.trialFeePaise > 0) {
                item(key = "trial") {
                    SectionCard(title = "Trial") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Face, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(booking.trialDate?.let { Dates.day(it) } ?: "Date not set", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (booking.trialFeePaise > 0) {
                                StatusPill(if (booking.trialPaid) "Paid" else "Unpaid", if (booking.trialPaid) Success else Danger)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (booking.trialFeePaise > 0) KV("Trial fee", Money.format(booking.trialFeePaise))
                        if (booking.trialFeePaise > 0) KV("Deduct from final bill", if (booking.trialDeduct) "Yes" else "No")
                        if (booking.trialNotes.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(booking.trialNotes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // ---------- money ----------
            item(key = "money") {
                SectionCard(title = "Money") {
                    KV("Estimated package total", Money.format(booking.estimatedTotal()))
                    if (invoice != null && invTotals != null) {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Invoice " + (invoice.number ?: "(draft)"),
                                style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f),
                            )
                            if (invoice.status == BillStatus.DRAFT) StatusPill("Draft", MaterialTheme.colorScheme.onSurfaceVariant)
                            else StatusPill(invTotals.payStatus.label, payStatusColor(invTotals.payStatus))
                        }
                        Spacer(Modifier.height(6.dp))
                        KV("Invoice total", Money.format(invTotals.grandTotal), bold = true)
                        if (invTotals.trialCredit > 0) KV("Trial credit", "−" + Money.format(invTotals.trialCredit))
                        KV("Paid", Money.format(invTotals.paidExcludingTrial), valueColor = Success)
                        KV(
                            "Balance", Money.format(invTotals.balance), bold = true,
                            valueColor = if (invTotals.balance > 0) Danger else Success,
                        )
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = { nav.go(if (invoice.status == BillStatus.DRAFT) Routes.billEdit(billId = invoice.id) else Routes.billDetail(invoice.id)) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (invoice.status == BillStatus.DRAFT) "Continue invoice draft" else "Open invoice")
                        }
                    } else {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "No invoice yet. Create one to record the advance and payments.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (quote != null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { nav.go(if (quote.status == BillStatus.DRAFT) Routes.billEdit(billId = quote.id, type = BillType.QUOTATION) else Routes.billDetail(quote.id)) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.RequestQuote, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open quotation " + (quote.number ?: "(draft)"))
                        }
                    }
                }
            }

            // ---------- notes ----------
            if (booking.notes.isNotBlank()) {
                item(key = "notes") {
                    SectionCard(title = "Notes") { Text(booking.notes, style = MaterialTheme.typography.bodyMedium) }
                }
            }

            // ---------- actions ----------
            item(key = "actions") {
                SectionCard(title = "Actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (invoice == null) {
                            ActionRow(Icons.AutoMirrored.Outlined.ReceiptLong, "Create invoice", "One line per event, trial credit included") { createInvoice() }
                        }
                        if (quote == null) {
                            ActionRow(Icons.Outlined.RequestQuote, "Create quotation", "Send a price quote for these dates") { createQuote() }
                        }
                        when (booking.status) {
                            BookingStatus.COMPLETED -> {}
                            BookingStatus.CANCELLED -> ActionRow(Icons.Outlined.Restore, "Restore booking", "Move it back to confirmed") {
                                setStatus(BookingStatus.CONFIRMED, "Booking restored")
                            }
                            else -> ActionRow(Icons.Outlined.CheckCircle, "Mark complete", "The event is done") { showComplete = true }
                        }
                        if (booking.status != BookingStatus.CANCELLED) {
                            ActionRow(Icons.Outlined.Block, "Cancel booking", "Keeps the record, frees the date", destructive = true) { confirmCancel = true }
                        }
                        ActionRow(Icons.Outlined.DeleteOutline, "Delete booking", "Remove it permanently", destructive = true) { confirmDelete = true }
                    }
                }
            }
        }
    }

    if (confirmCancel) {
        ConfirmDialog(
            title = "Cancel this booking?",
            text = "The dates will be freed and reminders stopped. You can restore it later.",
            confirm = "Cancel booking", destructive = true,
            onDismiss = { confirmCancel = false },
            onConfirm = { setStatus(BookingStatus.CANCELLED, "Booking cancelled") },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete booking?",
            text = "This booking will be removed permanently." + if (invoice != null || quote != null) " Linked bills stay in Bills." else "",
            confirm = "Delete", destructive = true,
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
                    setStatus(BookingStatus.COMPLETED, "Final payment of ${Money.format(bal)} recorded · booking completed")
                } else {
                    setStatus(BookingStatus.COMPLETED, "Booking marked complete")
                }
            },
        )
    }
}

@Composable
private fun Tag(text: String) {
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, sub: String, destructive: Boolean = false, onClick: () -> Unit) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Surface(onClick = onClick, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = if (destructive) tint else MaterialTheme.colorScheme.onSurface)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
        icon = { Icon(Icons.Outlined.CheckCircle, null, tint = Success) },
        title = { Text("Mark booking complete?") },
        text = {
            Column {
                if (canPay) {
                    Text("Invoice ${invoice?.number.orEmpty()} still has a balance of ${Money.format(balance)}. Record it as the final payment received today?")
                    Spacer(Modifier.height(12.dp))
                    Text("Paid by", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    ChoiceChips(PayMethod.entries.toList(), method, { it.label }, { method = it })
                } else if (invoice != null && invoice.status == BillStatus.DRAFT) {
                    Text("The invoice is still a draft. Issue it from Bills to record payments.")
                } else {
                    Text("The booking will move to Completed.")
                }
            }
        },
        confirmButton = {
            if (canPay) {
                TextButton(onClick = { onComplete(method) }) { Text("Record ${Money.format(balance)} & complete") }
            } else {
                TextButton(onClick = { onComplete(null) }) { Text("Mark complete") }
            }
        },
        dismissButton = {
            Row {
                if (canPay) TextButton(onClick = { onComplete(null) }) { Text("Complete only") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
