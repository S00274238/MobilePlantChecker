package com.example.myplantchecker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

private const val CHANNEL = "watering"
private const val NOTIFICATION_ID = 1
const val REMINDER_WORK = "daily_watering"

fun notificationsAllowed(context: Context): Boolean {
    val manager = requireNotNull(context.getSystemService(NotificationManager::class.java))
    if (!manager.areNotificationsEnabled()) return false
    return Build.VERSION.SDK_INT < 26 ||
        manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
}

fun setReminders(context: Context, enabled: Boolean) {
    val work = WorkManager.getInstance(context)
    if (enabled) {
        val request = PeriodicWorkRequestBuilder<WateringWorker>(1, TimeUnit.DAYS).build()
        work.enqueueUniquePeriodicWork(REMINDER_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    } else {
        work.cancelUniqueWork(REMINDER_WORK)
        requireNotNull(context.getSystemService(NotificationManager::class.java)).cancel(NOTIFICATION_ID)
    }
}

class WateringWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val context = applicationContext as PlantCheckApplication
        if (!notificationsAllowed(context)) return Result.success()
        val plants = context.plantRepository.dashboard.first()
        val now = System.currentTimeMillis()
        val count = plants.count { plant ->
            val last = plant.lastWatered ?: return@count false
            nextWateringDay(last, plant.wateringIntervalDays) <= now
        }
        val manager = requireNotNull(context.getSystemService(NotificationManager::class.java))
        if (count == 0) {
            manager.cancel(NOTIFICATION_ID)
            return Result.success()
        }
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL, context.getString(R.string.watering_list), NotificationManager.IMPORTANCE_DEFAULT
            ))
        }
        val intent = Intent(context, MainActivity::class.java)
        val openApp = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_water)
            .setContentTitle(context.getString(R.string.watering_list))
            .setContentText(context.resources.getQuantityString(R.plurals.watering_due, count, count))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        if (!isStopped && notificationsAllowed(context)) manager.notify(NOTIFICATION_ID, notification)
        return Result.success()
    }
}
