package com.lincyapps.studioledger.ui.bills

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.lincyapps.studioledger.ui.bills.editor.InfoBanner
import com.lincyapps.studioledger.ui.bills.editor.LineItemCard
import com.lincyapps.studioledger.ui.bills.editor.SwitchRow
import com.lincyapps.studioledger.ui.bills.editor.TotalRow
import com.lincyapps.studioledger.ui.components.AnimatedMoney
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ClientPickerSheet
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.DateField
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.components.SectionCard
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Danger
import com.lincyapps.studioledger.ui.theme.Success
import com.lincyapps.studioledger.ui.theme.Warning
import kotlinx.coroutines.launch

private val GST_RATES = listOf(0, 5, 12, 18, 28)

@OptIn(ExperimentalMaterial3Api::class)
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
            if (bill.dueDate != null && bill.dueDate!! < bill.issueDate) errs += if (isInvoice) "Due date is before the invoice date." else "Valid-until date is before the quotation date."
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

    // ---------------- UI ----------------
    val title = when {
        !isNew && !isDraft -> "Edit ${bill.number ?: docName}"
        !isNew -> "Edit draft $docName"
        isInvoice -> "New invoice"
        else -> "New quotation"
    }

    Scaffold(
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
        val linesStart = (if (showBanner) 1 else 0) + 4

        LaunchedEffect(focusLineId) {
            val id = focusLineId ?: return@LaunchedEffect
            val i = bill.lines.indexOfFirst { it.id == id }
            if (i >= 0) listState.animateScrollToItem(linesStart + i)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().consumeWindowInsets(pad).imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 4.dp, bottom = pad.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showBanner) item(key = "banner") {
                when (bill.status) {
                    BillStatus.VOID -> InfoBanner("This $docName is void and can't be changed.", color = Danger)
                    BillStatus.CONVERTED -> InfoBanner("This quotation was converted. Changes here won't update the invoice.", color = Warning)
                    else -> InfoBanner("Editing an issued $docName keeps its number ${bill.number.orEmpty()}.")
                }
            }

            // 1. Header
            item(key = "header") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (isInvoice) "INVOICE" else "QUOTATION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(
                            bill.number ?: previewNumber,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        if (bill.number == null) Text("Number is assigned when you issue", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (bill.lines.isNotEmpty()) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${bill.lines.size} item${if (bill.lines.size == 1) "" else "s"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AnimatedMoney(totals.grandTotal, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }

            // 2. Client
            item(key = "client") {
                ClientCard(client, error = showErrors && client == null, enabled = !readOnly) { showClientPicker = true }
            }

            // 3. Details
            item(key = "details") {
                SectionCard(title = "Details") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DateField(bill.issueDate, { it?.let { d -> bill = bill.copy(issueDate = d) } }, if (isInvoice) "Invoice date" else "Quote date", Modifier.weight(1f))
                        DateField(
                            bill.dueDate, { bill = bill.copy(dueDate = it) },
                            if (isInvoice) "Due date" else "Valid until",
                            Modifier.weight(1f), clearable = true,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Field(bill.title, { bill = bill.copy(title = it) }, "Occasion / title", placeholder = "e.g. Bridal – Priya & Arjun")
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(OCCASIONS, key = { it }) { o ->
                            FilterChip(
                                selected = bill.title.equals(o, true),
                                onClick = { bill = bill.copy(title = if (bill.title.equals(o, true)) "" else o) },
                                label = { Text(o) },
                            )
                        }
                    }
                }
            }

            // 4. Items header
            item(key = "items-header") {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Items", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (bill.lines.isNotEmpty()) Text("Subtotal ${Money.format(totals.subtotal)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    modifier = Modifier.animateItem(),
                )
            }

            if (bill.lines.isEmpty()) item(key = "items-empty") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, if (showErrors) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().animateItem(),
                ) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Inventory2, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No items yet", style = MaterialTheme.typography.titleSmall)
                        Text("Pick services from your catalogue or add a custom item.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 6. Add buttons
            item(key = "add") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(onClick = { focusManager.clearFocus(); showCatalogue = true }, enabled = !readOnly, modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Outlined.PostAdd, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("From catalogue", maxLines = 1)
                    }
                    OutlinedButton(onClick = ::addCustom, enabled = !readOnly, modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Custom item", maxLines = 1)
                    }
                }
            }

            // 7. Bill discount
            item(key = "discount") {
                SectionCard(title = "Bill discount") {
                    DiscountEditor(
                        mode = bill.discountMode, value = bill.discountValue,
                        onChange = { m, v -> bill = bill.copy(discountMode = m, discountValue = v) },
                        maxFlat = totals.subtotal,
                    )
                    if (totals.billDiscount > 0) {
                        Spacer(Modifier.height(6.dp))
                        Text("Saves ${Money.format(totals.billDiscount)} on the subtotal", style = MaterialTheme.typography.bodySmall, color = Success)
                    }
                }
            }

            // 8. Tax
            item(key = "tax") {
                SectionCard(title = "Tax") {
                    SwitchRow("Charge GST", bill.gstEnabled, { bill = bill.copy(gstEnabled = it) }, subtitle = if (bill.gstEnabled) null else "Turn on if you're GST registered")
                    if (bill.gstEnabled) {
                        Spacer(Modifier.height(6.dp))
                        Text("Rate", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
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
                        Spacer(Modifier.height(6.dp))
                        PlaceOfSupplyField(bill.placeOfSupplyStateCode) { bill = bill.copy(placeOfSupplyStateCode = it) }
                        Spacer(Modifier.height(8.dp))
                        InfoBanner(gstNote(bill.gstRateBp, businessState, bill.placeOfSupplyStateCode, totals.intraState))
                    }
                }
            }

            // 9. Payment received now (new invoices)
            if (allowPayNow) item(key = "paynow") {
                SectionCard(title = "Payment received now") {
                    Text("Optional. Recorded with a receipt number when you issue.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        key(payFieldKey) { MoneyField(payNow, { payNow = it }, "Amount received", Modifier.weight(1f)) }
                        if (totals.balance > 0) {
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { payNow = totals.balance; payFieldKey++ }) { Text("Full") }
                        }
                    }
                    if (payNow > 0 && payNow > totals.balance) {
                        Text("More than the amount due", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 12.dp, top = 2.dp))
                    }
                    if (payNow > 0) {
                        Spacer(Modifier.height(10.dp))
                        ChoiceChips(PayMethod.entries, payMethod, { it.label }, { payMethod = it })
                        if (payMethod == PayMethod.UPI) {
                            Spacer(Modifier.height(4.dp))
                            ChoiceChips(UPI_APPS, payUpiApp, { it }, { payUpiApp = if (payUpiApp == it) null else it })
                        }
                    }
                }
            }

            // 10. Summary
            if (bill.lines.isNotEmpty()) item(key = "summary") {
                SectionCard(title = "Summary") {
                    TotalRow("Items total", Money.format(totals.grossTotal))
                    if (totals.lineDiscountTotal > 0) TotalRow("Item discounts", "−" + Money.format(totals.lineDiscountTotal), color = Success)
                    if (totals.billDiscount > 0) TotalRow("Bill discount", "−" + Money.format(totals.billDiscount), color = Success)
                    if (bill.gstEnabled && totals.tax > 0) {
                        TotalRow("Taxable value", Money.format(totals.taxable))
                        val half = Money.bpToText(bill.gstRateBp.toLong() / 2)
                        if (totals.intraState) {
                            TotalRow("CGST $half%", Money.format(totals.cgst))
                            TotalRow("SGST $half%", Money.format(totals.sgst))
                        } else TotalRow("IGST ${Money.bpToText(bill.gstRateBp.toLong())}%", Money.format(totals.igst))
                    }
                    if (totals.roundOff != 0L) TotalRow("Round off", (if (totals.roundOff > 0) "+" else "−") + Money.format(kotlin.math.abs(totals.roundOff), alwaysDecimals = true))
                    HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    TotalRow("Grand total", Money.format(totals.grandTotal), strong = true)
                    if (isInvoice) {
                        if (totals.trialCredit > 0) TotalRow("Trial credit", "−" + Money.format(totals.trialCredit), color = Success)
                        if (totals.paidExcludingTrial > 0) TotalRow("Paid", "−" + Money.format(totals.paidExcludingTrial), color = Success)
                        if (allowPayNow && payNow > 0) TotalRow("Received now", "−" + Money.format(payNow), color = Success)
                        val bal = totals.balance - (if (allowPayNow) payNow else 0L)
                        if (totals.paidTotal > 0 || payNow > 0) TotalRow("Balance", Money.format(bal), strong = true, color = if (bal > 0) Warning else Success)
                    }
                    Spacer(Modifier.height(6.dp))
                    SwitchRow("Round off to nearest rupee", bill.roundOff, { bill = bill.copy(roundOff = it) })
                }
            } else item(key = "roundoff") {
                SectionCard { SwitchRow("Round off to nearest rupee", bill.roundOff, { bill = bill.copy(roundOff = it) }) }
            }

            // 11. Notes & terms
            item(key = "notes") {
                SectionCard(title = "Notes & terms") {
                    Field(bill.notes, { bill = bill.copy(notes = it) }, "Notes for the client", singleLine = false, minLines = 2, placeholder = "Shown on the ${docName}")
                    Spacer(Modifier.height(10.dp))
                    Field(bill.terms, { bill = bill.copy(terms = it) }, "Terms & conditions", singleLine = false, minLines = 3)
                    if (bill.terms != data.profile.defaultTerms && data.profile.defaultTerms.isNotBlank()) {
                        TextButton(onClick = { bill = bill.copy(terms = data.profile.defaultTerms) }) { Text("Reset to default terms") }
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
                bill = bill.copy(clientId = c.id, placeOfSupplyStateCode = c.stateCode)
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
            text = if (isNew) "This $docName hasn't been saved. Everything you entered will be lost." else "Your edits to this $docName will be lost.",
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Please fix the following:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                }) { Text(if (client == null) "Choose client" else "OK") }
            },
            dismissButton = if (client == null) ({ TextButton(onClick = { errors = emptyList() }) { Text("Close") } }) else null,
        )
    }
}

