package com.lincyapps.studioledger.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.AppData
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Booking
import com.lincyapps.studioledger.data.BookingEvent
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.Enquiry
import com.lincyapps.studioledger.data.EnquiryStatus
import com.lincyapps.studioledger.data.PayKind
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.share.WhatsAppText
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.MoneyText
import com.lincyapps.studioledger.ui.components.SectionCard
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.TabTopBar
import com.lincyapps.studioledger.ui.components.bookingStatusColor
import com.lincyapps.studioledger.ui.components.enquiryStatusColor
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Danger
import com.lincyapps.studioledger.ui.theme.Gold
import com.lincyapps.studioledger.ui.theme.Info
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import com.lincyapps.studioledger.ui.theme.Success
import com.lincyapps.studioledger.ui.theme.Warning
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------- derived dashboard model ----------------

private data class TodayItem(val booking: Booking, val event: BookingEvent, val client: Client?)
private data class DueItem(val bill: Bill, val client: Client?, val balance: Long)
private data class MonthBar(val month: YearMonth, val paise: Long)

private data class Dashboard(
    val collectedMonth: Long,
    val collectedCount: Int,
    val pendingDues: Long,
    val pendingCount: Int,
    val upcoming: Int,
    val nextUpcoming: Long?,
    val openQuotes: Int,
    val openQuotesValue: Long,
    val today: List<TodayItem>,
    val bars: List<MonthBar>,
    val dues: List<DueItem>,
    val followUps: List<Enquiry>,
)

private fun buildDashboard(d: AppData, todayEpoch: Long): Dashboard {
    val today = LocalDate.ofEpochDay(todayEpoch)
    val thisMonth = YearMonth.from(today)
    val clients = d.clients.associateBy { it.id }
    val liveBills = d.bills.filter { it.status != BillStatus.VOID }

    // payments (excluding trial credits) bucketed by month
    val byMonth = HashMap<YearMonth, Long>()
    var monthCount = 0
    liveBills.forEach { b ->
        b.payments.forEach { p ->
            if (p.kind != PayKind.TRIAL_CREDIT) {
                val ym = YearMonth.from(LocalDate.ofEpochDay(p.date))
                byMonth[ym] = (byMonth[ym] ?: 0L) + p.amountPaise
                if (ym == thisMonth) monthCount++
            }
        }
    }
    val bars = (5 downTo 0).map { i -> val ym = thisMonth.minusMonths(i.toLong()); MonthBar(ym, byMonth[ym] ?: 0L) }

    val issuedInvoices = liveBills.filter { it.type == BillType.INVOICE && it.status == BillStatus.ISSUED }
    val dues = issuedInvoices.mapNotNull { b ->
        val bal = BillCalculator.compute(b, d.profile.stateCode).balance
        if (bal > 0) DueItem(b, clients[b.clientId], bal) else null
    }

    val live = d.bookings.filter { it.status != BookingStatus.CANCELLED }
    val horizon = todayEpoch + 30
    val upcomingBookings = live.filter { bk -> bk.events.any { it.date in todayEpoch..horizon } }
    val nextUpcoming = live.flatMap { it.events }.map { it.date }.filter { it > todayEpoch }.minOrNull()

    val todayItems = live.flatMap { bk -> bk.events.filter { it.date == todayEpoch }.map { TodayItem(bk, it, clients[bk.clientId]) } }
        .sortedWith(compareBy({ it.event.startMin ?: Int.MAX_VALUE }, { it.client?.name.orEmpty() }))

    val openQuotes = liveBills.filter { it.type == BillType.QUOTATION && it.status == BillStatus.ISSUED }

    val followUps = d.enquiries.filter {
        (it.status == EnquiryStatus.NEW || it.status == EnquiryStatus.FOLLOW_UP) && it.followUpDate != null && it.followUpDate <= todayEpoch
    }.sortedBy { it.followUpDate }

    return Dashboard(
        collectedMonth = byMonth[thisMonth] ?: 0L,
        collectedCount = monthCount,
        pendingDues = dues.sumOf { it.balance },
        pendingCount = dues.size,
        upcoming = upcomingBookings.size,
        nextUpcoming = nextUpcoming,
        openQuotes = openQuotes.size,
        openQuotesValue = openQuotes.sumOf { BillCalculator.compute(it, d.profile.stateCode).grandTotal },
        today = todayItems,
        bars = bars,
        dues = dues.sortedByDescending { it.balance }.take(5),
        followUps = followUps,
    )
}

