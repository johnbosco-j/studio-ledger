package com.lincyapps.studioledger.domain.assistant

import com.lincyapps.studioledger.data.ExpenseCategory
import com.lincyapps.studioledger.data.PayMethod

/*
 * The on-device assistant's vocabulary. Everything here is plain Kotlin: no Android, no network.
 * Money is paise, dates are epochDay, times are minutes from midnight (same as the data model).
 */

data class CtxClient(val id: String, val name: String, val phone: String = "")
data class CtxService(val id: String, val name: String, val category: String = "Makeup", val ratePaise: Long = 0, val isAddOn: Boolean = false)
data class CtxBooking(val id: String, val clientId: String, val date: Long, val startMin: Int? = null, val occasion: String = "")

/** What the parser knows about the user's own data. Built from AppData by [AssistantQueries.context]. */
data class ParseContext(
    val clients: List<CtxClient> = emptyList(),
    val services: List<CtxService> = emptyList(),
    val bookings: List<CtxBooking> = emptyList(),
    val today: Long,
    val advancePercent: Int = 0,
    val gstEnabled: Boolean = false,
)

/** Who a command is about. */
sealed interface ClientRef {
    data class Existing(val id: String, val name: String) : ClientRef
    data class New(val name: String, val phone: String? = null) : ClientRef
    /** Several saved clients fit what was said (e.g. two "Priya"s). The user picks one. */
    data class Ambiguous(val candidates: List<CtxClient>, val heard: String) : ClientRef
}

data class ItemDraft(val desc: String, val serviceId: String? = null, val qty: Int = 1, val ratePaise: Long? = null)

/** percent = true → value is basis points (10% = 1000); else value is paise. */
data class DiscountDraft(val percent: Boolean, val value: Long)

enum class QueryKind { TODAY, TOMORROW, DUES, CLIENT_DUES, MONTH_INCOME, NEXT_BOOKING, WEEK, DATE }

sealed interface ParsedCommand {
    /** Invoice (or quotation when [quotation]). [date] is the event date printed on the lines. */
    data class NewBill(
        val client: ClientRef?,
        val items: List<ItemDraft>,
        val discount: DiscountDraft? = null,
        val advancePaise: Long? = null,
        val method: PayMethod? = null,
        val upiApp: String? = null,
        val occasion: String? = null,
        val date: Long? = null,
        val quotation: Boolean = false,
    ) : ParsedCommand

    data class NewBooking(
        val client: ClientRef?,
        val date: Long?,
        val startMin: Int? = null,
        val occasion: String? = null,
        val serviceText: String? = null,
        val serviceId: String? = null,
        val ratePaise: Long? = null,
        val advancePaise: Long? = null,
        val method: PayMethod? = null,
        val upiApp: String? = null,
        val venue: String? = null,
        val people: Int? = null,
        val makeInvoice: Boolean = false,
    ) : ParsedCommand

    data class AddClient(val name: String, val phone: String? = null, val area: String? = null, val notes: String? = null) : ParsedCommand

    /** Applied to the client's oldest issued invoice that still has a balance. */
    data class RecordPayment(val client: ClientRef?, val amountPaise: Long?, val method: PayMethod? = null, val upiApp: String? = null, val date: Long? = null) : ParsedCommand

    data class AddService(val name: String, val ratePaise: Long?, val category: String? = null, val isAddOn: Boolean = false) : ParsedCommand

    data class AddExpense(val amountPaise: Long?, val category: ExpenseCategory, val note: String, val method: PayMethod? = null, val date: Long? = null) : ParsedCommand

    data class Query(val kind: QueryKind, val client: ClientRef? = null, val date: Long? = null) : ParsedCommand

    /** WhatsApp balance reminder. */
    data class Remind(val client: ClientRef?) : ParsedCommand

    data class Unknown(val hints: List<String>) : ParsedCommand
}
