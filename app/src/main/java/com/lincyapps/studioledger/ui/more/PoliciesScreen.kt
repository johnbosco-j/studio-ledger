package com.lincyapps.studioledger.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.lincyapps.studioledger.data.PolicyBlock
import com.lincyapps.studioledger.data.newId
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.components.AccentTile
import com.lincyapps.studioledger.ui.components.BackTopBar
import com.lincyapps.studioledger.ui.components.ConfirmDialog
import com.lincyapps.studioledger.ui.components.Field
import com.lincyapps.studioledger.ui.components.IllustratedEmpty
import com.lincyapps.studioledger.ui.components.staggerIn
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Studio

/** Terms & policies: reusable terms text that prints on quotes and invoices. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PoliciesScreen(nav: NavHostController) {
    val repo = LocalRepo.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val data by repo.data.collectAsStateWithLifecycle()
    val s = data.settings
    var editing by remember { mutableStateOf<PolicyBlock?>(null) }
    var confirmDelete by remember { mutableStateOf<PolicyBlock?>(null) }

    fun setQuoteDefault(p: PolicyBlock) {
        val cur = repo.data.value.settings
        repo.saveSettings(cur.copy(defaultQuotePolicyId = if (cur.defaultQuotePolicyId == p.id) null else p.id))
    }
    fun setInvoiceDefault(p: PolicyBlock) {
        val cur = repo.data.value.settings
        repo.saveSettings(cur.copy(defaultInvoicePolicyId = if (cur.defaultInvoicePolicyId == p.id) null else p.id))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { BackTopBar("Terms & policies", onBack = { nav.popBackStack() }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = PolicyBlock(id = "", title = "", text = "") },
                icon = { Icon(Icons.Outlined.Add, null) }, text = { Text("Add policy") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()), contentAlignment = Alignment.TopCenter) {
            if (data.policies.isEmpty()) {
                IllustratedEmpty(
                    Icons.Outlined.Gavel, Accents.peacock, "No policies yet",
                    "Write your advance, cancellation and travel terms once. They print on every bill.",
                    Modifier.padding(top = Studio.space.xxl),
                ) {
                    Button(onClick = { editing = PolicyBlock(id = "", title = "", text = "") }, modifier = Modifier.heightIn(min = Studio.space.touch)) { Text("Add policy") }
                }
                return@Box
            }
            LazyColumn(
                Modifier.widthIn(max = Studio.space.maxContent).fillMaxWidth(),
                contentPadding = PaddingValues(start = Studio.space.gutter, end = Studio.space.gutter, top = Studio.space.xs, bottom = Studio.space.listBottom),
                verticalArrangement = Arrangement.spacedBy(Studio.space.sm),
            ) {
                item(key = "intro") {
                    Text(
                        "These terms print at the bottom of your bills. Pick one default for quotes and one for invoices.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Studio.space.xxs),
                    )
                }
                itemsIndexed(data.policies, key = { _, p -> p.id }) { i, p ->
                    val forQuotes = s.defaultQuotePolicyId == p.id
                    val forInvoices = s.defaultInvoicePolicyId == p.id
                    WhiteCard(Modifier.staggerIn(i, p.id), onClick = { editing = p }, onClickLabel = "Edit ${p.title}") {
                        Column(Modifier.padding(start = Studio.space.md, top = Studio.space.md, bottom = Studio.space.sm, end = Studio.space.xxs)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AccentTile(Icons.Outlined.Gavel, Accents.peacock)
                                Spacer(Modifier.width(Studio.space.sm))
                                Column(Modifier.weight(1f)) {
                                    Text(p.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleMedium)
                                    if (forQuotes || forInvoices) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xxs), verticalArrangement = Arrangement.spacedBy(Studio.space.xxs), modifier = Modifier.padding(top = Studio.space.xxs)) {
                                            if (forQuotes) CountBadge("Default for quotes", Accents.plum)
                                            if (forInvoices) CountBadge("Default for invoices", Accents.mehendi)
                                        }
                                    }
                                }
                                IconButton(onClick = { confirmDelete = p }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${p.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.height(Studio.space.xs))
                            Text(
                                p.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = Studio.space.md),
                            )
                            Spacer(Modifier.height(Studio.space.xs))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Studio.space.xs)) {
                                DefaultChip("Quotes", forQuotes) { setQuoteDefault(p) }
                                DefaultChip("Invoices", forInvoices) { setInvoiceDefault(p) }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { p ->
        PolicySheet(p, onDismiss = { editing = null }) { saved ->
            repo.upsertPolicy(saved)
            context.toast(if (p.id.isEmpty()) "Policy added" else "Policy saved")
            editing = null
        }
    }
    confirmDelete?.let { p ->
        val wasDefault = s.defaultQuotePolicyId == p.id || s.defaultInvoicePolicyId == p.id
        ConfirmDialog(
            title = "Delete \"${p.title.ifBlank { "Untitled" }}\"?",
            text = "Bills you already made keep their terms." + if (wasDefault) " New bills will use your profile's default terms instead." else "",
            confirm = "Delete", destructive = true,
            onDismiss = { confirmDelete = null },
            onConfirm = { repo.deletePolicy(p.id) },
        )
    }
}

@Composable
private fun DefaultChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick,
        label = { Text(if (selected) "Default for ${label.lowercase()}" else "Use for ${label.lowercase()}") },
        leadingIcon = if (selected) ({ Icon(Icons.Outlined.Check, null, modifier = Modifier.size(Studio.size.iconSmall)) }) else null,
        colors = FilterChipDefaults.filterChipColors(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PolicySheet(initial: PolicyBlock, onDismiss: () -> Unit, onSave: (PolicyBlock) -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isNew = initial.id.isEmpty()
    var title by remember { mutableStateOf(initial.title) }
    var text by remember { mutableStateOf(initial.text) }
    var titleErr by remember { mutableStateOf<String?>(null) }
    var textErr by remember { mutableStateOf<String?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(
            Modifier.padding(horizontal = Studio.space.lg).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Studio.space.md),
            verticalArrangement = CardGap,
        ) {
            Text(if (isNew) "New policy" else "Edit policy", style = MaterialTheme.typography.headlineSmall)
            Field(title, { title = it; titleErr = null }, "Title", error = titleErr, placeholder = "e.g. Wedding season terms")
            Field(text, { text = it; textErr = null }, "Terms text", singleLine = false, minLines = 6, error = textErr,
                placeholder = "e.g. The advance holds your date and is not refundable.")
            Button(
                onClick = {
                    titleErr = if (title.isBlank()) "Add a short title, like \"Booking terms\"" else null
                    textErr = if (text.isBlank()) "Write the terms that should print on the bill" else null
                    if (titleErr == null && textErr == null) onSave(initial.copy(id = initial.id.ifEmpty { newId() }, title = title.trim(), text = text.trim()))
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = Studio.space.touch),
            ) { Text(if (isNew) "Add policy" else "Save policy") }
        }
    }
}
