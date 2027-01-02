package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.CashbookEntryEntity
import com.example.data.local.entity.CommunicationLogEntity
import com.example.data.local.entity.InvoiceEntity
import com.example.data.local.entity.InvoiceItemEntity
import com.example.data.local.entity.PartyEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Projection combining a Party with real-time SQL-computed transaction aggregates.
 * Net balance = openingBalancePaise + totalGivenPaise - totalReceivedPaise.
 */
data class PartyWithSummary(
    @Embedded val party: PartyEntity,
    val totalGivenPaise: Long,
    val totalReceivedPaise: Long,
    val transactionCount: Int,
    val lastTransactionTimestamp: Long?
) {
    /** Positive = Party owes us (Receivable); Negative = We owe party (Payable). */
    val netBalancePaise: Long
        get() = party.openingBalancePaise + totalGivenPaise - totalReceivedPaise
}

data class TransactionWithParty(
    @Embedded val transaction: TransactionEntity,
    val partyName: String,
    val partyPhone: String,
    val partyType: String
)

@Dao
interface PartyDao {

    @Query(
        """
        SELECT p.*,
            COALESCE(SUM(CASE WHEN t.isDeleted = 0 AND t.type = 'YOU_GAVE' THEN t.amountPaise ELSE 0 END), 0) AS totalGivenPaise,
            COALESCE(SUM(CASE WHEN t.isDeleted = 0 AND t.type = 'YOU_GOT' THEN t.amountPaise ELSE 0 END), 0) AS totalReceivedPaise,
            COUNT(CASE WHEN t.isDeleted = 0 THEN t.id ELSE NULL END) AS transactionCount,
            MAX(CASE WHEN t.isDeleted = 0 THEN t.timestamp ELSE NULL END) AS lastTransactionTimestamp
        FROM parties p
        LEFT JOIN transactions t ON p.id = t.partyId
        WHERE p.isArchived = :archived AND p.businessId = :businessId
        GROUP BY p.id
        ORDER BY COALESCE(MAX(CASE WHEN t.isDeleted = 0 THEN t.timestamp ELSE NULL END), p.updatedAt) DESC
        """
    )
    fun observePartiesWithSummary(archived: Boolean = false, businessId: Long = 1L): Flow<List<PartyWithSummary>>

    @Query(
        """
        SELECT p.*,
            COALESCE(SUM(CASE WHEN t.isDeleted = 0 AND t.type = 'YOU_GAVE' THEN t.amountPaise ELSE 0 END), 0) AS totalGivenPaise,
            COALESCE(SUM(CASE WHEN t.isDeleted = 0 AND t.type = 'YOU_GOT' THEN t.amountPaise ELSE 0 END), 0) AS totalReceivedPaise,
            COUNT(CASE WHEN t.isDeleted = 0 THEN t.id ELSE NULL END) AS transactionCount,
            MAX(CASE WHEN t.isDeleted = 0 THEN t.timestamp ELSE NULL END) AS lastTransactionTimestamp
        FROM parties p
        LEFT JOIN transactions t ON p.id = t.partyId
        WHERE p.id = :partyId
        GROUP BY p.id
        """
    )
    fun observePartyWithSummary(partyId: Long): Flow<PartyWithSummary?>

    @Query(
        """
        SELECT p.*,
            COALESCE(SUM(CASE WHEN t.isDeleted = 0 AND t.type = 'YOU_GAVE' THEN t.amountPaise ELSE 0 END), 0) AS totalGivenPaise,
            COALESCE(SUM(CASE WHEN t.isDeleted = 0 AND t.type = 'YOU_GOT' THEN t.amountPaise ELSE 0 END), 0) AS totalReceivedPaise,
            COUNT(CASE WHEN t.isDeleted = 0 THEN t.id ELSE NULL END) AS transactionCount,
            MAX(CASE WHEN t.isDeleted = 0 THEN t.timestamp ELSE NULL END) AS lastTransactionTimestamp
        FROM parties p
        LEFT JOIN transactions t ON p.id = t.partyId
        WHERE p.id = :partyId
        GROUP BY p.id
        """
    )
    suspend fun getPartyWithSummaryOnce(partyId: Long): PartyWithSummary?

    @Query("SELECT * FROM parties WHERE id = :partyId LIMIT 1")
    suspend fun getPartyById(partyId: Long): PartyEntity?

    @Query("SELECT * FROM parties ORDER BY name ASC")
    suspend fun getAllPartiesOnce(): List<PartyEntity>

