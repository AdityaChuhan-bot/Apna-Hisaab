package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupRestoreEngine
import com.example.data.local.KhataProDatabase
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.CashbookEntryEntity
import com.example.data.local.entity.CashbookType
import com.example.data.local.entity.InvoiceEntity
import com.example.data.local.entity.InvoiceItemEntity
import com.example.data.local.entity.InvoiceStatus
import com.example.data.local.entity.PartyEntity
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.local.entity.RecurringEntryKind
import com.example.data.local.entity.RecurringFrequency
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.repository.LedgerRepository
import com.example.data.repository.SaveTransactionResult
import com.example.util.VoiceEntryHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EnhancementsTest {

    private lateinit var context: Context
    private lateinit var db: KhataProDatabase
    private lateinit var repository: LedgerRepository
    private lateinit var backupEngine: BackupRestoreEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, KhataProDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LedgerRepository(db)
        backupEngine = BackupRestoreEngine(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `per-business isolation filters parties transactions invoices products cashbook and recurring`() = runBlocking {
        val biz1Id = repository.saveBusiness(BusinessEntity(name = "Main Shop", isDefault = true))
        val biz2Id = repository.saveBusiness(BusinessEntity(name = "Second Shop"))

        val p1 = repository.saveParty(PartyEntity(name = "Shop 1 Customer", businessId = biz1Id))
        val p2 = repository.saveParty(PartyEntity(name = "Shop 2 Customer", businessId = biz2Id))

        repository.addTransaction(
            TransactionEntity(partyId = p1, type = TransactionType.YOU_GAVE.name, amountPaise = 10_000L)
        )
        repository.addTransaction(
            TransactionEntity(partyId = p2, type = TransactionType.YOU_GAVE.name, amountPaise = 25_000L)
        )

        repository.saveInvoice(
            invoice = InvoiceEntity(invoiceNumber = "INV-1", partyId = p1, partyName = "Shop 1 Customer", businessId = biz1Id),
            items = listOf(InvoiceItemEntity(invoiceId = 0L, description = "Rice", quantityMilliUnits = 1_000L, unitPricePaise = 10_000L)),
            linkUnpaidToLedger = false
        )
        repository.saveInvoice(
            invoice = InvoiceEntity(invoiceNumber = "INV-2", partyId = p2, partyName = "Shop 2 Customer", businessId = biz2Id),
            items = listOf(InvoiceItemEntity(invoiceId = 0L, description = "Sugar", quantityMilliUnits = 1_000L, unitPricePaise = 5_000L)),
            linkUnpaidToLedger = false
        )

        repository.saveProduct(ProductEntity(name = "Oil", sellingPricePaise = 15_000L, businessId = biz1Id))
        repository.saveProduct(ProductEntity(name = "Tea", sellingPricePaise = 20_000L, businessId = biz2Id))

        repository.saveCashbookEntry(
            CashbookEntryEntity(type = CashbookType.CASH_IN.name, amountPaise = 5_000L, category = "Sales", businessId = biz1Id)
        )
        repository.saveCashbookEntry(
            CashbookEntryEntity(type = CashbookType.CASH_IN.name, amountPaise = 9_000L, category = "Sales", businessId = biz2Id)
        )

        val due = System.currentTimeMillis() + 86_400_000L
        repository.saveRecurringEntry(
            RecurringEntryEntity(
                title = "Rent 1", entryKind = RecurringEntryKind.CASHBOOK.name, type = CashbookType.CASH_OUT.name,
                amountPaise = 100_000L, frequency = RecurringFrequency.MONTHLY.name, nextDueMillis = due, businessId = biz1Id
            )
        )
        repository.saveRecurringEntry(
            RecurringEntryEntity(
                title = "Rent 2", entryKind = RecurringEntryKind.CASHBOOK.name, type = CashbookType.CASH_OUT.name,
                amountPaise = 200_000L, frequency = RecurringFrequency.MONTHLY.name, nextDueMillis = due, businessId = biz2Id
            )
        )

        assertEquals(listOf("Shop 1 Customer"), repository.observeActiveParties(businessId = biz1Id).first().map { it.party.name })
        assertEquals(listOf("Shop 2 Customer"), repository.observeActiveParties(businessId = biz2Id).first().map { it.party.name })

        assertEquals(1, repository.observeAllTransactions(businessId = biz1Id).first().size)
        assertEquals(25_000L, repository.observeAllTransactions(businessId = biz2Id).first().single().transaction.amountPaise)

        assertEquals(listOf("INV-1"), repository.observeAllInvoices(businessId = biz1Id).first().map { it.invoiceNumber })
        assertEquals(listOf("INV-2"), repository.observeAllInvoices(businessId = biz2Id).first().map { it.invoiceNumber })

        assertEquals(listOf("Oil"), repository.observeAllProducts(businessId = biz1Id).first().map { it.name })
        assertEquals(listOf("Tea"), repository.observeAllProducts(businessId = biz2Id).first().map { it.name })

        assertEquals(5_000L, repository.observeCashbookEntries(businessId = biz1Id).first().single().amountPaise)
        assertEquals(9_000L, repository.observeCashbookEntries(businessId = biz2Id).first().single().amountPaise)

        assertEquals(listOf("Rent 1"), repository.observeRecurringEntries(businessId = biz1Id).first().map { it.title })
        assertEquals(listOf("Rent 2"), repository.observeRecurringEntries(businessId = biz2Id).first().map { it.title })
    }

    @Test
    fun `invoice numbering respects custom prefix and financial year reset`() = runBlocking {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val fyStart = if (month >= Calendar.APRIL) year else year - 1
        val fyEndShort = ((fyStart + 1) % 100).toString().padStart(2, '0')
        val fyTag = "$fyStart-$fyEndShort"

        val invFy = repository.generateNextInvoiceNumber(prefixBase = "SHP", resetByFinancialYear = true)
        assertEquals("SHP-$fyTag-0001", invFy)

        val invYear = repository.generateNextInvoiceNumber(prefixBase = "bill", resetByFinancialYear = false)
        assertEquals("BILL-$year-0001", invYear)

        val cn = repository.generateNextInvoiceNumber(prefixBase = "CN", resetByFinancialYear = false, isCreditNote = true)
        assertTrue(cn.startsWith("CN-"))
    }

    @Test
    fun `recordInvoicePayment updates status to PARTIAL then PAID and logs YOU_GOT transaction`() = runBlocking {
        val partyId = repository.saveParty(PartyEntity(name = "Ramesh"))
        val invoiceId = repository.saveInvoice(
            invoice = InvoiceEntity(
                invoiceNumber = "INV-PAY-1",
                partyId = partyId,
                partyName = "Ramesh",
                isGst = false,
                paidAmountPaise = 0L
            ),
            items = listOf(
                InvoiceItemEntity(invoiceId = 0L, description = "Cement", quantityMilliUnits = 2_000L, unitPricePaise = 40_000L)
            ),
            linkUnpaidToLedger = true
        )

        val afterPartial = repository.recordInvoicePayment(invoiceId, 30_000L, PaymentMethod.UPI, "First installment")
        assertEquals(30_000L, afterPartial.paidAmountPaise)
        assertEquals(InvoiceStatus.PARTIAL.name, afterPartial.status)

        val afterFull = repository.recordInvoicePayment(invoiceId, 50_000L, PaymentMethod.CASH, "Final payment")
        assertEquals(80_000L, afterFull.paidAmountPaise)
        assertEquals(InvoiceStatus.PAID.name, afterFull.status)

        val partySummary = repository.observeActiveParties().first().single { it.party.id == partyId }
        assertEquals(0L, partySummary.netBalancePaise)
    }

    @Test
    fun `createCreditNoteFromInvoice restores product stock and links reference invoice`() = runBlocking {
        val productId = repository.saveProduct(
            ProductEntity(name = "Paint Can", sellingPricePaise = 50_000L, purchasePricePaise = 35_000L, availableQtyMilliUnits = 10_000L)
        )
        val partyId = repository.saveParty(PartyEntity(name = "Deepak"))
        val invId = repository.saveInvoice(
            invoice = InvoiceEntity(
                invoiceNumber = "INV-SR-1",
                partyId = partyId,
                partyName = "Deepak",
                isGst = true,
                paidAmountPaise = 0L
            ),
            items = listOf(
                InvoiceItemEntity(
                    invoiceId = 0L,
                    productId = productId,
                    description = "Paint Can",
                    quantityMilliUnits = 3_000L,
                    unitPricePaise = 50_000L,
                    taxRateBps = 1800
                )
            ),
            linkUnpaidToLedger = true
        )

        assertEquals(7_000L, db.inventoryDao().getProductById(productId)?.availableQtyMilliUnits)

        val cnId = repository.createCreditNoteFromInvoice(invId, reasonNote = "Damaged cans returned")
        val cn = db.invoiceDao().getInvoiceById(cnId)!!
        assertTrue(cn.isCreditNote)
        assertEquals("INV-SR-1", cn.referenceInvoiceNumber)
        assertEquals(10_000L, db.inventoryDao().getProductById(productId)?.availableQtyMilliUnits)
    }

    @Test
    fun `slab-wise GST CSV includes B2B B2C slabs and negates credit notes`() = runBlocking {
        val b2bId = repository.saveInvoice(
            invoice = InvoiceEntity(
                invoiceNumber = "B2B-1",
                partyId = null,
                partyName = "Acme Corp",
                isGst = true,
                isInterState = false,
                customerGstin = "27AABCU9603R1ZM"
            ),
            items = listOf(
                InvoiceItemEntity(invoiceId = 0L, description = "Steel", hsnSacCode = "7318", quantityMilliUnits = 1_000L, unitPricePaise = 100_000L, taxRateBps = 1800)
            ),
            linkUnpaidToLedger = false
        )
        repository.saveInvoice(
            invoice = InvoiceEntity(
                invoiceNumber = "B2C-1",
                partyId = null,
                partyName = "Walk-in",
                isGst = true,
                isInterState = false,
                customerGstin = ""
            ),
            items = listOf(
                InvoiceItemEntity(invoiceId = 0L, description = "Sugar", hsnSacCode = "1701", quantityMilliUnits = 1_000L, unitPricePaise = 20_000L, taxRateBps = 500)
            ),
            linkUnpaidToLedger = false
        )
        repository.createCreditNoteFromInvoice(b2bId, reasonNote = "Partial return")

        val csv = backupEngine.exportGstSummaryToCsvFile().readText()
        assertTrue(csv.contains("Doc Type,Segment"))
        assertTrue(csv.contains("B2B"))
        assertTrue(csv.contains("B2C"))
        assertTrue(csv.contains("Credit Note (B2B-1)"))
        assertTrue(csv.contains("B2B / B2C Summary"))
        assertTrue(csv.contains("GST Slab Summary"))
        assertTrue(csv.contains("GST 5%"))
        assertTrue(csv.contains("GST 18%"))
    }

    @Test
    fun `reminder snooze and promise to pay dates persist on party`() = runBlocking {
        val partyId = repository.saveParty(PartyEntity(name = "Kiran"))
        val snoozeUntil = System.currentTimeMillis() + 3 * 86_400_000L
        val promisedDate = System.currentTimeMillis() + 7 * 86_400_000L

        repository.updatePartyReminderSnooze(partyId, snoozeUntil)
        repository.updatePartyPromisedPayDate(partyId, promisedDate)

        val saved = db.partyDao().getPartyById(partyId)!!
        assertEquals(snoozeUntil, saved.reminderSnoozedUntilMillis)
        assertEquals(promisedDate, saved.promisedPayDateMillis)

        repository.updatePartyReminderSnooze(partyId, null)
        repository.updatePartyPromisedPayDate(partyId, null)
        val cleared = db.partyDao().getPartyById(partyId)!!
        assertNull(cleared.reminderSnoozedUntilMillis)
        assertNull(cleared.promisedPayDateMillis)
    }

    @Test
    fun `backup stale helper and manual backup rotation enforce 14-day threshold and cap of 10`() = runBlocking {
        val now = 1_750_000_000_000L
        assertTrue(BackupRestoreEngine.isBackupStale(0L, now))
        assertFalse(BackupRestoreEngine.isBackupStale(now - 5L * 86_400_000L, now))
        assertTrue(BackupRestoreEngine.isBackupStale(now - 14L * 86_400_000L, now))

        val dir = File(context.filesDir, "backups").apply {
            deleteRecursively()
            mkdirs()
        }
        repeat(12) { idx ->
            val file = backupEngine.createLocalBackupFile(passphrase = null)
            file.setLastModified(now + idx * 1_000L)
        }
        val remainingManual = dir.listFiles { f -> f.name.startsWith("apnahisaab_backup_") && f.name.endsWith(".json") }.orEmpty()
        assertTrue("Expected <= ${BackupRestoreEngine.MAX_MANUAL_BACKUPS} manual backups, got ${remainingManual.size}", remainingManual.size <= BackupRestoreEngine.MAX_MANUAL_BACKUPS)
    }

    @Test
    fun `voice entry helper parses spoken amount and note`() {
        val p1 = VoiceEntryHelper.parseSpokenEntry("Rs 1,250.50 milk delivery")
        assertEquals("1250.50", p1.amountText)
        assertEquals("milk delivery", p1.noteText)

        val p2 = VoiceEntryHelper.parseSpokenEntry("₹ 500 tea")
        assertEquals("500", p2.amountText)
        assertEquals("tea", p2.noteText)

        val p3 = VoiceEntryHelper.parseSpokenEntry("advance payment from sharma")
        assertNull(p3.amountText)
        assertEquals("advance payment from sharma", p3.noteText)
    }

    @Test
    fun `migrations 2 to 3 and 3 to 4 preserve existing rows and add new columns`() {
        val dbName = "migration_test_${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE parties (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, phone TEXT NOT NULL DEFAULT '', type TEXT NOT NULL DEFAULT 'CUSTOMER', nextDueDate INTEGER, isArchived INTEGER NOT NULL DEFAULT 0)")
                        db.execSQL("CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, partyId INTEGER NOT NULL, type TEXT NOT NULL, amountPaise INTEGER NOT NULL, isDeleted INTEGER NOT NULL DEFAULT 0)")
                        db.execSQL("CREATE TABLE cashbook_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, type TEXT NOT NULL, amountPaise INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE invoices (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, invoiceNumber TEXT NOT NULL, isGst INTEGER NOT NULL DEFAULT 1)")
                        db.execSQL("CREATE TABLE invoice_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, invoiceId INTEGER NOT NULL, description TEXT NOT NULL)")
                        db.execSQL("CREATE TABLE products (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)")
                        db.execSQL("INSERT INTO parties (id, name, phone) VALUES (1, 'Legacy Customer', '9876543210')")
                        db.execSQL("INSERT INTO invoices (id, invoiceNumber, isGst) VALUES (1, 'OLD-001', 1)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqlDb = helper.writableDatabase
        try {
            KhataProDatabase.MIGRATION_2_3.migrate(sqlDb)
            KhataProDatabase.MIGRATION_3_4.migrate(sqlDb)

            sqlDb.query("SELECT name, businessId, creditLimitPaise, reminderSnoozedUntilMillis, promisedPayDateMillis FROM parties WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Legacy Customer", c.getString(0))
                assertEquals(1L, c.getLong(1))
                assertEquals(0L, c.getLong(2))
                assertTrue(c.isNull(3))
                assertTrue(c.isNull(4))
            }
            sqlDb.query("SELECT invoiceNumber, businessId, isCreditNote, referenceInvoiceNumber FROM invoices WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("OLD-001", c.getString(0))
                assertEquals(1L, c.getLong(1))
                assertEquals(0, c.getInt(2))
                assertEquals("", c.getString(3))
            }
            sqlDb.query("SELECT name FROM businesses WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("My Business", c.getString(0))
            }
        } finally {
            sqlDb.close()
            helper.close()
            context.deleteDatabase(dbName)
        }
    }
}
