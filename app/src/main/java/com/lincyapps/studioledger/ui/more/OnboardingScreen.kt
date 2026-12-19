package com.lincyapps.studioledger.ui.more

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.theme.Gold
import com.lincyapps.studioledger.ui.theme.RoseDeep
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val init = remember { repo.data.value.profile }
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf(init.name) }
    var owner by rememberSaveable { mutableStateOf(init.ownerName) }
    var phone by rememberSaveable { mutableStateOf(init.phone) }
    var city by rememberSaveable { mutableStateOf(init.city) }
    var logoPath by rememberSaveable { mutableStateOf(init.logoPath) }
    var logoStamp by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var nameErr by remember { mutableStateOf<String?>(null) }
    var phoneErr by remember { mutableStateOf<String?>(null) }

    fun finish(saveForm: Boolean) {
        val d = repo.data.value
        if (saveForm) {
            repo.saveProfile(d.profile.copy(name = name.trim(), ownerName = owner.trim(), phone = phone.trim(), city = city.trim(), logoPath = logoPath))
        }
        repo.saveSettings(repo.data.value.settings.copy(onboarded = true))
        nav.navigate(Routes.HOME) {
            popUpTo(Routes.ONBOARDING) { inclusive = true }
            launchSingleTop = true
        }
    }

    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val p = importBrandImage(context, uri, repo.brandDir, "logo.png")
            busy = false
            if (p != null) { logoPath = p; logoStamp++ } else context.toast("Couldn't read that image — try another one")
        }
    }

    BackHandler(enabled = step == 1) { step = 0 }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        AnimatedContent(
            targetState = step, modifier = Modifier.fillMaxSize().padding(pad),
            transitionSpec = {
                val fwd = targetState > initialState
                (slideInHorizontally { if (fwd) it / 3 else -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { if (fwd) -it / 3 else it / 3 } + fadeOut())
            },
            label = "onboarding",
        ) { s ->
            if (s == 0) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { finish(saveForm = false) }) { Text("Skip") }
                    }
                    Spacer(Modifier.height(32.dp))
                    Box(
                        Modifier.size(132.dp).clip(CircleShape).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, RoseDeep, Gold))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(100.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(54.dp))
                        }
                    }
                    Spacer(Modifier.height(32.dp))
                    Text("Studio Ledger", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Bills, bookings & clients — all in one place. Free forever, works offline.",
                        style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(32.dp))
                    Feature(Icons.AutoMirrored.Outlined.ReceiptLong, "Itemised invoices & quotations", "Beautiful one-page A4 PDFs, GST-ready, shared on WhatsApp")
                    Feature(Icons.Outlined.EventAvailable, "Bookings & reminders", "Every event, trial and advance in one calendar")
                    Feature(Icons.Outlined.CloudOff, "Private by design", "No sign-up, no internet needed — data stays on your phone")
                    Spacer(Modifier.height(32.dp))
                    Button(onClick = { step = 1 }, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Let's set up", style = MaterialTheme.typography.titleSmall) }
                    Spacer(Modifier.height(8.dp))
                    Text("Takes less than a minute", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { step = 0 }) { Text("Back") }
                        Spacer(Modifier.weight(1f))
                        StepDots(1)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { finish(saveForm = false) }) { Text("Skip") }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("Tell us about your studio", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(6.dp))
                    Text("This appears on your bills. You can change it any time in More → Business profile.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(24.dp))

                    val bmp = rememberFileBitmap(logoPath, logoStamp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = { pickLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.size(88.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when {
                                    busy -> CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 3.dp)
                                    bmp != null -> Image(bmp, "Logo", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().background(Color.White).padding(6.dp))
                                    else -> Icon(Icons.Outlined.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text("Logo", style = MaterialTheme.typography.titleSmall)
                            Text(if (bmp != null) "Tap to change" else "Optional — tap to add", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Field(name, { name = it; nameErr = null }, "Business name *", leading = Icons.Outlined.Storefront, error = nameErr, placeholder = "e.g. Glow Studio by Priya")
                    Spacer(Modifier.height(12.dp))
                    Field(owner, { owner = it }, "Your name", leading = Icons.Outlined.Person)
                    Spacer(Modifier.height(12.dp))
                    Field(
                        phone, { phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16); phoneErr = null },
                        "Phone", keyboard = KeyboardType.Phone, leading = Icons.Outlined.Phone, error = phoneErr,
                    )
                    Spacer(Modifier.height(12.dp))
                    Field(city, { city = it }, "City", leading = Icons.Outlined.LocationCity)
                    Spacer(Modifier.height(28.dp))
                    Button(
                        onClick = {
                            nameErr = if (name.isBlank()) "Add your business name — or tap Skip" else null
                            phoneErr = if (phone.isNotBlank() && phone.count { it.isDigit() } < 10) "Enter a 10-digit mobile number" else null
                            if (nameErr == null && phoneErr == null) {
                                finish(saveForm = true)
                                context.toast("Welcome, ${owner.trim().split(" ").firstOrNull().orEmpty().ifBlank { name.trim() }}!")
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                    ) { Text("Get started", style = MaterialTheme.typography.titleSmall) }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, body: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, MaterialTheme.colorScheme.primary, size = 44)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StepDots(current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(2) { i ->
            Box(
                Modifier.height(8.dp).width(if (i == current) 22.dp else 8.dp).clip(CircleShape)
                    .background(if (i == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}
