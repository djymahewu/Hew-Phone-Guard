package com.hew.phoneguard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.app.ActivityManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Worker
import androidx.work.WorkerParameters

class HealthCheckWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val battery = applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val levelRaw = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val level = if (levelRaw >= 0 && scale > 0) levelRaw * 100 / scale else -1
        val tempTenths = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val tempC = if (tempTenths >= 0) tempTenths / 10f else -1f
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
        val manager = applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)
        val availableRamGb = memory.availMem / (1024.0 * 1024.0 * 1024.0)

        val prefs = applicationContext.getSharedPreferences("health_alerts", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val previousLevel = prefs.getInt("previous_level", -1)
        val previousTime = prefs.getLong("previous_time", 0L)
        val elapsed = now - previousTime
        val alerts = mutableListOf<String>()

        if (level in 0..15) alerts.add("Battery is low: $level%. Consider charging.")
        if (tempC >= 45f) alerts.add("Battery temperature is high: %.1f °C. Pause heavy use and let the phone cool.".format(tempC))
        if (freeGb < 1.0) alerts.add("Phone storage is nearly full: %.1f GB free.".format(freeGb))
        if (memory.lowMemory) alerts.add("Android reports low available memory (about %.1f GB free).".format(availableRamGb))
        if (!charging && level >= 0 && previousLevel >= 0 && elapsed in 15 * 60 * 1000L..60 * 60 * 1000L) {
            val drop = previousLevel - level
            if (drop >= 8) alerts.add("Battery dropped $drop% since the previous check. Heavy use, signal conditions, or battery ageing may contribute.")
        }

        if (level >= 0) {
            prefs.edit().putInt("previous_level", level).putLong("previous_time", now).apply()
        }
        if (alerts.isNotEmpty()) {
            val last = prefs.getLong("last_alert", 0L)
            if (now - last >= 60 * 60 * 1000L) {
                postAlert(alerts.joinToString("\n"))
                prefs.edit().putLong("last_alert", now).apply()
            }
        }
        return Result.success()
    }

    private fun postAlert(message: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Phone health alerts", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("HEW PHONE GUARD alert")
            .setContentText("A device health check found something to review.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(applicationContext).notify(1001, notification)
        } catch (_: SecurityException) {
            // Notifications require user permission on Android 13 and newer.
        }
    }

    companion object {
        const val CHANNEL_ID = "hew_phone_health"
    }
}
