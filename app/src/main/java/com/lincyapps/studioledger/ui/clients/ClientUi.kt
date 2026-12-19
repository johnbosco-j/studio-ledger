package com.lincyapps.studioledger.ui.clients

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Studio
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


/** Pill label + colour for a bill row. */
@Composable
internal fun billPill(data: AppData, bill: Bill): Pair<String, Color> = when {
    bill.status == BillStatus.VOID -> "Void" to Studio.colors.muted
    bill.status == BillStatus.DRAFT -> "Draft" to Studio.colors.muted
    bill.type == BillType.QUOTATION && bill.status == BillStatus.CONVERTED -> "Converted" to MaterialTheme.colorScheme.secondary
    bill.type == BillType.QUOTATION -> "Quote" to MaterialTheme.colorScheme.secondary
    else -> {
        val t = BillCalculator.compute(bill, data.profile.stateCode)
        t.payStatus.label to payStatusColor(t.payStatus)
    }
}


// ---------------- v2 building blocks (clients) ----------------

/** White 18 dp card on Paper, no border. */
@Composable
internal fun ClientCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card).padding(Studio.space.md),
        content = content,
    )
}

/** Form / detail section: accent tile + title, then content, in a white card. */
@Composable
internal fun AccentSection(title: String, icon: ImageVector, accent: Accent, modifier: Modifier = Modifier, hint: String? = null, content: @Composable ColumnScope.() -> Unit) {
    ClientCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AccentTile(icon, accent, size = Studio.size.chip)
            Spacer(Modifier.width(Studio.space.sm))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(Studio.space.md))
        content()
    }
}

/** Gloock section title with optional count and trailing action (matches Home). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClientSectionHeader(title: String, meta: String? = null, modifier: Modifier = Modifier, action: (@Composable RowScope.() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().heightIn(min = Studio.space.touch).padding(top = Studio.space.md, start = Studio.space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Title + count wrap as a group so a trailing action never squeezes them at 320 dp / 200 % font.
        FlowRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(Studio.space.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            if (meta != null) {
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (action != null) action()
    }
}

internal val SKIN_TYPES = listOf("Oily", "Dry", "Combination", "Normal", "Sensitive")
internal val UNDERTONES = listOf("Warm", "Cool", "Neutral", "Olive")

internal fun Client.hasBeautyProfile(): Boolean =
    listOf(skinType, undertone, shades, preferences).any { it.isNotBlank() }

/** Pulls the first http(s) link out of pasted text (WhatsApp location shares include extra words). */
internal fun extractMapLink(text: String): String {
    val t = text.trim()
    return Regex("https?://\\S+").find(t)?.value ?: t
}

/** What "Open in Maps" would open for this link / address, or null if there is nothing. */
internal fun mapTarget(link: String, address: String = "", city: String = ""): String? {
    val l = link.trim()
    if (l.isNotBlank()) return l
    val a = listOf(address, city).filter { it.isNotBlank() }.joinToString(", ")
    return a.ifBlank { null }
}

/** Opens a pasted Maps link (http) in Maps / browser, or a geo: search for lat,lng or an address. */
internal fun openMap(ctx: Context, target: String) {
    if (target.startsWith("http", ignoreCase = true)) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(ctx, "No app can open this link. Install Google Maps and try again.", Toast.LENGTH_SHORT).show()
        }
    } else {
        Share.maps(ctx, target)
    }
}
