package com.lincyapps.studioledger.ui.more

import androidx.compose.foundation.layout.heightIn
import com.lincyapps.studioledger.ui.theme.Studio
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.HeroCard
import com.lincyapps.studioledger.ui.components.SpotIllustration
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.bg
import com.lincyapps.studioledger.ui.theme.fg
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                if (s == 0) {
                    Column(
                        Modifier.widthIn(max = Studio.space.maxContent).fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = Studio.space.gutter, vertical = Studio.space.md),
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { finish(saveForm = false) }) { Text("Skip") }
                        }
                        HeroCard(Modifier.staggerIn(0, "welcome-hero")) {
                            Column(Modifier.fillMaxWidth().padding(Studio.space.xl), horizontalAlignment = Alignment.CenterHorizontally) {
                                SpotIllustration(Icons.Outlined.AutoAwesome, Accents.haldi)
                                Spacer(Modifier.height(Studio.space.md))
                                Text("Studio Ledger", style = MaterialTheme.typography.displaySmall, color = Gradients.onHero, textAlign = TextAlign.Center,
                                    modifier = Modifier.semantics { heading() })
                                Spacer(Modifier.height(Studio.space.xs))
                                Text(
                                    "Bills, bookings and clients for makeup artists. Free forever, works offline.",
                                    style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, color = Gradients.onHeroSoft,
                                )
                                Spacer(Modifier.height(Studio.space.sm))
                                Text(com.lincyapps.studioledger.Credits.LINE, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, color = Gradients.zari)
                            }
                        }
                        Spacer(Modifier.height(Studio.space.lg))
                        WhiteCard(Modifier.staggerIn(1, "features")) {
                            Column(Modifier.padding(vertical = Studio.space.xs)) {
                                Feature(Icons.AutoMirrored.Outlined.ReceiptLong, Accents.sindoor, "Bills in a minute", "Clean A4 PDFs, GST-ready, sent on WhatsApp")
                                Feature(Icons.Outlined.EventAvailable, Accents.peacock, "Bookings and reminders", "Every event, trial and advance in one calendar")
                                Feature(Icons.Outlined.CloudOff, Accents.mehendi, "Private by design", "No sign-up, no internet. Your data stays on your phone.")
                            }
                        }
                        Spacer(Modifier.height(Studio.space.xl))
                        Button(onClick = { step = 1 }, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch).staggerIn(2, "cta")) {
                            Text("Set up my studio", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(Studio.space.xs))
                        Text(
                            "Takes less than a minute", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Column(
                        Modifier.widthIn(max = Studio.space.maxContent).fillMaxSize().imePadding().verticalScroll(rememberScrollState())
                            .padding(horizontal = Studio.space.gutter, vertical = Studio.space.md),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { step = 0 }) { Text("Back") }
                            Spacer(Modifier.weight(1f))
                            StepDots(1)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { finish(saveForm = false) }) { Text("Skip") }
                        }
                        Spacer(Modifier.height(Studio.space.xs))
                        HeroCard(Modifier.staggerIn(0, "studio-hero")) {
                            Row(Modifier.fillMaxWidth().padding(Studio.space.lg), verticalAlignment = Alignment.CenterVertically) {
                                SpotIllustration(Icons.Outlined.Storefront, Accents.sindoor, size = Studio.size.chart * 0.6f)
                                Spacer(Modifier.width(Studio.space.md))
                                Column(Modifier.weight(1f)) {
                                    Text("Tell us about your studio", style = MaterialTheme.typography.headlineSmall, color = Gradients.onHero,
                                        modifier = Modifier.semantics { heading() })
                                    Spacer(Modifier.height(Studio.space.xxs))
                                    Text("This prints on your bills. Change it any time in More.", style = MaterialTheme.typography.bodyMedium, color = Gradients.onHeroSoft)
                                }
                            }
                        }
                        Spacer(Modifier.height(Studio.space.lg))

                        val bmp = rememberFileBitmap(logoPath, logoStamp)
                        WhiteCard(Modifier.staggerIn(1, "form")) {
                            Column(Modifier.padding(Studio.space.md), verticalArrangement = CardGap) {
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card))
                                        .pressable(onClickLabel = if (bmp != null) "Change logo" else "Add logo") {
                                            pickLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier.size(Studio.size.rowMin).clip(RoundedCornerShape(Studio.radius.card)).background(Accents.sindoor.bg()),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        when {
                                            busy -> CircularProgressIndicator(Modifier.size(Studio.size.icon))
                                            bmp != null -> Image(bmp, "Your logo", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().background(Gradients.onHero).padding(Studio.space.xxs))
                                            else -> Icon(Icons.Outlined.AddPhotoAlternate, null, tint = Accents.sindoor.fg(), modifier = Modifier.size(Studio.size.icon))
                                        }
                                    }
                                    Spacer(Modifier.width(Studio.space.md))
                                    Column(Modifier.weight(1f)) {
                                        Text("Logo", style = MaterialTheme.typography.titleMedium)
                                        Text(if (bmp != null) "Tap to change" else "Optional. Tap to add.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Field(name, { name = it; nameErr = null }, "Business name *", leading = Icons.Outlined.Storefront, error = nameErr, placeholder = "e.g. Glow Studio by Priya")
                                Field(owner, { owner = it }, "Your name", leading = Icons.Outlined.Person)
                                Field(
                                    phone, { phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16); phoneErr = null },
                                    "Phone", keyboard = KeyboardType.Phone, leading = Icons.Outlined.Phone, error = phoneErr,
                                )
                                Field(city, { city = it }, "City", leading = Icons.Outlined.LocationCity)
                            }
                        }
                        Spacer(Modifier.height(Studio.space.xl))
                        Button(
                            onClick = {
                                nameErr = if (name.isBlank()) "Add your business name, or tap Skip" else null
                                phoneErr = if (phone.isNotBlank() && phone.count { it.isDigit() } < 10) "Enter a 10-digit mobile number" else null
                                if (nameErr == null && phoneErr == null) {
                                    finish(saveForm = true)
                                    context.toast("Welcome, ${owner.trim().split(" ").firstOrNull().orEmpty().ifBlank { name.trim() }}!")
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch),
                        ) { Text("Get started", style = MaterialTheme.typography.titleSmall) }
                        Spacer(Modifier.height(Studio.space.xl))
                    }
                }
            }
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, accent: Accent, title: String, body: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Studio.space.md, vertical = Studio.space.sm), verticalAlignment = Alignment.CenterVertically) {
        AccentTile(icon, accent)
        Spacer(Modifier.width(Studio.space.sm))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StepDots(current: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Studio.space.xxs),
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Step ${current + 1} of 2" },
    ) {
        repeat(2) { i ->
            Box(
                Modifier.height(Studio.space.xs).width(if (i == current) Studio.space.lg else Studio.space.xs).clip(CircleShape)
                    .background(if (i == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}
