package com.lincyapps.studioledger.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.lincyapps.studioledger.ui.components.bookingStatusColor
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Studio
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------- derived model ----------------

private data class TodayItem(val booking: Booking, val event: BookingEvent, val client: Client?, val invoice: Bill?)
private data class DueItem(val bill: Bill, val client: Client?, val balance: Long, val overdueDays: Long)
private data class MonthBar(val month: YearMonth, val paise: Long)

private data class Dashboard(
    val toCollect: Long,
    val dueClients: Int,
    val overdueCount: Int,
    val collectedMonth: Long,
    val billedMonth: Long,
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
    val live = d.bills.filter { it.status != BillStatus.VOID }
    val totals = live.associate { it.id to BillCalculator.compute(it, d.profile.stateCode) }

    val byMonth = HashMap<YearMonth, Long>()
    live.forEach { b ->
        b.payments.forEach { p ->
            if (p.kind != PayKind.TRIAL_CREDIT) {
                val ym = YearMonth.from(LocalDate.ofEpochDay(p.date))
                byMonth[ym] = (byMonth[ym] ?: 0L) + p.amountPaise
            }
        }
    }
    val bars = (5 downTo 0).map { i -> val ym = thisMonth.minusMonths(i.toLong()); MonthBar(ym, byMonth[ym] ?: 0L) }

    val issuedInvoices = live.filter { it.type == BillType.INVOICE && it.status == BillStatus.ISSUED }
    val billedMonth = issuedInvoices.filter { YearMonth.from(LocalDate.ofEpochDay(it.issueDate)) == thisMonth }.sumOf { totals.getValue(it.id).grandTotal }
    val dues = issuedInvoices.mapNotNull { b ->
        val bal = totals.getValue(b.id).balance
        if (bal > 0) DueItem(b, clients[b.clientId], bal, b.dueDate?.let { (todayEpoch - it).coerceAtLeast(0) } ?: 0) else null
    }

    val bookings = d.bookings.filter { it.status != BookingStatus.CANCELLED }
    val invoiceByBooking = issuedInvoices.plus(live.filter { it.type == BillType.INVOICE && it.status == BillStatus.DRAFT })
        .filter { it.bookingId != null }.associateBy { it.bookingId }
    val todayItems = bookings.flatMap { bk -> bk.events.filter { it.date == todayEpoch }.map { TodayItem(bk, it, clients[bk.clientId], invoiceByBooking[bk.id]) } }
        .sortedWith(compareBy({ it.event.startMin ?: Int.MAX_VALUE }, { it.client?.name.orEmpty() }))
    val upcoming = bookings.count { bk -> bk.events.any { it.date in (todayEpoch + 1)..(todayEpoch + 30) } }
    val nextUpcoming = bookings.flatMap { it.events }.map { it.date }.filter { it > todayEpoch }.minOrNull()
    val openQuotes = live.filter { it.type == BillType.QUOTATION && it.status == BillStatus.ISSUED }

    return Dashboard(
        toCollect = dues.sumOf { it.balance },
        dueClients = dues.map { it.bill.clientId }.distinct().size,
        overdueCount = dues.count { it.overdueDays > 0 },
        collectedMonth = byMonth[thisMonth] ?: 0L,
        billedMonth = billedMonth,
        upcoming = upcoming,
        nextUpcoming = nextUpcoming,
        openQuotes = openQuotes.size,
        openQuotesValue = openQuotes.sumOf { totals.getValue(it.id).grandTotal },
        today = todayItems,
        bars = bars,
        dues = dues.sortedWith(compareByDescending<DueItem> { it.overdueDays }.thenByDescending { it.balance }).take(5),
        followUps = d.enquiries.filter {
            (it.status == EnquiryStatus.NEW || it.status == EnquiryStatus.FOLLOW_UP) && it.followUpDate != null && it.followUpDate <= todayEpoch
        }.sortedBy { it.followUpDate },
    )
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

private val longDate = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)
private fun plural(n: Int, one: String, many: String = one + "s") = "$n " + if (n == 1) one else many

// ---------------- screen ----------------

