package com.lincyapps.studioledger.ui.clients

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.ClientNote
import com.lincyapps.studioledger.data.LookPhoto
import com.lincyapps.studioledger.data.MessageTemplate
import com.lincyapps.studioledger.data.PhotoConsent
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.AccentSpine
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.HeroCard
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.SuccessBurst
import com.lincyapps.studioledger.ui.components.bookingStatusColor
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun plural(n: Int, one: String, many: String = one + "s") = "$n " + if (n == 1) one else many
private val noteFmt = DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a", Locale.ENGLISH)
private fun noteTime(millis: Long): String = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(noteFmt)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientDetailScreen(nav: NavHostController, clientId: String) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // Keep showing the last known client while the screen animates out after a delete.
    val lastSeen = remember(clientId) { arrayOfNulls<Client>(1) }
    val client = (data.clients.firstOrNull { it.id == clientId } ?: lastSeen[0])?.also { lastSeen[0] = it }

    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var refuseDelete by remember { mutableStateOf(false) }
    var showTemplates by rememberSaveable { mutableStateOf(false) }
    var noteText by rememberSaveable { mutableStateOf("") }
    var deleteNote by remember { mutableStateOf<ClientNote?>(null) }
    var pendingUris by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    var importing by remember { mutableStateOf(false) }
    var importDone by remember { mutableIntStateOf(0) }
    var importTotal by remember { mutableIntStateOf(0) }
    var burst by remember { mutableStateOf<String?>(null) }
    var viewing by rememberSaveable { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)) { uris ->
        if (uris.isNotEmpty()) pendingUris = uris
    }

    if (client == null) {
        Scaffold(topBar = { BackTopBar("Client", onBack = { nav.popBackStack() }) }) { pad ->
            IllustratedEmpty(Icons.Outlined.PersonOff, Accents.slate, "Client not found", "This client may have been deleted.", Modifier.padding(pad)) {
                Button(onClick = { nav.popBackStack() }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Back to clients") }
            }
        }
        return
    }

    val bookings = remember(data.bookings, clientId) {
        data.bookings.filter { it.clientId == clientId }.sortedByDescending { b -> b.events.minOfOrNull { it.date } ?: Long.MIN_VALUE }
    }
    val bills = remember(data.bills, clientId) {
        data.bills.filter { it.clientId == clientId }.sortedWith(compareByDescending<Bill> { it.issueDate }.thenByDescending { it.createdAt })
    }
    val photos = remember(data.photos, clientId) { data.photos.filter { it.clientId == clientId }.sortedByDescending { it.createdAt } }
    val notes = remember(client.noteLog) { client.noteLog.sortedByDescending { it.date } }
    val stats = remember(data.bills, data.bookings, data.profile.stateCode, clientId) { clientStats(data)[clientId] ?: ClientStats() }
    val phone = client.phone
    val address = listOf(client.address, client.city, stateName(client.stateCode).orEmpty()).filter { it.isNotBlank() }.joinToString(", ")
    val mapTo = mapTarget(client.mapLink, client.address, client.city)
    val gutter = Studio.space.gutter

    fun addNote() {
        val t = noteText.trim()
        if (t.isEmpty()) return
        val cur = repo.client(client.id) ?: client
        repo.upsertClient(cur.copy(noteLog = cur.noteLog + ClientNote(newId(), System.currentTimeMillis(), t)))
        noteText = ""
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BackTopBar("Client", onBack = { nav.popBackStack() }, actions = {
                IconButton(onClick = { nav.go(Routes.clientEdit(client.id)) }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit client") }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = "More options") }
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
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth(),
                contentPadding = PaddingValues(start = gutter, end = gutter, top = pad.calculateTopPadding() + Studio.space.xxs, bottom = pad.calculateBottomPadding() + Studio.space.listBottom),
                verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
            ) {
                // ---------- hero ----------
                item(key = "hero") { ClientHero(client, stats, Modifier.staggerIn(0, "hero")) }

                // ---------- allergy alert ----------
                if (client.allergies.isNotBlank()) {
                    item(key = "allergy") { AllergyBanner(client.allergies, Modifier.staggerIn(1, "allergy")) }
                }

                // ---------- actions ----------
                item(key = "contact") {
                    Row(Modifier.fillMaxWidth().staggerIn(2, "contact"), horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                        if (phone.isNotBlank()) {
                            ActionTile("Call", Icons.Outlined.Call, Accents.peacock, Modifier.weight(1f)) { Share.call(ctx, phone) }
                            ActionTile("WhatsApp", Icons.AutoMirrored.Outlined.Chat, Accents.mehendi, Modifier.weight(1f)) {
                                Share.whatsappText(ctx, phone, "Hi ${client.name.trim().split(" ").first()}, ")
                            }
                        }
                        if (mapTo != null) ActionTile("Maps", Icons.Outlined.Map, Accents.clay, Modifier.weight(1f)) { openMap(ctx, mapTo) }
                        ActionTile("Message", Icons.Outlined.Sms, Accents.rose, Modifier.weight(1f)) { showTemplates = true }
                    }
                }
                item(key = "create") {
                    Row(Modifier.fillMaxWidth().staggerIn(3, "create"), horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                        ActionTile("New bill", Icons.AutoMirrored.Outlined.ReceiptLong, Accents.sindoor, Modifier.weight(1f)) {
                            nav.go(Routes.billEdit(type = BillType.INVOICE, clientId = client.id))
                        }
                        ActionTile("Quote", Icons.Outlined.RequestQuote, Accents.plum, Modifier.weight(1f)) {
                            nav.go(Routes.billEdit(type = BillType.QUOTATION, clientId = client.id))
                        }
                        ActionTile("Booking", Icons.Outlined.EventAvailable, Accents.haldi, Modifier.weight(1f)) {
                            nav.go(Routes.bookingEdit(clientId = client.id))
                        }
                    }
                }

                // ---------- contact info ----------
                val hasInfo = phone.isNotBlank() || client.email.isNotBlank() || address.isNotBlank() || client.gstin.isNotBlank() ||
                    client.birthday != null || client.anniversary != null || client.source.isNotBlank()
                if (hasInfo) {
                    item(key = "info") {
                        ClientCard(Modifier.staggerIn(4, "info")) {
                            Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                                if (phone.isNotBlank()) InfoLine(Icons.Outlined.Phone, phone + if (client.altPhone.isNotBlank()) "  ·  ${client.altPhone}" else "")
                                if (client.email.isNotBlank()) InfoLine(Icons.Outlined.Email, client.email)
                                if (address.isNotBlank()) InfoLine(Icons.Outlined.Home, address)
                                if (client.gstin.isNotBlank()) InfoLine(Icons.AutoMirrored.Outlined.ReceiptLong, "GSTIN " + client.gstin)
                                client.birthday?.let { InfoLine(Icons.Outlined.Cake, "Birthday " + Dates.format(it)) }
                                client.anniversary?.let { InfoLine(Icons.Outlined.Favorite, "Anniversary " + Dates.format(it)) }
                                if (client.source.isNotBlank()) StatusPill("Via " + client.source, Accents.peacock.fg())
                            }
                        }
                    }
                }

                // ---------- beauty profile ----------
                item(key = "beauty") {
                    AccentSection("Beauty profile", Icons.Outlined.Face, Accents.rose, Modifier.staggerIn(5, "beauty")) {
                        if (client.hasBeautyProfile()) {
                            Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                                if (client.skinType.isNotBlank()) ProfileLine("Skin", client.skinType)
                                if (client.undertone.isNotBlank()) ProfileLine("Undertone", client.undertone)
                                if (client.shades.isNotBlank()) ProfileLine("Shades", client.shades)
                                if (client.preferences.isNotBlank()) ProfileLine("Preferences", client.preferences)
                            }
                        } else {
                            Text("Save her skin type, undertone and shades so every look starts right.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { nav.go(Routes.clientEdit(client.id)) }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Add beauty profile") }
                        }
                    }
                }

                // ---------- notes timeline ----------
                item(key = "notesH") { ClientSectionHeader("Notes", if (notes.isEmpty()) null else plural(notes.size, "note")) }
                if (client.notes.isNotBlank()) {
                    item(key = "pinned") {
                        ClientCard(Modifier.staggerIn(6, "pinned")) {
                            Text("Pinned note", style = MaterialTheme.typography.labelLarge, color = Accents.haldi.fg())
                            Spacer(Modifier.height(Studio.space.xxs))
                            Text(client.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item(key = "noteAdd") {
                    ClientCard {
                        OutlinedTextField(
                            value = noteText, onValueChange = { noteText = it },
                            modifier = Modifier.fillMaxWidth(), minLines = 2, shape = MaterialTheme.shapes.small,
                            placeholder = { Text("Trial went well, prefers a soft brown lip…") },
                            label = { Text("New note") },
                        )
                        Spacer(Modifier.height(Studio.space.xs))
                        Button(onClick = { addNote() }, enabled = noteText.isNotBlank(), modifier = Modifier.align(Alignment.End).heightIn(min = Studio.space.touch)) { Text("Add note") }
                    }
                }
                itemsIndexed(notes, key = { _, n -> "note-" + n.id }) { i, n ->
                    NoteRow(n, Modifier.animateItem().staggerIn(i, n.id)) { deleteNote = n }
                }

                // ---------- look photos ----------
                item(key = "photosH") {
                    ClientSectionHeader("Look photos", if (photos.isEmpty()) null else plural(photos.size, "photo")) {
                        TextButton(
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.heightIn(min = Studio.space.touch),
                        ) {
                            Icon(Icons.Outlined.AddAPhoto, null, Modifier.size(Studio.size.iconSmall))
                            Spacer(Modifier.width(Studio.space.xxs))
                            Text("Add photos")
                        }
                    }
                }
                item(key = "consent") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ConsentLabel(client.photoConsent)
                        Spacer(Modifier.width(Studio.space.xs))
                        Text(
                            when (client.photoConsent) {
                                PhotoConsent.YES -> "She's happy for you to post her look."
                                PhotoConsent.PRIVATE -> "Keep these for your records only."
                                PhotoConsent.NO -> "She asked for no photos."
                                PhotoConsent.ASK -> "Ask before you post anything."
                            },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (photos.isEmpty()) {
                    item(key = "photosEmpty") {
                        ClientCard {
                            IllustratedEmpty(Icons.Outlined.PhotoLibrary, Accents.plum, "No photos yet", "Keep references, trial and final looks here. They stay private on this phone.") {
                                Button(
                                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.heightIn(min = Studio.space.touch),
                                ) { Text("Add photos") }
                            }
                        }
                    }
                } else {
                    photoGridItems(repo, photos, onOpen = { viewing = it.id })
                }

                // ---------- bookings ----------
                item(key = "bkHeader") {
                    ClientSectionHeader("Bookings", if (bookings.isEmpty()) null else plural(bookings.size, "booking")) {
                        TextButton(onClick = { nav.go(Routes.bookingEdit(clientId = client.id)) }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Add booking") }
                    }
                }
                if (bookings.isEmpty()) {
                    item(key = "bkEmpty") { QuietLine(Icons.Outlined.EventAvailable, Accents.haldi, "No bookings yet.") }
                }
                itemsIndexed(bookings, key = { _, b -> "bk-" + b.id }) { i, b ->
                    val first = b.events.minOfOrNull { it.date }
                    val last = b.events.maxOfOrNull { it.date }
                    val occasion = b.events.firstOrNull()?.occasion.orEmpty()
                    val title = b.title.ifBlank { b.events.map { it.occasion }.distinct().joinToString(" · ") }.ifBlank { "Booking" }
                    val dates = when {
                        first == null -> "No dates"
                        first == last -> Dates.format(first)
                        else -> Dates.short(first) + " – " + Dates.format(last ?: first)
                    }
                    SpineCard(Accents.occasion(occasion), Modifier.staggerIn(i, b.id), onClickLabel = "Open booking", onClick = { nav.go(Routes.bookingDetail(b.id)) }) {
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(if (b.events.isEmpty()) "No dates set yet" else dates + "  ·  " + plural(b.events.size, "day"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(Studio.space.xs))
                        StatusPill(b.status.label, bookingStatusColor(b.status))
                    }
                }

                // ---------- bills ----------
                item(key = "blHeader") {
                    ClientSectionHeader("Bills", if (bills.isEmpty()) null else plural(bills.size, "bill")) {
                        TextButton(onClick = { nav.go(Routes.billEdit(type = BillType.INVOICE, clientId = client.id)) }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("New bill") }
                    }
                }
                if (bills.isEmpty()) {
                    item(key = "blEmpty") { QuietLine(Icons.AutoMirrored.Outlined.ReceiptLong, Accents.plum, "No bills or quotations yet.") }
                }
                itemsIndexed(bills, key = { _, b -> "bl-" + b.id }) { i, bill ->
                    val t = remember(bill, data.profile.stateCode) { BillCalculator.compute(bill, data.profile.stateCode) }
                    val (pill, color) = billPill(data, bill)
                    val accent = if (bill.type == BillType.QUOTATION) Accents.plum else Accents.sindoor
                    SpineCard(accent, Modifier.staggerIn(i, bill.id), onClickLabel = "Open bill", onClick = {
                        nav.go(if (bill.status == BillStatus.DRAFT) Routes.billEdit(billId = bill.id, type = bill.type) else Routes.billDetail(bill.id))
                    }) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                bill.number?.let { (if (bill.type == BillType.QUOTATION) "Quotation " else "Invoice ") + it }
                                    ?: if (bill.type == BillType.QUOTATION) "Draft quotation" else "Draft invoice",
                                style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                listOf(Dates.format(bill.issueDate), bill.title).filter { it.isNotBlank() }.joinToString("  ·  "),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(Studio.space.xs))
                        Column(Modifier.widthIn(max = Studio.size.chart), horizontalAlignment = Alignment.End) {
                            BasicText(
                                Money.format(t.grandTotal), maxLines = 1,
                                style = Studio.type.moneyS.copy(color = if (bill.status == BillStatus.VOID) Studio.colors.muted else MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End),
                                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = Studio.type.moneyS.fontSize),
                            )
                            Spacer(Modifier.height(Studio.space.xxs / 2))
                            StatusPill(pill, color)
                        }
                    }
                }
            }
        }
    }

    // ---------- dialogs & sheets ----------
    if (pendingUris.isNotEmpty() && !importing) {
        PhotoTagDialog(pendingUris.size, onDismiss = { pendingUris = emptyList() }) { tag ->
            val uris = pendingUris
            pendingUris = emptyList()
            importing = true; importDone = 0; importTotal = uris.size
            scope.launch {
                var ok = 0
                for (u in uris) {
                    val saved = withContext(Dispatchers.IO) { repo.addPhoto(u, client.id, null, tag) }
                    if (saved != null) ok++
                    importDone++
                }
                importing = false
                when {
                    ok == 0 -> Toast.makeText(ctx, "Couldn't read those photos. Try picking them again.", Toast.LENGTH_LONG).show()
                    ok < uris.size -> Toast.makeText(ctx, "Saved $ok of ${uris.size}. Some photos couldn't be read.", Toast.LENGTH_LONG).show()
                    else -> burst = if (ok == 1) "Photo saved" else "$ok photos saved"
                }
            }
        }
    }
    if (importing) PhotoImportProgress(importDone, importTotal)

    viewing?.let { id ->
        val p = photos.firstOrNull { it.id == id }
        if (p == null) androidx.compose.runtime.LaunchedEffect(id) { viewing = null }
        else PhotoViewer(repo, p, client.photoConsent, onDismiss = { viewing = null })
    }

    if (showTemplates) {
        TemplatesSheet(
            templates = data.templates,
            fill = { repo.fillTemplate(it, client) },
            hasPhone = phone.isNotBlank(),
            onDismiss = { showTemplates = false },
            onManage = { showTemplates = false; nav.go(Routes.TEMPLATES) },
            onSend = { text ->
                showTemplates = false
                if (phone.isNotBlank()) Share.whatsappText(ctx, phone, text) else Share.shareText(ctx, text)
            },
        )
    }

    deleteNote?.let { n ->
        ConfirmDialog(
            title = "Delete this note?", text = "\"${n.text.take(80)}\" will be removed.", confirm = "Delete", destructive = true,
            onDismiss = { deleteNote = null },
            onConfirm = {
                val cur = repo.client(client.id) ?: client
                repo.upsertClient(cur.copy(noteLog = cur.noteLog.filterNot { it.id == n.id }))
            },
        )
    }

    if (refuseDelete) {
        AlertDialog(
            onDismissRequest = { refuseDelete = false },
            title = { Text("Can't delete this client") },
            text = {
                Text(
                    "${client.name} has ${plural(bookings.size, "booking")} and ${plural(bills.size, "bill")}. " +
                        "Delete those first, then delete the client.",
                )
            },
            confirmButton = { TextButton(onClick = { refuseDelete = false }) { Text("Got it") } },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete ${client.name}?",
            text = if (photos.isEmpty()) "This client will be removed permanently."
            else "This client and ${plural(photos.size, "photo")} will be removed permanently.",
            confirm = "Delete", destructive = true,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                val ids = photos.map { it.id }
                nav.popBackStack()
                ids.forEach { repo.deletePhoto(it) }
                repo.deleteClient(client.id)
                Toast.makeText(ctx, "Client deleted", Toast.LENGTH_SHORT).show()
            },
        )
    }

    SuccessBurst(burst.orEmpty(), visible = burst != null) { burst = null }
}

// ---------------- pieces ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClientHero(client: Client, s: ClientStats, modifier: Modifier) {
    HeroCard(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "${client.name}. Billed ${Money.format(s.billed)} in total. " +
                if (s.due > 0) "${Money.format(s.due)} due." else "Nothing due."
        },
    ) {
        Column(Modifier.padding(Studio.space.xl)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(Studio.radius.pill)).background(Gradients.onHero)) { Avatar(client.name, size = 48) }
                Spacer(Modifier.width(Studio.space.sm))
                BasicText(
                    client.name.ifBlank { "Unnamed client" },
                    style = MaterialTheme.typography.headlineMedium.copy(color = Gradients.onHero),
                    maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).semantics { heading() },
                    autoSize = TextAutoSize.StepBased(minFontSize = MaterialTheme.typography.titleMedium.fontSize, maxFontSize = MaterialTheme.typography.headlineMedium.fontSize),
                )
            }
            Spacer(Modifier.height(Studio.space.lg))
            Text("Billed in total", style = MaterialTheme.typography.titleMedium, color = Gradients.onHeroSoft)
            Spacer(Modifier.height(Studio.space.xxs))
            BasicText(
                Money.format(s.billed),
                style = Studio.type.figureHero.copy(color = Gradients.onHero),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = Studio.type.figureHero.fontSize),
            )
            Spacer(Modifier.height(Studio.space.lg))
            Box(Modifier.fillMaxWidth().height(Studio.size.hairline).background(Gradients.onHero.copy(alpha = 0.22f)))
            Spacer(Modifier.height(Studio.space.md))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xxl), verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                HeroMini(Money.format(s.due), if (s.due > 0) "Due" else "Nothing due")
                HeroMini(Money.format(s.paid), "Paid")
                HeroMini(s.bookings.toString(), if (s.bookings == 1) "Booking" else "Bookings")
            }
        }
    }
}

