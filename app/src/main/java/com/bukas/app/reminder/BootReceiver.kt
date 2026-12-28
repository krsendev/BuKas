package com.bukas.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bukas.app.core.BukasRepository
import kotlinx.coroutines.runBlocking

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        runBlocking {
            try {
                val settings = BukasRepository.getInstance(context.applicationContext).getSettings()
                ReminderScheduler.scheduleDaily(
                    context.applicationContext,
                    settings.reminderEnabled,
                    settings.reminderHour,
                    settings.reminderMinute
                )
            } catch (_: Exception) {
                // Safe no-op
            }
        }
    }
}
