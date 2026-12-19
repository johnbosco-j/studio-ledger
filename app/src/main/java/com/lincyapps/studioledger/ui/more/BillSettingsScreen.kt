package com.lincyapps.studioledger.ui.more

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lincyapps.studioledger.data.BillSettings
import com.lincyapps.studioledger.data.ResetMode
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.TimeField
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Studio
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.Tag
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import java.time.LocalDate

private val GST_RATES = listOf(0, 500, 1200, 1800, 2800)

/** Same period key the repository uses, so changing the reset mode never triggers a surprise restart. */
private fun periodKeyFor(mode: ResetMode, date: LocalDate): String = when (mode) {
    ResetMode.NEVER -> ""
    ResetMode.FINANCIAL_YEAR -> {
        val start = if (date.monthValue >= 4) date.year else date.year - 1
        "%02d-%02d".format(start % 100, (start + 1) % 100)
    }
    ResetMode.CALENDAR_YEAR -> date.year.toString()
}

private fun cleanPrefix(s: String) = s.uppercase().filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillSettingsScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val context = LocalContext.current
    val init = remember { repo.data.value.settings }

    var invPrefix by rememberSaveable { mutableStateOf(init.invoicePrefix) }
    var qtPrefix by rememberSaveable { mutableStateOf(init.quotePrefix) }
    var rcPrefix by rememberSaveable { mutableStateOf(init.receiptPrefix) }
    var nextInv by rememberSaveable { mutableStateOf(init.nextInvoiceNo.toString()) }
    var nextQt by rememberSaveable { mutableStateOf(init.nextQuoteNo.toString()) }
    var nextRc by rememberSaveable { mutableStateOf(init.nextReceiptNo.toString()) }
    var pad by rememberSaveable { mutableStateOf(init.padWidth.coerceIn(3, 6)) }
    var reset by rememberSaveable { mutableStateOf(init.resetMode) }
    var gstOn by rememberSaveable { mutableStateOf(init.gstEnabled) }
    var gstRate by rememberSaveable { mutableStateOf(init.gstRateBp) }
    var gstIncl by rememberSaveable { mutableStateOf(init.gstInclusive) }
    var roundOff by rememberSaveable { mutableStateOf(init.roundOffEnabled) }
    var validity by rememberSaveable { mutableStateOf(init.quoteValidityDays.toString()) }
    var words by rememberSaveable { mutableStateOf(init.showAmountInWords) }
    var signature by rememberSaveable { mutableStateOf(init.showSignature) }
    var showUpi by rememberSaveable { mutableStateOf(init.showUpi) }
    var quotePolicy by rememberSaveable { mutableStateOf(init.defaultQuotePolicyId) }
    var invoicePolicy by rememberSaveable { mutableStateOf(init.defaultInvoicePolicyId) }
    var earlyBefore by rememberSaveable { mutableStateOf(init.earlyMorningBeforeMin) }
    val live by repo.data.collectAsStateWithLifecycle()
    val policies = live.policies

    fun numErr(t: String): String? = t.toIntOrNull().let { if (it == null || it < 1) "Must be 1 or more" else if (it > 9_999_999) "Too large" else null }
    fun lowerWarn(t: String, cur: Int): String? = t.toIntOrNull()?.let { if (it in 1 until cur) "Lower than $cur — numbers may repeat" else null }
    val errInv = numErr(nextInv); val errQt = numErr(nextQt); val errRc = numErr(nextRc)
    val validityErr = validity.toIntOrNull().let { if (it == null || it !in 1..365) "1 to 365 days" else null }
    val prefixErr = if (invPrefix.isBlank() || qtPrefix.isBlank() || rcPrefix.isBlank()) "Prefixes can't be empty" else null

    val draft: BillSettings = init.copy(
        invoicePrefix = invPrefix.ifBlank { "INV" }, quotePrefix = qtPrefix.ifBlank { "QT" }, receiptPrefix = rcPrefix.ifBlank { "RCPT" },
        nextInvoiceNo = nextInv.toIntOrNull()?.coerceAtLeast(1) ?: init.nextInvoiceNo,
        nextQuoteNo = nextQt.toIntOrNull()?.coerceAtLeast(1) ?: init.nextQuoteNo,
        nextReceiptNo = nextRc.toIntOrNull()?.coerceAtLeast(1) ?: init.nextReceiptNo,
        padWidth = pad, resetMode = reset, gstEnabled = gstOn, gstRateBp = gstRate, gstInclusive = gstIncl, roundOffEnabled = roundOff,
        quoteValidityDays = validity.toIntOrNull()?.coerceIn(1, 365) ?: init.quoteValidityDays,
        showAmountInWords = words, showSignature = signature, showUpi = showUpi,
        defaultQuotePolicyId = quotePolicy, defaultInvoicePolicyId = invoicePolicy, earlyMorningBeforeMin = earlyBefore,
    )
    val today = LocalDate.now()

    fun save() {
        if (errInv != null || errQt != null || errRc != null || validityErr != null || prefixErr != null) {
            context.toast(prefixErr ?: "Fix the fields marked in red, then save"); return
        }
        val latest = repo.data.value.settings
        val ids = repo.data.value.policies.map { it.id }.toSet()
        // Start from the latest saved settings so values changed elsewhere (backup time, reminders) are kept.
        val s = latest.copy(
            invoicePrefix = draft.invoicePrefix, quotePrefix = draft.quotePrefix, receiptPrefix = draft.receiptPrefix,
            nextInvoiceNo = draft.nextInvoiceNo, nextQuoteNo = draft.nextQuoteNo, nextReceiptNo = draft.nextReceiptNo,
            padWidth = draft.padWidth, resetMode = draft.resetMode, gstEnabled = draft.gstEnabled, gstRateBp = draft.gstRateBp,
            gstInclusive = draft.gstInclusive, roundOffEnabled = draft.roundOffEnabled, quoteValidityDays = draft.quoteValidityDays,
            showAmountInWords = draft.showAmountInWords, showSignature = draft.showSignature, showUpi = draft.showUpi,
            defaultQuotePolicyId = quotePolicy?.takeIf { it in ids }, defaultInvoicePolicyId = invoicePolicy?.takeIf { it in ids },
            earlyMorningBeforeMin = earlyBefore,
            lastResetKey = if (reset != latest.resetMode) periodKeyFor(reset, today) else latest.lastResetKey,
        )
        repo.saveSettings(s)
        context.toast("Bill settings saved")
        nav.popBackStack()
    }

    Scaffold(
        topBar = {
            BackTopBar("Bill settings", onBack = { nav.popBackStack() }, actions = { TextButton(onClick = { save() }) { Text("Save") } })
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = Studio.space.gutter).padding(top = Studio.space.xs, bottom = Studio.space.xxl),
        ) {
            // live preview
            WhiteCard {
                Column(Modifier.padding(Studio.space.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AccentTile(Icons.Outlined.Tag, Accents.haldi)
                        Spacer(Modifier.width(Studio.space.sm))
                        Text("Next numbers", style = MaterialTheme.typography.headlineSmall)
                    }
                    Spacer(Modifier.height(Studio.space.xs))
                    PreviewLine("Invoice", repo.formatNumber(draft, draft.invoicePrefix, draft.nextInvoiceNo, today))
                    PreviewLine("Quotation", repo.formatNumber(draft, draft.quotePrefix, draft.nextQuoteNo, today))
                    PreviewLine("Receipt", repo.formatNumber(draft, draft.receiptPrefix, draft.nextReceiptNo, today))
                }
            }

            TitledCard("Numbering") {
                Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                    Field(invPrefix, { invPrefix = cleanPrefix(it) }, "Invoice prefix", Modifier.weight(1f))
                    Field(nextInv, { nextInv = it.filter(Char::isDigit).take(7) }, "Next no.", Modifier.weight(1f), keyboard = KeyboardType.Number, error = errInv ?: lowerWarn(nextInv, init.nextInvoiceNo))
                }
                Spacer(Modifier.height(Studio.space.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                    Field(qtPrefix, { qtPrefix = cleanPrefix(it) }, "Quotation prefix", Modifier.weight(1f))
                    Field(nextQt, { nextQt = it.filter(Char::isDigit).take(7) }, "Next no.", Modifier.weight(1f), keyboard = KeyboardType.Number, error = errQt ?: lowerWarn(nextQt, init.nextQuoteNo))
                }
                Spacer(Modifier.height(Studio.space.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                    Field(rcPrefix, { rcPrefix = cleanPrefix(it) }, "Receipt prefix", Modifier.weight(1f))
                    Field(nextRc, { nextRc = it.filter(Char::isDigit).take(7) }, "Next no.", Modifier.weight(1f), keyboard = KeyboardType.Number, error = errRc ?: lowerWarn(nextRc, init.nextReceiptNo))
                }
                if (prefixErr != null) Text(prefixErr, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(Studio.space.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RowTexts("Digits", "Pads numbers with zeros, e.g. ${"7".padStart(pad, '0')}", Modifier.weight(1f))
                    IconButton(onClick = { pad = (pad - 1).coerceAtLeast(3) }, enabled = pad > 3) { Icon(Icons.Outlined.Remove, "Fewer digits") }
                    Text("$pad", style = MaterialTheme.typography.titleMedium.merge(MoneyStyle), modifier = Modifier.width(Studio.space.xl), textAlign = TextAlign.Center)
                    IconButton(onClick = { pad = (pad + 1).coerceAtMost(6) }, enabled = pad < 6) { Icon(Icons.Outlined.Add, "More digits") }
                }
                Spacer(Modifier.height(Studio.space.xs))
                Text("Restart numbering", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Studio.space.xxs))
                ChoiceChips(ResetMode.entries.toList(), reset, { it.label }, { reset = it })
                if (reset == ResetMode.FINANCIAL_YEAR) {
                    Spacer(Modifier.height(Studio.space.xxs))
                    Text("Numbers restart at 1 every April and include the year, e.g. INV/25-26/0001.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            TitledCard("GST defaults for new bills") {
                SwitchRow("Charge GST", "Turn off if you are not GST registered", gstOn) { gstOn = it }
                if (gstOn) {
                    Spacer(Modifier.height(Studio.space.xs))
                    Text("Rate", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Studio.space.xxs))
                    ChoiceChips(GST_RATES, gstRate, { "${it / 100}%" }, { gstRate = it })
                    Spacer(Modifier.height(Studio.space.xxs))
                    SwitchRow("Prices include GST", "Tax is taken out of the price instead of added on top", gstIncl) { gstIncl = it }
                    if (repo.data.value.profile.gstin.isBlank()) {
                        Spacer(Modifier.height(Studio.space.xxs))
                        Text("Add your GSTIN in Business profile so it prints on tax invoices.", style = MaterialTheme.typography.bodySmall, color = Studio.colors.partial)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = Studio.space.xs), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchRow("Round off totals", "Grand total to the nearest rupee", roundOff) { roundOff = it }
            }

            TitledCard("Quotations") {
                Field(validity, { validity = it.filter(Char::isDigit).take(3) }, "Valid for", keyboard = KeyboardType.Number, suffix = "days", error = validityErr)
            }

            TitledCard("Default terms", action = { TextButton(onClick = { nav.go(Routes.POLICIES) }) { Text("Edit policies") } }) {
                if (policies.isEmpty()) {
                    Text("No policies yet. Add one in Terms & policies to print it on new bills.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val opts: List<String?> = listOf<String?>(null) + policies.map { it.id }
                    fun label(id: String?) = if (id == null) "Profile terms" else policies.firstOrNull { it.id == id }?.title?.ifBlank { "Untitled" } ?: "Removed"
                    FieldLabel("For new quotations")
                    ChoiceChips(opts, quotePolicy?.takeIf { id -> policies.any { it.id == id } }, ::label, { quotePolicy = it })
                    Spacer(Modifier.height(Studio.space.sm))
                    FieldLabel("For new invoices")
                    ChoiceChips(opts, invoicePolicy?.takeIf { id -> policies.any { it.id == id } }, ::label, { invoicePolicy = it })
                    Spacer(Modifier.height(Studio.space.xxs))
                    Text("\"Profile terms\" uses the terms in your Business profile.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            TitledCard("Bookings") {
                TimeField(earlyBefore, { m -> if (m != null) earlyBefore = m }, "Early-morning starts before")
                Spacer(Modifier.height(Studio.space.xxs))
                Text("Events that start before this time count as early-morning starts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            TitledCard("PDF") {
                SwitchRow("Amount in words", "e.g. Rupees Twelve Thousand Only", words) { words = it }
                SwitchRow("Signature", "Prints your signature image if added", signature) { signature = it }
                SwitchRow("UPI ID", "Shows your UPI ID for quick payment", showUpi) { showUpi = it }
            }

            Spacer(Modifier.height(Studio.space.xl))
            Button(onClick = { save() }, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) { Text("Save settings") }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
private fun PreviewLine(label: String, value: String) {
    // The number moves under its label when space runs out, and shrinks rather than splitting "INV/26-27/0001".
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(vertical = Studio.space.xxs),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = Studio.space.sm))
        androidx.compose.foundation.text.BasicText(
            value, maxLines = 1,
            style = MaterialTheme.typography.titleSmall.merge(MoneyStyle).copy(color = MaterialTheme.colorScheme.primary),
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
                minFontSize = MaterialTheme.typography.labelSmall.fontSize,
                maxFontSize = MaterialTheme.typography.titleSmall.fontSize,
            ),
        )
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)
            .toggleable(value = checked, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = onChange)
            .padding(vertical = Studio.space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowTexts(title, subtitle, Modifier.weight(1f))
        Spacer(Modifier.width(Studio.space.sm))
        Switch(checked = checked, onCheckedChange = null)
    }
}
