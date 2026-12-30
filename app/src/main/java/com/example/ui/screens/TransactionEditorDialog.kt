package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.dao.PartyWithSummary
import com.example.data.local.entity.CommunicationLogEntity
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.repository.SaveTransactionResult
import com.example.ui.components.DatePickerField
import com.example.ui.components.glass.GlassBottomSheet
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonVariant
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassDialog
import com.example.ui.components.glass.GlassDropdownMenuItem
import com.example.ui.components.glass.GlassIconButton
import com.example.ui.components.glass.GlassSurfaceTier
import com.example.ui.components.glass.GlassTabBar
import com.example.ui.components.glass.GlassTabItem
import com.example.ui.i18n.LocalKhataStrings
import com.example.ui.theme.KhataMotion
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalAnimationPreferences
import com.example.ui.theme.LocalKhataColors
import com.example.ui.viewmodel.KhataProViewModel
import com.example.util.AttachmentStorage
import com.example.util.CalculatorUtils
import com.example.util.CommunicationUtils
import com.example.util.DateUtils
import com.example.util.DirectSmsResult
import com.example.util.MoneyUtils
import com.example.util.VoiceEntryHelper
import java.io.File
import java.math.BigDecimal

private val QUICK_PAYMENT_NOTES = listOf(
    "Cash received at shop",
    "Paid through Google Pay",
    "Part payment",
    "Advance payment",
    "Previous month balance",
    "Goods supplied on credit"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorDialog(
    viewModel: KhataProViewModel,
    activeParties: List<PartyWithSummary>,
    editingTransactionId: Long? = null,
    preselectedPartyId: Long? = null,
    preselectedType: TransactionType = TransactionType.YOU_GAVE,
    onDismiss: () -> Unit,
    onRequestCreateParty: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalKhataStrings.current
    val khataColors = LocalKhataColors.current
    val animPrefs = LocalAnimationPreferences.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var existingTxn by remember { mutableStateOf<TransactionEntity?>(null) }
    var selectedPartyId by remember { mutableStateOf(preselectedPartyId ?: activeParties.firstOrNull()?.party?.id) }
    var partyDropdownExpanded by remember { mutableStateOf(false) }

    var txnType by remember { mutableStateOf(preselectedType) }
    var amountStr by remember { mutableStateOf("") }
    var timestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var description by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var referenceNumber by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf<Long?>(null) }
    var category by remember { mutableStateOf("") }
    var attachmentPath by remember { mutableStateOf<String?>(null) }
    val sendInstantSms = editingTransactionId == null && settings.autoSmsOnPaymentEnabled
    val sendInstantWhatsApp = editingTransactionId == null && settings.autoWhatsAppOnPaymentEnabled
    var pendingSaveAfterSmsPermission by remember { mutableStateOf<Boolean?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var duplicateWarning by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAuditLogs by remember { mutableStateOf(false) }
    var showCalculatorBar by remember { mutableStateOf(false) }
    val evaluatedCalcValue = remember(amountStr) {
        if (CalculatorUtils.isArithmeticExpression(amountStr)) {
            CalculatorUtils.evaluateExpressionExact(amountStr)
        } else null
    }

    val selectedPartySummary = remember(activeParties, selectedPartyId) {
        activeParties.firstOrNull { it.party.id == selectedPartyId }
    }

    val entityAuditLogs by viewModel
        .observeEntityAuditLogs("TRANSACTION", editingTransactionId ?: -1L)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(editingTransactionId) {
        if (editingTransactionId != null) {
            val loaded = viewModel.repository.getTransactionById(editingTransactionId)
            if (loaded != null) {
                existingTxn = loaded
                selectedPartyId = loaded.partyId
                txnType = runCatching { TransactionType.valueOf(loaded.type) }.getOrDefault(TransactionType.YOU_GAVE)
                amountStr = MoneyUtils.paiseToPlainRupees(loaded.amountPaise)
                timestamp = loaded.timestamp
                description = loaded.description
                note = loaded.note
                paymentMethod = PaymentMethod.fromString(loaded.paymentMethod)
                referenceNumber = loaded.referenceNumber
                dueDate = loaded.dueDate
                category = loaded.category
                attachmentPath = loaded.attachmentPath
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            AttachmentStorage.copyUriToInternalStorage(context, uri, "receipt")?.let {
                attachmentPath = it
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = VoiceEntryHelper.extractBestResult(result.data)
            if (!spoken.isNullOrBlank()) {
                val parsed = VoiceEntryHelper.parseSpokenEntry(spoken)
                if (!parsed.amountText.isNullOrBlank()) {
                    amountStr = parsed.amountText
                    errorMsg = null
                }
                if (parsed.noteText.isNotBlank()) {
                    if (description.isBlank()) description = parsed.noteText
                    else note = if (note.isBlank()) parsed.noteText else "$note • ${parsed.noteText}"
                }
                viewModel.emitMessage("Heard: \"$spoken\"")
            }
        }
    }

    fun executeSave(allowDuplicateOverride: Boolean, attemptDirectSms: Boolean) {
        if (isSaving) return
        val partyId = selectedPartyId
        if (partyId == null) {
            errorMsg = "Please select a customer or supplier first."
            return
        }
        val resolvedAmountStr = if (CalculatorUtils.isArithmeticExpression(amountStr)) {
            val evaluated = CalculatorUtils.evaluateExpressionExact(amountStr)
            if (evaluated != null && evaluated > BigDecimal.ZERO) {
                CalculatorUtils.formatResultForInput(evaluated)
            } else {
                errorMsg = "Invalid calculation expression. Please check your formula."
                return
            }
        } else {
            amountStr
        }
        val paise = MoneyUtils.parseRupeesToPaise(resolvedAmountStr)
        if (paise == null || paise <= 0L) {
            errorMsg = "Please enter a valid positive ₹ amount."
            return
        }
        val entity = (existingTxn ?: TransactionEntity(
            partyId = partyId,
            type = txnType.name,
            amountPaise = paise
        )).copy(
            partyId = partyId,
            type = txnType.name,
            amountPaise = paise,
            timestamp = timestamp,
            description = description.trim(),
            note = note.trim(),
            paymentMethod = paymentMethod.name,
            referenceNumber = referenceNumber.trim(),
            dueDate = dueDate,
            category = category.trim(),
            attachmentPath = attachmentPath
        )

        isSaving = true
        viewModel.saveTransaction(entity, allowDuplicateOverride) { result ->
            isSaving = false
            when (result) {
                is SaveTransactionResult.Success -> {
                    duplicateWarning = null
                    val partySummary = selectedPartySummary
                    val party = partySummary?.party
                    if (party != null) {
                        val hasPhone = party.phone.isNotBlank()
                        val shouldSms = attemptDirectSms && sendInstantSms && hasPhone
                        val shouldWhatsApp = sendInstantWhatsApp
                        if (shouldSms || shouldWhatsApp) {
                            val oldDelta = existingTxn?.let { prev ->
                                if (prev.partyId == party.id) {
                                    if (prev.type == TransactionType.YOU_GAVE.name) prev.amountPaise else -prev.amountPaise
                                } else 0L
                            } ?: 0L
                            val newDelta = if (txnType == TransactionType.YOU_GAVE) paise else -paise
                            val updatedBalancePaise = partySummary.netBalancePaise - oldDelta + newDelta

                            val template = if (txnType == TransactionType.YOU_GOT) {
                                settings.customReceiptTemplate.ifBlank {
                                    CommunicationUtils.defaultReceiptTemplate(settings.language)
                                }
                            } else {
                                CommunicationUtils.defaultCreditConfirmationTemplate(settings.language)
                            }
                            val renderedMessage = CommunicationUtils.renderTemplate(
                                template = template,
                                businessName = settings.businessName,
                                customerName = party.name,
                                amountPaise = paise,
                                balancePaise = updatedBalancePaise,
                                dateMillis = timestamp,
                                method = paymentMethod.displayName,
                                note = note.ifBlank { description },
                                merchantUpiId = settings.merchantUpiId
                            )
                            val msgType = if (txnType == TransactionType.YOU_GOT) "PAYMENT_RECEIPT" else "CREDIT_CONFIRMATION"

                            var smsResult: DirectSmsResult? = null
                            if (shouldSms) {
                                smsResult = CommunicationUtils.sendDirectSms(context, party.phone, renderedMessage)
                                viewModel.recordCommunication(
                                    CommunicationLogEntity(
                                        partyId = party.id,
                                        partyName = party.name,
                                        channel = "SMS_DIRECT",
                                        messageType = msgType,
                                        recipientPhone = party.phone,
                                        messagePreview = renderedMessage,
                                        status = when (smsResult) {
                                            DirectSmsResult.SENT -> "SENT_DIRECT_SMS"
                                            DirectSmsResult.PERMISSION_DENIED -> "SMS_PERMISSION_DENIED"
                                            DirectSmsResult.INVALID_PHONE -> "INVALID_PHONE"
                                            DirectSmsResult.FAILED -> "SMS_SEND_FAILED"
                                        }
                                    )
                                )
                            }

                            var waStatus: String? = null
                            if (shouldWhatsApp) {
                                waStatus = CommunicationUtils.shareViaWhatsAppOrChooser(
                                    context = context,
                                    phone = party.phone,
                                    message = renderedMessage,
                                    title = "Send Payment Receipt"
                                )
                                viewModel.recordCommunication(
                                    CommunicationLogEntity(
                                        partyId = party.id,
                                        partyName = party.name,
                                        channel = "WHATSAPP_SHARE",
                                        messageType = msgType,
                                        recipientPhone = party.phone,
                                        messagePreview = renderedMessage,
                                        status = waStatus
                                    )
                                )
                            }

                            val statusSummary = when {
                                smsResult == DirectSmsResult.SENT && waStatus == "WHATSAPP_OPENED" ->
                                    "SMS sent directly & WhatsApp opened for ${party.name}"
                                smsResult == DirectSmsResult.SENT ->
                                    "SMS sent directly to ${party.name}"
                                smsResult == DirectSmsResult.PERMISSION_DENIED && waStatus == "WHATSAPP_OPENED" ->
                                    "WhatsApp opened (grant SMS permission for direct SMS)"
                                smsResult == DirectSmsResult.PERMISSION_DENIED ->
                                    "Saved — allow SMS permission in Settings to send directly"
                                smsResult == DirectSmsResult.FAILED ->
                                    "Saved — SMS could not be sent (check SIM/network)"
                                waStatus == "WHATSAPP_OPENED" ->
                                    "Saved & WhatsApp opened for ${party.name}"
                                else -> null
                            }
                            if (statusSummary != null) {
                                viewModel.emitMessage(statusSummary)
                            }
                        }
                    }
                    onDismiss()
                }
                is SaveTransactionResult.DuplicateDetected -> {
                    duplicateWarning = result.message
                }
                is SaveTransactionResult.ValidationError -> {
                    errorMsg = result.message
                }
            }
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pendingOverride = pendingSaveAfterSmsPermission
        pendingSaveAfterSmsPermission = null
        if (pendingOverride != null) {
            executeSave(allowDuplicateOverride = pendingOverride, attemptDirectSms = granted)
        } else if (!granted) {
            viewModel.emitMessage("SMS permission denied — direct SMS disabled")
        }
    }

    fun submit(allowDuplicateOverride: Boolean) {
        if (selectedPartyId == null) {
            errorMsg = "Please select a customer or supplier first."
            return
        }
        val previewAmountStr = if (CalculatorUtils.isArithmeticExpression(amountStr)) {
            CalculatorUtils.evaluateExpressionExact(amountStr)
                ?.takeIf { it > BigDecimal.ZERO }
                ?.let { CalculatorUtils.formatResultForInput(it) }
        } else {
            amountStr
        }
        val previewPaise = previewAmountStr?.let { MoneyUtils.parseRupeesToPaise(it) }
        if (previewPaise == null || previewPaise <= 0L) {
            errorMsg = "Please enter a valid positive ₹ amount."
            return
        }

        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val partyHasPhone = !selectedPartySummary?.party?.phone.isNullOrBlank()
        if (sendInstantSms && partyHasPhone && !CommunicationUtils.hasSendSmsPermission(context)) {
            pendingSaveAfterSmsPermission = allowDuplicateOverride
            smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
            return
        }
        executeSave(allowDuplicateOverride = allowDuplicateOverride, attemptDirectSms = true)
    }

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KhataTokens.ScreenHorizontalPadding)
        ) {
            // Sheet Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingTransactionId == null) strings.addEntry else "Edit Transaction",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (editingTransactionId != null && entityAuditLogs.isNotEmpty()) {
                        TextButton(onClick = { showAuditLogs = !showAuditLogs }) {
                            Icon(Icons.Outlined.History, contentDescription = "Audit history", modifier = Modifier.size(KhataTokens.IconSm))
                            Spacer(Modifier.width(KhataTokens.SpacingXs))
                            Text("History (${entityAuditLogs.size})", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    GlassIconButton(
                        onClick = onDismiss,
                        icon = Icons.Default.Close,
                        contentDescription = "Close transaction editor",
                        visualSize = 36.dp
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(KhataTokens.SpacingMd))

            // Scrollable Form Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(KhataTokens.ItemSpacing)
            ) {
                if (activeParties.isEmpty()) {
                    Text(
                        text = "You need at least one customer or supplier before recording a transaction.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GlassButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDismiss()
                            onRequestCreateParty()
                        },
                        variant = GlassButtonVariant.PRIMARY,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add Customer / Supplier")
                    }
                    Spacer(Modifier.height(KhataTokens.SpacingLg))
                } else {
                    if (showAuditLogs && entityAuditLogs.isNotEmpty()) {
                        entityAuditLogs.forEach { log ->
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = KhataTokens.SpacingXs)) {
                                Text(
                                    "${log.action} • ${DateUtils.formatDateTime(log.timestamp)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(log.summary, style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }

                    // Party Dropdown
                    val selectedPartyName = activeParties.firstOrNull { it.party.id == selectedPartyId }?.party?.name ?: "Select Account"
                    ExposedDropdownMenuBox(
                        expanded = partyDropdownExpanded,
                        onExpandedChange = { partyDropdownExpanded = !partyDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedPartyName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Customer / Supplier") },
                            shape = RoundedCornerShape(KhataTokens.ControlRadius),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = partyDropdownExpanded,
                            onDismissRequest = { partyDropdownExpanded = false },
                            shape = RoundedCornerShape(KhataTokens.CardRadius),
                            containerColor = khataColors.effectiveGlassSheetSurface,
                            tonalElevation = 0.dp,
                            shadowElevation = 8.dp,
                            border = BorderStroke(1.dp, khataColors.glassBorderTop)
                        ) {
                            activeParties.forEach { p ->
                                GlassDropdownMenuItem(
                                    text = { Text("${p.party.name} (${p.party.type.lowercase()})") },
                                    onClick = {
                                        selectedPartyId = p.party.id
                                        partyDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // YOU GAVE / YOU GOT Selector
                    val isSupplierSelected = selectedPartySummary?.party?.type == "SUPPLIER"
                    val gaveLabel = if (isSupplierSelected) "Pay Supplier" else strings.youGave
                    val gotLabel = if (isSupplierSelected) "Credit / Bill" else strings.youGot
                    val txnTabs = remember(gaveLabel, gotLabel, khataColors) {
                        listOf(
                            GlassTabItem(
                                label = gaveLabel,
                                testTag = "txn_type_you_gave",
                                activeContainerColor = khataColors.payableContainer,
                                activeContentColor = khataColors.payable
                            ),
                            GlassTabItem(
                                label = gotLabel,
                                testTag = "txn_type_you_got",
                                activeContainerColor = khataColors.receivableContainer,
                                activeContentColor = khataColors.receivable
                            )
                        )
                    }
                    GlassTabBar(
                        tabs = txnTabs,
                        selectedIndex = if (txnType == TransactionType.YOU_GAVE) 0 else 1,
                        onSelect = { index ->
                            txnType = if (index == 0) TransactionType.YOU_GAVE else TransactionType.YOU_GOT
                        }
                    )

                    GlassCard(
                        tier = GlassSurfaceTier.SUBTLE,
                        cornerRadius = KhataTokens.CardRadius,
                        contentPadding = KhataTokens.ItemSpacing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it; errorMsg = null },
                            label = { Text("${strings.amount} * (e.g. 500 or 12*35+80)") },
                            prefix = { Text("₹ ", style = MaterialTheme.typography.titleMedium) },
                            textStyle = MaterialTheme.typography.titleLarge,
                            isError = errorMsg != null,
                            shape = RoundedCornerShape(KhataTokens.ControlRadius),
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            try {
                                                voiceLauncher.launch(VoiceEntryHelper.createSpeechIntent("Say amount and note, e.g. 500 milk"))
                                            } catch (_: ActivityNotFoundException) {
                                                viewModel.emitMessage("No speech recognizer available on this device")
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("txn_voice_entry_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Mic,
                                            contentDescription = strings.voiceEntry,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showCalculatorBar = !showCalculatorBar
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("txn_calculator_toggle")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Calculate,
                                            contentDescription = "Toggle built-in ledger calculator",
                                            tint = if (showCalculatorBar || evaluatedCalcValue != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (showCalculatorBar) KeyboardType.Text else KeyboardType.Decimal
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("txn_amount_input")
                        )

                        AnimatedVisibility(
                            visible = showCalculatorBar || evaluatedCalcValue != null,
                            enter = KhataMotion.expandFadeEnter(animPrefs),
                            exit = KhataMotion.shrinkFadeExit(animPrefs)
                        ) {
                            GlassCard(
                                tier = GlassSurfaceTier.FROSTED,
                                cornerRadius = KhataTokens.ControlRadius,
                                contentPadding = KhataTokens.ItemSpacing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = KhataTokens.SpacingSm)
                                    .testTag("txn_calculator_bar")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingXs + KhataTokens.SpacingXxs)
                                    ) {
                                        listOf("+", "-", "×", "÷").forEach { op ->
                                            GlassButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    if (amountStr.isNotEmpty() && amountStr.last() !in setOf('+', '-', '*', '×', '/', '÷')) {
                                                        amountStr += op
                                                    }
                                                },
                                                variant = GlassButtonVariant.OUTLINE,
                                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = KhataTokens.SpacingXs),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(op, style = MaterialTheme.typography.titleMedium)
                                            }
                                        }
                                        GlassButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val res = CalculatorUtils.evaluateExpressionExact(amountStr)
                                                if (res != null && res > BigDecimal.ZERO) {
                                                    amountStr = CalculatorUtils.formatResultForInput(res)
                                                }
                                            },
                                            variant = GlassButtonVariant.PRIMARY,
                                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = KhataTokens.SpacingXs),
                                            modifier = Modifier.weight(1f).testTag("txn_calc_equals")
                                        ) {
                                            Text("=", style = MaterialTheme.typography.titleMedium)
                                        }
                                        TextButton(
                                            onClick = { amountStr = "" },
                                            contentPadding = PaddingValues(horizontal = KhataTokens.SpacingXs)
                                        ) {
                                            Text("C")
                                        }
                                    }
                                    if (evaluatedCalcValue != null && evaluatedCalcValue > BigDecimal.ZERO) {
                                        val formattedRes = CalculatorUtils.formatResultForInput(evaluatedCalcValue)
                                        val previewPaise = MoneyUtils.parseRupeesToPaise(formattedRes) ?: 0L
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Total: ${MoneyUtils.formatRupees(previewPaise)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            AssistChip(
                                                onClick = {
                                                    val formula = amountStr.trim()
                                                    amountStr = formattedRes
                                                    if (note.isBlank()) {
                                                        note = "Calc: $formula = ₹$formattedRes"
                                                    } else if (!note.contains(formula)) {
                                                        note = "$note (Calc: $formula)"
                                                    }
                                                },
                                                label = { Text("Apply + Save Formula", style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DatePickerField(
                        label = strings.date,
                        selectedMillis = timestamp,
                        onDateSelected = { it?.let { d -> timestamp = d } }
                    )

                    Text(
                        strings.paymentMethod,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingXs + KhataTokens.SpacingXxs),
                        verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingXs)
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                label = { Text(method.displayName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.description) },
                        shape = RoundedCornerShape(KhataTokens.ControlRadius),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("txn_description_input")
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(strings.paymentNote) },
                        shape = RoundedCornerShape(KhataTokens.ControlRadius),
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("txn_note_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingXs + KhataTokens.SpacingXxs)
                    ) {
                        QUICK_PAYMENT_NOTES.forEach { quick ->
                            AssistChip(
                                onClick = { note = quick },
                                label = { Text(quick, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = referenceNumber,
                        onValueChange = { referenceNumber = it },
                        label = { Text(strings.referenceNumber) },
                        shape = RoundedCornerShape(KhataTokens.ControlRadius),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    DatePickerField(
                        label = strings.dueDate,
                        selectedMillis = dueDate,
                        onDateSelected = { dueDate = it },
                        allowClear = true
                    )

                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category (Optional)") },
                        shape = RoundedCornerShape(KhataTokens.ControlRadius),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    GlassButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        variant = GlassButtonVariant.OUTLINE,
                        leadingIcon = Icons.Outlined.AttachFile,
                        iconContentDescription = null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (attachmentPath != null) "Change Bill / Receipt Photo" else "Attach Bill / Receipt Photo")
                    }

                    attachmentPath?.let { path ->
                        val file = remember(path) { File(path) }
                        if (file.exists()) {
                            AsyncImage(
                                model = file,
                                contentDescription = "Attached bill receipt",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(KhataTokens.ControlRadius))
                            )
                        }
                    }

                    if (editingTransactionId != null) {
                        GlassButton(
                            onClick = { showDeleteConfirm = true },
                            variant = GlassButtonVariant.OUTLINE,
                            contentColor = MaterialTheme.colorScheme.error,
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                            leadingIcon = Icons.Outlined.Delete,
                            iconContentDescription = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_txn_button")
                        ) {
                            Text("Delete Entry")
                        }
                    }

                    if (errorMsg != null) {
                        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(KhataTokens.SpacingSm))
                }
            }

            // Sticky Sheet Footer Actions
            if (activeParties.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = KhataTokens.SpacingMd),
                    horizontalArrangement = Arrangement.spacedBy(KhataTokens.ItemSpacing)
                ) {
                    GlassButton(
                        onClick = onDismiss,
                        variant = GlassButtonVariant.OUTLINE,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.cancel)
                    }
                    GlassButton(
                        enabled = !isSaving,
                        onClick = { submit(allowDuplicateOverride = false) },
                        variant = GlassButtonVariant.PRIMARY,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("save_txn_confirm_button")
                    ) {
                        Text(if (isSaving) "Saving..." else strings.save)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && editingTransactionId != null) {
        GlassDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Transaction?") },
            text = {
                Text("This will remove the entry and immediately recalculate the account balance. You can still tap Undo in the confirmation banner right after deleting.")
            },
            confirmButton = {
                GlassButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showDeleteConfirm = false
                        viewModel.deleteTransactionWithUndo(editingTransactionId)
                        onDismiss()
                    },
                    variant = GlassButtonVariant.DANGER,
                    modifier = Modifier.testTag("confirm_delete_txn_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (duplicateWarning != null) {
        GlassDialog(
            onDismissRequest = { duplicateWarning = null },
            title = { Text("Possible Duplicate Entry") },
            text = { Text(duplicateWarning!!) },
            confirmButton = {
                GlassButton(
                    enabled = !isSaving,
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = { submit(allowDuplicateOverride = true) }
                ) {
                    Text("Save Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { duplicateWarning = null }) { Text("Cancel") }
            }
        )
    }
}
