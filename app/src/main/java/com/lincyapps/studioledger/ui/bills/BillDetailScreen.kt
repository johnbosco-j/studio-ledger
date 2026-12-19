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
import androidx.compose.animation.core.snap
import androidx.compose.ui.semantics.heading
import com.lincyapps.studioledger.ui.components.reducedMotion
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.lincyapps.studioledger.ui.bills.editor.EditorSection
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.HeroCard
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.SuccessBurst
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg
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
import androidx.compose.material.icons.automirrored.outlined.Undo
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
import androidx.compose.material.icons.outlined.Draw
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.components.StatusPill
import com.lincyapps.studioledger.ui.go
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
    var burst by remember { mutableStateOf<String?>(null) }
    var signOpen by remember { mutableStateOf(false) }
    var afterBurst by remember { mutableStateOf<(() -> Unit)?>(null) }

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
            if (f != null) action(f) else Toast.makeText(ctx, "Couldn't make the PDF. Check free storage and try again.", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareReceipt(b: Bill, p: Payment) {
        scope.launch {
            busy = true
            val f = withContext(Dispatchers.IO) { runCatching { PdfGenerator.receipt(ctx, repo.data.value, b, p) }.getOrNull() }
            busy = false
            if (f != null) Share.sharePdf(ctx, f, caption = "Payment receipt ${p.receiptNo.orEmpty()} — ${Money.format(p.amountPaise)}")
            else Toast.makeText(ctx, "Couldn't make the receipt. Check free storage and try again.", Toast.LENGTH_SHORT).show()
        }
    }

    val (stLabel, _) = billStatus(bill, totals, Dates.today())

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            BackTopBar(
                title = bill.number ?: "Draft",
                onBack = { nav.popBackStack() },
                actions = {
                    if (busy) CircularProgressIndicator(
                        Modifier.size(Studio.size.iconSmall).semantics { contentDescription = "Making the PDF" },
                        strokeWidth = Studio.size.statusBar,
                    )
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
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = Studio.space.gutter, end = Studio.space.gutter, top = Studio.space.xxs, bottom = Studio.space.listBottom),
            verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
        ) {
            item(key = "summary") { SummaryHero(bill, totals, kind, stLabel, Modifier.staggerIn(0, "hero")) }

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
                                burst = "$kind ${issued.number.orEmpty()} issued".replace("  ", " ")
                            }
                        },
                        onFix = { nav.go(Routes.billEdit(billId = bill.id)) },
                    )
                }
            }
            if (bill.status == BillStatus.VOID) {
                item(key = "void") {
                    Banner(Icons.Outlined.Block, "This $kind is void", "It keeps its number for your records but can't be paid or edited.", Accents.slate)
                }
            }
            if (isQuote && bill.status == BillStatus.CONVERTED) {
                item(key = "converted") {
                    val target = data.bills.firstOrNull { it.id == bill.convertedToId }
                    Banner(Icons.Outlined.CheckCircle, "Converted to invoice", target?.let { "Open ${it.number ?: "draft invoice"}" } ?: "The invoice was removed.", Accents.mehendi,
                        onClick = target?.let { { nav.go(Routes.billDetail(it.id)) } })
                }
            }
            if (!isQuote && bill.sourceQuoteId != null) {
                val q = data.bills.firstOrNull { it.id == bill.sourceQuoteId }
                if (q != null) item(key = "fromquote") {
                    Banner(Icons.Outlined.SwapHoriz, "Made from a quote", "Open ${q.number ?: "draft quote"}", Accents.plum, onClick = { nav.go(Routes.billDetail(q.id)) })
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
                    onClientSign = { signOpen = true },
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
                    BillSectionTitle(
                        "Payments", modifier = Modifier.padding(horizontal = Studio.space.xxs),
                        meta = if (bill.payments.isNotEmpty()) "${plural(bill.payments.size, "entry", "entries")} · ${Money.format(totals.paidTotal)} received" else null,
                    )
                }
                if (bill.payments.isEmpty()) {
                    item(key = "payments_empty") {
                        Box(Modifier.studioCard()) {
                            IllustratedEmpty(
                                icon = Icons.Outlined.Payments, accent = Accents.mehendi,
                                title = "No payments yet",
                                hint = if (bill.status == BillStatus.ISSUED) "Record an advance or full payment to send a receipt." else "Issue this invoice to start recording payments.",
                            ) {
                                if (bill.status == BillStatus.ISSUED && totals.balance > 0) {
                                    Button(onClick = { payOpen = true }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Record payment") }
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(bill.payments.sortedByDescending { it.date }, key = { _, p -> "pay_" + p.id }) { i, p ->
                        PaymentRow(
                            p = p,
                            modifier = Modifier.animateItem().staggerIn(i, p.id),
                            onShare = if (p.kind != PayKind.TRIAL_CREDIT && p.amountPaise > 0) ({ shareReceipt(bill, p) }) else null,
                            onDelete = if (bill.status != BillStatus.VOID) ({ pending = Pending.DeletePayment(p) }) else null,
                        )
                    }
                }
            }

            if (bill.notes.isNotBlank() || bill.terms.isNotBlank()) {
                item(key = "notes") {
                    EditorSection(title = "Notes and terms") {
                        if (bill.notes.isNotBlank()) Text(bill.notes, style = MaterialTheme.typography.bodyMedium)
                        if (bill.notes.isNotBlank() && bill.terms.isNotBlank()) Spacer(Modifier.height(Studio.space.xs))
                        if (bill.terms.isNotBlank()) Text(bill.terms, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 6, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    if (signOpen) {
        val b0 = repo.bill(billId)
        com.lincyapps.studioledger.ui.components.SignaturePadSheet(
            title = "Client signature",
            hint = "Hand the phone to your client. Their signature is printed on this ${if (b0?.type == BillType.QUOTATION) "quotation" else "bill"}.",
            onDismiss = { signOpen = false },
            onSave = { bmp ->
                signOpen = false
                val f = java.io.File(java.io.File(ctx.filesDir, "signatures"), "$billId.png")
                val path = com.lincyapps.studioledger.ui.components.saveSignaturePng(bmp, f)
                val cur = repo.bill(billId)
                if (path != null && cur != null) {
                    repo.saveBill(cur.copy(clientSignaturePath = path, clientSignedAt = System.currentTimeMillis()))
                    burst = "Signed"
                } else Toast.makeText(ctx, "Couldn't save the signature. Try again.", Toast.LENGTH_SHORT).show()
            },
        )
    }
    SuccessBurst(message = burst.orEmpty(), visible = burst != null) {
        burst = null
        afterBurst?.invoke()
        afterBurst = null
    }
    }

    // ---------- dialogs & sheets ----------
    when (val pd = pending) {
        Pending.Void -> ConfirmDialog(
            title = "Void ${bill.number ?: kind}?",
            text = "Voiding is permanent. The number is kept and the PDF shows a VOID watermark. Payments stay on record.",
            confirm = "Void ${kind.lowercase()}", destructive = true, onDismiss = { pending = null },
            onConfirm = { repo.voidBill(bill.id); scope.launch { snackbar.showSnackbar("$kind voided") } },
        )
        Pending.Delete -> ConfirmDialog(
            title = "Delete this draft?", text = "The draft ${kind.lowercase()} will be removed. This can't be undone.",
            confirm = "Delete draft", destructive = true, onDismiss = { pending = null },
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
            confirm = "Group items", onDismiss = { pending = null },
            onConfirm = {
                val grouped = PdfGenerator.groupSimilarLines(bill)
                if (grouped.lines.size == bill.lines.size) Toast.makeText(ctx, "No matching items to group", Toast.LENGTH_SHORT).show()
                else { repo.saveBill(grouped); scope.launch { snackbar.showSnackbar("Grouped into ${grouped.lines.size} lines") } }
            },
        )
        Pending.ConvertInvoice -> ConfirmDialog(
            title = "Convert to invoice?",
            text = "A new draft invoice will be created with the same client, items and discounts. This quotation will be marked as converted.",
            confirm = "Make invoice", onDismiss = { pending = null },
            onConfirm = {
                val newId = repo.convertQuoteToInvoice(bill.id)
                if (newId != null) {
                    Toast.makeText(ctx, "Draft invoice created", Toast.LENGTH_SHORT).show()
                    nav.go(Routes.billEdit(billId = newId))
                }
            },
        )
        is Pending.DeletePayment -> if (pd.payment.amountPaise < 0) ConfirmDialog(
            title = "Delete this refund?",
            text = "The refund of ${Money.format(-pd.payment.amountPaise)} on ${Dates.format(pd.payment.date)} will be removed and the balance goes down again.",
            confirm = "Delete refund", destructive = true, onDismiss = { pending = null },
            onConfirm = { repo.deletePayment(bill.id, pd.payment.id); scope.launch { snackbar.showSnackbar("Refund deleted") } },
        ) else ConfirmDialog(
            title = "Delete this payment?",
            text = "${Money.format(pd.payment.amountPaise)} received on ${Dates.format(pd.payment.date)}${pd.payment.receiptNo?.let { " (receipt $it)" }.orEmpty()} will be removed. The receipt number is not reused.",
            confirm = "Delete payment", destructive = true, onDismiss = { pending = null },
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
                    afterBurst = {
                        scope.launch {
                            val r = snackbar.showSnackbar(
                                message = "${Money.format(saved.amountPaise)} recorded" + (saved.receiptNo?.let { " · $it" } ?: ""),
                                actionLabel = "Share receipt", withDismissAction = true, duration = SnackbarDuration.Long,
                            )
                            if (r == SnackbarResult.ActionPerformed) shareReceipt(updated, saved)
                        }
                    }
                    burst = "Payment saved"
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

/** The one hero: balance due (or the total once paid / for quotes), on the wedding-night gradient. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryHero(bill: Bill, t: BillTotals, kind: String, label: String, modifier: Modifier = Modifier) {
    val isQuote = bill.type == BillType.QUOTATION
    val issuedInvoice = !isQuote && bill.status == BillStatus.ISSUED
    val owing = issuedInvoice && t.balance > 0
    val overpaid = issuedInvoice && t.balance < 0
    val heroLabel = when {
        isQuote -> "Quote total"
        bill.status == BillStatus.DRAFT -> "Draft total"
        bill.status == BillStatus.VOID -> "Void total"
        owing -> "Balance due"
        overpaid -> "Overpaid by"
        t.grandTotal > 0 && t.balance <= 0 -> "Paid in full"
        else -> "Total"
    }
    val figure = when {
        owing -> t.balance
        overpaid -> -t.balance
        else -> t.grandTotal
    }
    val soft = Gradients.onHeroSoft
    HeroCard(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$kind ${bill.number ?: "draft"}, $label. $heroLabel ${Money.format(figure, alwaysDecimals = figure % 100 != 0L)}." +
                (if (!isQuote) " Total ${Money.format(t.grandTotal)}, paid ${Money.format(t.paidTotal)}." else "")
        },
    ) {
        Column(Modifier.padding(Studio.space.xl)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    kind + (if (bill.title.isNotBlank()) " · " + bill.title else ""),
                    style = MaterialTheme.typography.labelLarge, color = soft, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(Studio.space.xs))
                StatusPill(label, Gradients.onHero, Modifier.padding(top = Studio.space.xxs / 2))
            }
            Spacer(Modifier.height(Studio.space.md))
            Text(heroLabel, style = MaterialTheme.typography.titleMedium, color = soft)
            HeroFigure(Money.format(figure, alwaysDecimals = figure % 100 != 0L))
            Text(
                "Issued ${Dates.format(bill.issueDate)}" + (bill.dueDate?.let { (if (isQuote) " · valid till " else " · due ") + Dates.format(it) } ?: ""),
                style = MaterialTheme.typography.bodySmall, color = soft,
            )
            if (!isQuote) {
                Spacer(Modifier.height(Studio.space.md))
                if (t.grandTotal > 0) {
                    val frac = (t.paidTotal.toFloat() / t.grandTotal.toFloat()).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxWidth().height(Studio.space.xs).clip(RoundedCornerShape(Studio.radius.pill)).background(Gradients.onHero.copy(alpha = 0.22f))) {
                        Box(Modifier.fillMaxWidth(frac).height(Studio.space.xs).clip(RoundedCornerShape(Studio.radius.pill)).background(if (t.balance <= 0) Gradients.zari else Gradients.onHero))
                    }
                    Spacer(Modifier.height(Studio.space.md))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xxl), verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                    HeroMini("Total", t.grandTotal)
                    HeroMini("Paid", t.paidTotal)
                }
            }
            if (t.discountTotal > 0 || t.tax > 0 || t.roundOff != 0L) {
                Spacer(Modifier.height(Studio.space.md))
                Box(Modifier.fillMaxWidth().height(Studio.size.hairline).background(Gradients.onHero.copy(alpha = 0.22f)))
                Spacer(Modifier.height(Studio.space.xs))
                HeroKV("Subtotal", Money.format(t.subtotal))
                if (t.billDiscount > 0) HeroKV("Discount", "−" + Money.format(t.billDiscount))
                if (t.tax > 0) HeroKV("GST", Money.format(t.tax))
                if (t.roundOff != 0L) HeroKV("Round off", (if (t.roundOff > 0) "+" else "−") + Money.format(kotlin.math.abs(t.roundOff), alwaysDecimals = true))
            }
        }
    }
}

@Composable
private fun HeroKV(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = Studio.space.xxs / 2), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Gradients.onHeroSoft, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(Studio.space.xs))
        FitText(value, Studio.type.moneyS, color = Gradients.onHero, modifier = Modifier.weight(1f, fill = false), textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

@Composable
private fun IssueCard(nextNumber: String, kind: String, errors: List<String>, onIssue: () -> Unit, onFix: () -> Unit) {
    EditorSection {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AccentTile(Icons.Outlined.Verified, Accents.sindoor)
            Spacer(Modifier.width(Studio.space.sm))
            Column(Modifier.weight(1f)) {
                Text("This ${kind.lowercase()} is a draft", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text("Issue it to give it the next number:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                // The number stays on one line (shrinks if needed) so the financial year never splits.
                FitText(nextNumber, Studio.type.moneyS, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        AnimatedVisibility(errors.isNotEmpty()) {
            Column(
                Modifier.padding(top = Studio.space.sm).fillMaxWidth().clip(RoundedCornerShape(Studio.radius.tile))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f)).padding(Studio.space.sm),
            ) {
                Text("Fix these to issue", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(Studio.space.xxs))
                errors.forEach { e ->
                    Row(Modifier.padding(vertical = Studio.space.xxs / 2)) {
                        Icon(Icons.Outlined.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(Studio.size.iconSmall))
                        Spacer(Modifier.width(Studio.space.xs))
                        Text(e, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    }
                }
                TextButton(onClick = onFix, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Edit ${kind.lowercase()}") }
            }
        }
        Spacer(Modifier.height(Studio.space.sm))
        Button(onClick = onIssue, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) {
            Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.size(Studio.size.iconSmall))
            Spacer(Modifier.width(Studio.space.xs))
            Text("Issue ${kind.lowercase()}")
        }
    }
}

@Composable
private fun Banner(icon: ImageVector, title: String, text: String, accent: Accent, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(accent.bg())
            .then(if (onClick != null) Modifier.pressable(onClickLabel = title, onClick = onClick) else Modifier)
            .heightIn(min = Studio.space.touch).padding(Studio.space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = accent.fg())
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = accent.fg())
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private data class Action(val label: String, val icon: ImageVector, val accent: Accent, val onClick: () -> Unit)

@Composable
private fun ActionsGrid(
    bill: Bill, totals: BillTotals, hasBooking: Boolean,
    onSharePdf: () -> Unit, onWhatsAppPdf: () -> Unit, onWhatsAppMsg: () -> Unit, onPrint: () -> Unit,
    onRecordPayment: () -> Unit, onReminder: () -> Unit, onConvertInvoice: () -> Unit, onConvertBooking: () -> Unit,
    onClientSign: () -> Unit = {},
) {
    val isQuote = bill.type == BillType.QUOTATION
    val live = bill.status != BillStatus.VOID
    val actions = buildList {
        if (!isQuote && bill.status == BillStatus.ISSUED && totals.balance > 0) add(Action("Record payment", Icons.Outlined.Payments, Accents.mehendi, onRecordPayment))
        if (isQuote && (bill.status == BillStatus.ISSUED || bill.status == BillStatus.DRAFT)) add(Action("Make invoice", Icons.Outlined.SwapHoriz, Accents.plum, onConvertInvoice))
        add(Action("Share PDF", Icons.Outlined.PictureAsPdf, Accents.sindoor, onSharePdf))
        add(Action("WhatsApp PDF", Icons.Outlined.Share, Accents.peacock, onWhatsAppPdf))
        add(Action("WhatsApp text", Icons.AutoMirrored.Outlined.Chat, Accents.rose, onWhatsAppMsg))
        add(Action("Print", Icons.Outlined.Print, Accents.slate, onPrint))
        if (live) add(Action(if (bill.clientSignaturePath != null) "Client re-sign" else "Client signs", Icons.Outlined.Draw, Accents.plum, onClientSign))
        if (!isQuote && live && totals.balance > 0) add(Action("Send reminder", Icons.Outlined.NotificationsActive, Accents.haldi, onReminder))
        if (isQuote && live) add(Action(if (hasBooking) "Open booking" else "Make booking", Icons.Outlined.EventAvailable, Accents.clay, onConvertBooking))
    }
    // Three across normally; two when cramped; one at 320 dp with 200% text, so labels like "WhatsApp" never break mid-word.
    val cols = when {
        !isNarrow() -> 3
        !isNarrow(threshold = 200) -> 2
        else -> 1
    }
    Column(verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
        actions.chunked(cols).forEachIndexed { r, row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                row.forEachIndexed { c, a -> ActionTile(a, Modifier.weight(1f).fillMaxHeight().staggerIn(r * cols + c + 1, a.label)) }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ActionTile(a: Action, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card)
            .pressable(onClickLabel = a.label, onClick = a.onClick)
            .heightIn(min = Studio.size.rowMin)
            .padding(horizontal = Studio.space.xxs, vertical = Studio.space.sm)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AccentTile(a.icon, a.accent)
        Spacer(Modifier.height(Studio.space.xs))
        Text(a.label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun PreviewCard(state: PreviewState?, loading: Boolean, error: Boolean, onOpen: () -> Unit, onGroup: (() -> Unit)?) {
    EditorSection(title = "PDF preview", trailing = {
        if (state != null && !isNarrow()) Text("Tap to zoom", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }) {
        if (state?.fit?.tooManyLines == true) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = Studio.space.sm).clip(RoundedCornerShape(Studio.radius.tile)).background(Accents.haldi.bg())
                    .padding(horizontal = Studio.space.sm, vertical = Studio.space.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Too many lines for one page, so ${state.fit.collapsedLines} were combined. Group similar items?", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                if (onGroup != null) TextButton(onClick = onGroup) { Text("Group") }
            }
        }
        Box(
            Modifier.fillMaxWidth().aspectRatio(595f / 842f)
                .shadow(Studio.elevation.floating, RoundedCornerShape(Studio.radius.field))
                .clip(RoundedCornerShape(Studio.radius.field))
                .background(Color.White)
                .clickable(enabled = state != null, onClickLabel = "Zoom PDF", onClick = onOpen),
            contentAlignment = Alignment.Center,
        ) {
            val still = reducedMotion()
            Crossfade(targetState = state?.bitmap, animationSpec = if (still) snap() else tween(), label = "pdf") { bmp ->
                if (bmp != null) {
                    Image(bmp.asImageBitmap(), "Bill PDF preview", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                } else if (error) {
                    Column(Modifier.fillMaxSize().padding(Studio.space.md), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Outlined.ErrorOutline, null, tint = Accents.sindoor.strong)
                        Spacer(Modifier.height(Studio.space.xs))
                        Text("Preview didn't load. Sharing still works.", style = MaterialTheme.typography.bodySmall, color = Accents.slate.strong, textAlign = TextAlign.Center)
                    }
                } else {
                    Shimmer()
                }
            }
            if (loading && state != null) {
                CircularProgressIndicator(Modifier.align(Alignment.TopEnd).padding(Studio.space.sm).size(Studio.size.iconSmall), strokeWidth = Studio.size.statusBar)
            }
            if (state != null) {
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(Studio.space.sm).size(Studio.size.chip).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.ZoomIn, null, tint = Color.White, modifier = Modifier.size(Studio.size.iconSmall)) }
            }
        }
    }
}

@Composable
private fun Shimmer() {
    val tr = rememberInfiniteTransition(label = "shimmer")
    val pulse by tr.animateFloat(0.35f, 0.85f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "a")
    val a = if (reducedMotion()) 0.6f else pulse
    // The PDF page is always white paper, so the placeholder uses the light accent tints in both themes.
    val c = Accents.slate.tint
    Column(Modifier.fillMaxSize().padding(Studio.space.xl).alpha(a), verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(Studio.size.chip).clip(RoundedCornerShape(Studio.radius.field)).background(c))
            Spacer(Modifier.width(Studio.space.sm))
            Box(Modifier.weight(1f).height(Studio.space.sm).clip(RoundedCornerShape(Studio.space.xxs)).background(c))
            Spacer(Modifier.width(Studio.space.xl))
            Box(Modifier.weight(0.6f).height(Studio.space.md).clip(RoundedCornerShape(Studio.space.xxs)).background(c))
        }
        Box(Modifier.fillMaxWidth().height(Studio.size.hairline * 2).background(c))
        Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
            Box(Modifier.weight(1f).height(Studio.size.rowCompact).clip(RoundedCornerShape(Studio.radius.field)).background(c))
            Box(Modifier.weight(1f).height(Studio.size.rowCompact).clip(RoundedCornerShape(Studio.radius.field)).background(c))
        }
        repeat(6) { Box(Modifier.fillMaxWidth().height(Studio.space.sm).clip(RoundedCornerShape(Studio.space.xxs)).background(c)) }
        Spacer(Modifier.weight(1f))
        Text("Preparing PDF…", style = MaterialTheme.typography.labelSmall, color = Accents.slate.strong, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun ClientCard(client: Client?, onOpen: () -> Unit, onCall: () -> Unit, onWhatsApp: () -> Unit) {
    EditorSection(title = "Client") {
        if (client == null) {
            Text("No client linked. Edit the bill to choose one.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@EditorSection
        }
        val narrow = isNarrow()
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.tile)).pressable(onClickLabel = "Open client", onClick = onOpen)
                .heightIn(min = Studio.space.touch).padding(vertical = Studio.space.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(client.name, size = 46)
            Spacer(Modifier.width(Studio.space.sm))
            Column(Modifier.weight(1f)) {
                Text(client.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val sub = listOf(client.phone, client.city).filter { it.isNotBlank() }.joinToString(" · ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (client.phone.isNotBlank() && !narrow) {
                RoundIcon(Icons.Outlined.Call, "Call ${client.name}", onCall, Accents.peacock)
                RoundIcon(Icons.AutoMirrored.Outlined.Chat, "Message ${client.name} on WhatsApp", onWhatsApp, Accents.mehendi)
            }
        }
        // Cramped: the name keeps the full width and the contact buttons sit on their own row.
        if (client.phone.isNotBlank() && narrow) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                RoundIcon(Icons.Outlined.Call, "Call ${client.name}", onCall, Accents.peacock)
                RoundIcon(Icons.AutoMirrored.Outlined.Chat, "Message ${client.name} on WhatsApp", onWhatsApp, Accents.mehendi)
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, desc: String, onClick: () -> Unit, accent: Accent) {
    IconButton(onClick = onClick) {
        Box(Modifier.size(Studio.size.avatar).clip(CircleShape).background(accent.bg()), contentAlignment = Alignment.Center) {
            Icon(icon, desc, tint = accent.fg(), modifier = Modifier.size(Studio.size.iconSmall))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaymentRow(p: Payment, modifier: Modifier, onShare: (() -> Unit)?, onDelete: (() -> Unit)?) {
    val refund = p.amountPaise < 0
    val trial = p.kind == PayKind.TRIAL_CREDIT
    val accent = when {
        refund -> Accents.sindoor
        trial -> Accents.haldi
        else -> payMethodAccent(p.method)
    }
    val amountText = if (refund) "−" + Money.format(-p.amountPaise) else Money.format(p.amountPaise)
    Row(
        modifier.studioCard().padding(start = Studio.space.md, top = Studio.space.sm, bottom = Studio.space.sm, end = Studio.space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccentTile(
            when {
                refund -> Icons.AutoMirrored.Outlined.Undo
                trial -> Icons.Outlined.Verified
                else -> payMethodIcon(p.method)
            },
            accent,
        )
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs), itemVerticalAlignment = Alignment.CenterVertically) {
                FitText(amountText, Studio.type.figureM, color = if (refund) Studio.colors.owed else Studio.colors.figure)
                if (refund) StatusPill("Refund", Studio.colors.owed)
            }
            val method = when {
                refund -> "Refund"
                trial -> "Trial credit"
                else -> p.method.label + (if (p.method == PayMethod.UPI && !p.upiApp.isNullOrBlank()) " · ${p.upiApp}" else "")
            }
            Text("${Dates.format(p.date)} · $method", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val extra = listOfNotNull(
                p.receiptNo, p.kind.label.takeIf { !trial && !refund }, p.reference.ifBlank { null }, p.note.ifBlank { null }.takeIf { refund },
            ).joinToString(" · ")
            if (extra.isNotBlank()) Text(extra, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        val deleteLabel = if (refund) "Delete refund" else "Delete payment"
        if (isNarrow() && onShare != null && onDelete != null) {
            // Cramped: one menu instead of two trailing buttons, so the amount and date keep their room.
            var menu by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Receipt and delete options") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Share receipt") }, leadingIcon = { Icon(Icons.Outlined.Share, null) }, onClick = { menu = false; onShare() })
                    DropdownMenuItem(
                        text = { Text(deleteLabel, color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menu = false; onDelete() },
                    )
                }
            }
        } else {
            if (onShare != null) IconButton(onClick = onShare) { Icon(Icons.Outlined.Share, "Share receipt", tint = MaterialTheme.colorScheme.primary) }
            if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, deleteLabel, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = Studio.colors.card) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Studio.space.lg).padding(bottom = Studio.space.xl).imePadding(),
            verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
        ) {
            Text("Record payment", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            FitText("Balance due ${Money.format(balance)}", Studio.type.moneyS, color = Studio.colors.owed)
            key(presetNonce) {
                MoneyField(amount, { amount = it; error = null; if (it == balance && !nothingPaidYet) kind = PayKind.FINAL }, "Amount received")
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                listOf(0.25f, 0.5f, 1f).forEach { f ->
                    val v = if (f == 1f) balance else (balance * f).toLong() / 100 * 100
                    androidx.compose.material3.AssistChip(onClick = { amount = v; error = null; presetNonce++ }, label = { Text(if (f == 1f) "Full balance" else "${(f * 100).toInt()}%") })
                }
            }
            SheetLabel("Paid by")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs), verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                PayMethod.entries.forEach { m ->
                    MethodTile(m, selected = method == m) {
                        method = m
                        if (m != PayMethod.UPI) upiApp = null else if (upiApp == null) upiApp = UPI_APPS.first()
                    }
                }
            }
            AnimatedVisibility(method == PayMethod.UPI) {
                Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                    SheetLabel("UPI app")
                    ChoiceChips(UPI_APPS, upiApp, { it }, { upiApp = it })
                }
            }
            SheetLabel("Payment type")
            ChoiceChips(listOf(PayKind.ADVANCE, PayKind.PART, PayKind.FINAL), kind, { it.label }, { kind = it })
            DateField(date, { it?.let { d -> date = d } }, "Date received")
            Field(reference, { reference = it }, if (method == PayMethod.UPI) "UPI reference or UTR (optional)" else "Reference (optional)")
            Field(note, { note = it }, "Note (optional)")
            Spacer(Modifier.height(Studio.space.xxs))
            // Shown next to the button that triggered it, so it's seen even when the sheet is scrolled.
            AnimatedVisibility(error != null) { Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    error = when {
                        amount <= 0 -> "Enter an amount more than ₹0."
                        amount > balance -> "That's more than the balance. Enter ${Money.format(balance)} or less."
                        date > Dates.today() -> "The date is in the future. Pick today or earlier."
                        else -> null
                    }
                    if (error == null) onSave(
                        Payment(
                            id = newId(), date = date, amountPaise = amount, kind = kind, method = method,
                            upiApp = if (method == PayMethod.UPI) upiApp else null, reference = reference.trim(), note = note.trim(),
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch),
            ) { Text("Record payment", style = MaterialTheme.typography.titleSmall) }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

/** Payment method as a colour-coded tile: UPI peacock, Cash mehendi, Card plum, Bank haldi. */
@Composable
private fun MethodTile(m: PayMethod, selected: Boolean, onClick: () -> Unit) {
    val acc = payMethodAccent(m)
    val shape = RoundedCornerShape(Studio.radius.card)
    Row(
        Modifier.clip(shape)
            .background(if (selected) acc.bg() else Studio.colors.sunken)
            .then(if (selected) Modifier.border(Studio.size.hairline * 2, acc.fg(), shape) else Modifier)
            .pressable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .heightIn(min = Studio.space.touch)
            .padding(start = Studio.space.xs, end = Studio.space.sm, top = Studio.space.xs, bottom = Studio.space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccentTile(payMethodIcon(m), acc, size = Studio.size.chip)
        Spacer(Modifier.width(Studio.space.xs))
        Text(m.label, style = MaterialTheme.typography.labelLarge, color = if (selected) acc.fg() else MaterialTheme.colorScheme.onSurface)
        if (selected) {
            Spacer(Modifier.width(Studio.space.xxs))
            Icon(Icons.Outlined.CheckCircle, null, tint = acc.fg(), modifier = Modifier.size(Studio.size.iconSmall))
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
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.94f))) {
            Image(
                bitmap.asImageBitmap(), "PDF page", contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(Studio.space.sm)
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
                modifier = Modifier.statusBarsPadding().padding(Studio.space.sm).align(Alignment.TopEnd).clip(CircleShape).background(Color.White.copy(alpha = 0.15f)),
            ) { Icon(Icons.Outlined.Close, "Close", tint = Color.White) }
            Text(
                "Pinch to zoom · double-tap to reset", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(Studio.space.md),
            )
        }
    }
}
