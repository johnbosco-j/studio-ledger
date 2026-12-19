package com.lincyapps.studioledger.ui.more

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillLine
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Booking
import com.lincyapps.studioledger.data.BookingEvent
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.DEFAULT_TEMPLATES
import com.lincyapps.studioledger.data.MessageTemplate
import com.lincyapps.studioledger.data.Payment
import com.lincyapps.studioledger.data.Repository
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.bg

private val PLACEHOLDERS = listOf("{name}", "{date}", "{time}", "{venue}", "{occasion}", "{due}", "{business}", "{upi}")

/** A sample client/booking/bill so templates preview with realistic values. Never saved. */
private fun samplePreview(repo: Repository, t: MessageTemplate): String {
    val today = Dates.today()
    val client = Client(id = "sample-client", name = "Priya Sharma", phone = "98765 43210")
    val booking = Booking(
        id = "sample-booking", clientId = client.id, title = "Wedding",
        events = listOf(BookingEvent(id = "sample-event", occasion = "Bridal", date = today + 21, startMin = 330, venue = "Hotel Lotus, Pune")),
    )
    val bill = Bill(
        id = "sample-bill", type = BillType.INVOICE, issueDate = today, clientId = client.id, bookingId = booking.id,
        lines = listOf(BillLine(id = "sample-line", description = "Bridal makeup", ratePaise = 25_000_00)),
        gstEnabled = false, payments = listOf(Payment(id = "sample-pay", date = today, amountPaise = 10_000_00)),
    )
    return repo.fillTemplate(t, client, booking, bill)
}

/** WhatsApp message templates with {placeholders}. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val context = LocalContext.current
    val data by repo.data.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<MessageTemplate?>(null) }
    var confirmDelete by remember { mutableStateOf<MessageTemplate?>(null) }
    var confirmReset by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BackTopBar("WhatsApp messages", onBack = { nav.popBackStack() }, actions = {
                IconButton(onClick = { confirmReset = true }) { Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset to default messages") }
            })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = MessageTemplate(id = "", title = "", text = "") },
                icon = { Icon(Icons.Outlined.Add, null) }, text = { Text("Add message") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()), contentAlignment = Alignment.TopCenter) {
            if (data.templates.isEmpty()) {
                IllustratedEmpty(
                    Icons.AutoMirrored.Outlined.Chat, Accents.mehendi, "No messages yet",
                    "Save the messages you send again and again. Names and dates fill in by themselves.",
                    Modifier.padding(top = Studio.space.xxl),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Button(onClick = { editing = MessageTemplate(id = "", title = "", text = "") }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Add message") }
                        TextButton(onClick = { repo.update { it.copy(templates = DEFAULT_TEMPLATES) } }) { Text("Restore default messages") }
                    }
                }
                return@Box
            }
            LazyColumn(
                Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth(),
                contentPadding = PaddingValues(start = Studio.space.gutter, end = Studio.space.gutter, top = Studio.space.xs, bottom = Studio.space.listBottom),
                verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
            ) {
                item(key = "intro") {
                    Text(
                        "Pick these when you message a client. Words in {braces} fill in with the client's details.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Studio.space.xxs),
                    )
                }
                itemsIndexed(data.templates, key = { _, t -> t.id }) { i, t ->
                    WhiteCard(Modifier.staggerIn(i, t.id), onClick = { editing = t }, onClickLabel = "Edit ${t.title}") {
                        Column(Modifier.padding(start = Studio.space.md, top = Studio.space.md, bottom = Studio.space.md, end = Studio.space.xxs)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AccentTile(Icons.AutoMirrored.Outlined.Chat, Accents.mehendi)
                                Spacer(Modifier.width(Studio.space.sm))
                                Text(t.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { confirmDelete = t }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${t.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.height(Studio.space.xs))
                            Text(
                                samplePreview(repo, t), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = Studio.space.md),
                            )
                        }
                    }
                }
            }
        }
    }

    editing?.let { t ->
        TemplateSheet(t, onDismiss = { editing = null }) { saved ->
            repo.upsertTemplate(saved)
            context.toast(if (t.id.isEmpty()) "Message added" else "Message saved")
            editing = null
        }
    }
    confirmDelete?.let { t ->
        ConfirmDialog(
            title = "Delete \"${t.title.ifBlank { "Untitled" }}\"?",
            text = "You can bring back the default messages later with Reset.",
            confirm = "Delete", destructive = true,
            onDismiss = { confirmDelete = null },
            onConfirm = { repo.deleteTemplate(t.id) },
        )
    }
    if (confirmReset) {
        ConfirmDialog(
            title = "Reset to default messages?",
            text = "Your edited and added messages are replaced with the ${DEFAULT_TEMPLATES.size} default ones.",
            confirm = "Reset", destructive = true,
            onDismiss = { confirmReset = false },
            onConfirm = { repo.update { it.copy(templates = DEFAULT_TEMPLATES) }; context.toast("Messages reset") },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TemplateSheet(initial: MessageTemplate, onDismiss: () -> Unit, onSave: (MessageTemplate) -> Unit) {
    val repo = LocalRepo.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isNew = initial.id.isEmpty()
    var title by remember { mutableStateOf(initial.title) }
    var text by remember { mutableStateOf(initial.text) }
    var titleErr by remember { mutableStateOf<String?>(null) }
    var textErr by remember { mutableStateOf<String?>(null) }
    val preview = samplePreview(repo, MessageTemplate("preview", title, text))

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(
            Modifier.padding(horizontal = Studio.space.lg).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Studio.space.md),
            verticalArrangement = CardGap,
        ) {
            Text(if (isNew) "New message" else "Edit message", style = MaterialTheme.typography.headlineSmall)
            Field(title, { title = it; titleErr = null }, "Title", error = titleErr, placeholder = "e.g. Advance received")
            Field(text, { text = it; textErr = null }, "Message", singleLine = false, minLines = 4, error = textErr)
            FieldLabel("Tap to add a detail")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                PLACEHOLDERS.forEach { p ->
                    AssistChip(onClick = {
                        text = if (text.isEmpty() || text.endsWith(" ") || text.endsWith("\n")) text + p else "$text $p"
                        textErr = null
                    }, label = { Text(p) })
                }
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Accents.mehendi.bg()).padding(Studio.space.md),
            ) {
                Text("Preview for a sample client", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Studio.space.xxs))
                Text(preview.ifBlank { "Your message will show here." }, style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = Studio.space.touch)) { Text("Cancel") }
                Button(
                    onClick = {
                        titleErr = if (title.isBlank()) "Add a short title, like \"Advance received\"" else null
                        textErr = if (text.isBlank()) "Write the message you want to send" else null
                        if (titleErr == null && textErr == null) onSave(initial.copy(id = initial.id.ifEmpty { newId() }, title = title.trim(), text = text.trim()))
                    },
                    modifier = Modifier.weight(1f).heightIn(min = Studio.space.touch),
                ) { Text(if (isNew) "Add message" else "Save message") }
            }
        }
    }
}
