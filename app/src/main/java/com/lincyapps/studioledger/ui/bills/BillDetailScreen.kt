package com.lincyapps.studioledger.ui.bills

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.AppData
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.PayKind
import com.lincyapps.studioledger.data.PayMethod
import com.lincyapps.studioledger.data.Payment
import com.lincyapps.studioledger.data.UPI_APPS
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.domain.BillCalculator
import com.lincyapps.studioledger.domain.BillTotals
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.pdf.PdfGenerator
import com.lincyapps.studioledger.share.Share
import com.lincyapps.studioledger.share.WhatsAppText
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.Avatar
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.DateField
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.KV
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.components.SectionCard
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.components.payStatusColor
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Danger
import com.lincyapps.studioledger.ui.theme.Info
import com.lincyapps.studioledger.ui.theme.MoneyBig
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import com.lincyapps.studioledger.ui.theme.Success
import com.lincyapps.studioledger.ui.theme.Warning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class PreviewState(val file: File, val bitmap: Bitmap, val fit: PdfGenerator.FitResult)

private sealed interface Pending {
    data object Void : Pending
    data object Delete : Pending
    data object Group : Pending
    data object ConvertInvoice : Pending
    data class DeletePayment(val payment: Payment) : Pending
}

private fun statusLabel(b: Bill, t: BillTotals): Pair<String, Color> = when {
    b.status == BillStatus.VOID -> "Void" to Color(0xFF8A8F99)
    b.status == BillStatus.DRAFT -> "Draft" to Color(0xFF8A8F99)
    b.type == BillType.QUOTATION && b.status == BillStatus.CONVERTED -> "Converted" to Success
    b.type == BillType.QUOTATION -> "Sent" to Info
    else -> t.payStatus.label to payStatusColor(t.payStatus)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillDetailScreen(nav: NavHostController, billId: String) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val bill = data.bills.firstOrNull { it.id == billId }
    var leaving by remember { mutableStateOf(false) }

    LaunchedEffect(bill == null) {
        if (bill == null && !leaving) {
            leaving = true
            Toast.makeText(ctx, "This bill no longer exists", Toast.LENGTH_SHORT).show()
            nav.popBackStack()
        }
    }
    if (bill == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }

    val client = data.clients.firstOrNull { it.id == bill.clientId }
    val totals = remember(bill, data.profile.stateCode) { BillCalculator.compute(bill, data.profile.stateCode) }
    val isQuote = bill.type == BillType.QUOTATION
    val kind = if (isQuote) "Quotation" else "Invoice"

    var preview by remember { mutableStateOf<PreviewState?>(null) }
    var previewError by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var fullscreen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Pending?>(null) }
    var payOpen by remember { mutableStateOf(false) }
    var issueErrors by remember { mutableStateOf<List<String>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }

    // Regenerate the PDF whenever anything printed on it changes.
    LaunchedEffect(bill, data.profile, data.settings, client, data.bookings) {
        loading = true
        val snapshot = data
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val (f, fit) = PdfGenerator.billWithInfo(ctx, snapshot, bill)
                PreviewState(f, PdfGenerator.renderPreview(f, 1240), fit)
            }
        }
        result.onSuccess { preview = it; previewError = false }.onFailure { previewError = true }
        loading = false
    }

    fun withPdf(action: (File) -> Unit) {
        val ready = preview?.file
        if (ready != null && ready.exists() && !loading) { action(ready); return }
        scope.launch {
            busy = true
            val f = withContext(Dispatchers.IO) { runCatching { PdfGenerator.bill(ctx, repo.data.value, bill) }.getOrNull() }
            busy = false
            if (f != null) action(f) else Toast.makeText(ctx, "Couldn't create the PDF. Please try again.", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareReceipt(b: Bill, p: Payment) {
        scope.launch {
            busy = true
            val f = withContext(Dispatchers.IO) { runCatching { PdfGenerator.receipt(ctx, repo.data.value, b, p) }.getOrNull() }
            busy = false
            if (f != null) Share.sharePdf(ctx, f, caption = "Payment receipt ${p.receiptNo.orEmpty()} — ${Money.format(p.amountPaise)}")
            else Toast.makeText(ctx, "Couldn't create the receipt. Please try again.", Toast.LENGTH_SHORT).show()
        }
    }

    val (stLabel, stColor) = statusLabel(bill, totals)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            BackTopBar(
                title = bill.number ?: "Draft",
                onBack = { nav.popBackStack() },
                actions = {
                    if (busy) CircularProgressIndicator(Modifier.size(20.dp).padding(end = 4.dp), strokeWidth = 2.dp)
                    IconButton(onClick = { withPdf { Share.sharePdf(ctx, it, caption = shareCaption(data, bill, totals)) } }) { Icon(Icons.Outlined.Share, "Share PDF") }
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Outlined.MoreVert, "More") }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (bill.status != BillStatus.VOID && bill.status != BillStatus.CONVERTED) {
                                DropdownMenuItem(text = { Text("Edit") }, leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                    onClick = { menuOpen = false; nav.go(Routes.billEdit(billId = bill.id)) })
                            }
                            DropdownMenuItem(text = { Text("Duplicate") }, leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                                onClick = {
                                    menuOpen = false
                                    val copy = duplicate(bill, data)
                                    repo.saveBill(copy)
                                    Toast.makeText(ctx, "Duplicated as a new draft", Toast.LENGTH_SHORT).show()
                                    nav.go(Routes.billEdit(billId = copy.id))
                                })
                            if (bill.status == BillStatus.ISSUED) {
                                DropdownMenuItem(text = { Text("Void", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Outlined.Block, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = { menuOpen = false; pending = Pending.Void })
                            }
                            if (bill.status == BillStatus.DRAFT) {
                                DropdownMenuItem(text = { Text("Delete draft", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = { menuOpen = false; pending = Pending.Delete })
                            }
                        }
                    }
                },
            )
        },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "summary") { SummaryCard(bill, totals, kind, stLabel, stColor) }

            if (bill.status == BillStatus.DRAFT) {
                item(key = "issue") {
                    IssueCard(
                        nextNumber = repo.previewNextNumber(bill.type), kind = kind, errors = issueErrors,
                        onIssue = {
                            val errs = BillCalculator.validate(bill, data.profile.stateCode) +
                                (if (bill.clientId.isBlank() || client == null) listOf("Choose a client for this ${kind.lowercase()}.") else emptyList())
                            issueErrors = errs
                            if (errs.isEmpty()) {
                                val issued = repo.issueBill(bill)
                                scope.launch { snackbar.showSnackbar("$kind ${issued.number} issued") }
                            }
                        },
                        onFix = { nav.go(Routes.billEdit(billId = bill.id)) },
                    )
                }
            }
            if (bill.status == BillStatus.VOID) {
                item(key = "void") {
                    Banner(Icons.Outlined.Block, "This $kind is void", "It keeps its number for your records but can no longer be paid or edited.", Danger)
                }
            }
            if (isQuote && bill.status == BillStatus.CONVERTED) {
                item(key = "converted") {
                    val target = data.bills.firstOrNull { it.id == bill.convertedToId }
                    Banner(Icons.Outlined.CheckCircle, "Converted to invoice", target?.let { "Open ${it.number ?: "draft invoice"} →" } ?: "The invoice was removed.", Success,
                        onClick = target?.let { { nav.go(Routes.billDetail(it.id)) } })
                }
            }
            if (!isQuote && bill.sourceQuoteId != null) {
                val q = data.bills.firstOrNull { it.id == bill.sourceQuoteId }
                if (q != null) item(key = "fromquote") {
                    Banner(Icons.Outlined.SwapHoriz, "Created from quotation", "Open ${q.number ?: "draft quotation"} →", Info, onClick = { nav.go(Routes.billDetail(q.id)) })
                }
            }

            item(key = "actions") {
                ActionsGrid(
                    bill = bill, totals = totals,
                    onSharePdf = { withPdf { Share.sharePdf(ctx, it, caption = shareCaption(data, bill, totals)) } },
                    onWhatsAppPdf = { withPdf { Share.sharePdf(ctx, it, whatsapp = true, caption = shareCaption(data, bill, totals)) } },
                    onWhatsAppMsg = { Share.whatsappText(ctx, client?.phone, WhatsAppText.bill(data, bill)) },
                    onPrint = { withPdf { Share.printPdf(ctx, it, it.nameWithoutExtension) } },
                    onRecordPayment = { payOpen = true },
                    onReminder = { Share.whatsappText(ctx, client?.phone, WhatsAppText.balanceReminder(data, bill)) },
                    onConvertInvoice = { pending = Pending.ConvertInvoice },
                    onConvertBooking = {
                        if (bill.bookingId != null && data.bookings.any { it.id == bill.bookingId }) nav.go(Routes.bookingDetail(bill.bookingId))
                        else repo.convertQuoteToBooking(bill.id)?.let { id ->
                            Toast.makeText(ctx, "Booking created", Toast.LENGTH_SHORT).show()
                            nav.go(Routes.bookingDetail(id))
                        }
                    },
                    hasBooking = bill.bookingId != null && data.bookings.any { it.id == bill.bookingId },
                )
            }

            item(key = "preview") {
                PreviewCard(
                    state = preview, loading = loading, error = previewError,
                    onOpen = { if (preview != null) fullscreen = true },
                    onGroup = if (bill.status != BillStatus.VOID && bill.status != BillStatus.CONVERTED) ({ pending = Pending.Group }) else null,
                )
            }

            item(key = "client") {
                ClientCard(
                    client = client,
                    onOpen = { client?.let { nav.go(Routes.clientDetail(it.id)) } },
                    onCall = { client?.let { Share.call(ctx, it.phone) } },
                    onWhatsApp = { client?.let { Share.whatsappText(ctx, it.phone, "Hi ${it.name.split(" ").firstOrNull().orEmpty()}, ") } },
                )
            }

            if (!isQuote) {
                item(key = "payments_header") {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Payments", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (bill.payments.isNotEmpty()) Text("${bill.payments.size} · ${Money.format(totals.paidTotal)}", style = MaterialTheme.typography.labelLarge.merge(MoneyStyle), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (bill.payments.isEmpty()) {
                    item(key = "payments_empty") {
                        SectionCard {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Outlined.Payments, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("No payments yet", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (bill.status == BillStatus.ISSUED) "Record an advance or full payment to send a receipt." else "Issue this invoice to start recording payments.",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                                )
                                if (bill.status == BillStatus.ISSUED && totals.balance > 0) {
                                    Spacer(Modifier.height(10.dp))
                                    Button(onClick = { payOpen = true }) { Text("Record payment") }
                                }
                            }
                        }
                    }
                } else {
                    items(bill.payments.sortedByDescending { it.date }, key = { "pay_" + it.id }) { p ->
                        PaymentRow(
                            p = p,
                            onShare = if (p.kind != PayKind.TRIAL_CREDIT) ({ shareReceipt(bill, p) }) else null,
                            onDelete = if (bill.status != BillStatus.VOID) ({ pending = Pending.DeletePayment(p) }) else null,
                        )
                    }
                }
            }

            if (bill.notes.isNotBlank() || bill.terms.isNotBlank()) {
                item(key = "notes") {
                    SectionCard(title = "Notes & terms") {
                        if (bill.notes.isNotBlank()) Text(bill.notes, style = MaterialTheme.typography.bodyMedium)
                        if (bill.notes.isNotBlank() && bill.terms.isNotBlank()) Spacer(Modifier.height(8.dp))
                        if (bill.terms.isNotBlank()) Text(bill.terms, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 6, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    // ---------- dialogs & sheets ----------
    when (val pd = pending) {
        Pending.Void -> ConfirmDialog(
            title = "Void ${bill.number ?: kind}?",
            text = "Voiding is permanent. The number is kept and the PDF shows a VOID watermark. Payments stay on record.",
            confirm = "Void", destructive = true, onDismiss = { pending = null },
            onConfirm = { repo.voidBill(bill.id); scope.launch { snackbar.showSnackbar("$kind voided") } },
        )
        Pending.Delete -> ConfirmDialog(
            title = "Delete this draft?", text = "The draft $kind will be removed. This cannot be undone.",
            confirm = "Delete", destructive = true, onDismiss = { pending = null },
            onConfirm = {
                leaving = true
                repo.deleteDraft(bill.id)
                Toast.makeText(ctx, "Draft deleted", Toast.LENGTH_SHORT).show()
                nav.popBackStack()
            },
        )
        Pending.Group -> ConfirmDialog(
            title = "Group similar items?",
            text = "Items with the same description and rate will be merged into one line with the quantities added up. Totals stay the same.",
            confirm = "Group", onDismiss = { pending = null },
            onConfirm = {
                val grouped = PdfGenerator.groupSimilarLines(bill)
                if (grouped.lines.size == bill.lines.size) Toast.makeText(ctx, "No matching items to group", Toast.LENGTH_SHORT).show()
                else { repo.saveBill(grouped); scope.launch { snackbar.showSnackbar("Grouped into ${grouped.lines.size} lines") } }
            },
        )
        Pending.ConvertInvoice -> ConfirmDialog(
            title = "Convert to invoice?",
            text = "A new draft invoice will be created with the same client, items and discounts. This quotation will be marked as converted.",
            confirm = "Convert", onDismiss = { pending = null },
            onConfirm = {
                val newId = repo.convertQuoteToInvoice(bill.id)
                if (newId != null) {
                    Toast.makeText(ctx, "Draft invoice created", Toast.LENGTH_SHORT).show()
                    nav.go(Routes.billEdit(billId = newId))
                }
            },
        )
        is Pending.DeletePayment -> ConfirmDialog(
            title = "Delete this payment?",
            text = "${Money.format(pd.payment.amountPaise)} received on ${Dates.format(pd.payment.date)}${pd.payment.receiptNo?.let { " (receipt $it)" }.orEmpty()} will be removed. The receipt number is not reused.",
            confirm = "Delete", destructive = true, onDismiss = { pending = null },
            onConfirm = { repo.deletePayment(bill.id, pd.payment.id); scope.launch { snackbar.showSnackbar("Payment deleted") } },
        )
        null -> Unit
    }

    if (payOpen) {
        RecordPaymentSheet(
            balance = totals.balance, nothingPaidYet = totals.paidTotal == 0L,
            onDismiss = { payOpen = false },
            onSave = { p ->
                payOpen = false
                val updated = repo.addPayment(bill.id, p)
                val saved = updated?.payments?.firstOrNull { it.id == p.id }
                if (updated != null && saved != null) {
                    scope.launch {
                        val r = snackbar.showSnackbar(
                            message = "${Money.format(saved.amountPaise)} recorded" + (saved.receiptNo?.let { " · $it" } ?: ""),
                            actionLabel = "Share receipt", withDismissAction = true, duration = SnackbarDuration.Long,
                        )
                        if (r == SnackbarResult.ActionPerformed) shareReceipt(updated, saved)
                    }
                }
            },
        )
    }

    val ps = preview
    if (fullscreen && ps != null) ZoomDialog(ps.bitmap) { fullscreen = false }
}

private fun shareCaption(data: AppData, bill: Bill, t: BillTotals): String {
    val kind = if (bill.type == BillType.QUOTATION) "Quotation" else "Invoice"
    val from = data.profile.name.ifBlank { null }?.let { " from $it" }.orEmpty()
    return "$kind ${bill.number.orEmpty()}$from — ${Money.format(t.grandTotal)}".replace("  ", " ")
}

private fun duplicate(b: Bill, data: AppData): Bill {
    val today = Dates.today()
    return b.copy(
        id = newId(), number = null, status = BillStatus.DRAFT, issueDate = today,
        dueDate = if (b.type == BillType.QUOTATION) today + data.settings.quoteValidityDays else null,
        sourceQuoteId = null, convertedToId = null, payments = emptyList(),
        lines = b.lines.map { it.copy(id = newId()) }, createdAt = 0, updatedAt = 0,
    )
}

// ---------------------------------------------------------------- pieces

@Composable
private fun SummaryCard(bill: Bill, t: BillTotals, kind: String, label: String, color: Color) {
    val isQuote = bill.type == BillType.QUOTATION
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    kind.uppercase() + (if (bill.title.isNotBlank()) "  ·  " + bill.title.uppercase() else ""),
                    style = MaterialTheme.typography.labelMedium, letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                StatusPill(label, color)
            }
            Spacer(Modifier.height(10.dp))
            Text("Grand total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(Money.format(t.grandTotal, alwaysDecimals = t.grandTotal % 100 != 0L), style = MoneyBig.copy(fontSize = 32.sp), color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(
                "Issued ${Dates.format(bill.issueDate)}" + (bill.dueDate?.let { (if (isQuote) " · valid until " else " · due ") + Dates.format(it) } ?: ""),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!isQuote) {
                Spacer(Modifier.height(14.dp))
                if (t.grandTotal > 0) {
                    val frac = (t.paidTotal.toFloat() / t.grandTotal.toFloat()).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))) {
                        Box(Modifier.fillMaxWidth(frac).height(6.dp).clip(RoundedCornerShape(50)).background(if (t.balance <= 0) Success else MaterialTheme.colorScheme.primary))
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Paid", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Money.format(t.paidTotal), style = MaterialTheme.typography.titleMedium.merge(MoneyStyle), color = Success)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Balance due", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (t.balance <= 0 && t.grandTotal > 0) Text("Fully paid", style = MaterialTheme.typography.titleMedium, color = Success)
                        else Text(Money.format(t.balance), style = MaterialTheme.typography.titleMedium.merge(MoneyStyle), color = if (t.balance > 0) Danger else Info)
                    }
                }
            }
            if (t.discountTotal > 0 || t.tax > 0) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                Spacer(Modifier.height(6.dp))
                KV("Subtotal", Money.format(t.subtotal))
                if (t.billDiscount > 0) KV("Discount", "−" + Money.format(t.billDiscount))
                if (t.tax > 0) KV("GST", Money.format(t.tax))
                if (t.roundOff != 0L) KV("Round off", (if (t.roundOff > 0) "+" else "−") + Money.format(kotlin.math.abs(t.roundOff), alwaysDecimals = true))
            }
        }
    }
}

