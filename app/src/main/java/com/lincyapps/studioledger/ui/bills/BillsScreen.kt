package com.lincyapps.studioledger.ui.bills

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.EmptyState
import com.lincyapps.studioledger.ui.components.MoneyText
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.TabTopBar
import com.lincyapps.studioledger.ui.components.payStatusColor
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Danger
import com.lincyapps.studioledger.ui.theme.Info
import com.lincyapps.studioledger.ui.theme.Success
import com.lincyapps.studioledger.ui.theme.Warning
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private enum class InvoiceFilter(val label: String) { ALL("All"), UNPAID("Unpaid"), PARTIAL("Partial"), PAID("Paid"), DRAFT("Draft"), THIS_MONTH("This month") }
private enum class QuoteFilter(val label: String) { ALL("All"), DRAFT("Draft"), ISSUED("Issued"), CONVERTED("Converted") }

private val Muted = Color(0xFF8A8F99)
private val Violet = Color(0xFF7A57B8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillsScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var invFilter by rememberSaveable { mutableStateOf(InvoiceFilter.ALL) }
    var quoteFilter by rememberSaveable { mutableStateOf(QuoteFilter.ALL) }
    val type = if (tab == 0) BillType.INVOICE else BillType.QUOTATION

    val clientsById = remember(data.clients) { data.clients.associateBy { it.id } }
    val totals: Map<String, BillTotals> = remember(data.bills, data.profile.stateCode) {
        data.bills.associate { it.id to BillCalculator.compute(it, data.profile.stateCode) }
    }

    val today = LocalDate.now()
    val monthStart = today.withDayOfMonth(1).toEpochDay()
    val monthEnd = today.withDayOfMonth(1).plusMonths(1).toEpochDay() - 1
    val inMonth: (Long) -> Boolean = { it in monthStart..monthEnd }

    // ---- summary for invoices ----
    val summary = remember(data.bills, totals, monthStart) {
        val live = data.bills.filter { it.type == BillType.INVOICE && it.status == BillStatus.ISSUED }
        val billed = live.filter { inMonth(it.issueDate) }.sumOf { totals[it.id]?.grandTotal ?: 0L }
        val collected = data.bills.filter { it.type == BillType.INVOICE && it.status != BillStatus.VOID }
            .flatMap { it.payments }.filter { it.kind != PayKind.TRIAL_CREDIT && inMonth(it.date) }.sumOf { it.amountPaise }
        val due = live.sumOf { (totals[it.id]?.balance ?: 0L).coerceAtLeast(0L) }
        Triple(billed, collected, due)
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

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TabTopBar("Bills", scroll, actions = {
                IconButton(onClick = { nav.go(Routes.billEdit(type = type)) }) {
                    Icon(Icons.Outlined.Add, contentDescription = if (type == BillType.INVOICE) "New invoice" else "New quotation")
                }
            })
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 4.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "tabs") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = tab == 0, onClick = { tab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = {},
                    ) { Text(if (invCount > 0) "Invoices · $invCount" else "Invoices", maxLines = 1) }
                    SegmentedButton(
                        selected = tab == 1, onClick = { tab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = {},
                    ) { Text(if (quoteCount > 0) "Quotations · $quoteCount" else "Quotations", maxLines = 1) }
                }
            }

            if (type == BillType.INVOICE && invCount > 0) {
                item(key = "summary") {
                    val monthName = today.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryTile("Billed · $monthName", summary.first, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        SummaryTile("Collected · $monthName", summary.second, Success, Modifier.weight(1f))
                        SummaryTile("Outstanding", summary.third, if (summary.third > 0) Danger else MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                    }
                }
            }

            if (ofType.isNotEmpty()) {
                item(key = "search") {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Search client, number or title") },
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, "Clear search") } }) else null,
                        shape = MaterialTheme.shapes.large,
                    )
                }
                item(key = "filters-$type") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                        if (type == BillType.INVOICE) {
                            items(InvoiceFilter.entries, key = { it.name }) { f ->
                                FilterChip(selected = invFilter == f, onClick = { invFilter = f }, label = { Text(f.label) })
                            }
                        } else {
                            items(QuoteFilter.entries, key = { it.name }) { f ->
                                FilterChip(selected = quoteFilter == f, onClick = { quoteFilter = f }, label = { Text(f.label) })
                            }
                        }
                    }
                }
            }

            when {
                ofType.isEmpty() -> item(key = "empty-$type") {
                    val inv = type == BillType.INVOICE
                    EmptyState(
                        icon = if (inv) Icons.AutoMirrored.Outlined.ReceiptLong else Icons.Outlined.RequestQuote,
                        title = if (inv) "No invoices yet" else "No quotations yet",
                        hint = if (inv) "Create an itemised invoice in seconds, share it as a PDF and track payments."
                        else "Send a polished quote before the big day. Convert it to an invoice with one tap.",
                        modifier = Modifier.padding(top = 32.dp),
                    ) {
                        Button(onClick = { nav.go(Routes.billEdit(type = type)) }) {
                            Icon(Icons.Outlined.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (inv) "Create invoice" else "Create quotation")
                        }
                    }
                }
                visible.isEmpty() -> item(key = "nomatch") {
                    EmptyState(
                        icon = Icons.Outlined.SearchOff,
                        title = "Nothing matches",
                        hint = "Try a different search or filter.",
                        modifier = Modifier.padding(top = 24.dp),
                    ) {
                        if (filtersActive) TextButton(onClick = { query = ""; invFilter = InvoiceFilter.ALL; quoteFilter = QuoteFilter.ALL }) { Text("Clear filters") }
                    }
                }
                else -> items(visible, key = { it.id }) { b ->
                    BillRow(
                        bill = b,
                        client = clientsById[b.clientId],
                        totals = totals[b.id],
                        today = today.toEpochDay(),
                        modifier = Modifier.animateItem(),
                        onClick = { nav.go(Routes.billDetail(b.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryTile(label: String, paise: Long, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            MoneyText(summaryValue(paise), style = MaterialTheme.typography.titleMedium, color = color)
        }
    }
}

/** Drop paise in the compact summary tiles. */
private fun summaryValue(p: Long): Long = (p / 100) * 100

@Composable
private fun BillRow(bill: Bill, client: Client?, totals: BillTotals?, today: Long, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val name = client?.name?.ifBlank { null } ?: "No client"
    val (pillText, pillColor) = statusPill(bill, totals, today)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(name, size = 44)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    (bill.number ?: "Draft") + "  ·  " + Dates.format(bill.issueDate),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (bill.title.isNotBlank()) {
                    Text(bill.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(totals?.grandTotal ?: 0L, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                StatusPill(pillText, pillColor)
                val sub = subLine(bill, totals, today)
                if (sub != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(sub.first, style = MaterialTheme.typography.labelSmall, color = sub.second, maxLines = 1)
                }
            }
        }
    }
}

private fun statusPill(b: Bill, t: BillTotals?, today: Long): Pair<String, Color> = when (b.status) {
    BillStatus.DRAFT -> "Draft" to Muted
    BillStatus.VOID -> "Void" to Muted
    BillStatus.CONVERTED -> "Converted" to Violet
    BillStatus.ISSUED -> if (b.type == BillType.QUOTATION) {
        if (b.dueDate != null && b.dueDate < today) "Expired" to Warning else "Issued" to Info
    } else {
        val s = t?.payStatus ?: PayStatus.UNPAID
        s.label to payStatusColor(s)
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
            "Due " + Money.format(t.balance) to (if (overdue) Danger else Warning)
        }
        t.balance == 0L && t.grandTotal > 0 -> "Settled" to Success
        else -> null
    }
}
