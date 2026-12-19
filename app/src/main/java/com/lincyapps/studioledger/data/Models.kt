package com.lincyapps.studioledger.data

import kotlinx.serialization.Serializable

/*
 * All money is Long paise (₹1 = 100). Percentages are Int basis points (18% = 1800).
 * Dates are LocalDate epochDay (Long). Times are minutes from midnight (Int).
 * Every entity has a String id (UUID).
 */

@Serializable
enum class DiscountMode { NONE, PCT, FLAT }

@Serializable
enum class BillType { QUOTATION, INVOICE }

@Serializable
enum class BillStatus { DRAFT, ISSUED, CONVERTED, VOID }

@Serializable
enum class PayMethod(val label: String) { CASH("Cash"), UPI("UPI"), CARD("Card"), BANK_TRANSFER("Bank transfer"), OTHER("Other") }

@Serializable
enum class PayKind(val label: String) { ADVANCE("Advance"), PART("Part payment"), FINAL("Final payment"), TRIAL_CREDIT("Trial credit") }

@Serializable
enum class BookingStatus(val label: String) { ENQUIRY("Enquiry"), PENDING("Pending"), CONFIRMED("Confirmed"), COMPLETED("Completed"), CANCELLED("Cancelled") }

@Serializable
enum class EnquiryStatus(val label: String) { NEW("New"), FOLLOW_UP("Follow-up"), QUOTED("Quoted"), WON("Won"), LOST("Lost") }

@Serializable
enum class ResetMode(val label: String) { NEVER("Never"), FINANCIAL_YEAR("Every financial year (April)"), CALENDAR_YEAR("Every calendar year") }

val SERVICE_CATEGORIES = listOf("Makeup", "Hair", "Draping", "Mehendi", "Nails", "Skin", "Grooming", "Other")
val OCCASIONS = listOf("Bridal", "Engagement", "Haldi", "Mehendi", "Sangeet", "Reception", "Party", "Shoot", "Other")
val SOURCES = listOf("Instagram", "Walk-in", "Referral", "WhatsApp", "Other")
val UPI_APPS = listOf("GPay", "PhonePe", "Paytm", "BHIM", "Other")

@Serializable
data class BusinessProfile(
    val name: String = "",
    val tagline: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val altPhone: String = "",
    val email: String = "",
    val address: String = "",
    val city: String = "",
    val stateName: String = "",
    val stateCode: String = "",      // 2-digit GST state code
    val gstin: String = "",
    val upiId: String = "",
    val bankDetails: String = "",
    val logoPath: String? = null,     // absolute path inside filesDir/brand
    val signaturePath: String? = null,
    val upiQrPath: String? = null,    // uploaded UPI QR photo printed on bills
    val signerName: String = "",
    val accentColor: Long = 0xFFA3153A,
    val defaultTerms: String = DEFAULT_TERMS,
    val defaultQuoteNotes: String = "",
    val footerNote: String = "Thank you for choosing us!",
)

const val DEFAULT_TERMS =
    "Booking is confirmed only after the advance is received. The advance is non-refundable but can move to a new date once if we are told at least 7 days ahead. The remaining balance is to be paid before makeup starts on the event day. Travel, stay and food are charged separately."

@Serializable
data class BillSettings(
    val invoicePrefix: String = "INV",
    val quotePrefix: String = "QT",
    val receiptPrefix: String = "RCPT",
    val nextInvoiceNo: Int = 1,
    val nextQuoteNo: Int = 1,
    val nextReceiptNo: Int = 1,
    val padWidth: Int = 4,
    val resetMode: ResetMode = ResetMode.FINANCIAL_YEAR,   // Indian accounting year (April–March) by default
    val lastResetKey: String = "",
    val periodCounters: Map<String, Int> = emptyMap(),     // "INVOICE|25-26" -> next number for past periods
    val advancePercent: Int = 25,                          // suggested advance to confirm a booking (0 = off)
    val gstEnabled: Boolean = false,
    val gstRateBp: Int = 1800,
    val gstInclusive: Boolean = false,
    val roundOffEnabled: Boolean = true,
    val quoteValidityDays: Int = 15,
    val showAmountInWords: Boolean = true,
    val showSignature: Boolean = true,
    val showUpi: Boolean = true,
    val remindersEnabled: Boolean = true,
    val onboarded: Boolean = false,
    // backup safety
    val lastBackupAt: Long = 0,              // epoch millis of last successful backup file
    val backupReminderDays: Int = 7,         // 0 = off
    // policies: ids of default PolicyBlock for quotes / invoices (null = none)
    val defaultQuotePolicyId: String? = null,
    val defaultInvoicePolicyId: String? = null,
    val earlyMorningBeforeMin: Int = 360,    // events starting before this count as early-morning (06:00)
)

@Serializable
data class ServiceItem(
    val id: String,
    val name: String,
    val category: String = "Makeup",
    val ratePaise: Long = 0,
    val durationMin: Int? = null,
    val description: String = "",
    val active: Boolean = true,
    val sortOrder: Int = 0,
    val isAddOn: Boolean = false,            // shown as one-tap chips in the bill editor (travel, early morning…)
)