@Composable
private fun IssueCard(nextNumber: String, kind: String, errors: List<String>, onIssue: () -> Unit, onFix: () -> Unit) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Verified, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("This $kind is a draft", style = MaterialTheme.typography.titleSmall)
                Text("Issuing assigns the next number: $nextNumber", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        AnimatedVisibility(errors.isNotEmpty()) {
            Column(
                Modifier.padding(top = 12.dp).fillMaxWidth().clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f)).padding(12.dp),
            ) {
                Text("Fix these before issuing", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(4.dp))
                errors.forEach { e ->
                    Row(Modifier.padding(vertical = 2.dp)) {
                        Icon(Icons.Outlined.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(e, style = MaterialTheme.typography.bodySmall)
                    }
                }
                TextButton(onClick = onFix, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp)) { Text("Open editor") }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onIssue, modifier = Modifier.fillMaxWidth().height(50.dp), shape = MaterialTheme.shapes.small) {
            Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Issue & assign number")
        }
    }
}

@Composable
private fun Banner(icon: ImageVector, title: String, text: String, color: Color, onClick: (() -> Unit)? = null) {
    Surface(
        shape = MaterialTheme.shapes.medium, color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onClick) else Modifier),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = color)
                Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private data class Action(val label: String, val icon: ImageVector, val highlight: Boolean = false, val onClick: () -> Unit)

