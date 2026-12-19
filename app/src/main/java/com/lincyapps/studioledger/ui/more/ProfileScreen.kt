package com.lincyapps.studioledger.ui.more

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.BusinessProfile
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.theme.Studio
import kotlinx.coroutines.launch
import java.io.File

internal val ACCENT_SWATCHES: List<Pair<String, Long>> = listOf(
    "Sindoor" to 0xFFA3153A, "Rose" to 0xFFB03A5B, "Teal" to 0xFF00796B, "Navy" to 0xFF1F3A5F, "Emerald" to 0xFF1E8E5A,
    "Gold" to 0xFFB8893A, "Charcoal" to 0xFF3A3F47, "Coral" to 0xFFE0674F, "Indigo" to 0xFF3F51B5,
)

private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val initial = remember { repo.data.value.profile }

    var name by rememberSaveable { mutableStateOf(initial.name) }
    var tagline by rememberSaveable { mutableStateOf(initial.tagline) }
    var owner by rememberSaveable { mutableStateOf(initial.ownerName) }
    var signer by rememberSaveable { mutableStateOf(initial.signerName) }
    var phone by rememberSaveable { mutableStateOf(initial.phone) }
    var altPhone by rememberSaveable { mutableStateOf(initial.altPhone) }
    var email by rememberSaveable { mutableStateOf(initial.email) }
    var address by rememberSaveable { mutableStateOf(initial.address) }
    var city by rememberSaveable { mutableStateOf(initial.city) }
    var stateCode by rememberSaveable { mutableStateOf(initial.stateCode) }
    var stateName by rememberSaveable { mutableStateOf(initial.stateName) }
    var gstin by rememberSaveable { mutableStateOf(initial.gstin) }
    var upi by rememberSaveable { mutableStateOf(initial.upiId) }
    var bank by rememberSaveable { mutableStateOf(initial.bankDetails) }
    var accent by rememberSaveable { mutableStateOf(initial.accentColor) }
    var terms by rememberSaveable { mutableStateOf(initial.defaultTerms) }
    var quoteNotes by rememberSaveable { mutableStateOf(initial.defaultQuoteNotes) }
    var footer by rememberSaveable { mutableStateOf(initial.footerNote) }
    var logoPath by rememberSaveable { mutableStateOf(initial.logoPath) }
    var sigPath by rememberSaveable { mutableStateOf(initial.signaturePath) }
    var logoStamp by remember { mutableIntStateOf(0) }
    var sigStamp by remember { mutableIntStateOf(0) }
    var busyLogo by remember { mutableStateOf(false) }
    var busySig by remember { mutableStateOf(false) }

    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busyLogo = true
            val path = importBrandImage(context, uri, repo.brandDir, "logo.png")
            busyLogo = false
            if (path != null) {
                logoPath = path; logoStamp++
                repo.saveProfile(repo.data.value.profile.copy(logoPath = path))
                context.toast("Logo updated")
            } else context.toast("Couldn't read that image — try another one")
        }
    }
    var qrPath by rememberSaveable { mutableStateOf(initial.upiQrPath) }
    var qrStamp by remember { mutableIntStateOf(0) }
    var busyQr by remember { mutableStateOf(false) }
    val pickQr = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busyQr = true
            val path = importBrandImage(context, uri, repo.brandDir, "upi_qr.png", maxPx = 900)
            busyQr = false
            if (path != null) {
                qrPath = path; qrStamp++
                repo.saveProfile(repo.data.value.profile.copy(upiQrPath = path))
                repo.saveSettings(repo.data.value.settings.copy(showUpi = true))
                context.toast("QR code added to your bills")
            } else context.toast("Couldn't read that image. Try a screenshot of your QR.")
        }
    }
    var drawSig by remember { mutableStateOf(false) }
    if (drawSig) {
        com.lincyapps.studioledger.ui.components.SignaturePadSheet(
            title = "Draw your signature", hint = "It is added to every bill and receipt automatically.",
            onDismiss = { drawSig = false },
            onSave = { bmp ->
                drawSig = false
                scope.launch {
                    val path = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        com.lincyapps.studioledger.ui.components.saveSignaturePng(bmp, File(repo.brandDir, "signature.png"))
                    }
                    if (path != null) {
                        sigPath = path; sigStamp++
                        repo.saveProfile(repo.data.value.profile.copy(signaturePath = path))
                        repo.saveSettings(repo.data.value.settings.copy(showSignature = true))
                        context.toast("Signature saved")
                    } else context.toast("Couldn't save the signature. Try again.")
                }
            },
        )
    }
    val pickSig = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busySig = true
            val path = importBrandImage(context, uri, repo.brandDir, "signature.png")
            busySig = false
            if (path != null) {
                sigPath = path; sigStamp++
                repo.saveProfile(repo.data.value.profile.copy(signaturePath = path))
                context.toast("Signature updated")
            } else context.toast("Couldn't read that image — try another one")
        }
    }

    fun validate(): Boolean {
        val e = mutableMapOf<String, String>()
        if (name.isBlank()) e["name"] = "Business name appears on every bill"
        if (phone.isNotBlank() && phone.count { it.isDigit() } < 10) e["phone"] = "Enter a 10-digit mobile number"
        if (altPhone.isNotBlank() && altPhone.count { it.isDigit() } < 10) e["alt"] = "Enter a 10-digit number"
        if (email.isNotBlank() && !EMAIL_REGEX.matches(email.trim())) e["email"] = "That email doesn't look right"
        if (gstin.isNotBlank()) {
            if (gstin.length != 15) e["gstin"] = "GSTIN has 15 characters (${gstin.length} entered)"
            else if (!GSTIN_REGEX.matches(gstin)) e["gstin"] = "Check the GSTIN format, e.g. 27ABCDE1234F1Z5"
            else if (stateCode.isNotBlank() && gstin.take(2) != stateCode) e["gstin"] = "GSTIN starts with ${gstin.take(2)} but the state code is $stateCode"
        }
        if (upi.isNotBlank() && !upi.trim().matches(Regex("^[\\w.\\-]{2,}@[A-Za-z][A-Za-z0-9.\\-]{1,}$"))) e["upi"] = "UPI ID looks like name@bank"
        errors = e
        return e.isEmpty()
    }

    fun save() {
        if (!validate()) { context.toast("Please fix the highlighted fields"); return }
        repo.saveProfile(
            BusinessProfile(
                name = name.trim(), tagline = tagline.trim(), ownerName = owner.trim(), phone = phone.trim(), altPhone = altPhone.trim(),
                email = email.trim(), address = address.trim(), city = city.trim(), stateName = stateName, stateCode = stateCode,
                gstin = gstin.trim(), upiId = upi.trim(), bankDetails = bank.trim(), logoPath = logoPath, signaturePath = sigPath,
                signerName = signer.trim(), accentColor = accent, defaultTerms = terms.trim(), defaultQuoteNotes = quoteNotes.trim(),
                footerNote = footer.trim(),
            ),
        )
        context.toast("Profile saved")
        nav.popBackStack()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BackTopBar("Business profile", onBack = { nav.popBackStack() }, actions = {
                TextButton(onClick = { save() }) { Text("Save") }
            })
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = Studio.space.gutter).padding(bottom = Studio.space.xxl),
        ) {
            TitledCard("Brand") {
                Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                    ImagePickTile(
                        "Logo", logoPath, logoStamp, busyLogo, Icons.Outlined.AddPhotoAlternate, Modifier.weight(1f),
                        onPick = { pickLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onRemove = {
                            logoPath?.let { runCatching { File(it).delete() } }
                            logoPath = null; repo.saveProfile(repo.data.value.profile.copy(logoPath = null)); context.toast("Logo removed")
                        },
                    )
                    ImagePickTile(
                        "Signature", sigPath, sigStamp, busySig, Icons.Outlined.Draw, Modifier.weight(1f),
                        onPick = { pickSig.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onRemove = {
                            sigPath?.let { runCatching { File(it).delete() } }
                            sigPath = null; repo.saveProfile(repo.data.value.profile.copy(signaturePath = null)); context.toast("Signature removed")
                        },
                    )
                }
                Spacer(Modifier.height(Studio.space.xs))
                androidx.compose.material3.OutlinedButton(onClick = { drawSig = true }, modifier = Modifier.fillMaxWidth()) {
                    androidx.compose.material3.Icon(Icons.Outlined.Draw, null)
                    Spacer(Modifier.width(Studio.space.xs))
                    Text(if (sigPath == null) "Draw your signature" else "Draw a new signature")
                }
                Spacer(Modifier.height(Studio.space.xs))
                Text("Your signature is added to every bill automatically. A photo of a signature on white paper works too — the paper is removed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Studio.space.sm))
                Text("Accent colour (bills & PDF)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Studio.space.xs))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.sm), verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                    ACCENT_SWATCHES.forEach { (label, c) ->
                        val selected = accent == c
                        // Whole swatch + name is one 48 dp radio target, announced with its colour name.
                        Column(
                            Modifier.widthIn(min = Studio.space.touch)
                                .selectable(selected = selected, role = Role.RadioButton, onClick = { accent = c })
                                .padding(Studio.space.xxs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier.size(Studio.size.avatar).clip(CircleShape).background(Color(c))
                                    .border(if (selected) 3.dp else 0.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) { if (selected) Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            TitledCard("Business") {
                Field(name, { name = it; errors = errors - "name" }, "Business name *", error = errors["name"])
                Spacer(Modifier.height(Studio.space.xs))
                Field(tagline, { tagline = it }, "Tagline", placeholder = "Bridal & party makeup artist")
                Spacer(Modifier.height(Studio.space.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                    Field(owner, { owner = it }, "Owner name", Modifier.weight(1f))
                    Field(signer, { signer = it }, "Signed by", Modifier.weight(1f), placeholder = "Name under signature")
                }
            }

            TitledCard("Contact") {
                Field(phone, { phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16); errors = errors - "phone" }, "Phone", keyboard = KeyboardType.Phone, leading = Icons.Outlined.Phone, error = errors["phone"])
                Spacer(Modifier.height(Studio.space.xs))
                Field(altPhone, { altPhone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16); errors = errors - "alt" }, "Alternate phone", keyboard = KeyboardType.Phone, error = errors["alt"])
                Spacer(Modifier.height(Studio.space.xs))
                Field(email, { email = it.trim(); errors = errors - "email" }, "Email", keyboard = KeyboardType.Email, leading = Icons.Outlined.Email, error = errors["email"])
                Spacer(Modifier.height(Studio.space.xs))
                Field(address, { address = it }, "Address", singleLine = false, minLines = 2, leading = Icons.Outlined.LocationOn)
                Spacer(Modifier.height(Studio.space.xs))
                Field(city, { city = it }, "City")
                Spacer(Modifier.height(Studio.space.xs))
                StateDropdown(stateCode, stateName) { code, n -> stateCode = code; stateName = n; errors = errors - "gstin" }
            }

            TitledCard("Tax & payments") {
                Field(
                    gstin,
                    { v ->
                        val g = v.uppercase().filter { it.isLetterOrDigit() }.take(15)
                        gstin = g; errors = errors - "gstin"
                        if (g.length >= 2) stateNameFor(g.take(2))?.let { n -> if (stateCode.isBlank() || g.length == 15) { stateCode = g.take(2); stateName = n } }
                    },
                    "GSTIN (optional)", error = errors["gstin"], placeholder = "15 characters",
                    suffix = if (gstin.isNotEmpty()) "${gstin.length}/15" else null,
                )
                Spacer(Modifier.height(Studio.space.xs))
                Field(upi, { upi = it.trim(); errors = errors - "upi" }, "UPI ID", placeholder = "yourname@okbank", error = errors["upi"], keyboard = KeyboardType.Email)
                Spacer(Modifier.height(Studio.space.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ImagePickTile(
                        "UPI QR", qrPath, qrStamp, busyQr, Icons.Outlined.QrCode2, Modifier.width(Studio.size.chart * 0.8f),
                        onPick = { pickQr.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onRemove = {
                            qrPath?.let { runCatching { File(it).delete() } }
                            qrPath = null; repo.saveProfile(repo.data.value.profile.copy(upiQrPath = null)); context.toast("QR removed")
                        },
                    )
                    Spacer(Modifier.width(Studio.space.sm))
                    Text(
                        if (qrPath != null) "This QR is printed on every bill, next to your payment details."
                        else "Add a screenshot of your UPI QR (GPay, PhonePe, Paytm…). No photo? Bills get a QR made from your UPI ID with the amount due filled in.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(Studio.space.xs))
                Field(bank, { bank = it }, "Bank details", singleLine = false, minLines = 3, leading = Icons.Outlined.AccountBalance, placeholder = "A/c name, A/c no., IFSC, branch")
            }

            TitledCard("Defaults on bills") {
                Field(terms, { terms = it }, "Terms & conditions", singleLine = false, minLines = 4)
                Spacer(Modifier.height(Studio.space.xs))
                Field(quoteNotes, { quoteNotes = it }, "Default quotation notes", singleLine = false, minLines = 2, placeholder = "Inclusions, travel, what to keep ready…")
                Spacer(Modifier.height(Studio.space.xs))
                Field(footer, { footer = it }, "Footer note", placeholder = "Thank you for choosing us!")
            }

            Spacer(Modifier.height(Studio.space.xl))
            Button(onClick = { save() }, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) { Text("Save profile") }
        }
    }
}

@Composable
private fun ImagePickTile(
    label: String, path: String?, stamp: Int, busy: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier, onPick: () -> Unit, onRemove: () -> Unit,
) {
    val fileStamp = path?.let { File(it).lastModified() }
    val bmp = rememberFileBitmap(path, "$stamp-$fileStamp")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onPick, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
        ) {
            Box(Modifier.heightIn(min = 110.dp), contentAlignment = Alignment.Center) {
                when {
                    busy -> CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                    bmp != null -> Image(bmp, label, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(110.dp).background(Color.White).padding(Studio.space.xs))
                    else -> Column(Modifier.padding(Studio.space.xs), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.height(Studio.space.xxs))
                        Text("Add $label".lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (path != null) {
                Spacer(Modifier.width(Studio.space.xxs))
                TextButton(onClick = onRemove) { Text("Remove", style = MaterialTheme.typography.labelMedium) }
            } else Spacer(Modifier.height(Studio.space.xxxl))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StateDropdown(code: String, name: String, onSelect: (String, String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val display = if (code.isNotBlank()) "${name.ifBlank { stateNameFor(code).orEmpty() }} ($code)" else ""
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        OutlinedTextField(
            value = display, onValueChange = {}, readOnly = true, label = { Text("State") },
            placeholder = { Text("Select state") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            supportingText = { Text("Decides CGST + SGST vs IGST on bills") },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable), shape = MaterialTheme.shapes.small,
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            INDIAN_STATES.forEach { (c, n) ->
                DropdownMenuItem(
                    text = { Text("$n  ·  $c") },
                    onClick = { onSelect(c, n); open = false },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
