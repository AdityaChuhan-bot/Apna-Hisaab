package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupRestoreEngine
import com.example.data.local.AppSettings
import com.example.data.local.KhataProDatabase
import com.example.data.local.dao.PartyWithSummary
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.CashbookEntryEntity
import com.example.data.local.entity.CashbookType
import com.example.data.local.entity.InvoiceEntity
import com.example.data.local.entity.InvoiceItemEntity
import com.example.data.local.entity.PartyEntity
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.local.entity.RecurringEntryKind
import com.example.data.local.entity.RecurringFrequency
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.repository.LedgerRepository
import com.example.data.repository.ReceivablesAgingSummary
import com.example.data.repository.SaveTransactionResult
import com.example.util.ThermalPrinterHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewFeaturesTest {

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
        runBlocking { db.businessDao().insertBusiness(BusinessEntity(id = 1L, name = "My Business", isDefault = true)) }
        repository = LedgerRepository(db)
        backupEngine = BackupRestoreEngine(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `receivables aging buckets classify balances accurately`() {
        val now = 1_700_000_000_000L
        val day = 86_400_000L

        fun party(id: Long, dueAgeDays: Long, netBalance: Long): PartyWithSummary {
            val given = if (netBalance > 0) netBalance else 0L
            val received = if (netBalance < 0) -netBalance else 0L
            return PartyWithSummary(
                party = PartyEntity(
                    id = id,
                    name = "Party $id",
                    nextDueDate = now - dueAgeDays * day
                ),
                totalGivenPaise = given,
                totalReceivedPaise = received,
                transactionCount = 1,
                lastTransactionTimestamp = now - dueAgeDays * day
            )
        }

        val summary = ReceivablesAgingSummary.compute(
            parties = listOf(
                party(1, 5, 10_000L),    // 0-30
                party(2, 45, 20_000L),   // 31-60
                party(3, 75, 30_000L),   // 61-90
                party(4, 120, 40_000L),  // 90+
                party(5, 15, -50_000L),  // payable, ignored
                party(6, 10, 0L)         // settled, ignored
            ),
            nowMillis = now
        )

        assertEquals(10_000L, summary.bucket0To30Paise)
        assertEquals(1, summary.count0To30)
        assertEquals(20_000L, summary.bucket31To60Paise)
        assertEquals(1, summary.count31To60)
        assertEquals(30_000L, summary.bucket61To90Paise)
        assertEquals(1, summary.count61To90)
        assertEquals(40_000L, summary.bucket90PlusPaise)
        assertEquals(1, summary.count90Plus)
        assertEquals(100_000L, summary.totalReceivablePaise)
    }

    @Test
    fun `thermal receipt formats CGST SGST and IGST with HSN codes`() {
        val settings = AppSettings(
            businessName = "Apna Kirana",
            businessGstin = "27ABCDE1234F1Z5"
        )
        val item = InvoiceItemEntity(
            invoiceId = 1L,
            description = "Basmati Rice",
            hsnSacCode = "1006",
            quantityMilliUnits = 2_000L,
            unitPricePaise = 10_000L,
            taxRateBps = 1800,
            lineTotalPaise = 23_600L
        )
        val intraInvoice = InvoiceEntity(
            id = 1L,
            invoiceNumber = "INV-101",
            partyId = null,
            partyName = "Ramesh",
            isGst = true,
            isInterState = false,
            subtotalPaise = 20_000L,
            taxPaise = 3_600L,
            grandTotalPaise = 23_600L,
            paidAmountPaise = 10_000L
        )
        val intraText = ThermalPrinterHelper.formatInvoiceReceiptText(settings, intraInvoice, listOf(item), widthMm = 58)
        assertTrue(intraText.contains("[1006]"))
        assertTrue(intraText.contains("CGST"))
        assertTrue(intraText.contains("SGST"))
        assertFalse(intraText.contains("IGST"))
        assertTrue(intraText.contains("18"))

        val interInvoice = intraInvoice.copy(isInterState = true)
        val interText = ThermalPrinterHelper.formatInvoiceReceiptText(settings, interInvoice, listOf(item), widthMm = 80)
        assertTrue(interText.contains("IGST"))
        assertFalse(interText.contains("CGST"))

        val bytes = ThermalPrinterHelper.buildEscPosBytes(intraText)
        assertEquals(0x1B.toByte(), bytes[0])
        assertEquals(0x40.toByte(), bytes[1])
        assertEquals(0x1D.toByte(), bytes[bytes.size - 4])
    }

    @Test
    fun `recycle bin supports soft delete restore permanent delete and empty trash`() = runBlocking {
        val partyId = repository.saveParty(PartyEntity(name = "Suresh"))
        val txnResult = repository.addTransaction(
            TransactionEntity(
                partyId = partyId,
                type = TransactionType.YOU_GAVE.name,
                amountPaise = 50_000L,
                paymentMethod = PaymentMethod.CASH.name
            )
        ) as SaveTransactionResult.Success
        val txnId = txnResult.transactionId
        val cbId = repository.saveCashbookEntry(
            CashbookEntryEntity(
                type = CashbookType.CASH_IN.name,
                amountPaise = 12_000L,
                category = "Sales"
            )
        )

        repository.softDeleteTransaction(txnId)
        repository.softDeleteCashbookEntry(cbId)

        assertEquals(1, repository.observeDeletedTransactions().first().size)
        assertEquals(1, repository.observeDeletedCashbookEntries().first().size)

        repository.undoDeleteTransaction(txnId)
        assertEquals(0, repository.observeDeletedTransactions().first().size)

        repository.softDeleteTransaction(txnId)
        repository.emptyTrash()
        assertEquals(0, repository.observeDeletedTransactions().first().size)
        assertEquals(0, repository.observeDeletedCashbookEntries().first().size)
    }

    @Test
    fun `business books recurring entries credit limits and GST CSV export work end to end`() = runBlocking {
        val partyId = repository.saveParty(PartyEntity(name = "Mohan"))
        repository.updatePartyCreditLimit(partyId, 250_000L)
        assertEquals(250_000L, db.partyDao().getPartyById(partyId)?.creditLimitPaise)

        // Multi-business CRUD
        val bId = repository.saveBusiness(BusinessEntity(name = "Branch 2", gstin = "29ABCDE1234F1Z2"))
        assertTrue(repository.observeBusinesses().first().any { it.id == bId && it.name == "Branch 2" })
        repository.deleteBusiness(bId)
        assertFalse(repository.observeBusinesses().first().any { it.id == bId })

        // Recurring entry log & skip
        val startDue = System.currentTimeMillis() + 86_400_000L
        val recId = repository.saveRecurringEntry(
            RecurringEntryEntity(
                title = "Shop Rent",
                entryKind = RecurringEntryKind.CASHBOOK.name,
                type = CashbookType.CASH_OUT.name,
                amountPaise = 1_500_000L,
                category = "Rent",
                frequency = RecurringFrequency.WEEKLY.name,
                nextDueMillis = startDue
            )
        )
        assertTrue(repository.logRecurringEntryNow(recId))
        val afterLog = db.recurringEntryDao().getById(recId)!!
        assertEquals(startDue + 7L * 86_400_000L, afterLog.nextDueMillis)
        assertEquals(1, db.cashbookDao().getAllEntriesOnce().size)

        repository.skipRecurringEntry(recId)
        val afterSkip = db.recurringEntryDao().getById(recId)!!
        assertEquals(startDue + 14L * 86_400_000L, afterSkip.nextDueMillis)
        assertEquals(1, db.cashbookDao().getAllEntriesOnce().size)

        // GST Summary CSV export
        repository.saveInvoice(
            invoice = InvoiceEntity(
                invoiceNumber = "GST-001",
                partyId = null,
                partyName = "Anita",
                isGst = true,
                isInterState = false,
                customerGstin = "27AABCU9603R1ZM"
            ),
            items = listOf(
                InvoiceItemEntity(
                    invoiceId = 0L,
                    description = "Steel Bolt",
                    hsnSacCode = "7318",
                    quantityMilliUnits = 1_000L,
                    unitPricePaise = 10_000L,
                    taxRateBps = 1800
                )
            ),
            linkUnpaidToLedger = false
        )
        val csvFile = backupEngine.exportGstSummaryToCsvFile()
        val csv = csvFile.readText()
        assertTrue(csv.contains("CGST"))
        assertTrue(csv.contains("SGST"))
        assertTrue(csv.contains("GST-001"))
        assertTrue(csv.contains("7318"))
        assertTrue(csv.contains(",9,9,0,18,0,118,"))
    }
}
