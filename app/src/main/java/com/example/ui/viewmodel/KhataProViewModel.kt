package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.KhataProApp
import com.example.data.backup.BackupVerificationResult
import com.example.data.backup.LocalBackupSnapshot
import com.example.data.backup.RestoreResult
import com.example.data.importengine.BackupInspectionReport
import com.example.data.importengine.DuplicatePolicy
import com.example.data.importengine.ImportExecutionSummary
import com.example.data.local.AppSettings
import com.example.data.local.ThemeMode
import com.example.data.local.dao.PartyWithSummary
import com.example.data.local.dao.TransactionWithParty
import com.example.data.jobs.DueDateNotificationHelper
import com.example.data.jobs.JobSchedulerHelper
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.CashbookEntryEntity
import com.example.data.local.entity.CommunicationLogEntity
import com.example.data.local.entity.InvoiceEntity
import com.example.data.local.entity.InvoiceItemEntity
import com.example.data.local.entity.PartyEntity
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.StockMovementType
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.widget.KhataSummaryWidgetProvider
import com.example.data.repository.DashboardSummary
import com.example.data.repository.InvoiceWithItems
import com.example.data.repository.LedgerEntryWithRunningBalance
import com.example.data.repository.SaveTransactionResult
import com.example.data.repository.SettleAccountResult
import com.example.ui.i18n.AppLanguage
import com.example.util.AttachmentStorage
import com.example.util.CryptoUtils
import com.example.util.UpiAndQrUtils
import com.example.util.ValidationUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Collections
import java.util.concurrent.atomic.AtomicBoolean

data class UndoableDeleteEvent(
    val transactionId: Long,
    val message: String
)

data class ImportWizardUiState(
    val isInspecting: Boolean = false,
    val isImporting: Boolean = false,
    val selectedFiles: List<Pair<Uri, String>> = emptyList(),
    val selectedUri: Uri? = null,
    val selectedFileName: String = "",
    val inspectionReport: BackupInspectionReport? = null,
    val duplicatePolicy: DuplicatePolicy = DuplicatePolicy.SKIP_DUPLICATES,
    val executionSummary: ImportExecutionSummary? = null
)

class KhataProViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as KhataProApp
    val repository = app.ledgerRepository
    val settingsStore = app.settingsDataStore
    val importEngine get() = app.importEngine
    val backupEngine get() = app.backupEngine
    val pdfGenerator get() = app.pdfGenerator
    val updateManager get() = app.updateManager

    val updateUiState: StateFlow<com.example.data.update.UpdateUiState>
        get() = updateManager.uiState

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .onEach { _settingsLoaded.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val activeBusinessIdFlow: Flow<Long> = settings
        .map { it.activeBusinessId }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val dashboard: StateFlow<DashboardSummary> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeDashboardSummary(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeParties: StateFlow<List<PartyWithSummary>> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeActiveParties(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val archivedParties: StateFlow<List<PartyWithSummary>> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeArchivedParties(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allTransactions: StateFlow<List<TransactionWithParty>> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeAllTransactions(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allInvoices: StateFlow<List<InvoiceEntity>> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeAllInvoices(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allProducts: StateFlow<List<ProductEntity>> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeAllProducts(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val lowStockProducts: StateFlow<List<ProductEntity>> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeLowStockProducts(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentAuditLogs: StateFlow<List<AuditLogEntity>> = repository.observeRecentAuditLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val communicationLogs: StateFlow<List<CommunicationLogEntity>> = repository.observeCommunicationLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val recentStockMovements: StateFlow<List<StockMovementEntity>> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeRecentStockMovements(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val cashbookEntries: StateFlow<List<CashbookEntryEntity>> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeCashbookEntries(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val deletedTransactions: StateFlow<List<TransactionWithParty>> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeDeletedTransactions(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val deletedCashbookEntries: StateFlow<List<CashbookEntryEntity>> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeDeletedCashbookEntries(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val businesses: StateFlow<List<BusinessEntity>> = repository.observeBusinesses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val recurringEntries: StateFlow<List<RecurringEntryEntity>> = activeBusinessIdFlow
        .flatMapLatest { bid -> repository.observeRecurringEntries(bid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val uiMessage: SharedFlow<String> = _uiMessage.asSharedFlow()

    private val _undoDeleteEvent = MutableSharedFlow<UndoableDeleteEvent>(extraBufferCapacity = 2)
    val undoDeleteEvent: SharedFlow<UndoableDeleteEvent> = _undoDeleteEvent.asSharedFlow()

    private val _importState = MutableStateFlow(ImportWizardUiState())
    val importState: StateFlow<ImportWizardUiState> = _importState.asStateFlow()

    private val _localBackups = MutableStateFlow<List<LocalBackupSnapshot>>(emptyList())
    val localBackups: StateFlow<List<LocalBackupSnapshot>> = _localBackups.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val isSavingTransaction = AtomicBoolean(false)
    private val isSavingInvoice = AtomicBoolean(false)
    private val isRecordingInvoicePayment = AtomicBoolean(false)
    private val settlingPartyIds = Collections.synchronizedSet(mutableSetOf<Long>())

    // Local backups are loaded lazily when Advanced Settings opens to keep app launch instant.

    fun emitMessage(message: String) {
        _uiMessage.tryEmit(message)
    }

    fun markUnlocked() {
        _isUnlocked.value = true
    }

    fun lockApp() {
        _isUnlocked.value = false
    }

    // -------------------------------------------------------------------------
    // PARTY & LEDGER
    // -------------------------------------------------------------------------

    fun observePartySummary(partyId: Long): Flow<PartyWithSummary?> =
        repository.observePartyWithSummary(partyId)

    fun observePartyLedger(partyId: Long): Flow<List<LedgerEntryWithRunningBalance>> =
        repository.observePartyLedgerWithRunningBalances(partyId)

    fun observeEntityAuditLogs(entityType: String, entityId: Long): Flow<List<AuditLogEntity>> =
        repository.observeEntityAuditLogs(entityType, entityId)

    fun saveParty(
        party: PartyEntity,
        onSaved: (Long) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val scopedParty = if (party.id == 0L) party.copy(businessId = settings.value.activeBusinessId) else party
            runCatching { repository.saveParty(scopedParty) }
                .onSuccess { id ->
                    emitMessage(if (party.id == 0L) "Added ${party.name.trim()}" else "Updated ${party.name.trim()}")
                    onSaved(id)
                }
                .onFailure {
                    val msg = it.message ?: "Failed to save contact"
                    emitMessage(msg)
                    onError(msg)
                }
        }
    }

    fun setPartyArchived(partyId: Long, archived: Boolean) {
        viewModelScope.launch {
            runCatching { repository.setPartyArchived(partyId, archived) }
                .onSuccess { emitMessage(if (archived) "Account archived" else "Account restored") }
                .onFailure { emitMessage(it.message ?: "Could not update archive status") }
        }
    }

    fun deleteParty(partyId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.deleteParty(partyId) }
                .onSuccess {
                    emitMessage("Account deleted")
                    onDeleted()
                }
                .onFailure { emitMessage(it.message ?: "Failed to delete account") }
        }
    }

    fun updatePartyNextDueDate(partyId: Long, nextDueDate: Long?) {
        viewModelScope.launch {
            runCatching { repository.updatePartyNextDueDate(partyId, nextDueDate) }
                .onSuccess {
                    emitMessage(if (nextDueDate != null) "Collection due date set" else "Collection due date cleared")
                }
                .onFailure { emitMessage(it.message ?: "Failed to update due date") }
        }
    }

    /**
     * Atomically settles an account's live outstanding balance to ₹0 inside a single DB transaction,
     * preventing stale UI balance discrepancies or concurrent double settlements.
     */
    fun settlePartyAccount(
        partyId: Long,
        paymentMethod: PaymentMethod = PaymentMethod.CASH,
        note: String = "",
        onSettled: (SettleAccountResult.Settled) -> Unit = {},
        onFinished: () -> Unit = {}
    ) {
        if (!settlingPartyIds.add(partyId)) return
        viewModelScope.launch {
            try {
                val result = runCatching {
                    repository.settlePartyAccount(
                        partyId = partyId,
                        paymentMethod = paymentMethod,
                        note = note
                    )
                }.getOrElse {
                    SettleAccountResult.Error(it.message ?: "Settlement failed")
                }
                when (result) {
                    is SettleAccountResult.Settled -> {
                        emitMessage("Account settled — balance is now ₹0")
                        onSettled(result)
                    }
                    SettleAccountResult.AlreadySettled -> {
                        emitMessage("Account is already settled (₹0)")
                    }
                    is SettleAccountResult.Error -> {
                        emitMessage(result.message)
                    }
                }
            } finally {
                settlingPartyIds.remove(partyId)
                onFinished()
            }
        }
    }

    fun saveTransaction(
        transaction: TransactionEntity,
        allowDuplicateOverride: Boolean = false,
        onResult: (SaveTransactionResult) -> Unit
    ) {
        if (!isSavingTransaction.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val result = runCatching {
                    if (transaction.id == 0L) {
                        repository.addTransaction(transaction, allowDuplicateOverride)
                    } else {
                        repository.updateTransaction(transaction)
                    }
                }.getOrElse {
                    SaveTransactionResult.ValidationError(it.message ?: "Failed to save transaction")
                }
                if (result is SaveTransactionResult.Success) {
                    emitMessage(if (transaction.id == 0L) "Entry saved" else "Entry updated & balances recalculated")
                }
                onResult(result)
            } finally {
                isSavingTransaction.set(false)
            }
        }
    }

    fun deleteTransactionWithUndo(transactionId: Long) {
        viewModelScope.launch {
            runCatching { repository.softDeleteTransaction(transactionId) }
                .onSuccess { deleted ->
                    if (deleted != null) {
                        _undoDeleteEvent.tryEmit(
                            UndoableDeleteEvent(
                                transactionId = deleted.id,
                                message = "Entry deleted & balances updated"
                            )
                        )
                    }
                }
                .onFailure { emitMessage(it.message ?: "Failed to delete entry") }
        }
    }

    fun undoDeleteTransaction(transactionId: Long) {
        viewModelScope.launch {
            runCatching { repository.undoDeleteTransaction(transactionId) }
                .onSuccess { emitMessage("Deleted entry restored") }
                .onFailure { emitMessage(it.message ?: "Could not restore deleted entry") }
        }
    }

    fun recordCommunication(log: CommunicationLogEntity) {
        viewModelScope.launch {
            runCatching { repository.recordCommunication(log) }
        }
    }

    // -------------------------------------------------------------------------
    // INVOICES & INVENTORY
    // -------------------------------------------------------------------------

    suspend fun generateNextInvoiceNumber(): String {
        val s = settings.value
        return repository.generateNextInvoiceNumber(
            prefixBase = s.invoicePrefix,
            resetByFinancialYear = s.invoiceResetByFinancialYear
        )
    }

    suspend fun getInvoiceWithItems(invoiceId: Long): InvoiceWithItems? =
        repository.getInvoiceWithItems(invoiceId)

    fun saveInvoice(
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        linkToLedger: Boolean,
        onSaved: (Long) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (!isSavingInvoice.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val scopedInvoice = if (invoice.id == 0L) invoice.copy(businessId = settings.value.activeBusinessId) else invoice
                runCatching { repository.saveInvoice(scopedInvoice, items, linkToLedger) }
                    .onSuccess { id ->
                        emitMessage("Invoice ${invoice.invoiceNumber.trim()} saved")
                        onSaved(id)
                    }
                    .onFailure {
                        val msg = it.message ?: "Failed to save invoice"
                        emitMessage(msg)
                        onError(msg)
                    }
            } finally {
                isSavingInvoice.set(false)
            }
        }
    }

    fun deleteInvoice(invoiceId: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteInvoice(invoiceId) }
                .onSuccess { emitMessage("Invoice deleted") }
                .onFailure { emitMessage(it.message ?: "Failed to delete invoice") }
        }
    }

    fun recordInvoicePayment(
        invoiceId: Long,
        amountPaise: Long,
        paymentMethod: PaymentMethod,
        note: String = "",
        onDone: () -> Unit = {}
    ) {
        if (!isRecordingInvoicePayment.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                runCatching { repository.recordInvoicePayment(invoiceId, amountPaise, paymentMethod, note) }
                    .onSuccess { updated ->
                        refreshHomeWidget()
                        emitMessage("Payment recorded (${updated.status})")
                        onDone()
                    }
                    .onFailure { emitMessage(it.message ?: "Failed to record payment") }
            } finally {
                isRecordingInvoicePayment.set(false)
            }
        }
    }

    fun createCreditNoteFromInvoice(
        sourceInvoiceId: Long,
        reasonNote: String = "",
        onCreated: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching { repository.createCreditNoteFromInvoice(sourceInvoiceId, reasonNote) }
                .onSuccess { cnId ->
                    refreshHomeWidget()
                    emitMessage("Credit note issued & stock returned")
                    onCreated(cnId)
                }
                .onFailure { emitMessage(it.message ?: "Failed to issue credit note") }
        }
    }

    fun saveProduct(
        product: ProductEntity,
        onSaved: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val scopedProduct = if (product.id == 0L) product.copy(businessId = settings.value.activeBusinessId) else product
            runCatching { repository.saveProduct(scopedProduct) }
                .onSuccess {
                    emitMessage("Product '${product.name.trim()}' saved")
                    onSaved()
                }
                .onFailure {
                    val msg = it.message ?: "Failed to save product"
                    emitMessage(msg)
                    onError(msg)
                }
        }
    }

    fun adjustStock(
        productId: Long,
        movementType: StockMovementType,
        qtyMilliUnits: Long,
        unitPricePaise: Long,
        note: String,
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching { repository.adjustStock(productId, movementType, qtyMilliUnits, unitPricePaise, note) }
                .onSuccess {
                    emitMessage("Stock updated")
                    onDone()
                }
                .onFailure {
                    val msg = it.message ?: "Stock adjustment failed"
                    emitMessage(msg)
                    onError(msg)
                }
        }
    }

    fun deleteProduct(productId: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteProduct(productId) }
                .onSuccess { emitMessage("Product removed") }
                .onFailure { emitMessage(it.message ?: "Failed to remove product") }
        }
    }

    // -------------------------------------------------------------------------
    // DAILY CASHBOOK
    // -------------------------------------------------------------------------

    fun saveCashbookEntry(
        entry: CashbookEntryEntity,
        onSaved: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val scopedEntry = if (entry.id == 0L) entry.copy(businessId = settings.value.activeBusinessId) else entry
            runCatching { repository.saveCashbookEntry(scopedEntry) }
                .onSuccess {
                    emitMessage(if (entry.id == 0L) "Cashbook entry saved" else "Cashbook entry updated")
                    onSaved()
                }
                .onFailure {
                    val msg = it.message ?: "Failed to save cashbook entry"
                    emitMessage(msg)
                    onError(msg)
                }
        }
    }

    fun deleteCashbookEntry(entryId: Long, onDeleted: (Long) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.softDeleteCashbookEntry(entryId) }
                .onSuccess { deleted ->
                    if (deleted != null) {
                        onDeleted(deleted.id)
                    }
                }
                .onFailure { emitMessage(it.message ?: "Failed to delete cashbook entry") }
        }
    }

    fun restoreCashbookEntry(entryId: Long) {
        viewModelScope.launch {
            runCatching { repository.restoreCashbookEntry(entryId) }
                .onSuccess { emitMessage("Cashbook entry restored") }
                .onFailure { emitMessage(it.message ?: "Could not restore cashbook entry") }
        }
    }

    fun exportCashbookCsv(fromMillis: Long? = null, toMillis: Long? = null, onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    backupEngine.exportCashbookToCsvFile(fromMillis, toMillis, settings.value.activeBusinessId)
                }
            }.onSuccess(onFileReady)
                .onFailure { emitMessage("Cashbook CSV export failed: ${it.message}") }
        }
    }

    // -------------------------------------------------------------------------
    // OKCREDIT & MULTI-FORMAT IMPORT WIZARD
    // -------------------------------------------------------------------------

    fun resetImportWizard() {
        _importState.value = ImportWizardUiState()
    }

    fun inspectBackupUri(uri: Uri, displayName: String, passphrase: String? = null) {
        inspectBackupUris(listOf(uri to displayName), append = false, passphrase = passphrase)
    }

    fun inspectBackupUris(
        files: List<Pair<Uri, String>>,
        append: Boolean = false,
        passphrase: String? = null
    ) {
        val mergedSelection = if (append) {
            val existing = _importState.value.selectedFiles
            val existingUris = existing.map { it.first }.toSet()
            existing + files.filter { it.first !in existingUris }
        } else {
            files.distinctBy { it.first }
        }
        if (mergedSelection.isEmpty()) return

        val label = if (mergedSelection.size == 1) {
            mergedSelection.first().second
        } else {
            "${mergedSelection.size} files selected"
        }

        viewModelScope.launch {
            _importState.value = _importState.value.copy(
                isInspecting = true,
                selectedFiles = mergedSelection,
                selectedUri = mergedSelection.first().first,
                selectedFileName = label,
                executionSummary = null
            )
            val report = withContext(Dispatchers.IO) {
                importEngine.inspectUris(mergedSelection, passphrase)
            }
            _importState.value = _importState.value.copy(
                isInspecting = false,
                inspectionReport = report
            )
        }
    }

    fun removeSelectedImportFile(uri: Uri) {
        val remaining = _importState.value.selectedFiles.filterNot { it.first == uri }
        if (remaining.isEmpty()) {
            resetImportWizard()
        } else {
            inspectBackupUris(remaining, append = false, passphrase = null)
        }
    }

    fun updateImportDuplicatePolicy(policy: DuplicatePolicy) {
        _importState.value = _importState.value.copy(duplicatePolicy = policy)
    }

    fun confirmAndExecuteImport() {
        val current = _importState.value
        val report = current.inspectionReport ?: return
        viewModelScope.launch {
            _importState.value = current.copy(isImporting = true)
            val summary = withContext(Dispatchers.IO) {
                importEngine.executeImport(report, current.duplicatePolicy)
            }
            _importState.value = _importState.value.copy(
                isImporting = false,
                executionSummary = summary
            )
            if (summary.success) {
                emitMessage("Imported ${summary.partiesImported} parties & ${summary.transactionsImported} entries")
            } else {
                emitMessage(summary.errorMessage ?: "Import failed and was rolled back")
            }
        }
    }

    // -------------------------------------------------------------------------
    // BACKUP, RESTORE & EXPORTS
    // -------------------------------------------------------------------------

    fun refreshLocalBackups() {
        viewModelScope.launch(Dispatchers.IO) {
            _localBackups.value = backupEngine.listLocalBackups()
        }
    }

    fun createLocalBackup(passphrase: String? = null, onCreated: (File) -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    backupEngine.createLocalBackupFile(isAuto = false, passphrase = passphrase)
                }
            }.onSuccess { file ->
                settingsStore.recordAutoBackupTimestamp(System.currentTimeMillis())
                refreshLocalBackups()
                emitMessage("Local backup created: ${file.name}")
                onCreated(file)
            }.onFailure {
                emitMessage(it.message ?: "Backup failed")
            }
        }
    }

    fun exportBackupToUri(uri: Uri, passphrase: String? = null) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { backupEngine.writeBackupToUri(uri, passphrase) }
            emitMessage(if (ok) "Backup exported successfully" else "Failed to write backup file")
        }
    }

    fun verifyBackupText(rawText: String, passphrase: String? = null): BackupVerificationResult =
        backupEngine.verifyBackupPayload(rawText, passphrase)

    fun restoreBackupPayload(rawText: String, passphrase: String? = null, onDone: (RestoreResult) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                backupEngine.restoreFromPayload(rawText, passphrase)
            }
            emitMessage(result.message)
            onDone(result)
        }
    }

    fun exportCsv(fromMillis: Long? = null, toMillis: Long? = null, partyId: Long? = null, onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    backupEngine.exportLedgerToCsvFile(fromMillis, toMillis, partyId, settings.value.activeBusinessId)
                }
            }.onSuccess(onFileReady)
                .onFailure { emitMessage("CSV export failed: ${it.message}") }
        }
    }

    fun generatePartyStatementPdf(partyId: Long, fromMillis: Long? = null, toMillis: Long? = null, onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val snapshot = repository.getPartyLedgerSnapshot(partyId)
                        ?: error("Party not found")
                    pdfGenerator.generatePartyStatementPdf(
                        settings = settings.value,
                        party = snapshot.first,
                        entries = snapshot.second,
                        fromMillis = fromMillis,
                        toMillis = toMillis
                    )
                }
            }.onSuccess(onFileReady)
                .onFailure { emitMessage("PDF generation failed: ${it.message}") }
        }
    }

    fun generateBusinessReportPdf(
        title: String,
        periodLabel: String,
        txns: List<TransactionWithParty>,
        onFileReady: (File) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    pdfGenerator.generateBusinessReportPdf(settings.value, title, periodLabel, txns)
                }
            }.onSuccess(onFileReady)
                .onFailure { emitMessage("Report PDF failed: ${it.message}") }
        }
    }

    fun generateInvoicePdf(invoiceId: Long, onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val full = repository.getInvoiceWithItems(invoiceId) ?: error("Invoice not found")
                    pdfGenerator.generateInvoicePdf(settings.value, full.invoice, full.items)
                }
            }.onSuccess(onFileReady)
                .onFailure { emitMessage("Invoice PDF failed: ${it.message}") }
        }
    }

    // -------------------------------------------------------------------------
    // SETTINGS & SECURITY
    // -------------------------------------------------------------------------

    fun updateBusinessProfile(
        businessName: String,
        ownerName: String,
        phone: String,
        address: String,
        gstin: String,
        merchantUpiId: String
    ) {
        val trimmedBusiness = businessName.trim()
        if (trimmedBusiness.isBlank()) {
            emitMessage("Business name cannot be empty.")
            return
        }
        ValidationUtils.validateOptionalPhone(phone)?.let { emitMessage(it); return }
        ValidationUtils.validateOptionalGstin(gstin)?.let { emitMessage(it); return }
        ValidationUtils.validateOptionalUpiId(merchantUpiId)?.let { emitMessage(it); return }

        viewModelScope.launch {
            runCatching {
                settingsStore.updateBusinessProfile(
                    trimmedBusiness,
                    ownerName.trim(),
                    phone.trim(),
                    address.trim(),
                    gstin.trim().uppercase(),
                    merchantUpiId.trim()
                )
            }.onSuccess { emitMessage("Business profile saved") }
                .onFailure { emitMessage(it.message ?: "Failed to save business profile") }
        }
    }

    fun uploadCustomBusinessQr(
        uri: Uri,
        onResult: (savedPath: String?, detectedUpiId: String?, detectedName: String?) -> Unit = { _, _, _ -> }
    ) {
        viewModelScope.launch {
            val (savedPath, decoded) = withContext(Dispatchers.IO) {
                val path = AttachmentStorage.copyUriToInternalStorage(app, uri, "merchant_qr")
                val qrInfo = UpiAndQrUtils.decodeUpiQrFromUri(app, uri)
                path to qrInfo
            }
            if (savedPath == null) {
                emitMessage("Could not save selected QR image")
                onResult(null, null, null)
                return@launch
            }
            runCatching {
                settingsStore.updateCustomQrAndUpi(
                    qrImagePath = savedPath,
                    detectedUpiId = decoded?.upiId,
                    detectedMerchantName = decoded?.merchantName
                )
            }.onFailure {
                emitMessage(it.message ?: "Failed to update QR settings")
                onResult(null, null, null)
                return@launch
            }
            val detectedUpi = decoded?.upiId
            val msg = if (!detectedUpi.isNullOrBlank()) {
                "Business QR saved & UPI ID detected: $detectedUpi"
            } else {
                "Business QR saved. No UPI ID found inside QR — you can enter it manually below."
            }
            emitMessage(msg)
            onResult(savedPath, decoded?.upiId, decoded?.merchantName)
        }
    }

    fun removeCustomBusinessQr() {
        viewModelScope.launch {
            runCatching {
                val oldPath = settings.value.customQrImagePath
                settingsStore.clearCustomQrImage()
                if (oldPath.isNotBlank()) {
                    withContext(Dispatchers.IO) { runCatching { File(oldPath).delete() } }
                }
            }.onSuccess { emitMessage("Custom business QR removed") }
                .onFailure { emitMessage(it.message ?: "Could not remove custom QR") }
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch { runCatching { settingsStore.updateLanguage(language) } }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { runCatching { settingsStore.updateThemeMode(mode) } }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { runCatching { settingsStore.setAnimationsEnabled(enabled) } }
    }

    fun updateAnimationStyle(style: com.example.data.local.AnimationStyle) {
        viewModelScope.launch { runCatching { settingsStore.updateAnimationStyle(style) } }
    }

    fun updateAnimationSpeed(speed: com.example.data.local.AnimationSpeed) {
        viewModelScope.launch { runCatching { settingsStore.updateAnimationSpeed(speed) } }
    }

    fun setReduceMotionEnabled(enabled: Boolean) {
        viewModelScope.launch { runCatching { settingsStore.setReduceMotionEnabled(enabled) } }
    }

    fun setPin(newPin: String) {
        ValidationUtils.validatePin(newPin)?.let {
            emitMessage(it)
            return
        }
        viewModelScope.launch {
            runCatching {
                val (hash, salt) = CryptoUtils.hashPin(newPin)
                settingsStore.setPinHash(hash, salt)
            }.onSuccess {
                _isUnlocked.value = true
                emitMessage("App PIN enabled")
            }.onFailure {
                emitMessage(it.message ?: "Failed to save App PIN")
            }
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            runCatching { settingsStore.clearPin() }
                .onSuccess { emitMessage("App PIN disabled") }
                .onFailure { emitMessage(it.message ?: "Failed to disable App PIN") }
        }
    }

    fun verifyPin(candidate: String): Boolean {
        val s = settings.value
        val ok = CryptoUtils.verifyPin(candidate, s.pinHash, s.pinSalt)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { settingsStore.setBiometricEnabled(enabled) }
                .onSuccess {
                    if (enabled) _isUnlocked.value = true
                    emitMessage(
                        if (enabled) "Biometric unlock enabled"
                        else "Biometric unlock disabled"
                    )
                }
                .onFailure {
                    emitMessage(it.message ?: "Failed to update biometric unlock")
                }
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch { runCatching { settingsStore.setAutoBackupEnabled(enabled) } }
    }

    fun setAutoSmsOnPaymentEnabled(enabled: Boolean) {
        viewModelScope.launch { runCatching { settingsStore.setAutoSmsOnPaymentEnabled(enabled) } }
    }

    fun setAutoWhatsAppOnPaymentEnabled(enabled: Boolean) {
        viewModelScope.launch { runCatching { settingsStore.setAutoWhatsAppOnPaymentEnabled(enabled) } }
    }

    fun updateMessageTemplates(reminder: String, receipt: String) {
        viewModelScope.launch {
            runCatching { settingsStore.updateMessageTemplates(reminder, receipt) }
                .onSuccess { emitMessage("Message templates saved") }
                .onFailure { emitMessage(it.message ?: "Failed to save message templates") }
        }
    }

    // -------------------------------------------------------------------------
    // GITHUB RELEASE UPDATE CHECKER (NOTIFICATION-ONLY / MANUAL DOWNLOAD)
    // -------------------------------------------------------------------------

    fun checkForUpdatesManual() {
        updateManager.checkForUpdatesManual()
    }

    fun startUpdateDownload(release: com.example.data.update.GitHubReleaseInfo) {
        updateManager.startDownload(release)
    }

    fun cancelUpdateDownload() {
        updateManager.cancelDownload()
    }

    fun createUpdateInstallIntent(apkFilePath: String): android.content.Intent? =
        updateManager.createInstallIntent(apkFilePath)

    fun canRequestPackageInstalls(): Boolean =
        updateManager.canRequestPackageInstalls()

    fun createUnknownSourcesSettingsIntent(): android.content.Intent =
        updateManager.createUnknownSourcesSettingsIntent()

    // -------------------------------------------------------------------------
    // RECYCLE BIN, BUSINESSES, RECURRING, CREDIT LIMITS & NEW SETTINGS
    // -------------------------------------------------------------------------

    fun refreshHomeWidget() {
        KhataSummaryWidgetProvider.requestRefresh(app)
    }

    fun restoreDeletedTransaction(transactionId: Long) {
        viewModelScope.launch {
            runCatching { repository.undoDeleteTransaction(transactionId) }
                .onSuccess {
                    refreshHomeWidget()
                    emitMessage("Entry restored")
                }
                .onFailure { emitMessage(it.message ?: "Restore failed") }
        }
    }

    fun permanentlyDeleteTransaction(transactionId: Long) {
        viewModelScope.launch {
            runCatching { repository.permanentlyDeleteTransaction(transactionId) }
                .onSuccess { emitMessage("Entry deleted permanently") }
                .onFailure { emitMessage(it.message ?: "Delete failed") }
        }
    }

    fun restoreDeletedCashbookEntry(entryId: Long) {
        viewModelScope.launch {
            runCatching { repository.restoreCashbookEntry(entryId) }
                .onSuccess {
                    refreshHomeWidget()
                    emitMessage("Cashbook entry restored")
                }
                .onFailure { emitMessage(it.message ?: "Restore failed") }
        }
    }

    fun permanentlyDeleteCashbookEntry(entryId: Long) {
        viewModelScope.launch {
            runCatching { repository.permanentlyDeleteCashbookEntry(entryId) }
                .onSuccess { emitMessage("Cashbook entry deleted permanently") }
                .onFailure { emitMessage(it.message ?: "Delete failed") }
        }
    }

    fun emptyRecycleBin() {
        val bookId = settings.value.activeBusinessId
        viewModelScope.launch {
            runCatching { repository.emptyTrash(bookId) }
                .onSuccess { emitMessage("Recycle Bin emptied") }
                .onFailure { emitMessage(it.message ?: "Failed to empty Recycle Bin") }
        }
    }

    fun saveBusiness(business: BusinessEntity, switchToNew: Boolean = false) {
        viewModelScope.launch {
            runCatching { repository.saveBusiness(business) }
                .onSuccess { id ->
                    if (switchToNew) {
                        settingsStore.setActiveBusinessId(id)
                        settingsStore.updateBusinessProfile(
                            business.name,
                            business.ownerName,
                            business.phone,
                            business.address,
                            business.gstin,
                            business.upiId
                        )
                    }
                    refreshHomeWidget()
                    emitMessage("Book '${business.name}' saved")
                }
                .onFailure { emitMessage(it.message ?: "Failed to save business book") }
        }
    }

    fun selectActiveBusiness(business: BusinessEntity) {
        viewModelScope.launch {
            runCatching {
                settingsStore.setActiveBusinessId(business.id)
                settingsStore.updateBusinessProfile(
                    business.name,
                    business.ownerName,
                    business.phone,
                    business.address,
                    business.gstin,
                    business.upiId
                )
            }.onSuccess {
                refreshHomeWidget()
                emitMessage("Switched to ${business.name}")
            }
        }
    }

    fun deleteBusiness(businessId: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteBusiness(businessId) }
                .onSuccess {
                    if (settings.value.activeBusinessId == businessId) {
                        settingsStore.setActiveBusinessId(1L)
                    }
                    emitMessage("Business book removed")
                }
                .onFailure { emitMessage(it.message ?: "Cannot delete book") }
        }
    }

    fun updatePartyCreditLimit(partyId: Long, creditLimitPaise: Long) {
        viewModelScope.launch {
            runCatching { repository.updatePartyCreditLimit(partyId, creditLimitPaise) }
                .onSuccess { emitMessage("Credit limit updated") }
                .onFailure { emitMessage(it.message ?: "Failed to update credit limit") }
        }
    }

    fun snoozePartyReminder(partyId: Long, days: Int) {
        viewModelScope.launch {
            val until = if (days <= 0) null else System.currentTimeMillis() + days * 86_400_000L
            runCatching { repository.updatePartyReminderSnooze(partyId, until) }
                .onSuccess {
                    emitMessage(if (days <= 0) "Reminder snooze cleared" else "Reminder snoozed for $days day(s)")
                }
                .onFailure { emitMessage(it.message ?: "Failed to snooze reminder") }
        }
    }

    fun updatePartyPromisedPayDate(partyId: Long, promisedDateMillis: Long?) {
        viewModelScope.launch {
            runCatching { repository.updatePartyPromisedPayDate(partyId, promisedDateMillis) }
                .onSuccess {
                    emitMessage(if (promisedDateMillis != null) "Promise-to-pay date saved" else "Promise-to-pay date cleared")
                }
                .onFailure { emitMessage(it.message ?: "Failed to save promise date") }
        }
    }

    fun updateInvoiceBranding(
        bankDetails: String,
        terms: String,
        prefix: String,
        resetByFinancialYear: Boolean
    ) {
        viewModelScope.launch {
            runCatching { settingsStore.updateInvoiceBranding(bankDetails, terms, prefix, resetByFinancialYear) }
                .onSuccess { emitMessage("Invoice branding & numbering saved") }
                .onFailure { emitMessage(it.message ?: "Failed to save invoice settings") }
        }
    }

    fun setBusinessLogoPath(path: String) {
        viewModelScope.launch {
            runCatching { settingsStore.setBusinessLogoPath(path) }
                .onSuccess { emitMessage(if (path.isBlank()) "Business logo removed" else "Business logo saved") }
        }
    }

    fun setSignatureImagePath(path: String) {
        viewModelScope.launch {
            runCatching { settingsStore.setSignatureImagePath(path) }
                .onSuccess { emitMessage(if (path.isBlank()) "Signature removed" else "Signature image saved") }
        }
    }

    fun saveRecurringEntry(entry: RecurringEntryEntity) {
        viewModelScope.launch {
            val scoped = if (entry.id == 0L) entry.copy(businessId = settings.value.activeBusinessId) else entry
            runCatching { repository.saveRecurringEntry(scoped) }
                .onSuccess { emitMessage("Recurring entry saved") }
                .onFailure { emitMessage(it.message ?: "Failed to save recurring entry") }
        }
    }

    fun toggleRecurringEntryActive(id: Long, active: Boolean) {
        viewModelScope.launch {
            runCatching { repository.toggleRecurringEntryActive(id, active) }
        }
    }

    fun logRecurringEntryNow(id: Long) {
        viewModelScope.launch {
            runCatching { repository.logRecurringEntryNow(id) }
                .onSuccess { logged ->
                    if (logged) {
                        refreshHomeWidget()
                        emitMessage("Recurring entry logged")
                    }
                }
                .onFailure { emitMessage(it.message ?: "Failed to log entry") }
        }
    }

    fun skipRecurringEntry(id: Long) {
        viewModelScope.launch {
            runCatching { repository.skipRecurringEntry(id) }
                .onSuccess { emitMessage("Skipped to next due date") }
        }
    }

    fun deleteRecurringEntry(id: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteRecurringEntry(id) }
                .onSuccess { emitMessage("Recurring template deleted") }
        }
    }

    fun exportGstSummaryCsv(
        fromMillis: Long? = null,
        toMillis: Long? = null,
        onFileReady: (File) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { backupEngine.exportGstSummaryToCsvFile(fromMillis, toMillis, settings.value.activeBusinessId) }
            }.onSuccess(onFileReady)
                .onFailure { emitMessage("GST CSV export failed: ${it.message}") }
        }
    }

    fun setAutoLockTimeoutSeconds(seconds: Int) {
        viewModelScope.launch { runCatching { settingsStore.setAutoLockTimeoutSeconds(seconds) } }
    }

    fun setHideInRecentsEnabled(enabled: Boolean) {
        viewModelScope.launch { runCatching { settingsStore.setHideInRecentsEnabled(enabled) } }
    }

    fun setDueDateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            runCatching {
                settingsStore.setDueDateNotificationsEnabled(enabled)
                JobSchedulerHelper.scheduleDueDateDigest(app, enabled)
            }
        }
    }

    fun sendDueDateDigestNow() {
        viewModelScope.launch {
            val posted = DueDateNotificationHelper.postDigestNow(app)
            emitMessage(
                if (posted) "Due-date digest notification sent"
                else "No overdue items (or notification permission disabled)"
            )
        }
    }

    fun setBackupScheduleIntervalDays(days: Int) {
        viewModelScope.launch {
            runCatching {
                settingsStore.setBackupScheduleIntervalDays(days)
                JobSchedulerHelper.scheduleBackup(app, days)
            }.onSuccess {
                emitMessage(
                    if (days <= 0) "Scheduled backups turned off"
                    else "Scheduled backup set: every $days day(s)"
                )
            }
        }
    }

    fun setAutoBackupFolderUri(uri: String) {
        viewModelScope.launch {
            runCatching { settingsStore.setAutoBackupFolderUri(uri) }
                .onSuccess {
                    emitMessage(
                        if (uri.isBlank()) "External backup folder cleared"
                        else "External backup folder saved"
                    )
                }
        }
    }

    fun setThermalPrinterWidthMm(widthMm: Int) {
        viewModelScope.launch { runCatching { settingsStore.setThermalPrinterWidthMm(widthMm) } }
    }
}

