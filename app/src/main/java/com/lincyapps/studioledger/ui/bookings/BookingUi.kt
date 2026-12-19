package com.lincyapps.studioledger.ui.bookings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lincyapps.studioledger.data.AppData
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillLine
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Booking
import com.lincyapps.studioledger.data.BookingEvent
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.PayKind
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.bookingStatusColor

/** Preset tags offered on the booking form. */
internal val PRESET_TAGS = listOf("Saree draping", "Ornaments", "Hair extensions", "Outstation", "Early morning", "Bridesmaids")

internal fun BookingEvent.totalPaise(): Long = ratePaise * peopleCount.coerceAtLeast(1)
internal fun Booking.estimatedTotal(): Long = events.sumOf { it.totalPaise() }
internal fun Booking.firstDate(): Long? = events.minOfOrNull { it.date }
internal fun Booking.lastDate(): Long? = events.maxOfOrNull { it.date }

internal fun Booking.displayTitle(client: Client?): String =
    title.ifBlank { listOfNotNull(events.minByOrNull { it.date }?.occasion, client?.name?.split(" ")?.firstOrNull()).joinToString(" – ") }
        .ifBlank { "Booking" }

internal fun Booking.dateSpan(): String {
    val f = firstDate() ?: return "No dates yet"
    val l = lastDate() ?: f
    return if (f == l) Dates.format(f) else Dates.short(f) + " – " + Dates.format(l)
}

internal fun firstName(c: Client?): String = c?.name?.trim()?.split(" ")?.firstOrNull().orEmpty().ifBlank { "there" }

internal data class AgendaItem(val booking: Booking, val event: BookingEvent, val client: Client?)

/** All events grouped by epochDay, sorted by start time. [status] = null for all statuses. */
internal fun agendaByDate(data: AppData, status: BookingStatus?): Map<Long, List<AgendaItem>> {
    val clients = data.clients.associateBy { it.id }
    return data.bookings
        .filter { status == null || it.status == status }
        .flatMap { b -> b.events.map { AgendaItem(b, it, clients[b.clientId]) } }
        .groupBy { it.event.date }
        .mapValues { (_, v) -> v.sortedWith(compareBy({ it.event.startMin ?: Int.MAX_VALUE }, { it.client?.name ?: "" })) }
}

internal fun invoiceOf(data: AppData, bookingId: String): Bill? =
    data.bills.filter { it.bookingId == bookingId && it.type == BillType.INVOICE && it.status != BillStatus.VOID }.maxByOrNull { it.createdAt }

internal fun quoteOf(data: AppData, bookingId: String): Bill? =
    data.bills.filter { it.bookingId == bookingId && it.type == BillType.QUOTATION && it.status != BillStatus.VOID }.maxByOrNull { it.createdAt }

/** Bill lines for a booking's events (used to build a quotation). */
internal fun eventLines(b: Booking): List<BillLine> = b.events.sortedBy { it.date }.map { e ->
    val desc = listOf(e.occasion, e.packageName).filter { it.isNotBlank() }.joinToString(" – ")
    val sub = listOf(e.venue, Dates.format(e.date), Dates.timeRange(e.startMin, e.endMin)).filter { it.isNotBlank() }.joinToString(" · ")
    BillLine(id = newId(), description = desc.ifBlank { "Service" }, subText = sub, serviceId = e.serviceId, eventDate = e.date, qty = e.peopleCount.coerceAtLeast(1), ratePaise = e.ratePaise)
}