    @Query("SELECT * FROM parties WHERE externalSourceId = :externalId LIMIT 1")
    suspend fun findByExternalSourceId(externalId: String): PartyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParty(party: PartyEntity): Long

    @Update
    suspend fun updateParty(party: PartyEntity)

    @Query("UPDATE parties SET isArchived = :archived, updatedAt = :updatedAt WHERE id = :partyId")
    suspend fun setArchived(partyId: Long, archived: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE parties SET nextDueDate = :nextDueDate, updatedAt = :updatedAt WHERE id = :partyId")
    suspend fun updateNextDueDate(partyId: Long, nextDueDate: Long?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE parties SET creditLimitPaise = :creditLimitPaise, updatedAt = :updatedAt WHERE id = :partyId")
    suspend fun updateCreditLimit(partyId: Long, creditLimitPaise: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE parties SET reminderSnoozedUntilMillis = :snoozedUntil, updatedAt = :updatedAt WHERE id = :partyId")
    suspend fun updateReminderSnooze(partyId: Long, snoozedUntil: Long?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE parties SET promisedPayDateMillis = :promisedDate, nextDueDate = COALESCE(:promisedDate, nextDueDate), updatedAt = :updatedAt WHERE id = :partyId")
    suspend fun updatePromisedPayDate(partyId: Long, promisedDate: Long?, updatedAt: Long = System.currentTimeMillis())

    @Delete
    suspend fun deleteParty(party: PartyEntity)

    @Query("DELETE FROM parties")
    suspend fun deleteAllParties()
}

@Dao
interface TransactionDao {

    @Query(
        """
        SELECT t.*, p.name AS partyName, p.phone AS partyPhone, p.type AS partyType
        FROM transactions t
        INNER JOIN parties p ON t.partyId = p.id
        WHERE t.isDeleted = 0 AND p.isArchived = 0 AND p.businessId = :businessId
        ORDER BY t.timestamp DESC, t.id DESC
        """
    )
    fun observeAllActiveTransactions(businessId: Long = 1L): Flow<List<TransactionWithParty>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE partyId = :partyId AND isDeleted = 0
        ORDER BY timestamp ASC, id ASC
        """
    )
    fun observePartyTransactionsChronological(partyId: Long): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE partyId = :partyId AND isDeleted = 0
        ORDER BY timestamp ASC, id ASC
        """
    )
    suspend fun getPartyTransactionsChronologicalOnce(partyId: Long): List<TransactionEntity>

    @Query(
        """
        SELECT t.*, p.name AS partyName, p.phone AS partyPhone, p.type AS partyType
        FROM transactions t
        INNER JOIN parties p ON t.partyId = p.id
        WHERE t.isDeleted = 0 AND p.isArchived = 0 AND p.businessId = :businessId AND t.timestamp BETWEEN :fromMillis AND :toMillis
        ORDER BY t.timestamp DESC, t.id DESC
        """
    )
    fun observeTransactionsInRange(fromMillis: Long, toMillis: Long, businessId: Long = 1L): Flow<List<TransactionWithParty>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE linkedInvoiceId = :invoiceId AND isDeleted = 0 AND category != 'Invoice Payment' LIMIT 1")
    suspend fun getByLinkedInvoiceId(invoiceId: Long): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE category = 'Invoice Payment' AND (linkedInvoiceId = :invoiceId OR (linkedInvoiceId IS NULL AND referenceNumber = :invoiceNumber AND partyId = :partyId))")
    suspend fun countInvoicePayments(invoiceId: Long, invoiceNumber: String, partyId: Long?): Int

    @Query("SELECT * FROM transactions ORDER BY timestamp ASC, id ASC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Query(
        """
        SELECT * FROM transactions
        WHERE partyId = :partyId
          AND type = :type
          AND amountPaise = :amountPaise
          AND isDeleted = 0
          AND ABS(timestamp - :timestamp) <= :windowMillis
        LIMIT 1
        """
    )
    suspend fun findPotentialDuplicate(
        partyId: Long,
        type: String,
        amountPaise: Long,
        timestamp: Long,
        windowMillis: Long = 10_000L
    ): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("UPDATE transactions SET isDeleted = 1, deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE transactions SET isDeleted = 0, deletedAt = NULL, updatedAt = :restoredAt WHERE id = :id")
    suspend fun restoreSoftDeleted(id: Long, restoredAt: Long = System.currentTimeMillis())

    @Query(
        """
        SELECT t.*, p.name AS partyName, p.phone AS partyPhone, p.type AS partyType
        FROM transactions t
        INNER JOIN parties p ON t.partyId = p.id
        WHERE t.isDeleted = 1 AND p.businessId = :businessId
        ORDER BY COALESCE(t.deletedAt, t.updatedAt) DESC
        """
    )
    fun observeDeletedTransactions(businessId: Long = 1L): Flow<List<TransactionWithParty>>

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun permanentlyDeleteById(id: Long)

    @Query("DELETE FROM transactions WHERE isDeleted = 1 AND partyId IN (SELECT id FROM parties WHERE businessId = :businessId)")
    suspend fun purgeAllDeletedTransactions(businessId: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 200): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs WHERE entityType = :entityType AND entityId = :entityId ORDER BY timestamp DESC")
    fun observeLogsForEntity(entityType: String, entityId: Long): Flow<List<AuditLogEntity>>

    @Query("SELECT COUNT(*) FROM audit_logs WHERE entityType = 'INVOICE' AND entityId = :invoiceId AND action = 'UPDATE' AND summary LIKE 'Recorded % payment on %'")
    suspend fun countRecordedInvoicePayments(invoiceId: Long): Int

    @Query("SELECT * FROM audit_logs ORDER BY timestamp ASC")
    suspend fun getAllLogsOnce(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AuditLogEntity): Long

    @Query("DELETE FROM audit_logs")
    suspend fun deleteAllLogs()
}

@Dao
interface CommunicationLogDao {
    @Query("SELECT * FROM communication_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 100): Flow<List<CommunicationLogEntity>>

    @Query("SELECT * FROM communication_logs WHERE partyId = :partyId ORDER BY timestamp DESC")
    fun observeForParty(partyId: Long): Flow<List<CommunicationLogEntity>>

    @Query("SELECT * FROM communication_logs ORDER BY timestamp ASC")
    suspend fun getAllLogsOnce(): List<CommunicationLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: CommunicationLogEntity): Long

    @Query("DELETE FROM communication_logs")
    suspend fun deleteAllLogs()
}

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices WHERE businessId = :businessId ORDER BY issueDate DESC, id DESC")
    fun observeAllInvoices(businessId: Long = 1L): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceById(id: Long): InvoiceEntity?

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId ORDER BY id ASC")
    suspend fun getItemsForInvoice(invoiceId: Long): List<InvoiceItemEntity>

    @Query("SELECT * FROM invoices ORDER BY id ASC")
    suspend fun getAllInvoicesOnce(): List<InvoiceEntity>

    @Query("SELECT * FROM invoice_items ORDER BY id ASC")
    suspend fun getAllInvoiceItemsOnce(): List<InvoiceItemEntity>

    @Query("SELECT COUNT(*) FROM invoices")
    suspend fun getInvoiceCount(): Int

    @Query("SELECT invoiceNumber FROM invoices WHERE invoiceNumber LIKE :prefixPattern")
    suspend fun getInvoiceNumbersMatching(prefixPattern: String): List<String>

    @Query("SELECT COUNT(*) FROM invoices WHERE invoiceNumber = :invoiceNumber AND id != :excludeId")
    suspend fun countByInvoiceNumber(invoiceNumber: String, excludeId: Long = 0L): Int

    @Query("SELECT COUNT(*) FROM invoices WHERE isCreditNote = 1 AND referenceInvoiceNumber = :invoiceNumber AND businessId = :businessId")
    suspend fun countCreditNotes(invoiceNumber: String, businessId: Long): Int

    @Query("UPDATE invoices SET partyId = NULL WHERE partyId = :partyId")
    suspend fun clearPartyLink(partyId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<InvoiceItemEntity>)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteItemsForInvoice(invoiceId: Long)

    @Query("DELETE FROM invoices WHERE id = :invoiceId")
    suspend fun deleteInvoiceById(invoiceId: Long)

    @Query("DELETE FROM invoices")
    suspend fun deleteAllInvoices()
}

@Dao
interface InventoryDao {
    @Query("SELECT * FROM products WHERE businessId = :businessId ORDER BY name ASC")
    fun observeAllProducts(businessId: Long = 1L): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE businessId = :businessId AND availableQtyMilliUnits <= lowStockThresholdMilliUnits ORDER BY availableQtyMilliUnits ASC")
    fun observeLowStockProducts(businessId: Long = 1L): Flow<List<ProductEntity>>

    @Query("SELECT * FROM stock_movements WHERE productId = :productId ORDER BY timestamp DESC")
    fun observeMovementsForProduct(productId: Long): Flow<List<StockMovementEntity>>

    @Query(
        """
        SELECT m.* FROM stock_movements m
        INNER JOIN products p ON m.productId = p.id
        WHERE p.businessId = :businessId
        ORDER BY m.timestamp DESC LIMIT 100
        """
    )
    fun observeRecentMovements(businessId: Long = 1L): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllProductsOnce(): List<ProductEntity>

    @Query("SELECT * FROM stock_movements WHERE linkedInvoiceId = :invoiceId ORDER BY id ASC")
    suspend fun getMovementsForInvoice(invoiceId: Long): List<StockMovementEntity>

    @Query("SELECT * FROM stock_movements ORDER BY id ASC")
    suspend fun getAllMovementsOnce(): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovement(movement: StockMovementEntity): Long

    @Query("DELETE FROM products")
    suspend fun deleteAllProducts()

    @Query("DELETE FROM stock_movements")
    suspend fun deleteAllMovements()
}

@Dao
interface CashbookDao {
    @Query("SELECT * FROM cashbook_entries WHERE isDeleted = 0 AND businessId = :businessId ORDER BY timestamp DESC, id DESC")
    fun observeActiveEntries(businessId: Long = 1L): Flow<List<CashbookEntryEntity>>

    @Query("SELECT * FROM cashbook_entries ORDER BY timestamp ASC, id ASC")
    suspend fun getAllEntriesOnce(): List<CashbookEntryEntity>

    @Query("SELECT * FROM cashbook_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CashbookEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: CashbookEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: CashbookEntryEntity)

    @Query("UPDATE cashbook_entries SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteEntry(id: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE cashbook_entries SET isDeleted = 0, updatedAt = :updatedAt WHERE id = :id")
    suspend fun restoreEntry(id: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM cashbook_entries WHERE isDeleted = 1 AND businessId = :businessId ORDER BY updatedAt DESC")
    fun observeDeletedEntries(businessId: Long = 1L): Flow<List<CashbookEntryEntity>>

    @Query("DELETE FROM cashbook_entries WHERE id = :id")
    suspend fun permanentlyDeleteEntry(id: Long)

    @Query("DELETE FROM cashbook_entries WHERE isDeleted = 1 AND businessId = :businessId")
    suspend fun purgeAllDeletedEntries(businessId: Long)

    @Query("DELETE FROM cashbook_entries")
    suspend fun deleteAllEntries()
}

@Dao
interface BusinessDao {
    @Query("SELECT * FROM businesses ORDER BY isDefault DESC, id ASC")
    fun observeAllBusinesses(): Flow<List<BusinessEntity>>

    @Query("SELECT * FROM businesses ORDER BY isDefault DESC, id ASC")
    suspend fun getAllBusinessesOnce(): List<BusinessEntity>

    @Query("SELECT * FROM businesses WHERE id = :id LIMIT 1")
    suspend fun getBusinessById(id: Long): BusinessEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBusiness(business: BusinessEntity): Long

    @Update
    suspend fun updateBusiness(business: BusinessEntity)

    @Query("SELECT (SELECT COUNT(*) FROM parties WHERE businessId = :id) + (SELECT COUNT(*) FROM invoices WHERE businessId = :id) + (SELECT COUNT(*) FROM products WHERE businessId = :id) + (SELECT COUNT(*) FROM cashbook_entries WHERE businessId = :id) + (SELECT COUNT(*) FROM recurring_entries WHERE businessId = :id)")
    suspend fun countBookRecords(id: Long): Int

    @Query("DELETE FROM businesses WHERE id = :id AND isDefault = 0")
    suspend fun deleteNonDefaultBusiness(id: Long)

    @Query("DELETE FROM businesses")
    suspend fun deleteAllBusinesses()
}

@Dao
interface RecurringEntryDao {
    @Query("SELECT * FROM recurring_entries WHERE businessId = :businessId ORDER BY isActive DESC, nextDueMillis ASC")
    fun observeAll(businessId: Long = 1L): Flow<List<RecurringEntryEntity>>

    @Query("SELECT * FROM recurring_entries ORDER BY nextDueMillis ASC")
    suspend fun getAllOnce(): List<RecurringEntryEntity>

    @Query("SELECT * FROM recurring_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RecurringEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: RecurringEntryEntity): Long

    @Update
    suspend fun update(entry: RecurringEntryEntity)

    @Query("DELETE FROM recurring_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM recurring_entries")
    suspend fun deleteAll()
}
