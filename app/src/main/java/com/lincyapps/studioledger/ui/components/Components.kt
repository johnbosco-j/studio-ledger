package com.lincyapps.studioledger.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lincyapps.studioledger.data.BookingStatus
import com.lincyapps.studioledger.data.Client
import com.lincyapps.studioledger.data.EnquiryStatus
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.domain.PayStatus
import com.lincyapps.studioledger.ui.theme.Danger
import com.lincyapps.studioledger.ui.theme.Info
import com.lincyapps.studioledger.ui.theme.MoneyStyle
import com.lincyapps.studioledger.ui.theme.Success
import com.lincyapps.studioledger.ui.theme.Warning
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// ---------------- status colours ----------------

fun payStatusColor(s: PayStatus): Color = when (s) {
    PayStatus.PAID -> Success
    PayStatus.PARTIAL -> Warning
    PayStatus.UNPAID -> Danger
    PayStatus.OVERPAID -> Info
}

@Composable
fun bookingStatusColor(s: BookingStatus): Color = when (s) {
    BookingStatus.CONFIRMED -> MaterialTheme.colorScheme.primary
    BookingStatus.PENDING -> Warning
    BookingStatus.COMPLETED -> Success
    BookingStatus.CANCELLED -> Color(0xFF8A8F99)
    BookingStatus.ENQUIRY -> Info
}

fun enquiryStatusColor(s: EnquiryStatus): Color = when (s) {
    EnquiryStatus.NEW -> Info
    EnquiryStatus.FOLLOW_UP -> Warning
    EnquiryStatus.QUOTED -> Color(0xFF7A57B8)
    EnquiryStatus.WON -> Success
    EnquiryStatus.LOST -> Color(0xFF8A8F99)
}

// ---------------- small building blocks ----------------

@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.13f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(text.uppercase(), color = color, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
    }
}

@Composable
fun MoneyText(paise: Long, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.bodyLarge, color: Color = Color.Unspecified, decimals: Boolean = false) {
    Text(Money.format(paise, decimals), modifier = modifier, style = style.merge(MoneyStyle), color = color, maxLines = 1)
}

/** Money that animates (slides) when the value changes — used for live totals. */
@Composable
fun AnimatedMoney(paise: Long, style: TextStyle, color: Color = Color.Unspecified, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = paise, modifier = modifier,
        transitionSpec = {
            val up = targetState > initialState
            (slideInVertically { if (up) it / 2 else -it / 2 } + fadeIn()) togetherWith (slideOutVertically { if (up) -it / 2 else it / 2 } + fadeOut())
        }, label = "money",
    ) { v -> Text(Money.format(v), style = style.merge(MoneyStyle), color = color, maxLines = 1) }
}

@Composable
fun SectionCard(modifier: Modifier = Modifier, title: String? = null, action: (@Composable RowScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp)) {
            if (title != null || action != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (title != null) Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    if (action != null) action()
                }
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, hint: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) { Spacer(Modifier.height(16.dp)); action() }
    }
}

