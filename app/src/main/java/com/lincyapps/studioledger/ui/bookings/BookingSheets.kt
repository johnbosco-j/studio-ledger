package com.lincyapps.studioledger.ui.bookings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.lincyapps.studioledger.data.AdvanceOutcome
import com.lincyapps.studioledger.data.BookingEvent
import com.lincyapps.studioledger.data.MessageTemplate
import com.lincyapps.studioledger.domain.Dates
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.ChoiceChips
import com.lincyapps.studioledger.ui.components.DateField
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.MoneyField
import com.lincyapps.studioledger.ui.components.pressable
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Studio

private val OUTCOME_ORDER = listOf(AdvanceOutcome.FORFEITED, AdvanceOutcome.REFUNDED, AdvanceOutcome.NONE)

/**
 * Cancel flow: reason, what happens to the advance, and the refund amount when it is refunded.
 * [paidPaise] is what the client has paid on the booking's invoice so far (prefills the refund).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CancelBookingSheet(paidPaise: Long, hasInvoice: Boolean, onDismiss: () -> Unit, onConfirm: (reason: String, outcome: AdvanceOutcome, refundPaise: Long) -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var reason by remember { mutableStateOf("") }
    var outcome by remember { mutableStateOf(if (paidPaise > 0) AdvanceOutcome.FORFEITED else AdvanceOutcome.NONE) }
    var refund by remember { mutableLongStateOf(paidPaise.coerceAtLeast(0)) }
    var error by remember { mutableStateOf<String?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Studio.space.gutter).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AccentTile(Icons.Outlined.Block, Accents.sindoor)
                Spacer(Modifier.width(Studio.space.sm))
                Text("Cancel booking", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f).semantics { heading() })
            }
            Text(
                "The dates are freed and reminders stop. The record stays, so you can restore it later.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Field(reason, { reason = it; error = null }, "Reason", singleLine = false, minLines = 2, placeholder = "e.g. Wedding postponed")
            Text("Advance", style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
            if (paidPaise > 0) {
                Text("Paid so far: ${Money.format(paidPaise)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ChoiceChips(OUTCOME_ORDER, outcome, { it.label }, { outcome = it; error = null })
            AnimatedVisibility(outcome == AdvanceOutcome.REFUNDED) {
                Column(verticalArrangement = Arrangement.spacedBy(Studio.space.xxs)) {
                    MoneyField(refund, { refund = it; error = null }, "Refund amount")
                    Text(
                        if (hasInvoice) "Recorded as a refund on the invoice, so its totals stay right."
                        else "Saved with the booking. There is no invoice to adjust.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(Studio.space.xxs))
            Button(
                onClick = {
                    when {
                        outcome == AdvanceOutcome.REFUNDED && refund <= 0 -> error = "Enter the refund amount, or choose another option."
                        outcome == AdvanceOutcome.REFUNDED && paidPaise > 0 && refund > paidPaise -> error = "The refund can't be more than ${Money.format(paidPaise)} paid. Lower the amount."
                        else -> onConfirm(reason.trim(), outcome, if (outcome == AdvanceOutcome.REFUNDED) refund else 0L)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch),
            ) { Text("Cancel booking") }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) { Text("Keep booking") }
            Spacer(Modifier.height(Studio.space.md))
        }
    }
}

/** Move one event to a new date, with a reason kept in the booking's history. */
@Composable
internal fun MoveDateDialog(event: BookingEvent, onDismiss: () -> Unit, onConfirm: (toDay: Long, reason: String) -> Unit) {
    var day by remember { mutableStateOf<Long?>(event.date) }
    var reason by remember { mutableStateOf("") }
    val changed = day != null && day != event.date
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.EventRepeat, null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Change date") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Studio.space.sm)) {
                Text("${event.occasion.ifBlank { "This event" }} is on ${Dates.format(event.date)}.", style = MaterialTheme.typography.bodyMedium)
                DateField(day, { day = it }, "New date")
                Field(reason, { reason = it }, "Reason (optional)", placeholder = "e.g. Muhurat changed")
            }
        },
        confirmButton = {
            TextButton(enabled = changed, onClick = { day?.let { onConfirm(it, reason.trim()) } }) { Text("Move date") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** One message choice in the sheet: the built-in booking details, or a saved template. */
internal data class MessageChoice(val id: String, val title: String, val text: String, val auto: Boolean = false)

/**
 * Lists the booking details message and the saved WhatsApp templates. Tapping one shows a filled preview
 * (editable) with "Send on WhatsApp".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MessageSheet(
    choices: List<MessageChoice>,
    clientName: String,
    hasPhone: Boolean,
    onDismiss: () -> Unit,
    onManage: () -> Unit,
    onSend: (String) -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var picked by remember { mutableStateOf<MessageChoice?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        AnimatedContent(targetState = picked, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "msg") { p ->
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Studio.space.gutter).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
            ) {
                if (p == null) {
                    Text("Send message", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    Text("To ${clientName.ifBlank { "this client" }}. Pick a message to preview it.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (choices.none { !it.auto }) {
                        IllustratedEmpty(
                            Icons.Outlined.Forum, Accents.peacock, "No saved messages", "Save the messages you send often, like reminders and thank-yous.",
                            action = { Button(onClick = onManage) { Text("Add a template") } },
                        )
                    }
                    choices.forEachIndexed { i, c ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = Studio.size.rowCompact).clip(RoundedCornerShape(Studio.radius.card))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .pressable(onClickLabel = "Preview ${c.title}") { picked = c }
                                .padding(Studio.space.sm)
                                .staggerIn(i, c.id),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AccentTile(if (c.auto) Icons.Outlined.AutoAwesome else Icons.AutoMirrored.Outlined.Chat, if (c.auto) Accents.haldi else Accents.mehendi, size = Studio.size.avatar)
                            Spacer(Modifier.width(Studio.space.sm))
                            Column(Modifier.weight(1f)) {
                                Text(c.title, style = MaterialTheme.typography.titleSmall)
                                Text(c.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = onManage, modifier = Modifier.heightIn(min = Studio.space.touch)) {
                        Icon(Icons.Outlined.EditNote, null, Modifier.size(Studio.size.iconSmall))
                        Spacer(Modifier.width(Studio.space.xs))
                        Text("Edit templates")
                    }
                } else {
                    var text by remember(p.id) { mutableStateOf(p.text) }
                    Text(p.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    Text("Check the message, change anything you need, then send.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Field(text, { text = it }, "Message", singleLine = false, minLines = 5)
                    if (!hasPhone) {
                        Text("This client has no phone number. WhatsApp will ask you to pick a chat.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = { onSend(text) }, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, null, Modifier.size(Studio.size.iconSmall))
                        Spacer(Modifier.width(Studio.space.xs))
                        Text("Send on WhatsApp")
                    }
                    TextButton(onClick = { picked = null }, modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch)) { Text("Pick another message") }
                }
                Spacer(Modifier.height(Studio.space.md))
            }
        }
    }
}

internal fun MessageTemplate.toChoice(filled: String) = MessageChoice(id, title, filled)
