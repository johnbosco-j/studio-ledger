package com.lincyapps.studioledger.ui.assistant

import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillLine
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Booking
import com.lincyapps.studioledger.data.BookingEvent
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.DiscountMode
import com.lincyapps.studioledger.data.Expense
import com.lincyapps.studioledger.data.PayKind
import com.lincyapps.studioledger.data.PayMethod
import com.lincyapps.studioledger.data.Payment
import com.lincyapps.studioledger.data.Repository
import com.lincyapps.studioledger.data.ServiceItem
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.domain.assistant.AssistantQueries
import com.lincyapps.studioledger.domain.assistant.ClientRef
import com.lincyapps.studioledger.domain.assistant.ParsedCommand

/** Result of carrying out a confirmed command. */
sealed interface ActionResult {
    val message: String
    data class BillDone(override val message: String, val billId: String) : ActionResult
    data class BookingDone(override val message: String, val bookingId: String) : ActionResult
    data class ClientDone(override val message: String, val clientId: String) : ActionResult
    data class Done(override val message: String) : ActionResult
    data class Failed(override val message: String) : ActionResult
}

/** Turns a confirmed (possibly edited) command into saved data. All writes go through the Repository. */
object AssistantActions {

    /** Existing id, or a new client saved now. Returns null for Ambiguous / missing (UI must resolve first). */
    fun resolveClient(repo: Repository, ref: ClientRef?, phone: String? = null): Client? = when (ref) {
        is ClientRef.Existing -> repo.client(ref.id)
        is ClientRef.New -> {
            val c = Client(id = newId(), name = ref.name.trim(), phone = (phone ?: ref.phone).orEmpty())
            repo.upsertClient(c); c
        }
        else -> null
    }

    fun bill(repo: Repository, cmd: ParsedCommand.NewBill, client: Client): ActionResult {
        if (cmd.items.isEmpty()) return ActionResult.Failed("Add at least one item.")
        val type = if (cmd.quotation) BillType.QUOTATION else BillType.INVOICE
        val base = repo.blankBill(type, client.id)
        var bill: Bill = base.copy(
            title = cmd.occasion.orEmpty(),
            location = listOf(client.address, client.city).filter { it.isNotBlank() }.joinToString(", "),
            lines = cmd.items.map {
                BillLine(id = newId(), description = it.desc, serviceId = it.serviceId, eventDate = cmd.date, qty = it.qty.coerceIn(1, 999), ratePaise = it.ratePaise ?: 0)
            },
            discountMode = when { cmd.discount == null -> DiscountMode.NONE; cmd.discount.percent -> DiscountMode.PCT; else -> DiscountMode.FLAT },
            discountValue = cmd.discount?.value ?: 0,
        )
        val errs = BillCalculator.validate(bill, repo.data.value.profile.stateCode)
        if (errs.isNotEmpty()) return ActionResult.Failed(errs.first())
        bill = repo.issueBill(bill)
        val adv = cmd.advancePaise
        if (!cmd.quotation && adv != null && adv > 0) {
            val total = repo.totalsOf(bill).grandTotal
            val amt = adv.coerceAtMost(total)
            repo.addPayment(
                bill.id,
                Payment(
                    id = newId(), date = Dates.today(), amountPaise = amt,
                    kind = if (amt >= total) PayKind.FINAL else PayKind.ADVANCE,
                    method = cmd.method ?: PayMethod.UPI, upiApp = cmd.upiApp,
                ),
            )
        }
        val t = repo.totalsOf(repo.bill(bill.id) ?: bill)
        val what = if (cmd.quotation) "Quotation" else "Bill"
        val bal = if (!cmd.quotation && t.paidTotal > 0) ", balance ${Money.format(t.balance)}" else ""
        return ActionResult.BillDone("$what ${bill.number} for ${client.name}: ${Money.format(t.grandTotal)}$bal", bill.id)
    }

