package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.KhataProDatabase
import com.example.data.local.dao.PartyWithSummary
import com.example.data.local.dao.TransactionWithParty
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.CashbookEntryEntity
import com.example.data.local.entity.CashbookType
import com.example.data.local.entity.CommunicationLogEntity
import com.example.data.local.entity.InvoiceEntity
import com.example.data.local.entity.InvoiceItemEntity
import com.example.data.local.entity.InvoiceStatus
import com.example.data.local.entity.InvoiceType
import com.example.data.local.entity.PartyEntity
import com.example.data.local.entity.PartyType
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.local.entity.RecurringEntryKind
import com.example.data.local.entity.RecurringFrequency
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.StockMovementType
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import com.example.util.ValidationUtils
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import org.json.JSONObject
import kotlin.math.abs

data class LedgerEntryWithRunningBalance(
    val transaction: TransactionEntity,
    val runningBalancePaise: Long
)

data class DashboardSummary(
    val totalReceivablesPaise: Long = 0L,
    val totalPayablesPaise: Long = 0L,
    val netPositionPaise: Long = 0L,
    val todayGivenPaise: Long = 0L,
    val todayReceivedPaise: Long = 0L,
    val todayTransactionCount: Int = 0,
    val monthlyGivenPaise: Long = 0L,
    val monthlyReceivedPaise: Long = 0L,
    val customerOutstandingPaise: Long = 0L,
    val supplierOutstandingPaise: Long = 0L,
    val overdueTransactions: List<TransactionWithParty> = emptyList(),
    val recentTransactions: List<TransactionWithParty> = emptyList(),
    val topOutstandingCustomers: List<PartyWithSummary> = emptyList(),
    val topOutstandingSuppliers: List<PartyWithSummary> = emptyList(),
    val totalActiveCustomers: Int = 0,
    val totalActiveSuppliers: Int = 0,
    val sevenDaySparklinePoints: List<Float> = List(7) { 0f }
)

data class InvoiceWithItems(
    val invoice: InvoiceEntity,
    val items: List<InvoiceItemEntity>
)

sealed class SaveTransactionResult {
    data class Success(val transactionId: Long) : SaveTransactionResult()
    data class DuplicateDetected(val existingId: Long, val message: String) : SaveTransactionResult()
    data class ValidationError(val message: String) : SaveTransactionResult()
}

sealed class SettleAccountResult {
    data class Settled(
        val transactionId: Long,
        val settledAmountPaise: Long,
        val wasReceivable: Boolean
    ) : SettleAccountResult()
    data object AlreadySettled : SettleAccountResult()
    data class Error(val message: String) : SettleAccountResult()
}

class LedgerRepository(private val db: KhataProDatabase) {

    private val partyDao = db.partyDao()
    private val transactionDao = db.transactionDao()
    private val auditLogDao = db.auditLogDao()
    private val commLogDao = db.communicationLogDao()
    private val invoiceDao = db.invoiceDao()
    private val inventoryDao = db.inventoryDao()
    private val cashbookDao = db.cashbookDao()
    private val businessDao = db.businessDao()
    private val recurringDao = db.recurringEntryDao()

    fun observeActiveParties(businessId: Long = 1L): Flow<List<PartyWithSummary>> =
        partyDao.observePartiesWithSummary(archived = false, businessId = businessId)

    fun observeArchivedParties(businessId: Long = 1L): Flow<List<PartyWithSummary>> =
        partyDao.observePartiesWithSummary(archived = true, businessId = businessId)

    fun observePartyWithSummary(partyId: Long): Flow<PartyWithSummary?> =
        partyDao.observePartyWithSummary(partyId)

    fun observeAllTransactions(businessId: Long = 1L): Flow<List<TransactionWithParty>> =
        transactionDao.observeAllActiveTransactions(businessId = businessId)

    fun observeTransactionsInRange(
        fromMillis: Long,
        toMillis: Long,
        businessId: Long = 1L
    ): Flow<List<TransactionWithParty>> =
        transactionDao.observeTransactionsInRange(fromMillis, toMillis, businessId = businessId)

    fun observeRecentAuditLogs(limit: Int = 200): Flow<List<AuditLogEntity>> =
        auditLogDao.observeRecentLogs(limit)

    fun observeEntityAuditLogs(entityType: String, entityId: Long): Flow<List<AuditLogEntity>> =
        auditLogDao.observeLogsForEntity(entityType, entityId)

    fun observeCommunicationLogs(): Flow<List<CommunicationLogEntity>> =
        commLogDao.observeRecentLogs()

    fun observePartyCommunicationLogs(partyId: Long): Flow<List<CommunicationLogEntity>> =
        commLogDao.observeForParty(partyId)

    fun observeAllInvoices(businessId: Long = 1L): Flow<List<InvoiceEntity>> =
        invoiceDao.observeAllInvoices(businessId = businessId)
    fun observeAllProducts(businessId: Long = 1L): Flow<List<ProductEntity>> =
        inventoryDao.observeAllProducts(businessId = businessId)
    fun observeLowStockProducts(businessId: Long = 1L): Flow<List<ProductEntity>> =
        inventoryDao.observeLowStockProducts(businessId = businessId)
    fun observeRecentStockMovements(businessId: Long = 1L): Flow<List<StockMovementEntity>> =
        inventoryDao.observeRecentMovements(businessId = businessId)
    fun observeProductMovements(productId: Long): Flow<List<StockMovementEntity>> =
        inventoryDao.observeMovementsForProduct(productId)
    fun observeCashbookEntries(businessId: Long = 1L): Flow<List<CashbookEntryEntity>> =
        cashbookDao.observeActiveEntries(businessId = businessId)

