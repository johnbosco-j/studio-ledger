package com.lincyapps.studioledger.domain.assistant

import com.lincyapps.studioledger.data.AppData
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.data.PayKind
import com.lincyapps.studioledger.domain.BillCalculator
import java.time.LocalDate
import java.time.YearMonth

/** Pure read-side helpers for the assistant: building the parse context and answering questions. */
object AssistantQueries {

    data class EventRow(
        val bookingId: String, val eventId: String, val clientId: String, val clientName: String, val phone: String,
        val date: Long, val startMin: Int?, val occasion: String, val venue: String, val status: BookingStatus,
    )

    data class DueRow(val billId: String, val number: String?, val clientId: String, val clientName: String, val phone: String, val balance: Long, val issueDate: Long, val title: String)

    data class MonthSummary(val received: Long, val billed: Long, val spent: Long) {
        val profit get() = received - spent
    }

    fun context(d: AppData, today: Long): ParseContext = ParseContext(
        clients = d.clients.map { CtxClient(it.id, it.name, it.phone) },
        services = d.services.filter { it.active }.map { CtxService(it.id, it.name, it.category, it.ratePaise, it.isAddOn) },
        bookings = d.bookings.filter { it.status != BookingStatus.CANCELLED }.flatMap { b -> b.events.map { CtxBooking(b.id, b.clientId, it.date, it.startMin, it.occasion) } },
        today = today,
        advancePercent = d.settings.advancePercent,
        gstEnabled = d.settings.gstEnabled,
    )

    fun events(d: AppData, from: Long, to: Long): List<EventRow> {
        val clients = d.clients.associateBy { it.id }
        return d.bookings.filter { it.status != BookingStatus.CANCELLED }.flatMap { b ->
            b.events.filter { it.date in from..to }.map { e ->
                val c = clients[b.clientId]
                EventRow(b.id, e.id, b.clientId, c?.name ?: "Client", c?.phone.orEmpty(), e.date, e.startMin, e.occasion, e.venue, b.status)
            }
        }.sortedWith(compareBy({ it.date }, { it.startMin ?: Int.MAX_VALUE }, { it.clientName }))
    }

    fun nextEvent(d: AppData, today: Long): EventRow? = events(d, today, today + 3650).firstOrNull()

    fun balanceOf(d: AppData, b: Bill): Long = BillCalculator.compute(b, d.profile.stateCode).balance

    /** Issued invoices with money still owed, largest first (or for one client, oldest first). */
    fun dues(d: AppData, clientId: String? = null): List<DueRow> {
        val clients = d.clients.associateBy { it.id }
        val rows = d.bills.filter { it.type == BillType.INVOICE && it.status == BillStatus.ISSUED && (clientId == null || it.clientId == clientId) }
            .mapNotNull { b ->
                val bal = balanceOf(d, b)
                if (bal <= 0) null else {
                    val c = clients[b.clientId]
                    DueRow(b.id, b.number, b.clientId, c?.name ?: "Unknown client", c?.phone.orEmpty(), bal, b.issueDate, b.title)
                }
            }
        return if (clientId == null) rows.sortedByDescending { it.balance } else rows.sortedWith(compareBy({ it.issueDate }, { it.number.orEmpty() }))
    }

    /** Where "Priya paid 3000" goes: her oldest issued invoice that still has a balance. */
    fun oldestOpenInvoice(d: AppData, clientId: String): Bill? =
        dues(d, clientId).firstOrNull()?.let { r -> d.bills.firstOrNull { it.id == r.billId } }

    fun month(d: AppData, today: Long): MonthSummary {
        val ym = YearMonth.from(LocalDate.ofEpochDay(today))
        fun inMonth(day: Long) = YearMonth.from(LocalDate.ofEpochDay(day)) == ym
        val live = d.bills.filter { it.status != BillStatus.VOID }
        val received = live.flatMap { it.payments }.filter { it.kind != PayKind.TRIAL_CREDIT && inMonth(it.date) }.sumOf { it.amountPaise }
        val billed = live.filter { it.type == BillType.INVOICE && it.status == BillStatus.ISSUED && inMonth(it.issueDate) }
            .sumOf { BillCalculator.compute(it, d.profile.stateCode).grandTotal }
        val spent = d.expenses.filter { inMonth(it.date) }.sumOf { it.amountPaise }
        return MonthSummary(received, billed, spent)
    }

    /** Rough total for a bill draft shown on the confirmation card (before GST and round-off). */
    fun draftTotal(cmd: ParsedCommand.NewBill): Long {
        val gross = cmd.items.sumOf { (it.ratePaise ?: 0) * it.qty }
        val disc = cmd.discount?.let { if (it.percent) (gross * it.value + 5000) / 10000 else it.value } ?: 0
        return (gross - disc).coerceAtLeast(0)
    }
}
