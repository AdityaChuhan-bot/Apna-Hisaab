package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.dao.PartyWithSummary
import com.example.data.local.entity.CashbookType
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.local.entity.RecurringEntryKind
import com.example.data.local.entity.RecurringFrequency
import com.example.data.local.entity.TransactionType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonVariant
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassFAB
import com.example.ui.components.glass.GlassSurfaceTier
import com.example.ui.components.glass.GlassToolbar
import com.example.ui.i18n.LocalKhataStrings
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalKhataColors
import com.example.util.DateUtils
import com.example.util.MoneyUtils

@Composable
fun RecurringEntriesScreen(
    entries: List<RecurringEntryEntity>,
    parties: List<PartyWithSummary>,
    activeBusinessId: Long,
    onSaveEntry: (RecurringEntryEntity) -> Unit,
    onToggleActive: (Long, Boolean) -> Unit,
    onLogNow: (Long) -> Unit,
    onSkip: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val khataColors = LocalKhataColors.current
    val strings = LocalKhataStrings.current
    val partyMap = remember(parties) { parties.associateBy { it.party.id } }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<RecurringEntryEntity?>(null) }

    val endOfToday = remember { DateUtils.endOfDayMillis(System.currentTimeMillis()) }
    val dueNowCount = remember(entries, endOfToday) {
        entries.count { it.isActive && it.nextDueMillis <= endOfToday }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            GlassToolbar(
                title = strings.recurringEntries,
                subtitle = if (dueNowCount > 0) "$dueNowCount due now" else "Rent, salary & repeating items",
                onBack = onBack,
                backTestTag = "recurring_back"
            )
        },
        floatingActionButton = {
            GlassFAB(
                onClick = {
                    editing = null
                    showEditor = true
                },
                icon = Icons.Filled.Add,
                contentDescription = strings.addTemplate,
                text = strings.addTemplate,
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .testTag("add_recurring_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = KhataTokens.ScreenPadding)
                .testTag("recurring_screen")
        ) {
            Spacer(Modifier.height(KhataTokens.SpacingSm))
            if (entries.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Repeat,
                    title = "No recurring entries yet",
                    subtitle = "Save repeating expenses like shop rent, staff salary, EMIs, or monthly retainers and log them with one tap."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm),
                    contentPadding = PaddingValues(bottom = 120.dp)
                ) {
                    items(entries, key = { it.id }) { item ->
                        val isDue = item.isActive && item.nextDueMillis <= endOfToday
                        val isPositive = item.type == CashbookType.CASH_IN.name || item.type == TransactionType.YOU_GOT.name
                        val subtitleKind = if (item.entryKind == RecurringEntryKind.LEDGER.name) {
                            "Ledger • ${partyMap[item.partyId]?.party?.name ?: "Account"}"
                        } else {
                            "Cashbook • ${item.category}"
                        }

                        GlassCard(
                            tier = if (isDue) GlassSurfaceTier.PROMINENT else GlassSurfaceTier.FROSTED
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "$subtitleKind • ${item.frequency.lowercase().replaceFirstChar(Char::uppercase)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Next due: ${DateUtils.formatShortDate(item.nextDueMillis)}${if (isDue) " (DUE)" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isDue) khataColors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (isDue) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = MoneyUtils.formatRupees(item.amountPaise),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPositive) khataColors.receivable else khataColors.payable
                                        )
                                        Switch(
                                            checked = item.isActive,
                                            onCheckedChange = { onToggleActive(item.id, it) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GlassButton(
                                        onClick = { onLogNow(item.id) },
                                        variant = if (isDue) GlassButtonVariant.PRIMARY else GlassButtonVariant.TINTED,
                                        modifier = Modifier.weight(1f)
                                    ) { Text(strings.logNow) }
                                    TextButton(onClick = { onSkip(item.id) }) { Text(strings.skip) }
                                    IconButton(onClick = { onDelete(item.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete recurring template",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        RecurringEntryEditorDialog(
            initial = editing,
            parties = parties,
            businessId = activeBusinessId,
            onDismiss = { showEditor = false },
            onSave = {
                onSaveEntry(it)
                showEditor = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringEntryEditorDialog(
    initial: RecurringEntryEntity?,
    parties: List<PartyWithSummary>,
    businessId: Long,
    onDismiss: () -> Unit,
    onSave: (RecurringEntryEntity) -> Unit
) {
    val strings = LocalKhataStrings.current
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var amountText by remember { mutableStateOf(initial?.let { MoneyUtils.paiseToPlainRupees(it.amountPaise) }.orEmpty()) }
    var entryKind by remember { mutableStateOf(initial?.entryKind ?: RecurringEntryKind.CASHBOOK.name) }
    var isIncoming by remember {
        mutableStateOf(
            initial?.type == CashbookType.CASH_IN.name || initial?.type == TransactionType.YOU_GOT.name
        )
    }
    var category by remember { mutableStateOf(initial?.category ?: "Rent") }
    var frequency by remember { mutableStateOf(initial?.frequency ?: RecurringFrequency.MONTHLY.name) }
    var selectedPartyId by remember { mutableStateOf(initial?.partyId ?: parties.firstOrNull()?.party?.id) }
    var partyExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Recurring Entry" else "Edit Recurring Entry") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Title (e.g., Shop Rent)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("Amount (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = entryKind == RecurringEntryKind.CASHBOOK.name,
                        onClick = { entryKind = RecurringEntryKind.CASHBOOK.name },
                        label = { Text("Cashbook") }
                    )
                    FilterChip(
                        selected = entryKind == RecurringEntryKind.LEDGER.name,
                        onClick = { entryKind = RecurringEntryKind.LEDGER.name },
                        label = { Text("Party Ledger") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isIncoming,
                        onClick = { isIncoming = false },
                        label = { Text(if (entryKind == RecurringEntryKind.CASHBOOK.name) "Cash Out" else strings.youGave) }
                    )
                    FilterChip(
                        selected = isIncoming,
                        onClick = { isIncoming = true },
                        label = { Text(if (entryKind == RecurringEntryKind.CASHBOOK.name) "Cash In" else strings.youGot) }
                    )
                }
                if (entryKind == RecurringEntryKind.LEDGER.name) {
                    val chosen = parties.firstOrNull { it.party.id == selectedPartyId }
                    ExposedDropdownMenuBox(
                        expanded = partyExpanded,
                        onExpandedChange = { partyExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = chosen?.party?.name ?: "Select account",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Customer / Supplier") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(partyExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = partyExpanded,
                            onDismissRequest = { partyExpanded = false }
                        ) {
                            parties.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.party.name) },
                                    onClick = {
                                        selectedPartyId = p.party.id
                                        partyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = frequency == RecurringFrequency.WEEKLY.name,
                        onClick = { frequency = RecurringFrequency.WEEKLY.name },
                        label = { Text("Weekly") }
                    )
                    FilterChip(
                        selected = frequency == RecurringFrequency.MONTHLY.name,
                        onClick = { frequency = RecurringFrequency.MONTHLY.name },
                        label = { Text("Monthly") }
                    )
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            GlassButton(onClick = {
                val paise = MoneyUtils.parseRupeesToPaise(amountText)
                if (title.isBlank()) {
                    error = "Enter a title."
                    return@GlassButton
                }
                if (paise == null || paise <= 0L) {
                    error = "Enter a valid amount."
                    return@GlassButton
                }
                if (entryKind == RecurringEntryKind.LEDGER.name && selectedPartyId == null) {
                    error = "Add or select an account first."
                    return@GlassButton
                }
                val entryType = if (entryKind == RecurringEntryKind.CASHBOOK.name) {
                    if (isIncoming) CashbookType.CASH_IN.name else CashbookType.CASH_OUT.name
                } else {
                    if (isIncoming) TransactionType.YOU_GOT.name else TransactionType.YOU_GAVE.name
                }
                onSave(
                    RecurringEntryEntity(
                        id = initial?.id ?: 0L,
                        businessId = businessId,
                        title = title.trim(),
                        entryKind = entryKind,
                        partyId = if (entryKind == RecurringEntryKind.LEDGER.name) selectedPartyId else null,
                        type = entryType,
                        amountPaise = paise,
                        category = category.trim().ifBlank { "General" },
                        paymentMethod = initial?.paymentMethod ?: PaymentMethod.CASH.name,
                        frequency = frequency,
                        nextDueMillis = initial?.nextDueMillis ?: System.currentTimeMillis(),
                        isActive = initial?.isActive ?: true
                    )
                )
            }) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
