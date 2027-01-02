package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.KhataProDatabase
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.CashbookEntryEntity
import com.example.data.local.entity.CashbookType
import com.example.data.local.entity.CommunicationLogEntity
import com.example.data.local.entity.InvoiceEntity
import com.example.data.local.entity.InvoiceItemEntity
import com.example.data.local.entity.PartyEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.local.entity.RecurringEntryKind
import com.example.data.local.entity.RecurringFrequency
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.util.CryptoUtils
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class LocalBackupSnapshot(
    val file: File,
    val fileName: String,
    val createdAtMillis: Long,
    val sizeBytes: Long,
    val isEncrypted: Boolean
)

data class BackupVerificationResult(
    val isValid: Boolean,
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val partyCount: Int,
    val transactionCount: Int,
    val invoiceCount: Int,
    val productCount: Int,
    val checksumMatched: Boolean,
    val isEncrypted: Boolean,
    val errorMessage: String? = null
)

data class RestoreResult(
    val success: Boolean,
    val partiesRestored: Int,
    val transactionsRestored: Int,
    val invoicesRestored: Int,
    val productsRestored: Int,
    val message: String
)

class BackupRestoreEngine(
    private val context: Context,
    private val db: KhataProDatabase
) {

    companion object {
        const val CURRENT_SCHEMA_VERSION = 4
        private const val AUTO_BACKUP_DIR = "auto_backups"
        private const val MANUAL_BACKUP_DIR = "backups"
        private const val MAX_AUTO_BACKUPS = 7
        const val MAX_MANUAL_BACKUPS = 10
        const val STALE_BACKUP_THRESHOLD_DAYS = 14

        fun isBackupStale(lastBackupMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
            if (lastBackupMillis <= 0L) return true
            return (nowMillis - lastBackupMillis) >= STALE_BACKUP_THRESHOLD_DAYS * 86_400_000L
        }
    }

    suspend fun buildFullBackupJson(): String {
        val (
            parties, transactions, auditLogs, commLogs,
            invoices, invoiceItems, products, movements, cashbookEntries,
            businesses, recurringEntries
        ) = db.withTransaction {
            listOf(
                db.partyDao().getAllPartiesOnce(),
                db.transactionDao().getAllTransactionsOnce(),
                db.auditLogDao().getAllLogsOnce(),
                db.communicationLogDao().getAllLogsOnce(),
                db.invoiceDao().getAllInvoicesOnce(),
                db.invoiceDao().getAllInvoiceItemsOnce(),
                db.inventoryDao().getAllProductsOnce(),
                db.inventoryDao().getAllMovementsOnce(),
                db.cashbookDao().getAllEntriesOnce(),
                db.businessDao().getAllBusinessesOnce(),
                db.recurringEntryDao().getAllOnce()
            )
        }.let { snapshot ->
            @Suppress("UNCHECKED_CAST")
            BackupSnapshot(
                parties = snapshot[0] as List<PartyEntity>,
                transactions = snapshot[1] as List<TransactionEntity>,
                auditLogs = snapshot[2] as List<AuditLogEntity>,
                commLogs = snapshot[3] as List<CommunicationLogEntity>,
                invoices = snapshot[4] as List<InvoiceEntity>,
                invoiceItems = snapshot[5] as List<InvoiceItemEntity>,
                products = snapshot[6] as List<ProductEntity>,
                movements = snapshot[7] as List<StockMovementEntity>,
                cashbookEntries = snapshot[8] as List<CashbookEntryEntity>,
                businesses = snapshot[9] as List<BusinessEntity>,
                recurringEntries = snapshot[10] as List<RecurringEntryEntity>
            )
        }

        val dataObj = JSONObject().apply {
            put("parties", JSONArray().apply {
                parties.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id); put("name", p.name); put("phone", p.phone)
                        put("type", p.type); put("address", p.address); put("category", p.category)
                        put("profileImagePath", p.profileImagePath ?: JSONObject.NULL)
                        put("openingBalancePaise", p.openingBalancePaise)
                        put("isArchived", p.isArchived)
                        put("externalSourceId", p.externalSourceId ?: JSONObject.NULL)
                        put("nextDueDate", p.nextDueDate ?: JSONObject.NULL)
                        put("businessId", p.businessId)
                        put("creditLimitPaise", p.creditLimitPaise)
                        put("reminderSnoozedUntilMillis", p.reminderSnoozedUntilMillis ?: JSONObject.NULL)
                        put("promisedPayDateMillis", p.promisedPayDateMillis ?: JSONObject.NULL)
                        put("createdAt", p.createdAt); put("updatedAt", p.updatedAt)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                transactions.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id); put("partyId", t.partyId); put("type", t.type)
                        put("amountPaise", t.amountPaise); put("timestamp", t.timestamp)
                        put("description", t.description); put("note", t.note)
                        put("paymentMethod", t.paymentMethod); put("referenceNumber", t.referenceNumber)
                        put("attachmentPath", t.attachmentPath ?: JSONObject.NULL)
                        put("dueDate", t.dueDate ?: JSONObject.NULL)
                        put("category", t.category)
                        put("linkedInvoiceId", t.linkedInvoiceId ?: JSONObject.NULL)
                        put("externalSourceId", t.externalSourceId ?: JSONObject.NULL)
                        put("isDeleted", t.isDeleted); put("deletedAt", t.deletedAt ?: JSONObject.NULL)
                        put("createdAt", t.createdAt); put("updatedAt", t.updatedAt)
                    })
                }
            })
            put("audit_logs", JSONArray().apply {
                auditLogs.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id); put("entityType", a.entityType); put("entityId", a.entityId)
                        put("action", a.action); put("summary", a.summary)
                        put("previousSnapshotJson", a.previousSnapshotJson)
                        put("newSnapshotJson", a.newSnapshotJson); put("timestamp", a.timestamp)
                    })
                }
            })
            put("communication_logs", JSONArray().apply {
                commLogs.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id); put("partyId", c.partyId); put("partyName", c.partyName)
                        put("channel", c.channel); put("messageType", c.messageType)
                        put("recipientPhone", c.recipientPhone); put("messagePreview", c.messagePreview)
                        put("status", c.status); put("timestamp", c.timestamp)
                    })
                }
            })
            put("invoices", JSONArray().apply {
                invoices.forEach { inv ->
                    put(JSONObject().apply {
                        put("id", inv.id); put("invoiceNumber", inv.invoiceNumber)
                        put("partyId", inv.partyId ?: JSONObject.NULL); put("partyName", inv.partyName)
                        put("invoiceType", inv.invoiceType); put("isGst", inv.isGst)
                        put("isInterState", inv.isInterState)
                        put("customerGstin", inv.customerGstin)
                        put("subtotalPaise", inv.subtotalPaise); put("discountPaise", inv.discountPaise)
                        put("taxPaise", inv.taxPaise); put("grandTotalPaise", inv.grandTotalPaise)
                        put("paidAmountPaise", inv.paidAmountPaise); put("status", inv.status)
                        put("notes", inv.notes); put("issueDate", inv.issueDate)
                        put("dueDate", inv.dueDate ?: JSONObject.NULL)
                        put("linkedTransactionId", inv.linkedTransactionId ?: JSONObject.NULL)
                        put("businessId", inv.businessId)
                        put("isCreditNote", inv.isCreditNote)
                        put("referenceInvoiceNumber", inv.referenceInvoiceNumber)
                        put("createdAt", inv.createdAt); put("updatedAt", inv.updatedAt)
                    })
                }
            })
            put("invoice_items", JSONArray().apply {
                invoiceItems.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id); put("invoiceId", item.invoiceId)
                        put("productId", item.productId ?: JSONObject.NULL)
                        put("description", item.description)
                        put("hsnSacCode", item.hsnSacCode)
                        put("quantityMilliUnits", item.quantityMilliUnits)
                        put("unitPricePaise", item.unitPricePaise)
                        put("taxRateBps", item.taxRateBps); put("lineTotalPaise", item.lineTotalPaise)
                    })
                }
            })
            put("products", JSONArray().apply {
                products.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id); put("name", p.name); put("sku", p.sku); put("unit", p.unit)
                        put("purchasePricePaise", p.purchasePricePaise)
                        put("sellingPricePaise", p.sellingPricePaise)
                        put("availableQtyMilliUnits", p.availableQtyMilliUnits)
                        put("lowStockThresholdMilliUnits", p.lowStockThresholdMilliUnits)
                        put("businessId", p.businessId)
                        put("createdAt", p.createdAt); put("updatedAt", p.updatedAt)
                    })
                }
            })
            put("stock_movements", JSONArray().apply {
                movements.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id); put("productId", m.productId)
                        put("movementType", m.movementType); put("deltaMilliUnits", m.deltaMilliUnits)
                        put("unitPricePaise", m.unitPricePaise); put("note", m.note)
                        put("linkedInvoiceId", m.linkedInvoiceId ?: JSONObject.NULL)
                        put("timestamp", m.timestamp)
                    })
                }
            })
            put("cashbook_entries", JSONArray().apply {
                cashbookEntries.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id); put("type", c.type); put("amountPaise", c.amountPaise)
                        put("category", c.category); put("paymentMethod", c.paymentMethod)
                        put("description", c.description); put("timestamp", c.timestamp)
                        put("isDeleted", c.isDeleted); put("businessId", c.businessId)
                        put("createdAt", c.createdAt); put("updatedAt", c.updatedAt)
                    })
                }
            })
            put("businesses", JSONArray().apply {
                businesses.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id); put("name", b.name); put("ownerName", b.ownerName)
                        put("phone", b.phone); put("address", b.address); put("gstin", b.gstin)
                        put("upiId", b.upiId); put("isDefault", b.isDefault)
                        put("createdAt", b.createdAt); put("updatedAt", b.updatedAt)
                    })
                }
            })
            put("recurring_entries", JSONArray().apply {
                recurringEntries.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id); put("businessId", r.businessId); put("title", r.title)
                        put("entryKind", r.entryKind); put("partyId", r.partyId ?: JSONObject.NULL)
                        put("type", r.type); put("amountPaise", r.amountPaise); put("category", r.category)
                        put("paymentMethod", r.paymentMethod); put("description", r.description)
                        put("frequency", r.frequency); put("nextDueMillis", r.nextDueMillis)
                        put("lastLoggedMillis", r.lastLoggedMillis ?: JSONObject.NULL)
                        put("isActive", r.isActive); put("createdAt", r.createdAt); put("updatedAt", r.updatedAt)
                    })
                }
            })
        }

        val checksum = CryptoUtils.sha256Hex(dataObj.toString())
        return JSONObject().apply {
            put("format", "khatapro_backup")
            put("schemaVersion", CURRENT_SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("appVersion", "1.0.0")
            put("checksum", checksum)
            put("data", dataObj)
        }.toString(2)
    }

    suspend fun createBackupPayload(passphrase: String? = null): String {
        val json = buildFullBackupJson()
        return if (!passphrase.isNullOrBlank()) CryptoUtils.encryptBackupPayload(json, passphrase) else json
    }

    suspend fun writeBackupToUri(uri: Uri, passphrase: String? = null): Boolean {
        return try {
            val payload = createBackupPayload(passphrase)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return false
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun createLocalBackupFile(isAuto: Boolean = false, passphrase: String? = null): File {
        val dir = File(context.filesDir, if (isAuto) AUTO_BACKUP_DIR else MANUAL_BACKUP_DIR).apply { mkdirs() }
        val ext = if (!passphrase.isNullOrBlank()) "apnahisaab.enc" else "apnahisaab.json"
        val prefix = if (isAuto) "auto_backup" else "apnahisaab_backup"
        val file = File(dir, "${prefix}_${DateUtils.formatFileTimestamp()}_${UUID.randomUUID()}.$ext")
        // A failed or interrupted write must never replace a complete backup.
        val temporary = File.createTempFile(".backup_", ".tmp", dir)
        try {
            temporary.writeText(createBackupPayload(passphrase), Charsets.UTF_8)
            check(temporary.renameTo(file)) { "Could not finalize backup file." }
        } finally {
            temporary.delete()
        }
        val limit = if (isAuto) MAX_AUTO_BACKUPS else MAX_MANUAL_BACKUPS
        dir.listFiles()?.filter { it.isFile && (it.name.endsWith(".json") || it.name.endsWith(".enc")) }
            ?.sortedByDescending { it.lastModified() }?.drop(limit)?.forEach { it.delete() }
        return file
    }

    fun listLocalBackups(): List<LocalBackupSnapshot> {
        return listOf(File(context.filesDir, MANUAL_BACKUP_DIR), File(context.filesDir, AUTO_BACKUP_DIR))
            .flatMap { it.listFiles()?.toList().orEmpty() }
            .filter { it.isFile && (it.name.endsWith(".json") || it.name.endsWith(".enc")) }
            .sortedByDescending { it.lastModified() }
            .map { f ->
                LocalBackupSnapshot(f, f.name, f.lastModified(), f.length(), f.name.endsWith(".enc"))
            }
    }

    fun verifyBackupPayload(rawText: String, passphrase: String? = null): BackupVerificationResult {
        val encrypted = CryptoUtils.isEncryptedEnvelope(rawText)
        val plainJson = if (encrypted) {
            if (passphrase.isNullOrBlank()) {
                return BackupVerificationResult(false, 0, 0L, 0, 0, 0, 0, false, true, "Passphrase required to verify encrypted backup.")
            }
            try {
                CryptoUtils.decryptBackupPayload(rawText, passphrase)
            } catch (e: Exception) {
                return BackupVerificationResult(false, 0, 0L, 0, 0, 0, 0, false, true, e.message ?: "Decryption failed.")
            }
        } else rawText

        return try {
            val root = JSONObject(plainJson)
            if (root.optString("format") != "khatapro_backup") {
                return BackupVerificationResult(false, 0, 0L, 0, 0, 0, 0, false, encrypted, "File is not an Apna Hisaab backup archive.")
            }
            val version = root.optInt("schemaVersion", 0)
            val exportedAt = root.optLong("exportedAt", 0L)
            val expectedChecksum = root.optString("checksum", "").trim()
            val dataObj = root.getJSONObject("data")
            val actualChecksum = CryptoUtils.sha256Hex(dataObj.toString())
            val checksumOk = expectedChecksum.isNotBlank() &&
                expectedChecksum.equals(actualChecksum, ignoreCase = true)

            val structureError = if (checksumOk && version in 1..CURRENT_SCHEMA_VERSION) {
                validateRowIdentities(dataObj, version)
            } else null

            BackupVerificationResult(
                isValid = checksumOk && version in 1..CURRENT_SCHEMA_VERSION && structureError == null,
                schemaVersion = version,
                exportedAtMillis = exportedAt,
                partyCount = dataObj.optJSONArray("parties")?.length() ?: 0,
                transactionCount = dataObj.optJSONArray("transactions")?.length() ?: 0,
                invoiceCount = dataObj.optJSONArray("invoices")?.length() ?: 0,
                productCount = dataObj.optJSONArray("products")?.length() ?: 0,
                checksumMatched = checksumOk,
                isEncrypted = encrypted,
                errorMessage = when {
                    expectedChecksum.isBlank() -> "Backup is missing its SHA-256 integrity checksum and cannot be trusted."
                    !checksumOk -> "Backup integrity check failed (SHA-256 mismatch). File may be corrupted or modified."
                    version !in 1..CURRENT_SCHEMA_VERSION -> "Backup schema v$version is unsupported by this app version."
                    else -> structureError
                }
            )
        } catch (e: Exception) {
            BackupVerificationResult(false, 0, 0L, 0, 0, 0, 0, false, encrypted, "Corrupted backup JSON: ${e.message}")
        }
    }

    // Room uses REPLACE inserts: duplicate or zero IDs can silently overwrite
    // records. Verify the table shape and identities before displaying Restore.
    private fun validateRowIdentities(data: JSONObject, version: Int): String? {
        val tables = listOf(
            "parties", "transactions", "audit_logs", "communication_logs", "invoices",
            "invoice_items", "products", "stock_movements", "cashbook_entries",
            "businesses", "recurring_entries"
        )
        for (table in tables) {
            val rows = data.optJSONArray(table)
            if (rows == null) {
                if (version == CURRENT_SCHEMA_VERSION || data.has(table)) {
                    return "Backup table '$table' is missing or invalid."
                }
                continue // Older backup versions did not contain every table.
            }
            val ids = HashSet<Long>()
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index)
                    ?: return "Backup table '$table' contains an invalid row."
                val id = row.opt("id")?.toString()?.toLongOrNull()
                if (id == null || id <= 0L || !ids.add(id)) {
                    return "Backup table '$table' contains a missing, invalid, or duplicate record ID."
                }
            }
        }
        return null
    }

    suspend fun restoreFromPayload(rawText: String, passphrase: String? = null): RestoreResult {
        val verification = verifyBackupPayload(rawText, passphrase)
        if (!verification.isValid) {
            return RestoreResult(false, 0, 0, 0, 0, verification.errorMessage ?: "Backup verification failed.")
        }
        val plainJson = if (verification.isEncrypted) CryptoUtils.decryptBackupPayload(rawText, passphrase!!) else rawText

        return try {
            val dataObj = JSONObject(plainJson).getJSONObject("data")
            val now = System.currentTimeMillis()

            // Parse & validate entire payload BEFORE wiping any existing data
            val parsedParties = mutableListOf<PartyEntity>()
            dataObj.optJSONArray("parties")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pName = o.getString("name").trim()
                    require(pName.isNotBlank()) { "Backup contains an account with an empty name." }
                    val pType = o.optString("type", "CUSTOMER")
                    require(pType == "CUSTOMER" || pType == "SUPPLIER") { "Invalid account type '$pType' in backup." }
                    parsedParties.add(
                        PartyEntity(
                            id = o.getLong("id"), name = pName,
                            phone = o.optString("phone", ""), type = pType,
                            address = o.optString("address", ""), category = o.optString("category", "General"),
                            profileImagePath = o.optNullableString("profileImagePath"),
                            openingBalancePaise = o.optLong("openingBalancePaise", 0L),
                            isArchived = o.optBoolean("isArchived", false),
                            externalSourceId = o.optNullableString("externalSourceId"),
                            nextDueDate = o.optNullableLong("nextDueDate"),
                            businessId = o.optLong("businessId", 1L),
                            creditLimitPaise = o.optLong("creditLimitPaise", 0L).coerceAtLeast(0L),
                            reminderSnoozedUntilMillis = o.optNullableLong("reminderSnoozedUntilMillis"),
                            promisedPayDateMillis = o.optNullableLong("promisedPayDateMillis"),
                            createdAt = o.optLong("createdAt", now),
                            updatedAt = o.optLong("updatedAt", now)
                        )
                    )
                }
            }
            val validPartyIds = parsedParties.map { it.id }.toSet()

            val parsedTxns = mutableListOf<TransactionEntity>()
            dataObj.optJSONArray("transactions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pid = o.getLong("partyId")
                    require(pid in validPartyIds) { "Backup transaction references missing account #$pid." }
                    val tType = o.getString("type")
                    require(tType == TransactionType.YOU_GAVE.name || tType == TransactionType.YOU_GOT.name) {
                        "Invalid transaction direction '$tType' in backup."
                    }
                    val amt = o.getLong("amountPaise")
                    require(amt > 0L) { "Backup contains non-positive transaction amount." }
                    parsedTxns.add(
                        TransactionEntity(
                            id = o.getLong("id"), partyId = pid,
                            type = tType, amountPaise = amt,
                            timestamp = o.getLong("timestamp"), description = o.optString("description", ""),
                            note = o.optString("note", ""), paymentMethod = o.optString("paymentMethod", "CASH"),
                            referenceNumber = o.optString("referenceNumber", ""),
                            attachmentPath = o.optNullableString("attachmentPath"),
                            dueDate = o.optNullableLong("dueDate"), category = o.optString("category", ""),
                            linkedInvoiceId = o.optNullableLong("linkedInvoiceId"),
                            externalSourceId = o.optNullableString("externalSourceId"),
                            isDeleted = o.optBoolean("isDeleted", false),
                            deletedAt = o.optNullableLong("deletedAt"),
                            createdAt = o.optLong("createdAt", now),
                            updatedAt = o.optLong("updatedAt", now)
                        )
                    )
                }
            }

            val parsedProducts = mutableListOf<ProductEntity>()
            dataObj.optJSONArray("products")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    parsedProducts.add(
                        ProductEntity(
                            id = o.getLong("id"), name = o.getString("name"),
                            sku = o.optString("sku", ""), unit = o.optString("unit", "pcs"),
                            purchasePricePaise = o.optLong("purchasePricePaise", 0L).coerceAtLeast(0L),
                            sellingPricePaise = o.optLong("sellingPricePaise", 0L).coerceAtLeast(0L),
                            availableQtyMilliUnits = o.optLong("availableQtyMilliUnits", 0L).coerceAtLeast(0L),
                            lowStockThresholdMilliUnits = o.optLong("lowStockThresholdMilliUnits", 5000L).coerceAtLeast(0L),
                            businessId = o.optLong("businessId", 1L),
                            createdAt = o.optLong("createdAt", now),
                            updatedAt = o.optLong("updatedAt", now)
                        )
                    )
                }
            }
            val validProductIds = parsedProducts.map { it.id }.toSet()

            val parsedMovements = mutableListOf<StockMovementEntity>()
            dataObj.optJSONArray("stock_movements")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val prodId = o.getLong("productId")
                    require(prodId in validProductIds) { "Backup stock movement references missing product #$prodId." }
                    parsedMovements.add(
                        StockMovementEntity(
                            id = o.getLong("id"), productId = prodId,
                            movementType = o.getString("movementType"),
                            deltaMilliUnits = o.getLong("deltaMilliUnits"),
                            unitPricePaise = o.optLong("unitPricePaise", 0L),
                            note = o.optString("note", ""),
                            linkedInvoiceId = o.optNullableLong("linkedInvoiceId"),
                            timestamp = o.optLong("timestamp", now)
                        )
                    )
                }
            }

            val parsedInvoices = mutableListOf<InvoiceEntity>()
            dataObj.optJSONArray("invoices")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rawPartyId = o.optNullableLong("partyId")?.takeIf { it in validPartyIds }
                    parsedInvoices.add(
                        InvoiceEntity(
                            id = o.getLong("id"), invoiceNumber = o.getString("invoiceNumber"),
                            partyId = rawPartyId, partyName = o.getString("partyName"),
                            invoiceType = o.optString("invoiceType", "CREDIT_BILL"),
                            isGst = o.optBoolean("isGst", false),
                            isInterState = o.optBoolean("isInterState", false),
                            customerGstin = o.optString("customerGstin", ""),
                            subtotalPaise = o.optLong("subtotalPaise", 0L),
                            discountPaise = o.optLong("discountPaise", 0L),
                            taxPaise = o.optLong("taxPaise", 0L),
                            grandTotalPaise = o.optLong("grandTotalPaise", 0L),
                            paidAmountPaise = o.optLong("paidAmountPaise", 0L),
                            status = o.optString("status", "UNPAID"),
                            notes = o.optString("notes", ""),
                            issueDate = o.optLong("issueDate", now),
                            dueDate = o.optNullableLong("dueDate"),
                            linkedTransactionId = o.optNullableLong("linkedTransactionId"),
                            businessId = o.optLong("businessId", 1L),
                            isCreditNote = o.optBoolean("isCreditNote", false),
                            referenceInvoiceNumber = o.optString("referenceInvoiceNumber", ""),
                            createdAt = o.optLong("createdAt", now),
                            updatedAt = o.optLong("updatedAt", now)
                        )
                    )
                }
            }
            val validInvoiceIds = parsedInvoices.map { it.id }.toSet()

            val parsedInvoiceItems = mutableListOf<InvoiceItemEntity>()
            dataObj.optJSONArray("invoice_items")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val invId = o.getLong("invoiceId")
                    require(invId in validInvoiceIds) { "Backup line item references missing invoice #$invId." }
                    parsedInvoiceItems.add(
                        InvoiceItemEntity(
                            id = o.getLong("id"), invoiceId = invId,
                            productId = o.optNullableLong("productId")?.takeIf { it in validProductIds },
                            description = o.getString("description"),
                            hsnSacCode = o.optString("hsnSacCode", ""),
                            quantityMilliUnits = o.optLong("quantityMilliUnits", 1000L),
                            unitPricePaise = o.optLong("unitPricePaise", 0L),
                            taxRateBps = o.optInt("taxRateBps", 0),
                            lineTotalPaise = o.optLong("lineTotalPaise", 0L)
                        )
                    )
                }
            }

            val parsedCommLogs = mutableListOf<CommunicationLogEntity>()
            dataObj.optJSONArray("communication_logs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    parsedCommLogs.add(
                        CommunicationLogEntity(
                            id = o.getLong("id"), partyId = o.getLong("partyId"),
                            partyName = o.optString("partyName", ""), channel = o.optString("channel", ""),
                            messageType = o.optString("messageType", ""),
                            recipientPhone = o.optString("recipientPhone", ""),
                            messagePreview = o.optString("messagePreview", ""),
                            status = o.optString("status", ""),
                            timestamp = o.optLong("timestamp", now)
                        )
                    )
                }
            }

            val parsedAuditLogs = mutableListOf<AuditLogEntity>()
            dataObj.optJSONArray("audit_logs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    parsedAuditLogs.add(
                        AuditLogEntity(
                            id = o.getLong("id"), entityType = o.optString("entityType", ""),
                            entityId = o.optLong("entityId", 0L), action = o.optString("action", ""),
                            summary = o.optString("summary", ""),
                            previousSnapshotJson = o.optString("previousSnapshotJson", ""),
                            newSnapshotJson = o.optString("newSnapshotJson", ""),
                            timestamp = o.optLong("timestamp", now)
                        )
                    )
                }
            }

            val parsedCashbook = mutableListOf<CashbookEntryEntity>()
            dataObj.optJSONArray("cashbook_entries")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val amt = o.optLong("amountPaise", 0L)
                    require(amt > 0L) { "Backup contains a non-positive cashbook amount." }
                    parsedCashbook.add(
                        CashbookEntryEntity(
                            id = o.getLong("id"),
                            type = o.optString("type", CashbookType.CASH_IN.name),
                            amountPaise = amt,
                            category = o.optString("category", "Cash Sale"),
                            paymentMethod = o.optString("paymentMethod", "CASH"),
                            description = o.optString("description", ""),
                            timestamp = o.optLong("timestamp", now),
                            isDeleted = o.optBoolean("isDeleted", false),
                            businessId = o.optLong("businessId", 1L),
                            createdAt = o.optLong("createdAt", now),
                            updatedAt = o.optLong("updatedAt", now)
                        )
                    )
                }
            }

            val parsedBusinesses = mutableListOf<BusinessEntity>()
            dataObj.optJSONArray("businesses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    parsedBusinesses.add(
                        BusinessEntity(
                            id = o.getLong("id"),
                            name = o.optString("name", "My Business").ifBlank { "My Business" },
                            ownerName = o.optString("ownerName", ""),
                            phone = o.optString("phone", ""),
                            address = o.optString("address", ""),
                            gstin = o.optString("gstin", ""),
                            upiId = o.optString("upiId", ""),
                            isDefault = o.optBoolean("isDefault", false),
                            createdAt = o.optLong("createdAt", now),
                            updatedAt = o.optLong("updatedAt", now)
                        )
                    )
                }
            }
            if (parsedBusinesses.isEmpty()) {
                parsedBusinesses.add(BusinessEntity(id = 1L, name = "My Business", isDefault = true, createdAt = now, updatedAt = now))
            }

            val parsedRecurring = mutableListOf<RecurringEntryEntity>()
            dataObj.optJSONArray("recurring_entries")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val amt = o.optLong("amountPaise", 0L)
                    require(amt > 0L) { "Backup contains a non-positive recurring amount." }
                    parsedRecurring.add(
                        RecurringEntryEntity(
                            id = o.getLong("id"),
                            businessId = o.optLong("businessId", 1L),
                            title = o.optString("title", "Recurring Entry"),
                            entryKind = o.optString("entryKind", RecurringEntryKind.CASHBOOK.name),
                            partyId = o.optNullableLong("partyId")?.takeIf { it in validPartyIds },
                            type = o.optString("type", CashbookType.CASH_OUT.name),
                            amountPaise = amt,
                            category = o.optString("category", "General"),
                            paymentMethod = o.optString("paymentMethod", "CASH"),
                            description = o.optString("description", ""),
                            frequency = o.optString("frequency", RecurringFrequency.MONTHLY.name),
                            nextDueMillis = o.optLong("nextDueMillis", now),
                            lastLoggedMillis = o.optNullableLong("lastLoggedMillis"),
                            isActive = o.optBoolean("isActive", true),
                            createdAt = o.optLong("createdAt", now),
                            updatedAt = o.optLong("updatedAt", now)
                        )
                    )
                }
            }

            db.withTransaction {
                db.transactionDao().deleteAllTransactions()
                db.invoiceDao().deleteAllInvoices()
                db.inventoryDao().deleteAllMovements()
                db.inventoryDao().deleteAllProducts()
                db.communicationLogDao().deleteAllLogs()
                db.auditLogDao().deleteAllLogs()
                db.cashbookDao().deleteAllEntries()
                db.recurringEntryDao().deleteAll()
                db.partyDao().deleteAllParties()
                db.businessDao().deleteAllBusinesses()

                parsedBusinesses.forEach { db.businessDao().insertBusiness(it) }
                parsedParties.forEach { db.partyDao().insertParty(it) }
                parsedTxns.forEach { db.transactionDao().insertTransaction(it) }
                parsedProducts.forEach { db.inventoryDao().insertProduct(it) }
                parsedMovements.forEach { db.inventoryDao().insertMovement(it) }
                parsedInvoices.forEach { db.invoiceDao().insertInvoice(it) }
                if (parsedInvoiceItems.isNotEmpty()) db.invoiceDao().insertItems(parsedInvoiceItems)
                parsedCommLogs.forEach { db.communicationLogDao().insertLog(it) }
                parsedAuditLogs.forEach { db.auditLogDao().insertLog(it) }
                parsedCashbook.forEach { db.cashbookDao().insertEntry(it) }
                parsedRecurring.forEach { db.recurringEntryDao().insert(it) }

                db.auditLogDao().insertLog(
                    AuditLogEntity(
                        entityType = "BACKUP", entityId = 0L, action = "BACKUP_RESTORE",
                        summary = "Restored verified backup: ${parsedParties.size} parties, ${parsedTxns.size} txns, ${parsedInvoices.size} invoices, ${parsedProducts.size} products"
                    )
                )
            }

            RestoreResult(
                success = true,
                partiesRestored = parsedParties.size,
                transactionsRestored = parsedTxns.size,
                invoicesRestored = parsedInvoices.size,
                productsRestored = parsedProducts.size,
                message = "Backup verified and restored successfully."
            )
        } catch (e: Exception) {
            RestoreResult(false, 0, 0, 0, 0, "Restore rolled back due to error: ${e.message}")
        }
    }

    suspend fun exportLedgerToCsvFile(
        fromMillis: Long? = null,
        toMillis: Long? = null,
        partyIdFilter: Long? = null,
        businessId: Long = 1L
    ): File {
        val parties = db.partyDao().getAllPartiesOnce().filter { it.businessId == businessId }.associateBy { it.id }
        val txns = db.transactionDao().getAllTransactionsOnce()
            .filter { !it.isDeleted && it.partyId in parties }
            .filter { partyIdFilter == null || it.partyId == partyIdFilter }
            .filter { (fromMillis == null || it.timestamp >= fromMillis) && (toMillis == null || it.timestamp <= toMillis) }
            .sortedBy { it.timestamp }

        val sb = StringBuilder()
        sb.appendLine("Date,Customer Name,Mobile,Party Type,Transaction Type,You Gave (INR),You Got (INR),Payment Method,Reference,Description,Note")
        for (t in txns) {
            val party = parties[t.partyId]
            val gave = if (t.type == TransactionType.YOU_GAVE.name) MoneyUtils.paiseToPlainRupees(t.amountPaise) else ""
            val got = if (t.type == TransactionType.YOU_GOT.name) MoneyUtils.paiseToPlainRupees(t.amountPaise) else ""
            sb.appendLine(
                listOf(
                    DateUtils.formatDateTime(t.timestamp),
                    party?.name ?: "Party #${t.partyId}",
                    party?.phone ?: "",
                    party?.type ?: "CUSTOMER",
                    if (t.type == TransactionType.YOU_GAVE.name) "You Gave" else "You Got",
                    gave, got, t.paymentMethod, t.referenceNumber, t.description, t.note
                ).joinToString(",") { csvEscape(it) }
            )
        }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "ApnaHisaab_Ledger_${DateUtils.formatFileTimestamp()}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    suspend fun exportCashbookToCsvFile(
        fromMillis: Long? = null,
        toMillis: Long? = null,
        businessId: Long = 1L
    ): File {
        val entries = db.cashbookDao().getAllEntriesOnce()
            .filter { !it.isDeleted && it.businessId == businessId }
            .filter { (fromMillis == null || it.timestamp >= fromMillis) && (toMillis == null || it.timestamp <= toMillis) }
            .sortedBy { it.timestamp }

        val sb = StringBuilder()
        sb.appendLine("Date,Type,Cash In (INR),Cash Out (INR),Category,Payment Mode,Description")
        for (e in entries) {
            val cashIn = if (e.type == CashbookType.CASH_IN.name) MoneyUtils.paiseToPlainRupees(e.amountPaise) else ""
            val cashOut = if (e.type == CashbookType.CASH_OUT.name) MoneyUtils.paiseToPlainRupees(e.amountPaise) else ""
            sb.appendLine(
                listOf(
                    DateUtils.formatDateTime(e.timestamp),
                    if (e.type == CashbookType.CASH_IN.name) "Cash In" else "Cash Out",
                    cashIn,
                    cashOut,
                    e.category,
                    e.paymentMethod,
                    e.description
                ).joinToString(",") { csvEscape(it) }
            )
        }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "ApnaHisaab_Cashbook_${DateUtils.formatFileTimestamp()}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    suspend fun exportGstSummaryToCsvFile(
        fromMillis: Long? = null,
        toMillis: Long? = null,
        businessId: Long = 1L
    ): File {
        val invoices = db.invoiceDao().getAllInvoicesOnce()
            .filter { it.isGst && it.businessId == businessId }
            .filter { (fromMillis == null || it.issueDate >= fromMillis) && (toMillis == null || it.issueDate <= toMillis) }
            .sortedBy { it.issueDate }
        val itemsByInvoice = db.invoiceDao().getAllInvoiceItemsOnce().groupBy { it.invoiceId }

        val sb = StringBuilder()
        sb.appendLine("Invoice No,Date,Doc Type,Segment,Customer,Customer GSTIN,Supply Type,HSN/SAC,Taxable Value (INR),CGST (INR),SGST (INR),IGST (INR),Total Tax (INR),Discount (INR),Grand Total (INR),Status")
        var b2bTaxable = 0L; var b2bTax = 0L; var b2bCount = 0
        var b2cTaxable = 0L; var b2cTax = 0L; var b2cCount = 0
        val slabTaxable = sortedMapOf<Int, Long>()
        val slabTax = sortedMapOf<Int, Long>()

        for (inv in invoices) {
            val invItems = itemsByInvoice[inv.id].orEmpty()
            val hsnSummary = invItems
                .mapNotNull { it.hsnSacCode.trim().takeIf(String::isNotBlank) }
                .distinct()
                .joinToString(" | ")
            val isB2B = inv.customerGstin.trim().isNotBlank()
            val sign = if (inv.isCreditNote) -1L else 1L
            if (isB2B) {
                b2bCount++
                b2bTaxable += sign * inv.subtotalPaise
                b2bTax += sign * inv.taxPaise
            } else {
                b2cCount++
                b2cTaxable += sign * inv.subtotalPaise
                b2cTax += sign * inv.taxPaise
            }
            for (item in invItems) {
                val base = MoneyUtils.calculateLineBasePaise(item.quantityMilliUnits, item.unitPricePaise)
                val tax = MoneyUtils.calculateTaxPaise(base, item.taxRateBps)
                slabTaxable[item.taxRateBps] = (slabTaxable[item.taxRateBps] ?: 0L) + sign * base
                slabTax[item.taxRateBps] = (slabTax[item.taxRateBps] ?: 0L) + sign * tax
            }
            val cgstPaise = if (inv.isInterState) 0L else inv.taxPaise / 2L
            val sgstPaise = if (inv.isInterState) 0L else inv.taxPaise - cgstPaise
            val igstPaise = if (inv.isInterState) inv.taxPaise else 0L
            sb.appendLine(
                listOf(
                    inv.invoiceNumber,
                    DateUtils.formatShortDate(inv.issueDate),
                    if (inv.isCreditNote) "Credit Note (${inv.referenceInvoiceNumber})" else "Tax Invoice",
                    if (isB2B) "B2B" else "B2C",
                    inv.partyName,
                    inv.customerGstin,
                    if (inv.isInterState) "Inter-State (IGST)" else "Intra-State (CGST+SGST)",
                    hsnSummary,
                    MoneyUtils.paiseToPlainRupees(sign * inv.subtotalPaise),
                    MoneyUtils.paiseToPlainRupees(sign * cgstPaise),
                    MoneyUtils.paiseToPlainRupees(sign * sgstPaise),
                    MoneyUtils.paiseToPlainRupees(sign * igstPaise),
                    MoneyUtils.paiseToPlainRupees(sign * inv.taxPaise),
                    MoneyUtils.paiseToPlainRupees(sign * inv.discountPaise),
                    MoneyUtils.paiseToPlainRupees(sign * inv.grandTotalPaise),
                    inv.status
                ).joinToString(",") { csvEscape(it) }
            )
        }

        sb.appendLine()
        sb.appendLine("B2B / B2C Summary,Invoices,Taxable Value (INR),Total Tax (INR)")
        sb.appendLine(listOf("B2B (Registered GSTIN)", b2bCount.toString(), MoneyUtils.paiseToPlainRupees(b2bTaxable), MoneyUtils.paiseToPlainRupees(b2bTax)).joinToString(",") { csvEscape(it) })
        sb.appendLine(listOf("B2C (Unregistered)", b2cCount.toString(), MoneyUtils.paiseToPlainRupees(b2cTaxable), MoneyUtils.paiseToPlainRupees(b2cTax)).joinToString(",") { csvEscape(it) })

        sb.appendLine()
        sb.appendLine("GST Slab Summary,Taxable Value (INR),Total Tax (INR)")
        val orderedSlabs = (listOf(0, 500, 1200, 1800, 2800) + slabTaxable.keys).distinct().sorted()
        for (bps in orderedSlabs) {
            val base = slabTaxable[bps] ?: 0L
            val tax = slabTax[bps] ?: 0L
            if (base == 0L && tax == 0L && bps !in slabTaxable.keys) continue
            val pct = if (bps % 100 == 0) "${bps / 100}%" else "${bps / 100.0}%"
            sb.appendLine(listOf("GST $pct", MoneyUtils.paiseToPlainRupees(base), MoneyUtils.paiseToPlainRupees(tax)).joinToString(",") { csvEscape(it) })
        }

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "ApnaHisaab_GST_Summary_${DateUtils.formatFileTimestamp()}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        // Prevent CSV spreadsheet formula execution when opened in Excel / Google Sheets
        val neutralized = if (clean.isNotEmpty() && clean[0] in charArrayOf('=', '+', '-', '@', '\t')) {
            "'$clean"
        } else {
            clean
        }
        return if (neutralized.contains(",") || neutralized.contains("\"") || neutralized.startsWith("'")) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    private data class BackupSnapshot(
        val parties: List<PartyEntity>,
        val transactions: List<TransactionEntity>,
        val auditLogs: List<AuditLogEntity>,
        val commLogs: List<CommunicationLogEntity>,
        val invoices: List<InvoiceEntity>,
        val invoiceItems: List<InvoiceItemEntity>,
        val products: List<ProductEntity>,
        val movements: List<StockMovementEntity>,
        val cashbookEntries: List<CashbookEntryEntity>,
        val businesses: List<BusinessEntity>,
        val recurringEntries: List<RecurringEntryEntity>
    )

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)
}
