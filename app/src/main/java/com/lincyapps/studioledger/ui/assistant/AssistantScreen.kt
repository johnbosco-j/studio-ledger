package com.lincyapps.studioledger.ui.assistant

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.ExpenseCategory
import com.lincyapps.studioledger.data.OCCASIONS
import com.lincyapps.studioledger.data.PayMethod
import com.lincyapps.studioledger.data.SERVICE_CATEGORIES
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.domain.assistant.AssistantQueries
import com.lincyapps.studioledger.domain.assistant.ClientRef
import com.lincyapps.studioledger.domain.assistant.CommandParser
import com.lincyapps.studioledger.domain.assistant.ItemDraft
import com.lincyapps.studioledger.domain.assistant.ParsedCommand
import com.lincyapps.studioledger.domain.assistant.QueryKind
import com.lincyapps.studioledger.pdf.PdfGenerator
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.share.WhatsAppText
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.DateField
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.HeroCard
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.components.SuccessBurst
import com.lincyapps.studioledger.ui.components.TimeField
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ------------------------------------------------------------------ messages

private sealed interface Msg {
    val id: Int
    data class User(override val id: Int, val text: String) : Msg
    data class Bot(override val id: Int, val text: String, val examples: List<String> = emptyList()) : Msg
    /** A command waiting for the user to check and save. [state] becomes DONE / CANCELLED. */
    data class Confirm(override val id: Int, val cmd: ParsedCommand, val state: CardState = CardState.OPEN) : Msg
    data class Result(override val id: Int, val result: ActionResult) : Msg
    data class Answer(override val id: Int, val title: String, val lines: List<Pair<String, String>>, val total: String? = null) : Msg
}

private enum class CardState { OPEN, DONE, CANCELLED }

private val EXAMPLES = listOf(
    "bill Priya bridal makeup 15000 advance 5000 gpay",
    "book Moni 19 Jan reception HD makeup 15000 advance 2000",
    "Priya paid 3000 by phonepe",
    "add client Kavya 9840012345 Ambattur",
    "spent 800 on travel",
    "who owes me",
    "today's bookings",
    "how much did I earn this month",
)

