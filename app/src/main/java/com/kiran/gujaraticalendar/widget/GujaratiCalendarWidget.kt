package com.kiran.gujaraticalendar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.kiran.gujaraticalendar.MainActivity
import com.kiran.gujaraticalendar.R
import com.kiran.gujaraticalendar.util.PanchangHelper

class GujaratiCalendarWidget : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_DATE_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, GujaratiCalendarWidget::class.java))
            onUpdate(context, manager, ids)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val todayData = PanchangHelper.getTodayGujaratiDate()
            val views = RemoteViews(context.packageName, R.layout.widget_gujarati_calendar)

            views.setTextViewText(R.id.tv_gregorian_date, todayData.gregorianDate)
            views.setTextViewText(R.id.tv_gujarati_month, "${todayData.gujaratiMonth} ${todayData.paksha}")

            val tithiLine = if (todayData.festival != null) {
                "${todayData.tithi} • ${todayData.festival}"
            } else {
                todayData.tithi
            }
            views.setTextViewText(R.id.tv_tithi, tithiLine)

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
