package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.KhataProApp
import com.example.MainActivity
import com.example.R
import com.example.data.local.entity.CashbookType
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class KhataSummaryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(ComponentName(context, KhataSummaryWidgetProvider::class.java))
                    if (ids.isNotEmpty()) updateWidgets(context, manager, ids)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.aistudio.khatapro.ACTION_REFRESH_WIDGET"

        fun requestRefresh(context: Context) {
            val intent = Intent(context, KhataSummaryWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            context.sendBroadcast(intent)
        }

        suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val app = context.applicationContext as? KhataProApp ?: return
            val parties = runCatching { app.ledgerRepository.observeActiveParties().first() }.getOrDefault(emptyList())
            val cashbook = runCatching { app.ledgerRepository.observeCashbookEntries().first() }.getOrDefault(emptyList())
            val businessName = runCatching { app.settingsDataStore.settingsFlow.first().businessName }.getOrDefault(
                context.getString(R.string.app_name)
            )

            val receivable = parties.filter { it.netBalancePaise > 0L }.sumOf { it.netBalancePaise }
            val payable = parties.filter { it.netBalancePaise < 0L }.sumOf { -it.netBalancePaise }
            val startOfToday = DateUtils.startOfTodayMillis(System.currentTimeMillis())
            val todayCashNet = cashbook
                .filter { it.timestamp >= startOfToday }
                .sumOf { if (it.type == CashbookType.CASH_IN.name) it.amountPaise else -it.amountPaise }

            val openAppIntent = PendingIntent.getActivity(
                context,
                1001,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val addEntryIntent = PendingIntent.getActivity(
                context,
                1002,
                Intent(context, MainActivity::class.java).apply {
                    action = "com.aistudio.khatapro.ACTION_ADD_ENTRY"
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_khata_summary).apply {
                    setTextViewText(R.id.widget_title, businessName.ifBlank { context.getString(R.string.app_name) })
                    setTextViewText(R.id.widget_receive_value, MoneyUtils.formatRupees(receivable, showZeroPaise = false))
                    setTextViewText(R.id.widget_pay_value, MoneyUtils.formatRupees(payable, showZeroPaise = false))
                    setTextViewText(R.id.widget_cash_value, MoneyUtils.formatRupees(todayCashNet, showZeroPaise = false))
                    setOnClickPendingIntent(R.id.widget_root, openAppIntent)
                    setOnClickPendingIntent(R.id.widget_add_entry_btn, addEntryIntent)
                }
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}
