package com.personal.limoplay.banking

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.personal.limoplay.diagnostics.EnvironmentInspector
import net.prototux.aare.R

/**
 * Home screen 1-tap widget for toggling Banking Safe Mode / LimoPlay Full Mode.
 */
class BankingModeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> updateWidget(context, appWidgetManager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_BANKING) {
            val env = EnvironmentInspector.inspect(context)
            if (env.developerOptionsEnabled || env.adbEnabled) {
                BankingModeController.enterBankingSafeMode(context)
            } else {
                BankingModeController.openFullModeSetup(context)
            }
            refreshAll(context)
        }
    }

    companion object {
        private const val ACTION_TOGGLE_BANKING = "com.personal.limoplay.TOGGLE_BANKING_MODE"

        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, BankingModeWidgetProvider::class.java))
            ids.forEach { id -> updateWidget(context, mgr, id) }
        }

        private fun updateWidget(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val env = EnvironmentInspector.inspect(context)
            val devOn = env.developerOptionsEnabled || env.adbEnabled
            val views = RemoteViews(context.packageName, R.layout.widget_banking_mode).apply {
                setTextViewText(R.id.widget_title, "LimoPlay Ngân hàng")
                setTextViewText(
                    R.id.widget_status,
                    if (devOn) "Dev ON · Chạm để TẮT" else "An toàn · Dev OFF"
                )
                val pi = if (devOn && BankingModeController.hasWriteSecureSettings(context)) {
                    val clickIntent = Intent(context, BankingModeWidgetProvider::class.java).apply {
                        action = ACTION_TOGGLE_BANKING
                    }
                    PendingIntent.getBroadcast(
                        context,
                        widgetId,
                        clickIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                } else {
                    val targetIntent = if (devOn) {
                        BankingModeController.developerSettingsIntent()
                    } else {
                        BankingModeController.fullModeSetupIntent(context)
                    }
                    PendingIntent.getActivity(
                        context,
                        widgetId,
                        targetIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
                setOnClickPendingIntent(R.id.widget_root, pi)
            }
            mgr.updateAppWidget(widgetId, views)
        }
    }
}
