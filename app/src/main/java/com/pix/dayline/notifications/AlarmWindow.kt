package com.pix.dayline.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.pix.dayline.data.BetaUpdateScheduler
import com.pix.dayline.data.DaylineStore
import com.pix.dayline.model.DaylineItem
import com.pix.dayline.widgets.DaylineWidgetUpdater
import java.time.LocalDateTime

internal const val ALARM_WINDOW_HOURS = 24L
internal const val MAX_WINDOW_ITEMS = 48

/** Keep only the nearest occurrences in the system alarm queue, not the entire calendar. */
internal fun boundedAlarmCandidates(
    items: List<DaylineItem>,
    now: LocalDateTime,
    trigger: (DaylineItem, LocalDateTime) -> LocalDateTime?
): List<DaylineItem> = items.asSequence()
    .mapNotNull { item -> trigger(item, now)?.takeIf { !it.isAfter(now.plusHours(ALARM_WINDOW_HOURS)) }
        ?.let { item to it } }
    .sortedBy { it.second }.take(MAX_WINDOW_ITEMS).map { it.first }.toList()

object AlarmWindow {
    private const val PREFS = "dayline_alarm_window"
    const val ACTION_REFRESH_WINDOW = "com.pix.dayline.REFRESH_ALARM_WINDOW"

    internal fun replaceTracked(context: Context, key: String, ids: Set<String>, cancel: (String) -> Unit) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = prefs.getStringSet(key, emptySet()).orEmpty().toSet()
        // Cancel retained IDs too, to account for edited time/recurrence.
        previous.forEach { runCatching { cancel(it) } }
        prefs.edit().putStringSet(key, ids).apply()
    }

    @Synchronized
    fun sync(context: Context) {
        val app = context.applicationContext
        val store = DaylineStore(app)
        val items = store.loadItems()
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("recovered_v1", false)) {
            // Recover from the former unbounded scheduler without modifying any calendar data.
            val cleared = if (Build.VERSION.SDK_INT >= 34) runCatching {
                (app.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancelAll()
            }.isSuccess else false
            if (!cleared) items.forEach {
                runCatching { NotificationScheduler.cancelAlarmOnly(app, it.id) }
                runCatching { NowActivityScheduler.cancelAlarms(app, it.id) }
            }
            prefs.edit().putBoolean("recovered_v1", true).apply()
            // cancelAll also clears the beta check alarm, so rebuild it below.
            runCatching { BetaUpdateScheduler.sync(app) }
        }
        runCatching { NotificationScheduler.syncAll(app, items) }
        runCatching {
            if (store.loadNowActivityEnabled()) NowActivityScheduler.syncAll(app, items)
            else NowActivityScheduler.cancelAll(app, items)
        }
        val pending = PendingIntent.getBroadcast(app, 130014,
            Intent(app, NowActivityReceiver::class.java).setAction(ACTION_REFRESH_WINDOW),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        runCatching {
            (app.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 60L * 60L * 1000L, pending
            )
        }
    }
}