// ------------------------------------------------------------------ screen

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(nav: NavHostController, startVoice: Boolean) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val msgs = remember { mutableStateListOf<Msg>() }
    var nextId by remember { mutableStateOf(1) }
    var input by remember { mutableStateOf("") }
    var burst by remember { mutableStateOf<String?>(null) }
    val list = rememberLazyListState()

    fun push(m: (Int) -> Msg) { msgs.add(m(nextId)); nextId++ }
    fun replace(id: Int, m: Msg) { val i = msgs.indexOfFirst { it.id == id }; if (i >= 0) msgs[i] = m }

    fun handle(text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        push { Msg.User(it, t) }
        val today = Dates.today()
        val d = repo.data.value
        when (val cmd = CommandParser.parse(t, AssistantQueries.context(d, today))) {
            is ParsedCommand.Query -> push { answer(it, cmd, d, today) }
            is ParsedCommand.Unknown -> push { Msg.Bot(it, "I didn't catch that. Try one of these:", cmd.hints) }
            is ParsedCommand.Remind -> push { Msg.Confirm(it, cmd) }
            else -> push { Msg.Confirm(it, cmd) }
        }
        input = ""
    }

    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            val said = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!said.isNullOrBlank()) handle(said)
        }
    }
    fun listen() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say what to do")
        }
        try { voice.launch(i) } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "This phone has no speech service. Type instead.", Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(startVoice) { if (startVoice) listen() }
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) list.animateScrollToItem(msgs.size) }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = { BackTopBar("Assistant", onBack = { nav.popBackStack() }) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                Surface(color = Studio.colors.card, shadowElevation = Studio.elevation.floating, modifier = Modifier.imePadding()) {
                    Column(Modifier.navigationBarsPadding().padding(horizontal = Studio.space.sm, vertical = Studio.space.xs)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = input, onValueChange = { input = it },
                                placeholder = { Text("Type what to do…") },
                                modifier = Modifier.weight(1f), maxLines = 3,
                                shape = RoundedCornerShape(Studio.radius.sheet),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { handle(input) }),
                            )
                            Spacer(Modifier.width(Studio.space.xxs))
                            if (input.isBlank()) {
                                Box(Modifier.size(Studio.size.fab).clip(CircleShape).background(Gradients.hero), contentAlignment = Alignment.Center) {
                                    IconButton(onClick = { listen() }) { Icon(Icons.Outlined.Mic, contentDescription = "Speak", tint = Gradients.onHero) }
                                }
                            } else {
                                Box(Modifier.size(Studio.size.fab).clip(CircleShape).background(Gradients.hero), contentAlignment = Alignment.Center) {
                                    IconButton(onClick = { handle(input) }) { Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send", tint = Gradients.onHero) }
                                }
                            }
                        }
                        Text(
                            "Works on your phone only. For private voice, turn on offline speech in phone settings.",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = Studio.space.xs, top = Studio.space.xxs),
                        )
                    }
                }
            },
        ) { pad ->
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = Studio.space.gutter, end = Studio.space.gutter, top = pad.calculateTopPadding() + Studio.space.xs, bottom = pad.calculateBottomPadding() + Studio.space.md),
                verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
            ) {
                item(key = "intro") {
                    HeroCard(Modifier.staggerIn(0, "intro")) {
                        Column(Modifier.padding(Studio.space.lg)) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = Gradients.zari)
                            Spacer(Modifier.height(Studio.space.xs))
                            Text("Type or say what you want to do", style = MaterialTheme.typography.headlineSmall, color = Gradients.onHero)
                            Spacer(Modifier.height(Studio.space.xxs))
                            Text("I'll show it to you before saving anything.", style = MaterialTheme.typography.bodyMedium, color = Gradients.onHeroSoft)
                        }
                    }
                }
                if (msgs.isEmpty()) {
                    item(key = "examples") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs), verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                            EXAMPLES.forEach { ex -> FilterChip(selected = false, onClick = { input = ex }, label = { Text(ex) }) }
                        }
                    }
                }
                itemsIndexed(msgs, key = { _, m -> m.id }) { i, m ->
                    Box(Modifier.staggerIn(0, m.id)) {
                        when (m) {
                            is Msg.User -> UserBubble(m.text)
                            is Msg.Bot -> BotCard {
                                Text(m.text, style = MaterialTheme.typography.bodyLarge)
                                if (m.examples.isNotEmpty()) {
                                    Spacer(Modifier.height(Studio.space.xs))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                                        m.examples.forEach { ex -> FilterChip(selected = false, onClick = { input = ex }, label = { Text(ex) }) }
                                    }
                                }
                            }
                            is Msg.Answer -> AnswerCard(m)
                            is Msg.Result -> ResultCard(
                                m.result,
                                onOpenBill = { nav.go(Routes.billDetail(it)) },
                                onShareBill = { id ->
                                    scope.launch {
                                        val b = repo.bill(id) ?: return@launch
                                        val f = withContext(Dispatchers.IO) { runCatching { PdfGenerator.bill(context, repo.data.value, b) }.getOrNull() }
                                        if (f != null) Share.sharePdf(context, f, whatsapp = true) else Toast.makeText(context, "Couldn't make the PDF. Try again.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onOpenBooking = { nav.go(Routes.bookingDetail(it)) },
                                onOpenClient = { nav.go(Routes.clientDetail(it)) },
                            )
                            is Msg.Confirm -> ConfirmCard(
                                m, data.clients,
                                onCancel = { replace(m.id, m.copy(state = CardState.CANCELLED)); push { Msg.Bot(it, "Okay, nothing saved.") } },
                                onSave = { cmd, phone ->
                                    val r = execute(repo, cmd, phone, context)
                                    replace(m.id, m.copy(cmd = cmd, state = CardState.DONE))
                                    push { Msg.Result(it, r) }
                                    if (r !is ActionResult.Failed) burst = "Saved"
                                },
                            )
                        }
                    }
                }
            }
        }
        SuccessBurst(burst ?: "", visible = burst != null) { burst = null }
    }
}

