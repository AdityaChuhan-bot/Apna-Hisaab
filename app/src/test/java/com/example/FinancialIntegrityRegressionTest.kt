package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupRestoreEngine
import com.example.data.local.KhataProDatabase
import com.example.data.local.entity.*
import com.example.data.repository.LedgerRepository
import com.example.data.repository.SaveTransactionResult
import com.example.util.MoneyUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FinancialIntegrityRegressionTest {
    private lateinit var db: KhataProDatabase
    private lateinit var repo: LedgerRepository
    private lateinit var context: Context

    @Before fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, KhataProDatabase::class.java)
            .allowMainThreadQueries().build()
        runBlocking { db.businessDao().insertBusiness(BusinessEntity(id = 1L, name = "My Business", isDefault = true)) }
        repo = LedgerRepository(db)
    }
    @After fun close() { db.close() }

    @Test fun `emptying one recycle bin and exporting one ledger never affects another book`(): Unit = runBlocking {
        val second = repo.saveBusiness(BusinessEntity(name = "Second"))
        val one = repo.saveParty(PartyEntity(name = "Same Name", phone = "9876543210"))
        val two = repo.saveParty(PartyEntity(name = "Same Name", phone = "9876543210", businessId = second))
        val id1 = (repo.addTransaction(TransactionEntity(partyId = one, type = TransactionType.YOU_GAVE.name, amountPaise = 1234L, note = "FIRST-SAFE")) as SaveTransactionResult.Success).transactionId
        val id2 = (repo.addTransaction(TransactionEntity(partyId = two, type = TransactionType.YOU_GAVE.name, amountPaise = 5678L, note = "SECOND-PRIVATE")) as SaveTransactionResult.Success).transactionId
        val cash1 = repo.saveCashbookEntry(CashbookEntryEntity(type = CashbookType.CASH_IN.name, amountPaise = 1234L, description = "FIRST-CASH"))
        val cash2 = repo.saveCashbookEntry(CashbookEntryEntity(type = CashbookType.CASH_IN.name, amountPaise = 5678L, description = "SECOND-CASH", businessId = second))
        val exports = BackupRestoreEngine(context, db)
        val ledger = exports.exportLedgerToCsvFile(businessId = second).readText()
        assertTrue(ledger.contains("SECOND-PRIVATE"))
        assertFalse(ledger.contains("FIRST-SAFE"))
        val cash = exports.exportCashbookToCsvFile(businessId = second).readText()
        assertTrue(cash.contains("SECOND-CASH"))
        assertFalse(cash.contains("FIRST-CASH"))
        repo.softDeleteTransaction(id1)
        repo.softDeleteTransaction(id2)
        repo.softDeleteCashbookEntry(cash1)
        repo.softDeleteCashbookEntry(cash2)
        repo.emptyTrash(1L)
        assertNull(db.transactionDao().getById(id1))
        assertNotNull(db.transactionDao().getById(id2))
        assertNull(db.cashbookDao().getById(cash1))
        assertNotNull(db.cashbookDao().getById(cash2))
        assertTrue(runCatching { repo.deleteBusiness(second) }.isFailure)
        assertNotNull(db.businessDao().getBusinessById(second))
    }

    @Test fun `stock edit delete and oversell are atomic and movements reconcile`(): Unit = runBlocking {
        val p = repo.saveProduct(ProductEntity(name = "Rice", availableQtyMilliUnits = 10_000L))
        val invoice = InvoiceEntity(invoiceNumber = "STOCK", partyId = null, partyName = "Walk-in")
        fun item(q: Long) = InvoiceItemEntity(invoiceId = 0L, productId = p, description = "Rice", quantityMilliUnits = q, unitPricePaise = 100L)
        val id = repo.saveInvoice(invoice, listOf(item(4_000L)), false)
        assertEquals(6_000L, db.inventoryDao().getProductById(p)!!.availableQtyMilliUnits)
        repo.saveInvoice(invoice.copy(id = id), listOf(item(7_000L)), false)
        assertEquals(3_000L, db.inventoryDao().getProductById(p)!!.availableQtyMilliUnits)
        assertTrue(runCatching { repo.saveInvoice(invoice.copy(id = id), listOf(item(11_000L)), false) }.isFailure)
        assertEquals(7_000L, db.invoiceDao().getItemsForInvoice(id).single().quantityMilliUnits)
        assertEquals(3_000L, db.inventoryDao().getProductById(p)!!.availableQtyMilliUnits)
        assertTrue(runCatching { repo.adjustStock(p, StockMovementType.SALE, 4_000L, 100L, "oversell") }.isFailure)
        repo.deleteInvoice(id)
        assertEquals(10_000L, db.inventoryDao().getProductById(p)!!.availableQtyMilliUnits)
        assertEquals(0L, db.inventoryDao().getMovementsForInvoice(id).sumOf { it.deltaMilliUnits })
    }

    @Test fun `deleted catalog product survives historical invoice notes edit without new stock links`(): Unit = runBlocking {
        val product = repo.saveProduct(ProductEntity(name = "Retired", availableQtyMilliUnits = 5000L))
        val otherBook = repo.saveBusiness(BusinessEntity(name = "Other book"))
        val foreignProduct = repo.saveProduct(ProductEntity(name = "Foreign", businessId = otherBook))
        val invoice = InvoiceEntity(invoiceNumber = "HISTORY", partyId = null, partyName = "Buyer", isGst = true)
        val item = InvoiceItemEntity(invoiceId = 0L, productId = product, description = "Retired", hsnSacCode = "1234",
            quantityMilliUnits = 2000L, unitPricePaise = 1250L, taxRateBps = 1250)
        val id = repo.saveInvoice(invoice, listOf(item), false)
        val before = repo.getInvoiceWithItems(id)!!
        repo.deleteProduct(product)
        assertNull(db.inventoryDao().getProductById(product))
        assertTrue(db.inventoryDao().getMovementsForInvoice(id).isEmpty())
        assertTrue(runCatching {
            repo.saveInvoice(invoice.copy(invoiceNumber = "MISSING"), listOf(item), false)
        }.isFailure)
        assertTrue(runCatching {
            repo.saveInvoice(before.invoice, listOf(item.copy(productId = foreignProduct)), false)
        }.isFailure)
        assertTrue(runCatching {
            repo.saveInvoice(before.invoice, listOf(item.copy(productId = Long.MAX_VALUE)), false)
        }.isFailure)
        repo.saveInvoice(before.invoice.copy(notes = "Historical invoice"), before.items, false)
        val after = repo.getInvoiceWithItems(id)!!
        assertEquals("Historical invoice", after.invoice.notes)
        assertEquals(before.invoice.grandTotalPaise, after.invoice.grandTotalPaise)
        assertEquals(before.invoice.taxPaise, after.invoice.taxPaise)
        assertEquals(before.items.single().copy(id = after.items.single().id, productId = null), after.items.single())
        assertTrue(db.inventoryDao().getMovementsForInvoice(id).isEmpty())
        repo.recordInvoicePayment(id, 100L)
        assertTrue(runCatching { repo.saveInvoice(after.invoice, after.items, false) }.isFailure)
    }

    @Test fun `invoice payment history cannot be rewritten and unlinked receipts don't alter ledger`(): Unit = runBlocking {
        val party = repo.saveParty(PartyEntity(name = "Buyer"))
        val invoice = InvoiceEntity(invoiceNumber = "PAY", partyId = party, partyName = "Buyer")
        val item = InvoiceItemEntity(invoiceId = 0L, description = "Item", quantityMilliUnits = 1000L, unitPricePaise = 10_000L)
        val id = repo.saveInvoice(invoice, listOf(item), true)
        repo.recordInvoicePayment(id, 3_000L)
        assertEquals(7_000L, repo.observePartyWithSummary(party).first()!!.netBalancePaise)
        assertTrue(runCatching { repo.saveInvoice(invoice.copy(id = id, paidAmountPaise = 3000L), listOf(item), true) }.isFailure)
        assertTrue(runCatching { repo.deleteInvoice(id) }.isFailure)
        val receipt = repo.observeAllTransactions().first().single { it.transaction.category == "Invoice Payment" }.transaction
        assertTrue(repo.updateTransaction(receipt.copy(amountPaise = 100L)) is SaveTransactionResult.ValidationError)
        assertTrue(runCatching { repo.softDeleteTransaction(receipt.id) }.isFailure)
        repo.recordInvoicePayment(id, 7000L)
        assertEquals(0L, repo.observePartyWithSummary(party).first()!!.netBalancePaise)
        val unlinked = repo.saveInvoice(invoice.copy(invoiceNumber = "UNLINKED"), listOf(item), false)
        repo.recordInvoicePayment(unlinked, 1000L)
        assertEquals(0L, repo.observePartyWithSummary(party).first()!!.netBalancePaise)
        assertTrue(runCatching { repo.saveInvoice(invoice.copy(id = unlinked, invoiceNumber = "UNLINKED"), listOf(item), false) }.isFailure)
    }

    @Test fun `full credit note can only be issued once and payments stop after return`(): Unit = runBlocking {
        val party = repo.saveParty(PartyEntity(name = "Return Buyer"))
        val p = repo.saveProduct(ProductEntity(name = "Item", availableQtyMilliUnits = 5000L))
        val invoice = InvoiceEntity(invoiceNumber = "RETURN", partyId = party, partyName = "Return Buyer")
        val item = InvoiceItemEntity(invoiceId = 0L, productId = p, description = "Item", quantityMilliUnits = 2000L, unitPricePaise = 1000L)
        val id = repo.saveInvoice(invoice, listOf(item), true)
        val cn = repo.createCreditNoteFromInvoice(id)
        assertTrue(db.invoiceDao().getInvoiceById(cn)!!.isCreditNote)
        assertEquals(5000L, db.inventoryDao().getProductById(p)!!.availableQtyMilliUnits)
        assertEquals(0L, repo.observePartyWithSummary(party).first()!!.netBalancePaise)
        assertTrue(runCatching { repo.createCreditNoteFromInvoice(id) }.isFailure)
        assertTrue(runCatching { repo.recordInvoicePayment(id, 100L) }.isFailure)
        assertTrue(runCatching { repo.deleteInvoice(cn) }.isFailure)
    }

    @Test fun `fractional tax is exact and invalid percentages are rejected`() {
        assertEquals(1250, MoneyUtils.parsePercentToBps("12.5"))
        assertNull(MoneyUtils.parsePercentToBps("-1"))
        assertNull(MoneyUtils.parsePercentToBps("101"))
    }
}
