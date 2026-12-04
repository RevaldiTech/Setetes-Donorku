package com.revaldi.donorku.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.revaldi.donorku.R
import com.revaldi.donorku.utils.Constants
import java.text.DateFormat
import java.util.concurrent.TimeUnit

object NotificationHelper {
    private const val PREFERENCES_NAME = "donor_reminder_preferences"
    private const val KEY_ENABLED_PREFIX = "reminder_enabled_"
    private const val KEY_CUSTOM_PREFIX = "custom_reminder_"
    private const val KEY_CUSTOM_TITLE_PREFIX = "custom_reminder_title_"
    private const val KEY_DONATION_PREFIX = "next_donation_"
    private const val KEY_HOUR_PREFIX = "reminder_hour_"
    private const val KEY_MINUTE_PREFIX = "reminder_minute_"
    private const val ACTION_REMINDER = "com.revaldi.donorku.ACTION_DONOR_REMINDER"
    private const val EXTRA_USER_ID = "user_id"
    private const val EXTRA_REQUEST_ID = "request_id"
    private const val EXTRA_MESSAGE = "message"
    private const val EXTRA_SCHEDULED_AT = "scheduled_at"
    private const val CUSTOM_ID = 1001
    private const val DAY_BEFORE_ID = 1002
    private const val DONATION_DAY_ID = 1003

    fun isDonorReminderEnabled(context: Context, userId: String): Boolean =
        preferences(context).getBoolean(KEY_ENABLED_PREFIX + userId, false)

    fun setDonorReminderEnabled(context: Context, userId: String, enabled: Boolean) {
        preferences(context).edit().putBoolean(KEY_ENABLED_PREFIX + userId, enabled).apply()
        if (enabled) {
            scheduleSavedReminders(context, userId)
        } else {
            cancelAllReminders(context, userId)
        }
    }

    fun scheduleCustomReminder(
        context: Context,
        userId: String,
        atMillis: Long,
        title: String = "Pengingat donor"
    ) {
        if (atMillis <= System.currentTimeMillis() || userId.isBlank()) return
        val safeTitle = title.trim().take(60).ifBlank { "Pengingat donor" }
        preferences(context).edit()
            .putLong(KEY_CUSTOM_PREFIX + userId, atMillis)
            .putString(KEY_CUSTOM_TITLE_PREFIX + userId, safeTitle)
            .apply()
        schedule(context, userId, CUSTOM_ID, atMillis, safeTitle)
    }

    fun scheduleSavedReminders(context: Context, userId: String) {
        if (!isDonorReminderEnabled(context, userId)) return
        val prefs = preferences(context)
        val customAt = prefs.getLong(KEY_CUSTOM_PREFIX + userId, 0L)
        val title = prefs.getString(KEY_CUSTOM_TITLE_PREFIX + userId, "Pengingat donor") ?: "Pengingat donor"
        if (customAt > System.currentTimeMillis()) {
            schedule(context, userId, CUSTOM_ID, customAt, title)
        }
    }

    fun rescheduleAll(context: Context) {
        preferences(context).all.keys
            .filter { it.startsWith(KEY_ENABLED_PREFIX) }
            .map { it.removePrefix(KEY_ENABLED_PREFIX) }
            .filter { isDonorReminderEnabled(context, it) }
            .forEach { scheduleSavedReminders(context, it) }
    }

    fun cancelLegacyDonationReminders(context: Context, userId: String) {
        preferences(context).edit()
            .remove(KEY_DONATION_PREFIX + userId)
            .remove(KEY_HOUR_PREFIX + userId)
            .remove(KEY_MINUTE_PREFIX + userId)
            .apply()
        cancelReminder(context, userId, DAY_BEFORE_ID)
        cancelReminder(context, userId, DONATION_DAY_ID)
    }

    fun cancelAllReminders(context: Context, userId: String) {
        preferences(context).edit()
            .remove(KEY_CUSTOM_PREFIX + userId)
            .remove(KEY_CUSTOM_TITLE_PREFIX + userId)
            .remove(KEY_DONATION_PREFIX + userId)
            .apply()
        cancelReminder(context, userId, CUSTOM_ID)
        cancelReminder(context, userId, DAY_BEFORE_ID)
        cancelReminder(context, userId, DONATION_DAY_ID)
    }

