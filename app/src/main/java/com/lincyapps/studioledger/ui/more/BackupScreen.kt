package com.lincyapps.studioledger.ui.more

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.backup.BackupManager
import com.lincyapps.studioledger.notify.Reminders
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.HeroCard
import com.lincyapps.studioledger.ui.components.SuccessBurst
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.ButtonDefaults
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private enum class CsvRange(val label: String) { ALL("All time"), THIS_MONTH("This month"), LAST_MONTH("Last month"), THIS_FY("This financial year") }

private fun CsvRange.toRange(today: LocalDate = LocalDate.now()): LongRange? = when (this) {
    CsvRange.ALL -> null
    CsvRange.THIS_MONTH -> today.withDayOfMonth(1).toEpochDay()..today.withDayOfMonth(today.lengthOfMonth()).toEpochDay()
    CsvRange.LAST_MONTH -> today.minusMonths(1).let { it.withDayOfMonth(1).toEpochDay()..it.withDayOfMonth(it.lengthOfMonth()).toEpochDay() }
    CsvRange.THIS_FY -> {
        val start = LocalDate.of(if (today.monthValue >= 4) today.year else today.year - 1, 4, 1)
        start.toEpochDay()..start.plusYears(1).minusDays(1).toEpochDay()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    var range by rememberSaveable { mutableStateOf(CsvRange.ALL) }
    var celebrate by remember { mutableStateOf(false) }

    fun run(label: String, block: suspend () -> String) {
        if (busy != null) return
        busy = label
        scope.launch {
            try {
                val msg = block()
                context.toast(msg, long = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                context.toast(e.message?.takeIf { it.isNotBlank() } ?: "That didn't work. Check the file and try again.", long = true)
            } finally {
                busy = null
            }
        }
    }

    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) run("Saving backup…") {
            val r = withContext(Dispatchers.IO) { BackupManager.writeBackup(context, repo, uri) }
            repo.markBackedUp()
            celebrate = true
            "Backup saved: ${plural(r.clients, "client")}, ${plural(r.bills, "bill")}, ${plural(r.photos, "photo")}"
        }
    }
    val openRestore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = uri
    }
    val createBillsCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) run("Exporting bills…") {
            val snapshot = repo.data.value
            val n = withContext(Dispatchers.IO) { BackupManager.writeBillsCsv(context, snapshot, uri, range.toRange()) }
            if (n == 0) "No bills in ${range.label.lowercase()}. The file has headings only." else "Exported ${plural(n, "bill")}"
        }
    }
    val createPaymentsCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) run("Exporting payments…") {
            val snapshot = repo.data.value
            val n = withContext(Dispatchers.IO) { BackupManager.writePaymentsCsv(context, snapshot, uri, range.toRange()) }
            if (n == 0) "No payments in ${range.label.lowercase()}. The file has headings only." else "Exported ${plural(n, "payment")}"
        }
    }
    val createExpensesCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) run("Exporting expenses…") {
            val snapshot = repo.data.value
            val n = withContext(Dispatchers.IO) { BackupManager.writeExpensesCsv(context, snapshot, uri, range.toRange()) }
            if (n == 0) "No expenses in ${range.label.lowercase()}. The file has headings only." else "Exported ${plural(n, "expense")}"
        }
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = { BackTopBar("Backup & export", onBack = { nav.popBackStack() }) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(busy != null) {
                Column(Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(
                        busy.orEmpty(), style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = Studio.space.gutter, vertical = Studio.space.xxs)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
            Column(
                Modifier.widthIn(max = Studio.space.maxContent).fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = Studio.space.gutter).padding(top = Studio.space.xs, bottom = Studio.space.xxl),
            ) {
                BackupHero(
                    lastBackupAt = data.settings.lastBackupAt,
                    summary = "${plural(data.clients.size, "client")} · ${plural(data.bills.size, "bill")} · ${plural(data.bookings.size, "booking")} · ${plural(data.photos.size, "photo")}",
                    enabled = busy == null,
                    modifier = Modifier.staggerIn(0, "hero"),
                ) { createBackup.launch(BackupManager.backupFileName()) }

                Row(Modifier.padding(top = Studio.space.md, start = Studio.space.xxs, end = Studio.space.xxs), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Studio.size.iconSmall))
                    Spacer(Modifier.width(Studio.space.xs))
                    Text(
                        "Your data lives only on this phone. Uninstalling the app deletes it, so keep the backup file on Google Drive or send it to yourself.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                SectionTitle("Restore")
                WhiteCard(Modifier.staggerIn(1, "restore")) {
                    Column(Modifier.padding(Studio.space.md)) {
                        ActionHeader(Icons.Outlined.Restore, Accents.haldi, "Load a backup file", "Replaces everything in the app with the backup, including logo, signature and look photos.")
                        Spacer(Modifier.height(Studio.space.sm))
                        OutlinedButton(
                            onClick = { openRestore.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/json", "application/octet-stream")) },
                            enabled = busy == null, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch),
                        ) { Text("Choose backup file") }
                    }
                }

                SectionTitle("Export to spreadsheet")
                WhiteCard(Modifier.staggerIn(2, "csv")) {
                    Column(Modifier.padding(Studio.space.md)) {
                        ActionHeader(Icons.Outlined.TableChart, Accents.peacock, "CSV files", "Open in Excel or Google Sheets. Handy for your accountant. Amounts are in rupees.")
                        Spacer(Modifier.height(Studio.space.sm))
                        FieldLabel("Period")
                        ChoiceChips(CsvRange.entries.toList(), range, { it.label }, { range = it })
                        Spacer(Modifier.height(Studio.space.sm))
                        Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                            CsvButton(Icons.AutoMirrored.Outlined.ReceiptLong, "Export bills", busy == null) { createBillsCsv.launch(BackupManager.csvFileName("bills")) }
                            CsvButton(Icons.Outlined.Payments, "Export payments", busy == null) { createPaymentsCsv.launch(BackupManager.csvFileName("payments")) }
                            CsvButton(Icons.Outlined.ShoppingBag, "Export expenses", busy == null) { createExpensesCsv.launch(BackupManager.csvFileName("expenses")) }
                        }
                    }
                }
            }
        }
    }
    SuccessBurst("Backup saved", visible = celebrate) { celebrate = false }
    }

    pendingRestore?.let { uri ->
        ConfirmDialog(
            title = "Restore this backup?",
            text = "This replaces all current data: clients, bills, bookings, expenses, photos and settings. Make a backup first if you're not sure. This can't be undone.",
            confirm = "Replace my data", destructive = true,
            onDismiss = { pendingRestore = null },
            onConfirm = {
                run("Restoring…") {
                    val restored = withContext(Dispatchers.IO) { BackupManager.restore(context, repo, uri) }
                    runCatching { Reminders.rescheduleAll(context, restored) }
                    "Restored ${plural(restored.clients.size, "client")}, ${plural(restored.bills.size, "bill")}, ${plural(restored.photos.size, "photo")}"
                }
            },
        )
    }
}

