package com.example

import android.app.Application
import com.example.data.backup.BackupRestoreEngine
import com.example.data.importengine.OkCreditImportEngine
import com.example.data.local.KhataProDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.pdf.PdfReportGenerator
import com.example.data.repository.LedgerRepository
import com.example.data.update.AppUpdateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class KhataProApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: KhataProDatabase by lazy { KhataProDatabase.getInstance(this) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }
    val ledgerRepository: LedgerRepository by lazy { LedgerRepository(database) }
    val importEngine: OkCreditImportEngine by lazy { OkCreditImportEngine(this, database) }
    val backupEngine: BackupRestoreEngine by lazy { BackupRestoreEngine(this, database) }
    val pdfGenerator: PdfReportGenerator by lazy { PdfReportGenerator(this) }
    val updateManager: AppUpdateManager by lazy {
        AppUpdateManager(
            context = this,
            settingsDataStore = settingsDataStore,
            scope = appScope
        )
    }

    override fun onCreate() {
        super.onCreate()
        // Keep Application.onCreate() minimal so the first frame renders immediately.
        // PDFBox initializes lazily only when a user imports a PDF statement.
        scheduleDeferredStartupTasks()
    }

    /**
     * Defers non-urgent IO work (auto-backup, connectivity monitoring, and launch update check)
     * until after cold-start UI rendering completes so startup stays fast and responsive.
     */
    private fun scheduleDeferredStartupTasks() {
        appScope.launch {
            delay(2_500L)
            runCatching {
                updateManager.startMonitoringConnectivity()
                updateManager.checkForUpdatesOnLaunch()
            }
            runCatching {
                val settings = settingsDataStore.settingsFlow.first()
                if (!settings.autoBackupEnabled) return@launch
                val now = System.currentTimeMillis()
                val oneDayMillis = 24L * 60L * 60L * 1000L
                val hasParties = database.partyDao().getAllPartiesOnce().isNotEmpty()
                if (hasParties && (now - settings.lastAutoBackupMillis) >= oneDayMillis) {
                    backupEngine.createLocalBackupFile(isAuto = true)
                    settingsDataStore.recordAutoBackupTimestamp(now)
                }
            }
        }
    }
}