private fun greeting(): String {
    val h = LocalTime.now().hour
    return when {
        h < 5 -> "Good evening"
        h < 12 -> "Good morning"
        h < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

private val longDate = DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy", Locale.ENGLISH)

// ---------------- screen ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val todayEpoch = Dates.today()
    val dash = remember(data, todayEpoch) { buildDashboard(data, todayEpoch) }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val p = data.profile
    val who = p.ownerName.trim().split(" ").firstOrNull().orEmpty().ifBlank { p.name.trim() }
    val title = if (who.isBlank()) greeting() else "${greeting()}, $who"

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TabTopBar(title, scroll) {
                IconButton(onClick = { nav.go(Routes.PROFILE) }) { Icon(Icons.Outlined.Storefront, "Business profile") }
            }
        },
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 4.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "hdr") { HeaderLine(LocalDate.now().format(longDate), p.name) }
            item(key = "quick") { QuickActions(nav) }
            item(key = "stats") { StatsGrid(dash, nav) }
            item(key = "today") { TodaySection(dash.today, nav, onCall = { Share.call(context, it) }, onWa = { ph -> Share.whatsappText(context, ph, "") }) }
            item(key = "chart") {
                SectionCard(title = "Collections · last 6 months") {
                    RevenueChart(dash.bars)
                }
            }
            item(key = "dues") {
                SectionCard(
                    title = "Dues to collect",
                    action = if (dash.pendingCount > 0) ({ Text("See all", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { nav.go(Routes.BILLS) }.padding(6.dp)) }) else null,
                ) {
                    if (dash.dues.isEmpty()) {
                        FriendlyEmpty(Icons.Outlined.TaskAlt, "All clear — no pending dues.", Success)
                    } else {
                        dash.dues.forEachIndexed { i, due ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            DueRow(
                                due,
                                onClick = { nav.go(Routes.billDetail(due.bill.id)) },
                                onRemind = { Share.whatsappText(context, due.client?.phone, WhatsAppText.balanceReminder(repo.data.value, due.bill)) },
                            )
                        }
                    }
                }
            }
            item(key = "follow") {
                SectionCard(title = "Follow-ups today") {
                    if (dash.followUps.isEmpty()) {
                        FriendlyEmpty(Icons.Outlined.PersonSearch, "No enquiries need a follow-up today.", Info)
                    } else {
                        dash.followUps.forEachIndexed { i, e ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            FollowUpRow(e, todayEpoch, onClick = { nav.go(Routes.enquiryEdit(e.id)) },
                                onCall = { Share.call(context, e.phone) },
                                onWa = { Share.whatsappText(context, e.phone, "Hi ${e.name.split(" ").first()}, ") })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderLine(date: String, business: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
        Icon(Icons.Outlined.WbSunny, null, tint = Gold, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(date, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (business.isNotBlank()) Text(business, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun QuickActions(nav: NavHostController) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QuickChip("Quick bill", Icons.AutoMirrored.Outlined.ReceiptLong) { nav.go(Routes.billEdit(type = BillType.INVOICE)) }
        QuickChip("Quotation", Icons.Outlined.RequestQuote) { nav.go(Routes.billEdit(type = BillType.QUOTATION)) }
        QuickChip("Booking", Icons.Outlined.EventAvailable) { nav.go(Routes.bookingEdit()) }
        QuickChip("Enquiry", Icons.Outlined.PersonSearch) { nav.go(Routes.enquiryEdit()) }
    }
}

@Composable
private fun QuickChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick, label = { Text(label) },
        leadingIcon = { Icon(icon, null, modifier = Modifier.size(AssistChipDefaults.IconSize), tint = MaterialTheme.colorScheme.primary) },
        shape = RoundedCornerShape(50),
        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    )
}

@Composable
private fun StatsGrid(d: Dashboard, nav: NavHostController) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                Modifier.weight(1f), "Collected this month", Money.format(d.collectedMonth),
                if (d.collectedCount == 0) "No payments yet" else "${d.collectedCount} payment${if (d.collectedCount == 1) "" else "s"}",
                Icons.Outlined.AccountBalanceWallet, Success, highlight = true,
            ) { nav.go(Routes.BILLS) }
            StatCard(
                Modifier.weight(1f), "Pending dues", Money.format(d.pendingDues),
                if (d.pendingCount == 0) "Nothing pending" else "${d.pendingCount} invoice${if (d.pendingCount == 1) "" else "s"}",
                Icons.Outlined.HourglassTop, if (d.pendingDues > 0) Warning else Success,
            ) { nav.go(Routes.BILLS) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                Modifier.weight(1f), "Upcoming bookings", d.upcoming.toString(),
                d.nextUpcoming?.let { "Next: ${Dates.short(it)}" } ?: "Next 30 days",
                Icons.AutoMirrored.Outlined.EventNote, MaterialTheme.colorScheme.primary,
            ) { nav.go(Routes.CALENDAR) }
            StatCard(
                Modifier.weight(1f), "Open quotations", d.openQuotes.toString(),
                if (d.openQuotes == 0) "None awaiting reply" else "Worth ${Money.format(d.openQuotesValue)}",
                Icons.Outlined.RequestQuote, Info,
            ) { nav.go(Routes.BILLS) }
        }
    }
}