    fun observePartyLedgerWithRunningBalances(partyId: Long): Flow<List<LedgerEntryWithRunningBalance>> {
        return combine(
            partyDao.observePartyWithSummary(partyId),
            transactionDao.observePartyTransactionsChronological(partyId)
        ) { summary, txns ->
            computeRunningBalances(summary?.party?.openingBalancePaise ?: 0L, txns)
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    fun computeRunningBalances(
        openingBalancePaise: Long,
        chronologicalTransactions: List<TransactionEntity>
    ): List<LedgerEntryWithRunningBalance> {
        var running = openingBalancePaise
        return chronologicalTransactions.map { txn ->
            running = if (txn.type == TransactionType.YOU_GAVE.name) {
                running + txn.amountPaise
            } else {
                running - txn.amountPaise
            }
            LedgerEntryWithRunningBalance(transaction = txn, runningBalancePaise = running)
        }
    }

    fun observeDashboardSummary(businessId: Long = 1L): Flow<DashboardSummary> {
        return combine(
            partyDao.observePartiesWithSummary(archived = false, businessId = businessId),
            transactionDao.observeAllActiveTransactions(businessId = businessId)
        ) { parties, transactions ->
            val now = System.currentTimeMillis()
            val startOfToday = DateUtils.startOfTodayMillis(now)
            val startOfMonth = DateUtils.startOfMonthMillis(now)

            var totalReceivables = 0L
            var totalPayables = 0L
            var customerOutstanding = 0L
            var supplierOutstanding = 0L
            val activeCustomers = mutableListOf<PartyWithSummary>()
            val activeSuppliers = mutableListOf<PartyWithSummary>()

            for (p in parties) {
                val bal = p.netBalancePaise
                if (bal > 0L) totalReceivables += bal
                else if (bal < 0L) totalPayables += abs(bal)

                if (p.party.type == PartyType.CUSTOMER.name) {
                    activeCustomers.add(p)
                    if (bal > 0L) customerOutstanding += bal
                } else {
                    activeSuppliers.add(p)
                    if (bal < 0L) supplierOutstanding += abs(bal)
                }
            }

            var todayGiven = 0L
            var todayReceived = 0L
            var todayCount = 0
            var monthGiven = 0L
            var monthReceived = 0L
            val partyBalances = parties.associate { it.party.id to it.netBalancePaise }
            val overdue = mutableListOf<TransactionWithParty>()

            val oneDayMs = 24L * 60L * 60L * 1000L
            val sparklineStart = startOfToday - 6L * oneDayMs
            val dailyNet = FloatArray(7) { 0f }

            for (t in transactions) {
                val txn = t.transaction
                val ts = txn.timestamp
                if (ts >= startOfToday) {
                    todayCount++
                    if (txn.type == TransactionType.YOU_GAVE.name) todayGiven += txn.amountPaise
                    else todayReceived += txn.amountPaise
                }
                if (ts >= startOfMonth) {
                    if (txn.type == TransactionType.YOU_GAVE.name) monthGiven += txn.amountPaise
                    else monthReceived += txn.amountPaise
                }
                if (ts >= sparklineStart) {
                    val dayIdx = ((DateUtils.startOfTodayMillis(ts) - sparklineStart) / oneDayMs).toInt()
                    if (dayIdx in 0..6) {
                        val delta = if (txn.type == TransactionType.YOU_GOT.name) {
                            txn.amountPaise / 100f
                        } else {
                            -(txn.amountPaise / 100f)
                        }
                        dailyNet[dayIdx] += delta
                    }
                }
                val due = txn.dueDate
                if (due != null && due < now && txn.type == TransactionType.YOU_GAVE.name) {
                    if ((partyBalances[txn.partyId] ?: 0L) > 0L) overdue.add(t)
                }
            }

            var runningNet = 0f
            val sparklinePoints = dailyNet.map { d ->
                runningNet += d
                runningNet
            }

            DashboardSummary(
                totalReceivablesPaise = totalReceivables,
                totalPayablesPaise = totalPayables,
                netPositionPaise = totalReceivables - totalPayables,
                todayGivenPaise = todayGiven,
                todayReceivedPaise = todayReceived,
                todayTransactionCount = todayCount,
                monthlyGivenPaise = monthGiven,
                monthlyReceivedPaise = monthReceived,
                customerOutstandingPaise = customerOutstanding,
                supplierOutstandingPaise = supplierOutstanding,
                overdueTransactions = overdue.sortedBy { it.transaction.dueDate ?: Long.MAX_VALUE },
                recentTransactions = transactions.take(15),
                topOutstandingCustomers = activeCustomers
                    .filter { it.netBalancePaise > 0L }
                    .sortedByDescending { it.netBalancePaise }
                    .take(5),
                topOutstandingSuppliers = activeSuppliers
                    .filter { it.netBalancePaise < 0L }
                    .sortedBy { it.netBalancePaise }
                    .take(5),
                totalActiveCustomers = activeCustomers.size,
                totalActiveSuppliers = activeSuppliers.size,
                sevenDaySparklinePoints = sparklinePoints
            )
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    suspend fun saveParty(party: PartyEntity): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val trimmedName = party.name.trim()
        require(trimmedName.isNotBlank()) { "Account name cannot be empty." }
        require(party.type == PartyType.CUSTOMER.name || party.type == PartyType.SUPPLIER.name) {
            "Invalid account type."
        }
        val trimmedPhone = party.phone.trim()
        ValidationUtils.validateOptionalPhone(trimmedPhone)?.let { throw IllegalArgumentException(it) }
        ValidationUtils.validateSignedAmountPaise(party.openingBalancePaise)?.let { throw IllegalArgumentException(it) }

        // Prevent accidental duplicate accounts within the same PartyType (Customer vs Supplier)
        val allExisting = partyDao.getAllPartiesOnce()
        val phoneKey = ValidationUtils.normalizePhoneKey(trimmedPhone)
        val duplicate = allExisting.firstOrNull { ex ->
            ex.id != party.id &&
                ex.businessId == party.businessId &&
                ex.type == party.type &&
                (
                    ex.name.trim().equals(trimmedName, ignoreCase = true) ||
                        (phoneKey.length >= 10 && ValidationUtils.normalizePhoneKey(ex.phone) == phoneKey)
                    )
        }
        if (duplicate != null) {
            val archivedNote = if (duplicate.isArchived) " (currently archived — restore it from the Archived filter)" else ""
            val matchReason = if (duplicate.name.trim().equals(trimmedName, ignoreCase = true)) {
                "An account named '${duplicate.name}' already exists$archivedNote."
            } else {
                "Phone number '${trimmedPhone}' is already linked to '${duplicate.name}'$archivedNote."
            }
            throw IllegalArgumentException(matchReason)
        }

        val normalizedParty = party.copy(
            name = trimmedName,
            phone = trimmedPhone,
            address = party.address.trim(),
            category = party.category.trim().ifBlank { "General" }
        )

        if (normalizedParty.id == 0L) {
            val insertedId = partyDao.insertParty(normalizedParty.copy(createdAt = now, updatedAt = now))
            auditLogDao.insertLog(
                AuditLogEntity(
                    entityType = "PARTY",
                    entityId = insertedId,
                    action = "CREATE",
                    summary = "Added ${normalizedParty.type.lowercase()} '${normalizedParty.name}' (Opening: ${MoneyUtils.formatRupees(normalizedParty.openingBalancePaise, showSign = true)})",
                    newSnapshotJson = partyToJson(normalizedParty.copy(id = insertedId))
                )
            )
            insertedId
        } else {
            val existing = partyDao.getPartyById(normalizedParty.id)
                ?: throw IllegalArgumentException("Account no longer exists.")
            require(existing.businessId == normalizedParty.businessId) { "Cannot move an account to another book." }
            val updated = normalizedParty.copy(
                createdAt = existing.createdAt,
                updatedAt = now
            )
            partyDao.updateParty(updated)
            auditLogDao.insertLog(
                AuditLogEntity(
                    entityType = "PARTY",
                    entityId = normalizedParty.id,
                    action = "UPDATE",
                    summary = "Updated '${normalizedParty.name}' profile / opening balance",
                    previousSnapshotJson = partyToJson(existing),
                    newSnapshotJson = partyToJson(updated)
                )
            )
            normalizedParty.id
        }
    }

    suspend fun setPartyArchived(partyId: Long, archived: Boolean) = db.withTransaction {
        val party = partyDao.getPartyById(partyId) ?: return@withTransaction
        partyDao.setArchived(partyId, archived)
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "PARTY",
                entityId = partyId,
                action = if (archived) "ARCHIVE" else "RESTORE",
                summary = "${if (archived) "Archived" else "Restored"} '${party.name}'"
            )
        )
    }

    suspend fun updatePartyNextDueDate(partyId: Long, nextDueDate: Long?) = db.withTransaction {
        val party = partyDao.getPartyById(partyId) ?: return@withTransaction
        if (nextDueDate != null) {
            ValidationUtils.validateTimestamp(nextDueDate)?.let { throw IllegalArgumentException(it) }
        }
        partyDao.updateNextDueDate(partyId, nextDueDate)
        val label = nextDueDate?.let { DateUtils.formatShortDate(it) } ?: "Cleared"
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "PARTY",
                entityId = partyId,
                action = "UPDATE",
                summary = "Updated collection due date for '${party.name}' to $label"
            )
        )
    }

    /**
     * Atomically computes the live net balance for a party inside a single DB transaction
     * and inserts an exact balancing entry to bring the account cleanly to ₹0.
     * Prevents stale-UI or double-tap duplicate settlements.
     */
    suspend fun settlePartyAccount(
        partyId: Long,
        paymentMethod: PaymentMethod = PaymentMethod.CASH,
        note: String = ""
    ): SettleAccountResult = db.withTransaction {
        val summary = partyDao.getPartyWithSummaryOnce(partyId)
            ?: return@withTransaction SettleAccountResult.Error("Account not found.")
        val liveNetBalance = summary.netBalancePaise
        if (liveNetBalance == 0L) {
            return@withTransaction SettleAccountResult.AlreadySettled
        }

        val wasReceivable = liveNetBalance > 0L
        val balancingType = if (wasReceivable) TransactionType.YOU_GOT else TransactionType.YOU_GAVE
        val balancingAmount = abs(liveNetBalance)
        val now = System.currentTimeMillis()
        val settlementTxn = TransactionEntity(
            partyId = partyId,
            type = balancingType.name,
            amountPaise = balancingAmount,
            timestamp = now,
            description = "Account Settled",
            note = note.trim().ifBlank { "Full settlement — no money receivable or payable" },
            paymentMethod = paymentMethod.name,
            category = "Settlement",
            isDeleted = false,
            deletedAt = null,
            createdAt = now,
            updatedAt = now
        )
        val txnId = transactionDao.insertTransaction(settlementTxn)
        partyDao.updateNextDueDate(partyId, null, now)
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "TRANSACTION",
                entityId = txnId,
                action = "SETTLE",
                summary = "Settled '${summary.party.name}' to ₹0 (${if (wasReceivable) "Received" else "Paid"} ${MoneyUtils.formatRupees(balancingAmount)} via ${paymentMethod.displayName})",
                newSnapshotJson = transactionToJson(settlementTxn.copy(id = txnId))
            )
        )
        SettleAccountResult.Settled(
            transactionId = txnId,
            settledAmountPaise = balancingAmount,
            wasReceivable = wasReceivable
        )
    }

    suspend fun deleteParty(partyId: Long) = db.withTransaction {
        val summary = partyDao.getPartyWithSummaryOnce(partyId) ?: return@withTransaction
        val party = summary.party
        // Cleanly unlink invoices so no dangling partyId references remain
        invoiceDao.clearPartyLink(partyId)
        partyDao.deleteParty(party)
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "PARTY",
                entityId = partyId,
                action = "DELETE",
                summary = "Deleted party '${party.name}' (${summary.transactionCount} entries, final balance ${MoneyUtils.formatRupees(summary.netBalancePaise, showSign = true)})",
                previousSnapshotJson = partyToJson(party)
            )
        )
    }

    suspend fun getPartyById(partyId: Long): PartyEntity? = partyDao.getPartyById(partyId)

    suspend fun getPartyLedgerSnapshot(partyId: Long): Pair<PartyEntity, List<LedgerEntryWithRunningBalance>>? {
        val party = partyDao.getPartyById(partyId) ?: return null
        val txns = transactionDao.getPartyTransactionsChronologicalOnce(partyId)
        return party to computeRunningBalances(party.openingBalancePaise, txns)
    }

    suspend fun addTransaction(
        transaction: TransactionEntity,
        allowDuplicateOverride: Boolean = false
    ): SaveTransactionResult {
        ValidationUtils.validatePositiveAmountPaise(transaction.amountPaise)?.let {
            return SaveTransactionResult.ValidationError(it)
        }
        if (transaction.type != TransactionType.YOU_GAVE.name && transaction.type != TransactionType.YOU_GOT.name) {
            return SaveTransactionResult.ValidationError("Invalid transaction direction.")
        }
        ValidationUtils.validateTimestamp(transaction.timestamp)?.let {
            return SaveTransactionResult.ValidationError(it)
        }
        transaction.dueDate?.let { due ->
            ValidationUtils.validateTimestamp(due)?.let {
                return SaveTransactionResult.ValidationError("Invalid due date: $it")
            }
        }
        return db.withTransaction {
            val party = partyDao.getPartyById(transaction.partyId)
                ?: return@withTransaction SaveTransactionResult.ValidationError("Selected customer/supplier not found.")

            if (!allowDuplicateOverride) {
                val duplicate = transactionDao.findPotentialDuplicate(
                    partyId = transaction.partyId,
                    type = transaction.type,
                    amountPaise = transaction.amountPaise,
                    timestamp = transaction.timestamp,
                    windowMillis = 30_000L
                )
                if (duplicate != null) {
                    return@withTransaction SaveTransactionResult.DuplicateDetected(
                        existingId = duplicate.id,
                        message = "An identical ${if (transaction.type == TransactionType.YOU_GAVE.name) "You Gave" else "You Got"} entry of ${MoneyUtils.formatRupees(transaction.amountPaise)} for ${party.name} was just saved. Save anyway?"
                    )
                }
            }

            val now = System.currentTimeMillis()
            val normalizedMethod = PaymentMethod.fromString(transaction.paymentMethod).name
            val clean = transaction.copy(
                id = 0L,
                description = transaction.description.trim(),
                note = transaction.note.trim(),
                paymentMethod = normalizedMethod,
                referenceNumber = transaction.referenceNumber.trim(),
                category = transaction.category.trim(),
                createdAt = now,
                updatedAt = now,
                isDeleted = false,
                deletedAt = null
            )
            val id = transactionDao.insertTransaction(clean)
            auditLogDao.insertLog(
                AuditLogEntity(
                    entityType = "TRANSACTION",
                    entityId = id,
                    action = "CREATE",
                    summary = "${if (clean.type == TransactionType.YOU_GAVE.name) "You Gave" else "You Got"} ${MoneyUtils.formatRupees(clean.amountPaise)} (${clean.paymentMethod}) — ${party.name}",
                    newSnapshotJson = transactionToJson(clean.copy(id = id))
                )
            )
            SaveTransactionResult.Success(id)
        }
    }

    suspend fun updateTransaction(updated: TransactionEntity): SaveTransactionResult {
        ValidationUtils.validatePositiveAmountPaise(updated.amountPaise)?.let {
            return SaveTransactionResult.ValidationError(it)
        }
        if (updated.type != TransactionType.YOU_GAVE.name && updated.type != TransactionType.YOU_GOT.name) {
            return SaveTransactionResult.ValidationError("Invalid transaction direction.")
        }
        ValidationUtils.validateTimestamp(updated.timestamp)?.let {
            return SaveTransactionResult.ValidationError(it)
        }
        updated.dueDate?.let { due ->
            ValidationUtils.validateTimestamp(due)?.let {
                return SaveTransactionResult.ValidationError("Invalid due date: $it")
            }
        }
        return db.withTransaction {
            val existing = transactionDao.getById(updated.id)
                ?: return@withTransaction SaveTransactionResult.ValidationError("Transaction no longer exists.")
            if (existing.isDeleted) {
                return@withTransaction SaveTransactionResult.ValidationError("Cannot edit a deleted transaction. Restore it first.")
            }
            val party = partyDao.getPartyById(updated.partyId)
                ?: return@withTransaction SaveTransactionResult.ValidationError("Selected customer/supplier not found.")

            if (existing.linkedInvoiceId != null || existing.category == "Invoice Payment") {
                return@withTransaction SaveTransactionResult.ValidationError("Edit invoice entries from Billing, not the ledger.")
            }
            if (party.businessId != partyDao.getPartyById(existing.partyId)?.businessId) {
                return@withTransaction SaveTransactionResult.ValidationError("Cannot move a transaction to another book.")
            }
            val normalizedMethod = PaymentMethod.fromString(updated.paymentMethod).name
            val diffs = mutableListOf<String>()
            if (existing.partyId != updated.partyId) {
                diffs.add("Reassigned to ${party.name}")
            }
            if (existing.amountPaise != updated.amountPaise) {
                diffs.add("Amount ${MoneyUtils.formatRupees(existing.amountPaise)} -> ${MoneyUtils.formatRupees(updated.amountPaise)}")
            }
            if (existing.type != updated.type) diffs.add("Type ${existing.type} -> ${updated.type}")
            if (existing.timestamp != updated.timestamp) {
                diffs.add("Date ${DateUtils.formatShortDate(existing.timestamp)} -> ${DateUtils.formatShortDate(updated.timestamp)}")
            }
            if (existing.paymentMethod != normalizedMethod) diffs.add("Method ${existing.paymentMethod} -> $normalizedMethod")
            if (existing.note != updated.note.trim()) diffs.add("Note updated")
            if (existing.description != updated.description.trim()) diffs.add("Description updated")
            if (existing.referenceNumber != updated.referenceNumber.trim()) diffs.add("Reference updated")
            if (existing.dueDate != updated.dueDate) diffs.add("Due date updated")

            val saved = updated.copy(
                description = updated.description.trim(),
                note = updated.note.trim(),
                paymentMethod = normalizedMethod,
                referenceNumber = updated.referenceNumber.trim(),
                category = updated.category.trim(),
                isDeleted = false,
                deletedAt = null,
                createdAt = existing.createdAt,
                updatedAt = System.currentTimeMillis()
            )
            transactionDao.updateTransaction(saved)

            auditLogDao.insertLog(
                AuditLogEntity(
                    entityType = "TRANSACTION",
                    entityId = saved.id,
                    action = "UPDATE",
                    summary = "${party.name}: ${diffs.joinToString("; ").ifBlank { "Updated" }}",
                    previousSnapshotJson = transactionToJson(existing),
                    newSnapshotJson = transactionToJson(saved)
                )
            )
            SaveTransactionResult.Success(saved.id)
        }
    }

    suspend fun softDeleteTransaction(transactionId: Long): TransactionEntity? = db.withTransaction {
        val existing = transactionDao.getById(transactionId) ?: return@withTransaction null
        if (existing.isDeleted) return@withTransaction existing
        require(existing.linkedInvoiceId == null && existing.category != "Invoice Payment") { "Manage invoice entries from Billing, not the ledger." }
        val party = partyDao.getPartyById(existing.partyId)
        transactionDao.softDelete(transactionId)
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "TRANSACTION",
                entityId = transactionId,
                action = "DELETE",
                summary = "Deleted ${if (existing.type == TransactionType.YOU_GAVE.name) "You Gave" else "You Got"} ${MoneyUtils.formatRupees(existing.amountPaise)} (${party?.name ?: ""})",
                previousSnapshotJson = transactionToJson(existing)
            )
        )
        existing
    }

    suspend fun undoDeleteTransaction(transactionId: Long) = db.withTransaction {
        val existing = transactionDao.getById(transactionId) ?: return@withTransaction
        if (!existing.isDeleted) return@withTransaction
        require(existing.linkedInvoiceId == null && existing.category != "Invoice Payment") { "Invoice-linked entries cannot be restored separately." }
        val party = partyDao.getPartyById(existing.partyId)
        transactionDao.restoreSoftDeleted(transactionId)
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "TRANSACTION",
                entityId = transactionId,
                action = "RESTORE",
                summary = "Restored deleted entry ${MoneyUtils.formatRupees(existing.amountPaise)} (${party?.name ?: ""})",
                newSnapshotJson = transactionToJson(existing.copy(isDeleted = false))
            )
        )
    }

    suspend fun getTransactionById(id: Long): TransactionEntity? = transactionDao.getById(id)

    suspend fun recordCommunication(log: CommunicationLogEntity): Long = commLogDao.insertLog(log)

    suspend fun generateNextInvoiceNumber(
        prefixBase: String = "INV",
        resetByFinancialYear: Boolean = false,
        isCreditNote: Boolean = false
    ): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0 = Jan, 3 = Apr
        val periodTag = if (resetByFinancialYear) {
            val fyStart = if (month >= Calendar.APRIL) year else year - 1
            val fyEndShort = (fyStart + 1) % 100
            "$fyStart-${fyEndShort.toString().padStart(2, '0')}"
        } else {
            year.toString()
        }
        val cleanBase = if (isCreditNote) "CN" else prefixBase.trim().uppercase().ifBlank { "INV" }
        val prefix = "$cleanBase-$periodTag-"
        val existingNumbers = invoiceDao.getInvoiceNumbersMatching("$prefix%")
        val maxSeq = existingNumbers.mapNotNull { num ->
            num.removePrefix(prefix).toIntOrNull()
        }.maxOrNull() ?: 0
        var nextSeq = maxSeq + 1
        var candidate = "$prefix${nextSeq.toString().padStart(4, '0')}"
        while (invoiceDao.countByInvoiceNumber(candidate) > 0) {
            nextSeq++
            candidate = "$prefix${nextSeq.toString().padStart(4, '0')}"
        }
        return candidate
    }

    suspend fun getInvoiceWithItems(invoiceId: Long): InvoiceWithItems? {
        val inv = invoiceDao.getInvoiceById(invoiceId) ?: return null
        return InvoiceWithItems(inv, invoiceDao.getItemsForInvoice(invoiceId))
    }

    suspend fun saveInvoice(
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        linkUnpaidToLedger: Boolean,
        deductInventoryOnNewInvoice: Boolean = true
    ): Long = db.withTransaction {
        require(items.isNotEmpty()) { "Invoice must contain at least one item." }
        for ((index, item) in items.withIndex()) {
            require(item.description.isNotBlank()) { "Line item #${index + 1} needs a description." }
            require(item.quantityMilliUnits in 1L..1_000_000_000_000L) { "Line item '${item.description}' quantity must be greater than 0." }
            require(item.unitPricePaise >= 0L && item.unitPricePaise <= ValidationUtils.MAX_AMOUNT_PAISE) {
                "Line item '${item.description}' has an invalid unit price."
            }
            require(item.taxRateBps in 0..10_000) { "Line item '${item.description}' has an invalid tax percentage." }
        }
        ValidationUtils.validateOptionalGstin(invoice.customerGstin)?.let {
            throw IllegalArgumentException(it)
        }
        invoice.partyId?.let { pid ->
            require(partyDao.getPartyById(pid)?.businessId == invoice.businessId) { "Selected customer account not found in this book." }
        }

        require(!invoice.isCreditNote) { "Credit notes cannot be edited as ordinary invoices." }
        val existingInvoice = if (invoice.id != 0L) invoiceDao.getInvoiceById(invoice.id)
            ?: throw IllegalArgumentException("Invoice no longer exists.") else null
        if (existingInvoice != null) {
            require(existingInvoice.businessId == invoice.businessId) { "Cannot move an invoice to another book." }
            require(!existingInvoice.isCreditNote && invoiceDao.countCreditNotes(existingInvoice.invoiceNumber, existingInvoice.businessId) == 0) {
                "An invoice with a credit note cannot be changed."
            }
            require(transactionDao.countInvoicePayments(existingInvoice.id, existingInvoice.invoiceNumber, existingInvoice.partyId) == 0 &&
                auditLogDao.countRecordedInvoicePayments(existingInvoice.id) == 0) {
                "This invoice has recorded payments. Issue a credit note instead of rewriting payment history."
            }
        }
        // Deleting a catalog product leaves its historical invoice line intact, but removes
        // its stock movements. Keep the line as a manual item when editing that invoice;
        // never accept a new missing product or a product owned by another book.
        val historicalProductIds = existingInvoice?.let { saved ->
            invoiceDao.getItemsForInvoice(saved.id).mapNotNull { it.productId }.toSet()
        }.orEmpty()
        val validatedItems = items.map { item ->
            val productId = item.productId
            if (productId == null) item else {
                val product = inventoryDao.getProductById(productId)
                if (product == null && productId in historicalProductIds) {
                    item.copy(productId = null)
                } else {
                    require(product?.businessId == invoice.businessId) { "Selected product not found in this book." }
                    item
                }
            }
        }
        val resolvedInvoiceNumber = invoice.invoiceNumber.trim().ifBlank { generateNextInvoiceNumber() }
        require(invoiceDao.countByInvoiceNumber(resolvedInvoiceNumber, excludeId = invoice.id) == 0) {
            "Invoice number '$resolvedInvoiceNumber' already exists."
        }

        var subtotal = 0L
        var totalTax = 0L
        val computedItems = validatedItems.map { item ->
            val base = try { MoneyUtils.calculateLineBasePaise(item.quantityMilliUnits, item.unitPricePaise) } catch (_: ArithmeticException) {
                throw IllegalArgumentException("Invoice line total exceeds supported limit.")
            }
            require(base in 0L..ValidationUtils.MAX_AMOUNT_PAISE) { "Invoice line total exceeds supported limit." }
            val tax = if (invoice.isGst) MoneyUtils.calculateTaxPaise(base, item.taxRateBps) else 0L
            require(base in 0L..ValidationUtils.MAX_AMOUNT_PAISE && tax in 0L..ValidationUtils.MAX_AMOUNT_PAISE) {
                "Invoice line total exceeds supported limit."
            }
            subtotal += base
            totalTax += tax
            require(subtotal + totalTax <= ValidationUtils.MAX_AMOUNT_PAISE) { "Invoice total exceeds supported limit." }
            item.copy(description = item.description.trim(), lineTotalPaise = base + tax)
        }
        val safeDiscount = invoice.discountPaise.coerceIn(0L, subtotal + totalTax)
        val grandTotal = (subtotal + totalTax - safeDiscount).coerceAtLeast(0L)
        val paidClamped = invoice.paidAmountPaise.coerceIn(0L, grandTotal)
        val unpaidPaise = grandTotal - paidClamped
        val status = when {
            paidClamped >= grandTotal -> InvoiceStatus.PAID.name
            paidClamped > 0L -> InvoiceStatus.PARTIAL.name
            else -> InvoiceStatus.UNPAID.name
        }

        val now = System.currentTimeMillis()
        val isNew = invoice.id == 0L

        val baseToSave = invoice.copy(
            invoiceNumber = resolvedInvoiceNumber,
            partyName = invoice.partyName.trim().ifBlank { "Walk-in Customer" },
            customerGstin = invoice.customerGstin.trim().uppercase(),
            notes = invoice.notes.trim(),
            subtotalPaise = subtotal,
            discountPaise = safeDiscount,
            taxPaise = totalTax,
            grandTotalPaise = grandTotal,
            paidAmountPaise = paidClamped,
            status = status,
            updatedAt = now,
            createdAt = existingInvoice?.createdAt ?: now
        )

        val invoiceId = if (isNew) {
            invoiceDao.insertInvoice(baseToSave)
        } else {
            invoiceDao.updateInvoice(baseToSave)
            invoiceDao.deleteItemsForInvoice(invoice.id)
            invoice.id
        }

        invoiceDao.insertItems(computedItems.map { it.copy(id = 0L, invoiceId = invoiceId) })

        val partyId = baseToSave.partyId
        val existingLinkedTxn = existingInvoice?.linkedTransactionId?.let { transactionDao.getById(it) }
            ?: transactionDao.getByLinkedInvoiceId(invoiceId)

        var finalLinkedTxnId = existingLinkedTxn?.id

        if (linkUnpaidToLedger && partyId != null && baseToSave.invoiceType == InvoiceType.CREDIT_BILL.name && unpaidPaise > 0L) {
            if (existingLinkedTxn != null) {
                val updatedTxn = existingLinkedTxn.copy(
                    partyId = partyId,
                    type = TransactionType.YOU_GAVE.name,
                    amountPaise = unpaidPaise,
                    timestamp = baseToSave.issueDate,
                    description = "Credit Invoice ${baseToSave.invoiceNumber}",
                    note = baseToSave.notes.ifBlank { "Auto-linked from Invoice ${baseToSave.invoiceNumber}" },
                    referenceNumber = baseToSave.invoiceNumber,
                    dueDate = baseToSave.dueDate,
                    linkedInvoiceId = invoiceId,
                    isDeleted = false,
                    deletedAt = null,
                    updatedAt = now
                )
                transactionDao.updateTransaction(updatedTxn)
                finalLinkedTxnId = updatedTxn.id
            } else {
                finalLinkedTxnId = transactionDao.insertTransaction(
                    TransactionEntity(
                        partyId = partyId,
                        type = TransactionType.YOU_GAVE.name,
                        amountPaise = unpaidPaise,
                        timestamp = baseToSave.issueDate,
                        description = "Credit Invoice ${baseToSave.invoiceNumber}",
                        note = baseToSave.notes.ifBlank { "Auto-linked from Invoice ${baseToSave.invoiceNumber}" },
                        paymentMethod = PaymentMethod.OTHER.name,
                        referenceNumber = baseToSave.invoiceNumber,
                        dueDate = baseToSave.dueDate,
                        category = "Invoice",
                        linkedInvoiceId = invoiceId,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        } else if (existingLinkedTxn != null) {
            transactionDao.softDelete(existingLinkedTxn.id, now)
            finalLinkedTxnId = null
        }

        if (finalLinkedTxnId != baseToSave.linkedTransactionId) {
            invoiceDao.updateInvoice(baseToSave.copy(id = invoiceId, linkedTransactionId = finalLinkedTxnId))
        }

        if (deductInventoryOnNewInvoice) {
            reconcileInvoiceStock(invoiceId, baseToSave, computedItems, now)
        }

        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "INVOICE",
                entityId = invoiceId,
                action = if (isNew) "CREATE" else "UPDATE",
                summary = "${if (isNew) "Created" else "Updated"} ${baseToSave.invoiceNumber} (${baseToSave.partyName}) — ${MoneyUtils.formatRupees(grandTotal)} [$status]"
            )
        )
        invoiceId
    }

    // Reconcile against actual posted movements, not against the old invoice quantity.
    private suspend fun reconcileInvoiceStock(
        invoiceId: Long,
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        now: Long
    ) {
        val prior = inventoryDao.getMovementsForInvoice(invoiceId).groupBy { it.productId }
        val desired = items.filter { it.productId != null }.groupBy { it.productId!! }
        for (productId in prior.keys + desired.keys) {
            val product = inventoryDao.getProductById(productId)
                ?: throw IllegalArgumentException("Linked product no longer exists.")
            require(product.businessId == invoice.businessId) { "Product is in a different book." }
            val posted = prior[productId].orEmpty().fold(0L) { sum, movement -> Math.addExact(sum, movement.deltaMilliUnits) }
            val target = -desired[productId].orEmpty().fold(0L) { sum, item -> Math.addExact(sum, item.quantityMilliUnits) }
            val delta = Math.subtractExact(target, posted)
            if (delta == 0L) continue
            val newQty = Math.addExact(product.availableQtyMilliUnits, delta)
            require(newQty >= 0L) { "Not enough stock for ${product.name}." }
            inventoryDao.updateProduct(product.copy(availableQtyMilliUnits = newQty, updatedAt = now))
            inventoryDao.insertMovement(
                StockMovementEntity(
                    productId = productId,
                    movementType = if (delta < 0L) StockMovementType.SALE.name else StockMovementType.ADJUSTMENT_IN.name,
                    deltaMilliUnits = delta,
                    unitPricePaise = desired[productId]?.firstOrNull()?.unitPricePaise ?: product.sellingPricePaise,
                    note = "Invoice ${invoice.invoiceNumber} stock reconciliation",
                    linkedInvoiceId = invoiceId,
                    timestamp = now
                )
            )
        }
    }

    suspend fun deleteInvoice(invoiceId: Long) = db.withTransaction {
        val inv = invoiceDao.getInvoiceById(invoiceId) ?: return@withTransaction
        require(!inv.isCreditNote && invoiceDao.countCreditNotes(inv.invoiceNumber, inv.businessId) == 0) {
            "Invoices with credit notes and credit notes cannot be deleted separately."
        }
        require(transactionDao.countInvoicePayments(inv.id, inv.invoiceNumber, inv.partyId) == 0 &&
            auditLogDao.countRecordedInvoicePayments(inv.id) == 0) {
            "Invoice has recorded payments. Issue a credit note instead."
        }
        reconcileInvoiceStock(invoiceId, inv, emptyList(), System.currentTimeMillis())
        inv.linkedTransactionId?.let { transactionDao.softDelete(it) }
        invoiceDao.deleteInvoiceById(invoiceId)
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "INVOICE",
                entityId = invoiceId,
                action = "DELETE",
                summary = "Deleted invoice ${inv.invoiceNumber}"
            )
        )
    }

    suspend fun recordInvoicePayment(
        invoiceId: Long,
        amountPaise: Long,
        paymentMethod: PaymentMethod = PaymentMethod.CASH,
        note: String = ""
    ): InvoiceEntity = db.withTransaction {
        val existing = invoiceDao.getInvoiceById(invoiceId)
            ?: throw IllegalArgumentException("Invoice not found.")
        require(!existing.isCreditNote && invoiceDao.countCreditNotes(existing.invoiceNumber, existing.businessId) == 0) {
            "Payments cannot be recorded against a credit note or returned invoice."
        }
        val due = (existing.grandTotalPaise - existing.paidAmountPaise).coerceAtLeast(0L)
        require(due > 0L) { "Invoice is already paid in full." }
        require(amountPaise in 1L..due) { "Payment must be between ₹0.01 and ${MoneyUtils.formatRupees(due)}." }

        val now = System.currentTimeMillis()
        val newPaid = existing.paidAmountPaise + amountPaise
        val newStatus = if (newPaid >= existing.grandTotalPaise) InvoiceStatus.PAID.name else InvoiceStatus.PARTIAL.name
        val updated = existing.copy(paidAmountPaise = newPaid, status = newStatus, updatedAt = now)
        invoiceDao.updateInvoice(updated)

        // A receipt reduces a receivable only when this invoice was linked to the ledger.
        existing.linkedTransactionId?.let { transactionDao.getById(it) }
            ?.takeIf { !it.isDeleted && it.partyId == existing.partyId }?.let { charge ->
            val pid = charge.partyId
            transactionDao.insertTransaction(
                TransactionEntity(
                    partyId = pid,
                    type = TransactionType.YOU_GOT.name,
                    amountPaise = amountPaise,
                    timestamp = now,
                    description = "Payment for ${existing.invoiceNumber}",
                    note = note.trim().ifBlank { "Invoice payment ($newStatus)" },
                    paymentMethod = paymentMethod.name,
                    referenceNumber = existing.invoiceNumber,
                    category = "Invoice Payment",
                    linkedInvoiceId = invoiceId,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }

        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "INVOICE",
                entityId = invoiceId,
                action = "UPDATE",
                summary = "Recorded ${MoneyUtils.formatRupees(amountPaise)} payment on ${existing.invoiceNumber} [$newStatus]"
            )
        )
        updated
    }

    suspend fun createCreditNoteFromInvoice(
        sourceInvoiceId: Long,
        reasonNote: String = ""
    ): Long = db.withTransaction {
        val source = invoiceDao.getInvoiceById(sourceInvoiceId)
            ?: throw IllegalArgumentException("Source invoice not found.")
        require(!source.isCreditNote) { "Cannot issue a credit note for another credit note." }
        require(invoiceDao.countCreditNotes(source.invoiceNumber, source.businessId) == 0) {
            "A full credit note already exists for this invoice."
        }
        val sourceItems = invoiceDao.getItemsForInvoice(sourceInvoiceId)
        val now = System.currentTimeMillis()
        val cnNumber = generateNextInvoiceNumber(prefixBase = "CN", resetByFinancialYear = false, isCreditNote = true)

        val creditNoteId = invoiceDao.insertInvoice(
            source.copy(
                id = 0L,
                invoiceNumber = cnNumber,
                invoiceType = InvoiceType.CREDIT_BILL.name,
                paidAmountPaise = source.grandTotalPaise,
                status = InvoiceStatus.PAID.name,
                notes = reasonNote.trim().ifBlank { "Sales return against ${source.invoiceNumber}" },
                issueDate = now,
                dueDate = null,
                linkedTransactionId = null,
                isCreditNote = true,
                referenceInvoiceNumber = source.invoiceNumber,
                createdAt = now,
                updatedAt = now
            )
        )

        if (sourceItems.isNotEmpty()) {
            invoiceDao.insertItems(sourceItems.map { it.copy(id = 0L, invoiceId = creditNoteId) })
            val sold = inventoryDao.getMovementsForInvoice(sourceInvoiceId).groupBy { it.productId }
            for ((prodId, movements) in sold) {
                val quantity = -movements.sumOf { it.deltaMilliUnits }
                if (quantity <= 0L) continue
                val product = inventoryDao.getProductById(prodId)
                    ?: throw IllegalArgumentException("Linked product no longer exists.")
                require(product.businessId == source.businessId) { "Product is in another book." }
                inventoryDao.updateProduct(product.copy(
                    availableQtyMilliUnits = Math.addExact(product.availableQtyMilliUnits, quantity),
                    updatedAt = now
                ))
                inventoryDao.insertMovement(StockMovementEntity(
                    productId = prodId,
                    movementType = StockMovementType.ADJUSTMENT_IN.name,
                    deltaMilliUnits = quantity,
                    unitPricePaise = product.sellingPricePaise,
                    note = "Return via $cnNumber (Ref: ${source.invoiceNumber})",
                    linkedInvoiceId = creditNoteId,
                    timestamp = now
                ))
            }
        }

        source.linkedTransactionId?.let { transactionDao.getById(it) }
            ?.takeIf { !it.isDeleted && it.partyId == source.partyId }?.let { charge ->
            val pid = charge.partyId
            val txnId = transactionDao.insertTransaction(
                TransactionEntity(
                    partyId = pid,
                    type = TransactionType.YOU_GOT.name,
                    amountPaise = source.grandTotalPaise,
                    timestamp = now,
                    description = "Credit Note $cnNumber",
                    note = reasonNote.trim().ifBlank { "Sales return against ${source.invoiceNumber}" },
                    paymentMethod = PaymentMethod.OTHER.name,
                    referenceNumber = cnNumber,
                    category = "Credit Note",
                    linkedInvoiceId = creditNoteId,
                    createdAt = now,
                    updatedAt = now
                )
            )
            invoiceDao.updateInvoice(
                invoiceDao.getInvoiceById(creditNoteId)!!.copy(linkedTransactionId = txnId)
            )
        }

        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "INVOICE",
                entityId = creditNoteId,
                action = "CREATE",
                summary = "Issued Credit Note $cnNumber against ${source.invoiceNumber} (${MoneyUtils.formatRupees(source.grandTotalPaise)})"
            )
        )
        creditNoteId
    }

    suspend fun saveProduct(product: ProductEntity): Long = db.withTransaction {
        val trimmedName = product.name.trim()
        require(trimmedName.isNotBlank()) { "Product name cannot be empty." }
        require(product.purchasePricePaise in 0L..ValidationUtils.MAX_AMOUNT_PAISE) { "Invalid purchase price." }
        require(product.sellingPricePaise in 0L..ValidationUtils.MAX_AMOUNT_PAISE) { "Invalid selling price." }
        require(product.availableQtyMilliUnits >= 0L) { "Stock quantity cannot be negative." }
        require(product.lowStockThresholdMilliUnits >= 0L) { "Low stock threshold cannot be negative." }
        val now = System.currentTimeMillis()
        val clean = product.copy(
            name = trimmedName,
            sku = product.sku.trim(),
            unit = product.unit.trim().ifBlank { "pcs" }
        )
        if (clean.id == 0L) {
            val id = inventoryDao.insertProduct(clean.copy(createdAt = now, updatedAt = now))
            if (clean.availableQtyMilliUnits > 0L) {
                inventoryDao.insertMovement(
                    StockMovementEntity(
                        productId = id,
                        movementType = StockMovementType.ADJUSTMENT_IN.name,
                        deltaMilliUnits = clean.availableQtyMilliUnits,
                        unitPricePaise = clean.purchasePricePaise,
                        note = "Opening stock",
                        timestamp = now
                    )
                )
            }
            id
        } else {
            val existing = inventoryDao.getProductById(clean.id)
                ?: throw IllegalArgumentException("Product no longer exists.")
            require(existing.businessId == clean.businessId) { "Cannot move a product to another book." }
            val delta = Math.subtractExact(clean.availableQtyMilliUnits, existing.availableQtyMilliUnits)
            inventoryDao.updateProduct(clean.copy(createdAt = existing.createdAt, updatedAt = now))
            if (delta != 0L) inventoryDao.insertMovement(StockMovementEntity(
                productId = clean.id,
                movementType = if (delta > 0) StockMovementType.ADJUSTMENT_IN.name else StockMovementType.ADJUSTMENT_OUT.name,
                deltaMilliUnits = delta,
                unitPricePaise = clean.purchasePricePaise,
                note = "Stock quantity corrected in product editor",
                timestamp = now
            ))
            clean.id
        }
    }

    suspend fun adjustStock(
        productId: Long,
        movementType: StockMovementType,
        quantityMilliUnits: Long,
        unitPricePaise: Long,
        note: String
    ) = db.withTransaction {
        require(quantityMilliUnits > 0L) { "Quantity must be greater than zero." }
        require(unitPricePaise in 0L..ValidationUtils.MAX_AMOUNT_PAISE) { "Unit price cannot be negative." }
        val product = inventoryDao.getProductById(productId)
            ?: throw IllegalArgumentException("Product not found.")
        val signedDelta = when (movementType) {
            StockMovementType.PURCHASE, StockMovementType.ADJUSTMENT_IN -> quantityMilliUnits
            StockMovementType.SALE, StockMovementType.ADJUSTMENT_OUT -> -quantityMilliUnits
        }
        val newQty = Math.addExact(product.availableQtyMilliUnits, signedDelta)
        require(newQty >= 0L) { "Not enough stock for ${product.name}." }
        val now = System.currentTimeMillis()
        inventoryDao.updateProduct(product.copy(availableQtyMilliUnits = newQty, updatedAt = now))
        inventoryDao.insertMovement(
            StockMovementEntity(
                productId = productId,
                movementType = movementType.name,
                deltaMilliUnits = signedDelta,
                unitPricePaise = unitPricePaise,
                note = note.trim(),
                timestamp = now
            )
        )
    }

    suspend fun deleteProduct(productId: Long) = db.withTransaction {
        inventoryDao.deleteProductById(productId)
    }

    suspend fun saveCashbookEntry(entry: CashbookEntryEntity): Long = db.withTransaction {
        ValidationUtils.validatePositiveAmountPaise(entry.amountPaise)?.let {
            throw IllegalArgumentException(it)
        }
        require(entry.type == CashbookType.CASH_IN.name || entry.type == CashbookType.CASH_OUT.name) {
            "Invalid cashbook entry type."
        }
        ValidationUtils.validateTimestamp(entry.timestamp)?.let {
            throw IllegalArgumentException(it)
        }
        val now = System.currentTimeMillis()
        val clean = entry.copy(
            category = entry.category.trim().ifBlank { if (entry.type == CashbookType.CASH_IN.name) "Cash Sale" else "Shop Expense" },
            paymentMethod = PaymentMethod.fromString(entry.paymentMethod).name,
            description = entry.description.trim()
        )
        if (clean.id == 0L) {
            val id = cashbookDao.insertEntry(clean.copy(createdAt = now, updatedAt = now, isDeleted = false))
            auditLogDao.insertLog(
                AuditLogEntity(
                    entityType = "CASHBOOK",
                    entityId = id,
                    action = "CREATE",
                    summary = "${if (clean.type == CashbookType.CASH_IN.name) "Cash In" else "Cash Out"} ${MoneyUtils.formatRupees(clean.amountPaise)} (${clean.category})"
                )
            )
            id
        } else {
            val existing = cashbookDao.getById(clean.id)
                ?: throw IllegalArgumentException("Cashbook entry no longer exists.")
            require(existing.businessId == clean.businessId) { "Cannot move a cashbook entry to another book." }
            cashbookDao.updateEntry(clean.copy(createdAt = existing.createdAt, updatedAt = now, isDeleted = false))
            auditLogDao.insertLog(
                AuditLogEntity(
                    entityType = "CASHBOOK",
                    entityId = clean.id,
                    action = "UPDATE",
                    summary = "Updated Cashbook ${MoneyUtils.formatRupees(clean.amountPaise)} (${clean.category})"
                )
            )
            clean.id
        }
    }

    suspend fun softDeleteCashbookEntry(entryId: Long): CashbookEntryEntity? = db.withTransaction {
        val existing = cashbookDao.getById(entryId) ?: return@withTransaction null
        if (existing.isDeleted) return@withTransaction existing
        cashbookDao.softDeleteEntry(entryId)
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "CASHBOOK",
                entityId = entryId,
                action = "DELETE",
                summary = "Deleted Cashbook ${MoneyUtils.formatRupees(existing.amountPaise)} (${existing.category})"
            )
        )
        existing
    }

    suspend fun restoreCashbookEntry(entryId: Long) = db.withTransaction {
        val existing = cashbookDao.getById(entryId) ?: return@withTransaction
        if (!existing.isDeleted) return@withTransaction
        cashbookDao.restoreEntry(entryId)
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "CASHBOOK",
                entityId = entryId,
                action = "RESTORE",
                summary = "Restored Cashbook ${MoneyUtils.formatRupees(existing.amountPaise)}"
            )
        )
    }

    // -------------------------------------------------------------------------
    // RECYCLE BIN (SOFT-DELETED ENTRIES)
    // -------------------------------------------------------------------------

    fun observeDeletedTransactions(businessId: Long = 1L): Flow<List<TransactionWithParty>> =
        transactionDao.observeDeletedTransactions(businessId = businessId)

    fun observeDeletedCashbookEntries(businessId: Long = 1L): Flow<List<CashbookEntryEntity>> =
        cashbookDao.observeDeletedEntries(businessId = businessId)

    suspend fun permanentlyDeleteTransaction(transactionId: Long) = db.withTransaction {
        val existing = transactionDao.getById(transactionId) ?: return@withTransaction
        require(existing.isDeleted) { "Move the entry to the Recycle Bin first." }
        transactionDao.permanentlyDeleteById(transactionId)
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "TRANSACTION",
                entityId = transactionId,
                action = "PURGE",
                summary = "Permanently deleted ${MoneyUtils.formatRupees(existing.amountPaise)}"
            )
        )
    }

    suspend fun permanentlyDeleteCashbookEntry(entryId: Long) = db.withTransaction {
        val existing = cashbookDao.getById(entryId) ?: return@withTransaction
        require(existing.isDeleted) { "Move the entry to the Recycle Bin first." }
        cashbookDao.permanentlyDeleteEntry(entryId)
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "CASHBOOK",
                entityId = entryId,
                action = "PURGE",
                summary = "Permanently deleted Cashbook ${MoneyUtils.formatRupees(existing.amountPaise)}"
            )
        )
    }

    suspend fun emptyTrash(businessId: Long = 1L) = db.withTransaction {
        transactionDao.purgeAllDeletedTransactions(businessId)
        cashbookDao.purgeAllDeletedEntries(businessId)
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "SYSTEM",
                entityId = 0L,
                action = "PURGE",
                summary = "Emptied Recycle Bin"
            )
        )
    }

    // -------------------------------------------------------------------------
    // MULTI-BUSINESS / SEPARATE BOOKS
    // -------------------------------------------------------------------------

    fun observeBusinesses(): Flow<List<BusinessEntity>> = businessDao.observeAllBusinesses()

    suspend fun getBusinessesOnce(): List<BusinessEntity> = businessDao.getAllBusinessesOnce()

    suspend fun saveBusiness(business: BusinessEntity): Long = db.withTransaction {
        val name = business.name.trim()
        require(name.isNotBlank()) { "Business / book name is required." }
        ValidationUtils.validateOptionalGstin(business.gstin)?.let { throw IllegalArgumentException(it) }
        val now = System.currentTimeMillis()
        val clean = business.copy(
            name = name,
            ownerName = business.ownerName.trim(),
            phone = business.phone.trim(),
            address = business.address.trim(),
            gstin = business.gstin.trim().uppercase(),
            upiId = business.upiId.trim(),
            updatedAt = now
        )
        if (clean.id == 0L) {
            businessDao.insertBusiness(clean.copy(createdAt = now, isDefault = false))
        } else {
            val existing = businessDao.getBusinessById(clean.id)
            businessDao.updateBusiness(clean.copy(createdAt = existing?.createdAt ?: now, isDefault = existing?.isDefault ?: false))
            clean.id
        }
    }

    suspend fun deleteBusiness(businessId: Long) = db.withTransaction {
        val existing = businessDao.getBusinessById(businessId) ?: return@withTransaction
        require(!existing.isDefault) { "The default business book cannot be deleted." }
        require(businessDao.countBookRecords(businessId) == 0) { "This book contains records. Export a backup and remove its records before deleting the book." }
        businessDao.deleteNonDefaultBusiness(businessId)
    }

    // -------------------------------------------------------------------------
    // PARTY CREDIT LIMITS
    // -------------------------------------------------------------------------

    suspend fun updatePartyCreditLimit(partyId: Long, creditLimitPaise: Long) = db.withTransaction {
        val safeLimit = creditLimitPaise.coerceAtLeast(0L)
        partyDao.updateCreditLimit(partyId, safeLimit)
    }

    suspend fun updatePartyReminderSnooze(partyId: Long, snoozedUntilMillis: Long?) = db.withTransaction {
        partyDao.updateReminderSnooze(partyId, snoozedUntilMillis)
    }

    suspend fun updatePartyPromisedPayDate(partyId: Long, promisedDateMillis: Long?) = db.withTransaction {
        partyDao.updatePromisedPayDate(partyId, promisedDateMillis)
    }

    // -------------------------------------------------------------------------
    // RECURRING ENTRIES
    // -------------------------------------------------------------------------

    fun observeRecurringEntries(businessId: Long = 1L): Flow<List<RecurringEntryEntity>> =
        recurringDao.observeAll(businessId = businessId)

    suspend fun saveRecurringEntry(entry: RecurringEntryEntity): Long = db.withTransaction {
        val title = entry.title.trim()
        require(title.isNotBlank()) { "Title is required." }
        require(entry.amountPaise > 0L && entry.amountPaise <= ValidationUtils.MAX_AMOUNT_PAISE) {
            "Amount must be greater than ₹0."
        }
        if (entry.entryKind == RecurringEntryKind.LEDGER.name) {
            require(entry.partyId != null && partyDao.getPartyById(entry.partyId)?.businessId == entry.businessId) {
                "Select a valid customer or supplier for a Ledger recurring entry."
            }
        }
        val now = System.currentTimeMillis()
        val clean = entry.copy(
            title = title,
            category = entry.category.trim().ifBlank { "General" },
            description = entry.description.trim(),
            paymentMethod = PaymentMethod.fromString(entry.paymentMethod).name,
            updatedAt = now
        )
        if (clean.id == 0L) {
            recurringDao.insert(clean.copy(createdAt = now))
        } else {
            val existing = recurringDao.getById(clean.id)
            recurringDao.update(clean.copy(createdAt = existing?.createdAt ?: now))
            clean.id
        }
    }

    suspend fun toggleRecurringEntryActive(id: Long, active: Boolean) = db.withTransaction {
        val existing = recurringDao.getById(id) ?: return@withTransaction
        recurringDao.update(existing.copy(isActive = active, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteRecurringEntry(id: Long) = db.withTransaction {
        recurringDao.deleteById(id)
    }

    suspend fun logRecurringEntryNow(id: Long): Boolean = db.withTransaction {
        val item = recurringDao.getById(id) ?: return@withTransaction false
        val now = System.currentTimeMillis()
        if (item.entryKind == RecurringEntryKind.LEDGER.name) {
            val partyId = item.partyId ?: throw IllegalArgumentException("Recurring ledger account is missing.")
            require(partyDao.getPartyById(partyId)?.businessId == item.businessId) { "Recurring ledger account no longer exists in this book." }
            val txnType = if (item.type == TransactionType.YOU_GOT.name) TransactionType.YOU_GOT.name else TransactionType.YOU_GAVE.name
            transactionDao.insertTransaction(
                TransactionEntity(
                    partyId = partyId,
                    type = txnType,
                    amountPaise = item.amountPaise,
                    timestamp = now,
                    description = item.title,
                    note = item.description.ifBlank { "Logged from Recurring (${item.frequency.lowercase()})" },
                    paymentMethod = item.paymentMethod,
                    category = item.category,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            val cbType = if (item.type == CashbookType.CASH_IN.name) CashbookType.CASH_IN.name else CashbookType.CASH_OUT.name
            cashbookDao.insertEntry(
                CashbookEntryEntity(
                    type = cbType,
                    amountPaise = item.amountPaise,
                    category = item.category,
                    paymentMethod = item.paymentMethod,
                    description = item.description.ifBlank { item.title },
                    timestamp = now,
                    businessId = item.businessId,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        recurringDao.update(
            item.copy(
                lastLoggedMillis = now,
                nextDueMillis = advanceRecurringDate(item.nextDueMillis, item.frequency),
                updatedAt = now
            )
        )
        auditLogDao.insertLog(
            AuditLogEntity(
                entityType = "RECURRING",
                entityId = item.id,
                action = "CREATE",
                summary = "Logged recurring '${item.title}' (${MoneyUtils.formatRupees(item.amountPaise)})"
            )
        )
        true
    }

    suspend fun skipRecurringEntry(id: Long) = db.withTransaction {
        val item = recurringDao.getById(id) ?: return@withTransaction
        val now = System.currentTimeMillis()
        recurringDao.update(
            item.copy(
                nextDueMillis = advanceRecurringDate(item.nextDueMillis, item.frequency),
                updatedAt = now
            )
        )
    }

    private fun advanceRecurringDate(fromMillis: Long, frequency: String): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = maxOf(fromMillis, System.currentTimeMillis()) }
        if (frequency == RecurringFrequency.WEEKLY.name) {
            cal.add(Calendar.DAY_OF_YEAR, 7)
        } else {
            cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    private fun partyToJson(p: PartyEntity): String = JSONObject().apply {
        put("id", p.id); put("name", p.name); put("phone", p.phone)
        put("type", p.type); put("openingBalancePaise", p.openingBalancePaise)
        put("category", p.category); put("isArchived", p.isArchived)
    }.toString()

    private fun transactionToJson(t: TransactionEntity): String = JSONObject().apply {
        put("id", t.id); put("partyId", t.partyId); put("type", t.type)
        put("amountPaise", t.amountPaise); put("timestamp", t.timestamp)
        put("description", t.description); put("note", t.note)
        put("paymentMethod", t.paymentMethod); put("referenceNumber", t.referenceNumber)
        put("dueDate", t.dueDate ?: JSONObject.NULL)
    }.toString()
}

data class ReceivablesAgingSummary(
    val bucket0To30Paise: Long = 0L,
    val bucket31To60Paise: Long = 0L,
    val bucket61To90Paise: Long = 0L,
    val bucket90PlusPaise: Long = 0L,
    val count0To30: Int = 0,
    val count31To60: Int = 0,
    val count61To90: Int = 0,
    val count90Plus: Int = 0
) {
    val totalReceivablePaise: Long
        get() = bucket0To30Paise + bucket31To60Paise + bucket61To90Paise + bucket90PlusPaise

    companion object {
        fun compute(parties: List<PartyWithSummary>, nowMillis: Long = System.currentTimeMillis()): ReceivablesAgingSummary {
            val dayMs = 86_400_000L
            var b0 = 0L; var b31 = 0L; var b61 = 0L; var b90 = 0L
            var c0 = 0; var c31 = 0; var c61 = 0; var c90 = 0
            for (p in parties) {
                val owed = p.netBalancePaise
                if (owed <= 0L) continue
                val refTs = p.party.nextDueDate ?: p.lastTransactionTimestamp ?: p.party.createdAt
                val ageDays = ((nowMillis - refTs).coerceAtLeast(0L) / dayMs).toInt()
                when {
                    ageDays <= 30 -> { b0 += owed; c0++ }
                    ageDays <= 60 -> { b31 += owed; c31++ }
                    ageDays <= 90 -> { b61 += owed; c61++ }
                    else -> { b90 += owed; c90++ }
                }
            }
            return ReceivablesAgingSummary(b0, b31, b61, b90, c0, c31, c61, c90)
        }
    }
}

