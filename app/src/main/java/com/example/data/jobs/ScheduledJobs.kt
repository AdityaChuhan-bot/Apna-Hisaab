package com.example.data.jobs

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.KhataProApp
import com.example.MainActivity
import com.example.R
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object JobSchedulerHelper {
    private const val JOB_DUE_DATE_DIGEST = 4101
    private const val JOB_SCHEDULED_BACKUP = 4102

    fun scheduleDueDateDigest(context: Context, enabled: Boolean) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        if (!enabled) {
            scheduler.cancel(JOB_DUE_DATE_DIGEST)
            return
        }
        val component = ComponentName(context, DueDateDigestJobService::class.java)
        val job = JobInfo.Builder(JOB_DUE_DATE_DIGEST, component)
            .setPeriodic(24L * 60L * 60L * 1000L)
            .setPersisted(false)
            .build()
        scheduler.schedule(job)
    }

    fun scheduleBackup(context: Context, intervalDays: Int) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        if (intervalDays <= 0) {
            scheduler.cancel(JOB_SCHEDULED_BACKUP)
            return
        }
        val intervalMs = intervalDays.coerceAtLeast(1) * 24L * 60L * 60L * 1000L
        val component = ComponentName(context, ScheduledBackupJobService::class.java)
        val job = JobInfo.Builder(JOB_SCHEDULED_BACKUP, component)
            .setPeriodic(intervalMs)
            .setPersisted(false)
            .setRequiresBatteryNotLow(true)
            .build()
        scheduler.schedule(job)
    }
}

object DueDateNotificationHelper {
    const val CHANNEL_ID = "due_date_reminders_channel"
    private const val NOTIFICATION_ID = 7201

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_due_dates),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_due_dates_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun canPost(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun postDigestNow(context: Context): Boolean {
        ensureChannel(context)
        if (!canPost(context)) return false
        val app = context.applicationContext as? KhataProApp ?: return false
        val now = System.currentTimeMillis()
        val endOfToday = DateUtils.endOfDayMillis(now)
        val parties = app.ledgerRepository.observeActiveParties().first()
        val overdueOrDueToday = parties.filter { p ->
            val due = p.party.nextDueDate
            p.netBalancePaise > 0L && due != null && due <= endOfToday
        }
        val overdueInvoices = app.ledgerRepository.observeAllInvoices().first().filter { inv ->
            inv.status != "PAID" && inv.dueDate != null && inv.dueDate <= endOfToday
        }
        val totalCount = overdueOrDueToday.size + overdueInvoices.size
        if (totalCount == 0) return false

        val totalPaise = overdueOrDueToday.sumOf { it.netBalancePaise }
        val title = context.getString(R.string.due_digest_title, totalCount)
        val text = if (overdueOrDueToday.isNotEmpty()) {
            context.getString(
                R.string.due_digest_body_parties,
                overdueOrDueToday.size,
                MoneyUtils.formatRupees(totalPaise),
                overdueInvoices.size
            )
        } else {
            context.getString(R.string.due_digest_body_invoices, overdueInvoices.size)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.aistudio.khatapro.ACTION_REMINDERS"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        manager.notify(NOTIFICATION_ID, notification)
        return true
    }
}

class DueDateDigestJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        serviceScope.launch {
            try {
                val app = applicationContext as? KhataProApp
                val enabled = app?.settingsDataStore?.settingsFlow?.first()?.dueDateNotificationsEnabled ?: false
                if (enabled) {
                    DueDateNotificationHelper.postDigestNow(applicationContext)
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = true

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}

class ScheduledBackupJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        serviceScope.launch {
            try {
                val app = applicationContext as? KhataProApp ?: return@launch
                val settings = app.settingsDataStore.settingsFlow.first()
                if (!settings.autoBackupEnabled || settings.backupScheduleIntervalDays <= 0) return@launch

                val backupFile = app.backupEngine.createLocalBackupFile(isAuto = true)
                app.settingsDataStore.recordAutoBackupTimestamp(System.currentTimeMillis())

                // If user picked a SAF folder, also mirror the backup file there
                val folderUriStr = settings.autoBackupFolderUri
                if (folderUriStr.isNotBlank()) {
                    runCatching {
                        val treeUri = Uri.parse(folderUriStr)
                        val docId = android.provider.DocumentsContract.getTreeDocumentId(treeUri)
                        val parentUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val targetUri = android.provider.DocumentsContract.createDocument(
                            contentResolver,
                            parentUri,
                            "application/json",
                            backupFile.name
                        )
                        if (targetUri != null) {
                            contentResolver.openOutputStream(targetUri)?.use { out ->
                                backupFile.inputStream().use { input -> input.copyTo(out) }
                                out.flush()
                            }
                        }
                    }
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = true

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
