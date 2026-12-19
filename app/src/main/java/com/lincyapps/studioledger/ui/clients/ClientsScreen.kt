package com.lincyapps.studioledger.ui.clients

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonAdd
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.EmptyState
import com.lincyapps.studioledger.ui.components.MoneyText
import com.lincyapps.studioledger.ui.components.TabTopBar
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Danger

private enum class ClientSort(val label: String) { NAME("Name"), RECENT("Recent"), DUES("Dues") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientsScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var query by rememberSaveable { mutableStateOf("") }
    var sortName by rememberSaveable { mutableStateOf(ClientSort.NAME.name) }
    val sort = ClientSort.entries.firstOrNull { it.name == sortName } ?: ClientSort.NAME

    val stats = remember(data.bills, data.bookings, data.profile.stateCode) { clientStats(data) }
    val totalDue = remember(stats) { stats.values.sumOf { it.due } }
    val list = remember(data.clients, stats, query, sort) {
        val q = query.trim()
        val qd = q.filter { it.isDigit() }
        data.clients
            .filter { c ->
                q.isEmpty() || c.name.contains(q, true) || c.city.contains(q, true) || c.email.contains(q, true) ||
                    (qd.isNotEmpty() && (c.phone.filter { it.isDigit() }.contains(qd) || c.altPhone.filter { it.isDigit() }.contains(qd)))
            }
            .let { l ->
                when (sort) {
                    ClientSort.NAME -> l.sortedBy { it.name.lowercase() }
                    ClientSort.RECENT -> l.sortedByDescending { maxOf(it.createdAt, stats[it.id]?.lastActivity ?: 0) }
                    ClientSort.DUES -> l.sortedWith(compareByDescending<Client> { stats[it.id]?.due ?: 0 }.thenBy { it.name.lowercase() })
                }
            }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TabTopBar("Clients", scroll, actions = {
                IconButton(onClick = { nav.go(Routes.clientEdit()) }) { Icon(Icons.Outlined.PersonAdd, "Add client") }
            })
        },
    ) { pad ->
        if (data.clients.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) {
                Spacer(Modifier.size(48.dp))
                EmptyState(
                    Icons.Outlined.People, "No clients yet",
                    "Save your brides and regulars here to bill, book and remind them in a tap.",
                ) {
                    Button(onClick = { nav.go(Routes.clientEdit()) }) {
                        Icon(Icons.Outlined.PersonAdd, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add your first client")
                    }
                }
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding(), bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "search") {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search name, phone or city") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, "Clear search") } }) else null,
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                )
            }
            item(key = "sort") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClientSort.entries.forEach { s ->
                        FilterChip(selected = sort == s, onClick = { sortName = s.name }, label = { Text(s.label) })
                    }
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${data.clients.size} clients", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (totalDue > 0) MoneyText(totalDue, style = MaterialTheme.typography.labelMedium, color = Danger)
                    }
                }
            }
            if (list.isEmpty()) {
                item(key = "none") {
                    EmptyState(Icons.Outlined.SearchOff, "No matches", "No client matches \"${query.trim()}\".") {
                        Button(onClick = { nav.go(Routes.clientEdit()) }) { Text("Add new client") }
                    }
                }
            }
            items(list, key = { it.id }) { c ->
                ClientRow(c, stats[c.id] ?: ClientStats(), onClick = { nav.go(Routes.clientDetail(c.id)) }, modifier = Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun ClientRow(c: Client, s: ClientStats, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(c.name, size = 44)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = listOf(c.phone, c.city).filter { it.isNotBlank() }.joinToString("  ·  ")
                Text(
                    sub.ifBlank { "No phone saved" },
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (s.due > 0) {
                    MoneyText(s.due, style = MaterialTheme.typography.titleSmall, color = Danger)
                    Text("due", style = MaterialTheme.typography.labelSmall, color = Danger)
                }
                if (s.bookings > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Outlined.EventNote, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(3.dp))
                        Text("${s.bookings}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
