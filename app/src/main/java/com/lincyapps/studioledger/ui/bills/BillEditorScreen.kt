package com.lincyapps.studioledger.ui.bills

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.widthIn
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.BillLine
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.OCCASIONS
import com.lincyapps.studioledger.data.PayKind
import com.lincyapps.studioledger.data.PayMethod
import com.lincyapps.studioledger.data.Payment
import com.lincyapps.studioledger.data.ServiceItem
import com.lincyapps.studioledger.data.ServicePackage
import com.lincyapps.studioledger.data.UPI_APPS
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.bills.editor.CatalogueSheet
import com.lincyapps.studioledger.ui.bills.editor.DiscountEditor
import com.lincyapps.studioledger.ui.bills.editor.EditorSection
import com.lincyapps.studioledger.ui.bills.editor.InfoBanner
import com.lincyapps.studioledger.ui.bills.editor.LineItemCard
import com.lincyapps.studioledger.ui.bills.editor.SwitchRow
import com.lincyapps.studioledger.ui.bills.editor.TotalRow
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ClientPickerSheet
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.DateField
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.components.SpotIllustration
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.components.reducedMotion
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Depth
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg
import com.lincyapps.studioledger.ui.theme.isNight
import kotlinx.coroutines.launch

private val GST_RATES = listOf(0, 5, 12, 18, 28)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BillEditorScreen(nav: NavHostController, billId: String?, type: BillType, clientId: String?) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    // ---- working copy ----
    val existing = remember(billId) { repo.bill(billId) }
    val original = remember(billId) { existing ?: repo.blankBill(type, clientId ?: "") }
    var bill by remember(billId) { mutableStateOf(original) }
    val isNew = existing == null
    val billType = bill.type
    val isInvoice = billType == BillType.INVOICE
    val docName = if (isInvoice) "invoice" else "quotation"
    val isDraft = bill.status == BillStatus.DRAFT
    val readOnly = bill.status == BillStatus.VOID

    // "Payment received now" — new invoices only.
    val allowPayNow = isNew && isInvoice
    var payNow by remember(billId) { mutableLongStateOf(0L) }
    var payMethod by remember(billId) { mutableStateOf(PayMethod.UPI) }
    var payUpiApp by remember(billId) { mutableStateOf<String?>(null) }
    var payFieldKey by remember { mutableIntStateOf(0) }

    // UI state
    var showClientPicker by remember { mutableStateOf(false) }
    var showCatalogue by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }
    var errors by remember { mutableStateOf<List<String>>(emptyList()) }
    var showErrors by remember { mutableStateOf(false) }
    var focusLineId by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val dirty = bill != original || payNow > 0L
    val businessState = data.profile.stateCode
    val totals = remember(bill, businessState) { BillCalculator.compute(bill, businessState) }
    val client: Client? = data.clients.firstOrNull { it.id == bill.clientId }
    val previewNumber = remember(billType, data.settings) { repo.previewNextNumber(billType) }

    fun leave() { focusManager.clearFocus(); nav.popBackStack() }
    BackHandler(enabled = dirty && !busy) { showDiscard = true }

    // ---- line operations ----
    fun setLines(lines: List<BillLine>) { bill = bill.copy(lines = lines) }
    fun updateLine(l: BillLine) { setLines(bill.lines.map { if (it.id == l.id) l else it }) }
    fun move(from: Int, to: Int) {
        if (to !in bill.lines.indices) return
        val m = bill.lines.toMutableList(); val x = m.removeAt(from); m.add(to, x); setLines(m)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    fun deleteLine(l: BillLine) {
        val idx = bill.lines.indexOfFirst { it.id == l.id }
        if (idx < 0) return
        setLines(bill.lines.filterNot { it.id == l.id })
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        focusManager.clearFocus()
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val label = l.description.ifBlank { "Item" }
            val r = snackbar.showSnackbar("Removed \"$label\"", actionLabel = "Undo", withDismissAction = true, duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed && bill.lines.none { it.id == l.id }) {
                val m = bill.lines.toMutableList(); m.add(idx.coerceAtMost(m.size), l); setLines(m)
            }
        }
    }
    fun addService(s: ServiceItem) {
        val ex = bill.lines.firstOrNull { it.serviceId == s.id }
        setLines(
            if (ex != null) bill.lines.map { if (it.id == ex.id) it.copy(qty = (it.qty + 1).coerceAtMost(999)) else it }
            else bill.lines + BillLine(id = newId(), description = s.name, serviceId = s.id, ratePaise = s.ratePaise, qty = 1),
        )
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    fun addPackage(p: ServicePackage) {
        val ex = bill.lines.firstOrNull { it.serviceId == p.id }
        if (ex != null) {
            setLines(bill.lines.map { if (it.id == ex.id) it.copy(qty = (it.qty + 1).coerceAtMost(999)) else it })
        } else {
            val names = data.services.associate { it.id to it.name }
            val inc = p.components.mapNotNull { c -> names[c.serviceId]?.let { if (c.qty > 1) "$it ×${c.qty}" else it } }
            val sub = if (inc.isNotEmpty()) "Includes: " + inc.joinToString(", ") else p.description
            setLines(bill.lines + BillLine(id = newId(), description = p.name, subText = sub, serviceId = p.id, ratePaise = p.ratePaise, qty = 1))
        }
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    fun addCustom() {
        val l = BillLine(id = newId(), description = "")
        setLines(bill.lines + l)
        focusLineId = l.id
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    // ---- save / issue ----
    fun collectErrors(forIssue: Boolean): List<String> {
        val errs = mutableListOf<String>()
        if (bill.clientId.isBlank() || client == null) errs += "Choose a client for this $docName."
        if (forIssue) {
            errs += BillCalculator.validate(bill, businessState)
            val due = bill.dueDate
            if (due != null && due < bill.issueDate) errs += if (isInvoice) "Due date is before the invoice date. Pick a later due date." else "Valid-until date is before the quote date. Pick a later date."
            if (allowPayNow && payNow > 0 && payNow > totals.balance) errs += "Payment received now (${Money.format(payNow)}) is more than the amount due (${Money.format(totals.balance.coerceAtLeast(0))})."
        }
        return errs.distinct()
    }

    fun finish(id: String, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        focusManager.clearFocus()
        nav.popBackStack()
        nav.go(Routes.billDetail(id))
    }

    fun saveDraft() {
        val errs = collectErrors(forIssue = false)
        if (errs.isNotEmpty()) { errors = errs; return }
        busy = true
        val cleaned = bill.copy(lines = bill.lines.filterNot { it.description.isBlank() && it.ratePaise == 0L })
        repo.saveBill(cleaned)
        val msg = if (cleaned.status == BillStatus.DRAFT) "Draft saved" else "Changes saved"
        finish(cleaned.id, msg)
    }

    fun issue() {
        showErrors = true
        val errs = collectErrors(forIssue = true)
        if (errs.isNotEmpty()) {
            errors = errs
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        busy = true
        val out = if (bill.status == BillStatus.DRAFT) repo.issueBill(bill) else { repo.saveBill(bill); bill }
        if (allowPayNow && payNow > 0) {
            val kind = if (payNow >= totals.balance) PayKind.FINAL else PayKind.ADVANCE
            repo.addPayment(
                out.id,
                Payment(
                    id = newId(), date = Dates.today(), amountPaise = payNow, kind = kind, method = payMethod,
                    upiApp = if (payMethod == PayMethod.UPI) payUpiApp else null,
                ),
            )
        }
        val number = out.number ?: ""
        val msg = if (isDraft) "${if (isInvoice) "Invoice" else "Quotation"} $number issued" else "$number updated"
        finish(out.id, msg.trim())
    }

    // ---------------- add-ons & early start ----------------
    val categories = remember(data.services) { data.services.associate { it.id to it.category } }
    val addOns = remember(data.services) {
        data.services.filter { it.isAddOn && it.active }.sortedWith(compareBy({ it.sortOrder }, { it.name.lowercase() }))
    }
    val earlyBefore = data.settings.earlyMorningBeforeMin
    val booking = data.bookings.firstOrNull { it.id == bill.bookingId }
    // Early start is only a hint: the fee is never added automatically.
    val earlyStart = remember(bill.lines, booking, earlyBefore) {
        val fromBooking = booking?.events?.any { e -> e.startMin != null && e.startMin < earlyBefore } == true
        fromBooking || bill.lines.any { l -> parseClock(l.subText)?.let { it < earlyBefore } == true }
    }
    val earlyAddOn = addOns.firstOrNull { it.name.contains("early", ignoreCase = true) }
    val showEarlyHint = earlyStart && earlyAddOn != null && bill.lines.none { it.serviceId == earlyAddOn.id }

    // ---------------- UI ----------------
    val title = when {
        !isNew && !isDraft -> "Edit ${bill.number ?: docName}"
        !isNew -> "Edit draft $docName"
        isInvoice -> "New invoice"
        else -> "New quote"
    }
    val gap = Studio.space.sm

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { BackTopBar(title, onBack = { if (dirty) showDiscard = true else leave() }) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            EditorBottomBar(
                grandTotal = totals.grandTotal,
                balance = if (isInvoice) (totals.balance - (if (allowPayNow) payNow else 0L)) else null,
                paidSoFar = if (isInvoice) totals.paidTotal + (if (allowPayNow) payNow else 0L) else 0L,
                isDraft = isDraft,
                enabled = !readOnly && !busy,
                docName = docName,
                onSaveDraft = ::saveDraft,
                onIssue = ::issue,
            )
        },
    ) { pad ->
        // Index of the first line item in the lazy list (keep in sync with header items below).
        val showBanner = !isNew && !isDraft
        val showAddOns = addOns.isNotEmpty() && !readOnly
        val linesStart = (if (showBanner) 1 else 0) + 4 + (if (showAddOns) 1 else 0)

        LaunchedEffect(focusLineId) {
            val id = focusLineId ?: return@LaunchedEffect
            val i = bill.lines.indexOfFirst { it.id == id }
            if (i >= 0) listState.animateScrollToItem(linesStart + i)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().consumeWindowInsets(pad).imePadding(),
            contentPadding = PaddingValues(
                start = Studio.space.gutter, end = Studio.space.gutter,
                top = pad.calculateTopPadding() + Studio.space.xxs, bottom = pad.calculateBottomPadding() + Studio.space.xxxl,
            ),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            if (showBanner) item(key = "banner") {
                when (bill.status) {
                    BillStatus.VOID -> InfoBanner("This $docName is void and can't be changed.", color = Studio.colors.owed)
                    BillStatus.CONVERTED -> InfoBanner("This quote was turned into an invoice. Changes here won't update the invoice.", color = Studio.colors.partial)
                    else -> InfoBanner("Editing an issued $docName keeps its number ${bill.number.orEmpty()}.")
                }
            }

            // 1. Header
            item(key = "header") {
                Row(Modifier.fillMaxWidth().padding(horizontal = Studio.space.xxs), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (isInvoice) "Invoice" else "Quote", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        // One line that shrinks: a wrapped number would split the financial year ("2026-" / "27").
                        FitText(bill.number ?: previewNumber, MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                        if (bill.number == null) Text("Number is given when you issue", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (bill.lines.isNotEmpty()) {
                        Spacer(Modifier.width(Studio.space.xs))
                        Text(plural(bill.lines.size, "item"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                    }
                }
            }

            // 2. Client
            item(key = "client") {
                ClientCard(client, error = showErrors && client == null, enabled = !readOnly) { showClientPicker = true }
            }

            // 3. Details
            item(key = "details") {
                EditorSection(title = "Details") {
                    // Side by side normally; stacked at 320 dp / big text so "19 Dec 2026" never wraps mid-date.
                    PairRow(
                        first = { m -> DateField(bill.issueDate, { it?.let { d -> bill = bill.copy(issueDate = d) } }, if (isInvoice) "Invoice date" else "Quote date", m) },
                        second = { m ->
                            DateField(
                                bill.dueDate, { bill = bill.copy(dueDate = it) },
                                if (isInvoice) "Due date" else "Valid until",
                                m, clearable = true,
                            )
                        },
                    )
                    Spacer(Modifier.height(Studio.space.sm))
                    Field(bill.title, { bill = bill.copy(title = it) }, "Occasion or title", placeholder = "e.g. Bridal – Priya & Arjun")
                    Spacer(Modifier.height(Studio.space.xs))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                        items(OCCASIONS, key = { it }) { o ->
                            val acc = Accents.occasion(o)
                            val on = bill.title.equals(o, true)
                            FilterChip(
                                selected = on,
                                onClick = { bill = bill.copy(title = if (on) "" else o) },
                                label = { Text(o) },
                                shape = RoundedCornerShape(Studio.radius.pill),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = acc.bg(), labelColor = acc.fg(),
                                    selectedContainerColor = acc.fg(), selectedLabelColor = Studio.colors.card,
                                ),
                                border = null,
                            )
                        }
                    }
                    Spacer(Modifier.height(Studio.space.sm))
                    Field(
                        bill.location, { bill = bill.copy(location = it) }, "Location (printed on the bill)",
                        placeholder = "Venue or client's area", singleLine = false,
                    )
                    Spacer(Modifier.height(Studio.space.sm))
                    PairRow(
                        first = { m -> com.lincyapps.studioledger.ui.components.TimeField(bill.startMin, { bill = bill.copy(startMin = it) }, "Start getting ready", m) },
                        second = { m -> com.lincyapps.studioledger.ui.components.TimeField(bill.readyByMin, { bill = bill.copy(readyByMin = it) }, "Ready by", m) },
                    )
                }
            }

            // 4. Items header
            item(key = "items-header") {
                BillSectionTitle(
                    "Items", modifier = Modifier.padding(horizontal = Studio.space.xxs),
                    meta = if (bill.lines.isNotEmpty()) "Subtotal ${Money.format(totals.subtotal)}" else null,
                )
            }

            // 4b. Add-ons: one tap adds the line (or +1 qty). Never added automatically.
            if (showAddOns) item(key = "addons") {
                Column {
                    if (showEarlyHint && earlyAddOn != null) {
                        Text(
                            "Starts before ${Dates.time(earlyBefore)}. Tap ${earlyAddOn.name} to add the fee.",
                            style = MaterialTheme.typography.bodySmall, color = Studio.colors.partial,
                            modifier = Modifier.padding(start = Studio.space.xxs, bottom = Studio.space.xxs),
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                        items(addOns, key = { it.id }) { s ->
                            val qty = bill.lines.filter { it.serviceId == s.id }.sumOf { it.qty }
                            AddOnChip(
                                name = s.name, rate = s.ratePaise, qty = qty,
                                highlight = showEarlyHint && s.id == earlyAddOn?.id,
                                onClick = { addService(s) },
                            )
                        }
                    }
                }
            }

            // 5. Lines
            itemsIndexed(bill.lines, key = { _, l -> l.id }) { i, l ->
                LineItemCard(
                    index = i, count = bill.lines.size, line = l,
                    showErrors = showErrors,
                    requestFocus = focusLineId == l.id,
                    onFocusHandled = { focusLineId = null },
                    onChange = ::updateLine,
                    onDelete = { deleteLine(l) },
                    onMoveUp = { move(i, i - 1) },
                    onMoveDown = { move(i, i + 1) },
                    category = l.serviceId?.let { categories[it] ?: if (data.packages.any { p -> p.id == it }) "Makeup" else null },
                    modifier = Modifier.animateItem().staggerIn(i, l.id),
                )
            }

            if (bill.lines.isEmpty()) item(key = "items-empty") {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card).padding(Studio.space.lg).animateItem(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SpotIllustration(Icons.Outlined.Inventory2, Accents.sindoor, size = Studio.size.chart / 2)
                    Spacer(Modifier.height(Studio.space.xs))
                    Text("No items yet", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        if (showErrors) "Add at least one item to issue this $docName." else "Pick services from your list or add your own.",
                        style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                        color = if (showErrors) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 6. Add buttons
            item(key = "add") {
                PairRow(
                    first = { m ->
                        FilledTonalButton(onClick = { focusManager.clearFocus(); showCatalogue = true }, enabled = !readOnly, modifier = m.heightIn(min = Studio.space.touch)) {
                            Icon(Icons.Outlined.PostAdd, null, modifier = Modifier.size(Studio.size.iconSmall))
                            Spacer(Modifier.width(Studio.space.xs))
                            Text("Add service", textAlign = TextAlign.Center)
                        }
                    },
                    second = { m ->
                        OutlinedButton(onClick = ::addCustom, enabled = !readOnly, modifier = m.heightIn(min = Studio.space.touch)) {
                            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(Studio.size.iconSmall))
                            Spacer(Modifier.width(Studio.space.xs))
                            Text("Custom item", textAlign = TextAlign.Center)
                        }
                    },
                )
            }

            // 7. Bill discount
            item(key = "discount") {
                EditorSection(title = "Bill discount") {
                    DiscountEditor(
                        mode = bill.discountMode, value = bill.discountValue,
                        onChange = { m, v -> bill = bill.copy(discountMode = m, discountValue = v) },
                        maxFlat = totals.subtotal,
                    )
                    if (totals.billDiscount > 0) {
                        Spacer(Modifier.height(Studio.space.xs))
                        Text("Saves ${Money.format(totals.billDiscount)} on the subtotal", style = MaterialTheme.typography.bodySmall, color = Studio.colors.paid)
                    }
                }
            }

            // 8. Tax
            item(key = "tax") {
                EditorSection(title = "Tax") {
                    SwitchRow("Charge GST", bill.gstEnabled, { bill = bill.copy(gstEnabled = it) }, subtitle = if (bill.gstEnabled) null else "Turn on if you're GST registered")
                    if (bill.gstEnabled) {
                        Spacer(Modifier.height(Studio.space.xs))
                        Text("Rate", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(Studio.space.xxs))
                        ChoiceChips(
                            options = GST_RATES,
                            selected = GST_RATES.firstOrNull { it * 100 == bill.gstRateBp },
                            label = { "$it%" },
                            onSelect = { bill = bill.copy(gstRateBp = it * 100) },
                        )
                        SwitchRow(
                            "Prices include GST", bill.gstInclusive, { bill = bill.copy(gstInclusive = it) },
                            subtitle = if (bill.gstInclusive) "Tax is taken out of the item rates" else "Tax is added on top of the item rates",
                        )
                        Spacer(Modifier.height(Studio.space.xs))
                        PlaceOfSupplyField(bill.placeOfSupplyStateCode) { bill = bill.copy(placeOfSupplyStateCode = it) }
                        Spacer(Modifier.height(Studio.space.xs))
                        InfoBanner(gstNote(bill.gstRateBp, businessState, bill.placeOfSupplyStateCode, totals.intraState))
                    }
                }
            }

            // 9. Payment received now (new invoices)
            if (allowPayNow) item(key = "paynow") {
                EditorSection(title = "Payment received now") {
                    Text("Optional. Saved with a receipt number when you issue.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Studio.space.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        key(payFieldKey) { MoneyField(payNow, { payNow = it }, "Amount received", Modifier.weight(1f)) }
                        if (totals.balance > 0) {
                            Spacer(Modifier.width(Studio.space.xs))
                            TextButton(onClick = { payNow = totals.balance; payFieldKey++ }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Full amount", maxLines = 2, textAlign = TextAlign.Center) }
                        }
                    }
                    if (payNow > 0 && payNow > totals.balance) {
                        Text("More than the amount due. Lower it to ${Money.format(totals.balance.coerceAtLeast(0))} or less.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = Studio.space.sm, top = Studio.space.xxs))
                    }
                    if (payNow > 0) {
                        Spacer(Modifier.height(Studio.space.sm))
                        ChoiceChips(PayMethod.entries, payMethod, { it.label }, { payMethod = it })
                        if (payMethod == PayMethod.UPI) {
                            Spacer(Modifier.height(Studio.space.xxs))
                            ChoiceChips(UPI_APPS, payUpiApp, { it }, { payUpiApp = if (payUpiApp == it) null else it })
                        }
                    }
                }
            }

            // 10. Summary
            if (bill.lines.isNotEmpty()) item(key = "summary") {
                EditorSection(title = "Summary") {
                    TotalRow("Items total", Money.format(totals.grossTotal))
                    if (totals.lineDiscountTotal > 0) TotalRow("Item discounts", "−" + Money.format(totals.lineDiscountTotal), color = Studio.colors.paid)
                    if (totals.billDiscount > 0) TotalRow("Bill discount", "−" + Money.format(totals.billDiscount), color = Studio.colors.paid)
                    if (bill.gstEnabled && totals.tax > 0) {
                        TotalRow("Taxable value", Money.format(totals.taxable))
                        val half = Money.bpToText(bill.gstRateBp.toLong() / 2)
                        if (totals.intraState) {
                            TotalRow("CGST $half%", Money.format(totals.cgst))
                            TotalRow("SGST $half%", Money.format(totals.sgst))
                        } else TotalRow("IGST ${Money.bpToText(bill.gstRateBp.toLong())}%", Money.format(totals.igst))
                    }
                    if (totals.roundOff != 0L) TotalRow("Round off", (if (totals.roundOff > 0) "+" else "−") + Money.format(kotlin.math.abs(totals.roundOff), alwaysDecimals = true))
                    HorizontalDivider(Modifier.padding(vertical = Studio.space.xs), color = Studio.colors.rule)
                    TotalRow("Grand total", Money.format(totals.grandTotal), strong = true)
                    if (isInvoice) {
                        if (totals.trialCredit > 0) TotalRow("Trial credit", "−" + Money.format(totals.trialCredit), color = Studio.colors.paid)
                        if (totals.paidExcludingTrial > 0) TotalRow("Paid", "−" + Money.format(totals.paidExcludingTrial), color = Studio.colors.paid)
                        if (allowPayNow && payNow > 0) TotalRow("Received now", "−" + Money.format(payNow), color = Studio.colors.paid)
                        val bal = totals.balance - (if (allowPayNow) payNow else 0L)
                        if (totals.paidTotal > 0 || payNow > 0) TotalRow("Balance", Money.format(bal), strong = true, color = if (bal > 0) Studio.colors.owed else Studio.colors.paid)
                    }
                    Spacer(Modifier.height(Studio.space.xs))
                    SwitchRow("Round off to nearest rupee", bill.roundOff, { bill = bill.copy(roundOff = it) })
                }
            } else item(key = "roundoff") {
                EditorSection { SwitchRow("Round off to nearest rupee", bill.roundOff, { bill = bill.copy(roundOff = it) }) }
            }

            // 11. Notes
            item(key = "notes") {
                EditorSection(title = "Notes") {
                    Field(bill.notes, { bill = bill.copy(notes = it) }, "Note for the client", singleLine = false, minLines = 2, placeholder = "Printed on the $docName")
                }
            }

            // 12. Terms with policy picker
            item(key = "terms") {
                EditorSection(
                    title = "Terms",
                    trailing = { TextButton(onClick = { focusManager.clearFocus(); nav.go(Routes.POLICIES) }) { Text("Edit policies") } },
                ) {
                    if (data.policies.isNotEmpty()) {
                        Text("Tap a policy to use its text", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(Studio.space.xxs))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                            data.policies.forEach { p ->
                                val on = bill.terms.trim() == p.text.trim()
                                FilterChip(
                                    selected = on,
                                    onClick = {
                                        bill = bill.copy(terms = p.text)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    label = { Text(p.title) },
                                    leadingIcon = if (on) ({ Icon(Icons.Outlined.Check, null, modifier = Modifier.size(Studio.size.iconSmall)) }) else null,
                                    shape = RoundedCornerShape(Studio.radius.pill),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Accents.plum.bg(), labelColor = Accents.plum.fg(),
                                        selectedContainerColor = Accents.plum.fg(), selectedLabelColor = Studio.colors.card,
                                        selectedLeadingIconColor = Studio.colors.card,
                                    ),
                                    border = null,
                                )
                            }
                        }
                        Spacer(Modifier.height(Studio.space.xs))
                    }
                    Field(bill.terms, { bill = bill.copy(terms = it) }, "Terms and conditions", singleLine = false, minLines = 3)
                    val defaultTerms = repo.defaultTermsFor(billType)
                    if (defaultTerms.isNotBlank() && bill.terms != defaultTerms) {
                        TextButton(onClick = { bill = bill.copy(terms = defaultTerms) }) { Text("Use default terms") }
                    }
                }
            }
        }
    }

    // ---------------- sheets & dialogs ----------------
    if (showClientPicker) {
        ClientPickerSheet(
            clients = data.clients,
            onDismiss = { showClientPicker = false },
            onPick = { c ->
                bill = bill.copy(
                    clientId = c.id, placeOfSupplyStateCode = c.stateCode,
                    location = bill.location.ifBlank { listOf(c.address, c.city).filter { it.isNotBlank() }.joinToString(", ") },
                )
                showClientPicker = false
            },
            onCreate = { name, phone ->
                val c = Client(id = newId(), name = name, phone = phone)
                repo.upsertClient(c)
                Toast.makeText(context, "Client added", Toast.LENGTH_SHORT).show()
                c
            },
        )
    }

    if (showCatalogue) {
        CatalogueSheet(
            services = data.services,
            packages = data.packages,
            lines = bill.lines,
            onDismiss = { showCatalogue = false },
            onAddService = ::addService,
            onAddPackage = ::addPackage,
        )
    }

    if (showDiscard) {
        ConfirmDialog(
            title = "Discard changes?",
            text = if (isNew) "This $docName isn't saved. Everything you entered will be lost." else "Your edits to this $docName will be lost.",
            confirm = "Discard",
            destructive = true,
            onDismiss = { showDiscard = false },
            onConfirm = { leave() },
        )
    }

    if (errors.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { errors = emptyList() },
            icon = { Icon(Icons.Outlined.ErrorOutline, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Almost there") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                    Text("Fix these first:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    errors.forEach { e ->
                        Row {
                            Text("•  ", color = MaterialTheme.colorScheme.error)
                            Text(e, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val needClient = client == null
                    errors = emptyList()
                    if (needClient) showClientPicker = true
                }) { Text(if (client == null) "Choose client" else "Got it") }
            },
            dismissButton = if (client == null) ({ TextButton(onClick = { errors = emptyList() }) { Text("Close") } }) else null,
        )
    }
}

// ---------------- pieces ----------------

/** "5:30 am", "5 AM", "05:30" (24h) → minutes from midnight, or null. */
private fun parseClock(text: String): Int? {
    if (text.isBlank()) return null
    val ampm = Regex("""\b(\d{1,2})(?::|\.)?(\d{2})?\s*([ap])\.?\s*m\b""", RegexOption.IGNORE_CASE).find(text)
    if (ampm != null) {
        val h = ampm.groupValues[1].toIntOrNull() ?: return null
        val m = ampm.groupValues[2].toIntOrNull() ?: 0
        if (h !in 1..12 || m !in 0..59) return null
        val pm = ampm.groupValues[3].equals("p", true)
        return ((h % 12) + if (pm) 12 else 0) * 60 + m
    }
    val h24 = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""").find(text) ?: return null
    return h24.groupValues[1].toInt() * 60 + h24.groupValues[2].toInt()
}

@Composable
private fun AddOnChip(name: String, rate: Long, qty: Int, highlight: Boolean, onClick: () -> Unit) {
    val acc = Accents.plum
    val on = qty > 0
    Row(
        Modifier.heightIn(min = Studio.space.touch).clip(RoundedCornerShape(Studio.radius.pill))
            .background(if (on) acc.fg() else if (highlight) Accents.haldi.bg() else acc.bg())
            .pressable(onClickLabel = "Add $name", onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = "$name, ${Money.format(rate)}" + if (on) ", $qty on bill. Tap to add one more." else ". Tap to add."
            }
            .padding(horizontal = Studio.space.sm, vertical = Studio.space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = if (on) Studio.colors.card else if (highlight) Accents.haldi.fg() else acc.fg()
        Icon(if (on) Icons.Outlined.Check else Icons.Outlined.Add, null, tint = fg, modifier = Modifier.size(Studio.size.iconSmall))
        Spacer(Modifier.width(Studio.space.xxs))
        Text(name, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = Studio.size.chart * 1.4f))
        Spacer(Modifier.width(Studio.space.xxs))
        Text(if (on && qty > 1) "×$qty" else Money.format(rate), style = Studio.type.moneyXS, color = fg.copy(alpha = 0.8f), maxLines = 1, softWrap = false)
    }
}

@Composable
private fun ClientCard(client: Client?, error: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Studio.radius.card)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (client == null) Accents.sindoor.bg() else Studio.colors.card)
            .then(if (error) Modifier.border(Studio.size.hairline * 2, MaterialTheme.colorScheme.error, shape) else Modifier)
            .then(if (enabled) Modifier.pressable(onClickLabel = if (client == null) "Choose client" else "Change client", onClick = onClick) else Modifier)
            .heightIn(min = Studio.size.rowMin)
            .padding(Studio.space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (client == null) {
            AccentTile(Icons.Outlined.PersonAdd, Accents.sindoor)
            Spacer(Modifier.width(Studio.space.sm))
            Column(Modifier.weight(1f)) {
                Text("Choose client", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    if (error) "A client is needed. Tap to pick one." else "Pick from your list or add someone new",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Avatar(client.name, size = 44)
            Spacer(Modifier.width(Studio.space.sm))
            Column(Modifier.weight(1f)) {
                Text("Bill to", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(client.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val sub = listOf(client.phone, client.city).filter { it.isNotBlank() }.joinToString(" · ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // At 320 dp / big text the chevron alone says "tap to change", so the name keeps its room.
            if (enabled && !isNarrow()) Text("Change", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        if (enabled) Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Two controls side by side, or stacked full width when the screen is cramped (320 dp or big text). */
@Composable
private fun PairRow(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    if (isNarrow()) {
        Column(verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
            first(Modifier.weight(1f))
            second(Modifier.weight(1f))
        }
    }
}

@Composable
private fun PlaceOfSupplyField(code: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = code,
        onValueChange = { onChange(it.filter(Char::isDigit).take(2)) },
        label = { Text("Place of supply (state code)") },
        placeholder = { Text("e.g. 29") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun gstNote(rateBp: Int, business: String, pos: String, intra: Boolean): String {
    val rate = Money.bpToText(rateBp.toLong())
    val half = Money.bpToText(rateBp.toLong() / 2)
    return when {
        rateBp == 0 -> "GST at 0%. No tax is added."
        business.isBlank() -> "CGST $half% + SGST $half%. Add your state code in Profile so bills to other states use IGST."
        pos.isBlank() -> "CGST $half% + SGST $half% (place of supply not set, so your state is used)."
        intra -> "Same state ($pos): CGST $half% + SGST $half%."
        else -> "Other state ($business → $pos): IGST $rate%."
    }
}

/** Sticky total bar on the hero gradient: white animated total and a white Issue button. */
@Composable
private fun EditorBottomBar(
    grandTotal: Long,
    balance: Long?,
    paidSoFar: Long,
    isDraft: Boolean,
    enabled: Boolean,
    docName: String,
    onSaveDraft: () -> Unit,
    onIssue: () -> Unit,
) {
    val shape = RoundedCornerShape(topStart = Studio.radius.sheet, topEnd = Studio.radius.sheet)
    Box(
        Modifier.fillMaxWidth()
            .shadow(Depth.heroElevation, shape, ambientColor = Depth.heroShadow, spotColor = Depth.heroShadow)
            .clip(shape)
            .background(if (isNight()) Gradients.heroNight else Gradients.hero),
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = Studio.space.lg, end = Studio.space.md, top = Studio.space.md, bottom = Studio.space.sm)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("Total", style = MaterialTheme.typography.labelLarge, color = Gradients.onHeroSoft)
                    AnimatedFigure(grandTotal, Studio.type.figureL)
                }
                if (balance != null && paidSoFar > 0) {
                    Spacer(Modifier.width(Studio.space.sm))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Balance", style = MaterialTheme.typography.labelLarge, color = Gradients.onHeroSoft)
                        AnimatedFigure(balance, Studio.type.figureM)
                    }
                }
            }
            Spacer(Modifier.height(Studio.space.sm))
            val issueColors = ButtonDefaults.buttonColors(
                containerColor = Gradients.onHero, contentColor = Gradients.heroMid,
                disabledContainerColor = Gradients.onHero.copy(alpha = 0.4f), disabledContentColor = Gradients.heroMid.copy(alpha = 0.6f),
            )
            // "quotation" is long; the button says "quote" so it fits on one line at 320 dp.
            val issueLabel = "Issue " + if (docName == "quotation") "quote" else docName
            if (isDraft) {
                val draft: @Composable (Modifier) -> Unit = { m ->
                    OutlinedButton(
                        onClick = onSaveDraft, enabled = enabled, modifier = m.heightIn(min = Studio.space.touch),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Gradients.onHero, disabledContentColor = Gradients.onHeroSoft),
                        border = BorderStroke(Studio.size.hairline, Gradients.onHeroSoft),
                    ) { Text("Save draft", textAlign = TextAlign.Center) }
                }
                val issue: @Composable (Modifier) -> Unit = { m ->
                    Button(onClick = onIssue, enabled = enabled, colors = issueColors, modifier = m.heightIn(min = Studio.space.touch)) {
                        Text(issueLabel, textAlign = TextAlign.Center)
                    }
                }
                if (isNarrow(threshold = 260)) {
                    // Very cramped (320 dp at 150%+ text): stack, main action first.
                    Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                        issue(Modifier.fillMaxWidth())
                        draft(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                        draft(Modifier.weight(1f))
                        issue(Modifier.weight(1.4f))
                    }
                }
            } else {
                Button(onClick = onIssue, enabled = enabled, colors = issueColors, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) {
                    Text("Save changes", textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** White money that slides when it changes and shrinks instead of clipping at large font sizes. */
@Composable
private fun AnimatedFigure(paise: Long, style: androidx.compose.ui.text.TextStyle) {
    if (reducedMotion()) { HeroFigure(Money.format(paise), style = style); return }
    AnimatedContent(
        targetState = paise,
        transitionSpec = {
            val up = targetState > initialState
            (slideInVertically { if (up) it / 2 else -it / 2 } + fadeIn()) togetherWith (slideOutVertically { if (up) -it / 2 else it / 2 } + fadeOut())
        },
        label = "total",
    ) { v -> HeroFigure(Money.format(v), style = style) }
}