    fun booking(repo: Repository, cmd: ParsedCommand.NewBooking, client: Client): ActionResult {
        val date = cmd.date ?: return ActionResult.Failed("Tell me the date, like “19 Jan” or “tomorrow”.")
        val ev = BookingEvent(
            id = newId(), occasion = cmd.occasion ?: "Bridal", date = date, startMin = cmd.startMin,
            venue = cmd.venue.orEmpty(), peopleCount = (cmd.people ?: 1).coerceAtLeast(1),
            serviceId = cmd.serviceId, packageName = cmd.serviceText.orEmpty(), ratePaise = cmd.ratePaise ?: 0,
        )
        val b = Booking(id = newId(), clientId = client.id, title = cmd.occasion.orEmpty(), status = BookingStatus.CONFIRMED, events = listOf(ev))
        repo.upsertBooking(b)
        var extra = ""
        val adv = cmd.advancePaise
        if ((adv != null && adv > 0) || cmd.makeInvoice) {
            val billId = repo.invoiceFromBooking(b.id)
            val draft = billId?.let { repo.bill(it) }
            if (draft != null && draft.lines.any { it.ratePaise > 0 }) {
                val issued = repo.issueBill(draft)
                if (adv != null && adv > 0) {
                    repo.addPayment(issued.id, Payment(id = newId(), date = Dates.today(), amountPaise = adv.coerceAtMost(repo.totalsOf(issued).grandTotal), kind = PayKind.ADVANCE, method = cmd.method ?: PayMethod.UPI, upiApp = cmd.upiApp))
                    extra = ". Advance ${Money.format(adv)} recorded on ${issued.number}"
                } else extra = ". Bill ${issued.number} created"
            }
        }
        val time = cmd.startMin?.let { " at ${Dates.time(it)}" }.orEmpty()
        return ActionResult.BookingDone("Booked ${client.name} on ${Dates.format(date)}$time$extra", b.id)
    }

    fun addClient(repo: Repository, cmd: ParsedCommand.AddClient): ActionResult {
        if (cmd.name.isBlank()) return ActionResult.Failed("Tell me the client's name.")
        val c = Client(id = newId(), name = cmd.name.trim(), phone = cmd.phone.orEmpty(), city = cmd.area.orEmpty(), notes = cmd.notes.orEmpty())
        repo.upsertClient(c)
        return ActionResult.ClientDone("Added ${c.name}", c.id)
    }

    fun payment(repo: Repository, cmd: ParsedCommand.RecordPayment, client: Client): ActionResult {
        val amt = cmd.amountPaise ?: return ActionResult.Failed("How much did ${client.name} pay?")
        if (amt <= 0) return ActionResult.Failed("The amount must be more than ₹0.")
        val inv = AssistantQueries.oldestOpenInvoice(repo.data.value, client.id)
            ?: return ActionResult.Failed("${client.name} has no unpaid bill. Make a bill first, then record the payment.")
        val bal = repo.totalsOf(inv).balance
        if (amt > bal) return ActionResult.Failed("${Money.format(amt)} is more than the ${Money.format(bal)} due on ${inv.number}. Check the amount.")
        repo.addPayment(inv.id, Payment(id = newId(), date = cmd.date ?: Dates.today(), amountPaise = amt, kind = if (amt == bal) PayKind.FINAL else PayKind.PART, method = cmd.method ?: PayMethod.UPI, upiApp = cmd.upiApp))
        val left = bal - amt
        return ActionResult.BillDone("Recorded ${Money.format(amt)} from ${client.name} on ${inv.number}. " + if (left == 0L) "Fully paid." else "Still due: ${Money.format(left)}.", inv.id)
    }

    fun service(repo: Repository, cmd: ParsedCommand.AddService): ActionResult {
        if (cmd.name.isBlank()) return ActionResult.Failed("Tell me the service name.")
        val d = repo.data.value
        val existing = d.services.firstOrNull { it.name.equals(cmd.name.trim(), true) }
        val s = (existing ?: ServiceItem(id = newId(), name = cmd.name.trim(), sortOrder = (d.services.maxOfOrNull { it.sortOrder } ?: 0) + 1))
            .copy(ratePaise = cmd.ratePaise ?: existing?.ratePaise ?: 0, category = cmd.category ?: existing?.category ?: "Other", isAddOn = cmd.isAddOn, active = true)
        repo.upsertService(s)
        return ActionResult.Done((if (existing != null) "Updated " else "Added ") + "${s.name} at ${Money.format(s.ratePaise)}" + if (s.isAddOn) " (add-on)" else "")
    }

    fun expense(repo: Repository, cmd: ParsedCommand.AddExpense): ActionResult {
        val amt = cmd.amountPaise ?: return ActionResult.Failed("How much did you spend?")
        if (amt <= 0) return ActionResult.Failed("The amount must be more than ₹0.")
        repo.upsertExpense(Expense(id = newId(), date = cmd.date ?: Dates.today(), amountPaise = amt, category = cmd.category, note = cmd.note, method = cmd.method ?: PayMethod.CASH))
        return ActionResult.Done("Saved expense ${Money.format(amt)} · ${cmd.category.label}" + if (cmd.note.isNotBlank()) " · ${cmd.note}" else "")
    }
}
