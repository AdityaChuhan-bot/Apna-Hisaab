package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.data.local.dao.PartyWithSummary
import com.example.data.local.entity.InvoiceEntity
import com.example.data.local.entity.InvoiceItemEntity
import com.example.data.local.entity.InvoiceStatus
import com.example.data.local.entity.InvoiceType
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.ProductEntity
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.KhataPullToRefreshBox
import com.example.ui.components.KhataTopAppBar
import com.example.ui.components.StatusPill
import com.example.ui.components.glass.GlassSwitch
import com.example.ui.components.glass.GlassTabBar
import com.example.ui.components.glass.GlassTabItem
import com.example.ui.i18n.LocalKhataStrings
import com.example.ui.theme.KhataMotion
import com.example.ui.theme.KhataNumericTypography
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.pressScale
import com.example.ui.theme.springScaleEntrance
import com.example.ui.theme.springScrollReveal
import com.example.ui.theme.staggeredReveal
import com.example.ui.viewmodel.KhataProViewModel
import com.example.util.CommunicationUtils
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import com.example.util.PairedPrinterDevice
import com.example.util.ThermalPrinterHelper
import com.example.util.ValidationUtils
import kotlinx.coroutines.launch

private data class DraftLineItem(
    val productId: Long? = null,
    val description: String = "",
    val hsnSacCode: String = "",
    val qtyStr: String = "1",
    val priceStr: String = "",
    val taxPercentStr: String = "18"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BillingScreen(
    viewModel: KhataProViewModel,
    invoices: List<InvoiceEntity>,
    activeParties: List<PartyWithSummary>,
    products: List<ProductEntity>,
    settings: AppSettings = AppSettings(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val khataColors = LocalKhataColors.current
    val strings = LocalKhataStrings.current
    val scope = rememberCoroutineScope()

    var showEditor by remember { mutableStateOf(false) }
    var editingInvoiceId by remember { mutableStateOf<Long?>(null) }
    var invoicePendingDelete by remember { mutableStateOf<InvoiceEntity?>(null) }
    var invoicePendingPayment by remember { mutableStateOf<InvoiceEntity?>(null) }
    var invoicePendingCreditNote by remember { mutableStateOf<InvoiceEntity?>(null) }
    var thermalTargetInvoiceId by remember { mutableStateOf<Long?>(null) }
    var pairedPrinters by remember { mutableStateOf<List<PairedPrinterDevice>>(emptyList()) }
    var showThermalPicker by remember { mutableStateOf(false) }
    var thermalStatusMessage by remember { mutableStateOf<String?>(null) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pairedPrinters = ThermalPrinterHelper.listPairedPrinters(context)
            showThermalPicker = true
        } else {
            viewModel.emitMessage("Allow Nearby Devices (Bluetooth) permission to print thermal receipts")
        }
    }

    fun openThermalPrint(invoiceId: Long) {
        thermalTargetInvoiceId = invoiceId
        thermalStatusMessage = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !ThermalPrinterHelper.hasBluetoothPermission(context)) {
            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            pairedPrinters = ThermalPrinterHelper.listPairedPrinters(context)
            showThermalPicker = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            KhataTopAppBar(
                title = "Bills & Invoices (${invoices.size})",
                onBack = onBack
            )
        },
        floatingActionButton = {
            val fabInteraction = remember { MutableInteractionSource() }
            FloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    editingInvoiceId = null
                    showEditor = true
                },
                interactionSource = fabInteraction,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(KhataTokens.HeroRadius),
                modifier = Modifier
                    .pressScale(fabInteraction)
                    .testTag("create_invoice_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Invoice")
            }
        }
    ) { innerPadding ->
        KhataPullToRefreshBox(
            onRefresh = {},
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (invoices.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Receipt,
                    title = "No bills or invoices yet",
                    subtitle = "Create GST or Non-GST Cash and Credit bills. Unpaid credit bills can link directly to your customer's ledger without creating duplicates on edit.",
                    actionLabel = "+ Create First Invoice",
                    onAction = { editingInvoiceId = null; showEditor = true }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("billing_screen"),
                    contentPadding = PaddingValues(
                        start = KhataTokens.ScreenPadding,
                        end = KhataTokens.ScreenPadding,
                        top = KhataTokens.SpaceSm,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(invoices, key = { _, it -> it.id }) { index, inv ->
                        val returned = invoices.any { it.isCreditNote && it.referenceInvoiceNumber == inv.invoiceNumber }
                        val statusColor = when (inv.status) {
                            InvoiceStatus.PAID.name -> khataColors.receivable
                            InvoiceStatus.PARTIAL.name -> khataColors.warning
                            else -> khataColors.payable
                        }
                        val statusBg = when (inv.status) {
                            InvoiceStatus.PAID.name -> khataColors.receivableContainer
                            InvoiceStatus.PARTIAL.name -> khataColors.warningContainer
                            else -> khataColors.payableContainer
                        }
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(placementSpec = KhataMotion.listPlacementSpec(com.example.ui.theme.LocalAnimationPreferences.current)),
                            cornerRadius = KhataTokens.CardRadius,
                            onClick = { if (!inv.isCreditNote && !returned) { editingInvoiceId = inv.id; showEditor = true } }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inv.invoiceNumber, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(inv.partyName, style = MaterialTheme.typography.titleSmall)
                                    val metaSuffix = when {
                                        inv.isCreditNote && inv.referenceInvoiceNumber.isNotBlank() -> "CREDIT NOTE (Ref ${inv.referenceInvoiceNumber})"
                                        inv.isCreditNote -> "CREDIT NOTE"
                                        else -> inv.invoiceType.replace("_", " ")
                                    }
                                    Text(
                                        "${DateUtils.formatShortDate(inv.issueDate)} • ${if (inv.isGst) "GST" else "Non-GST"} • $metaSuffix",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(MoneyUtils.formatRupees(inv.grandTotalPaise), style = KhataNumericTypography.rowAmount)
                                    Spacer(Modifier.height(KhataTokens.SpaceXs))
                                    StatusPill(
                                        text = if (inv.isCreditNote) "CREDIT NOTE" else if (returned) "RETURNED" else inv.status,
                                        color = if (inv.isCreditNote) MaterialTheme.colorScheme.tertiary else statusColor,
                                        containerColor = if (inv.isCreditNote) MaterialTheme.colorScheme.tertiaryContainer else statusBg
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpaceSm),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val pdfInteraction = remember { MutableInteractionSource() }
                                val printInteraction = remember { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.generateInvoicePdf(inv.id) { pdf ->
                                            CommunicationUtils.shareFile(context, pdf, "application/pdf", "Share Invoice ${inv.invoiceNumber}")
                                        }
                                    },
                                    interactionSource = pdfInteraction,
                                    shape = RoundedCornerShape(KhataTokens.ControlRadius),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.pressScale(pdfInteraction)
                                ) {
                                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share PDF", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.generateInvoicePdf(inv.id) { pdf ->
                                            viewModel.pdfGenerator.printPdfFile(context, pdf, inv.invoiceNumber)
                                        }
                                    },
                                    interactionSource = printInteraction,
                                    shape = RoundedCornerShape(KhataTokens.ControlRadius),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.pressScale(printInteraction)
                                ) {
                                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PDF", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        openThermalPrint(inv.id)
                                    },
                                    shape = RoundedCornerShape(KhataTokens.ControlRadius),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("thermal_print_invoice_${inv.id}")
                                ) {
                                    Icon(Icons.Outlined.Bluetooth, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${settings.thermalPrinterWidthMm}mm", style = MaterialTheme.typography.labelSmall)
                                }
                                if (!inv.isCreditNote && !returned && inv.status != InvoiceStatus.PAID.name) {
                                    OutlinedButton(
                                        onClick = { invoicePendingPayment = inv },
                                        shape = RoundedCornerShape(KhataTokens.ControlRadius),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("record_payment_invoice_${inv.id}")
                                    ) {
                                        Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.recordPayment, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (!inv.isCreditNote && !returned) {
                                    OutlinedButton(
                                        onClick = { invoicePendingCreditNote = inv },
                                        shape = RoundedCornerShape(KhataTokens.ControlRadius),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("credit_note_invoice_${inv.id}")
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.AssignmentReturn, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.creditNote, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                IconButton(
                                    enabled = !inv.isCreditNote && !returned,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        invoicePendingDelete = inv
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete Invoice", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        InvoiceEditorDialog(
            viewModel = viewModel,
            editingInvoiceId = editingInvoiceId,
            activeParties = activeParties,
            products = products,
            onDismiss = { showEditor = false }
        )
    }

    invoicePendingDelete?.let { inv ->
        AlertDialog(
            onDismissRequest = { invoicePendingDelete = null },
            modifier = Modifier.springScaleEntrance(),
            title = { Text("Delete Invoice ${inv.invoiceNumber}?") },
            text = {
                Text(
                    "This removes invoice ${inv.invoiceNumber} for ${inv.partyName} (${MoneyUtils.formatRupees(inv.grandTotalPaise)}). Any linked ledger entry will also be removed."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.deleteInvoice(inv.id)
                        invoicePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { invoicePendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    invoicePendingPayment?.let { inv ->
        val balanceDue = (inv.grandTotalPaise - inv.paidAmountPaise).coerceAtLeast(0L)
        var amountText by remember(inv.id) { mutableStateOf(MoneyUtils.paiseToPlainRupees(balanceDue)) }
        var method by remember(inv.id) { mutableStateOf(PaymentMethod.CASH) }
        var payNote by remember(inv.id) { mutableStateOf("") }
        var payError by remember(inv.id) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { invoicePendingPayment = null },
            title = { Text("${strings.recordPayment} • ${inv.invoiceNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Balance due: ${MoneyUtils.formatRupees(balanceDue)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; payError = null },
                        label = { Text(strings.amount) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.BANK_TRANSFER, PaymentMethod.CARD).forEach { pm ->
                            FilterChip(
                                selected = method == pm,
                                onClick = { method = pm },
                                label = { Text(pm.displayName) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = payNote,
                        onValueChange = { payNote = it },
                        label = { Text(strings.paymentNote) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    payError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val paise = MoneyUtils.parseRupeesToPaise(amountText)
                    if (paise == null || paise <= 0L || paise > balanceDue) {
                        payError = "Enter an amount up to ${MoneyUtils.formatRupees(balanceDue)}"
                        return@Button
                    }
                    viewModel.recordInvoicePayment(inv.id, paise, method, payNote) {
                        invoicePendingPayment = null
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { invoicePendingPayment = null }) { Text(strings.cancel) }
            }
        )
    }

    invoicePendingCreditNote?.let { inv ->
        var reason by remember(inv.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { invoicePendingCreditNote = null },
            title = { Text("${strings.creditNote} • ${inv.invoiceNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Issues a sales return / credit note for ${MoneyUtils.formatRupees(inv.grandTotalPaise)}, restores linked product stock, and credits the party's ledger if linked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createCreditNoteFromInvoice(inv.id, reason) {
                        invoicePendingCreditNote = null
                    }
                }) { Text("Issue Credit Note") }
            },
            dismissButton = {
                TextButton(onClick = { invoicePendingCreditNote = null }) { Text(strings.cancel) }
            }
        )
    }

    if (showThermalPicker && thermalTargetInvoiceId != null) {
        val targetId = thermalTargetInvoiceId!!
        AlertDialog(
            onDismissRequest = { showThermalPicker = false },
            title = { Text("Print Thermal Receipt (${settings.thermalPrinterWidthMm}mm)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (pairedPrinters.isEmpty()) {
                        Text(
                            "No paired Bluetooth printers found. Pair your 58mm or 80mm ESC/POS printer in Android Bluetooth settings, then try again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        pairedPrinters.forEach { device ->
                            OutlinedButton(
                                onClick = {
                                    thermalStatusMessage = "Printing to ${device.name}..."
                                    scope.launch {
                                        val loaded = viewModel.getInvoiceWithItems(targetId)
                                        if (loaded == null) {
                                            thermalStatusMessage = "Invoice not found."
                                            return@launch
                                        }
                                        val text = ThermalPrinterHelper.formatInvoiceReceiptText(
                                            settings = settings,
                                            invoice = loaded.invoice,
                                            items = loaded.items,
                                            widthMm = settings.thermalPrinterWidthMm
                                        )
                                        ThermalPrinterHelper.printTextToDevice(context, device.address, text)
                                            .onSuccess {
                                                viewModel.emitMessage("Printed receipt on ${device.name}")
                                                showThermalPicker = false
                                            }
                                            .onFailure { err ->
                                                thermalStatusMessage = err.message ?: "Failed to connect to ${device.name}"
                                            }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${device.name} (${device.address})")
                            }
                        }
                    }
                    thermalStatusMessage?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showThermalPicker = false }) { Text("Close") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvoiceEditorDialog(
    viewModel: KhataProViewModel,
    editingInvoiceId: Long?,
    activeParties: List<PartyWithSummary>,
    products: List<ProductEntity>,
    onDismiss: () -> Unit
) {
    var invoiceNumber by remember { mutableStateOf("") }
    var invoiceType by remember { mutableStateOf(InvoiceType.CREDIT_BILL) }
    var isGst by remember { mutableStateOf(false) }
    var isInterState by remember { mutableStateOf(false) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var selectedPartyId by remember { mutableStateOf(activeParties.firstOrNull()?.party?.id) }
    var customPartyName by remember { mutableStateOf(activeParties.firstOrNull()?.party?.name ?: "Walk-in Customer") }
    var partyExpanded by remember { mutableStateOf(false) }
    var customerGstin by remember { mutableStateOf("") }
    var discountStr by remember { mutableStateOf("") }
    var paidStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var linkToLedger by remember { mutableStateOf(true) }
    var existingEntity by remember { mutableStateOf<InvoiceEntity?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val draftItems = remember { mutableStateListOf(DraftLineItem()) }

    LaunchedEffect(editingInvoiceId) {
        if (editingInvoiceId != null) {
            val loaded = viewModel.getInvoiceWithItems(editingInvoiceId)
            if (loaded != null) {
                existingEntity = loaded.invoice
                invoiceNumber = loaded.invoice.invoiceNumber
                invoiceType = runCatching { InvoiceType.valueOf(loaded.invoice.invoiceType) }.getOrDefault(InvoiceType.CREDIT_BILL)
                isGst = loaded.invoice.isGst
                isInterState = loaded.invoice.isInterState
                selectedPartyId = loaded.invoice.partyId
                customPartyName = loaded.invoice.partyName
                customerGstin = loaded.invoice.customerGstin
                discountStr = loaded.invoice.discountPaise.takeIf { it > 0L }?.let { MoneyUtils.paiseToPlainRupees(it) } ?: ""
                paidStr = loaded.invoice.paidAmountPaise.takeIf { it > 0L }?.let { MoneyUtils.paiseToPlainRupees(it) } ?: ""
                notes = loaded.invoice.notes
                linkToLedger = loaded.invoice.linkedTransactionId != null
                draftItems.clear()
                loaded.items.forEach { item ->
                    draftItems.add(
                        DraftLineItem(
                            productId = item.productId,
                            description = item.description,
                            hsnSacCode = item.hsnSacCode,
                            qtyStr = MoneyUtils.formatMilliUnits(item.quantityMilliUnits),
                            priceStr = MoneyUtils.paiseToPlainRupees(item.unitPricePaise),
                            taxPercentStr = MoneyUtils.formatBpsAsPercent(item.taxRateBps).removeSuffix("%")
                        )
                    )
                }
            }
        } else {
            invoiceNumber = viewModel.generateNextInvoiceNumber()
        }
    }

    // Inputs can overflow a Long while the user is still typing. Keep the editor alive and
    // surface invalid totals instead of crashing or wrapping the preview.
    val computedTotals = runCatching {
        var subtotal = 0L
        var tax = 0L
        for (d in draftItems) {
            val q = MoneyUtils.parseQuantityToMilliUnits(d.qtyStr) ?: 0L
            val p = MoneyUtils.parseRupeesToPaise(d.priceStr) ?: 0L
            val base = MoneyUtils.calculateLineBasePaise(q, p)
            val lineTax = if (isGst) MoneyUtils.calculateTaxPaise(
                base, MoneyUtils.parsePercentToBps(d.taxPercentStr) ?: 0
            ) else 0L
            require(base in 0L..ValidationUtils.MAX_AMOUNT_PAISE && lineTax in 0L..ValidationUtils.MAX_AMOUNT_PAISE)
            subtotal += base
            tax += lineTax
            require(subtotal + tax <= ValidationUtils.MAX_AMOUNT_PAISE)
        }
        subtotal to tax
    }.getOrNull()
    val computedSubtotal = computedTotals?.first ?: 0L
    val computedTax = computedTotals?.second ?: 0L
    val discountPaise = MoneyUtils.parseRupeesToPaise(discountStr)?.coerceAtLeast(0L) ?: 0L
    val grandTotal = (computedSubtotal + computedTax - discountPaise).coerceAtLeast(0L)

    val haptic = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.springScaleEntrance(),
        title = { Text(if (editingInvoiceId == null) "New Bill / Invoice" else "Edit $invoiceNumber") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = invoiceNumber,
                    onValueChange = { invoiceNumber = it },
                    label = { Text("Invoice Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                GlassTabBar(
                    tabs = listOf(
                        GlassTabItem(label = "Cash Bill"),
                        GlassTabItem(label = "Credit Bill")
                    ),
                    selectedIndex = if (invoiceType == InvoiceType.CASH_BILL) 0 else 1,
                    onSelect = { idx ->
                        if (idx == 0) {
                            invoiceType = InvoiceType.CASH_BILL
                            paidStr = MoneyUtils.paiseToPlainRupees(grandTotal)
                        } else {
                            invoiceType = InvoiceType.CREDIT_BILL
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("GST Invoice", style = MaterialTheme.typography.bodyMedium)
                    GlassSwitch(checked = isGst, onCheckedChange = { isGst = it })
                }

                if (activeParties.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = partyExpanded, onExpandedChange = { partyExpanded = !partyExpanded }) {
                        OutlinedTextField(
                            value = customPartyName,
                            onValueChange = { customPartyName = it; selectedPartyId = null },
                            label = { Text("Customer / Party") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable)
                        )
                        ExposedDropdownMenu(expanded = partyExpanded, onDismissRequest = { partyExpanded = false }) {
                            activeParties.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.party.name) },
                                    onClick = {
                                        selectedPartyId = p.party.id
                                        customPartyName = p.party.name
                                        partyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customPartyName,
                        onValueChange = { customPartyName = it },
                        label = { Text("Customer Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (isGst) {
                    OutlinedTextField(
                        value = customerGstin,
                        onValueChange = { customerGstin = it.uppercase() },
                        label = { Text("Customer GSTIN (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GlassTabBar(
                        tabs = listOf(
                            GlassTabItem(label = "Intra-state (CGST+SGST)"),
                            GlassTabItem(label = "Inter-state (IGST)")
                        ),
                        selectedIndex = if (isInterState) 1 else 0,
                        onSelect = { isInterState = it == 1 },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider()
                Text("Line Items", style = MaterialTheme.typography.titleSmall)

                draftItems.forEachIndexed { idx, item ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = item.description,
                                onValueChange = { draftItems[idx] = item.copy(description = it) },
                                label = { Text("Item #${idx + 1} Description") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (draftItems.size > 1) {
                                IconButton(onClick = { draftItems.removeAt(idx) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Remove Item", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = item.qtyStr,
                                onValueChange = { draftItems[idx] = item.copy(qtyStr = it) },
                                label = { Text("Qty") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = item.priceStr,
                                onValueChange = { draftItems[idx] = item.copy(priceStr = it) },
                                label = { Text("Rate ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1.2f)
                            )
                            if (isGst) {
                                OutlinedTextField(
                                    value = item.taxPercentStr,
                                    onValueChange = { draftItems[idx] = item.copy(taxPercentStr = it) },
                                    label = { Text("GST %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }
                        if (isGst) {
                            OutlinedTextField(
                                value = item.hsnSacCode,
                                onValueChange = { draftItems[idx] = item.copy(hsnSacCode = it.uppercase()) },
                                label = { Text("HSN / SAC Code (Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { draftItems.add(DraftLineItem()) }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Item")
                    }
                    OutlinedButton(
                        onClick = { showBarcodeScanner = true },
                        modifier = Modifier.testTag("billing_scan_barcode_button")
                    ) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Scan")
                    }
                    if (products.isNotEmpty()) {
                        var prodMenu by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(expanded = prodMenu, onExpandedChange = { prodMenu = !prodMenu }) {
                            OutlinedButton(
                                onClick = { prodMenu = true },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            ) { Text("Stock") }
                            ExposedDropdownMenu(expanded = prodMenu, onDismissRequest = { prodMenu = false }) {
                                products.forEach { prod ->
                                    DropdownMenuItem(
                                        text = { Text("${prod.name} (${MoneyUtils.formatRupees(prod.sellingPricePaise)})") },
                                        onClick = {
                                            val newDraft = DraftLineItem(
                                                productId = prod.id,
                                                description = prod.name,
                                                qtyStr = "1",
                                                priceStr = MoneyUtils.paiseToPlainRupees(prod.sellingPricePaise),
                                                taxPercentStr = if (isGst) "18" else "0"
                                            )
                                            if (draftItems.size == 1 && draftItems[0].description.isBlank() && draftItems[0].priceStr.isBlank()) {
                                                draftItems[0] = newDraft
                                            } else {
                                                draftItems.add(newDraft)
                                            }
                                            prodMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountStr,
                        onValueChange = { discountStr = it },
                        label = { Text("Discount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paidStr,
                        onValueChange = { paidStr = it },
                        label = { Text("Paid Now (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Invoice Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (invoiceType == InvoiceType.CREDIT_BILL && selectedPartyId != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = linkToLedger, onCheckedChange = { linkToLedger = it })
                        Text(
                            "Link unpaid balance to customer ledger (updates cleanly without duplicates on edit)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                val taxSummary = if (isGst && computedTax > 0L) {
                    if (isInterState) {
                        " (IGST ${MoneyUtils.formatRupees(computedTax)})"
                    } else {
                        val cgst = computedTax / 2L
                        val sgst = computedTax - cgst
                        " (CGST ${MoneyUtils.formatRupees(cgst)} + SGST ${MoneyUtils.formatRupees(sgst)})"
                    }
                } else ""
                Text(
                    text = "Grand Total: ${MoneyUtils.formatRupees(grandTotal, showZeroPaise = true)}$taxSummary",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    if (isSaving) return@Button
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val trimmedInvNo = invoiceNumber.trim()
                    if (trimmedInvNo.isBlank()) {
                        errorMsg = "Invoice number cannot be empty."
                        return@Button
                    }
                    if (isGst) {
                        ValidationUtils.validateOptionalGstin(customerGstin)?.let {
                            errorMsg = it
                            return@Button
                        }
                    }
                    if (discountStr.isNotBlank()) {
                        val parsedDisc = MoneyUtils.parseRupeesToPaise(discountStr)
                        if (parsedDisc == null || parsedDisc < 0L) {
                            errorMsg = "Enter a valid non-negative discount amount."
                            return@Button
                        }
                    }
                    if (paidStr.isNotBlank()) {
                        val parsedPaid = MoneyUtils.parseRupeesToPaise(paidStr)
                        if (parsedPaid == null || parsedPaid < 0L) {
                            errorMsg = "Enter a valid non-negative paid amount."
                            return@Button
                        }
                    }
                    val builtItems = mutableListOf<InvoiceItemEntity>()
                    for ((idx, d) in draftItems.withIndex()) {
                        val desc = d.description.trim()
                        val isRowUntouched = desc.isEmpty() && d.priceStr.isBlank()
                        if (isRowUntouched) continue
                        val q = MoneyUtils.parseQuantityToMilliUnits(d.qtyStr)
                        val p = MoneyUtils.parseRupeesToPaise(d.priceStr)
                        if (desc.isEmpty()) {
                            errorMsg = "Item #${idx + 1} is missing a description."
                            return@Button
                        }
                        if (q == null || q <= 0L) {
                            errorMsg = "Item #${idx + 1} needs a valid quantity greater than 0."
                            return@Button
                        }
                        if (p == null || p < 0L) {
                            errorMsg = "Item #${idx + 1} needs a valid non-negative rate."
                            return@Button
                        }
                        val taxBps = if (isGst) {
                            val parsedTax = MoneyUtils.parsePercentToBps(d.taxPercentStr)
                            if (parsedTax == null || parsedTax < 0 || parsedTax > 10_000) {
                                errorMsg = "Item #${idx + 1} needs a valid GST % (0–100)."
                                return@Button
                            }
                            parsedTax
                        } else 0
                        builtItems.add(
                            InvoiceItemEntity(
                                invoiceId = existingEntity?.id ?: 0L,
                                productId = d.productId,
                                description = desc,
                                hsnSacCode = d.hsnSacCode.trim().uppercase(),
                                quantityMilliUnits = q,
                                unitPricePaise = p,
                                taxRateBps = taxBps
                            )
                        )
                    }
                    if (computedTotals == null) {
                        errorMsg = "Invoice total is too large or invalid."
                        return@Button
                    }
                    if (builtItems.isEmpty()) {
                        errorMsg = "Add at least one valid item with description, quantity, and rate."
                        return@Button
                    }
                    val paidPaise = if (invoiceType == InvoiceType.CASH_BILL && paidStr.isBlank()) grandTotal
                    else MoneyUtils.parseRupeesToPaise(paidStr)?.coerceAtLeast(0L) ?: 0L

                    val entity = (existingEntity ?: InvoiceEntity(
                        invoiceNumber = trimmedInvNo,
                        partyId = selectedPartyId,
                        partyName = customPartyName.trim().ifBlank { "Walk-in Customer" }
                    )).copy(
                        invoiceNumber = trimmedInvNo,
                        partyId = selectedPartyId,
                        partyName = customPartyName.trim().ifBlank { "Walk-in Customer" },
                        invoiceType = invoiceType.name,
                        isGst = isGst,
                        isInterState = isGst && isInterState,
                        customerGstin = customerGstin.trim().uppercase(),
                        discountPaise = discountPaise,
                        paidAmountPaise = paidPaise,
                        notes = notes.trim()
                    )
                    errorMsg = null
                    isSaving = true
                    viewModel.saveInvoice(
                        invoice = entity,
                        items = builtItems,
                        linkToLedger = linkToLedger,
                        onSaved = {
                            isSaving = false
                            onDismiss()
                        },
                        onError = { err ->
                            isSaving = false
                            errorMsg = err
                        }
                    )
                }
            ) { Text(if (isSaving) "Saving..." else "Save Invoice") }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            title = "Scan Product Barcode / SKU",
            onResult = { code ->
                val trimmed = code.trim()
                val match = products.firstOrNull {
                    it.sku.equals(trimmed, ignoreCase = true) || it.name.equals(trimmed, ignoreCase = true)
                }
                val newDraft = if (match != null) {
                    DraftLineItem(
                        productId = match.id,
                        description = match.name,
                        qtyStr = "1",
                        priceStr = MoneyUtils.paiseToPlainRupees(match.sellingPricePaise),
                        taxPercentStr = if (isGst) "18" else "0"
                    )
                } else {
                    DraftLineItem(
                        description = "Item $trimmed",
                        qtyStr = "1",
                        priceStr = "",
                        taxPercentStr = if (isGst) "18" else "0"
                    )
                }
                if (draftItems.size == 1 && draftItems[0].description.isBlank() && draftItems[0].priceStr.isBlank()) {
                    draftItems[0] = newDraft
                } else {
                    draftItems.add(newDraft)
                }
                viewModel.emitMessage(
                    if (match != null) "Added ${match.name}"
                    else "Scanned code $trimmed — enter price"
                )
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}
