package com.hew.phoneguard

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val rawLevel = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val battery = if (rawLevel >= 0 && scale > 0) rawLevel * 100 / scale else -1
        val temp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF29B6F6),
                background = Color(0xFF070B14),
                surface = Color(0xFF111A2B)
            )) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF070B14)) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Text("HEW PHONE GUARD", color = Color(0xFF29B6F6), fontSize = 24.sp)
                        Text("DEVICE HEALTH", color = Color.White, fontSize = 13.sp)
                        Metric("Battery", if (battery >= 0) "$battery%" else "Unavailable", if (charging) "Charging" else "Not charging")
                        Metric("Battery temperature", if (temp >= 0) "%.1f °C".format(temp / 10f) else "Unavailable", "Reported by Android battery sensor")
                        Metric("Monitoring", "Dashboard active", "Battery snapshot captured when app opens")
                        Text(
                            "Background monitoring and crash diagnosis are limited by Android. This app cannot prevent hardware faults or guarantee protection from shutdowns.",
                            color = Color(0xFFB0BEC5), fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Metric(title: String, value: String, detail: String) {
    Column(
        Modifier.fillMaxWidth().background(Color(0xFF111A2B), RoundedCornerShape(16.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = Color(0xFF90A4AE), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 25.sp)
        Text(detail, color = Color(0xFF29B6F6), fontSize = 12.sp)
    }
}
