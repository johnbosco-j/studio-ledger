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

    val photosDir: File get() = File(context.filesDir, "photos").apply { mkdirs() }

    private fun load(): AppData {
        val d = runCatching { if (file.exists()) json.decodeFromString(AppData.serializer(), file.readText()) else null }.getOrNull()
        return migrate(d ?: seed())
    }

    /** One-time upgrades for data saved by older versions. */
    private fun migrate(d: AppData): AppData {
        var x = d
        if (!x.addOnsSeeded) {
            val base = (x.services.maxOfOrNull { it.sortOrder } ?: 0) + 1
            val addOns = listOf(
                Triple("Travel / outstation", 1500L, "Add-ons"),
                Triple("Early-morning start", 1000L, "Add-ons"),
                Triple("Extra person (family)", 2500L, "Add-ons"),
                Triple("Lashes", 500L, "Add-ons"),
                Triple("Hair & draping assistant", 1500L, "Add-ons"),
                Triple("Stay (per night)", 2000L, "Add-ons"),
            ).mapIndexed { i, (n, r, c) -> ServiceItem(id = newId(), name = n, category = c, ratePaise = r * 100, sortOrder = base + i, isAddOn = true) }
            x = x.copy(services = x.services + addOns, addOnsSeeded = true)
        }
        if (!x.fyNumberingMigrated) {
            // Older installs used one running number. Switch to Indian financial-year numbering;
            // the current counters continue, so no number is ever repeated.
            val s = x.settings
            x = x.copy(
                settings = if (s.resetMode == ResetMode.NEVER) s.copy(resetMode = ResetMode.FINANCIAL_YEAR, lastResetKey = "") else s,
                fyNumberingMigrated = true,
            )
        }
        if (!x.addOnsV2Seeded) {
            val base = (x.services.maxOfOrNull { it.sortOrder } ?: 0) + 1
            val more = listOf(
                "Second saree change + touch-up" to 5000L,
                "Extra hour beyond booking" to 1000L,
                "Fresh flowers / accessories" to 1000L,
            ).filter { (n, _) -> x.services.none { it.name.equals(n, true) } }
                .mapIndexed { i, (n, r) -> ServiceItem(id = newId(), name = n, category = "Add-ons", ratePaise = r * 100, sortOrder = base + i, isAddOn = true) }
            x = x.copy(services = x.services + more, addOnsV2Seeded = true)
        }
        return x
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
            var s = d.settings
            val now = System.currentTimeMillis()
            if (b.number == null) {
                val series = if (b.type == BillType.INVOICE) Numbering.Series.INVOICE else Numbering.Series.QUOTE
                val (num, s2) = Numbering.allocate(d, s, series, LocalDate.ofEpochDay(b.issueDate))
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
            var s = d.settings
            var pay = p
            if (p.kind != PayKind.TRIAL_CREDIT && p.receiptNo == null && p.amountPaise > 0) {
                val (num, s2) = Numbering.allocate(d, s, Numbering.Series.RECEIPT, LocalDate.ofEpochDay(p.date)); s = s2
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
            location = bk.events.minByOrNull { it.date }?.venue?.ifBlank { null } ?: listOf(client?.address.orEmpty(), client?.city.orEmpty()).filter { it.isNotBlank() }.joinToString(", "),
            startMin = bk.events.minByOrNull { it.date }?.startMin,
            readyByMin = bk.events.minByOrNull { it.date }?.endMin,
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
            terms = defaultTermsFor(type),
            notes = if (type == BillType.QUOTATION) d.profile.defaultQuoteNotes else "",
        )
    }

    fun totalsOf(b: Bill) = BillCalculator.compute(b, data.value.profile.stateCode)

    // ---------- expenses ----------
    fun upsertExpense(e: Expense) = update { d ->
        val ee = if (e.createdAt == 0L) e.copy(createdAt = System.currentTimeMillis()) else e
        d.copy(expenses = d.expenses.upsert(ee) { it.id })
    }
    fun deleteExpense(id: String) = update { d -> d.copy(expenses = d.expenses.filterNot { it.id == id }) }

    // ---------- photos (private, filesDir/photos) ----------
    /** Copies the picked image into private storage (downscaled to max 1600px JPEG). Returns the saved photo or null. */
    fun addPhoto(uri: android.net.Uri, clientId: String, bookingId: String?, tag: PhotoTag): LookPhoto? {
        val name = newId() + ".jpg"
        val out = File(photosDir, name)
        val ok = runCatching {
            val src = context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) } ?: return null
            val max = 1600
            val scale = minOf(1f, max.toFloat() / maxOf(src.width, src.height))
            val bmp = if (scale < 1f) android.graphics.Bitmap.createScaledBitmap(src, (src.width * scale).toInt(), (src.height * scale).toInt(), true) else src
            out.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 86, it) }
            true
        }.getOrDefault(false)
        if (!ok) { out.delete(); return null }
        val p = LookPhoto(id = newId(), clientId = clientId, bookingId = bookingId, fileName = name, tag = tag, createdAt = System.currentTimeMillis())
        update { d -> d.copy(photos = d.photos + p) }
        return p
    }
    fun photoFile(p: LookPhoto): File = File(photosDir, p.fileName)
    fun updatePhoto(p: LookPhoto) = update { d -> d.copy(photos = d.photos.upsert(p) { it.id }) }
    fun deletePhoto(id: String) {
        val p = data.value.photos.firstOrNull { it.id == id } ?: return
        update { d -> d.copy(photos = d.photos.filterNot { it.id == id }) }
        runCatching { photoFile(p).delete() }
    }

    // ---------- policies & templates ----------
    fun upsertPolicy(p: PolicyBlock) = update { d -> d.copy(policies = d.policies.upsert(p) { it.id }) }
    fun deletePolicy(id: String) = update { d ->
        d.copy(
            policies = d.policies.filterNot { it.id == id },
            settings = d.settings.copy(
                defaultQuotePolicyId = d.settings.defaultQuotePolicyId.takeUnless { it == id },
                defaultInvoicePolicyId = d.settings.defaultInvoicePolicyId.takeUnless { it == id },
            ),
        )
    }
    fun upsertTemplate(t: MessageTemplate) = update { d -> d.copy(templates = d.templates.upsert(t) { it.id }) }
    fun deleteTemplate(id: String) = update { d -> d.copy(templates = d.templates.filterNot { it.id == id }) }

    /** Fill a template's {placeholders} for a client (and optional booking / bill). */
    fun fillTemplate(t: MessageTemplate, client: Client?, booking: Booking? = null, bill: Bill? = null): String {
        val d = data.value
        val ev = booking?.events?.filter { it.date >= Dates.today() }?.minByOrNull { it.date } ?: booking?.events?.minByOrNull { it.date }
        val due = bill?.let { totalsOf(it).balance }
            ?: d.bills.filter { it.clientId == client?.id && it.type == BillType.INVOICE && it.status == BillStatus.ISSUED }.sumOf { totalsOf(it).balance }
        val map = mapOf(
            "{name}" to (client?.name?.split(" ")?.firstOrNull().orEmpty().ifBlank { "there" }),
            "{date}" to (ev?.let { Dates.format(it.date) } ?: ""),
            "{time}" to (ev?.let { Dates.time(it.startMin) } ?: ""),
            "{venue}" to (ev?.venue ?: ""),
            "{occasion}" to (ev?.occasion?.lowercase() ?: booking?.title ?: bill?.title ?: "event"),
            "{due}" to com.lincyapps.studioledger.domain.Money.format(due.coerceAtLeast(0)),
            "{business}" to d.profile.name.ifBlank { "us" },
            "{upi}" to d.profile.upiId,
        )
        var out = t.text
        map.forEach { (k, v) -> out = out.replace(k, v) }
        return out.replace(Regex(" +"), " ").replace(" .", ".").replace(" ,", ",").trim()
    }

    // ---------- booking cancellation / date change ----------
    /**
     * Cancel a booking and record what happens to the advance.
     * REFUNDED adds a negative payment (refund) on the booking's invoice, if one exists, so totals stay true.
     */
    fun cancelBooking(bookingId: String, reason: String, outcome: AdvanceOutcome, refundPaise: Long) {
        update { d ->
            val now = System.currentTimeMillis()
            val bills = if (outcome == AdvanceOutcome.REFUNDED && refundPaise > 0) d.bills.map { b ->
                if (b.bookingId == bookingId && b.type == BillType.INVOICE && b.status != BillStatus.VOID)
                    b.copy(payments = b.payments + Payment(id = newId(), date = Dates.today(), amountPaise = -refundPaise, kind = PayKind.PART, note = "Refund on cancellation"), updatedAt = now)
                else b
            } else d.bills
            d.copy(
                bills = bills,
                bookings = d.bookings.map {
                    if (it.id == bookingId) it.copy(status = BookingStatus.CANCELLED, cancelledAt = now, cancelReason = reason, advanceOutcome = outcome, refundPaise = if (outcome == AdvanceOutcome.REFUNDED) refundPaise else 0) else it
                },
            )
        }
    }

    fun moveEvent(bookingId: String, eventId: String, toDay: Long, reason: String) = update { d ->
        d.copy(bookings = d.bookings.map { b ->
            if (b.id != bookingId) b else {
                val ev = b.events.firstOrNull { it.id == eventId } ?: return@map b
                b.copy(
                    events = b.events.map { if (it.id == eventId) it.copy(date = toDay) else it },
                    dateChanges = b.dateChanges + DateChange(System.currentTimeMillis(), ev.date, toDay, reason),
                )
            }
        })
    }

    // ---------- backup bookkeeping ----------
    fun markBackedUp() = update { d -> d.copy(settings = d.settings.copy(lastBackupAt = System.currentTimeMillis())) }

    /** Policy text to print on a new bill of this type (falls back to profile default terms). */
    fun defaultTermsFor(type: BillType): String {
        val d = data.value
        val id = if (type == BillType.QUOTATION) d.settings.defaultQuotePolicyId else d.settings.defaultInvoicePolicyId
        return d.policies.firstOrNull { it.id == id }?.text ?: d.profile.defaultTerms
    }

    // ---------- numbering (see Numbering.kt) ----------
    fun formatNumber(s: BillSettings, prefix: String, seq: Int, date: LocalDate): String = Numbering.format(s, prefix, seq, date)

    /** Financial year label for a date, e.g. "FY 2026-27". */
    fun financialYearLabel(date: LocalDate = LocalDate.now()): String {
        val start = if (date.monthValue >= 4) date.year else date.year - 1
        return "FY $start-${(start + 1) % 100}"
    }

    fun previewNextNumber(type: BillType, date: LocalDate = LocalDate.now()): String {
        val d = data.value
        return Numbering.allocate(d, d.settings, if (type == BillType.INVOICE) Numbering.Series.INVOICE else Numbering.Series.QUOTE, date).first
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
