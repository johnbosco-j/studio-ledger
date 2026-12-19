package com.lincyapps.studioledger.ui.more

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.EnquiryStatus
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.notify.Reminders
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.HeroCard
import com.lincyapps.studioledger.ui.components.TabTopBar
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

private fun appVersion(context: Context): String = runCatching {
    val pm = context.packageManager
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    else @Suppress("DEPRECATION") pm.getPackageInfo(context.packageName, 0)
    info.versionName ?: "1.0"
}.getOrDefault("1.0")

private val BACKUP_REMINDER_OPTIONS = listOf(0, 7, 14, 30)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val p = data.profile
    val s = data.settings
    val openEnquiries = data.enquiries.count { it.status == EnquiryStatus.NEW || it.status == EnquiryStatus.FOLLOW_UP || it.status == EnquiryStatus.QUOTED }
    val version = remember { appVersion(context) }
    val addOns = data.services.count { it.isAddOn }
    val monthSpent = remember(data.expenses) {
        val ym = YearMonth.now()
        data.expenses.filter { YearMonth.from(LocalDate.ofEpochDay(it.date)) == ym }.sumOf { it.amountPaise }
    }
    val hasData = data.bills.isNotEmpty() || data.bookings.isNotEmpty() || data.clients.isNotEmpty()
    val daysSince = s.lastBackupAt.takeIf { it > 0 }?.let { (System.currentTimeMillis() - it) / 86_400_000L }
    val backupDue = hasData && s.backupReminderDays > 0 && (daysSince == null || daysSince >= s.backupReminderDays)

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) context.toast("Reminders are on")
        else context.toast("Notifications are blocked. Allow them in system settings to get reminders.", long = true)
        Reminders.rescheduleAll(context, repo.data.value)
    }

    fun setReminders(on: Boolean) {
        repo.saveSettings(repo.data.value.settings.copy(remindersEnabled = on))
        Reminders.rescheduleAll(context, repo.data.value)
        if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            context.toast(if (on) "Reminders are on" else "Reminders are off")
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TabTopBar("More", scroll) },
    ) { pad ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = Studio.space.gutter, end = Studio.space.gutter,
                    top = pad.calculateTopPadding() + Studio.space.xxs, bottom = Studio.space.listBottom,
                ),
            ) {
                item(key = "hero") {
                    ProfileHero(p.name, p.tagline, p.city, p.logoPath, Modifier.staggerIn(0, "hero")) { nav.go(Routes.PROFILE) }
                }

                item(key = "g-business") { SectionTitle("Business") }
                item(key = "business") {
                    WhiteCard(Modifier.staggerIn(1, "business")) {
                        NavTile(Icons.Outlined.Storefront, Accents.sindoor, "Business profile", "Logo, contact, GST, UPI and bank") { nav.go(Routes.PROFILE) }
                        TileDivider()
                        NavTile(Icons.AutoMirrored.Outlined.ReceiptLong, Accents.haldi, "Bill settings", "Numbering, GST, default terms, PDF") { nav.go(Routes.BILL_SETTINGS) }
                        TileDivider()
                        NavTile(
                            Icons.Outlined.Spa, Accents.plum, "Services & add-ons",
                            "${plural(data.services.size - addOns, "service")} · ${plural(addOns, "add-on")} · ${plural(data.packages.size, "package")}",
                        ) { nav.go(Routes.SERVICES) }
                        TileDivider()
                        NavTile(Icons.Outlined.Gavel, Accents.peacock, "Terms & policies", "${plural(data.policies.size, "policy", "policies")} for quotes and invoices") { nav.go(Routes.POLICIES) }
                        TileDivider()
                        NavTile(Icons.AutoMirrored.Outlined.Chat, Accents.mehendi, "WhatsApp messages", "${plural(data.templates.size, "ready message")} with name and date filled in") { nav.go(Routes.TEMPLATES) }
                    }
                }

                item(key = "g-money") { SectionTitle("Money") }
                item(key = "money") {
                    WhiteCard(Modifier.staggerIn(2, "money")) {
                        NavTile(
                            Icons.Outlined.Savings, Accents.clay, "Expenses & profit",
                            if (monthSpent > 0) "Spent ${Money.format(monthSpent)} this month" else "Track spending to see real profit",
                        ) { nav.go(Routes.EXPENSES) }
                    }
                }

                item(key = "g-pipeline") { SectionTitle("Pipeline") }
                item(key = "pipeline") {
                    WhiteCard(Modifier.staggerIn(3, "pipeline")) {
                        NavTile(
                            Icons.Outlined.PersonSearch, Accents.haldi, "Enquiries",
                            if (data.enquiries.isEmpty()) "Track leads and follow-ups" else "$openEnquiries open · ${data.enquiries.size} total",
                            badge = openEnquiries.takeIf { it > 0 }?.toString(),
                        ) { nav.go(Routes.ENQUIRIES) }
                    }
                }

                item(key = "g-data") { SectionTitle("Data") }
                item(key = "data") {
                    WhiteCard(Modifier.staggerIn(4, "data")) {
                        NavTile(
                            Icons.Outlined.Backup, if (backupDue) Accents.sindoor else Accents.slate, "Backup & export",
                            if (s.lastBackupAt > 0) "Last backup ${backupAgo(s.lastBackupAt).lowercase()}" else "Never backed up. Your data is only on this phone.",
                            badge = if (backupDue) "Due" else null,
                        ) { nav.go(Routes.BACKUP) }
                    }
                }

                item(key = "g-pref") { SectionTitle("Preferences") }
                item(key = "pref") {
                    WhiteCard(Modifier.staggerIn(5, "pref")) {
                        SwitchTile(
                            "Booking reminders", "A day before and on the day of each event", s.remindersEnabled,
                            icon = Icons.Outlined.NotificationsActive, accent = Accents.sindoor,
                        ) { setReminders(it) }
                        TileDivider()
                        Column(Modifier.padding(Studio.space.md)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AccentTile(Icons.Outlined.Backup, Accents.slate)
                                Spacer(Modifier.width(Studio.space.sm))
                                Column(Modifier.weight(1f)) {
                                    Text("Remind me to back up", style = MaterialTheme.typography.titleMedium)
                                    Text("Shows a nudge on Home when a backup is due", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.height(Studio.space.xs))
                            ChoiceChips(
                                BACKUP_REMINDER_OPTIONS, s.backupReminderDays.takeIf { it in BACKUP_REMINDER_OPTIONS } ?: 7,
                                { if (it == 0) "Off" else "Every $it days" },
                                { repo.saveSettings(repo.data.value.settings.copy(backupReminderDays = it)) },
                            )
                        }
                    }
                }

                item(key = "g-about") { SectionTitle("About") }
                item(key = "about") {
                    WhiteCard(Modifier.staggerIn(6, "about")) {
                        Column(Modifier.fillMaxWidth().padding(Studio.space.lg), horizontalAlignment = Alignment.CenterHorizontally) {
                            AccentTile(Icons.Outlined.Favorite, Accents.sindoor, size = Studio.space.touch)
                            Spacer(Modifier.height(Studio.space.sm))
                            Text("Studio Ledger", style = MaterialTheme.typography.headlineSmall)
                            Text("Version $version", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(Studio.space.xs))
                            Text(
                                "Free forever · Works offline · Private: no internet permission, no cloud backup",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(Studio.space.sm))
                            Text(com.lincyapps.studioledger.Credits.LINE, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

/** Hero: business identity on the wedding-night gradient. Opens the profile. */
@Composable
private fun ProfileHero(name: String, tagline: String, city: String, logoPath: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val stamp = logoPath?.let { File(it).lastModified() }
    val logo = rememberFileBitmap(logoPath, stamp)
    val sub = listOf(tagline, city).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Add your logo, contact and payment details" }
    HeroCard(
        modifier.semantics(mergeDescendants = true) { contentDescription = "${name.ifBlank { "Set up your business" }}. $sub. Open business profile." },
        onClick = onClick, onClickLabel = "Open business profile",
    ) {
        Row(Modifier.padding(Studio.space.lg), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(Studio.size.rowMin).clip(RoundedCornerShape(Studio.radius.card)).background(Gradients.onHero),
                contentAlignment = Alignment.Center,
            ) {
                if (logo != null) Image(logo, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(Studio.space.xxs))
                else Text(
                    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).joinToString("") { w -> String(Character.toChars(w.codePointAt(0))).uppercase() }.ifEmpty { "SL" },
                    style = MaterialTheme.typography.headlineMedium, color = Gradients.heroMid,
                )
            }
            Spacer(Modifier.width(Studio.space.md))
            Column(Modifier.weight(1f)) {
                // Long names ("Lincy Bridal Studio & Academy") get two lines and shrink to fit before any ellipsis.
                BasicText(
                    name.ifBlank { "Set up your business" },
                    style = MaterialTheme.typography.headlineMedium.copy(color = Gradients.onHero),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = MaterialTheme.typography.titleMedium.fontSize,
                        maxFontSize = MaterialTheme.typography.headlineMedium.fontSize,
                    ),
                )
                Spacer(Modifier.height(Studio.space.xxs))
                Text(sub, style = MaterialTheme.typography.bodyMedium, color = Gradients.onHeroSoft, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = Gradients.onHero)
        }
    }
}