@Composable
fun HomeScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val todayEpoch = Dates.today()
    val dash = remember(data, todayEpoch) { buildDashboard(data, todayEpoch) }
    val who = data.profile.ownerName.trim().split(" ").firstOrNull().orEmpty()
    val gutter = Studio.space.gutter

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        LazyColumn(
            modifier = Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = Studio.space.listBottom),
        ) {
            item(key = "head") {
                Header(
                    date = LocalDate.now().format(longDate),
                    title = if (who.isBlank()) greeting() else "${greeting()}, $who",
                    onProfile = { nav.go(Routes.PROFILE) },
                )
            }
            item(key = "hero") {
                CollectHero(dash, Modifier.padding(horizontal = gutter)) { nav.go(Routes.BILLS) }
            }
            item(key = "quick") {
                QuickRow(nav, Modifier.padding(start = gutter, end = gutter, top = Studio.space.lg))
            }

            // Today
            item(key = "today-h") { SectionHeader("Today", if (dash.today.isEmpty()) null else plural(dash.today.size, "booking")) }
            if (dash.today.isEmpty()) {
                item(key = "today-empty") {
                    QuietEmpty(
                        text = "Nothing booked today.",
                        action = "Add booking",
                        onAction = { nav.go(Routes.bookingEdit(date = todayEpoch)) },
                    )
                }
            } else {
                dash.today.forEachIndexed { i, t ->
                    item(key = "t-${t.booking.id}-${t.event.id}") {
                        if (i > 0) Hairline()
                        TodayRow(
                            t,
                            onOpen = { nav.go(Routes.bookingDetail(t.booking.id)) },
                            onBill = {
                                val id = t.invoice?.id ?: repo.invoiceFromBooking(t.booking.id)
                                if (id != null) nav.go(if (t.invoice?.status == BillStatus.ISSUED) Routes.billDetail(id) else Routes.billEdit(billId = id))
                            },
                            onWa = { Share.whatsappText(context, t.client?.phone, "") },
                        )
                    }
                }
            }

            // Dues
            item(key = "dues-h") {
                SectionHeader("Waiting for payment", null, action = if (dash.dues.isNotEmpty()) "See all" else null) { nav.go(Routes.BILLS) }
            }
            if (dash.dues.isEmpty()) {
                item(key = "dues-empty") { QuietEmpty(text = "Everyone has paid. Nice.") }
            } else {
                dash.dues.forEachIndexed { i, due ->
                    item(key = "d-${due.bill.id}") {
                        if (i > 0) Hairline(inset = Studio.space.gutter + Studio.size.avatar + Studio.space.sm)
                        DueRow(
                            due,
                            onOpen = { nav.go(Routes.billDetail(due.bill.id)) },
                            onRemind = { Share.whatsappText(context, due.client?.phone, WhatsAppText.balanceReminder(repo.data.value, due.bill)) },
                        )
                    }
                }
            }

            // Follow-ups (only when there are some)
            if (dash.followUps.isNotEmpty()) {
                item(key = "fu-h") { SectionHeader("Call back today", plural(dash.followUps.size, "enquiry", "enquiries")) }
                dash.followUps.forEachIndexed { i, e ->
                    item(key = "f-${e.id}") {
                        if (i > 0) Hairline(inset = Studio.space.gutter + Studio.size.avatar + Studio.space.sm)
                        FollowUpRow(e, todayEpoch, onOpen = { nav.go(Routes.enquiryEdit(e.id)) }, onWa = {
                            Share.whatsappText(context, e.phone, "Hi ${e.name.split(" ").first()}, ")
                        })
                    }
                }
            }

            // Ahead + chart
            item(key = "ahead-h") { SectionHeader("Coming up", null) }
            item(key = "ahead") {
                Row(Modifier.padding(horizontal = gutter), horizontalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                    FactTile(
                        Modifier.weight(1f),
                        value = dash.upcoming.toString(),
                        label = "Bookings in the next 30 days",
                        sub = dash.nextUpcoming?.let { "Next on ${Dates.short(it)}" },
                    ) { nav.go(Routes.CALENDAR) }
                    FactTile(
                        Modifier.weight(1f),
                        value = dash.openQuotes.toString(),
                        label = "Quotes waiting for a reply",
                        sub = if (dash.openQuotes > 0) "Worth ${Money.format(dash.openQuotesValue)}" else null,
                    ) { nav.go(Routes.BILLS) }
                }
            }
            item(key = "chart-h") { SectionHeader("Money received", "Last 6 months") }
            item(key = "chart") { RevenueChart(dash.bars, Modifier.padding(horizontal = gutter)) }
        }
    }
}


// ---------------- pieces ----------------

@Composable
private fun Header(date: String, title: String, onProfile: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = Studio.space.gutter, end = Studio.space.xxs, top = Studio.space.md, bottom = Studio.space.lg),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f).padding(top = Studio.space.xxs)) {
            Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(Studio.space.xxs))
            Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.semantics { heading() })
        }
        IconButton(onClick = onProfile) { Icon(Icons.Outlined.Storefront, contentDescription = "Business profile") }
    }
}

