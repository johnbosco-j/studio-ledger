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
    val signerName: String = "",
    val accentColor: Long = 0xFFB03A5B,
    val defaultTerms: String = DEFAULT_TERMS,
    val defaultQuoteNotes: String = "",
    val footerNote: String = "Thank you for choosing us!",
)

const val DEFAULT_TERMS =
    "Booking is confirmed only after the advance is received. The advance is non-refundable but can move to a new date once if we are told at least 7 days ahead. The remaining balance is to be paid on or before the event day. Travel beyond city limits is charged separately."

@Serializable
data class BillSettings(
    val invoicePrefix: String = "INV",
    val quotePrefix: String = "QT",
    val receiptPrefix: String = "RCPT",
    val nextInvoiceNo: Int = 1,
    val nextQuoteNo: Int = 1,
    val nextReceiptNo: Int = 1,
    val padWidth: Int = 4,
    val resetMode: ResetMode = ResetMode.NEVER,
    val lastResetKey: String = "",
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
)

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
)