@Serializable
data class PackageComponent(val serviceId: String, val qty: Int = 1)

@Serializable
data class ServicePackage(
    val id: String,
    val name: String,
    val ratePaise: Long = 0,
    val description: String = "",
    val components: List<PackageComponent> = emptyList(),
)

@Serializable
data class Client(
    val id: String,
    val name: String,
    val phone: String = "",
    val altPhone: String = "",
    val email: String = "",
    val address: String = "",
    val city: String = "",
    val stateCode: String = "",
    val gstin: String = "",
    val notes: String = "",
    val source: String = "",
    val createdAt: Long = 0,
    // location: a pasted Google Maps / WhatsApp location link, or lat,lng
    val mapLink: String = "",
    // beauty profile (look record)
    val skinType: String = "",               // e.g. Oily, Dry, Combination, Normal, Sensitive
    val undertone: String = "",              // Warm, Cool, Neutral, Olive
    val allergies: String = "",              // shown as a red banner wherever the client appears
    val shades: String = "",                 // foundation / concealer shades used
    val preferences: String = "",            // likes, dislikes, lash/glue prefs
    val birthday: Long? = null,              // epochDay
    val anniversary: Long? = null,           // epochDay
    val photoConsent: PhotoConsent = PhotoConsent.ASK,
    val noteLog: List<ClientNote> = emptyList(),
)

@Serializable
enum class PhotoConsent(val label: String) { ASK("Not asked"), YES("Can post"), PRIVATE("Private only"), NO("No photos") }

@Serializable
data class ClientNote(val id: String, val date: Long, val text: String)   // date = epoch millis

@Serializable
enum class PhotoTag(val label: String) { REFERENCE("Reference"), TRIAL("Trial"), FINAL("Final look"), BEFORE_AFTER("Before / after"), OTHER("Other") }

/** A photo stored privately in filesDir/photos. */
@Serializable
data class LookPhoto(
    val id: String,
    val clientId: String,
    val bookingId: String? = null,
    val fileName: String,                    // inside filesDir/photos
    val tag: PhotoTag = PhotoTag.OTHER,
    val productsUsed: String = "",
    val note: String = "",
    val createdAt: Long = 0,
)

@Serializable
enum class ExpenseCategory(val label: String) { KIT("Kit & products"), TRAVEL("Travel"), ASSISTANT("Assistant / staff"), STAY("Stay & food"), MARKETING("Marketing"), RENT("Rent & bills"), OTHER("Other") }

@Serializable
data class Expense(
    val id: String,
    val date: Long,                          // epochDay
    val amountPaise: Long,
    val category: ExpenseCategory = ExpenseCategory.KIT,
    val note: String = "",
    val method: PayMethod = PayMethod.CASH,
    val bookingId: String? = null,
    val createdAt: Long = 0,
)

/** Reusable terms text printed on quotes / invoices. */
@Serializable
data class PolicyBlock(val id: String, val title: String, val text: String)

/** WhatsApp message template. Placeholders: {name} {date} {time} {venue} {occasion} {due} {business} {upi} */
@Serializable
data class MessageTemplate(val id: String, val title: String, val text: String)

@Serializable
enum class AdvanceOutcome(val label: String) { NONE("No advance"), FORFEITED("Advance kept"), REFUNDED("Advance refunded") }

@Serializable
data class DateChange(val date: Long, val fromDay: Long, val toDay: Long, val reason: String = "")

@Serializable
data class BookingEvent(
    val id: String,
    val occasion: String = "Bridal",
    val date: Long,                 // epochDay
    val startMin: Int? = null,      // minutes from midnight
    val endMin: Int? = null,
    val venue: String = "",
    val peopleCount: Int = 1,
    val serviceId: String? = null,  // optional catalogue service / package name used for invoice
    val packageName: String = "",
    val ratePaise: Long = 0,        // price for this event (per person)
)

@Serializable
data class Booking(
    val id: String,
    val clientId: String,
    val title: String = "",
    val status: BookingStatus = BookingStatus.CONFIRMED,
    val events: List<BookingEvent> = emptyList(),
    val trialDate: Long? = null,
    val trialFeePaise: Long = 0,
    val trialPaid: Boolean = false,
    val trialDeduct: Boolean = true,
    val trialNotes: String = "",
    val staffNames: String = "",
    val source: String = "",
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val createdAt: Long = 0,
    // cancellation record
    val cancelledAt: Long? = null,           // epoch millis
    val cancelReason: String = "",
    val advanceOutcome: AdvanceOutcome = AdvanceOutcome.NONE,
    val refundPaise: Long = 0,
    val dateChanges: List<DateChange> = emptyList(),
)

