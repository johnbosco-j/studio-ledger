package com.lincyapps.studioledger.ui.clients

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.lincyapps.studioledger.data.AppData
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.ui.components.payStatusColor

/** GST state / UT codes. */
internal val INDIAN_STATES: List<Pair<String, String>> = listOf(
    "01" to "Jammu and Kashmir",
    "02" to "Himachal Pradesh",
    "03" to "Punjab",
    "04" to "Chandigarh",
    "05" to "Uttarakhand",
    "06" to "Haryana",
    "07" to "Delhi",
    "08" to "Rajasthan",
    "09" to "Uttar Pradesh",
    "10" to "Bihar",
    "11" to "Sikkim",
    "12" to "Arunachal Pradesh",
    "13" to "Nagaland",
    "14" to "Manipur",
    "15" to "Mizoram",
    "16" to "Tripura",
    "17" to "Meghalaya",
    "18" to "Assam",
    "19" to "West Bengal",
    "20" to "Jharkhand",
    "21" to "Odisha",
    "22" to "Chhattisgarh",
    "23" to "Madhya Pradesh",
    "24" to "Gujarat",
    "26" to "Dadra and Nagar Haveli and Daman and Diu",
    "27" to "Maharashtra",
    "29" to "Karnataka",
    "30" to "Goa",
    "31" to "Lakshadweep",
    "32" to "Kerala",
    "33" to "Tamil Nadu",
    "34" to "Puducherry",
    "35" to "Andaman and Nicobar Islands",
    "36" to "Telangana",
    "37" to "Andhra Pradesh",
    "38" to "Ladakh",
    "97" to "Other Territory",
)

internal fun stateName(code: String): String? = INDIAN_STATES.firstOrNull { it.first == code }?.second

private val GSTIN_RE = Regex("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$")
internal fun isValidGstin(g: String): Boolean = g.length == 15 && GSTIN_RE.matches(g)

internal data class ClientStats(
    val bookings: Int = 0,
    val billed: Long = 0,
    val paid: Long = 0,
    val due: Long = 0,
    val lastActivity: Long = 0,
)

/** Per-client totals. Billed/paid/due use ISSUED invoices only. */
internal fun clientStats(data: AppData): Map<String, ClientStats> {
    val out = HashMap<String, ClientStats>()
    data.bookings.forEach { b ->
        val s = out[b.clientId] ?: ClientStats()
        out[b.clientId] = s.copy(bookings = s.bookings + 1, lastActivity = maxOf(s.lastActivity, b.createdAt))
    }
    data.bills.forEach { bill ->
        val s = out[bill.clientId] ?: ClientStats()
        var n = s.copy(lastActivity = maxOf(s.lastActivity, bill.updatedAt, bill.createdAt))
        if (bill.type == BillType.INVOICE && bill.status == BillStatus.ISSUED) {
            val t = BillCalculator.compute(bill, data.profile.stateCode)
            n = n.copy(billed = n.billed + t.grandTotal, paid = n.paid + t.paidTotal, due = n.due + t.balance.coerceAtLeast(0))
        }
        out[bill.clientId] = n
    }
    return out
}

private val Grey = Color(0xFF8A8F99)

/** Pill label + colour for a bill row. */
@Composable
internal fun billPill(data: AppData, bill: Bill): Pair<String, Color> = when {
    bill.status == BillStatus.VOID -> "Void" to Grey
    bill.status == BillStatus.DRAFT -> "Draft" to Grey
    bill.type == BillType.QUOTATION && bill.status == BillStatus.CONVERTED -> "Converted" to MaterialTheme.colorScheme.secondary
    bill.type == BillType.QUOTATION -> "Quote" to MaterialTheme.colorScheme.secondary
    else -> {
        val t = BillCalculator.compute(bill, data.profile.stateCode)
        t.payStatus.label to payStatusColor(t.payStatus)
    }
}