/** The one hero figure: money still to collect. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectHero(d: Dashboard, modifier: Modifier, onOpen: () -> Unit) {
    val c = Studio.colors
    val clear = d.toCollect == 0L
    Surface(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            contentDescription = if (clear) "Nothing to collect. Received this month ${Money.format(d.collectedMonth)}."
            else "To collect ${Money.format(d.toCollect)} from ${plural(d.dueClients, "client")}. Received this month ${Money.format(d.collectedMonth)}."
        },
        shape = RoundedCornerShape(Studio.radius.card),
        color = c.card,
        border = androidx.compose.foundation.BorderStroke(Studio.size.hairline, c.rule),
    ) {
        Column(Modifier.padding(Studio.space.lg)) {
            Text("To collect", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(Studio.space.xxs))
            androidx.compose.foundation.text.BasicText(
                Money.format(d.toCollect),
                style = Studio.type.figureXL.copy(color = if (clear) c.figure else c.owed),
                maxLines = 1,
                autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = Studio.type.figureM.fontSize, maxFontSize = Studio.type.figureXL.fontSize),
            )
            Text(
                when {
                    clear -> "No one owes you money right now."
                    d.overdueCount > 0 -> "From ${plural(d.dueClients, "client")}, ${d.overdueCount} past due date"
                    else -> "From ${plural(d.dueClients, "client")}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Studio.space.md))
            HorizontalDivider(color = c.rule)
            Spacer(Modifier.height(Studio.space.sm))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xl), verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                MiniFigure("Received this month", d.collectedMonth, c.paid)
                MiniFigure("Billed this month", d.billedMonth, c.figure)
            }
        }
    }
}

@Composable
private fun MiniFigure(label: String, paise: Long, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(Money.format(paise), style = Studio.type.figureM, color = color, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickRow(nav: NavHostController, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
        QuickButton("Quote", Icons.Outlined.RequestQuote, Modifier.weight(1f)) { nav.go(Routes.billEdit(type = BillType.QUOTATION)) }
        QuickButton("Booking", Icons.Outlined.EventAvailable, Modifier.weight(1f)) { nav.go(Routes.bookingEdit()) }
        QuickButton("Enquiry", Icons.Outlined.PersonSearch, Modifier.weight(1f)) { nav.go(Routes.enquiryEdit()) }
    }
}

@Composable
private fun QuickButton(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = Studio.space.touch).semantics { contentDescription = "New $label".lowercase().replaceFirstChar { it.uppercase() } },
        shape = RoundedCornerShape(Studio.radius.card),
        border = androidx.compose.foundation.BorderStroke(Studio.size.hairline, Studio.colors.rule),
        contentPadding = PaddingValues(horizontal = Studio.space.xxs, vertical = Studio.space.sm),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, modifier = Modifier.size(Studio.size.icon), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(Studio.space.xxs))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SectionHeader(title: String, meta: String?, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = Studio.space.gutter, end = Studio.space.xs, top = Studio.space.xl, bottom = Studio.space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        if (meta != null) {
            Spacer(Modifier.width(Studio.space.xs))
            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction) { Text(action) } else Spacer(Modifier.height(Studio.space.touch))
    }
}

@Composable
private fun Hairline(inset: androidx.compose.ui.unit.Dp = Studio.space.gutter) {
    HorizontalDivider(Modifier.padding(start = inset, end = Studio.space.gutter), color = Studio.colors.rule)
}

@Composable
private fun QuietEmpty(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = Studio.space.gutter, end = Studio.space.xs), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
private fun TodayRow(t: TodayItem, onOpen: () -> Unit, onBill: () -> Unit, onWa: () -> Unit) {
    val time = Dates.time(t.event.startMin)
    val name = t.client?.name ?: "Client"
    val sub = listOf(t.event.occasion, t.event.venue).filter { it.isNotBlank() }.joinToString(", ")
    Row(
        Modifier.fillMaxWidth().heightIn(min = Studio.size.rowMin)
            .clickable(role = Role.Button, onClickLabel = "Open booking", onClick = onOpen)
            .padding(start = Studio.space.gutter, end = Studio.space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.widthIn(min = Studio.size.timeColumn)) {
            Text(time.substringBefore(" ").ifBlank { "All" }, style = Studio.type.moneyS, color = MaterialTheme.colorScheme.onSurface)
            Text(time.substringAfter(" ", "").ifBlank { "day" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(Modifier.width(Studio.size.statusBar).height(Studio.size.statusBarHeight).clip(RoundedCornerShape(Studio.radius.pill)).background(bookingStatusColor(t.booking.status)))
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f).padding(vertical = Studio.space.sm)) {
            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        TextButton(onClick = onBill, modifier = Modifier.semantics { contentDescription = "Bill $name" }) {
            Text(if (t.invoice?.status == BillStatus.ISSUED) "View bill" else "Bill")
        }
    }
}

@Composable
private fun DueRow(d: DueItem, onOpen: () -> Unit, onRemind: () -> Unit) {
    val name = d.client?.name ?: "Unknown client"
    val sub = when {
        d.overdueDays > 0 -> "${d.bill.number ?: "Draft"}, overdue by ${plural(d.overdueDays.toInt(), "day")}"
        else -> "${d.bill.number ?: "Draft"}, billed ${Dates.short(d.bill.issueDate)}"
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = Studio.size.rowMin)
            .clickable(role = Role.Button, onClickLabel = "Open bill", onClick = onOpen)
            .padding(start = Studio.space.gutter, end = Studio.space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(name, size = 40)
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f).padding(vertical = Studio.space.sm)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(Studio.space.xs))
                Text(Money.format(d.balance), style = Studio.type.moneyS, color = Studio.colors.owed, maxLines = 1)
            }
            Text(sub, style = MaterialTheme.typography.bodySmall, color = if (d.overdueDays > 0) Studio.colors.owed else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onRemind) { Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = "Remind $name on WhatsApp", tint = Studio.colors.paid) }
    }
}

@Composable
private fun FollowUpRow(e: Enquiry, today: Long, onOpen: () -> Unit, onWa: () -> Unit) {
    val late = (e.followUpDate ?: today) < today
    val sub = listOfNotNull(
        e.occasion.ifBlank { null },
        e.desiredDate?.let { "for ${Dates.short(it)}" },
        if (late) "was due ${Dates.short(e.followUpDate!!)}" else null,
    ).joinToString(", ").ifBlank { "Call back today" }
    Row(
        Modifier.fillMaxWidth().heightIn(min = Studio.size.rowMin)
            .clickable(role = Role.Button, onClickLabel = "Open enquiry", onClick = onOpen)
            .padding(start = Studio.space.gutter, end = Studio.space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(e.name, size = 40)
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f).padding(vertical = Studio.space.sm)) {
            Text(e.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = if (late) Studio.colors.owed else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (e.phone.isNotBlank()) IconButton(onClick = onWa) { Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = "Message ${e.name} on WhatsApp", tint = Studio.colors.paid) }
    }
}

@Composable
private fun FactTile(modifier: Modifier, value: String, label: String, sub: String?, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(Studio.radius.card),
        color = Studio.colors.card,
        border = androidx.compose.foundation.BorderStroke(Studio.size.hairline, Studio.colors.rule),
    ) {
        Column(Modifier.padding(Studio.space.md)) {
            Text(value, style = Studio.type.figureM, color = Studio.colors.figure)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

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

/** Quiet bar chart: past months in rule grey, this month in kajal. No sindoor — nothing here is owed. */
@Composable
private fun RevenueChart(bars: List<MonthBar>, modifier: Modifier) {
    val now = Studio.colors.figure
    val past = Studio.colors.rule
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = labelColor)
    val valueStyle = Studio.type.moneyXS.copy(color = MaterialTheme.colorScheme.onSurface)
    val maxV = (bars.maxOfOrNull { it.paise } ?: 0L).coerceAtLeast(1L)
    val anim = remember { Animatable(0f) }
    LaunchedEffect(bars) { anim.snapTo(0f); anim.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
    val monthFmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    val desc = bars.joinToString(", ") { "${it.month.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH))} ${Money.format(it.paise)}" }

    Canvas(modifier.fillMaxWidth().height(Studio.size.chart).semantics { contentDescription = "Money received by month: $desc" }) {
        val n = bars.size.coerceAtLeast(1)
        val labelH = 20f * density
        val topPad = 18f * density
        val chartH = size.height - labelH - topPad
        val slot = size.width / n
        val barW = (slot * 0.5f).coerceAtMost(32f * density)
        val radius = CornerRadius(6f * density, 6f * density)
        bars.forEachIndexed { i, b ->
            val isNow = i == bars.lastIndex
            val x = slot * i + (slot - barW) / 2
            val h = (b.paise.toFloat() / maxV) * chartH * anim.value
            val hh = if (b.paise > 0) h.coerceAtLeast(3f * density) else 2f * density
            drawRoundRect(if (isNow) now else past, topLeft = Offset(x, topPad + chartH - hh), size = Size(barW, hh), cornerRadius = radius)
            val label = measurer.measure(b.month.format(monthFmt), labelStyle)
            drawText(label, topLeft = Offset(slot * i + (slot - label.size.width) / 2, size.height - label.size.height))
            if (b.paise > 0 && (isNow || b.paise == maxV)) {
                val v = measurer.measure(compactRupees(b.paise), valueStyle)
                val y = (topPad + chartH - hh - v.size.height - 2f * density).coerceAtLeast(0f)
                drawText(v, topLeft = Offset((slot * i + (slot - v.size.width) / 2).coerceIn(0f, size.width - v.size.width), y))
            }
        }
    }
}