/** Confirmation message to send the client on WhatsApp. */
internal fun bookingConfirmationText(data: AppData, b: Booking): String {
    val c = data.clients.firstOrNull { it.id == b.clientId }
    val biz = data.profile.name.ifBlank { "us" }
    val sb = StringBuilder()
    sb.append("Hi ").append(firstName(c)).append(",\n")
    val verb = when (b.status) {
        BookingStatus.CONFIRMED, BookingStatus.COMPLETED -> "is confirmed"
        BookingStatus.CANCELLED -> "has been cancelled"
        else -> "is noted (pending confirmation)"
    }
    sb.append("Your booking with ").append(biz).append(" ").append(verb).append(".\n\n")
    b.events.sortedBy { it.date }.forEach { e ->
        sb.append("• ").append(e.occasion).append(" — ").append(Dates.day(e.date))
        val t = Dates.timeRange(e.startMin, e.endMin)
        if (t.isNotBlank()) sb.append(", ").append(t)
        if (e.venue.isNotBlank()) sb.append("\n   Venue: ").append(e.venue)
        if (e.packageName.isNotBlank()) sb.append("\n   Package: ").append(e.packageName)
        if (e.peopleCount > 1) sb.append(" (").append(e.peopleCount).append(" people)")
        sb.append("\n")
    }
    if (b.trialDate != null) {
        sb.append("\nTrial: ").append(Dates.day(b.trialDate))
        if (b.trialFeePaise > 0) sb.append(" · Fee ").append(Money.format(b.trialFeePaise))
        sb.append("\n")
    }
    val inv = invoiceOf(data, b.id)
    if (inv != null) {
        val t = BillCalculator.compute(inv, data.profile.stateCode)
        val advance = inv.payments.filter { it.kind != PayKind.TRIAL_CREDIT }.sumOf { it.amountPaise }
        sb.append("\nTotal: ").append(Money.format(t.grandTotal))
        if (advance > 0) sb.append("\nAdvance received: ").append(Money.format(advance))
        if (t.trialCredit > 0) sb.append("\nTrial credit: ").append(Money.format(t.trialCredit))
        sb.append("\nBalance: ").append(Money.format(t.balance.coerceAtLeast(0))).append("\n")
    } else if (b.estimatedTotal() > 0) {
        sb.append("\nPackage total: ").append(Money.format(b.estimatedTotal())).append("\n")
    }
    sb.append("\nThank you!")
    if (data.profile.name.isNotBlank()) sb.append("\n— ").append(data.profile.name)
    return sb.toString()
}

@Composable
internal fun StatusDot(color: Color, size: Int = 6) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(color))
}

/** Agenda card: time, client, occasion, venue, status; quick call / WhatsApp. */
@Composable
internal fun AgendaCard(item: AgendaItem, onClick: () -> Unit, modifier: Modifier = Modifier, showDate: Boolean = false) {
    val ctx = LocalContext.current
    val e = item.event
    val color = bookingStatusColor(item.booking.status)
    val cancelled = item.booking.status == BookingStatus.CANCELLED
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(color))
            Column(Modifier.weight(1f).padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val time = Dates.timeRange(e.startMin, e.endMin).ifBlank { "Time not set" }
                    Text(
                        (if (showDate) Dates.day(e.date) + "  ·  " else "") + time,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusPill(item.booking.status.label, color)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    item.client?.name ?: "Unknown client",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (cancelled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val sub = listOf(e.occasion, e.packageName).filter { it.isNotBlank() }.joinToString("  ·  ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (e.venue.isNotBlank() || e.peopleCount > 1) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (e.venue.isNotBlank()) {
                            Icon(Icons.Outlined.Place, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(e.venue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        }
                        if (e.peopleCount > 1) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Outlined.Groups, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${e.peopleCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            val phone = item.client?.phone.orEmpty()
            if (phone.isNotBlank()) {
                Column(Modifier.fillMaxHeight().padding(end = 4.dp), verticalArrangement = Arrangement.Center) {
                    IconButton(onClick = { Share.call(ctx, phone) }) { Icon(Icons.Outlined.Call, "Call ${item.client?.name}", tint = MaterialTheme.colorScheme.primary) }
                    IconButton(onClick = { Share.whatsappText(ctx, phone, "Hi ${firstName(item.client)}, ") }) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, "WhatsApp ${item.client?.name}", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
