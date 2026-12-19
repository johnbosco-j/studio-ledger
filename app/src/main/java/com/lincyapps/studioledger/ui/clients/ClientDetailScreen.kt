package com.lincyapps.studioledger.ui.clients

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.EmptyState
import com.lincyapps.studioledger.ui.components.MoneyText
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.bookingStatusColor
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Danger
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import com.lincyapps.studioledger.ui.theme.Success

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientDetailScreen(nav: NavHostController, clientId: String) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    // Keep showing the last known client while the screen animates out after a delete.
    val lastSeen = remember(clientId) { arrayOfNulls<com.lincyapps.studioledger.data.Client>(1) }
    val client = (data.clients.firstOrNull { it.id == clientId } ?: lastSeen[0])?.also { lastSeen[0] = it }

    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var refuseDelete by remember { mutableStateOf(false) }

    if (client == null) {
        Scaffold(topBar = { BackTopBar("Client", onBack = { nav.popBackStack() }) }) { pad ->
            EmptyState(Icons.Outlined.PersonOff, "Client not found", "This client may have been deleted.", Modifier.padding(pad)) {
                Button(onClick = { nav.popBackStack() }) { Text("Go back") }
            }
        }
        return
    }

    val bookings = remember(data.bookings, clientId) {
        data.bookings.filter { it.clientId == clientId }.sortedByDescending { b -> b.events.minOfOrNull { it.date } ?: Long.MIN_VALUE }
    }
    val bills = remember(data.bills, clientId) {
        data.bills.filter { it.clientId == clientId }.sortedWith(compareByDescending<com.lincyapps.studioledger.data.Bill> { it.issueDate }.thenByDescending { it.createdAt })
    }
    val stats = remember(data.bills, data.bookings, clientId) { clientStats(data)[clientId] ?: ClientStats() }
    val phone = client.phone
    val address = listOf(client.address, client.city, stateName(client.stateCode).orEmpty()).filter { it.isNotBlank() }.joinToString(", ")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BackTopBar("Client", onBack = { nav.popBackStack() }, actions = {
                IconButton(onClick = { nav.go(Routes.clientEdit(client.id)) }) { Icon(Icons.Outlined.Edit, "Edit client") }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "More") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Delete client", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menu = false
                                if (bookings.isNotEmpty() || bills.isNotEmpty()) refuseDelete = true else confirmDelete = true
                            },
                        )
                    }
                }
            })
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 4.dp, bottom = pad.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---------- profile ----------
            item(key = "profile") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Avatar(client.name, size = 76)
                        Spacer(Modifier.height(12.dp))
                        Text(client.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                        if (client.source.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            StatusPill("Via " + client.source, MaterialTheme.colorScheme.secondary)
                        }
                        Spacer(Modifier.height(14.dp))
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (phone.isNotBlank()) InfoLine(Icons.Outlined.Phone, phone + if (client.altPhone.isNotBlank()) "  ·  ${client.altPhone}" else "")
                            if (client.email.isNotBlank()) InfoLine(Icons.Outlined.Email, client.email)
                            if (address.isNotBlank()) InfoLine(Icons.Outlined.Home, address)
                            if (client.gstin.isNotBlank()) InfoLine(Icons.AutoMirrored.Outlined.ReceiptLong, "GSTIN " + client.gstin)
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            QuickAction(Icons.Outlined.Call, "Call", enabled = phone.isNotBlank()) { Share.call(ctx, phone) }
                            QuickAction(Icons.AutoMirrored.Outlined.Chat, "WhatsApp", enabled = phone.isNotBlank()) {
                                Share.whatsappText(ctx, phone, "Hi ${client.name.trim().split(" ").first()}, ")
                            }
                            QuickAction(Icons.AutoMirrored.Outlined.ReceiptLong, "New bill") {
                                nav.go(Routes.billEdit(type = BillType.INVOICE, clientId = client.id))
                            }
                            QuickAction(Icons.Outlined.EventAvailable, "Booking") {
                                nav.go(Routes.bookingEdit(clientId = client.id))
                            }
                            QuickAction(Icons.Outlined.Edit, "Edit") { nav.go(Routes.clientEdit(client.id)) }
                        }
                    }
                }
            }

            // ---------- stats ----------
            item(key = "stats") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Billed", Money.format(stats.billed), Modifier.weight(1f))
                    StatTile("Paid", Money.format(stats.paid), Modifier.weight(1f), Success)
                }
            }
            item(key = "stats2") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Due", Money.format(stats.due), Modifier.weight(1f), if (stats.due > 0) Danger else Color.Unspecified)
                    StatTile("Bookings", stats.bookings.toString(), Modifier.weight(1f))
                }
            }

            if (client.notes.isNotBlank()) {
                item(key = "notes") {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text("Notes", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.height(4.dp))
                            Text(client.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // ---------- bookings ----------
            item(key = "bkHeader") {
                SectionHeader("Bookings", bookings.size) {
                    TextButton(onClick = { nav.go(Routes.bookingEdit(clientId = client.id)) }) { Text("Add") }
                }
            }
            if (bookings.isEmpty()) {
                item(key = "bkEmpty") { EmptyLine("No bookings yet.") }
            }
            items(bookings, key = { "bk-" + it.id }) { b ->
                val first = b.events.minOfOrNull { it.date }
                val last = b.events.maxOfOrNull { it.date }
                val title = b.title.ifBlank { b.events.map { it.occasion }.distinct().joinToString(" · ") }.ifBlank { "Booking" }
                val dates = when {
                    first == null -> "No dates"
                    first == last -> Dates.format(first)
                    else -> Dates.short(first) + " – " + Dates.format(last!!)
                }
                RowCard(onClick = { nav.go(Routes.bookingDetail(b.id)) }) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(dates + "  ·  ${b.events.size} day" + (if (b.events.size != 1) "s" else ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusPill(b.status.label, bookingStatusColor(b.status))
                }
            }

            // ---------- bills ----------
            item(key = "blHeader") {
                SectionHeader("Bills", bills.size) {
                    TextButton(onClick = { nav.go(Routes.billEdit(type = BillType.INVOICE, clientId = client.id)) }) { Text("New") }
                }
            }
            if (bills.isEmpty()) {
                item(key = "blEmpty") { EmptyLine("No quotations or invoices yet.") }
            }
            items(bills, key = { "bl-" + it.id }) { bill ->
                val t = remember(bill) { BillCalculator.compute(bill, data.profile.stateCode) }
                val (pill, color) = billPill(data, bill)
                RowCard(onClick = {
                    nav.go(if (bill.status == BillStatus.DRAFT) Routes.billEdit(billId = bill.id, type = bill.type) else Routes.billDetail(bill.id))
                }) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            (if (bill.type == BillType.QUOTATION) "Quotation " else "Invoice ") + (bill.number ?: "draft"),
                            style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOf(Dates.format(bill.issueDate), bill.title).filter { it.isNotBlank() }.joinToString("  ·  "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        MoneyText(t.grandTotal, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        StatusPill(pill, color)
                    }
                }
            }
        }
    }

    if (refuseDelete) {
        AlertDialog(
            onDismissRequest = { refuseDelete = false },
            title = { Text("Can't delete this client") },
            text = {
                Text(
                    "${client.name} has ${bookings.size} booking" + (if (bookings.size != 1) "s" else "") +
                        " and ${bills.size} bill" + (if (bills.size != 1) "s" else "") +
                        ". Delete those first to keep your records consistent.",
                )
            },
            confirmButton = { TextButton(onClick = { refuseDelete = false }) { Text("OK") } },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete ${client.name}?",
            text = "This client will be removed permanently.",
            confirm = "Delete", destructive = true,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                nav.popBackStack()
                repo.deleteClient(client.id)
                Toast.makeText(ctx, "Client deleted", Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@Composable
private fun InfoLine(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick, enabled = enabled, shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (enabled) 0.7f else 0.3f),
            modifier = Modifier.size(52.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, label, tint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.4f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    Surface(
        modifier = modifier, shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge.merge(MoneyStyle), color = color, maxLines = 1)
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int, action: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (count > 0) {
            Spacer(Modifier.width(8.dp))
            Text("$count", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.weight(1f))
        action()
    }
}

@Composable
private fun EmptyLine(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
}

@Composable
private fun RowCard(onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}
