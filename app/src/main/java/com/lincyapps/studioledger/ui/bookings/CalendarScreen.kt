package com.lincyapps.studioledger.ui.bookings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.TabTopBar
import com.lincyapps.studioledger.ui.components.bookingStatusColor
import com.lincyapps.studioledger.ui.go
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private const val PAGE_COUNT = 1201
private const val CENTER = 600
private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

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

    val byDate = remember(data.bookings, data.clients, filter) { agendaByDate(data, filter) }
    val dayItems = byDate[selected].orEmpty()
    val upcoming = remember(byDate, today) { (today..today + 14).flatMap { byDate[it].orEmpty() }.filter { it.booking.status != BookingStatus.CANCELLED } }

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
                    Icon(Icons.Outlined.Today, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Today")
                }
            })
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = pad.calculateTopPadding(), bottom = 112.dp),
        ) {
            item(key = "month") {
                Surface(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } }) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Previous month")
                            }
                            Text(
                                visibleMonth.format(monthFmt), style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(PAGE_COUNT - 1)) } }) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Next month")
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                            DayOfWeek.entries.forEach { d ->
                                Text(
                                    d.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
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
            }

            item(key = "legend") {
                FlowRow(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    BookingStatus.entries.forEach { s ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(bookingStatusColor(s), 8)
                            Spacer(Modifier.width(5.dp))
                            Text(s.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item(key = "filters") {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(selected = filter == null, onClick = { filterName = null }, label = { Text("All") })
                    BookingStatus.entries.forEach { s ->
                        FilterChip(
                            selected = filter == s,
                            onClick = { filterName = if (filter == s) null else s.name },
                            label = { Text(s.label) },
                            leadingIcon = { StatusDot(bookingStatusColor(s), 8) },
                        )
                    }
                }
            }

            item(key = "dayHeader") {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            when (selected) {
                                today -> "Today"
                                today + 1 -> "Tomorrow"
                                else -> LocalDate.ofEpochDay(selected).dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            Dates.format(selected) + if (dayItems.isNotEmpty()) "  ·  ${dayItems.size} event" + (if (dayItems.size > 1) "s" else "") else "",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { nav.go(Routes.bookingEdit(date = selected)) }) {
                        Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            if (dayItems.isEmpty()) {
                item(key = "emptyDay") {
                    Surface(
                        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    ) {
                        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.EventAvailable, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                if (filter == null) "You're free on ${Dates.short(selected)}" else "No ${filter.label.lowercase()} bookings on ${Dates.short(selected)}",
                                style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Block this date for a client before someone else books it.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(12.dp))
                            FilledTonalButton(onClick = { nav.go(Routes.bookingEdit(date = selected)) }) {
                                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add booking")
                            }
                        }
                    }
                }
                item(key = "upHeader") {
                    Text(
                        "Upcoming · next 14 days",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
                    )
                }
                if (upcoming.isEmpty()) {
                    item(key = "upEmpty") {
                        Text(
                            "Nothing scheduled in the next two weeks.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                } else {
                    items(upcoming, key = { "up-" + it.booking.id + "-" + it.event.id }) { it ->
                        AgendaCard(
                            it, onClick = { nav.go(Routes.bookingDetail(it.booking.id)) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp).animateItem(),
                            showDate = true,
                        )
                    }
                }
            } else {
                items(dayItems, key = { "day-" + it.booking.id + "-" + it.event.id }) { it ->
                    AgendaCard(
                        it, onClick = { nav.go(Routes.bookingDetail(it.booking.id)) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp).animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(month: YearMonth, byDate: Map<Long, List<AgendaItem>>, selected: Long, today: Long, onSelect: (Long) -> Unit) {
    val first = month.atDay(1)
    val start = first.minusDays((first.dayOfWeek.value - 1).toLong()).toEpochDay()
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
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
    val bg by animateColorAsState(
        when {
            isToday -> cs.primary
            isSelected -> cs.primaryContainer
            else -> Color.Transparent
        }, label = "dayBg",
    )
    val fg = when {
        isToday -> cs.onPrimary
        isSelected -> cs.onPrimaryContainer
        !inMonth -> cs.onSurfaceVariant.copy(alpha = 0.4f)
        else -> cs.onSurface
    }
    Column(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                LocalDate.ofEpochDay(day).dayOfMonth.toString(),
                color = fg,
                fontWeight = if (isToday || isSelected || items.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(Modifier.height(8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            val alpha = if (inMonth) 1f else 0.4f
            items.take(3).forEach { StatusDot(bookingStatusColor(it.booking.status).copy(alpha = alpha), 5) }
            if (items.size > 3) Text("+${items.size - 3}", fontSize = 8.sp, lineHeight = 8.sp, color = cs.onSurfaceVariant)
        }
    }
}
