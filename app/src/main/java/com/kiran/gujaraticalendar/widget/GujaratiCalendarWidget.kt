package com.kiran.gujaraticalendar.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.kiran.gujaraticalendar.MainActivity
import com.kiran.gujaraticalendar.R
import com.kiran.gujaraticalendar.util.PanchangHelper
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class GujaratiCalendarWidget : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE_CHOGHADIYA ||
            intent.action == Intent.ACTION_DATE_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_TIME_CHANGED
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
        if (appWidgetIds.isNotEmpty()) {
            scheduleNextSlotRefresh(context)
        }
    }

    companion object {
        private const val ACTION_UPDATE_CHOGHADIYA = "com.kiran.gujaraticalendar.ACTION_UPDATE_CHOGHADIYA"

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val todayData = PanchangHelper.getTodayGujaratiDate()
            val (activeSlot, endTimeStr) = PanchangHelper.getCurrentChoghadiya()
            val views = RemoteViews(context.packageName, R.layout.widget_gujarati_calendar)

            views.setTextViewText(R.id.tv_gregorian_date, todayData.gregorianDate)
            views.setTextViewText(R.id.tv_gujarati_month, "${todayData.gujaratiMonth} ${todayData.paksha}")

            val tithiLine = if (todayData.festival != null) {
                "${todayData.tithi} • ${todayData.festival}"
            } else {
                todayData.tithi
            }
            views.setTextViewText(R.id.tv_tithi, tithiLine)

            // Active Choghadiya + end time
            views.setTextViewText(
                R.id.tv_active_choghadiya,
                "${activeSlot.name} (${activeSlot.quality}) • $endTimeStr સુધી"
            )

            val slotColor = when (activeSlot.quality) {
                "શુભ" -> Color.parseColor("#A5D6A7")   // Soft Green
                "મધ્યમ" -> Color.parseColor("#90CAF9") // Soft Blue
                else -> Color.parseColor("#FFAB91")    // Soft Coral
            }
            views.setTextColor(R.id.tv_active_choghadiya, slotColor)

            // Tap widget to open app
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

        private fun scheduleNextSlotRefresh(context: Context) {
            val (_, endTimeStr) = PanchangHelper.getCurrentChoghadiya()
            val formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
            val endTime = LocalTime.parse(endTimeStr, formatter)
            val now = LocalDateTime.now()

            var triggerDateTime = LocalDateTime.of(LocalDate.now(), endTime).plusSeconds(2)
            if (!triggerDateTime.isAfter(now)) {
                triggerDateTime = triggerDateTime.plusDays(1)
            }

            val triggerMillis = triggerDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val alarmIntent = Intent(context, GujaratiCalendarWidget::class.java).apply {
                action = ACTION_UPDATE_CHOGHADIYA
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                101,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.set(AlarmManager.RTC, triggerMillis, pendingIntent)
        }
    }
}