@Composable
private fun ActionsGrid(
    bill: Bill, totals: BillTotals, hasBooking: Boolean,
    onSharePdf: () -> Unit, onWhatsAppPdf: () -> Unit, onWhatsAppMsg: () -> Unit, onPrint: () -> Unit,
    onRecordPayment: () -> Unit, onReminder: () -> Unit, onConvertInvoice: () -> Unit, onConvertBooking: () -> Unit,
) {
    val isQuote = bill.type == BillType.QUOTATION
    val live = bill.status != BillStatus.VOID
    val actions = buildList {
        if (!isQuote && bill.status == BillStatus.ISSUED && totals.balance > 0) add(Action("Record payment", Icons.Outlined.Payments, true, onRecordPayment))
        if (isQuote && (bill.status == BillStatus.ISSUED || bill.status == BillStatus.DRAFT)) add(Action("Convert to invoice", Icons.Outlined.SwapHoriz, true, onConvertInvoice))
        add(Action("Share PDF", Icons.Outlined.PictureAsPdf, onClick = onSharePdf))
        add(Action("WhatsApp PDF", Icons.Outlined.Share, onClick = onWhatsAppPdf))
        add(Action("WhatsApp text", Icons.AutoMirrored.Outlined.Chat, onClick = onWhatsAppMsg))
        add(Action("Print", Icons.Outlined.Print, onClick = onPrint))
        if (!isQuote && live && totals.balance > 0) add(Action("Reminder", Icons.Outlined.NotificationsActive, onClick = onReminder))
        if (isQuote && live) add(Action(if (hasBooking) "Open booking" else "Make booking", Icons.Outlined.EventAvailable, onClick = onConvertBooking))
    }
    val primary = actions.filter { it.highlight }
    val rest = actions.filterNot { it.highlight }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        primary.forEach { a ->
            Button(onClick = a.onClick, modifier = Modifier.fillMaxWidth().height(52.dp), shape = MaterialTheme.shapes.small) {
                Icon(a.icon, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(a.label, fontSize = 15.sp)
            }
        }
        rest.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { a -> ActionTile(a, Modifier.weight(1f)) }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ActionTile(a: Action, modifier: Modifier) {
    Surface(
        onClick = a.onClick, modifier = modifier.height(78.dp), shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.fillMaxSize().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(a.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(a.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PreviewCard(state: PreviewState?, loading: Boolean, error: Boolean, onOpen: () -> Unit, onGroup: (() -> Unit)?) {
    SectionCard(title = "PDF preview", action = {
        if (state != null) Text("Tap to zoom", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }) {
        if (state?.fit?.tooManyLines == true) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(MaterialTheme.shapes.small).background(Warning.copy(alpha = 0.1f)).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Too many lines for one page — ${state.fit.collapsedLines} were combined. Group similar items?", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                if (onGroup != null) TextButton(onClick = onGroup) { Text("Group") }
            }
        }
        Box(
            Modifier.fillMaxWidth().aspectRatio(595f / 842f)
                .shadow(6.dp, RoundedCornerShape(6.dp))
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                .clickable(enabled = state != null, onClick = onOpen),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = state?.bitmap, label = "pdf") { bmp ->
                if (bmp != null) {
                    Image(bmp.asImageBitmap(), "Bill PDF preview", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                } else if (error) {
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Outlined.ErrorOutline, null, tint = Danger)
                        Spacer(Modifier.height(6.dp))
                        Text("Preview unavailable", style = MaterialTheme.typography.bodySmall, color = Color(0xFF5B6170))
                    }
                } else {
                    Shimmer()
                }
            }
            if (loading && state != null) {
                CircularProgressIndicator(Modifier.align(Alignment.TopEnd).padding(10.dp).size(18.dp), strokeWidth = 2.dp)
            }
            if (state != null) {
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(10.dp).size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.ZoomIn, "Zoom", tint = Color.White, modifier = Modifier.size(18.dp)) }
            }
        }
    }
}

@Composable
private fun Shimmer() {
    val tr = rememberInfiniteTransition(label = "shimmer")
    val a by tr.animateFloat(0.35f, 0.85f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "a")
    Column(Modifier.fillMaxSize().padding(22.dp).alpha(a), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val c = Color(0xFFEDE6E2)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)).background(c))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.width(110.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(c))
            Spacer(Modifier.weight(1f))
            Box(Modifier.width(70.dp).height(14.dp).clip(RoundedCornerShape(4.dp)).background(c))
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(c))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(6.dp)).background(c))
            Box(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(6.dp)).background(c))
        }
        repeat(6) { Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(4.dp)).background(c)) }
        Box(Modifier.align(Alignment.End).width(130.dp).height(40.dp).clip(RoundedCornerShape(6.dp)).background(c))
        Spacer(Modifier.weight(1f))
        Text("Preparing PDF…", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8A8F99), modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun ClientCard(client: Client?, onOpen: () -> Unit, onCall: () -> Unit, onWhatsApp: () -> Unit) {
    SectionCard(title = "Client") {
        if (client == null) {
            Text("No client linked. Edit the bill to choose one.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@SectionCard
        }
        Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onOpen).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(client.name, size = 46)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(client.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = listOf(client.phone, client.city).filter { it.isNotBlank() }.joinToString(" · ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (client.phone.isNotBlank()) {
                RoundIcon(Icons.Outlined.Call, "Call", onCall)
                Spacer(Modifier.width(8.dp))
                RoundIcon(Icons.AutoMirrored.Outlined.Chat, "WhatsApp", onWhatsApp, Success)
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, desc: String, onClick: () -> Unit, tint: Color = MaterialTheme.colorScheme.primary) {
    Surface(onClick = onClick, shape = CircleShape, color = tint.copy(alpha = 0.12f), modifier = Modifier.size(42.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, desc, tint = tint, modifier = Modifier.size(20.dp)) }
    }
}

@Composable
private fun PaymentRow(p: Payment, onShare: (() -> Unit)?, onDelete: (() -> Unit)?) {
    Surface(
        shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Success.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(if (p.kind == PayKind.TRIAL_CREDIT) Icons.Outlined.Verified else Icons.AutoMirrored.Outlined.ReceiptLong, null, tint = Success, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(Money.format(p.amountPaise), style = MaterialTheme.typography.titleMedium.merge(MoneyStyle))
                val method = if (p.kind == PayKind.TRIAL_CREDIT) "Trial credit" else p.method.label + (if (p.method == PayMethod.UPI && !p.upiApp.isNullOrBlank()) " · ${p.upiApp}" else "")
                Text("${Dates.format(p.date)} · $method", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val extra = listOfNotNull(p.receiptNo, p.kind.label.takeIf { p.kind != PayKind.TRIAL_CREDIT }, p.reference.ifBlank { null }).joinToString(" · ")
                if (extra.isNotBlank()) Text(extra, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (onShare != null) IconButton(onClick = onShare) { Icon(Icons.Outlined.Share, "Share receipt", tint = MaterialTheme.colorScheme.primary) }
            if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Delete payment", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordPaymentSheet(balance: Long, nothingPaidYet: Boolean, onDismiss: () -> Unit, onSave: (Payment) -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amount by remember { mutableStateOf(balance.coerceAtLeast(0)) }
    var kind by remember { mutableStateOf(if (nothingPaidYet) PayKind.ADVANCE else PayKind.FINAL) }
    var method by remember { mutableStateOf(PayMethod.UPI) }
    var upiApp by remember { mutableStateOf<String?>(UPI_APPS.first()) }
    var date by remember { mutableStateOf(Dates.today()) }
    var reference by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var presetNonce by remember { mutableIntStateOf(0) } // re-keys MoneyField so preset chips refresh its text

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Record payment", style = MaterialTheme.typography.titleLarge)
            Text("Balance due ${Money.format(balance)}", style = MaterialTheme.typography.bodyMedium.merge(MoneyStyle), color = MaterialTheme.colorScheme.onSurfaceVariant)
            key(presetNonce) {
                MoneyField(amount, { amount = it; error = null; if (it == balance && !nothingPaidYet) kind = PayKind.FINAL }, "Amount received")
            }
            AnimatedVisibility(error != null) { Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.25f, 0.5f, 1f).forEach { f ->
                    val v = if (f == 1f) balance else (balance * f).toLong() / 100 * 100
                    androidx.compose.material3.AssistChip(onClick = { amount = v; error = null; presetNonce++ }, label = { Text(if (f == 1f) "Full" else "${(f * 100).toInt()}%") })
                }
            }
            SheetLabel("Payment type")
            ChoiceChips(listOf(PayKind.ADVANCE, PayKind.PART, PayKind.FINAL), kind, { it.label }, { kind = it })
            SheetLabel("Method")
            ChoiceChips(PayMethod.entries.toList(), method, { it.label }, { method = it; if (it != PayMethod.UPI) upiApp = null else if (upiApp == null) upiApp = UPI_APPS.first() })
            AnimatedVisibility(method == PayMethod.UPI) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SheetLabel("UPI app")
                    ChoiceChips(UPI_APPS, upiApp, { it }, { upiApp = it })
                }
            }
            DateField(date, { it?.let { d -> date = d } }, "Date received")
            Field(reference, { reference = it }, if (method == PayMethod.UPI) "UPI reference / UTR (optional)" else "Reference (optional)")
            Field(note, { note = it }, "Note (optional)")
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    error = when {
                        amount <= 0 -> "Enter an amount greater than ₹0."
                        amount > balance -> "Amount can't be more than the balance of ${Money.format(balance)}."
                        date > Dates.today() -> "The payment date can't be in the future."
                        else -> null
                    }
                    if (error == null) onSave(
                        Payment(
                            id = newId(), date = date, amountPaise = amount, kind = kind, method = method,
                            upiApp = if (method == PayMethod.UPI) upiApp else null, reference = reference.trim(), note = note.trim(),
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp), shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(),
            ) { Text("Save payment", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ZoomDialog(bitmap: Bitmap, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize().background(Color(0xF0111014))) {
            Image(
                bitmap.asImageBitmap(), "PDF page", contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(12.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { if (scale > 1.05f) { scale = 1f; offset = Offset.Zero } else scale = 2.5f })
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            val maxX = size.width * (scale - 1f) / 2f
                            val maxY = size.height * (scale - 1f) / 2f
                            offset = if (scale <= 1f) Offset.Zero
                            else Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
                        }
                    }
                    .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.statusBarsPadding().padding(12.dp).align(Alignment.TopEnd).clip(CircleShape).background(Color.White.copy(alpha = 0.15f)),
            ) { Icon(Icons.Outlined.Close, "Close", tint = Color.White) }
            Text(
                "Pinch to zoom · double-tap to reset", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
            )
        }
    }
}
