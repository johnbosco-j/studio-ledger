package com.lincyapps.studioledger.ui.bills

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.PayKind
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.BillTotals
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.domain.PayStatus
import com.lincyapps.studioledger.pdf.PdfGenerator
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.share.WhatsAppText
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.HeroCard
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.SwipeAction
import com.lincyapps.studioledger.ui.components.SwipeRow
import com.lincyapps.studioledger.ui.components.TabTopBar
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private enum class InvoiceFilter(val label: String) { ALL("All"), UNPAID("Unpaid"), PARTIAL("Part paid"), PAID("Paid"), DRAFT("Draft"), THIS_MONTH("This month") }
private enum class QuoteFilter(val label: String) { ALL("All"), DRAFT("Draft"), ISSUED("Sent"), CONVERTED("Converted") }

private data class InvoiceSummary(val billed: Long, val collected: Long, val outstanding: Long, val dueCount: Int, val overdueCount: Int)
private data class QuoteSummary(val openValue: Long, val openCount: Int, val expiringSoon: Int, val converted: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillsScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var invFilter by rememberSaveable { mutableStateOf(InvoiceFilter.ALL) }
    var quoteFilter by rememberSaveable { mutableStateOf(QuoteFilter.ALL) }
    var sharing by remember { mutableStateOf(false) }
    val type = if (tab == 0) BillType.INVOICE else BillType.QUOTATION

    val clientsById = remember(data.clients) { data.clients.associateBy { it.id } }
    val totals: Map<String, BillTotals> = remember(data.bills, data.profile.stateCode) {
        data.bills.associate { it.id to BillCalculator.compute(it, data.profile.stateCode) }
    }

    val today = LocalDate.now()
    val todayEpoch = today.toEpochDay()
    val monthStart = today.withDayOfMonth(1).toEpochDay()
    val monthEnd = today.withDayOfMonth(1).plusMonths(1).toEpochDay() - 1
    val inMonth: (Long) -> Boolean = { it in monthStart..monthEnd }

    val invSummary = remember(data.bills, totals, monthStart, todayEpoch) {
        val live = data.bills.filter { it.type == BillType.INVOICE && it.status == BillStatus.ISSUED }
        val billed = live.filter { inMonth(it.issueDate) }.sumOf { totals[it.id]?.grandTotal ?: 0L }
        val collected = data.bills.filter { it.type == BillType.INVOICE && it.status != BillStatus.VOID }
            .flatMap { it.payments }.filter { it.kind != PayKind.TRIAL_CREDIT && inMonth(it.date) }.sumOf { it.amountPaise }
        val dues = live.filter { (totals[it.id]?.balance ?: 0L) > 0 }
        InvoiceSummary(
            billed = billed, collected = collected,
            outstanding = dues.sumOf { totals[it.id]?.balance ?: 0L },
            dueCount = dues.size,
            overdueCount = dues.count { it.dueDate != null && it.dueDate < todayEpoch },
        )
    }
    val quoteSummary = remember(data.bills, totals, todayEpoch) {
        val quotes = data.bills.filter { it.type == BillType.QUOTATION }
        val open = quotes.filter { it.status == BillStatus.ISSUED && (it.dueDate == null || it.dueDate >= todayEpoch) }
        QuoteSummary(
            openValue = open.sumOf { totals[it.id]?.grandTotal ?: 0L },
            openCount = open.size,
            expiringSoon = open.count { it.dueDate != null && it.dueDate - todayEpoch <= 7 },
            converted = quotes.count { it.status == BillStatus.CONVERTED },
        )
    }

    val ofType = remember(data.bills, type) { data.bills.filter { it.type == type } }
    val invCount = remember(data.bills) { data.bills.count { it.type == BillType.INVOICE } }
    val quoteCount = remember(data.bills) { data.bills.count { it.type == BillType.QUOTATION } }

    val q = query.trim()
    val visible = ofType.asSequence()
        .filter { b ->
            if (q.isEmpty()) return@filter true
            val c = clientsById[b.clientId]
            (c?.name?.contains(q, true) == true) ||
                (b.number?.contains(q, true) == true) ||
                b.title.contains(q, true) ||
                (q.any(Char::isDigit) && c?.phone?.filter(Char::isDigit)?.contains(q.filter(Char::isDigit)) == true)
        }
        .filter { b ->
            val t = totals[b.id]
            if (type == BillType.INVOICE) when (invFilter) {
                InvoiceFilter.ALL -> true
                InvoiceFilter.DRAFT -> b.status == BillStatus.DRAFT
                InvoiceFilter.THIS_MONTH -> inMonth(b.issueDate)
                InvoiceFilter.UNPAID -> b.status == BillStatus.ISSUED && t?.payStatus == PayStatus.UNPAID
                InvoiceFilter.PARTIAL -> b.status == BillStatus.ISSUED && t?.payStatus == PayStatus.PARTIAL
                InvoiceFilter.PAID -> b.status == BillStatus.ISSUED && (t?.payStatus == PayStatus.PAID || t?.payStatus == PayStatus.OVERPAID)
            } else when (quoteFilter) {
                QuoteFilter.ALL -> true
                QuoteFilter.DRAFT -> b.status == BillStatus.DRAFT
                QuoteFilter.ISSUED -> b.status == BillStatus.ISSUED
                QuoteFilter.CONVERTED -> b.status == BillStatus.CONVERTED
            }
        }
        .sortedWith(compareByDescending<Bill> { it.issueDate }.thenByDescending { maxOf(it.createdAt, it.updatedAt) })
        .toList()

    val filtersActive = q.isNotEmpty() || (if (type == BillType.INVOICE) invFilter != InvoiceFilter.ALL else quoteFilter != QuoteFilter.ALL)

    fun sharePdf(b: Bill) {
        if (sharing) return
        scope.launch {
            sharing = true
            val snapshot = repo.data.value
            val f = withContext(Dispatchers.IO) { runCatching { PdfGenerator.bill(context, snapshot, b) }.getOrNull() }
            sharing = false
            if (f != null) {
                val t = totals[b.id]
                Share.sharePdf(context, f, caption = "Invoice ${b.number.orEmpty()} · ${Money.format(t?.grandTotal ?: 0L)}")
            } else Toast.makeText(context, "Couldn't make the PDF. Try again.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TabTopBar("Bills", scroll, actions = {
                if (sharing) CircularProgressIndicator(
                    Modifier.size(Studio.size.iconSmall).semantics { contentDescription = "Making the PDF" },
                    strokeWidth = Studio.size.statusBar,
                )
                IconButton(onClick = { nav.go(Routes.billEdit(type = type)) }) {
                    Icon(Icons.Outlined.Add, contentDescription = if (type == BillType.INVOICE) "New invoice" else "New quotation")
                }
            })
        },
    ) { pad ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = Studio.space.maxContent).fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Studio.space.gutter, end = Studio.space.gutter,
                    top = pad.calculateTopPadding() + Studio.space.xxs, bottom = Studio.space.listBottom,
                ),
                verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
            ) {
                item(key = "tabs") {
                    Segmented(
                        options = listOf(
                            if (invCount > 0) "Invoices · $invCount" else "Invoices",
                            if (quoteCount > 0) "Quotes · $quoteCount" else "Quotes",
                        ),
                        selected = tab, onSelect = { tab = it },
                    )
                }

                item(key = "hero-$type") {
                    if (type == BillType.INVOICE) {
                        InvoiceHero(invSummary, today, Modifier.staggerIn(0, "hero-inv")) { invFilter = InvoiceFilter.UNPAID; query = "" }
                    } else {
                        QuoteHero(quoteSummary, Modifier.staggerIn(0, "hero-quote")) { quoteFilter = QuoteFilter.ISSUED; query = "" }
                    }
                }

                if (ofType.isNotEmpty()) {
                    item(key = "search") { SearchBox(query) { query = it } }
                    item(key = "filters-$type") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                            if (type == BillType.INVOICE) {
                                items(InvoiceFilter.entries, key = { it.name }) { f -> Pill(f.label, invFilter == f) { invFilter = f } }
                            } else {
                                items(QuoteFilter.entries, key = { it.name }) { f -> Pill(f.label, quoteFilter == f) { quoteFilter = f } }
                            }
                        }
                    }
                }

                when {
                    ofType.isEmpty() -> item(key = "empty-$type") {
                        val inv = type == BillType.INVOICE
                        IllustratedEmpty(
                            icon = if (inv) Icons.AutoMirrored.Outlined.ReceiptLong else Icons.Outlined.RequestQuote,
                            accent = if (inv) Accents.sindoor else Accents.plum,
                            title = if (inv) "No invoices yet" else "No quotes yet",
                            hint = if (inv) "Make a bill, send it on WhatsApp and track who has paid."
                            else "Send a quote before the big day. Turn it into an invoice in one tap.",
                        ) {
                            Button(onClick = { nav.go(Routes.billEdit(type = type)) }, modifier = Modifier.heightIn(min = Studio.space.touch)) {
                                Icon(Icons.Outlined.Add, null)
                                Spacer(Modifier.width(Studio.space.xs))
                                Text(if (inv) "New invoice" else "New quote")
                            }
                        }
                    }
                    visible.isEmpty() -> item(key = "nomatch") {
                        IllustratedEmpty(
                            icon = Icons.Outlined.SearchOff, accent = Accents.slate,
                            title = "Nothing matches",
                            hint = "Try another name or number, or clear the filters.",
                        ) {
                            if (filtersActive) TextButton(onClick = { query = ""; invFilter = InvoiceFilter.ALL; quoteFilter = QuoteFilter.ALL }) { Text("Clear filters") }
                        }
                    }
                    else -> itemsIndexed(visible, key = { _, b -> b.id }) { i, b ->
                        val client = clientsById[b.clientId]
                        val t = totals[b.id]
                        val open = { nav.go(Routes.billDetail(b.id)) }
                        val row: @Composable () -> Unit = { BillRow(b, client, t, todayEpoch, open) }
                        Box(Modifier.animateItem().staggerIn(i + 1, b.id).clip(RoundedCornerShape(Studio.radius.card))) {
                            val canSwipe = b.type == BillType.INVOICE && b.status == BillStatus.ISSUED
                            if (canSwipe) {
                                val balance = t?.balance ?: 0L
                                SwipeRow(
                                    start = SwipeAction("Share", Icons.Outlined.Share, Accents.peacock) { sharePdf(b) },
                                    end = if (balance > 0) SwipeAction("Remind", Icons.AutoMirrored.Outlined.Chat, Accents.mehendi) {
                                        Share.whatsappText(context, client?.phone, WhatsAppText.balanceReminder(repo.data.value, b))
                                    } else null,
                                    content = row,
                                )
                            } else row()
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- pieces

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InvoiceHero(s: InvoiceSummary, today: LocalDate, modifier: Modifier, onUnpaid: () -> Unit) {
    val clear = s.outstanding == 0L
    val month = today.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    HeroCard(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = (if (clear) "Nothing to collect." else "To collect ${Money.format(s.outstanding)} on ${plural(s.dueCount, "invoice")}.") +
                " Billed in $month ${Money.format(s.billed)}. Collected in $month ${Money.format(s.collected)}."
        },
        onClick = if (clear) null else onUnpaid, onClickLabel = "Show unpaid invoices",
    ) {
        Column(Modifier.padding(Studio.space.xl)) {
            Text(if (clear) "All collected" else "To collect", style = MaterialTheme.typography.titleMedium, color = Gradients.onHeroSoft)
            Spacer(Modifier.height(Studio.space.xs))
            HeroFigure(Money.format(s.outstanding))
            Spacer(Modifier.height(Studio.space.xxs))
            Text(
                when {
                    clear -> "Every issued invoice is paid."
                    s.overdueCount > 0 -> "On ${plural(s.dueCount, "invoice")} · ${s.overdueCount} past due"
                    else -> "On ${plural(s.dueCount, "invoice")}"
                },
                style = MaterialTheme.typography.bodyMedium, color = Gradients.onHeroSoft,
            )
            Spacer(Modifier.height(Studio.space.lg))
            Box(Modifier.fillMaxWidth().height(Studio.size.hairline).background(Gradients.onHero.copy(alpha = 0.22f)))
            Spacer(Modifier.height(Studio.space.md))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xxl), verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                HeroMini("Billed in $month", s.billed)
                HeroMini("Collected in $month", s.collected)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuoteHero(s: QuoteSummary, modifier: Modifier, onOpen: () -> Unit) {
    HeroCard(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Open quotes worth ${Money.format(s.openValue)}, ${plural(s.openCount, "quote")} waiting for a reply."
        },
        onClick = if (s.openCount > 0) onOpen else null, onClickLabel = "Show sent quotes",
    ) {
        Column(Modifier.padding(Studio.space.xl)) {
            Text("Open quotes", style = MaterialTheme.typography.titleMedium, color = Gradients.onHeroSoft)
            Spacer(Modifier.height(Studio.space.xs))
            HeroFigure(Money.format(s.openValue))
            Spacer(Modifier.height(Studio.space.xxs))
            Text(
                when {
                    s.openCount == 0 -> "No quotes waiting for a reply."
                    s.expiringSoon > 0 -> "${plural(s.openCount, "quote")} waiting · ${s.expiringSoon} expire this week"
                    else -> "${plural(s.openCount, "quote")} waiting for a reply"
                },
                style = MaterialTheme.typography.bodyMedium, color = Gradients.onHeroSoft,
            )
            if (s.converted > 0) {
                Spacer(Modifier.height(Studio.space.lg))
                Box(Modifier.fillMaxWidth().height(Studio.size.hairline).background(Gradients.onHero.copy(alpha = 0.22f)))
                Spacer(Modifier.height(Studio.space.md))
                FlowRow {
                    Column {
                        Text(s.converted.toString(), style = Studio.type.figureM, color = Gradients.onHero)
                        Text("Turned into invoices", style = MaterialTheme.typography.bodySmall, color = Gradients.onHeroSoft)
                    }
                }
            }
        }
    }
}

/** Two-option segmented control: sunken track, white selected pill. */
@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.pill)).background(Studio.colors.sunken).padding(Studio.space.xxs),
        horizontalArrangement = Arrangement.spacedBy(Studio.space.xxs),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            val bg by animateColorAsState(if (on) Studio.colors.card else Color.Transparent, label = "seg")
            Box(
                Modifier.weight(1f).heightIn(min = Studio.space.touch).clip(RoundedCornerShape(Studio.radius.pill)).background(bg)
                    .pressable(haptic = true, role = Role.Tab, onClick = { onSelect(i) })
                    .semantics { this.selected = on; role = Role.Tab }
                    .padding(horizontal = Studio.space.xs, vertical = Studio.space.xs),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
                    color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SearchBox(query: String, onChange: (String) -> Unit) {
    TextField(
        value = query, onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text("Search name, number or title") },
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { onChange("") }) { Icon(Icons.Outlined.Close, "Clear search") } }) else null,
        shape = RoundedCornerShape(Studio.radius.card),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Studio.colors.card, unfocusedContainerColor = Studio.colors.card,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun Pill(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        shape = RoundedCornerShape(Studio.radius.pill),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Studio.colors.card,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
        border = null,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BillRow(bill: Bill, client: Client?, totals: BillTotals?, today: Long, onClick: () -> Unit) {
    val name = client?.name?.ifBlank { null } ?: "No client"
    val (pillText, pillColor) = billStatus(bill, totals, today)
    val sub = subLine(bill, totals, today)
    Row(
        Modifier.studioCard().pressable(onClickLabel = "Open bill", onClick = onClick)
            .heightIn(min = Studio.size.rowMin).padding(Studio.space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(name, size = 44)
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            val amount = Money.format(totals?.grandTotal ?: 0L)
            if (isNarrow()) {
                // Cramped (320 dp or big text): the amount gets its own line so neither it nor the name is squeezed.
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                FitText(amount, Studio.type.moneyS, color = Studio.colors.figure)
            } else {
                Row(verticalAlignment = Alignment.Top) {
                    Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(Studio.space.xs))
                    FitText(amount, Studio.type.moneyS, color = Studio.colors.figure, modifier = Modifier.widthIn(max = Studio.size.chart))
                }
            }
            // Number and date wrap as whole units, so "2026-27" never splits across lines.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xxs)) {
                val meta = MaterialTheme.colorScheme.onSurfaceVariant
                FitText(bill.number ?: "Draft", MaterialTheme.typography.bodySmall, color = meta)
                Text("·", style = MaterialTheme.typography.bodySmall, color = meta)
                Text(Dates.format(bill.issueDate), style = MaterialTheme.typography.bodySmall, color = meta, maxLines = 1, softWrap = false)
            }
            if (bill.title.isNotBlank()) {
                Text(bill.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(Studio.space.xs))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs), verticalArrangement = Arrangement.spacedBy(Studio.space.xxs)) {
                StatusPill(pillText, pillColor, Modifier.align(Alignment.CenterVertically))
                if (sub != null) Text(sub.first, style = Studio.type.moneyXS, color = sub.second, modifier = Modifier.align(Alignment.CenterVertically))
            }
        }
    }
}

@Composable
private fun subLine(b: Bill, t: BillTotals?, today: Long): Pair<String, Color>? {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    if (t == null) return null
    return when {
        b.status == BillStatus.VOID -> null
        b.type == BillType.QUOTATION -> b.dueDate?.let { (if (it < today) "Expired " else "Valid till ") + Dates.short(it) to muted }
        b.status == BillStatus.DRAFT -> null
        t.balance > 0 -> {
            val overdue = b.dueDate != null && b.dueDate < today
            (if (overdue) "Overdue · " else "Due ") + Money.format(t.balance) to (if (overdue) Studio.colors.owed else Studio.colors.partial)
        }
        else -> null
    }
}
