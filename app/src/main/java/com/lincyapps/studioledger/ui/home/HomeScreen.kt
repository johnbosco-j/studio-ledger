package com.lincyapps.studioledger.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WbSunny
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.HeroCard
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.SwipeAction
import com.lincyapps.studioledger.ui.components.SwipeRow
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.components.reducedMotion
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg
import com.lincyapps.studioledger.ui.theme.isNight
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
    val spentMonth: Long,
    val daysSinceBackup: Long?,     // null = never backed up
    val hasAnyData: Boolean,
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
        spentMonth = d.expenses.filter { YearMonth.from(LocalDate.ofEpochDay(it.date)) == thisMonth }.sumOf { it.amountPaise },
        daysSinceBackup = d.settings.lastBackupAt.takeIf { it > 0 }?.let { (System.currentTimeMillis() - it) / 86_400_000L },
        hasAnyData = d.bills.isNotEmpty() || d.bookings.isNotEmpty() || d.clients.isNotEmpty(),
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
    val backupDue = dash.hasAnyData && data.settings.backupReminderDays > 0 &&
        (dash.daysSinceBackup == null || dash.daysSinceBackup >= data.settings.backupReminderDays)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        LazyColumn(
            modifier = Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = Studio.space.listBottom),
        ) {
            item(key = "head") {
                Header(
                    date = LocalDate.now().format(longDate),
                    title = if (who.isBlank()) greeting() else "${greeting()},\n$who",
                    onProfile = { nav.go(Routes.PROFILE) },
                )
            }
            item(key = "ask") {
                AskBar(
                    Modifier.padding(start = gutter, end = gutter, bottom = Studio.space.lg).staggerIn(0, "ask"),
                    onType = { nav.go(Routes.assistant()) }, onVoice = { nav.go(Routes.assistant(voice = true)) },
                )
            }
            item(key = "hero") {
                CollectHero(dash, Modifier.padding(horizontal = gutter).staggerIn(0, "hero")) { nav.go(Routes.BILLS) }
            }
            item(key = "quick") {
                QuickRow(nav, Modifier.padding(start = gutter, end = gutter, top = Studio.space.xl).staggerIn(1, "quick"))
            }
            if (backupDue) {
                item(key = "backup") {
                    BackupNudge(dash.daysSinceBackup, Modifier.padding(start = gutter, end = gutter, top = Studio.space.lg).staggerIn(2, "backup")) { nav.go(Routes.BACKUP) }
                }
            }

            // Today
            item(key = "today-h") { SectionHeader("Today", if (dash.today.isEmpty()) null else plural(dash.today.size, "booking")) }
            if (dash.today.isEmpty()) {
                item(key = "today-empty") {
                    QuietEmpty(
                        icon = Icons.Outlined.WbSunny, accent = Accents.haldi,
                        text = "Nothing booked today.",
                        action = "Add booking",
                        onAction = { nav.go(Routes.bookingEdit(date = todayEpoch)) },
                    )
                }
            } else {
                dash.today.forEachIndexed { i, t ->
                    item(key = "t-${t.booking.id}-${t.event.id}") {
                        TodayCard(
                            t,
                            modifier = Modifier.padding(horizontal = gutter, vertical = Studio.space.xxs).staggerIn(i + 2, t.event.id),
                            onOpen = { nav.go(Routes.bookingDetail(t.booking.id)) },
                            onBill = {
                                val id = t.invoice?.id ?: repo.invoiceFromBooking(t.booking.id)
                                if (id != null) nav.go(if (t.invoice?.status == BillStatus.ISSUED) Routes.billDetail(id) else Routes.billEdit(billId = id))
                            },
                        )
                    }
                }
            }

            // Dues
            item(key = "dues-h") {
                SectionHeader("Waiting for payment", null, action = if (dash.dues.isNotEmpty()) "See all" else null) { nav.go(Routes.BILLS) }
            }
            if (dash.dues.isEmpty()) {
                item(key = "dues-empty") { QuietEmpty(icon = Icons.Outlined.TaskAlt, accent = Accents.mehendi, text = "Everyone has paid. Nice.") }
            } else {
                dash.dues.forEachIndexed { i, due ->
                    item(key = "d-${due.bill.id}") {
                        val remind = { Share.whatsappText(context, due.client?.phone, WhatsAppText.balanceReminder(repo.data.value, due.bill)) }
                        Box(Modifier.staggerIn(i + 3, due.bill.id)) {
                            SwipeRow(end = SwipeAction("Remind", Icons.AutoMirrored.Outlined.Chat, Accents.mehendi, remind)) {
                                DueRow(due, onOpen = { nav.go(Routes.billDetail(due.bill.id)) }, onRemind = remind)
                            }
                        }
                    }
                }
            }

            // Follow-ups (only when there are some)
            if (dash.followUps.isNotEmpty()) {
                item(key = "fu-h") { SectionHeader("Call back today", plural(dash.followUps.size, "enquiry", "enquiries")) }
                dash.followUps.forEachIndexed { i, e ->
                    item(key = "f-${e.id}") {
                        FollowUpRow(e, todayEpoch, onOpen = { nav.go(Routes.enquiryEdit(e.id)) }, onWa = {
                            Share.whatsappText(context, e.phone, "Hi ${e.name.split(" ").first()}, ")
                        })
                    }
                }
            }

            // This month: money in vs out
            item(key = "month-h") { SectionHeader("This month", null) }
            item(key = "month") {
                Row(Modifier.padding(horizontal = gutter), horizontalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                    FactTile(
                        Modifier.weight(1f), Icons.Outlined.Savings, Accents.mehendi,
                        value = Money.format(dash.collectedMonth - dash.spentMonth),
                        label = "Profit",
                        sub = "${Money.format(dash.collectedMonth)} in, ${Money.format(dash.spentMonth)} spent",
                    ) { nav.go(Routes.EXPENSES) }
                    FactTile(
                        Modifier.weight(1f), Icons.Outlined.EventAvailable, Accents.peacock,
                        value = dash.upcoming.toString(),
                        label = "Bookings ahead",
                        sub = dash.nextUpcoming?.let { "Next on ${Dates.short(it)}" } ?: "Next 30 days",
                    ) { nav.go(Routes.CALENDAR) }
                }
            }
            if (dash.openQuotes > 0) {
                item(key = "quotes") {
                    FactTile(
                        Modifier.padding(start = gutter, end = gutter, top = Studio.space.sm), Icons.Outlined.RequestQuote, Accents.plum,
                        value = dash.openQuotes.toString(),
                        label = "Quotes waiting for a reply",
                        sub = "Worth ${Money.format(dash.openQuotesValue)}",
                    ) { nav.go(Routes.BILLS) }
                }
            }
            item(key = "chart-h") { SectionHeader("Money received", "Last 6 months") }
            item(key = "chart") { RevenueChart(dash.bars, Modifier.padding(horizontal = gutter)) }
        }
    }
}

