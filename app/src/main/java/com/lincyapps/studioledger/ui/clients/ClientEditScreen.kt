package com.lincyapps.studioledger.ui.clients

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import com.lincyapps.studioledger.data.PhotoConsent
import com.lincyapps.studioledger.ui.components.DateField
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Studio
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.SOURCES
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.Routes
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.Field

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientEditScreen(nav: NavHostController, clientId: String?) {
    val repo = LocalRepo.current
    val data by repo.data.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val existing = remember(clientId) { repo.client(clientId) }
    val initial = remember(clientId) { existing ?: Client(id = newId(), name = "") }
    var c by remember(clientId) { mutableStateOf(initial) }
    var tried by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val dirty = c != initial

    fun digits(s: String) = s.count { it.isDigit() }
    val nameErr = if (c.name.isBlank()) "Enter the client's name" else null
    val phoneErr = if (c.phone.isNotBlank() && digits(c.phone) !in 10..13) "Enter a 10-digit mobile number, e.g. 98765 43210" else null
    val altErr = if (c.altPhone.isNotBlank() && digits(c.altPhone) !in 10..13) "Enter a 10-digit number" else null
    val emailErr = if (c.email.isNotBlank() && !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(c.email.trim())) "Check the email, e.g. name@gmail.com" else null
    val gstErr = when {
        c.gstin.isBlank() -> null
        c.gstin.length != 15 -> "GSTIN has 15 characters (${c.gstin.length} entered)"
        !isValidGstin(c.gstin) -> "Check the GSTIN format, e.g. 33ABCDE1234F1Z5"
        stateName(c.gstin.take(2)) == null -> "The first 2 digits must be a valid state code"
        else -> null
    }
    val duplicate = remember(c.phone, data.clients) {
        val d = c.phone.filter { it.isDigit() }.takeLast(10)
        if (d.length < 10) null else data.clients.firstOrNull { it.id != c.id && it.phone.filter { ch -> ch.isDigit() }.takeLast(10) == d }
    }

    fun save() {
        tried = true
        val err = listOfNotNull(nameErr, phoneErr, altErr, emailErr, gstErr).firstOrNull()
        if (err != null) { Toast.makeText(ctx, err, Toast.LENGTH_SHORT).show(); return }
        val out = c.copy(
            name = c.name.trim().replace(Regex("\\s+"), " "), phone = c.phone.trim(), altPhone = c.altPhone.trim(),
            email = c.email.trim(), address = c.address.trim(), city = c.city.trim(), gstin = c.gstin.trim().uppercase(), notes = c.notes.trim(),
            mapLink = c.mapLink.trim(), allergies = c.allergies.trim(), shades = c.shades.trim(), preferences = c.preferences.trim(),
        )
        repo.upsertClient(out)
        Toast.makeText(ctx, if (existing == null) "Client added" else "Client updated", Toast.LENGTH_SHORT).show()
        if (existing != null) {
            nav.popBackStack()
        } else {
            val cur = nav.currentBackStackEntry?.destination?.id
            nav.navigate(Routes.clientDetail(out.id)) {
                if (cur != null) popUpTo(cur) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    BackHandler(enabled = dirty) { confirmDiscard = true }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BackTopBar(if (existing == null) "New client" else "Edit client", onBack = { if (dirty) confirmDiscard = true else nav.popBackStack() }, actions = {
                TextButton(onClick = { save() }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Save") }
            })
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = Studio.elevation.floating) {
                Button(
                    onClick = { save() },
                    modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        .padding(horizontal = Studio.space.gutterWide, vertical = Studio.space.sm).heightIn(min = Studio.space.touch + Studio.space.xxs),
                ) { Text(if (existing == null) "Save client" else "Save changes") }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = Studio.space.gutter, vertical = Studio.space.xs),
            verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
        ) {
            AccentSection("Contact", Icons.Outlined.PersonOutline, Accents.sindoor) {
                Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                    OutlinedTextField(
                        value = c.name, onValueChange = { c = c.copy(name = it) }, label = { Text("Name *") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.small,
                        leadingIcon = { Icon(Icons.Outlined.Person, null) },
                        isError = tried && nameErr != null, supportingText = if (tried && nameErr != null) ({ Text(nameErr) }) else null,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    )
                    Field(
                        c.phone, { c = c.copy(phone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(16)) }, "Phone",
                        keyboard = KeyboardType.Phone, leading = Icons.Outlined.PhoneAndroid,
                        error = phoneErr?.takeIf { tried || digits(c.phone) > 13 } ?: duplicate?.let { "This number is already saved for ${it.name.take(40)}" },
                    )
                    Field(
                        c.altPhone, { c = c.copy(altPhone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(16)) }, "Alternate phone",
                        keyboard = KeyboardType.Phone, leading = Icons.Outlined.Phone, error = altErr?.takeIf { tried },
                    )
                    Field(c.email, { c = c.copy(email = it.trim()) }, "Email", keyboard = KeyboardType.Email, leading = Icons.Outlined.AlternateEmail, error = emailErr?.takeIf { tried })
                }
            }

            AccentSection("Address", Icons.Outlined.Home, Accents.clay) {
                Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                    Field(c.address, { c = c.copy(address = it) }, "Address", singleLine = false, minLines = 2, leading = Icons.Outlined.Home)
                    Field(c.city, { c = c.copy(city = it) }, "City", leading = Icons.Outlined.LocationCity)
                    StatePicker(c.stateCode) { code -> c = c.copy(stateCode = code) }
                }
            }

            AccentSection("Location", Icons.Outlined.Place, Accents.peacock, hint = "Paste a Google Maps link or location shared on WhatsApp") {
                OutlinedTextField(
                    value = c.mapLink, onValueChange = { c = c.copy(mapLink = it) },
                    label = { Text("Map link or lat, lng") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.small,
                    leadingIcon = { Icon(Icons.Outlined.Map, null) },
                    trailingIcon = {
                        IconButton(onClick = {
                            val pasted = readClipboard(ctx)
                            if (pasted.isNullOrBlank()) Toast.makeText(ctx, "Nothing to paste. Copy the location link first.", Toast.LENGTH_SHORT).show()
                            else c = c.copy(mapLink = extractMapLink(pasted))
                        }) { Icon(Icons.Outlined.ContentPaste, contentDescription = "Paste from clipboard") }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                val target = mapTarget(c.mapLink, c.address, c.city)
                Spacer(Modifier.height(Studio.space.xs))
                OutlinedButton(
                    onClick = { target?.let { openMap(ctx, it) } },
                    enabled = target != null,
                    modifier = Modifier.heightIn(min = Studio.space.touch),
                ) {
                    Icon(Icons.Outlined.Map, null, Modifier.size(Studio.size.iconSmall))
                    Spacer(Modifier.width(Studio.space.xs))
                    Text("Open in Maps")
                }
            }

            AccentSection("Beauty profile", Icons.Outlined.Face, Accents.rose, hint = "Shown on her page before every booking") {
                Text("Skin type", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Studio.space.xxs))
                ChoiceChips(SKIN_TYPES, c.skinType.ifBlank { null }, { it }, { v -> c = c.copy(skinType = if (c.skinType == v) "" else v) })
                Spacer(Modifier.height(Studio.space.sm))
                Text("Undertone", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Studio.space.xxs))
                ChoiceChips(UNDERTONES, c.undertone.ifBlank { null }, { it }, { v -> c = c.copy(undertone = if (c.undertone == v) "" else v) })
                Spacer(Modifier.height(Studio.space.sm))
                OutlinedTextField(
                    value = c.allergies, onValueChange = { c = c.copy(allergies = it) },
                    label = { Text("Allergies", color = MaterialTheme.colorScheme.error) },
                    placeholder = { Text("e.g. latex lash glue, fragrance") },
                    supportingText = { Text("Shown as a red alert on her page") },
                    modifier = Modifier.fillMaxWidth(), minLines = 2, shape = MaterialTheme.shapes.small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.error, focusedLabelColor = MaterialTheme.colorScheme.error,
                        cursorColor = MaterialTheme.colorScheme.error,
                    ),
                )
                Spacer(Modifier.height(Studio.space.xxs))
                Field(c.shades, { c = c.copy(shades = it) }, "Shades used", singleLine = false, placeholder = "Foundation, concealer, lip shades")
                Spacer(Modifier.height(Studio.space.xs))
                Field(c.preferences, { c = c.copy(preferences = it) }, "Preferences", singleLine = false, minLines = 2, placeholder = "Likes, dislikes, lashes, hair style")
            }

            AccentSection("Dates", Icons.Outlined.Cake, Accents.haldi, hint = "For wishes and anniversary offers") {
                DateField(c.birthday, { c = c.copy(birthday = it) }, "Birthday", clearable = true)
                Spacer(Modifier.height(Studio.space.xs))
                DateField(c.anniversary, { c = c.copy(anniversary = it) }, "Anniversary", clearable = true)
            }

            AccentSection("Photos", Icons.Outlined.CameraAlt, Accents.plum, hint = "Can you post photos of her look?") {
                ChoiceChips(PhotoConsent.entries, c.photoConsent, { it.label }, { v -> c = c.copy(photoConsent = v) })
            }

            AccentSection("GST (optional)", Icons.AutoMirrored.Outlined.ReceiptLong, Accents.slate, hint = "Only needed for business clients. The state is filled in from the GSTIN.") {
                Field(
                    c.gstin,
                    { v ->
                        val g = v.uppercase().filter { it.isLetterOrDigit() }.take(15)
                        val code = g.take(2)
                        c = if (g.length >= 2 && stateName(code) != null) c.copy(gstin = g, stateCode = code) else c.copy(gstin = g)
                    },
                    "Client GSTIN", leading = Icons.Outlined.Badge,
                    error = gstErr?.takeIf { tried || c.gstin.length == 15 },
                    placeholder = "15 characters, e.g. 33ABCDE1234F1Z5",
                )
            }

            AccentSection("How did they find you?", Icons.Outlined.Campaign, Accents.mehendi) {
                ChoiceChips(SOURCES, c.source.ifBlank { null }, { it }, { s -> c = c.copy(source = if (c.source == s) "" else s) })
            }

            AccentSection("Notes", Icons.AutoMirrored.Outlined.Notes, Accents.slate) {
                Field(c.notes, { c = c.copy(notes = it) }, "Notes", singleLine = false, minLines = 3, placeholder = "Anything else to remember")
            }
            Spacer(Modifier.height(Studio.space.xl))
        }
        }
    }

    if (confirmDiscard) {
        ConfirmDialog(
            title = "Discard changes?", text = "Your edits to this client will be lost.", confirm = "Discard", destructive = true,
            onDismiss = { confirmDiscard = false }, onConfirm = { nav.popBackStack() },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatePicker(code: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val label = if (code.isBlank()) "" else "$code · ${stateName(code) ?: "Unknown"}"
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        OutlinedTextField(
            value = label, onValueChange = {}, readOnly = true,
            label = { Text("State (GST code)") },
            placeholder = { Text("Choose state") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape = MaterialTheme.shapes.small,
            singleLine = true,
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (code.isNotBlank()) {
                DropdownMenuItem(text = { Text("Not set", color = MaterialTheme.colorScheme.onSurfaceVariant) }, onClick = { onPick(""); open = false })
            }
            INDIAN_STATES.forEach { (c, n) ->
                DropdownMenuItem(
                    text = {
                        Row {
                            Text(c, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = Studio.space.sm))
                            Text(n, modifier = Modifier.weight(1f))
                        }
                    },
                    onClick = { onPick(c); open = false },
                )
            }
        }
    }
}

private fun readClipboard(ctx: Context): String? {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    // Some OEMs throw SecurityException when the app isn't focused; treat that as "nothing to paste".
    return runCatching {
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        clip.getItemAt(0).coerceToText(ctx)?.toString()
    }.getOrNull()
}
