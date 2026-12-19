package com.lincyapps.studioledger.ui.more

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.EnquiryStatus
import com.lincyapps.studioledger.notify.Reminders
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.TabTopBar
import com.lincyapps.studioledger.ui.go
import com.lincyapps.studioledger.ui.theme.Gold
import com.lincyapps.studioledger.ui.theme.Info
import com.lincyapps.studioledger.ui.theme.Success
import com.lincyapps.studioledger.ui.theme.Warning
import java.io.File

private fun appVersion(context: Context): String = runCatching {
    val pm = context.packageManager
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    else @Suppress("DEPRECATION") pm.getPackageInfo(context.packageName, 0)
    info.versionName ?: "1.0"
}.getOrDefault("1.0")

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

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) context.toast("Reminders are on")
        else context.toast("Notifications are blocked — allow them in system settings to get reminders", long = true)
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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TabTopBar("More", scroll) },
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "header") { ProfileHeader(p.name, p.tagline, p.city, p.logoPath) { nav.go(Routes.PROFILE) } }

            item(key = "g-business") { GroupLabel("Business") }
            item(key = "business") {
                Group {
                    NavRow(Icons.Outlined.Storefront, "Business profile", "Logo, contact, GST, UPI & bank", MaterialTheme.colorScheme.primary) { nav.go(Routes.PROFILE) }
                    GroupDivider()
                    NavRow(Icons.AutoMirrored.Outlined.ReceiptLong, "Bill & invoice settings", "Numbering, GST defaults, PDF options", Gold) { nav.go(Routes.BILL_SETTINGS) }
                    GroupDivider()
                    NavRow(Icons.Outlined.Inventory2, "Services & packages", "${data.services.size} services · ${data.packages.size} packages", Success) { nav.go(Routes.SERVICES) }
                }
            }

            item(key = "g-pipeline") { GroupLabel("Pipeline") }
            item(key = "pipeline") {
                Group {
                    NavRow(Icons.Outlined.PersonSearch, "Enquiries", if (data.enquiries.isEmpty()) "Track leads and follow-ups" else "$openEnquiries open · ${data.enquiries.size} total", Info, badge = openEnquiries) { nav.go(Routes.ENQUIRIES) }
                }
            }

            item(key = "g-data") { GroupLabel("Data") }
            item(key = "data") {
                Group {
                    NavRow(Icons.Outlined.Backup, "Backup, restore & export", "Save a backup file or export CSV", Warning) { nav.go(Routes.BACKUP) }
                }
            }

            item(key = "g-pref") { GroupLabel("Preferences") }
            item(key = "pref") {
                Group {
                    Row(
                        Modifier.fillMaxWidth().clickable { setReminders(!s.remindersEnabled) }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconTile(Icons.Outlined.NotificationsActive, MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(14.dp))
                        RowTexts("Booking reminders", "A day before and on the day of each event", Modifier.weight(1f))
                        Switch(checked = s.remindersEnabled, onCheckedChange = { setReminders(it) })
                    }
                }
            }

            item(key = "g-about") { GroupLabel("About") }
            item(key = "about") {
                Group {
                    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(56.dp).clip(CircleShape).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, Gold))),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.Favorite, null, tint = Color.White, modifier = Modifier.size(26.dp)) }
                        Spacer(Modifier.height(10.dp))
                        Text("Studio Ledger", style = MaterialTheme.typography.titleMedium)
                        Text("Version $version", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Free forever · Works offline · Your data stays on your phone",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHeader(name: String, tagline: String, city: String, logoPath: String?, onClick: () -> Unit) {
    val stamp = logoPath?.let { File(it).lastModified() }
    val logo = rememberFileBitmap(logoPath, stamp)
    Surface(onClick = onClick, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest),
                contentAlignment = Alignment.Center,
            ) {
                if (logo != null) Image(logo, "Logo", contentScale = ContentScale.Fit, modifier = Modifier.size(56.dp).padding(4.dp))
                else Text(
                    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "SL" },
                    style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(name.ifBlank { "Set up your business" }, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = listOf(tagline, city).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Add your logo, contact and payment details" }
                Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) { Column { content() } }
}

@Composable
private fun GroupDivider() = HorizontalDivider(Modifier.padding(start = 70.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

@Composable
private fun NavRow(icon: ImageVector, title: String, subtitle: String?, tint: Color, badge: Int = 0, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, tint)
        Spacer(Modifier.width(14.dp))
        RowTexts(title, subtitle, Modifier.weight(1f))
        if (badge > 0) {
            Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) { Text(badge.toString()) }
            Spacer(Modifier.width(8.dp))
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