// ---------------- pieces ----------------

/** Entry to the on-device assistant: type or speak a command instead of tapping through screens. */
@Composable
private fun AskBar(modifier: Modifier, onType: () -> Unit, onVoice: () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = Studio.size.fab).clip(RoundedCornerShape(Studio.radius.pill)).background(Studio.colors.card)
            .pressable(onClickLabel = "Open assistant", onClick = onType).padding(start = Studio.space.md, end = Studio.space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(Studio.space.sm))
        Text(
            "Type or say: bill Priya bridal 20000…", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Box(Modifier.size(Studio.space.touch).clip(CircleShape).background(Gradients.hero).pressable(onClickLabel = "Speak a command", onClick = onVoice), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Mic, contentDescription = "Speak a command", tint = Gradients.onHero)
        }
    }
}

@Composable
private fun Header(date: String, title: String, onProfile: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = Studio.space.gutter, end = Studio.space.xxs, top = Studio.space.md, bottom = Studio.space.lg),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f).padding(top = Studio.space.xxs)) {
            Text(date, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(Studio.space.xxs))
            Text(title, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.semantics { heading() })
        }
        IconButton(onClick = onProfile) { Icon(Icons.Outlined.Storefront, contentDescription = "Business profile") }
    }
}

/** The one hero: money still to collect, on the wedding-night gradient. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectHero(d: Dashboard, modifier: Modifier, onOpen: () -> Unit) {
    val clear = d.toCollect == 0L
    HeroCard(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = if (clear) "Nothing to collect. Received this month ${Money.format(d.collectedMonth)}."
            else "To collect ${Money.format(d.toCollect)} from ${plural(d.dueClients, "client")}. Received this month ${Money.format(d.collectedMonth)}."
        },
        onClick = onOpen, onClickLabel = "Open bills",
    ) {
        Column(Modifier.padding(Studio.space.xl)) {
            Text(if (clear) "All collected" else "To collect", style = MaterialTheme.typography.titleMedium, color = Gradients.onHeroSoft)
            Spacer(Modifier.height(Studio.space.xs))
            BasicText(
                Money.format(d.toCollect),
                style = Studio.type.figureHero.copy(color = Gradients.onHero),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = Studio.type.figureM.fontSize, maxFontSize = Studio.type.figureHero.fontSize),
            )
            Spacer(Modifier.height(Studio.space.xxs))
            Text(
                when {
                    clear -> "No one owes you money right now."
                    d.overdueCount > 0 -> "From ${plural(d.dueClients, "client")} · ${d.overdueCount} past due"
                    else -> "From ${plural(d.dueClients, "client")}"
                },
                style = MaterialTheme.typography.bodyMedium, color = Gradients.onHeroSoft,
            )
            Spacer(Modifier.height(Studio.space.lg))
            Box(Modifier.fillMaxWidth().height(Studio.size.hairline).background(Gradients.onHero.copy(alpha = 0.22f)))
            Spacer(Modifier.height(Studio.space.md))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xxl), verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                MiniFigure("Received this month", d.collectedMonth)
                MiniFigure("Billed this month", d.billedMonth)
            }
        }
    }
}

@Composable
private fun MiniFigure(label: String, paise: Long) {
    Column {
        Text(Money.format(paise), style = Studio.type.figureM, color = Gradients.onHero, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Gradients.onHeroSoft)
    }
}

@Composable
private fun QuickRow(nav: NavHostController, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
        QuickTile("Quote", Icons.Outlined.RequestQuote, Accents.plum, Modifier.weight(1f)) { nav.go(Routes.billEdit(type = BillType.QUOTATION)) }
        QuickTile("Booking", Icons.Outlined.EventAvailable, Accents.peacock, Modifier.weight(1f)) { nav.go(Routes.bookingEdit()) }
        QuickTile("Enquiry", Icons.Outlined.PersonSearch, Accents.haldi, Modifier.weight(1f)) { nav.go(Routes.enquiryEdit()) }
        QuickTile("Expense", Icons.Outlined.ShoppingBag, Accents.clay, Modifier.weight(1f)) { nav.go(Routes.expenseEdit()) }
    }
}

@Composable
private fun QuickTile(label: String, icon: ImageVector, accent: Accent, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(Studio.radius.card))
            .background(Studio.colors.card)
            .pressable(onClickLabel = "New ${label.lowercase()}", onClick = onClick)
            .heightIn(min = Studio.space.touch)
            .padding(vertical = Studio.space.sm, horizontal = Studio.space.xxs)
            .semantics(mergeDescendants = true) { contentDescription = "New ${label.lowercase()}" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AccentTile(icon, accent)
        Spacer(Modifier.height(Studio.space.xs))
        BasicText(label, style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center), maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = MaterialTheme.typography.labelSmall.fontSize, maxFontSize = MaterialTheme.typography.labelLarge.fontSize))
    }
}

@Composable
private fun BackupNudge(days: Long?, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Accents.haldi.bg())
            .pressable(onClickLabel = "Back up now", onClick = onClick).padding(Studio.space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.CloudOff, null, tint = Accents.haldi.fg())
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            Text(if (days == null) "You haven't made a backup yet" else "Last backup ${plural(days.toInt(), "day")} ago", style = MaterialTheme.typography.titleSmall)
            Text("Your data lives only on this phone. Save a copy.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("Back up", style = MaterialTheme.typography.labelLarge, color = Accents.haldi.fg())
    }
}

@Composable
private fun SectionHeader(title: String, meta: String?, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = Studio.space.gutter, end = Studio.space.xs, top = Studio.space.xl, bottom = Studio.space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        if (meta != null) {
            Spacer(Modifier.width(Studio.space.xs))
            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        }
        Spacer(Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction) { Text(action) } else Spacer(Modifier.height(Studio.space.touch))
    }
}

@Composable
private fun QuietEmpty(icon: ImageVector, accent: Accent, text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = Studio.space.gutter, end = Studio.space.xs), verticalAlignment = Alignment.CenterVertically) {
        AccentTile(icon, accent)
        Spacer(Modifier.width(Studio.space.sm))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
private fun TodayCard(t: TodayItem, modifier: Modifier, onOpen: () -> Unit, onBill: () -> Unit) {
    val time = Dates.time(t.event.startMin)
    val name = t.client?.name ?: "Client"
    val accent = Accents.occasion(t.event.occasion)
    val sub = listOf(t.event.occasion, t.event.venue).filter { it.isNotBlank() }.joinToString(" · ")
    Row(
        modifier.fillMaxWidth().heightIn(min = Studio.size.rowMin)
            .clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card)
            .pressable(onClickLabel = "Open booking", onClick = onOpen)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(Studio.size.timeColumn + Studio.space.md).fillMaxHeight().background(accent.bg()), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = Studio.space.sm)) {
                Text(time.substringBefore(" ").ifBlank { "All" }, style = Studio.type.figureM, color = accent.fg())
                Text(time.substringAfter(" ", "").ifBlank { "day" }, style = MaterialTheme.typography.labelSmall, color = accent.fg())
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = Studio.space.sm, vertical = Studio.space.sm)) {
            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (t.booking.status != BookingStatus.CONFIRMED) StatusPill(t.booking.status.label, bookingStatusColor(t.booking.status), Modifier.padding(top = Studio.space.xxs))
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
        d.overdueDays > 0 -> "${d.bill.number ?: "Draft"} · overdue by ${plural(d.overdueDays.toInt(), "day")}"
        else -> "${d.bill.number ?: "Draft"} · billed ${Dates.short(d.bill.issueDate)}"
    }
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).heightIn(min = Studio.size.rowMin)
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
    ).joinToString(" · ").ifBlank { "Call back today" }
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
private fun FactTile(modifier: Modifier, icon: ImageVector, accent: Accent, value: String, label: String, sub: String?, onClick: () -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card)
            .pressable(onClickLabel = "Open", onClick = onClick).padding(Studio.space.md)
            .semantics(mergeDescendants = true) {},
    ) {
        AccentTile(icon, accent, size = Studio.size.chip)
        Spacer(Modifier.height(Studio.space.sm))
        BasicText(value, style = Studio.type.figureL.copy(color = Studio.colors.figure), maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = Studio.type.moneyS.fontSize, maxFontSize = Studio.type.figureL.fontSize))
        Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

/** Bars grow in once; this month uses the hero gradient, past months a soft tint. */
@Composable
private fun RevenueChart(bars: List<MonthBar>, modifier: Modifier) {
    val past = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    val nowBrush = if (isNight()) Gradients.heroNight else Gradients.hero
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = labelColor)
    val nowLabel = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
    val valueStyle = Studio.type.moneyXS.copy(color = MaterialTheme.colorScheme.onSurface)
    val maxV = (bars.maxOfOrNull { it.paise } ?: 0L).coerceAtLeast(1L)
    val reduce = reducedMotion()
    val anim = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(bars) { if (!reduce) { anim.snapTo(0f); anim.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) } }
    val monthFmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    val desc = bars.joinToString(", ") { "${it.month.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH))} ${Money.format(it.paise)}" }

    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card).padding(Studio.space.md)) {
        Canvas(Modifier.fillMaxWidth().height(Studio.size.chart).semantics { contentDescription = "Money received by month: $desc" }) {
            val n = bars.size.coerceAtLeast(1)
            val labelH = 20f * density
            val topPad = 18f * density
            val chartH = size.height - labelH - topPad
            val slot = size.width / n
            val barW = (slot * 0.56f).coerceAtMost(34f * density)
            val radius = CornerRadius(10f * density, 10f * density)
            bars.forEachIndexed { i, b ->
                val isNow = i == bars.lastIndex
                val x = slot * i + (slot - barW) / 2
                val h = (b.paise.toFloat() / maxV) * chartH * anim.value
                val hh = if (b.paise > 0) h.coerceAtLeast(4f * density) else 3f * density
                val top = Offset(x, topPad + chartH - hh)
                if (isNow) drawRoundRect(nowBrush, topLeft = top, size = Size(barW, hh), cornerRadius = radius)
                else drawRoundRect(past, topLeft = top, size = Size(barW, hh), cornerRadius = radius)
                val label = measurer.measure(b.month.format(monthFmt), if (isNow) nowLabel else labelStyle)
                drawText(label, topLeft = Offset(slot * i + (slot - label.size.width) / 2, size.height - label.size.height))
                if (b.paise > 0 && (isNow || b.paise == maxV)) {
                    val v = measurer.measure(compactRupees(b.paise), valueStyle)
                    val y = (topPad + chartH - hh - v.size.height - 2f * density).coerceAtLeast(0f)
                    drawText(v, topLeft = Offset((slot * i + (slot - v.size.width) / 2).coerceIn(0f, size.width - v.size.width), y))
                }
            }
        }
    }
}
