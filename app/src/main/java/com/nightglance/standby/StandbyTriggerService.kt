package com.nightglance.standby

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.Surface
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlin.math.abs

/**
 * Watches for the screen turning off while the phone lies in landscape, then opens
 * the standby screen. Android cannot draw on a screen that is off, so the standby
 * activity turns the display back on at a low brightness.
 */
class StandbyTriggerService : Service(), SensorEventListener {

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> onScreenOff()
                Intent.ACTION_SCREEN_ON -> onScreenOn()
            }
        }
    }

    private var screenOff = false
    private var lastShownAt = 0L
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var sensorUntil = 0L
    private var gravityX = 0f
    private var gravityY = 0f

    override fun onCreate() {
        super.onCreate()
        createChannels()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        screenOff = !isInteractive()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this,
            FOREGROUND_ID,
            foregroundNotification(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
        )
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Exception) {
        }
        stopSensor()
        super.onDestroy()
    }

    private fun onScreenOff() {
        screenOff = true
        if (isLandscape()) trigger()
        else startSensorWindow()
    }

    private fun onScreenOn() {
        screenOff = false
        stopSensor()
    }

    private fun isInteractive(): Boolean {
        val power = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return power.isInteractive
    }

    private fun isLandscape(): Boolean {
        val manager = getSystemService(DisplayManager::class.java) ?: return false
        val display = manager.getDisplay(android.view.Display.DEFAULT_DISPLAY) ?: return false
        @Suppress("DEPRECATION")
        val rotation = display.rotation
        return rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270
    }

    private fun startSensorWindow() {
        if (sensorManager != null) return
        val manager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
        val sensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        sensorManager = manager
        accelerometer = sensor
        sensorUntil = SystemClock.elapsedRealtime() + SENSOR_WINDOW_MS
        gravityX = 0f
        gravityY = 0f
        manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    private fun stopSensor() {
        val manager = sensorManager ?: return
        manager.unregisterListener(this)
        sensorManager = null
        accelerometer = null
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!screenOff) {
            stopSensor()
            return
        }
        if (SystemClock.elapsedRealtime() > sensorUntil) {
            stopSensor()
            return
        }
        gravityX += 0.2f * (event.values[0] - gravityX)
        gravityY += 0.2f * (event.values[1] - gravityY)
        if (abs(gravityX) > 6.5f && abs(gravityY) < 4f) trigger()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun trigger() {
        if (!screenOff) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastShownAt < COOLDOWN_MS) return
        lastShownAt = now
        stopSensor()

        val intent = Intent(this, StandbyActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        if (Settings.canDrawOverlays(this)) {
            try {
                startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        showFullScreenNotification(intent)
    }

    private fun showFullScreenNotification(intent: Intent) {
        val pending = PendingIntent.getActivity(
            this,
            100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, TRIGGER_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("StandByMe")
            .setContentText("Screen off in landscape")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setFullScreenIntent(pending, true)
            .build()
        try {
            NotificationManagerCompat.from(this).notify(TRIGGER_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    private fun foregroundNotification(): android.app.Notification {
        val open = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, FOREGROUND_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("StandByMe is on")
            .setContentText("Waiting for the screen to turn off in landscape")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setContentIntent(open)
            .build()
    }

    private fun createChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val foreground = NotificationChannel(
            FOREGROUND_CHANNEL,
            "StandByMe watcher",
            NotificationManager.IMPORTANCE_MIN
        ).apply { description = "Keeps the standby watcher running." }
        val trigger = NotificationChannel(
            TRIGGER_CHANNEL,
            "StandByMe screen",
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Opens the standby screen when the display is off in landscape." }
        manager.createNotificationChannel(foreground)
        manager.createNotificationChannel(trigger)
    }

    companion object {
        private const val FOREGROUND_CHANNEL = "standby_watcher"
        private const val TRIGGER_CHANNEL = "standby_open"
        private const val FOREGROUND_ID = 11
        private const val TRIGGER_ID = 12
        private const val COOLDOWN_MS = 20_000L
        private const val SENSOR_WINDOW_MS = 60_000L

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, StandbyTriggerService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, StandbyTriggerService::class.java))
        }
    }
}