@Composable
private fun StatCard(modifier: Modifier, label: String, value: String, sub: String, icon: ImageVector, tint: Color, highlight: Boolean = false, onClick: () -> Unit) {
    val container = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLowest
    Surface(
        onClick = onClick, modifier = modifier.height(128.dp), shape = MaterialTheme.shapes.medium, color = container,
        border = if (highlight) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(value, style = MaterialTheme.typography.titleLarge.merge(MoneyStyle), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TodaySection(items: List<TodayItem>, nav: NavHostController, onCall: (String) -> Unit, onWa: (String) -> Unit) {
    SectionCard(title = "Today's schedule", action = { Text("${items.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }) {
        if (items.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                FriendlyEmpty(Icons.Outlined.WbSunny, "No appointments today — a good day to follow up on leads.", Gold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Add a booking", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { nav.go(Routes.bookingEdit(date = Dates.today())) }.padding(8.dp),
                )
            }
        } else {
            items.forEachIndexed { i, it ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                TodayRow(it, onClick = { nav.go(Routes.bookingDetail(it.booking.id)) }, onCall = onCall, onWa = onWa)
            }
        }
    }
}

@Composable
private fun TodayRow(t: TodayItem, onClick: () -> Unit, onCall: (String) -> Unit, onWa: (String) -> Unit) {
    val phone = t.client?.phone.orEmpty()
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val time = Dates.time(t.event.startMin)
            Text(time.substringBefore(" ").ifBlank { "All" }, style = MaterialTheme.typography.titleMedium.merge(MoneyStyle), color = MaterialTheme.colorScheme.primary)
            Text(time.substringAfter(" ", "").ifBlank { "day" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(Modifier.width(3.dp).height(40.dp).clip(RoundedCornerShape(2.dp)).background(bookingStatusColor(t.booking.status)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t.client?.name ?: "Client", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = listOf(t.event.occasion, t.event.venue).filter { it.isNotBlank() }.joinToString(" · ")
            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (phone.isNotBlank()) {
            IconButton(onClick = { onCall(phone) }) { Icon(Icons.Outlined.Call, "Call", tint = MaterialTheme.colorScheme.primary) }
            IconButton(onClick = { onWa(phone) }) { Icon(Icons.AutoMirrored.Outlined.Chat, "WhatsApp", tint = Success) }
        }
    }
}

@Composable
private fun DueRow(d: DueItem, onClick: () -> Unit, onRemind: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(d.client?.name ?: "?", size = 38)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(d.client?.name ?: "Unknown client", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = listOfNotNull(d.bill.number, d.bill.title.ifBlank { null }, Dates.short(d.bill.issueDate)).joinToString(" · ")
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        MoneyText(d.balance, style = MaterialTheme.typography.titleSmall, color = Danger)
        IconButton(onClick = onRemind) { Icon(Icons.AutoMirrored.Outlined.Chat, "Send WhatsApp reminder", tint = Success) }
    }
}

@Composable
private fun FollowUpRow(e: Enquiry, today: Long, onClick: () -> Unit, onCall: () -> Unit, onWa: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(e.name, size = 38)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(e.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(8.dp))
                StatusPill(e.status.label, enquiryStatusColor(e.status))
            }
            val overdue = (e.followUpDate ?: today) < today
            val sub = listOfNotNull(e.occasion.ifBlank { null }, e.desiredDate?.let { "for ${Dates.short(it)}" }).joinToString(" · ")
            Text(
                if (overdue) "Overdue since ${Dates.short(e.followUpDate!!)}" + (if (sub.isNotBlank()) " · $sub" else "") else sub.ifBlank { "Follow up today" },
                style = MaterialTheme.typography.bodySmall, color = if (overdue) Danger else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (e.phone.isNotBlank()) {
            IconButton(onClick = onCall) { Icon(Icons.Outlined.Call, "Call", tint = MaterialTheme.colorScheme.primary) }
            IconButton(onClick = onWa) { Icon(Icons.AutoMirrored.Outlined.Chat, "WhatsApp", tint = Success) }
        } else Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FriendlyEmpty(icon: ImageVector, text: String, tint: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(tint.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Compact ₹ label for chart axes: ₹950, ₹12.5K, ₹1.2L, ₹1.1Cr. */
private fun compactRupees(paise: Long): String {
    val r = paise / 100.0
    fun t(v: Double) = if (v >= 100 || v == Math.floor(v)) "%.0f".format(Locale.ENGLISH, v) else "%.1f".format(Locale.ENGLISH, v)
    return when {
        r >= 1_00_00_000 -> "₹" + t(r / 1_00_00_000) + "Cr"
        r >= 1_00_000 -> "₹" + t(r / 1_00_000) + "L"
        r >= 1_000 -> "₹" + t(r / 1_000) + "K"
        else -> "₹" + "%.0f".format(Locale.ENGLISH, r)
    }
}

@Composable
private fun RevenueChart(bars: List<MonthBar>) {
    val primary = MaterialTheme.colorScheme.primary
    val faded = primary.copy(alpha = 0.28f)
    val track = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val valueColor = MaterialTheme.colorScheme.onSurface
    val measurer = rememberTextMeasurer()
    val maxV = (bars.maxOfOrNull { it.paise } ?: 0L).coerceAtLeast(1L)
    val anim = remember { Animatable(0f) }
    LaunchedEffect(bars) { anim.snapTo(0f); anim.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    val monthFmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    val total = bars.sumOf { it.paise }
    val current = bars.lastOrNull()

    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            MoneyText(current?.paise ?: 0L, style = MaterialTheme.typography.headlineSmall, color = primary)
            Spacer(Modifier.width(8.dp))
            Text("this month", style = MaterialTheme.typography.bodySmall, color = labelColor, modifier = Modifier.padding(bottom = 4.dp))
        }
        Text("6-month total ${Money.format(total)}", style = MaterialTheme.typography.bodySmall, color = labelColor)
        Spacer(Modifier.height(12.dp))
        val labelStyle = TextStyle(fontSize = 11.sp, color = labelColor)
        val valueStyle = TextStyle(fontSize = 11.sp, color = valueColor, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
        Canvas(Modifier.fillMaxWidth().height(170.dp)) {
            val n = bars.size.coerceAtLeast(1)
            val labelH = 22.dp.toPx()
            val topPad = 20.dp.toPx()
            val chartH = size.height - labelH - topPad
            val slot = size.width / n
            val barW = (slot * 0.52f).coerceAtMost(36.dp.toPx())
            val radius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            bars.forEachIndexed { i, b ->
                val isCurrent = i == bars.lastIndex
                val x = slot * i + (slot - barW) / 2
                // background track
                drawRoundRect(track.copy(alpha = 0.6f), topLeft = Offset(x, topPad), size = Size(barW, chartH), cornerRadius = radius)
                val h = (b.paise.toFloat() / maxV) * chartH * anim.value
                if (b.paise > 0) {
                    val hh = h.coerceAtLeast(4.dp.toPx())
                    drawRoundRect(if (isCurrent) primary else faded, topLeft = Offset(x, topPad + chartH - hh), size = Size(barW, hh), cornerRadius = radius)
                }
                val label = measurer.measure(b.month.format(monthFmt), if (isCurrent) labelStyle.copy(color = primary, fontWeight = FontWeight.SemiBold) else labelStyle)
                drawText(label, topLeft = Offset(slot * i + (slot - label.size.width) / 2, size.height - label.size.height))
                if (b.paise > 0 && (isCurrent || b.paise == maxV)) {
                    val v = measurer.measure(compactRupees(b.paise), valueStyle)
                    val y = (topPad + chartH - h - v.size.height - 2.dp.toPx()).coerceAtLeast(0f)
                    drawText(v, topLeft = Offset((slot * i + (slot - v.size.width) / 2).coerceIn(0f, size.width - v.size.width), y))
                }
            }
        }
    }
}
