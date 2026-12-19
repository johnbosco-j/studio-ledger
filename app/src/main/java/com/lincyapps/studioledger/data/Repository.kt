package com.lincyapps.studioledger.data

import android.content.Context
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.Dates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

/**
 * Offline single-file JSON store. All reads come from [data] (StateFlow, in-memory).
 * Every mutation goes through [update], which applies the transform atomically and
 * persists asynchronously with an atomic file replace.
 */
class Repository(private val context: Context) {

    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }
    private val file = File(context.filesDir, "studio_ledger.json")
    private val tmp = File(context.filesDir, "studio_ledger.json.tmp")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeLock = Mutex()
    private val lock = Any()

    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    val brandDir: File get() = File(context.filesDir, "brand").apply { mkdirs() }

    private fun load(): AppData {
        val d = runCatching { if (file.exists()) json.decodeFromString(AppData.serializer(), file.readText()) else null }.getOrNull()
        return d ?: seed()
    }

    fun update(transform: (AppData) -> AppData): AppData {
        val next: AppData
        synchronized(lock) {
            next = transform(_data.value)
            _data.value = next
        }
        persist(next)
        return next
    }

    private fun persist(d: AppData) {
        scope.launch {
            writeLock.withLock {
                val text = json.encodeToString(AppData.serializer(), d)
                tmp.writeText(text)
                if (!tmp.renameTo(file)) { file.writeText(text); tmp.delete() }
            }
        }
    }

    fun exportJson(): String = json.encodeToString(AppData.serializer(), _data.value)

    fun importJson(text: String) {
        val d = json.decodeFromString(AppData.serializer(), text)
        update { d }
    }

    // ---------- lookups ----------
    fun client(id: String?): Client? = id?.let { i -> data.value.clients.firstOrNull { it.id == i } }
    fun bill(id: String?): Bill? = id?.let { i -> data.value.bills.firstOrNull { it.id == i } }
    fun booking(id: String?): Booking? = id?.let { i -> data.value.bookings.firstOrNull { it.id == i } }
    fun enquiry(id: String?): Enquiry? = id?.let { i -> data.value.enquiries.firstOrNull { it.id == i } }

    // ---------- profile / settings ----------
    fun saveProfile(p: BusinessProfile) = update { it.copy(profile = p) }
    fun saveSettings(s: BillSettings) = update { it.copy(settings = s) }

    // ---------- generic upserts ----------
    fun upsertClient(c: Client) = update { d ->
        val now = System.currentTimeMillis()
        val cc = if (c.createdAt == 0L) c.copy(createdAt = now) else c
        d.copy(clients = d.clients.upsert(cc) { it.id })
    }
    fun deleteClient(id: String) = update { d -> d.copy(clients = d.clients.filterNot { it.id == id }) }

    fun upsertService(s: ServiceItem) = update { d -> d.copy(services = d.services.upsert(s) { it.id }) }
    fun deleteService(id: String) = update { d -> d.copy(services = d.services.filterNot { it.id == id }) }
    fun upsertPackage(p: ServicePackage) = update { d -> d.copy(packages = d.packages.upsert(p) { it.id }) }
    fun deletePackage(id: String) = update { d -> d.copy(packages = d.packages.filterNot { it.id == id }) }

    fun upsertBooking(b: Booking) = update { d ->
        val bb = if (b.createdAt == 0L) b.copy(createdAt = System.currentTimeMillis()) else b
        d.copy(bookings = d.bookings.upsert(bb) { it.id })
    }
    fun deleteBooking(id: String) = update { d -> d.copy(bookings = d.bookings.filterNot { it.id == id }) }

    fun upsertEnquiry(e: Enquiry) = update { d ->
        val ee = if (e.createdAt == 0L) e.copy(createdAt = System.currentTimeMillis()) else e
        d.copy(enquiries = d.enquiries.upsert(ee) { it.id })
    }
    fun deleteEnquiry(id: String) = update { d -> d.copy(enquiries = d.enquiries.filterNot { it.id == id }) }

    /** Save a bill as-is (draft or edits of an issued bill; keeps its number). */
    fun saveBill(b: Bill) = update { d ->
        val now = System.currentTimeMillis()
        val bb = b.copy(createdAt = if (b.createdAt == 0L) now else b.createdAt, updatedAt = now)
        d.copy(bills = d.bills.upsert(bb) { it.id })
    }

    /** Delete a DRAFT bill only. Issued bills must be voided. */
    fun deleteDraft(id: String) = update { d -> d.copy(bills = d.bills.filterNot { it.id == id && it.status == BillStatus.DRAFT }) }

    fun voidBill(id: String) = update { d -> d.copy(bills = d.bills.map { if (it.id == id) it.copy(status = BillStatus.VOID, updatedAt = System.currentTimeMillis()) else it }) }

    /** Save and issue: assigns the next number in the bill's series (never reused). Returns the issued bill. */
    fun issueBill(b: Bill): Bill {
        var issued = b
        update { d ->
            var s = resetIfNeeded(d.settings, LocalDate.ofEpochDay(b.issueDate))
            val now = System.currentTimeMillis()
            if (b.number == null) {
                val (num, s2) = nextNumber(s, b.type, LocalDate.ofEpochDay(b.issueDate))
                s = s2
                issued = b.copy(number = num)
            }
            issued = issued.copy(
                status = if (issued.status == BillStatus.DRAFT) BillStatus.ISSUED else issued.status,
                createdAt = if (issued.createdAt == 0L) now else issued.createdAt, updatedAt = now,
            )
            d.copy(settings = s, bills = d.bills.upsert(issued) { it.id })
        }
        return issued
    }

    /** Record a payment against a bill and assign a receipt number. Returns the updated bill. */
    fun addPayment(billId: String, p: Payment): Bill? {
        var out: Bill? = null
        update { d ->
            val bill = d.bills.firstOrNull { it.id == billId } ?: return@update d
            var s = resetIfNeeded(d.settings, LocalDate.ofEpochDay(p.date))
            var pay = p
            if (p.kind != PayKind.TRIAL_CREDIT && p.receiptNo == null) {
                val (num, s2) = nextReceipt(s, LocalDate.ofEpochDay(p.date)); s = s2
                pay = p.copy(receiptNo = num)
            }
            val nb = bill.copy(payments = bill.payments + pay, updatedAt = System.currentTimeMillis())
            out = nb
            d.copy(settings = s, bills = d.bills.upsert(nb) { it.id })
        }
        return out
    }

    fun deletePayment(billId: String, paymentId: String) = update { d ->
        d.copy(bills = d.bills.map { b -> if (b.id == billId) b.copy(payments = b.payments.filterNot { it.id == paymentId }) else b })
    }

    /** Quotation → new INVOICE draft. Marks quote CONVERTED. Returns new invoice id. */
    fun convertQuoteToInvoice(quoteId: String): String? {
        val q = bill(quoteId) ?: return null
        val inv = q.copy(
            id = newId(), type = BillType.INVOICE, number = null, status = BillStatus.DRAFT,
            issueDate = Dates.today(), dueDate = null, sourceQuoteId = q.id, convertedToId = null,
            payments = emptyList(), lines = q.lines.map { it.copy(id = newId()) },
            terms = q.terms.ifBlank { data.value.profile.defaultTerms }, createdAt = 0, updatedAt = 0,
        )
        update { d ->
            d.copy(bills = d.bills.map { if (it.id == q.id) it.copy(status = BillStatus.CONVERTED, convertedToId = inv.id) else it } + inv)
        }
        return inv.id
    }

    /** Quotation → booking (confirmed). Lines with event dates become events. */
    fun convertQuoteToBooking(quoteId: String): String? {
        val q = bill(quoteId) ?: return null
        val events = q.lines.filter { it.eventDate != null }.map {
            BookingEvent(id = newId(), occasion = q.title.ifBlank { "Bridal" }, date = it.eventDate!!, packageName = it.description, ratePaise = it.ratePaise, peopleCount = it.qty)
        }.ifEmpty { listOf(BookingEvent(id = newId(), occasion = q.title.ifBlank { "Bridal" }, date = q.dueDate ?: Dates.today(), packageName = q.lines.firstOrNull()?.description ?: "")) }
        val b = Booking(id = newId(), clientId = q.clientId, title = q.title, status = BookingStatus.CONFIRMED, events = events, createdAt = System.currentTimeMillis())
        update { d -> d.copy(bookings = d.bookings + b, bills = d.bills.map { if (it.id == q.id) it.copy(bookingId = b.id) else it }) }
        return b.id
    }

    /** Build an invoice draft from a booking's events (+ trial credit). Returns bill id. */
    fun invoiceFromBooking(bookingId: String): String? {
        val bk = booking(bookingId) ?: return null
        val d = data.value
        val existing = d.bills.firstOrNull { it.bookingId == bookingId && it.type == BillType.INVOICE && it.status != BillStatus.VOID }
        if (existing != null) return existing.id
        val client = client(bk.clientId)
        val lines = bk.events.sortedBy { it.date }.map { e ->
            val desc = listOf(e.occasion, e.packageName).filter { it.isNotBlank() }.joinToString(" – ")
            val sub = listOf(e.venue, Dates.format(e.date), Dates.timeRange(e.startMin, e.endMin)).filter { it.isNotBlank() }.joinToString(" · ")
            BillLine(id = newId(), description = desc.ifBlank { "Service" }, subText = sub, serviceId = e.serviceId, eventDate = e.date, qty = e.peopleCount.coerceAtLeast(1), ratePaise = e.ratePaise)
        }
        val payments = if (bk.trialPaid && bk.trialDeduct && bk.trialFeePaise > 0)
            listOf(Payment(id = newId(), date = bk.trialDate ?: Dates.today(), amountPaise = bk.trialFeePaise, kind = PayKind.TRIAL_CREDIT, note = "Trial fee adjusted")) else emptyList()
        val s = d.settings
        val bill = Bill(
            id = newId(), type = BillType.INVOICE, issueDate = Dates.today(), clientId = bk.clientId, bookingId = bk.id,
            title = bk.title.ifBlank { bk.events.firstOrNull()?.occasion ?: "" }, lines = lines,
            gstEnabled = s.gstEnabled, gstRateBp = s.gstRateBp, gstInclusive = s.gstInclusive,
            placeOfSupplyStateCode = client?.stateCode ?: "", roundOff = s.roundOffEnabled,
            payments = payments, terms = d.profile.defaultTerms, notes = bk.notes,
        )
        saveBill(bill)
        return bill.id
    }

    /** New blank bill with defaults from settings/profile. Not saved. */
    fun blankBill(type: BillType, clientId: String = ""): Bill {
        val d = data.value; val s = d.settings
        val today = Dates.today()
        return Bill(
            id = newId(), type = type, issueDate = today,
            dueDate = if (type == BillType.QUOTATION) today + s.quoteValidityDays else null,
            clientId = clientId, gstEnabled = s.gstEnabled, gstRateBp = s.gstRateBp, gstInclusive = s.gstInclusive,
            placeOfSupplyStateCode = client(clientId)?.stateCode ?: "",
            roundOff = s.roundOffEnabled,
            terms = d.profile.defaultTerms,
            notes = if (type == BillType.QUOTATION) d.profile.defaultQuoteNotes else "",
        )
    }

    fun totalsOf(b: Bill) = BillCalculator.compute(b, data.value.profile.stateCode)

    // ---------- numbering ----------
    private fun fyKey(date: LocalDate): String {
        val start = if (date.monthValue >= 4) date.year else date.year - 1
        return "%02d-%02d".format(start % 100, (start + 1) % 100)
    }

    private fun periodKey(s: BillSettings, date: LocalDate): String = when (s.resetMode) {
        ResetMode.NEVER -> ""
        ResetMode.FINANCIAL_YEAR -> fyKey(date)
        ResetMode.CALENDAR_YEAR -> date.year.toString()
    }

    private fun resetIfNeeded(s: BillSettings, date: LocalDate): BillSettings {
        val key = periodKey(s, date)
        if (s.resetMode == ResetMode.NEVER || key == s.lastResetKey) return s
        // first use in a new period → restart all series at 1
        return if (s.lastResetKey.isEmpty()) s.copy(lastResetKey = key)
        else s.copy(lastResetKey = key, nextInvoiceNo = 1, nextQuoteNo = 1, nextReceiptNo = 1)
    }

    fun formatNumber(s: BillSettings, prefix: String, seq: Int, date: LocalDate): String {
        val padded = seq.toString().padStart(s.padWidth.coerceIn(1, 8), '0')
        val key = periodKey(s, date)
        return if (key.isEmpty()) "$prefix-$padded" else "$prefix/$key/$padded"
    }

    private fun nextNumber(s: BillSettings, type: BillType, date: LocalDate): Pair<String, BillSettings> = when (type) {
        BillType.INVOICE -> formatNumber(s, s.invoicePrefix, s.nextInvoiceNo, date) to s.copy(nextInvoiceNo = s.nextInvoiceNo + 1)
        BillType.QUOTATION -> formatNumber(s, s.quotePrefix, s.nextQuoteNo, date) to s.copy(nextQuoteNo = s.nextQuoteNo + 1)
    }

    private fun nextReceipt(s: BillSettings, date: LocalDate): Pair<String, BillSettings> =
        formatNumber(s, s.receiptPrefix, s.nextReceiptNo, date) to s.copy(nextReceiptNo = s.nextReceiptNo + 1)

    fun previewNextNumber(type: BillType): String {
        val s = data.value.settings
        val today = LocalDate.now()
        return when (type) {
            BillType.INVOICE -> formatNumber(s, s.invoicePrefix, s.nextInvoiceNo, today)
            BillType.QUOTATION -> formatNumber(s, s.quotePrefix, s.nextQuoteNo, today)
        }
    }

    // ---------- seed ----------
    private fun seed(): AppData {
        fun svc(i: Int, name: String, cat: String, rupees: Long, dur: Int?) =
            ServiceItem(id = newId(), name = name, category = cat, ratePaise = rupees * 100, durationMin = dur, sortOrder = i)
        val services = listOf(
            svc(0, "Bridal Makeup", "Makeup", 15000, 180),
            svc(1, "HD Makeup", "Makeup", 8000, 120),
            svc(2, "Airbrush Makeup", "Makeup", 12000, 120),
            svc(3, "Party Makeup", "Makeup", 3500, 60),
            svc(4, "Engagement Makeup", "Makeup", 7000, 90),
            svc(5, "Trial Makeup", "Makeup", 2000, 60),
            svc(6, "Hairstyling", "Hair", 2000, 45),
            svc(7, "Saree Draping", "Draping", 800, 20),
            svc(8, "Mehendi (per hand)", "Mehendi", 1000, 60),
            svc(9, "Nail Art", "Nails", 1200, 45),
            svc(10, "Lash Application", "Makeup", 600, 15),
            svc(11, "Touch-up / Standby (per hour)", "Makeup", 1000, 60),
        )
        return AppData(services = services)
    }
}

inline fun <T> List<T>.upsert(item: T, key: (T) -> String): List<T> {
    val k = key(item)
    val idx = indexOfFirst { key(it) == k }
    return if (idx < 0) this + item else toMutableList().also { it[idx] = item }
}