@Composable
fun Avatar(name: String, modifier: Modifier = Modifier, size: Int = 40) {
    val initials = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
    val palette = listOf(Color(0xFFB03A5B), Color(0xFFB8893A), Color(0xFF2F6FB5), Color(0xFF1E8E5A), Color(0xFF7A57B8), Color(0xFFC0562B))
    val c = palette[Math.floorMod(name.hashCode(), palette.size)]
    Box(modifier.size(size.dp).clip(CircleShape).background(c.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
        Text(initials, color = c, fontWeight = FontWeight.Bold, fontSize = (size * 0.36).sp)
    }
}

/** Standard top bar with back arrow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackTopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}, scroll: TopAppBarScrollBehavior? = null) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") } },
        actions = actions,
        scrollBehavior = scroll,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer),
    )
}

/** Large title bar used on the 5 main tabs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabTopBar(title: String, scroll: TopAppBarScrollBehavior, actions: @Composable RowScope.() -> Unit = {}) {
    LargeTopAppBar(
        title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
        actions = actions, scrollBehavior = scroll,
        colors = TopAppBarDefaults.largeTopAppBarColors(containerColor = MaterialTheme.colorScheme.background, scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer),
    )
}

// ---------------- form fields ----------------

@Composable
fun Field(
    value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text, singleLine: Boolean = true, minLines: Int = 1,
    prefix: String? = null, suffix: String? = null, error: String? = null, placeholder: String? = null,
    leading: ImageVector? = null,
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, modifier = modifier.fillMaxWidth(),
        singleLine = singleLine, minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        prefix = prefix?.let { { Text(it) } }, suffix = suffix?.let { { Text(it) } },
        isError = error != null, supportingText = error?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leading?.let { { Icon(it, null) } },
        shape = MaterialTheme.shapes.small,
    )
}

/** ₹ amount field: edits text, reports paise (null while invalid). */
@Composable
fun MoneyField(paise: Long, onChange: (Long) -> Unit, label: String, modifier: Modifier = Modifier) {
    var text by remember(paise == 0L) { mutableStateOf(Money.toInput(paise)) }
    Field(
        value = text, label = label, modifier = modifier, keyboard = KeyboardType.Decimal, prefix = "₹",
        onChange = { t -> val clean = t.filter { it.isDigit() || it == '.' }; text = clean; Money.parse(clean)?.let(onChange) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(epochDay: Long?, onChange: (Long?) -> Unit, label: String, modifier: Modifier = Modifier, clearable: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = Dates.format(epochDay), onValueChange = {}, readOnly = true, label = { Text(label) },
            leadingIcon = { Icon(Icons.Outlined.CalendarToday, null) },
            trailingIcon = if (clearable && epochDay != null) ({ IconButton(onClick = { onChange(null) }) { Icon(Icons.Outlined.Close, "Clear") } }) else null,
            modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
        )
        Box(Modifier.matchParentSize().padding(end = if (clearable && epochDay != null) 48.dp else 0.dp).clickable { open = true })
    }
    if (open) {
        val st = rememberDatePickerState(initialSelectedDateMillis = (epochDay ?: Dates.today()) * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = { TextButton(onClick = { st.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()) }; open = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
        ) { DatePicker(st) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(minutes: Int?, onChange: (Int?) -> Unit, label: String, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = Dates.time(minutes), onValueChange = {}, readOnly = true, label = { Text(label) },
            leadingIcon = { Icon(Icons.Outlined.Schedule, null) },
            modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
        )
        Box(Modifier.matchParentSize().clickable { open = true })
    }
    if (open) {
        val st = rememberTimePickerState(initialHour = (minutes ?: 600) / 60, initialMinute = (minutes ?: 600) % 60, is24Hour = false)
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = { TextButton(onClick = { onChange(st.hour * 60 + st.minute); open = false }) { Text("OK") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { onChange(null); open = false }) { Text("Clear") }
                    TextButton(onClick = { open = false }) { Text("Cancel") }
                }
            },
            text = { TimePicker(st) },
        )
    }
}

/** Chips row that picks one value out of options. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChoiceChips(options: List<T>, selected: T?, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { o ->
            androidx.compose.material3.FilterChip(selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o)) })
        }
    }
}

// ---------------- client picker ----------------

/**
 * Bottom sheet to pick a client, with search and "add new" inline (name + phone).
 * Calls [onPick] with the chosen or newly created client.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientPickerSheet(clients: List<Client>, onDismiss: () -> Unit, onPick: (Client) -> Unit, onCreate: (name: String, phone: String) -> Client) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var q by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(horizontal = 16.dp).heightIn(min = 300.dp)) {
            Text(if (adding) "New client" else "Choose client", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            if (adding) {
                Field(name, { name = it }, "Name")
                Spacer(Modifier.height(8.dp))
                Field(phone, { phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' } }, "Phone", keyboard = KeyboardType.Phone)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { adding = false }) { Text("Back") }
                    Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.Button(enabled = name.isNotBlank(), onClick = { onPick(onCreate(name.trim(), phone.trim())) }) { Text("Add & select") }
                }
                Spacer(Modifier.height(24.dp))
            } else {
                Field(q, { q = it }, "Search name or phone", leading = Icons.Outlined.Search)
                Spacer(Modifier.height(4.dp))
                ListItem(
                    headlineContent = { Text(if (q.isNotBlank()) "Add \"${q.trim()}\" as new client" else "Add new client", color = MaterialTheme.colorScheme.primary) },
                    leadingContent = { Icon(Icons.Outlined.PersonAdd, null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable { name = if (q.any { it.isLetter() }) q.trim() else ""; phone = if (q.any { it.isDigit() } && q.none { it.isLetter() }) q.trim() else ""; adding = true },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                HorizontalDivider()
                val filtered = clients.filter { q.isBlank() || it.name.contains(q, true) || it.phone.filter(Char::isDigit).contains(q.filter(Char::isDigit).ifEmpty { "\u0000" }) }
                    .sortedBy { it.name.lowercase() }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                    items(filtered, key = { it.id }) { c ->
                        ListItem(
                            headlineContent = { Text(c.name) },
                            supportingContent = { if (c.phone.isNotBlank()) Text(c.phone) },
                            leadingContent = { Avatar(c.name) },
                            modifier = Modifier.clickable { onPick(c) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String = "Confirm", destructive: Boolean = false, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(confirm, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Key-value row used in detail screens and totals. */
@Composable
fun KV(label: String, value: String, modifier: Modifier = Modifier, bold: Boolean = false, valueColor: Color = Color.Unspecified) {
    Row(modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = (if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium).merge(MoneyStyle), color = valueColor)
    }
}

fun LocalDate.epoch(): Long = toEpochDay()
