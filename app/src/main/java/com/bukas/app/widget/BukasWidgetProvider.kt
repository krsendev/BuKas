package com.bukas.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.widget.RemoteViews
import com.bukas.app.MainActivity
import com.bukas.app.R
import com.bukas.app.core.BukasRepository
import com.bukas.app.core.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BukasWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = BukasRepository.getInstance(context)
                val dash = runCatching { repo.getDashboard() }.getOrNull()
                appWidgetIds.forEach { widgetId ->
                    val views = buildViews(context, dash)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildViews(
        context: Context,
        dash: com.bukas.app.core.DashboardSummaryDto?
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_bukas)
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val primaryAmountColor = if (isDark) Color.parseColor("#2DD4A8") else Color.parseColor("#0D7A5F")
        val mutedColor = if (isDark) Color.parseColor("#9CA3AF") else Color.parseColor("#667085")

        views.setTextColor(R.id.widget_label, mutedColor)
        views.setTextColor(R.id.widget_meta, mutedColor)
        views.setTextColor(R.id.widget_amount, primaryAmountColor)

        if (dash != null) {
            val blurred = dash.settings.privacyBlurEnabled
            val amountStr = Formatters.rupiah(dash.safeToSpend, blurred)
            views.setTextViewText(R.id.widget_amount, amountStr)

            val parts = mutableListOf<String>()
            val urgent = dash.overdueDebts.size + dash.urgentInstallmentCount.toInt() + dash.urgentRecurringCount.toInt()
            if (urgent > 0) parts += "$urgent tagihan segera"
            if (dash.dueBeforePaydayInstallments + dash.dueBeforePaydayRecurring > 0L && !blurred) {
                parts += "Tagihan ${Formatters.rupiahCompact(dash.dueBeforePaydayInstallments + dash.dueBeforePaydayRecurring)}"
            }
            if (parts.isEmpty()) parts += "Semua terkendali"
            views.setTextViewText(R.id.widget_meta, parts.joinToString("   "))
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            2001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPending)

        val quickIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(MainActivity.EXTRA_QUICK_ACTION, "QUICK_CAPTURE")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val quickPending = PendingIntent.getActivity(
            context,
            2002,
            quickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_cta, quickPending)
        return views
    }

    companion object {
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BukasWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, BukasWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}
