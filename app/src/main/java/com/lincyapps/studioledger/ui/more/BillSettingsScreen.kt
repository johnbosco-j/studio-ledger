package com.lincyapps.studioledger.ui.more

import androidx.compose.foundation.clickable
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
import com.lincyapps.studioledger.data.BillSettings
import com.lincyapps.studioledger.data.ResetMode
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.SectionCard
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import com.lincyapps.studioledger.ui.theme.Warning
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
    )
    val today = LocalDate.now()

    fun save() {
        if (errInv != null || errQt != null || errRc != null || validityErr != null || prefixErr != null) {
            context.toast(prefixErr ?: "Please fix the highlighted fields"); return
        }
        val latest = repo.data.value.settings
        val s = draft.copy(
            remindersEnabled = latest.remindersEnabled, onboarded = latest.onboarded,
            lastResetKey = if (reset != latest.resetMode) periodKeyFor(reset, today) else latest.lastResetKey,
        )
        repo.saveSettings(s)
        context.toast("Bill settings saved")
        nav.popBackStack()
    }

    Scaffold(
        topBar = {
            BackTopBar("Bill & invoice settings", onBack = { nav.popBackStack() }, actions = { TextButton(onClick = { save() }) { Text("Save") } })
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // live preview
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Next numbers", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    PreviewLine("Invoice", repo.formatNumber(draft, draft.invoicePrefix, draft.nextInvoiceNo, today))
                    PreviewLine("Quotation", repo.formatNumber(draft, draft.quotePrefix, draft.nextQuoteNo, today))
                    PreviewLine("Receipt", repo.formatNumber(draft, draft.receiptPrefix, draft.nextReceiptNo, today))
                }
            }

            SectionCard(title = "Numbering") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(invPrefix, { invPrefix = cleanPrefix(it) }, "Invoice prefix", Modifier.weight(1f))
                    Field(nextInv, { nextInv = it.filter(Char::isDigit).take(7) }, "Next no.", Modifier.weight(1f), keyboard = KeyboardType.Number, error = errInv ?: lowerWarn(nextInv, init.nextInvoiceNo))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(qtPrefix, { qtPrefix = cleanPrefix(it) }, "Quotation prefix", Modifier.weight(1f))
                    Field(nextQt, { nextQt = it.filter(Char::isDigit).take(7) }, "Next no.", Modifier.weight(1f), keyboard = KeyboardType.Number, error = errQt ?: lowerWarn(nextQt, init.nextQuoteNo))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(rcPrefix, { rcPrefix = cleanPrefix(it) }, "Receipt prefix", Modifier.weight(1f))
                    Field(nextRc, { nextRc = it.filter(Char::isDigit).take(7) }, "Next no.", Modifier.weight(1f), keyboard = KeyboardType.Number, error = errRc ?: lowerWarn(nextRc, init.nextReceiptNo))
                }
                if (prefixErr != null) Text(prefixErr, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RowTexts("Digits", "Pads numbers with zeros, e.g. ${"7".padStart(pad, '0')}", Modifier.weight(1f))
                    IconButton(onClick = { pad = (pad - 1).coerceAtLeast(3) }, enabled = pad > 3) { Icon(Icons.Outlined.Remove, "Fewer digits") }
                    Text("$pad", style = MaterialTheme.typography.titleMedium.merge(MoneyStyle), modifier = Modifier.width(24.dp), textAlign = TextAlign.Center)
                    IconButton(onClick = { pad = (pad + 1).coerceAtMost(6) }, enabled = pad < 6) { Icon(Icons.Outlined.Add, "More digits") }
                }
                Spacer(Modifier.height(10.dp))
                Text("Restart numbering", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ChoiceChips(ResetMode.entries.toList(), reset, { it.label }, { reset = it })
                if (reset == ResetMode.FINANCIAL_YEAR) {
                    Spacer(Modifier.height(4.dp))
                    Text("Numbers restart at 1 every April and include the year, e.g. INV/25-26/0001.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SectionCard(title = "GST defaults for new bills") {
                SwitchRow("Charge GST", "Turn off if you are not GST registered", gstOn) { gstOn = it }
                if (gstOn) {
                    Spacer(Modifier.height(8.dp))
                    Text("Rate", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    ChoiceChips(GST_RATES, gstRate, { "${it / 100}%" }, { gstRate = it })
                    Spacer(Modifier.height(4.dp))
                    SwitchRow("Prices include GST", "Tax is taken out of the price instead of added on top", gstIncl) { gstIncl = it }
                    if (repo.data.value.profile.gstin.isBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Add your GSTIN in Business profile so it prints on tax invoices.", style = MaterialTheme.typography.bodySmall, color = Warning)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SwitchRow("Round off totals", "Grand total to the nearest rupee", roundOff) { roundOff = it }
            }

            SectionCard(title = "Quotations") {
                Field(validity, { validity = it.filter(Char::isDigit).take(3) }, "Valid for", keyboard = KeyboardType.Number, suffix = "days", error = validityErr)
            }

            SectionCard(title = "PDF") {
                SwitchRow("Amount in words", "e.g. Rupees Twelve Thousand Only", words) { words = it }
                SwitchRow("Signature", "Prints your signature image if added", signature) { signature = it }
                SwitchRow("UPI ID", "Shows your UPI ID for quick payment", showUpi) { showUpi = it }
            }

            Button(onClick = { save() }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Save settings") }
        }
    }
}

@Composable
private fun PreviewLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall.merge(MoneyStyle), color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        RowTexts(title, subtitle, Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
