package com.roozyar.app.core.notifications

import com.roozyar.app.core.locale.AppStrings

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.roozyar.app.MainActivity
import com.roozyar.app.R

object Notifications {
    const val CHANNEL_REMINDERS = "reminders"

    private const val HABIT_ID_OFFSET = 1_000_000
    const val FOCUS_NOTIFICATION_ID = 2_000_000

    fun taskNotificationId(taskId: Long): Int = taskId.toInt()

    fun habitNotificationId(habitId: Long): Int = HABIT_ID_OFFSET + habitId.toInt()

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_REMINDERS, AppStrings.get(R.string.msg_008), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = AppStrings.get(R.string.msg_009)
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    /** Shows a reminder. Silently does nothing when the user has not granted notification permission. */
    fun show(context: Context, notificationId: Int, title: String, text: String) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!allowed || !NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
