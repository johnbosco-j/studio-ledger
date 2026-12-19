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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.backup.BackupManager
import com.lincyapps.studioledger.notify.Reminders
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.SectionCard
import com.lincyapps.studioledger.ui.theme.Info
import com.lincyapps.studioledger.ui.theme.Success
import com.lincyapps.studioledger.ui.theme.Warning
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
                context.toast(e.message?.takeIf { it.isNotBlank() } ?: "Something went wrong", long = true)
            } finally {
                busy = null
            }
        }
    }

    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) run("Saving backup…") {
            val r = withContext(Dispatchers.IO) { BackupManager.writeBackup(context, repo, uri) }
            "Backup saved · ${r.clients} clients, ${r.bills} bills, ${r.bookings} bookings"
        }
    }
    val openRestore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = uri
    }
    val createBillsCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) run("Exporting bills…") {
            val snapshot = repo.data.value
            val n = withContext(Dispatchers.IO) { BackupManager.writeBillsCsv(context, snapshot, uri, range.toRange()) }
            "Exported $n bill${if (n == 1) "" else "s"}"
        }
    }
    val createPaymentsCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) run("Exporting payments…") {
            val snapshot = repo.data.value
            val n = withContext(Dispatchers.IO) { BackupManager.writePaymentsCsv(context, snapshot, uri, range.toRange()) }
            "Exported $n payment${if (n == 1) "" else "s"}"
        }
    }

    Scaffold(topBar = { BackTopBar("Backup & export", onBack = { nav.popBackStack() }) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            AnimatedVisibility(busy != null) {
                Column(Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(busy.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                }
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Outlined.Lock, MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Your data lives only on this phone", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${data.clients.size} clients · ${data.bills.size} bills · ${data.bookings.size} bookings · ${data.services.size} services",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                SectionCard {
                    ActionHeader(Icons.Outlined.Backup, Success, "Back up", "Save everything — clients, bills, bookings, settings, logo and signature — to one .zip file. Keep it on Google Drive or send it to yourself.")
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { createBackup.launch(BackupManager.backupFileName()) }, enabled = busy == null, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Create backup file")
                    }
                }

                SectionCard {
                    ActionHeader(Icons.Outlined.Restore, Warning, "Restore", "Load a Studio Ledger backup file. This replaces all data currently in the app.")
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { openRestore.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/json", "application/octet-stream")) },
                        enabled = busy == null, modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text("Choose backup file") }
                }

                SectionCard {
                    ActionHeader(Icons.Outlined.TableChart, Info, "Export to spreadsheet", "CSV files open in Excel or Google Sheets — handy for your accountant. Amounts are in rupees.")
                    Spacer(Modifier.height(12.dp))
                    ChoiceChips(CsvRange.entries.toList(), range, { it.label }, { range = it })
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(onClick = { createBillsCsv.launch(BackupManager.csvFileName("bills")) }, enabled = busy == null, modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Bills")
                        }
                        FilledTonalButton(onClick = { createPaymentsCsv.launch(BackupManager.csvFileName("payments")) }, enabled = busy == null, modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Outlined.Payments, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Payments")
                        }
                    }
                }

                Text(
                    "Tip: make a backup before changing phones or clearing app data — uninstalling the app deletes everything stored in it.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }

    pendingRestore?.let { uri ->
        ConfirmDialog(
            title = "Restore this backup?",
            text = "This replaces all current data — clients, bills, bookings, enquiries, services and settings. Consider backing up first. This can't be undone.",
            confirm = "Replace & restore", destructive = true,
            onDismiss = { pendingRestore = null },
            onConfirm = {
                run("Restoring…") {
                    val restored = withContext(Dispatchers.IO) { BackupManager.restore(context, repo, uri) }
                    runCatching { Reminders.rescheduleAll(context, restored) }
                    "Restored · ${restored.clients.size} clients, ${restored.bills.size} bills, ${restored.bookings.size} bookings"
                }
            },
        )
    }
}

@Composable
private fun ActionHeader(icon: ImageVector, tint: Color, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        IconTile(icon, tint)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
