package com.gebze.namaz

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class CountdownWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refreshAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) refreshAll(context)
    }

    companion object {
        const val ACTION_REFRESH = "com.gebze.namaz.REFRESH"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CountdownWidget::class.java))
            if (ids.isEmpty()) return
            val now = System.currentTimeMillis()
            val loc = LocationStore.load(context)
            val (index, target) = PrayerTimes.next(now, loc.lat, loc.lng)
            val views = RemoteViews(context.packageName, R.layout.widget)
            views.setTextViewText(R.id.wName, PrayerTimes.NAMES[index] + " vaktine")
            views.setChronometerCountDown(R.id.wTimer, true)
            views.setChronometer(R.id.wTimer, SystemClock.elapsedRealtime() + (target - now), null, true)
            val fmt = SimpleDateFormat("HH:mm", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone("Europe/Istanbul")
            views.setTextViewText(R.id.wAt, PrayerTimes.NAMES[index] + " " + fmt.format(target))
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.root, open)
            for (id in ids) manager.updateAppWidget(id, views)

            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val refresh = PendingIntent.getBroadcast(
                context, 1,
                Intent(context, CountdownWidget::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target + 1500, refresh)
        }
    }
}
