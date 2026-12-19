package com.lincyapps.studioledger.ui.bookings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.data.OCCASIONS
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.TabTopBar
import com.lincyapps.studioledger.ui.components.bookingStatusColor
import com.lincyapps.studioledger.ui.components.reducedMotion
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.fg
import com.lincyapps.studioledger.ui.theme.isNight
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private const val PAGE_COUNT = 1201
private const val CENTER = 600
private val monthFmt = DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scope = rememberCoroutineScope()
    val today = remember { Dates.today() }
    val baseMonth = remember { YearMonth.now() }
    var selected by rememberSaveable { mutableLongStateOf(today) }
    var filterName by rememberSaveable { mutableStateOf<String?>(null) }
    val filter = filterName?.let { n -> BookingStatus.entries.firstOrNull { it.name == n } }
    val pager = rememberPagerState(initialPage = CENTER) { PAGE_COUNT }
    val visibleMonth = baseMonth.plusMonths((pager.currentPage - CENTER).toLong())
    val gutter = Studio.space.gutter

    val byDate = remember(data.bookings, data.clients, filter) { agendaByDate(data, filter) }
    val dayItems = byDate[selected].orEmpty()
    val upcoming = remember(byDate, today) { (today..today + 14).flatMap { byDate[it].orEmpty() }.filter { it.booking.status != BookingStatus.CANCELLED } }
    val monthOccasions = remember(byDate, visibleMonth) {
        val first = visibleMonth.atDay(1).toEpochDay()
        val last = visibleMonth.atEndOfMonth().toEpochDay()
        val seen = (first..last).flatMap { byDate[it].orEmpty() }.map { it.event.occasion }.toSet()
        OCCASIONS.filter { it in seen } + seen.filter { it !in OCCASIONS }
    }

    fun pageOf(epochDay: Long): Int {
        val ym = YearMonth.from(LocalDate.ofEpochDay(epochDay))
        return CENTER + ((ym.year - baseMonth.year) * 12 + (ym.monthValue - baseMonth.monthValue))
    }
    fun select(day: Long) {
        selected = day
        val p = pageOf(day)
        if (p != pager.currentPage && p in 0 until PAGE_COUNT) scope.launch { pager.animateScrollToPage(p) }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TabTopBar("Calendar", scroll, actions = {
                TextButton(onClick = { select(today) }) {
                    Icon(Icons.Outlined.Today, null, Modifier.size(Studio.size.iconSmall))
                    Spacer(Modifier.width(Studio.space.xs))
                    Text("Today")
                }
            })
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = pad.calculateTopPadding(), bottom = Studio.space.listBottom),
        ) {
            // ---------- month card ----------
            item(key = "month") {
                WhiteCard(Modifier.padding(horizontal = gutter, vertical = Studio.space.xxs).staggerIn(0, "month"), padding = Studio.space.xs) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } }, modifier = Modifier.size(Studio.space.touch)) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Previous month")
                        }
                        MonthTitle(visibleMonth, Modifier.weight(1f))
                        IconButton(onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(PAGE_COUNT - 1)) } }, modifier = Modifier.size(Studio.space.touch)) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Next month")
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = Studio.space.xxs)) {
                        DayOfWeek.entries.forEach { d ->
                            Text(
                                d.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                                modifier = Modifier.weight(1f).semantics { contentDescription = d.getDisplayName(TextStyle.FULL, Locale.ENGLISH) },
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (d == DayOfWeek.SUNDAY) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), beyondViewportPageCount = 1) { page ->
                        MonthGrid(
                            month = baseMonth.plusMonths((page - CENTER).toLong()),
                            byDate = byDate, selected = selected, today = today,
                            onSelect = { select(it) },
                        )
                    }
                }
            }

            // ---------- occasion legend (only what's in this month) ----------
            if (monthOccasions.isNotEmpty()) {
                item(key = "legend") {
                    FlowRow(
                        Modifier.fillMaxWidth().padding(horizontal = gutter + Studio.space.xxs, vertical = Studio.space.xs),
                        horizontalArrangement = Arrangement.spacedBy(Studio.space.sm),
                        verticalArrangement = Arrangement.spacedBy(Studio.space.xxs),
                    ) {
                        monthOccasions.forEach { o ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusDot(Accents.occasion(o).fg())
                                Spacer(Modifier.width(Studio.space.xxs))
                                Text(o, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // ---------- status filter ----------
            item(key = "filters") {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = gutter, vertical = Studio.space.xxs),
                    horizontalArrangement = Arrangement.spacedBy(Studio.space.xs),
                ) {
                    FilterChip(selected = filter == null, onClick = { filterName = null }, label = { Text("All") })
                    BookingStatus.entries.forEach { s ->
                        FilterChip(
                            selected = filter == s,
                            onClick = { filterName = if (filter == s) null else s.name },
                            label = { Text(s.label) },
                            leadingIcon = { StatusDot(bookingStatusColor(s)) },
                        )
                    }
                }
            }

            // ---------- selected day ----------
            item(key = "dayHeader") {
                Column(Modifier.fillMaxWidth().padding(start = gutter, end = Studio.space.xs, top = Studio.space.lg)) {
                    SectionTitle(
                        when (selected) {
                            today -> "Today"
                            today + 1 -> "Tomorrow"
                            today - 1 -> "Yesterday"
                            else -> LocalDate.ofEpochDay(selected).dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                        },
                        meta = Dates.format(selected) + if (dayItems.isNotEmpty()) " · ${dayItems.size} booking" + (if (dayItems.size > 1) "s" else "") else "",
                        action = if (dayItems.isNotEmpty()) "Add" else null,
                        onAction = { nav.go(Routes.bookingEdit(date = selected)) },
                    )
                }
            }

            if (dayItems.isEmpty()) {
                item(key = "emptyDay-$selected") {
                    IllustratedEmpty(
                        icon = Icons.Outlined.EventAvailable,
                        accent = Accents.haldi,
                        title = if (filter == null) "Free on ${Dates.short(selected)}" else "No ${filter.label.lowercase()} bookings",
                        hint = if (filter == null) "Block this date for a client before someone else books it." else "Clear the filter to see every booking on this day.",
                        modifier = Modifier.staggerIn(1, "emptyDay-$selected"),
                        action = {
                            Button(onClick = { nav.go(Routes.bookingEdit(date = selected)) }, modifier = Modifier.heightIn(min = Studio.space.touch)) {
                                Icon(Icons.Outlined.Add, null, Modifier.size(Studio.size.iconSmall))
                                Spacer(Modifier.width(Studio.space.xs))
                                Text("Add booking")
                            }
                        },
                    )
                }
                item(key = "upHeader") {
                    SectionTitle("Coming up", Modifier.padding(start = gutter, end = Studio.space.xs, top = Studio.space.xs), meta = "Next 14 days")
                }
                if (upcoming.isEmpty()) {
                    item(key = "upEmpty") {
                        QuietLine(Icons.Outlined.WbSunny, Accents.haldi, "Nothing booked in the next two weeks.", Modifier.padding(horizontal = gutter))
                    }
                } else {
                    itemsIndexed(upcoming, key = { _, it -> "up-" + it.booking.id + "-" + it.event.id }) { i, it ->
                        AgendaCard(
                            it, onClick = { nav.go(Routes.bookingDetail(it.booking.id)) },
                            modifier = Modifier.padding(horizontal = gutter, vertical = Studio.space.xxs).animateItem().staggerIn(i + 2, "up-" + it.event.id),
                            showDate = true,
                        )
                    }
                }
            } else {
                itemsIndexed(dayItems, key = { _, it -> "day-" + it.booking.id + "-" + it.event.id }) { i, it ->
                    AgendaCard(
                        it, onClick = { nav.go(Routes.bookingDetail(it.booking.id)) },
                        modifier = Modifier.padding(horizontal = gutter, vertical = Studio.space.xxs).animateItem().staggerIn(i + 1, "day-$selected-" + it.event.id),
                    )
                }
            }
        }
    }
}

