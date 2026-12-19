package com.lincyapps.studioledger.ui.more

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.AppData
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.Booking
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.data.Expense
import com.lincyapps.studioledger.data.ExpenseCategory
import com.lincyapps.studioledger.data.PayKind
import com.lincyapps.studioledger.data.PayMethod
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.DateField
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.HeroCard
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.components.SuccessBurst
import com.lincyapps.studioledger.ui.components.SwipeAction
import com.lincyapps.studioledger.ui.components.SwipeRow
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.components.reducedMotion
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// =====================================================================
// Expenses & profit
// =====================================================================

private data class MonthMoney(
    val income: Long,
    val spent: Long,
    val byCategory: List<Pair<ExpenseCategory, Long>>,
    val days: List<Pair<Long, List<Expense>>>,
) {
    val profit get() = income - spent
}

/** Money received (payments, excluding trial credits) minus expenses, for one calendar month. */
private fun monthMoney(d: AppData, ym: YearMonth): MonthMoney {
    val range = ym.atDay(1).toEpochDay()..ym.atEndOfMonth().toEpochDay()
    val income = d.bills.asSequence().filter { it.status != BillStatus.VOID }
        .flatMap { it.payments.asSequence() }
        .filter { it.kind != PayKind.TRIAL_CREDIT && it.date in range }
        .sumOf { it.amountPaise }
    val ex = d.expenses.filter { it.date in range }
    val byCat = ex.groupBy { it.category }.map { (c, l) -> c to l.sumOf { it.amountPaise } }.filter { it.second > 0 }.sortedByDescending { it.second }
    val days = ex.groupBy { it.date }.toList().sortedByDescending { it.first }
        .map { (day, l) -> day to l.sortedByDescending { it.createdAt } }
    return MonthMoney(income, ex.sumOf { it.amountPaise }, byCat, days)
}

private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val monthShort = DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH)

