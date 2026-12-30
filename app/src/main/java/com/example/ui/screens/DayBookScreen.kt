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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.entity.InvoiceEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.StockMovementType
import com.example.data.local.entity.TransactionType
import com.example.ui.components.EmptyStateView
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
import kotlin.math.abs

private data class DayBookRow(
    val key: String,
    val timestamp: Long,
    val title: String,
    val subtitle: String,
    val amountPaise: Long,
    val isInflow: Boolean
)

@Composable
fun DayBookScreen(
    transactions: List<TransactionWithParty>,
    cashbookEntries: List<CashbookEntryEntity>,
    invoices: List<InvoiceEntity>,
    products: List<ProductEntity>,
    stockMovements: List<StockMovementEntity>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalKhataStrings.current
    val khataColors = LocalKhataColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var dayOffset by remember { mutableIntStateOf(0) } // 0 = Today, 1 = Yesterday, 7 = Last 7 days

    val now = remember { System.currentTimeMillis() }
    val dayMs = 86_400_000L
    val startOfToday = remember(now) { DateUtils.startOfTodayMillis(now) }

    val rangeStart = when (dayOffset) {
        0 -> startOfToday
        1 -> startOfToday - dayMs
        else -> startOfToday - 6L * dayMs
    }
    val rangeEnd = if (dayOffset == 1) startOfToday - 1L else now

    val dayRows = remember(transactions, cashbookEntries, invoices, rangeStart, rangeEnd) {
        buildList {
            transactions.filter { it.transaction.timestamp in rangeStart..rangeEnd }.forEach { t ->
                val isGot = t.transaction.type == TransactionType.YOU_GOT.name
                add(
                    DayBookRow(
                        key = "txn_${t.transaction.id}",
                        timestamp = t.transaction.timestamp,
                        title = t.partyName,
                        subtitle = "${if (isGot) "Ledger In" else "Ledger Out"} • ${t.transaction.paymentMethod}",
                        amountPaise = t.transaction.amountPaise,
                        isInflow = isGot
                    )
                )
            }
            cashbookEntries.filter { it.timestamp in rangeStart..rangeEnd }.forEach { c ->
                val isIn = c.type == CashbookType.CASH_IN.name
                add(
                    DayBookRow(
                        key = "cb_${c.id}",
                        timestamp = c.timestamp,
                        title = c.category.ifBlank { if (isIn) "Cash In" else "Cash Out" },
                        subtitle = "Cashbook • ${c.description.ifBlank { c.paymentMethod }}",
                        amountPaise = c.amountPaise,
                        isInflow = isIn
                    )
                )
            }
            invoices.filter { it.issueDate in rangeStart..rangeEnd }.forEach { inv ->
                add(
                    DayBookRow(
                        key = "inv_${inv.id}",
                        timestamp = inv.issueDate,
                        title = "${inv.invoiceNumber} • ${inv.partyName}",
                        subtitle = if (inv.isCreditNote) "Credit Note / Return" else "Invoice • ${inv.status}",
                        amountPaise = inv.grandTotalPaise,
                        isInflow = !inv.isCreditNote
                    )
                )
            }
        }.sortedByDescending { it.timestamp }
    }

    val dayInTotal = remember(dayRows) { dayRows.filter { it.isInflow }.sumOf { it.amountPaise } }
    val dayOutTotal = remember(dayRows) { dayRows.filter { !it.isInflow }.sumOf { it.amountPaise } }

    // Simple Profit & Loss estimate (this month)
    val startOfMonth = remember(now) { DateUtils.startOfMonthMillis(now) }
    val pnl = remember(invoices, cashbookEntries, products, stockMovements, startOfMonth) {
        val monthInvoices = invoices.filter { it.issueDate >= startOfMonth }
        val salesRevenue = monthInvoices.filter { !it.isCreditNote }.sumOf { it.subtotalPaise }
        val returnsTotal = monthInvoices.filter { it.isCreditNote }.sumOf { it.subtotalPaise }
        val netRevenue = (salesRevenue - returnsTotal).coerceAtLeast(0L)

        val productById = products.associateBy { it.id }
        val cogsPaise = stockMovements
            .filter { it.timestamp >= startOfMonth && it.movementType == StockMovementType.SALE.name }
            .sumOf { m ->
                val buyPrice = productById[m.productId]?.purchasePricePaise ?: 0L
                MoneyUtils.calculateLineBasePaise(abs(m.deltaMilliUnits), buyPrice)
            }
        val cashbookSales = cashbookEntries
            .filter { it.timestamp >= startOfMonth && it.type == CashbookType.CASH_IN.name }
            .sumOf { it.amountPaise }
        val cashbookExpenses = cashbookEntries
            .filter { it.timestamp >= startOfMonth && it.type == CashbookType.CASH_OUT.name }
            .sumOf { it.amountPaise }
        val grossProfit = (netRevenue + cashbookSales) - cogsPaise
        val estimatedNetProfit = grossProfit - cashbookExpenses
        PnlSummary(netRevenue, returnsTotal, cashbookSales, cogsPaise, cashbookExpenses, grossProfit, estimatedNetProfit)
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            GlassToolbar(
                title = "${strings.dayBook} & ${strings.profitAndLoss}",
                subtitle = "Unified daily timeline & monthly margin estimate",
                onBack = onBack,
                backTestTag = "day_book_back"
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = KhataTokens.ScreenPadding)
                .testTag("day_book_screen")
        ) {
            Spacer(Modifier.height(KhataTokens.SpacingSm))
            GlassTabBar(
                tabs = listOf(
                    GlassTabItem(strings.dayBook, testTag = "tab_day_book"),
                    GlassTabItem(strings.profitAndLoss, testTag = "tab_profit_loss")
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )
            Spacer(Modifier.height(KhataTokens.SpacingMd))

            if (selectedTab == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = dayOffset == 0, onClick = { dayOffset = 0 }, label = { Text("Today") })
                    FilterChip(selected = dayOffset == 1, onClick = { dayOffset = 1 }, label = { Text("Yesterday") })
                    FilterChip(selected = dayOffset == 7, onClick = { dayOffset = 7 }, label = { Text("Last 7 Days") })
                }
                Spacer(Modifier.height(KhataTokens.SpacingSm))
                GlassCard(tier = GlassSurfaceTier.PROMINENT) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Inflow", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(MoneyUtils.formatRupees(dayInTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = khataColors.receivable)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Outflow", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(MoneyUtils.formatRupees(dayOutTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = khataColors.payable)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Net", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val net = dayInTotal - dayOutTotal
                            Text(
                                MoneyUtils.formatRupees(net),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (net >= 0) khataColors.receivable else khataColors.payable
                            )
                        }
                    }
                }
                Spacer(Modifier.height(KhataTokens.SpacingSm))

                if (dayRows.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.EventNote,
                        title = "No activity in this period",
                        subtitle = "Ledger entries, Cashbook entries, and Invoices will appear here together."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 110.dp)
                    ) {
                        items(dayRows, key = { it.key }) { row ->
                            GlassCard(tier = GlassSurfaceTier.FROSTED) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(row.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            "${row.subtitle} • ${DateUtils.formatDateTime(row.timestamp)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${if (row.isInflow) "+" else "-"}${MoneyUtils.formatRupees(row.amountPaise)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (row.isInflow) khataColors.receivable else khataColors.payable
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 110.dp)
                ) {
                    item {
                        GlassCard(tier = GlassSurfaceTier.PROMINENT) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("This Month Estimate", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    MoneyUtils.formatRupees(pnl.netProfitPaise),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pnl.netProfitPaise >= 0) khataColors.receivable else khataColors.payable
                                )
                                Text(
                                    "Estimated Net Profit (Invoices + Cashbook In − Stock Cost − Expenses)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    item {
                        GlassCard(tier = GlassSurfaceTier.FROSTED) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PnlLine("Invoice Revenue (excl. GST)", pnl.invoiceNetRevenuePaise, khataColors.receivable)
                                PnlLine("Sales Returns / Credit Notes", -pnl.creditNotesPaise, khataColors.payable)
                                PnlLine("Cashbook Cash In", pnl.cashbookSalesPaise, khataColors.receivable)
                                HorizontalDivider()
                                PnlLine("Estimated Cost of Goods Sold (COGS)", -pnl.cogsPaise, khataColors.payable)
                                PnlLine("Gross Profit", pnl.grossProfitPaise, if (pnl.grossProfitPaise >= 0) khataColors.receivable else khataColors.payable)
                                HorizontalDivider()
                                PnlLine("Cashbook Expenses (Cash Out)", -pnl.cashbookExpensesPaise, khataColors.payable)
                                HorizontalDivider()
                                PnlLine(
                                    "Estimated Net Profit",
                                    pnl.netProfitPaise,
                                    if (pnl.netProfitPaise >= 0) khataColors.receivable else khataColors.payable,
                                    bold = true
                                )
                            }
                        }
                    }
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.TrendingUp,
                            title = "How margins are estimated",
                            subtitle = "Keep product purchase prices updated in Inventory for more accurate COGS and gross profit estimates."
                        )
                    }
                }
            }
        }
    }
}

private data class PnlSummary(
    val invoiceNetRevenuePaise: Long,
    val creditNotesPaise: Long,
    val cashbookSalesPaise: Long,
    val cogsPaise: Long,
    val cashbookExpensesPaise: Long,
    val grossProfitPaise: Long,
    val netProfitPaise: Long
)

@Composable
private fun PnlLine(label: String, valuePaise: Long, valueColor: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = MoneyUtils.formatRupees(valuePaise),
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
