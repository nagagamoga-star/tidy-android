package com.naga.tidy.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.naga.tidy.MainActivity
import com.naga.tidy.data.Prefs
import com.naga.tidy.data.Scanner
import com.naga.tidy.data.TrashManager
import com.naga.tidy.data.formatBytes
import java.util.concurrent.TimeUnit

/**
 * Weekly background check. Android does not allow continuous storage
 * monitoring, so instead Tidy wakes once a week, measures old files in
 * Downloads, purges expired trash, and notifies only if there is more
 * than 500 MB worth tidying. It never deletes user files.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!Prefs.reminderEnabled(applicationContext)) return Result.success()
        if (!Environment.isExternalStorageManager()) return Result.success()

        TrashManager.purgeExpired()

        val oldBytes = Scanner.oldDownloadsBytes(Prefs.oldDays(applicationContext))
        if (oldBytes > 500L * 1024 * 1024) {
            notifyOldFiles(oldBytes)
        }
        return Result.success()
    }

    private fun notifyOldFiles(oldBytes: Long) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Tidy reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Weekly old-files reminder"
            }
        )

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Time for a tidy?")
            .setContentText(
                "${formatBytes(oldBytes)} of old files found in Downloads. " +
                    "Tap to review — nothing is deleted without you."
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "${formatBytes(oldBytes)} of old files found in Downloads. " +
                        "Tap to review — nothing is deleted without you."
                )
            )
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Notification permission revoked between check and post; ignore.
        }
    }

    companion object {
        private const val CHANNEL_ID = "tidy_reminders"
        private const val NOTIFICATION_ID = 1001
        private const val WORK_NAME = "tidy_weekly_reminder"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(7, TimeUnit.DAYS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
