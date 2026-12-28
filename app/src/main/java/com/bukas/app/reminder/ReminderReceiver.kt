package com.bukas.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bukas.app.core.BukasRepository
import kotlinx.coroutines.runBlocking

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        runBlocking {
            try {
                val repo = BukasRepository.getInstance(context.applicationContext)
                val snap = repo.getReminderSnapshot()
                val shouldNotify = snap.reminderEnabled && (
                    (snap.isPayday && snap.activeIOweCount > 0) ||
                        snap.overdueCount > 0 ||
                        snap.dueTodayCount > 0 ||
                        snap.dueTomorrowCount > 0
                    )
                if (shouldNotify) {
                    NotificationHelper.showReminder(
                        context = context.applicationContext,
                        title = snap.summaryTitle,
                        body = snap.summaryBody
                    )
                }
            } catch (_: Exception) {
                // Ignore safely on background wake
            }
        }
    }
}