/**
 * Month header: the year sits above as a small label and the month name shrinks to fit on one line,
 * so "December 2026" never splits across lines at 320 dp or large font sizes. Slides as the month changes.
 */
@Composable
private fun MonthTitle(month: YearMonth, modifier: Modifier) {
    val reduce = reducedMotion()
    AnimatedContent(
        targetState = month, modifier = modifier,
        transitionSpec = {
            if (reduce) fadeIn() togetherWith fadeOut()
            else {
                val forward = targetState > initialState
                (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut())
            }
        },
        label = "month",
    ) { m ->
        val name = m.format(monthFmt)
        Column(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading(); contentDescription = "$name ${m.year}" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                m.year.toString(),
                style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center),
                maxLines = 1, softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = MaterialTheme.typography.labelSmall.fontSize, maxFontSize = MaterialTheme.typography.labelLarge.fontSize),
            )
            BasicText(
                name,
                style = MaterialTheme.typography.headlineMedium.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center),
                maxLines = 1, softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = MaterialTheme.typography.titleSmall.fontSize, maxFontSize = MaterialTheme.typography.headlineMedium.fontSize),
            )
        }
    }
}

@Composable
private fun MonthGrid(month: YearMonth, byDate: Map<Long, List<AgendaItem>>, selected: Long, today: Long, onSelect: (Long) -> Unit) {
    val first = month.atDay(1)
    val start = first.minusDays((first.dayOfWeek.value - 1).toLong()).toEpochDay()
    Column(Modifier.fillMaxWidth()) {
        for (w in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (d in 0 until 7) {
                    val day = start + w * 7 + d
                    DayCell(
                        day = day,
                        inMonth = YearMonth.from(LocalDate.ofEpochDay(day)) == month,
                        isToday = day == today,
                        isSelected = day == selected,
                        items = byDate[day].orEmpty(),
                        onClick = { onSelect(day) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: Long, inMonth: Boolean, isToday: Boolean, isSelected: Boolean, items: List<AgendaItem>, onClick: () -> Unit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val reduce = reducedMotion()
    val selAlpha by animateFloatAsState(if (isSelected) 1f else 0f, label = "daySel")
    val selScale by animateFloatAsState(if (isSelected && !reduce) 1f else if (reduce) 1f else 0.6f, label = "dayScale")
    val fg = when {
        isSelected -> Gradients.onHero
        !inMonth -> cs.onSurfaceVariant.copy(alpha = 0.45f)
        else -> cs.onSurface
    }
    val heroBrush = if (isNight()) Gradients.heroNight else Gradients.hero
    val ring = Studio.colors.today
    val todayInk = Accents.haldi.fg()
    val date = LocalDate.ofEpochDay(day)
    val label = buildString {
        append(Dates.day(day))
        if (isToday) append(", today")
        if (items.isNotEmpty()) append(", ${items.size} booking" + if (items.size > 1) "s" else "")
    }
    Column(
        modifier
            .heightIn(min = Studio.size.rowCompact)
            .clip(RoundedCornerShape(Studio.radius.tile))
            .clickable(onClick = onClick, onClickLabel = "Show day")
            .semantics(mergeDescendants = true) { contentDescription = label; selected = isSelected }
            .padding(vertical = Studio.space.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.sizeIn(minWidth = Studio.size.avatar * 0.85f, minHeight = Studio.size.avatar * 0.85f),
            contentAlignment = Alignment.Center,
        ) {
            if (selAlpha > 0f) {
                Box(
                    Modifier.matchParentSize()
                        .graphicsLayer { alpha = selAlpha; scaleX = selScale; scaleY = selScale }
                        .clip(CircleShape).background(heroBrush),
                )
            }
            if (isToday && !isSelected) {
                Box(Modifier.matchParentSize().border(Studio.size.statusBar * 0.7f, ring, CircleShape))
            }
            // Auto-sizes so two-digit dates fit a 40 dp cell at 200% font scale instead of clipping.
            BasicText(
                date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = if (isToday && !isSelected) todayInk else fg,
                    fontWeight = if (isToday || isSelected || items.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1, softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = MaterialTheme.typography.labelSmall.fontSize, maxFontSize = MaterialTheme.typography.titleSmall.fontSize),
                modifier = Modifier.padding(horizontal = Studio.space.xxs),
            )
        }
        Spacer(Modifier.height(Studio.space.xxs))
        Row(
            Modifier.heightIn(min = Studio.space.xs),
            horizontalArrangement = Arrangement.spacedBy(Studio.size.hairline * 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val dim = if (inMonth) 1f else 0.4f
            val shown = if (items.size > 3) 2 else items.size
            items.take(shown).forEach {
                val a = if (it.booking.status == BookingStatus.CANCELLED) 0.35f else 1f
                StatusDot(Accents.occasion(it.event.occasion).fg().copy(alpha = a * dim), Studio.space.xs * 0.75f)
            }
            if (items.size > shown) Text("+${items.size - shown}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, softWrap = false)
        }
    }
}

