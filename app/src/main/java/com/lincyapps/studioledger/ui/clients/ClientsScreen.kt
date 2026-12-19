package com.lincyapps.studioledger.ui.clients

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.HeroCard
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.SwipeAction
import com.lincyapps.studioledger.ui.components.SwipeRow
import com.lincyapps.studioledger.ui.components.TabTopBar
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio

private enum class ClientSort(val label: String) { NAME("Name"), RECENT("Recent"), DUES("Dues") }

private fun plural(n: Int, one: String, many: String = one + "s") = "$n " + if (n == 1) one else many

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClientsScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var query by rememberSaveable { mutableStateOf("") }
    var sortName by rememberSaveable { mutableStateOf(ClientSort.NAME.name) }
    val sort = ClientSort.entries.firstOrNull { it.name == sortName } ?: ClientSort.NAME

    val stats = remember(data.bills, data.bookings, data.profile.stateCode) { clientStats(data) }
    val totalDue = remember(stats) { stats.values.sumOf { it.due } }
    val owing = remember(stats) { stats.values.count { it.due > 0 } }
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
                IconButton(onClick = { nav.go(Routes.clientEdit()) }) { Icon(Icons.Outlined.PersonAdd, contentDescription = "Add client") }
            })
        },
    ) { pad ->
        if (data.clients.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(Studio.space.xxl))
                IllustratedEmpty(
                    Icons.Outlined.People, Accents.rose, "No clients yet",
                    "Save your brides and regulars here to bill, book and remind them in a tap.",
                ) {
                    Button(onClick = { nav.go(Routes.clientEdit()) }, modifier = Modifier.heightIn(min = Studio.space.touch)) {
                        Icon(Icons.Outlined.PersonAdd, null, Modifier.size(Studio.size.iconSmall))
                        Spacer(Modifier.width(Studio.space.xs))
                        Text("Add your first client")
                    }
                }
            }
            return@Scaffold
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth(),
                contentPadding = PaddingValues(start = Studio.space.gutter, end = Studio.space.gutter, top = pad.calculateTopPadding(), bottom = Studio.space.listBottom),
                verticalArrangement = Arrangement.spacedBy(Studio.space.xs),
            ) {
                item(key = "hero") {
                    ClientsHero(data.clients.size, totalDue, owing, Modifier.padding(bottom = Studio.space.sm).staggerIn(0, "hero")) {
                        sortName = ClientSort.DUES.name
                    }
                }
                item(key = "search") {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search name, phone or city") },
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, contentDescription = "Clear search") } }) else null,
                        singleLine = true,
                        shape = RoundedCornerShape(Studio.radius.pill),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = Studio.colors.card, focusedContainerColor = Studio.colors.card,
                            unfocusedBorderColor = Studio.colors.card,
                        ),
                    )
                }
                item(key = "sort") {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Studio.space.xs),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Sort by", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ClientSort.entries.forEach { s ->
                            FilterChip(selected = sort == s, onClick = { sortName = s.name }, label = { Text(s.label) }, modifier = Modifier.heightIn(min = Studio.space.touch))
                        }
                    }
                }
                if (list.isEmpty()) {
                    item(key = "none") {
                        IllustratedEmpty(Icons.Outlined.SearchOff, Accents.slate, "No matches", "No client matches \"${query.trim().take(40)}\". Check the spelling, or add them as a new client.") {
                            Button(onClick = { nav.go(Routes.clientEdit()) }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Add client") }
                        }
                    }
                }
                itemsIndexed(list, key = { _, c -> c.id }) { i, c ->
                    val call = SwipeAction("Call", Icons.Outlined.Call, Accents.peacock) { Share.call(ctx, c.phone) }
                    val wa = SwipeAction("WhatsApp", Icons.AutoMirrored.Outlined.Chat, Accents.mehendi) {
                        Share.whatsappText(ctx, c.phone, "Hi ${c.name.trim().split(" ").first()}, ")
                    }
                    val hasPhone = c.phone.isNotBlank()
                    Box(Modifier.animateItem().staggerIn(i + 1, c.id).clip(RoundedCornerShape(Studio.radius.card))) {
                        SwipeRow(start = if (hasPhone) call else null, end = if (hasPhone) wa else null) {
                            ClientRow(
                                c, stats[c.id] ?: ClientStats(),
                                onClick = { nav.go(Routes.clientDetail(c.id)) },
                                onWhatsApp = if (hasPhone) wa.onTrigger else null,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClientsHero(count: Int, totalDue: Long, owing: Int, modifier: Modifier, onShowDues: () -> Unit) {
    val clear = totalDue == 0L
    HeroCard(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = if (clear) "${plural(count, "client")}. No dues." else "${plural(count, "client")}. ${Money.format(totalDue)} due from ${plural(owing, "client")}."
        },
        onClick = if (clear) null else onShowDues,
        onClickLabel = "Sort by dues",
    ) {
        Column(Modifier.padding(Studio.space.xl)) {
            Text(if (clear) "All paid up" else "Dues to collect", style = MaterialTheme.typography.titleMedium, color = Gradients.onHeroSoft)
            Spacer(Modifier.height(Studio.space.xs))
            BasicText(
                Money.format(totalDue),
                style = Studio.type.figureHero.copy(color = Gradients.onHero),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = Studio.type.figureHero.fontSize),
            )
            Spacer(Modifier.height(Studio.space.lg))
            Box(Modifier.fillMaxWidth().height(Studio.size.hairline).background(Gradients.onHero.copy(alpha = 0.22f)))
            Spacer(Modifier.height(Studio.space.md))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xxl), verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                HeroFigure(count.toString(), if (count == 1) "Client" else "Clients")
                HeroFigure(owing.toString(), if (owing == 1) "Owes you" else "Owe you")
            }
        }
    }
}

@Composable
private fun HeroFigure(value: String, label: String) {
    Column {
        BasicText(
            value, style = Studio.type.figureM.copy(color = Gradients.onHero), maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = Studio.type.figureM.fontSize),
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = Gradients.onHeroSoft)
    }
}

@Composable
private fun ClientRow(c: Client, s: ClientStats, onClick: () -> Unit, onWhatsApp: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = Studio.size.rowMin)
            .clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card)
            .pressable(onClickLabel = "Open ${c.name}", onClick = onClick)
            .padding(start = Studio.space.md, end = Studio.space.xxs, top = Studio.space.sm, bottom = Studio.space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(c.name, size = 44)
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (c.allergies.isNotBlank()) {
                    Spacer(Modifier.width(Studio.space.xs))
                    // Shape + colour (not colour alone) so the alert reads without colour vision.
                    Icon(
                        Icons.Outlined.WarningAmber, contentDescription = "Has allergies",
                        tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(Studio.size.iconSmall),
                    )
                }
            }
            val sub = listOf(c.phone, c.city).filter { it.isNotBlank() }.joinToString("  ·  ")
            Text(
                sub.ifBlank { "No phone saved" },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (s.due > 0) {
                Text("${Money.format(s.due)} due", style = Studio.type.moneyS, color = Studio.colors.owed, maxLines = 2)
            } else if (s.bookings > 0) {
                Text(plural(s.bookings, "booking"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (onWhatsApp != null) {
            IconButton(onClick = onWhatsApp) {
                Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = "Message ${c.name} on WhatsApp", tint = Studio.colors.paid)
            }
        } else {
            Spacer(Modifier.width(Studio.space.sm))
        }
    }
}