private fun answer(id: Int, q: ParsedCommand.Query, d: com.lincyapps.studioledger.data.AppData, today: Long): Msg {
    fun evLines(from: Long, to: Long) = AssistantQueries.events(d, from, to).map { e ->
        "${if (from != to) Dates.short(e.date) + " · " else ""}${Dates.time(e.startMin).ifBlank { "All day" }}" to "${e.clientName} · ${e.occasion}${if (e.venue.isNotBlank()) " · " + e.venue else ""}"
    }
    return when (q.kind) {
        QueryKind.TODAY -> evLines(today, today).let { Msg.Answer(id, "Today", it.ifEmpty { listOf("" to "Nothing booked today.") }) }
        QueryKind.TOMORROW -> evLines(today + 1, today + 1).let { Msg.Answer(id, "Tomorrow", it.ifEmpty { listOf("" to "Nothing booked tomorrow.") }) }
        QueryKind.WEEK -> evLines(today, today + 6).let { Msg.Answer(id, "Next 7 days", it.ifEmpty { listOf("" to "Nothing booked this week.") }) }
        QueryKind.DATE -> (q.date ?: today).let { day -> evLines(day, day).let { Msg.Answer(id, Dates.format(day), it.ifEmpty { listOf("" to "Nothing booked that day.") }) } }
        QueryKind.NEXT_BOOKING -> AssistantQueries.nextEvent(d, today)?.let { e ->
            Msg.Answer(id, "Next booking", listOf(Dates.format(e.date) + " · " + Dates.time(e.startMin).ifBlank { "All day" } to "${e.clientName} · ${e.occasion}"))
        } ?: Msg.Answer(id, "Next booking", listOf("" to "No bookings coming up."))
        QueryKind.DUES -> AssistantQueries.dues(d).let { rows ->
            Msg.Answer(id, "Waiting for payment", rows.map { "${it.clientName} · ${it.number}" to Money.format(it.balance) }.ifEmpty { listOf("" to "Everyone has paid.") },
                total = if (rows.isNotEmpty()) Money.format(rows.sumOf { it.balance }) else null)
        }
        QueryKind.CLIENT_DUES -> {
            val c = (q.client as? ClientRef.Existing)
            val rows = if (c != null) AssistantQueries.dues(d, c.id) else emptyList()
            Msg.Answer(id, c?.name ?: "Client", rows.map { (it.number ?: "Bill") to Money.format(it.balance) }.ifEmpty { listOf("" to "Nothing due.") },
                total = if (rows.isNotEmpty()) Money.format(rows.sumOf { it.balance }) else null)
        }
        QueryKind.MONTH_INCOME -> AssistantQueries.month(d, today).let { s ->
            Msg.Answer(id, "This month", listOf("Received" to Money.format(s.received), "Billed" to Money.format(s.billed), "Spent" to Money.format(s.spent)), total = "Profit " + Money.format(s.profit))
        }
    }
}

private fun execute(repo: com.lincyapps.studioledger.data.Repository, cmd: ParsedCommand, phone: String?, context: android.content.Context): ActionResult = when (cmd) {
    is ParsedCommand.NewBill -> AssistantActions.resolveClient(repo, cmd.client, phone)?.let { AssistantActions.bill(repo, cmd, it) } ?: ActionResult.Failed("Pick the client first.")
    is ParsedCommand.NewBooking -> AssistantActions.resolveClient(repo, cmd.client, phone)?.let { AssistantActions.booking(repo, cmd, it) } ?: ActionResult.Failed("Pick the client first.")
    is ParsedCommand.AddClient -> AssistantActions.addClient(repo, cmd.copy(phone = phone ?: cmd.phone))
    is ParsedCommand.RecordPayment -> (cmd.client as? ClientRef.Existing)?.let { repo.client(it.id) }?.let { AssistantActions.payment(repo, cmd, it) } ?: ActionResult.Failed("Pick a saved client first.")
    is ParsedCommand.AddService -> AssistantActions.service(repo, cmd)
    is ParsedCommand.AddExpense -> AssistantActions.expense(repo, cmd)
    is ParsedCommand.Remind -> {
        val c = (cmd.client as? ClientRef.Existing)?.let { repo.client(it.id) }
        val bill = c?.let { AssistantQueries.oldestOpenInvoice(repo.data.value, it.id) }
        when {
            c == null -> ActionResult.Failed("Pick a saved client first.")
            bill == null -> ActionResult.Failed("${c.name} has nothing due.")
            else -> { Share.whatsappText(context, c.phone, WhatsAppText.balanceReminder(repo.data.value, bill)); ActionResult.Done("Opened WhatsApp with a reminder for ${c.name}.") }
        }
    }
    else -> ActionResult.Failed("Nothing to save.")
}