    private fun schedule(
        context: Context,
        userId: String,
        requestId: Int,
        atMillis: Long,
        message: String
    ) {
        if (!isDonorReminderEnabled(context, userId) || atMillis <= System.currentTimeMillis()) return
        cancelReminder(context, userId, requestId)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canScheduleExactAlarms(context)) {
            enqueueFlexibleReminder(context, userId, requestId, atMillis, message)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = alarmPendingIntent(context, userId, requestId, message, atMillis)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, atMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            enqueueFlexibleReminder(context, userId, requestId, atMillis, message)
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()

    private fun alarmPendingIntent(
        context: Context,
        userId: String,
        requestId: Int,
        message: String,
        scheduledAt: Long = 0L
    ): PendingIntent {
        val intent = Intent(context, DonorReminderReceiver::class.java)
            .setAction(ACTION_REMINDER)
            .putExtra(EXTRA_USER_ID, userId)
            .putExtra(EXTRA_REQUEST_ID, requestId)
            .putExtra(EXTRA_MESSAGE, message)
            .putExtra(EXTRA_SCHEDULED_AT, scheduledAt)
        return PendingIntent.getBroadcast(
            context,
            requestCode(userId, requestId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun cancelReminder(context: Context, userId: String, requestId: Int) {
        val workName = workName(userId, requestId)
        WorkManager.getInstance(context).cancelUniqueWork(workName)
        val pendingIntent = alarmPendingIntent(context, userId, requestId, "")
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pendingIntent)
    }

    private fun enqueueFlexibleReminder(
        context: Context,
        userId: String,
        requestId: Int,
        atMillis: Long,
        message: String
    ) {
        val delay = (atMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<DonorReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                Data.Builder()
                    .putString(EXTRA_USER_ID, userId)
                    .putInt(EXTRA_REQUEST_ID, requestId)
                    .putString(EXTRA_MESSAGE, message)
                    .putLong(EXTRA_SCHEDULED_AT, atMillis)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(userId, requestId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    private fun workName(userId: String, requestId: Int) = "donor_reminder_${userId}_$requestId"
    private fun requestCode(userId: String, requestId: Int) = 31 * userId.hashCode() + requestId
    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun showReminderNotification(context: Context, message: String, notificationId: Int, scheduledAt: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return

        createNotificationChannel(context)
        val openAppIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent ?: Intent(),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(scheduledAt)
        val notification = NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_blood_drop)
            .setContentTitle(context.getString(R.string.pengingat_donor))
            .setContentText("$message • $time")
            .setStyle(NotificationCompat.BigTextStyle().bigText("$message • $time"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                Constants.NOTIFICATION_CHANNEL_ID,
                Constants.NOTIFICATION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Pengingat jadwal donor darah" }
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }

        val oldDonationUsers = preferences(context).all.keys
            .filter { it.startsWith(KEY_DONATION_PREFIX) }
            .map { it.removePrefix(KEY_DONATION_PREFIX) }
        oldDonationUsers.forEach { cancelLegacyDonationReminders(context, it) }

        // Remove the previous one-off 90-day WorkManager request after upgrading.
        WorkManager.getInstance(context).cancelUniqueWork("donor_reminder_work")
    }

    internal fun enabled(context: Context, userId: String) = isDonorReminderEnabled(context, userId)
    internal fun requestId(intent: Intent) = intent.getIntExtra(EXTRA_REQUEST_ID, CUSTOM_ID)
    internal fun userId(intent: Intent) = intent.getStringExtra(EXTRA_USER_ID).orEmpty()
    internal fun message(intent: Intent) = intent.getStringExtra(EXTRA_MESSAGE).orEmpty()
    internal fun scheduledAt(intent: Intent) = intent.getLongExtra(EXTRA_SCHEDULED_AT, 0L)
}

class DonorReminderWorker(context: Context, workerParams: WorkerParameters) : Worker(context, workerParams) {
    override fun doWork(): Result {
        val userId = inputData.getString("user_id").orEmpty()
        if (!NotificationHelper.enabled(applicationContext, userId)) return Result.success()
        val requestId = inputData.getInt("request_id", 1001)
        val scheduledAt = inputData.getLong("scheduled_at", System.currentTimeMillis())
        NotificationHelper.showReminderNotification(
            applicationContext,
            inputData.getString("message").orEmpty(),
            requestId,
            scheduledAt
        )
        return Result.success()
    }
}
