package com.hew.phoneguard

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var refresh by remember { mutableIntStateOf(0) }
            var monitoring by remember {
                mutableStateOf(getSharedPreferences("health_alerts", MODE_PRIVATE).getBoolean("monitoring_enabled", false))
            }
            val batteryIntent = remember(refresh) {
                registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }
            val rawLevel = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val battery = if (rawLevel >= 0 && scale > 0) rawLevel * 100 / scale else -1
            val temp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val storage = StatFs(Environment.getDataDirectory().path)
            val freeStorageGb = storage.availableBytes / (1024.0 * 1024.0 * 1024.0)
            val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memory = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memory)
            val freeRamGb = memory.availMem / (1024.0 * 1024.0 * 1024.0)

            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF29B6F6),
                background = Color(0xFF070B14),
                surface = Color(0xFF111A2B)
            )) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF070B14)) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("HEW PHONE GUARD", color = Color(0xFF29B6F6), fontSize = 24.sp)
                        Text("DEVICE HEALTH", color = Color.White, fontSize = 13.sp)
                        Metric("Battery", if (battery >= 0) "$battery%" else "Unavailable", if (charging) "Charging" else "Not charging")
                        Metric("Battery temperature", if (temp >= 0) "%.1f °C".format(temp / 10f) else "Unavailable", "Sensor reading provided by Android")
                        Metric("Available storage", "%.2f GB".format(freeStorageGb), "Free internal storage")
                        Metric("Available memory", "%.2f GB".format(freeRamGb), if (memory.lowMemory) "Android reports low memory" else "No critical memory pressure reported")
                        Metric("Monitoring", if (monitoring) "Scheduled checks enabled" else "Not enabled", "Android may delay checks to save battery")
                        Button(
                            onClick = {
                                if (monitoring) {
                                    WorkManager.getInstance(this@MainActivity).cancelUniqueWork("hew_phone_health_checks")
                                    getSharedPreferences("health_alerts", MODE_PRIVATE).edit().putBoolean("monitoring_enabled", false).apply()
                                    monitoring = false
                                } else {
                                    enableMonitoring()
                                    getSharedPreferences("health_alerts", MODE_PRIVATE).edit().putBoolean("monitoring_enabled", true).apply()
                                    monitoring = true
                                }
                                refresh++
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = if (monitoring) Color(0xFF9C3B48) else Color(0xFF087FC1))
                        ) { Text(if (monitoring) "STOP HEALTH ALERTS" else "ENABLE HEALTH ALERTS") }
                        Button(
                            onClick = { refresh++ },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26364D))
                        ) { Text("REFRESH DEVICE STATUS") }
                        Text(
                            "Checks run periodically (minimum interval 15 minutes), not continuously. Android controls scheduling and may delay checks. Battery-drain warnings compare readings between checks. This app cannot prevent hardware faults, inspect every app crash, or guarantee against shutdowns.",
                            color = Color(0xFFB0BEC5), fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }

    private fun enableMonitoring() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val request = PeriodicWorkRequestBuilder<HealthCheckWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "hew_phone_health_checks",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

@Composable
private fun Metric(title: String, value: String, detail: String) {
    Column(
        Modifier.fillMaxWidth().background(Color(0xFF111A2B), RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(title, color = Color(0xFF90A4AE), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 23.sp)
        Text(detail, color = Color(0xFF29B6F6), fontSize = 11.sp)
    }
}
