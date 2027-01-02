package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.backup.BackupRestoreEngine
import com.example.data.backup.BackupVerificationResult
import com.example.data.backup.LocalBackupSnapshot
import com.example.data.backup.RestoreResult
import com.example.data.local.AppSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.KhataPullToRefreshBox
import com.example.ui.components.KhataTopAppBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonVariant
import com.example.ui.components.glass.GlassDialog
import com.example.ui.components.glass.GlassSwitch
import com.example.ui.i18n.LocalKhataStrings
import com.example.ui.theme.KhataMotion
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.springScrollReveal
import com.example.ui.theme.staggeredReveal
import com.example.util.CommunicationUtils
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedSettingsScreen(
    settings: AppSettings,
    localBackups: List<LocalBackupSnapshot>,
    onSetAutoBackupEnabled: (Boolean) -> Unit,
    onSetBackupScheduleIntervalDays: (Int) -> Unit = {},
    onSetAutoBackupFolderUri: (String) -> Unit = {},
    onUpdateTemplates: (String, String) -> Unit,
    onCreateLocalBackup: (String?, (File) -> Unit) -> Unit,
    onExportBackupToUri: (Uri, String?) -> Unit,
    onVerifyBackupText: (String, String?) -> BackupVerificationResult,
    onRestoreBackupPayload: (String, String?, (RestoreResult) -> Unit) -> Unit,
    onExportCsv: ((File) -> Unit) -> Unit,
    onExportGstCsv: ((File) -> Unit) -> Unit = {},
    onOpenImportWizard: () -> Unit,
    onOpenBilling: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenBusinessCard: () -> Unit,
    onOpenUpiQr: () -> Unit,
    onEmitMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val strings = LocalKhataStrings.current
    val khataColors = LocalKhataColors.current
    val scope = rememberCoroutineScope()

    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showCreateBackupDialog by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }

    var pendingRestoreRawText by remember { mutableStateOf<String?>(null) }
    var pendingRestorePassphrase by remember { mutableStateOf("") }
    var pendingRestoreVerification by remember { mutableStateOf<BackupVerificationResult?>(null) }
    var restoringBackup by remember { mutableStateOf(false) }

    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            onExportBackupToUri(uri, pendingExportPassphrase)
        }
        pendingExportPassphrase = null
    }

    val restoreDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (text.isNullOrBlank()) {
                    onEmitMessage("Could not read selected backup file")
                } else {
                    pendingRestoreRawText = text
                    pendingRestorePassphrase = ""
                    pendingRestoreVerification = withContext(Dispatchers.IO) { onVerifyBackupText(text, null) }
                }
            }
        }
    }

    val backupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            onSetAutoBackupFolderUri(uri.toString())
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            KhataTopAppBar(
                title = "Advanced Settings",
                onBack = onBack,
                backTestTag = "advanced_settings_back"
            )
        }
    ) { innerPadding ->
        KhataPullToRefreshBox(
            onRefresh = {},
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("advanced_settings_screen"),
                contentPadding = PaddingValues(KhataTokens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(KhataTokens.SectionSpacing)
            ) {
            // Extra Business Modules
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredReveal(0),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(title = "Additional Business Modules")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdvancedModuleTile(
                            icon = Icons.Outlined.Receipt,
                            title = "Invoices",
                            subtitle = "GST & credit bills",
                            onClick = onOpenBilling,
                            modifier = Modifier.weight(1f).testTag("settings_billing_card")
                        )
                        AdvancedModuleTile(
                            icon = Icons.Outlined.Inventory2,
                            title = "Inventory",
                            subtitle = "Stock & items",
                            onClick = onOpenInventory,
                            modifier = Modifier.weight(1f).testTag("settings_inventory_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdvancedModuleTile(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "Reminders",
                            subtitle = "Overdue follow-up",
                            onClick = onOpenReminders,
                            modifier = Modifier.weight(1f).testTag("settings_reminders_card")
                        )
                        AdvancedModuleTile(
                            icon = Icons.Outlined.QrCode2,
                            title = "UPI & QR",
                            subtitle = "Collect payments",
                            onClick = onOpenUpiQr,
                            modifier = Modifier.weight(1f).testTag("settings_upi_card")
                        )
                    }
                    GlassCard(
                        onClick = onOpenBusinessCard,
                        cornerRadius = KhataTokens.CardRadius,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_business_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(KhataTokens.IconTileRadius))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Badge,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Digital Business Card", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Share shop details & UPI payment card",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("Open", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Data Import & Migration
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredReveal(1),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(title = "Data Import & Migration")
                    GlassCard(
                        onClick = onOpenImportWizard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_import_okcredit_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.importOkCredit, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Import OKCredit PDF statements, ZIP, JSON, CSV, or SQLite backups with duplicate protection",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = "Open",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        }
                    }
                }
            }

            // Custom Message Templates
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredReveal(2),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(title = "Message Templates")
                    GlassCard(
                        onClick = { showTemplatesDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_templates_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(KhataTokens.IconTileRadius))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Message,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Custom SMS & WhatsApp Templates", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Customize payment reminder and receipt wording",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("Edit", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Backup, Restore & CSV Export
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredReveal(3)
                ) {
                    SectionHeader(title = strings.backupRestore)
                    Text(
                        "100% local ownership • SHA-256 verified • Optional AES-256-GCM encryption",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    if (BackupRestoreEngine.isBackupStale(settings.lastAutoBackupMillis)) {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .testTag("stale_backup_nudge_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = strings.backupStaleTitle,
                                    tint = khataColors.warning,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.backupStaleTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = khataColors.warning
                                    )
                                    Text(
                                        text = if (settings.lastAutoBackupMillis > 0L) {
                                            val days = ((System.currentTimeMillis() - settings.lastAutoBackupMillis) / 86_400_000L).coerceAtLeast(1L)
                                            "Last backup was $days days ago • ${strings.backupStaleSubtitle}"
                                        } else {
                                            strings.backupStaleSubtitle
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = { showCreateBackupDialog = true },
                                    modifier = Modifier.testTag("stale_backup_now_button")
                                ) {
                                    Text(strings.backupNow)
                                }
                            }
                        }
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Automatic Daily Local Backup", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (settings.lastAutoBackupMillis > 0L)
                                        "Last auto-backup: ${DateUtils.formatDateTime(settings.lastAutoBackupMillis)}"
                                    else "Keeps rolling 7-day local snapshots on device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            GlassSwitch(
                                checked = settings.autoBackupEnabled,
                                onCheckedChange = onSetAutoBackupEnabled,
                                modifier = Modifier.testTag("settings_autobackup_switch")
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Backup Schedule",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                0 to "Off",
                                1 to "Daily",
                                7 to "Weekly",
                                30 to "Monthly"
                            ).forEach { (days, label) ->
                                FilterChip(
                                    selected = settings.backupScheduleIntervalDays == days,
                                    onClick = { onSetBackupScheduleIntervalDays(days) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("backup_interval_$days")
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("External Backup Folder (SAF)", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = if (settings.autoBackupFolderUri.isBlank()) {
                                        "Optional: mirror scheduled backups to a folder on your phone"
                                    } else {
                                        "Mirroring enabled (${settings.autoBackupFolderUri.takeLast(32)})"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                if (settings.autoBackupFolderUri.isNotBlank()) {
                                    TextButton(onClick = { onSetAutoBackupFolderUri("") }) {
                                        Text("Clear")
                                    }
                                }
                                TextButton(
                                    onClick = { backupFolderLauncher.launch(null) },
                                    modifier = Modifier.testTag("pick_backup_folder_button")
                                ) {
                                    Text(if (settings.autoBackupFolderUri.isBlank()) "Choose" else "Change")
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpaceSm), modifier = Modifier.fillMaxWidth()) {
                            GlassButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showCreateBackupDialog = true
                                },
                                variant = GlassButtonVariant.PRIMARY,
                                leadingIcon = Icons.Outlined.Backup,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_create_backup_button")
                            ) {
                                Text("Backup Now")
                            }
                            GlassButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    restoreDocLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                variant = GlassButtonVariant.OUTLINE,
                                leadingIcon = Icons.Outlined.Restore,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_restore_backup_button")
                            ) {
                                Text("Restore File")
                            }
                        }

                        Spacer(Modifier.height(KhataTokens.SpaceSm))
                        GlassButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onExportCsv { file ->
                                    CommunicationUtils.shareFile(context, file, "text/csv", "Export Apna Hisaab Ledger CSV")
                                }
                            },
                            variant = GlassButtonVariant.TINTED,
                            leadingIcon = Icons.Outlined.TableView,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_export_csv_button")
                        ) {
                            Text("Export Full Ledger as CSV")
                        }

                        Spacer(Modifier.height(KhataTokens.SpaceSm))
                        GlassButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onExportGstCsv { file ->
                                    CommunicationUtils.shareFile(context, file, "text/csv", "Export GST Summary CSV")
                                }
                            },
                            variant = GlassButtonVariant.OUTLINE,
                            leadingIcon = Icons.Outlined.TableView,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_export_gst_csv_button")
                        ) {
                            Text("Export GST Summary CSV")
                        }

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Local-First Mode: All accounts and entries stay on your phone in encrypted-backup-ready Room storage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Local Backup Snapshots List
            if (localBackups.isNotEmpty()) {
                item {
                    Text(
                        "Local Backup Snapshots (${localBackups.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(localBackups.take(8), key = { it.file.absolutePath }) { snap ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .springScrollReveal()
                            .animateItem(placementSpec = KhataMotion.listPlacementSpec(com.example.ui.theme.LocalAnimationPreferences.current))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.fileName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "${DateUtils.formatDateTime(snap.createdAtMillis)} • ${snap.sizeBytes / 1024} KB" +
                                        if (snap.isEncrypted) " • AES-256 Encrypted" else " • Plain JSON",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        CommunicationUtils.shareFile(
                                            context,
                                            snap.file,
                                            "application/json",
                                            "Share Apna Hisaab Backup"
                                        )
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Share backup")
                                }
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            val raw = withContext(Dispatchers.IO) {
                                                runCatching { snap.file.readText() }.getOrNull()
                                            }
                                            if (raw != null) {
                                                pendingRestoreRawText = raw
                                                pendingRestorePassphrase = ""
                                                pendingRestoreVerification = withContext(Dispatchers.IO) { onVerifyBackupText(raw, null) }
                                            }
                                        }
                                    }
                                ) {
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    // Create / Export Backup Dialog
    if (showCreateBackupDialog) {
        var encrypt by remember { mutableStateOf(false) }
        var passphrase by remember { mutableStateOf("") }
        var passError by remember { mutableStateOf<String?>(null) }

        GlassDialog(
            onDismissRequest = { showCreateBackupDialog = false },
            title = { Text("Create Full Ledger Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Includes customers, suppliers, transactions, notes, invoices, inventory, and audit logs with SHA-256 verification. Photos and attachments are not included; only their file paths are saved.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Encrypt with AES-256-GCM", style = MaterialTheme.typography.bodyMedium)
                        GlassSwitch(checked = encrypt, onCheckedChange = { encrypt = it })
                    }
                    if (encrypt) {
                        OutlinedTextField(
                            value = passphrase,
                            onValueChange = { passphrase = it; passError = null },
                            label = { Text("Backup Passphrase (min 6 chars)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (passError != null) {
                            Text(passError!!, color = khataColors.payable, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        variant = GlassButtonVariant.OUTLINE,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        onClick = {
                            if (encrypt && passphrase.length < 6) {
                                passError = "Enter at least 6 characters"
                                return@GlassButton
                            }
                            val pass = if (encrypt) passphrase else null
                            showCreateBackupDialog = false
                            onCreateLocalBackup(pass) {}
                        }
                    ) {
                        Text("Save Local")
                    }
                    GlassButton(
                        variant = GlassButtonVariant.PRIMARY,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        onClick = {
                            if (encrypt && passphrase.length < 6) {
                                passError = "Enter at least 6 characters"
                                return@GlassButton
                            }
                            pendingExportPassphrase = if (encrypt) passphrase else null
                            showCreateBackupDialog = false
                            val ext = if (encrypt) "apnahisaab.enc.json" else "apnahisaab.json"
                            exportDocLauncher.launch("ApnaHisaab_Backup_${System.currentTimeMillis()}.$ext")
                        }
                    ) {
                        Text("Export File")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateBackupDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Verified Restore Confirmation Dialog
    val restoreRaw = pendingRestoreRawText
    val restoreCheck = pendingRestoreVerification
    if (restoreRaw != null && restoreCheck != null) {
        GlassDialog(
            onDismissRequest = {
                if (!restoringBackup) {
                    pendingRestoreRawText = null
                    pendingRestoreVerification = null
                    pendingRestorePassphrase = ""
                }
            },
            title = { Text("Verify & Restore Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (restoreCheck.isEncrypted && !restoreCheck.isValid) {
                        Text(
                            restoreCheck.errorMessage ?: "This backup is AES-256 encrypted. Enter your passphrase to verify.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = pendingRestorePassphrase,
                            onValueChange = { pendingRestorePassphrase = it },
                            label = { Text("Passphrase") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        GlassButton(
                            variant = GlassButtonVariant.PRIMARY,
                            onClick = {
                                pendingRestoreVerification = onVerifyBackupText(restoreRaw, pendingRestorePassphrase)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Verify Passphrase")
                        }
                    } else if (!restoreCheck.isValid) {
                        Text(
                            restoreCheck.errorMessage ?: "Backup verification failed.",
                            color = khataColors.payable,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            "SHA-256 Checksum Verified • Schema v${restoreCheck.schemaVersion}",
                            color = khataColors.receivable,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("Exported: ${DateUtils.formatDateTime(restoreCheck.exportedAtMillis)}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Contains: ${restoreCheck.partyCount} parties, ${restoreCheck.transactionCount} entries, ${restoreCheck.invoiceCount} invoices, ${restoreCheck.productCount} products.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Restoring replaces all current books and ledger records. Export a fresh backup first. Photos and attachments are not restored from this file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = khataColors.warning
                        )
                    }
                }
            },
            confirmButton = {
                if (restoreCheck.isValid) {
                    GlassButton(
                        variant = GlassButtonVariant.PRIMARY,
                        enabled = !restoringBackup,
                        onClick = {
                            if (restoringBackup) return@GlassButton
                            restoringBackup = true
                            val pass = if (restoreCheck.isEncrypted) pendingRestorePassphrase else null
                            onRestoreBackupPayload(restoreRaw, pass) { result ->
                                restoringBackup = false
                                if (result.success) {
                                    pendingRestoreRawText = null
                                    pendingRestoreVerification = null
                                    pendingRestorePassphrase = ""
                                }
                            }
                        }
                    ) {
                        Text(if (restoringBackup) "Restoring…" else "Confirm Restore")
                    }
                }
            },
            dismissButton = {
                TextButton(enabled = !restoringBackup, onClick = {
                    pendingRestoreRawText = null
                    pendingRestoreVerification = null
                    pendingRestorePassphrase = ""
                }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Message Templates Dialog
    if (showTemplatesDialog) {
        var remTemplate by remember {
            mutableStateOf(
                settings.customReminderTemplate.ifBlank { CommunicationUtils.defaultReminderTemplate(settings.language) }
            )
        }
        var recTemplate by remember {
            mutableStateOf(
                settings.customReceiptTemplate.ifBlank { CommunicationUtils.defaultReceiptTemplate(settings.language) }
            )
        }
        GlassDialog(
            onDismissRequest = { showTemplatesDialog = false },
            title = { Text("Message Templates") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Placeholders: {customer}, {business}, {amount}, {balance}, {date}, {method}, {note}, {upi_line}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = remTemplate,
                        onValueChange = { remTemplate = it },
                        label = { Text("Payment Reminder Template") },
                        minLines = 3
                    )
                    OutlinedTextField(
                        value = recTemplate,
                        onValueChange = { recTemplate = it },
                        label = { Text("Payment Receipt Template") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                GlassButton(
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        onUpdateTemplates(remTemplate.trim(), recTemplate.trim())
                        showTemplatesDialog = false
                    }
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        remTemplate = CommunicationUtils.defaultReminderTemplate(settings.language)
                        recTemplate = CommunicationUtils.defaultReceiptTemplate(settings.language)
                    }) {
                        Text("Reset")
                    }
                    TextButton(onClick = { showTemplatesDialog = false }) { Text(strings.cancel) }
                }
            }
        )
    }
}

@Composable
private fun AdvancedModuleTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        onClick = onClick,
        cornerRadius = KhataTokens.CardRadius,
        contentPadding = 14.dp,
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(KhataTokens.IconTileRadius))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