@Serializable
data class BillLine(
    val id: String,
    val description: String,
    val subText: String = "",
    val serviceId: String? = null,
    val eventDate: Long? = null,
    val hsnSac: String = "",
    val qty: Int = 1,
    val ratePaise: Long = 0,
    val lineDiscMode: DiscountMode = DiscountMode.NONE,
    val lineDiscValue: Long = 0,   // bp for PCT, paise for FLAT
)

@Serializable
data class Payment(
    val id: String,
    val receiptNo: String? = null,
    val date: Long,                 // epochDay
    val amountPaise: Long,
    val kind: PayKind = PayKind.PART,
    val method: PayMethod = PayMethod.CASH,
    val upiApp: String? = null,
    val reference: String = "",
    val note: String = "",
)

@Serializable
data class Bill(
    val id: String,
    val type: BillType = BillType.INVOICE,
    val number: String? = null,      // null while DRAFT
    val status: BillStatus = BillStatus.DRAFT,
    val issueDate: Long,             // epochDay
    val dueDate: Long? = null,       // invoice due / quotation valid-until
    val clientId: String,
    val bookingId: String? = null,
    val sourceQuoteId: String? = null,
    val convertedToId: String? = null,
    val title: String = "",          // occasion / subject
    val location: String = "",       // client / event location printed on the bill
    val startMin: Int? = null,       // getting-ready start time (minutes from midnight)
    val readyByMin: Int? = null,     // ready-by time
    val clientSignaturePath: String? = null,  // client's on-phone signature (transparent PNG in filesDir/signatures)
    val clientSignedAt: Long? = null,         // epoch millis
    val lines: List<BillLine> = emptyList(),
    val discountMode: DiscountMode = DiscountMode.NONE,
    val discountValue: Long = 0,
    val gstEnabled: Boolean = false,
    val gstRateBp: Int = 1800,
    val gstInclusive: Boolean = false,
    val placeOfSupplyStateCode: String = "",
    val roundOff: Boolean = true,
    val payments: List<Payment> = emptyList(),
    val notes: String = "",
    val terms: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

@Serializable
data class Enquiry(
    val id: String,
    val name: String,
    val phone: String = "",
    val occasion: String = "",
    val desiredDate: Long? = null,
    val budgetPaise: Long? = null,
    val source: String = "Instagram",
    val followUpDate: Long? = null,
    val status: EnquiryStatus = EnquiryStatus.NEW,
    val notes: String = "",
    val linkedBillId: String? = null,
    val linkedBookingId: String? = null,
    val clientId: String? = null,
    val createdAt: Long = 0,
)

/** Whole database: persisted as one JSON document. */
@Serializable
data class AppData(
    val version: Int = 1,
    val profile: BusinessProfile = BusinessProfile(),
    val settings: BillSettings = BillSettings(),
    val services: List<ServiceItem> = emptyList(),
    val packages: List<ServicePackage> = emptyList(),
    val clients: List<Client> = emptyList(),
    val bookings: List<Booking> = emptyList(),
    val bills: List<Bill> = emptyList(),
    val enquiries: List<Enquiry> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val photos: List<LookPhoto> = emptyList(),
    val policies: List<PolicyBlock> = DEFAULT_POLICIES,
    val templates: List<MessageTemplate> = DEFAULT_TEMPLATES,
    val addOnsSeeded: Boolean = false,
    val addOnsV2Seeded: Boolean = false,
    val fyNumberingMigrated: Boolean = false,
)

val DEFAULT_POLICIES = listOf(
    PolicyBlock("pol-standard", "Standard booking terms", DEFAULT_TERMS),
    PolicyBlock(
        "pol-quote", "Quotation terms",
        "Prices are valid until the date shown. The date is held only after the advance is paid. Travel outside the city, stay and early-morning starts are charged as listed.",
    ),
    PolicyBlock(
        "pol-trial", "Trial terms",
        "Trial fee is payable on the trial day. If you book the main event, the trial fee is adjusted in the final bill. Changes after the trial are included once.",
    ),
)

val DEFAULT_TEMPLATES = listOf(
    MessageTemplate("tpl-confirm", "Booking confirmed", "Hi {name}, your {occasion} booking on {date} at {time} is confirmed. Venue: {venue}. Thank you for choosing {business}!"),
    MessageTemplate("tpl-daybefore", "See you tomorrow", "Hi {name}, see you tomorrow at {time} at {venue}. Please come with a clean, moisturised face and hair washed the night before. — {business}"),
    MessageTemplate("tpl-trial", "Trial reminder", "Hi {name}, a reminder of your makeup trial on {date} at {time}. Bring photos of looks you like and your outfit colours. — {business}"),
    MessageTemplate("tpl-due", "Balance reminder", "Hi {name}, a gentle reminder that {due} is pending for your {occasion}. UPI: {upi}. Thank you!"),
    MessageTemplate("tpl-thanks", "Thank you + review", "Hi {name}, thank you for letting me be part of your {occasion}! If you loved your look, a short review or a tag on Instagram would mean a lot. — {business}"),
    MessageTemplate("tpl-anniv", "Anniversary wish", "Happy anniversary, {name}! Wishing you both lots of love. — {business}"),
)