@Composable
private fun HeroMini(value: String, label: String) {
    Column {
        BasicText(
            value, style = Studio.type.figureM.copy(color = Gradients.onHero), maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = Studio.type.figureM.fontSize),
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = Gradients.onHeroSoft)
    }
}

@Composable
private fun AllergyBanner(text: String, modifier: Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.owedTint)
            .padding(Studio.space.md)
            .semantics(mergeDescendants = true) { contentDescription = "Allergy alert: $text" },
        verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Outlined.WarningAmber, null, tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            Text("Allergies", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun ActionTile(label: String, icon: ImageVector, accent: Accent, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(Studio.radius.card))
            .background(Studio.colors.card)
            .pressable(onClickLabel = label, onClick = onClick)
            .heightIn(min = Studio.space.touch)
            .padding(vertical = Studio.space.sm, horizontal = Studio.space.xxs)
            .semantics(mergeDescendants = true) { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AccentTile(icon, accent)
        Spacer(Modifier.height(Studio.space.xs))
        BasicText(
            label, style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center), maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize),
        )
    }
}

@Composable
private fun InfoLine(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(Studio.size.iconSmall), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(Studio.space.sm))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ProfileLine(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun NoteRow(n: ClientNote, modifier: Modifier, onDelete: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(start = Studio.space.md, top = Studio.space.sm, bottom = Studio.space.sm).fillMaxHeight()) { AccentSpine(Accents.haldi) }
        Column(Modifier.weight(1f).padding(start = Studio.space.sm, top = Studio.space.sm, bottom = Studio.space.sm)) {
            Text(noteTime(n.date), style = MaterialTheme.typography.labelMedium, color = Accents.haldi.fg())
            Spacer(Modifier.height(Studio.space.xxs / 2))
            Text(n.text, style = MaterialTheme.typography.bodyMedium)
        }
        IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete note", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun QuietLine(icon: ImageVector, accent: Accent, text: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Studio.space.xxs), verticalAlignment = Alignment.CenterVertically) {
        AccentTile(icon, accent, size = Studio.size.chip)
        Spacer(Modifier.width(Studio.space.sm))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** White card row with a coloured spine on the leading edge (occasion / bill type). */
@Composable
private fun SpineCard(accent: Accent, modifier: Modifier, onClickLabel: String, onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = Studio.size.rowMin)
            .clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card)
            .pressable(onClickLabel = onClickLabel, onClick = onClick)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(Studio.space.xs).fillMaxHeight().background(accent.bg()), contentAlignment = Alignment.Center) {
            AccentSpine(accent, Modifier.padding(vertical = Studio.space.sm))
        }
        Row(Modifier.weight(1f).padding(horizontal = Studio.space.md, vertical = Studio.space.sm), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

/** Pick a saved message, preview it filled in for this client, edit if needed, then send. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplatesSheet(
    templates: List<MessageTemplate>,
    fill: (MessageTemplate) -> String,
    hasPhone: Boolean,
    onDismiss: () -> Unit,
    onManage: () -> Unit,
    onSend: (String) -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var picked by remember { mutableStateOf<MessageTemplate?>(null) }
    var text by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = Studio.colors.card) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Studio.space.gutter).padding(bottom = Studio.space.xl)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(picked?.title ?: "Send a message", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                if (picked != null) TextButton(onClick = { picked = null }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Back") }
                else TextButton(onClick = onManage, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Edit templates") }
            }
            Spacer(Modifier.height(Studio.space.sm))
            val p = picked
            if (p == null) {
                if (templates.isEmpty()) {
                    IllustratedEmpty(Icons.AutoMirrored.Outlined.StickyNote2, Accents.rose, "No templates yet", "Save the messages you send often, like reminders and thank-yous.") {
                        Button(onClick = onManage, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Add a template") }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                        templates.forEach { t ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = Studio.space.touch).clip(RoundedCornerShape(Studio.radius.tile))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .pressable(onClickLabel = "Preview ${t.title}") { picked = t; text = fill(t) }
                                    .padding(Studio.space.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AccentTile(Icons.Outlined.Sms, Accents.rose, size = Studio.size.chip)
                                Spacer(Modifier.width(Studio.space.sm))
                                Column(Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.titleSmall)
                                    Text(t.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = text, onValueChange = { text = it }, label = { Text("Message") },
                    modifier = Modifier.fillMaxWidth(), minLines = 4, shape = MaterialTheme.shapes.small,
                )
                Spacer(Modifier.height(Studio.space.xxs))
                Text("Check the details before sending. Empty fields mean there's no booking yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Studio.space.md))
                Button(
                    onClick = { onSend(text.trim()) }, enabled = text.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Chat, null, Modifier.size(Studio.size.iconSmall))
                    Spacer(Modifier.width(Studio.space.xs))
                    Text(if (hasPhone) "Send on WhatsApp" else "Share message")
                }
            }
        }
    }
}
