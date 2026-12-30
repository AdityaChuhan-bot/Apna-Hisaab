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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.dao.TransactionWithParty
import com.example.data.local.entity.CashbookEntryEntity
import com.example.data.local.entity.CashbookType
import com.example.data.local.entity.TransactionType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonVariant
import com.example.ui.components.glass.GlassCard
import com.example.ui.components.glass.GlassSurfaceTier
import com.example.ui.components.glass.GlassTabBar
import com.example.ui.components.glass.GlassTabItem
import com.example.ui.components.glass.GlassToolbar
import com.example.ui.i18n.LocalKhataStrings
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalKhataColors
import com.example.util.DateUtils
import com.example.util.MoneyUtils

@Composable
fun RecycleBinScreen(
    deletedTransactions: List<TransactionWithParty>,
    deletedCashbookEntries: List<CashbookEntryEntity>,
    onRestoreTransaction: (Long) -> Unit,
    onPurgeTransaction: (Long) -> Unit,
    onRestoreCashbook: (Long) -> Unit,
    onPurgeCashbook: (Long) -> Unit,
    onEmptyTrash: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val khataColors = LocalKhataColors.current
    val strings = LocalKhataStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEmptyConfirm by remember { mutableStateOf(false) }
    var pendingPurgeTxn by remember { mutableStateOf<TransactionWithParty?>(null) }
    var pendingPurgeCashbook by remember { mutableStateOf<CashbookEntryEntity?>(null) }

    val totalTrash = deletedTransactions.size + deletedCashbookEntries.size

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            GlassToolbar(
                title = strings.recycleBin,
                subtitle = if (totalTrash == 0) strings.recycleBinEmpty else "$totalTrash",
                onBack = onBack,
                backTestTag = "recycle_bin_back",
                actions = {
                    if (totalTrash > 0) {
                        IconButton(
                            onClick = { showEmptyConfirm = true },
                            modifier = Modifier.testTag("empty_trash_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = strings.emptyBin,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = KhataTokens.ScreenPadding)
                .testTag("recycle_bin_screen")
        ) {
            Spacer(Modifier.height(KhataTokens.SpacingSm))
            GlassTabBar(
                tabs = listOf(
                    GlassTabItem("Ledger (${deletedTransactions.size})", testTag = "trash_tab_ledger"),
                    GlassTabItem("Cashbook (${deletedCashbookEntries.size})", testTag = "trash_tab_cashbook")
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )
            Spacer(Modifier.height(KhataTokens.SpacingMd))

            if (selectedTab == 0) {
                if (deletedTransactions.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.RestoreFromTrash,
                        title = strings.recycleBinEmpty,
                        subtitle = "Soft-deleted customer and supplier transactions appear here so you can restore them anytime."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm),
                        contentPadding = PaddingValues(bottom = 110.dp)
                    ) {
                        items(deletedTransactions, key = { it.transaction.id }) { row ->
                            val isGave = row.transaction.type == TransactionType.YOU_GAVE.name
                            GlassCard(tier = GlassSurfaceTier.FROSTED) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.partyName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${if (isGave) strings.youGave else strings.youGot} • ${DateUtils.formatShortDate(row.transaction.timestamp)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (row.transaction.description.isNotBlank()) {
                                            Text(
                                                text = row.transaction.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = MoneyUtils.formatRupees(row.transaction.amountPaise),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isGave) khataColors.payable else khataColors.receivable
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(onClick = { onRestoreTransaction(row.transaction.id) }) {
                                        Icon(
                                            Icons.Outlined.RestoreFromTrash,
                                            contentDescription = "Restore entry",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { pendingPurgeTxn = row }) {
                                        Icon(
                                            Icons.Outlined.DeleteForever,
                                            contentDescription = "Delete permanently",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (deletedCashbookEntries.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.RestoreFromTrash,
                        title = strings.recycleBinEmpty,
                        subtitle = "Deleted Cash In and Cash Out records are kept safely here until you restore or purge them."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm),
                        contentPadding = PaddingValues(bottom = 110.dp)
                    ) {
                        items(deletedCashbookEntries, key = { it.id }) { entry ->
                            val isIn = entry.type == CashbookType.CASH_IN.name
                            GlassCard(tier = GlassSurfaceTier.FROSTED) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.category,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${if (isIn) "Cash In" else "Cash Out"} • ${DateUtils.formatShortDate(entry.timestamp)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (entry.description.isNotBlank()) {
                                            Text(
                                                text = entry.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = MoneyUtils.formatRupees(entry.amountPaise),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isIn) khataColors.receivable else khataColors.payable
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(onClick = { onRestoreCashbook(entry.id) }) {
                                        Icon(
                                            Icons.Outlined.RestoreFromTrash,
                                            contentDescription = "Restore cashbook entry",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { pendingPurgeCashbook = entry }) {
                                        Icon(
                                            Icons.Outlined.DeleteForever,
                                            contentDescription = "Delete permanently",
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

    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirm = false },
            title = { Text("${strings.emptyBin}?") },
            text = { Text("This permanently deletes all $totalTrash items. This action cannot be undone.") },
            confirmButton = {
                GlassButton(
                    onClick = {
                        onEmptyTrash()
                        showEmptyConfirm = false
                    },
                    variant = GlassButtonVariant.DANGER
                ) { Text(strings.deleteForever) }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    pendingPurgeTxn?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingPurgeTxn = null },
            title = { Text("${strings.deleteForever}?") },
            text = { Text("Remove ${MoneyUtils.formatRupees(target.transaction.amountPaise)} for ${target.partyName} forever?") },
            confirmButton = {
                GlassButton(
                    onClick = {
                        onPurgeTransaction(target.transaction.id)
                        pendingPurgeTxn = null
                    },
                    variant = GlassButtonVariant.DANGER
                ) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { pendingPurgeTxn = null }) { Text(strings.cancel) }
            }
        )
    }

    pendingPurgeCashbook?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingPurgeCashbook = null },
            title = { Text("${strings.deleteForever}?") },
            text = { Text("Remove ${MoneyUtils.formatRupees(target.amountPaise)} (${target.category}) forever?") },
            confirmButton = {
                GlassButton(
                    onClick = {
                        onPurgeCashbook(target.id)
                        pendingPurgeCashbook = null
                    },
                    variant = GlassButtonVariant.DANGER
                ) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { pendingPurgeCashbook = null }) { Text(strings.cancel) }
            }
        )
    }
}