// ---------------- pieces ----------------

@Composable
private fun ClientCard(client: Client?, error: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = if (client == null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (client == null) {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Outlined.PersonAdd, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(11.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Choose client", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        if (error) "A client is required" else "Pick from your list or add someone new",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Avatar(client.name, size = 44)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("BILL TO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(client.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = listOf(client.phone, client.city).filter { it.isNotBlank() }.joinToString(" · ")
                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                if (enabled) Text("Change", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
        rateBp == 0 -> "GST at 0% — no tax will be added."
        business.isBlank() -> "CGST $half% + SGST $half%. Add your state code in Profile so inter-state bills use IGST automatically."
        pos.isBlank() -> "CGST $half% + SGST $half% (place of supply not set — treated as your state)."
        intra -> "Same state ($pos): CGST $half% + SGST $half%."
        else -> "Inter-state supply ($business → $pos): IGST $rate%."
    }
}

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
    Surface(
        shadowElevation = 16.dp,
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large.copy(bottomStart = androidx.compose.foundation.shape.CornerSize(0.dp), bottomEnd = androidx.compose.foundation.shape.CornerSize(0.dp)),
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("Grand total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AnimatedMoney(grandTotal, style = MaterialTheme.typography.headlineSmall)
                }
                if (balance != null && paidSoFar > 0) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Balance after payments", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AnimatedMoney(balance, style = MaterialTheme.typography.titleMedium, color = if (balance > 0) Warning else Success)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isDraft) {
                    OutlinedButton(onClick = onSaveDraft, enabled = enabled, modifier = Modifier.weight(1f).height(50.dp)) { Text("Save draft", maxLines = 1) }
                    Button(onClick = onIssue, enabled = enabled, modifier = Modifier.weight(1.4f).height(50.dp)) { Text("Issue & preview", maxLines = 1) }
                } else {
                    Button(onClick = onIssue, enabled = enabled, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Save ${docName} & preview", maxLines = 1) }
                }
            }
        }
    }
}
