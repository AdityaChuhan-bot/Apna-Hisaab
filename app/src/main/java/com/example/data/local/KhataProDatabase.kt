package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AuditLogDao
import com.example.data.local.dao.BusinessDao
import com.example.data.local.dao.CashbookDao
import com.example.data.local.dao.CommunicationLogDao
import com.example.data.local.dao.InventoryDao
import com.example.data.local.dao.InvoiceDao
import com.example.data.local.dao.PartyDao
import com.example.data.local.dao.RecurringEntryDao
import com.example.data.local.dao.TransactionDao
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

@Database(
    entities = [
        PartyEntity::class,
        TransactionEntity::class,
        AuditLogEntity::class,
        CommunicationLogEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        ProductEntity::class,
        StockMovementEntity::class,
        CashbookEntryEntity::class,
        BusinessEntity::class,
        RecurringEntryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class KhataProDatabase : RoomDatabase() {
    abstract fun partyDao(): PartyDao
    abstract fun transactionDao(): TransactionDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun communicationLogDao(): CommunicationLogDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun cashbookDao(): CashbookDao
    abstract fun businessDao(): BusinessDao
    abstract fun recurringEntryDao(): RecurringEntryDao

    companion object {
        const val DATABASE_NAME = "khatapro_ledger.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE parties ADD COLUMN nextDueDate INTEGER DEFAULT NULL")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cashbook_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `isDeleted` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cashbook_entries_timestamp` ON `cashbook_entries` (`timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cashbook_entries_type` ON `cashbook_entries` (`type`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cashbook_entries_isDeleted` ON `cashbook_entries` (`isDeleted`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `businesses` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `gstin` TEXT NOT NULL,
                        `upiId` TEXT NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT OR IGNORE INTO `businesses` (`id`, `name`, `ownerName`, `phone`, `address`, `gstin`, `upiId`, `isDefault`, `createdAt`, `updatedAt`) VALUES (1, 'My Business', '', '', '', '', '', 1, $now, $now)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `businessId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `entryKind` TEXT NOT NULL,
                        `partyId` INTEGER,
                        `type` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `frequency` TEXT NOT NULL,
                        `nextDueMillis` INTEGER NOT NULL,
                        `lastLoggedMillis` INTEGER,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_entries_businessId` ON `recurring_entries` (`businessId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_entries_nextDueMillis` ON `recurring_entries` (`nextDueMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_entries_isActive` ON `recurring_entries` (`isActive`)")

                db.execSQL("ALTER TABLE `parties` ADD COLUMN `businessId` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `parties` ADD COLUMN `creditLimitPaise` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_parties_businessId` ON `parties` (`businessId`)")

                db.execSQL("ALTER TABLE `invoices` ADD COLUMN `businessId` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `invoices` ADD COLUMN `isInterState` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_invoices_businessId` ON `invoices` (`businessId`)")

                db.execSQL("ALTER TABLE `invoice_items` ADD COLUMN `hsnSacCode` TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE `products` ADD COLUMN `businessId` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_products_businessId` ON `products` (`businessId`)")

                db.execSQL("ALTER TABLE `cashbook_entries` ADD COLUMN `businessId` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cashbook_entries_businessId` ON `cashbook_entries` (`businessId`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `parties` ADD COLUMN `reminderSnoozedUntilMillis` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `parties` ADD COLUMN `promisedPayDateMillis` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `invoices` ADD COLUMN `isCreditNote` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `invoices` ADD COLUMN `referenceInvoiceNumber` TEXT NOT NULL DEFAULT ''")
            }
        }

        private val seedCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                val now = System.currentTimeMillis()
                db.execSQL(
                    "INSERT OR IGNORE INTO `businesses` (`id`, `name`, `ownerName`, `phone`, `address`, `gstin`, `upiId`, `isDefault`, `createdAt`, `updatedAt`) VALUES (1, 'My Business', '', '', '', '', '', 1, $now, $now)"
                )
            }
        }

        @Volatile
        private var INSTANCE: KhataProDatabase? = null

        fun getInstance(context: Context): KhataProDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KhataProDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(seedCallback)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}