// ------------------------------------------------------------------ cards

@Composable
private fun UserBubble(text: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(
            Modifier.widthIn(max = Studio.space.maxContent * 0.4f).clip(RoundedCornerShape(Studio.radius.card, Studio.radius.card, Studio.radius.tile / 3, Studio.radius.card))
                .background(Gradients.hero).padding(horizontal = Studio.space.md, vertical = Studio.space.sm),
        ) { Text(text, style = MaterialTheme.typography.bodyLarge, color = Gradients.onHero) }
    }
}

@Composable
private fun BotCard(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card).padding(Studio.space.md)) {
        Column { content() }
    }
}

@Composable
private fun AnswerCard(m: Msg.Answer) {
    BotCard {
        Text(m.title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(Studio.space.xs))
        m.lines.forEach { (a, b) ->
            Row(Modifier.fillMaxWidth().padding(vertical = Studio.space.xxs)) {
                if (a.isNotBlank()) Text(a, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(b, style = if (a.isNotBlank()) Studio.type.moneyS else MaterialTheme.typography.bodyMedium, modifier = if (a.isBlank()) Modifier.weight(1f) else Modifier)
            }
        }
        if (m.total != null) {
            Spacer(Modifier.height(Studio.space.xs))
            Text(m.total, style = Studio.type.figureM, color = Studio.colors.figure)
        }
    }
}

@Composable
private fun ResultCard(r: ActionResult, onOpenBill: (String) -> Unit, onShareBill: (String) -> Unit, onOpenBooking: (String) -> Unit, onOpenClient: (String) -> Unit) {
    BotCard {
        Text(r.message, style = MaterialTheme.typography.bodyLarge, color = if (r is ActionResult.Failed) Studio.colors.owed else MaterialTheme.colorScheme.onSurface)
        when (r) {
            is ActionResult.BillDone -> Row(Modifier.padding(top = Studio.space.xs), horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                OutlinedButton(onClick = { onOpenBill(r.billId) }) { Text("Open bill") }
                Button(onClick = { onShareBill(r.billId) }) { Text("Send PDF") }
            }
            is ActionResult.BookingDone -> TextButton(onClick = { onOpenBooking(r.bookingId) }) { Text("Open booking") }
            is ActionResult.ClientDone -> TextButton(onClick = { onOpenClient(r.clientId) }) { Text("Open client") }
            else -> {}
        }
    }
}

/** Editable summary of what the parser understood. Nothing is saved until "Save". */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ConfirmCard(m: Msg.Confirm, clients: List<com.lincyapps.studioledger.data.Client>, onCancel: () -> Unit, onSave: (ParsedCommand, String?) -> Unit) {
    var cmd by remember(m.id) { mutableStateOf(m.cmd) }
    var phone by remember(m.id) {
        mutableStateOf(
            when (val c = m.cmd) {
                is ParsedCommand.NewBill -> (c.client as? ClientRef.New)?.phone
                is ParsedCommand.NewBooking -> (c.client as? ClientRef.New)?.phone
                is ParsedCommand.AddClient -> c.phone
                else -> null
            }.orEmpty(),
        )
    }
    val open = m.state == CardState.OPEN
    BotCard {
        Text(titleOf(cmd), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(Studio.space.xs))
        if (!open) {
            Text(if (m.state == CardState.DONE) "Saved" else "Cancelled", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@BotCard
        }
        // client
        val ref: ClientRef? = when (val c = cmd) {
            is ParsedCommand.NewBill -> c.client; is ParsedCommand.NewBooking -> c.client
            is ParsedCommand.RecordPayment -> c.client; is ParsedCommand.Remind -> c.client; else -> null
        }
        fun setRef(r: ClientRef) {
            cmd = when (val c = cmd) {
                is ParsedCommand.NewBill -> c.copy(client = r); is ParsedCommand.NewBooking -> c.copy(client = r)
                is ParsedCommand.RecordPayment -> c.copy(client = r); is ParsedCommand.Remind -> c.copy(client = r); else -> c
            }
        }
        val needsClient = cmd is ParsedCommand.NewBill || cmd is ParsedCommand.NewBooking || cmd is ParsedCommand.RecordPayment || cmd is ParsedCommand.Remind
        if (needsClient) {
            when (ref) {
                is ClientRef.Existing -> Line("Client", ref.name)
                is ClientRef.New -> {
                    Line("New client", ref.name)
                    Field(phone, { phone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' } }, "Phone (optional)", keyboard = KeyboardType.Phone)
                }
                is ClientRef.Ambiguous -> {
                    Text("Which ${ref.heard}?", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                        ref.candidates.forEach { c -> FilterChip(selected = false, onClick = { setRef(ClientRef.Existing(c.id, c.name)) }, label = { Text(c.name + if (c.phone.isNotBlank()) " · " + c.phone.takeLast(4) else "") }) }
                    }
                }
                null -> {
                    Text("Which client?", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                        clients.sortedByDescending { it.createdAt }.take(6).forEach { c -> FilterChip(selected = false, onClick = { setRef(ClientRef.Existing(c.id, c.name)) }, label = { Text(c.name) }) }
                    }
                }
            }
            Spacer(Modifier.height(Studio.space.xs))
        }
        when (val c = cmd) {
            is ParsedCommand.NewBill -> {
                c.items.forEachIndexed { i, it ->
                    ItemEditor(it) { upd -> cmd = c.copy(items = c.items.toMutableList().also { l -> l[i] = upd }) }
                }
                c.discount?.let { Line("Discount", if (it.percent) Money.bpToText(it.value) + "%" else Money.format(it.value)) }
                Line("Total", Money.format(AssistantQueries.draftTotal(c)), strong = true)
                if (!c.quotation) MoneyField(c.advancePaise ?: 0, { v -> cmd = c.copy(advancePaise = v.takeIf { it > 0 }) }, "Advance received now")
                if (!c.quotation && (c.advancePaise ?: 0) > 0) MethodChips(c.method) { cmd = c.copy(method = it) }
            }
            is ParsedCommand.NewBooking -> {
                DateField(c.date, { cmd = c.copy(date = it) }, "Date")
                Spacer(Modifier.height(Studio.space.xs))
                TimeField(c.startMin, { cmd = c.copy(startMin = it) }, "Start time")
                Spacer(Modifier.height(Studio.space.xs))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                    OCCASIONS.forEach { o -> FilterChip(selected = c.occasion == o, onClick = { cmd = c.copy(occasion = o) }, label = { Text(o) }) }
                }
                Field(c.serviceText.orEmpty(), { cmd = c.copy(serviceText = it) }, "Service / package")
                Spacer(Modifier.height(Studio.space.xs))
                MoneyField(c.ratePaise ?: 0, { v -> cmd = c.copy(ratePaise = v.takeIf { it > 0 }) }, "Price")
                Spacer(Modifier.height(Studio.space.xs))
                MoneyField(c.advancePaise ?: 0, { v -> cmd = c.copy(advancePaise = v.takeIf { it > 0 }) }, "Advance received now")
                if ((c.advancePaise ?: 0) > 0) MethodChips(c.method) { cmd = c.copy(method = it) }
                if (!c.venue.isNullOrBlank()) Line("Venue", c.venue)
            }
            is ParsedCommand.AddClient -> {
                Field(c.name, { cmd = c.copy(name = it) }, "Name")
                Spacer(Modifier.height(Studio.space.xs))
                Field(phone, { phone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' } }, "Phone", keyboard = KeyboardType.Phone)
                Spacer(Modifier.height(Studio.space.xs))
                Field(c.area.orEmpty(), { cmd = c.copy(area = it) }, "Area / city")
            }
            is ParsedCommand.RecordPayment -> {
                MoneyField(c.amountPaise ?: 0, { v -> cmd = c.copy(amountPaise = v.takeIf { it > 0 }) }, "Amount received")
                MethodChips(c.method) { cmd = c.copy(method = it) }
            }
            is ParsedCommand.AddService -> {
                Field(c.name, { cmd = c.copy(name = it) }, "Name")
                Spacer(Modifier.height(Studio.space.xs))
                MoneyField(c.ratePaise ?: 0, { v -> cmd = c.copy(ratePaise = v) }, "Price")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                    (SERVICE_CATEGORIES + "Add-ons").forEach { cat -> FilterChip(selected = c.category == cat, onClick = { cmd = c.copy(category = cat, isAddOn = cat == "Add-ons") }, label = { Text(cat) }) }
                }
            }
            is ParsedCommand.AddExpense -> {
                MoneyField(c.amountPaise ?: 0, { v -> cmd = c.copy(amountPaise = v.takeIf { it > 0 }) }, "Amount spent")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                    ExpenseCategory.entries.forEach { cat -> FilterChip(selected = c.category == cat, onClick = { cmd = c.copy(category = cat) }, label = { Text(cat.label) }) }
                }
                Field(c.note, { cmd = c.copy(note = it) }, "Note")
            }
            is ParsedCommand.Remind -> Text("I'll open WhatsApp with a payment reminder. You press send.", style = MaterialTheme.typography.bodyMedium)
            else -> {}
        }
        Spacer(Modifier.height(Studio.space.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
            Button(
                onClick = { onSave(cmd, phone.ifBlank { null }) },
                enabled = !(needsClient && (ref == null || ref is ClientRef.Ambiguous)),
                colors = ButtonDefaults.buttonColors(),
                modifier = Modifier.semantics { contentDescription = "Save ${titleOf(cmd).lowercase()}" },
            ) { Text(if (cmd is ParsedCommand.Remind) "Open WhatsApp" else "Save") }
            TextButton(onClick = onCancel) { Text("Cancel") }
        }
    }
}

private fun titleOf(c: ParsedCommand): String = when (c) {
    is ParsedCommand.NewBill -> if (c.quotation) "New quotation" else "New bill"
    is ParsedCommand.NewBooking -> "New booking"
    is ParsedCommand.AddClient -> "New client"
    is ParsedCommand.RecordPayment -> "Record payment"
    is ParsedCommand.AddService -> if (c.isAddOn) "New add-on" else "New service"
    is ParsedCommand.AddExpense -> "New expense"
    is ParsedCommand.Remind -> "Payment reminder"
    else -> "Check this"
}

@Composable
private fun Line(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = Studio.space.xxs), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = if (strong) Studio.type.figureM else Studio.type.moneyS)
    }
}

@Composable
private fun ItemEditor(it: ItemDraft, onChange: (ItemDraft) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = Studio.space.xxs)) {
        Text(it.desc, style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange(it.copy(qty = (it.qty - 1).coerceAtLeast(1))) }) { Text("−", style = MaterialTheme.typography.titleLarge) }
            Text("${it.qty}", style = Studio.type.moneyS, modifier = Modifier.semantics { contentDescription = "Quantity ${it.qty}" })
            IconButton(onClick = { onChange(it.copy(qty = (it.qty + 1).coerceAtMost(999))) }) { Text("+", style = MaterialTheme.typography.titleLarge) }
            Spacer(Modifier.width(Studio.space.xs))
            MoneyField(it.ratePaise ?: 0, { v -> onChange(it.copy(ratePaise = v)) }, "Rate", Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun MethodChips(selected: PayMethod?, onPick: (PayMethod) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
        PayMethod.entries.forEach { m -> FilterChip(selected = (selected ?: PayMethod.UPI) == m, onClick = { onPick(m) }, label = { Text(m.label) }) }
    }
}