@Composable
private fun ActionHeader(icon: ImageVector, accent: Accent, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        AccentTile(icon, accent)
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CsvButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) {
        Icon(icon, null, modifier = Modifier.size(Studio.size.iconSmall))
        Spacer(Modifier.width(Studio.space.xs))
        Text(label, maxLines = 2, textAlign = TextAlign.Center)
    }
}

private val backupWhen = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH)

/** Hero: how long since the last backup, with the main action on the card. */
@Composable
private fun BackupHero(lastBackupAt: Long, summary: String, enabled: Boolean, modifier: Modifier = Modifier, onBackup: () -> Unit) {
    val never = lastBackupAt <= 0L
    HeroCard(modifier) {
        Column(Modifier.padding(Studio.space.xl)) {
            Text("Last backup", style = MaterialTheme.typography.titleMedium, color = Gradients.onHeroSoft)
            Spacer(Modifier.height(Studio.space.xxs))
            BasicText(
                backupAgo(lastBackupAt),
                style = Studio.type.figureHero.copy(color = Gradients.onHero),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = Studio.type.figureM.fontSize, maxFontSize = Studio.type.figureHero.fontSize),
            )
            Text(
                if (never) "Save a copy so a lost or broken phone doesn't lose your bills."
                else Instant.ofEpochMilli(lastBackupAt).atZone(ZoneId.systemDefault()).format(backupWhen),
                style = MaterialTheme.typography.bodyMedium, color = Gradients.onHeroSoft,
            )
            Spacer(Modifier.height(Studio.space.md))
            Text(summary, style = MaterialTheme.typography.bodySmall, color = Gradients.onHeroSoft)
            Spacer(Modifier.height(Studio.space.lg))
            Button(
                onClick = onBackup, enabled = enabled,
                colors = ButtonDefaults.buttonColors(containerColor = Gradients.onHero, contentColor = Gradients.heroMid),
                modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch),
            ) {
                Icon(Icons.Outlined.Backup, null, modifier = Modifier.size(Studio.size.iconSmall))
                Spacer(Modifier.width(Studio.space.xs))
                Text("Back up now", maxLines = 2, textAlign = TextAlign.Center)
            }
        }
    }
}
