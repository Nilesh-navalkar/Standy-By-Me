package com.nightglance.standby.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private data class DeviceStats(
    val batteryPercent: Int,
    val batteryState: String,
    val charging: Boolean,
    val tempC: Float?,
    val network: String,
    val freeRamMb: Long,
    val freeStorageGb: Float,
    val uptime: String
)

private fun readStats(context: Context): DeviceStats {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    val sticky = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull()
    val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val percent = when {
        level >= 0 && scale > 0 -> level * 100 / scale
        else -> runCatching { bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1 }.getOrDefault(-1)
    }.coerceIn(0, 100)

    val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val plugged = sticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL || plugged != 0
    val state = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "CHARGING"
        BatteryManager.BATTERY_STATUS_FULL -> "FULL"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "ON BATTERY"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "NOT CHARGING"
        else -> if (plugged != 0) "PLUGGED IN" else "ON BATTERY"
    }
    val tempRaw = sticky?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
    val tempC = if (tempRaw == Int.MIN_VALUE) null else tempRaw / 10f

    val network = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        when {
            caps == null -> "OFFLINE"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WI-FI"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "MOBILE"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETHERNET"
            else -> "ONLINE"
        }
    }.getOrDefault("OFFLINE")

    val freeRam = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        info.availMem / (1024L * 1024L)
    }.getOrDefault(0L)

    val freeGb = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        stat.availableBytes.toFloat() / (1024f * 1024f * 1024f)
    }.getOrDefault(0f)

    val up = SystemClock.elapsedRealtime() / 1000L
    val uptime = String.format(Locale.US, "%dh %02dm", up / 3600L, (up % 3600L) / 60L)

    return DeviceStats(percent, state, charging, tempC, network, freeRam, freeGb, uptime)
}

@Composable
fun DashboardPage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val tick = rememberTick(5_000L)
    val stats = remember(tick) { readStats(context) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.Center) {
        Text("STATUS", color = Palette.TextDim, fontSize = 10.sp, letterSpacing = 3.sp, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${stats.batteryPercent}%",
                color = if (stats.charging) Palette.Amber else Palette.Text,
                fontSize = 40.sp,
                fontWeight = FontWeight.Light
            )
            Spacer(Modifier.fillMaxWidth(0.06f))
            Text(
                text = stats.batteryState,
                color = if (stats.charging) Palette.Teal else Palette.TextDim,
                fontSize = 9.sp,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Spacer(Modifier.height(10.dp))
        StatRow("Battery temp", stats.tempC?.let { String.format(Locale.US, "%.1f °C", it) } ?: "—")
        StatRow("Network", stats.network)
        StatRow("Free RAM", "${stats.freeRamMb} MB")
        StatRow("Free space", String.format(Locale.US, "%.1f GB", stats.freeStorageGb))
        StatRow("Awake for", stats.uptime)
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().height(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Palette.TextDim, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Text(value, color = Palette.Text, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
