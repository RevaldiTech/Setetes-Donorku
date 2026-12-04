package com.revaldi.donorku.notification

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DonorReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                NotificationHelper.rescheduleAll(context)
            }
            else -> {
                val userId = NotificationHelper.userId(intent)
                if (!NotificationHelper.enabled(context, userId)) return
                val requestId = NotificationHelper.requestId(intent)
                val scheduledAt = NotificationHelper.scheduledAt(intent)
                NotificationHelper.showReminderNotification(
                    context,
                    NotificationHelper.message(intent),
                    requestId,
                    scheduledAt
                )
            }
        }
    }
}
