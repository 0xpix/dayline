package com.pix.dayline.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pix.dayline.data.BetaUpdateScheduler
import com.pix.dayline.data.DaylineStore
import com.pix.dayline.widgets.DaylineWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val supported = intent.action in setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED
        )
        if (!supported) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val store = DaylineStore(appContext)
                runCatching { AlarmWindow.sync(appContext) }
                runCatching { DaylineWidgetUpdater.updateAll(appContext) }
                store.saveWidgetRefreshAt()
                runCatching { BetaUpdateScheduler.sync(appContext) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