private fun bookingLabel(b: Booking?, clientName: String?): String? {
    if (b == null) return null
    val ev = b.events.minByOrNull { it.date }
    return listOfNotNull(clientName, b.title.ifBlank { ev?.occasion }, ev?.let { Dates.short(it.date) }).filter { it.isNotBlank() }.joinToString(" · ")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val thisMonth = YearMonth.now()
    var monthStart by rememberSaveable { mutableLongStateOf(thisMonth.atDay(1).toEpochDay()) }
    val ym = YearMonth.from(LocalDate.ofEpochDay(monthStart))
    val m = remember(data, ym) { monthMoney(data, ym) }
    val clients = remember(data.clients) { data.clients.associateBy { it.id } }
    val bookings = remember(data.bookings) { data.bookings.associateBy { it.id } }
    var confirmDelete by remember { mutableStateOf<Expense?>(null) }
    val gutter = Studio.space.gutter
    // Never stop before a month that holds a future-dated expense (e.g. an advance paid for next month's kit).
    val lastMonth = remember(data.expenses) {
        val latest = data.expenses.maxOfOrNull { it.date }?.let { YearMonth.from(LocalDate.ofEpochDay(it)) }
        if (latest != null && latest > thisMonth) latest else thisMonth
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { BackTopBar("Expenses & profit", onBack = { nav.popBackStack() }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { nav.go(Routes.expenseEdit()) },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text("Add expense") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth(),
                contentPadding = PaddingValues(start = gutter, end = gutter, top = Studio.space.xs, bottom = Studio.space.listBottom),
            ) {
                item(key = "hero") {
                    ProfitHero(
                        m, ym, canNext = ym < lastMonth, isCurrent = ym == thisMonth,
                        onPrev = { monthStart = ym.minusMonths(1).atDay(1).toEpochDay() },
                        onNext = { monthStart = ym.plusMonths(1).atDay(1).toEpochDay() },
                        onToday = { monthStart = thisMonth.atDay(1).toEpochDay() },
                        modifier = Modifier.staggerIn(0, "hero"),
                    )
                }
                if (m.byCategory.isNotEmpty()) {
                    item(key = "where-h") { SectionTitle("Where it went", meta = "${Money.format(m.spent)} in ${ym.format(monthShort)}") }
                    item(key = "where") { CategoryBars(m.byCategory, Modifier.staggerIn(1, "where-$monthStart")) }
                }
                if (m.days.isEmpty()) {
                    item(key = "empty-$monthStart") {
                        IllustratedEmpty(
                            icon = Icons.Outlined.ShoppingBag, accent = Accents.clay,
                            title = "No expenses in ${ym.format(monthShort)}",
                            hint = "Add what you spend on kit, travel and help to see your real profit.",
                            modifier = Modifier.staggerIn(1, "empty-$monthStart"),
                        ) { Button(onClick = { nav.go(Routes.expenseEdit()) }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Add expense") } }
                    }
                } else {
                    item(key = "list-h") { SectionTitle("Spending", meta = plural(m.days.sumOf { it.second.size }, "expense")) }
                    var idx = 2
                    m.days.forEach { (day, list) ->
                        item(key = "d-$day") {
                            Row(
                                Modifier.fillMaxWidth().padding(top = Studio.space.sm, bottom = Studio.space.xs, start = Studio.space.xxs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(Dates.day(day), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                Text(Money.format(list.sumOf { it.amountPaise }), style = Studio.type.moneyXS, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        list.forEach { e ->
                            val i = idx++
                            item(key = e.id) {
                                val b = e.bookingId?.let { bookings[it] }
                                ExpenseCard(
                                    e, bookingLabel(b, b?.let { clients[it.clientId]?.name }),
                                    onOpen = { nav.go(Routes.expenseEdit(id = e.id)) },
                                    onDelete = { confirmDelete = e },
                                    modifier = Modifier.padding(bottom = Studio.space.xs).staggerIn(i, e.id),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { e ->
        ConfirmDialog(
            title = "Delete this expense?",
            text = "${Money.format(e.amountPaise)} · ${e.category.label} on ${Dates.format(e.date)}. This can't be undone.",
            confirm = "Delete", destructive = true,
            onDismiss = { confirmDelete = null },
            onConfirm = { repo.deleteExpense(e.id) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfitHero(
    m: MonthMoney, ym: YearMonth, canNext: Boolean, isCurrent: Boolean,
    onPrev: () -> Unit, onNext: () -> Unit, onToday: () -> Unit, modifier: Modifier = Modifier,
) {
    val loss = m.profit < 0
    HeroCard(modifier) {
        // Arrows sit closer to the card edge so the month label keeps more width at 200% text.
        Column(Modifier.padding(start = Studio.space.xs, end = Studio.space.xs, top = Studio.space.sm, bottom = Studio.space.xl)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrev, colors = IconButtonDefaults.iconButtonColors(contentColor = Gradients.onHero)) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month")
                }
                // Month on one line, year under it if needed: never "Septem / ber" or "202 / 6".
                Column(
                    Modifier.weight(1f).then(
                        if (isCurrent) Modifier
                        else Modifier.clickable(onClickLabel = "Go to this month", role = Role.Button, onClick = onToday),
                    ).semantics(mergeDescendants = true) {
                        contentDescription = ym.format(monthFmt) + if (isCurrent) "" else ". Double tap to go to this month."
                        liveRegion = LiveRegionMode.Polite
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val autoSize = TextAutoSize.StepBased(
                        minFontSize = MaterialTheme.typography.labelMedium.fontSize,
                        maxFontSize = MaterialTheme.typography.titleMedium.fontSize,
                    )
                    BasicText(
                        ym.format(monthShort), maxLines = 1, autoSize = autoSize,
                        style = MaterialTheme.typography.titleMedium.copy(color = Gradients.onHero, textAlign = TextAlign.Center),
                    )
                    BasicText(
                        ym.year.toString() + if (isCurrent) "" else " · Back to today", maxLines = 1, autoSize = autoSize,
                        style = MaterialTheme.typography.bodySmall.copy(color = Gradients.onHeroSoft, textAlign = TextAlign.Center),
                    )
                }
                IconButton(
                    onClick = onNext, enabled = canNext,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = Gradients.onHero, disabledContentColor = Gradients.onHero.copy(alpha = 0.35f)),
                ) { Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month") }
            }
            Spacer(Modifier.height(Studio.space.xs))
            Column(Modifier.padding(horizontal = Studio.space.xl - Studio.space.xs).semantics(mergeDescendants = true) {
                contentDescription = (if (loss) "Loss" else "Profit") + " in ${ym.format(monthFmt)}: ${Money.format(kotlin.math.abs(m.profit))}. Money in ${Money.format(m.income)}, spent ${Money.format(m.spent)}."
            }) {
                Text(if (loss) "Loss this month" else "Profit", style = MaterialTheme.typography.titleMedium, color = Gradients.onHeroSoft)
                Spacer(Modifier.height(Studio.space.xxs))
                // A loss reads as a plain amount under the word "Loss", never "-₹5,000" next to it.
                BasicText(
                    Money.format(kotlin.math.abs(m.profit)),
                    style = Studio.type.figureHero.copy(color = Gradients.onHero),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = Studio.type.figureM.fontSize, maxFontSize = Studio.type.figureHero.fontSize),
                )
                Text(
                    if (loss) "You spent ${Money.format(-m.profit)} more than you received." else "Money received minus what you spent.",
                    style = MaterialTheme.typography.bodyMedium, color = Gradients.onHeroSoft,
                )
                Spacer(Modifier.height(Studio.space.lg))
                Box(Modifier.fillMaxWidth().height(Studio.size.hairline).background(Gradients.onHero.copy(alpha = 0.22f)))
                Spacer(Modifier.height(Studio.space.md))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xxl), verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                    HeroMini("Money in", m.income)
                    HeroMini("Spent", m.spent)
                }
            }
        }
    }
}

@Composable
private fun HeroMini(label: String, paise: Long) {
    Column(Modifier.widthIn(max = Studio.size.chart * 2)) {
        BasicText(
            Money.format(paise), maxLines = 1,
            style = Studio.type.figureM.copy(color = Gradients.onHero),
            autoSize = TextAutoSize.StepBased(minFontSize = Studio.type.moneyS.fontSize, maxFontSize = Studio.type.figureM.fontSize),
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = Gradients.onHeroSoft)
    }
}

@Composable
private fun CategoryBars(rows: List<Pair<ExpenseCategory, Long>>, modifier: Modifier = Modifier) {
    val max = (rows.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
    val total = rows.sumOf { it.second }.coerceAtLeast(1L)
    val reduce = reducedMotion()
    WhiteCard(modifier) {
        Column(Modifier.padding(Studio.space.md), verticalArrangement = Arrangement.spacedBy(Studio.space.md)) {
            rows.forEach { (cat, sum) ->
                val accent = cat.accent()
                val target = sum.toFloat() / max
                val frac by animateFloatAsState(target, if (reduce) tween(0) else tween(600), label = "bar")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "${cat.label}: ${Money.format(sum)}, ${sum * 100 / total}%" },
                ) {
                    AccentTile(cat.icon(), accent, size = Studio.size.chip)
                    Spacer(Modifier.width(Studio.space.sm))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(cat.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(Studio.space.xs))
                            Text(Money.format(sum), style = Studio.type.moneyS, maxLines = 1)
                        }
                        Spacer(Modifier.height(Studio.space.xxs))
                        Box(Modifier.fillMaxWidth().height(Studio.space.xs).clip(RoundedCornerShape(Studio.radius.pill)).background(accent.bg())) {
                            Box(Modifier.fillMaxWidth(frac.coerceIn(0.02f, 1f)).fillMaxHeight().clip(RoundedCornerShape(Studio.radius.pill)).background(accent.fg()))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseCard(e: Expense, booking: String?, onOpen: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val accent = e.category.accent()
    Box(modifier.clip(RoundedCornerShape(Studio.radius.card))) {
        SwipeRow(end = SwipeAction("Delete", Icons.Outlined.DeleteOutline, Accents.sindoor, onDelete)) {
            Row(
                Modifier.fillMaxWidth().background(Studio.colors.card).heightIn(min = Studio.size.rowMin)
                    .pressable(onClickLabel = "Edit expense", onClick = onOpen)
                    .padding(start = Studio.space.md, end = Studio.space.md, top = Studio.space.sm, bottom = Studio.space.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccentTile(e.category.icon(), accent)
                Spacer(Modifier.width(Studio.space.sm))
                Column(Modifier.weight(1f)) {
                    Text(e.note.ifBlank { e.category.label }, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    val sub = listOfNotNull(if (e.note.isNotBlank()) e.category.label else null, e.method.label).joinToString(" · ")
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (booking != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.EventAvailable, null, tint = Accents.peacock.fg(), modifier = Modifier.padding(end = Studio.space.xxs).size(Studio.size.iconSmall))
                            Text(booking, style = MaterialTheme.typography.bodySmall, color = Accents.peacock.fg(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Spacer(Modifier.width(Studio.space.xs))
                Text(Money.format(e.amountPaise), style = Studio.type.moneyS, maxLines = 1, softWrap = false)
            }
        }
    }
}

// =====================================================================
// Expense editor
// =====================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEditScreen(nav: NavHostController, expenseId: String?, bookingId: String?) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val existing = remember(expenseId) { expenseId?.let { id -> repo.data.value.expenses.firstOrNull { it.id == id } } }
    val isNew = existing == null
    var amount by rememberSaveable { mutableLongStateOf(existing?.amountPaise ?: 0L) }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: ExpenseCategory.KIT) }
    var date by rememberSaveable { mutableLongStateOf(existing?.date ?: Dates.today()) }
    var method by rememberSaveable { mutableStateOf(existing?.method ?: PayMethod.CASH) }
    var note by rememberSaveable { mutableStateOf(existing?.note.orEmpty()) }
    var linked by rememberSaveable { mutableStateOf(existing?.bookingId ?: bookingId) }
    var amountErr by remember { mutableStateOf<String?>(null) }
    var pickBooking by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var left by remember { mutableStateOf(false) }
    val clients = remember(data.clients) { data.clients.associateBy { it.id } }
    val linkedBooking = linked?.let { id -> data.bookings.firstOrNull { it.id == id } }

    fun leave() { if (!left) { left = true; nav.popBackStack() } }

    fun save() {
        if (amount <= 0L) { amountErr = "Enter the amount you spent, more than ₹0"; return }
        repo.upsertExpense(
            Expense(
                id = existing?.id ?: newId(), date = date, amountPaise = amount, category = category,
                note = note.trim(), method = method, bookingId = linked, createdAt = existing?.createdAt ?: 0L,
            ),
        )
        saved = true
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                BackTopBar(if (isNew) "New expense" else "Edit expense", onBack = { leave() }, actions = {
                    if (!isNew) IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete expense", tint = MaterialTheme.colorScheme.error)
                    }
                })
            },
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                        .padding(horizontal = Studio.space.gutter).padding(top = Studio.space.xs, bottom = Studio.space.xxl),
                ) {
                    WhiteCard {
                        Column(Modifier.padding(Studio.space.md)) {
                            Text("How much?", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.height(Studio.space.sm))
                            CompositionLocalProvider(LocalTextStyle provides Studio.type.figureL) {
                                MoneyField(amount, { amount = it; amountErr = null }, "Amount")
                            }
                            amountErr?.let { err -> Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = Studio.space.xxs)) }
                        }
                    }

                    SectionTitle("Category")
                    CategoryGrid(category) { category = it }

                    SectionTitle("Details")
                    WhiteCard {
                        Column(Modifier.padding(Studio.space.md), verticalArrangement = CardGap) {
                            DateField(date, { it?.let { d -> date = d } }, "Date")
                            Field(note, { note = it }, "What was it for?", placeholder = "e.g. Lashes, foundation refill")
                            FieldLabel("Paid by", Modifier.padding(top = Studio.space.xxs))
                            ChoiceChips(PayMethod.entries.toList(), method, { it.label }, { method = it })
                        }
                    }

                    SectionTitle("Booking", meta = "Optional. Link it to see what each job really cost.")
                    WhiteCard(onClick = { pickBooking = true }, onClickLabel = "Choose booking") {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = Studio.size.rowMin).padding(Studio.space.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AccentTile(if (linkedBooking != null) Icons.Outlined.EventAvailable else Icons.Outlined.LinkOff, if (linkedBooking != null) Accents.peacock else Accents.slate)
                            Spacer(Modifier.width(Studio.space.sm))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    linkedBooking?.let { clients[it.clientId]?.name ?: "Booking" } ?: "Not linked",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    linkedBooking?.let { bookingLabel(it, null) } ?: "Tap to choose a booking",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(Modifier.height(Studio.space.xl))
                    Button(onClick = { save() }, enabled = !saved, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) {
                        Text("Save expense")
                    }
                }
            }
        }
        SuccessBurst("Expense saved", visible = saved) { leave() }
    }

    if (pickBooking) {
        BookingPickerSheet(data, linked, onDismiss = { pickBooking = false }) { linked = it; pickBooking = false }
    }
    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete this expense?",
            text = "${Money.format(existing.amountPaise)} · ${existing.category.label}. This can't be undone.",
            confirm = "Delete", destructive = true,
            onDismiss = { confirmDelete = false },
            onConfirm = { repo.deleteExpense(existing.id); leave() },
        )
    }
}

@Composable
private fun CategoryGrid(selected: ExpenseCategory, onSelect: (ExpenseCategory) -> Unit) {
    val cats = ExpenseCategory.entries
    Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
        cats.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                row.forEach { c ->
                    val on = c == selected
                    val accent = c.accent()
                    Column(
                        Modifier.weight(1f).heightIn(min = Studio.size.rowMin)
                            .clip(RoundedCornerShape(Studio.radius.card))
                            .background(if (on) accent.bg() else Studio.colors.card)
                            .then(if (on) Modifier.border(Studio.space.xxs / 2, accent.fg(), RoundedCornerShape(Studio.radius.card)) else Modifier)
                            .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(c) })
                            .padding(vertical = Studio.space.sm, horizontal = Studio.space.xxs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AccentTile(c.icon(), accent)
                        Spacer(Modifier.height(Studio.space.xs))
                        // Shrinks instead of breaking "Marketing" mid-word at 200% text in a 3-up grid.
                        BasicText(
                            c.label, maxLines = 1,
                            style = MaterialTheme.typography.labelMedium.copy(
                                textAlign = TextAlign.Center,
                                color = if (on) accent.fg() else MaterialTheme.colorScheme.onSurface,
                            ),
                            autoSize = TextAutoSize.StepBased(minFontSize = MaterialTheme.typography.labelSmall.fontSize, maxFontSize = MaterialTheme.typography.labelMedium.fontSize),
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookingPickerSheet(data: AppData, selected: String?, onDismiss: () -> Unit, onPick: (String?) -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clients = remember(data.clients) { data.clients.associateBy { it.id } }
    val today = Dates.today()
    val list = remember(data.bookings) {
        data.bookings.filter { it.status != BookingStatus.CANCELLED || it.id == selected }
            .sortedBy { b -> b.events.minOfOrNull { kotlin.math.abs(it.date - today) } ?: Long.MAX_VALUE }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(horizontal = Studio.space.gutter).navigationBarsPadding()) {
            Text("Link to a booking", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(Studio.space.sm))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = Studio.size.chart * 3)) {
                item(key = "none") {
                    PickRow(Icons.Outlined.LinkOff, Accents.slate, "Not linked", "A general business expense", selected == null) { onPick(null) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                if (list.isEmpty()) {
                    item(key = "empty") {
                        Text("No bookings yet. Add one from the Calendar tab.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = Studio.space.md))
                    }
                }
                items(list, key = { it.id }) { b ->
                    val ev = b.events.minByOrNull { it.date }
                    PickRow(
                        Icons.Outlined.EventAvailable, Accents.occasion(ev?.occasion.orEmpty()),
                        clients[b.clientId]?.name ?: "Unknown client",
                        bookingLabel(b, null).orEmpty().ifBlank { "No date" },
                        selected == b.id,
                    ) { onPick(b.id) }
                }
            }
            Spacer(Modifier.height(Studio.space.md))
        }
    }
}

@Composable
private fun PickRow(icon: androidx.compose.ui.graphics.vector.ImageVector, accent: com.lincyapps.studioledger.ui.theme.Accent, title: String, sub: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = Studio.size.rowMin)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = Studio.space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccentTile(icon, accent)
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected) CountBadge("Chosen", Accents.sindoor)
    }
}
