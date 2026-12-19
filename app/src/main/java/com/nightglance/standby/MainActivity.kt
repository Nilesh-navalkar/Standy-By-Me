package com.nightglance.standby

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.nightglance.standby.ui.Palette
import com.nightglance.standby.ui.StandbyTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StandbyTheme {
                SetupScreen()
            }
        }
    }
}

@Composable
private fun SetupScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("standby", Context.MODE_PRIVATE) }

    var auto by remember { mutableStateOf(prefs.getBoolean("auto", false)) }
    var listener by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf(false) }
    var notifications by remember { mutableStateOf(false) }
    var fullScreen by remember { mutableStateOf(false) }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { notifications = it }

    LaunchedEffect(Unit) {
        while (true) {
            listener = hasNotificationAccess(context)
            overlay = Settings.canDrawOverlays(context)
            notifications = Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            fullScreen = Build.VERSION.SDK_INT < 34 || canUseFullScreen(context)
            delay(1000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 40.dp)
    ) {
        Text("STANDBYME", color = Palette.Amber, fontSize = 13.sp, letterSpacing = 6.sp)
        Spacer(Modifier.height(10.dp))
        Text(
            "A quiet landscape clock for the night",
            color = Palette.Text,
            fontSize = 28.sp,
            fontWeight = FontWeight.Light
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Leave the phone in landscape on a stand. When the screen goes off, the standby screen wakes at low brightness with two carousels: clocks, calculator and timer on the left, date, calendar, music and stopwatch on the right.",
            color = Palette.TextDim,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        Spacer(Modifier.height(28.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Palette.Surface)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Automatic standby", color = Palette.Text, fontSize = 15.sp)
                Text(
                    text = if (auto) "On: watch for screen off in landscape" else "Off",
                    color = Palette.TextDim,
                    fontSize = 11.sp
                )
            }
            Switch(
                checked = auto,
                onCheckedChange = { on ->
                    auto = on
                    prefs.edit().putBoolean("auto", on).apply()
                    if (on) StandbyTriggerService.start(context) else StandbyTriggerService.stop(context)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Palette.Amber,
                    checkedTrackColor = Palette.SurfaceHigh,
                    uncheckedThumbColor = Palette.TextDim,
                    uncheckedTrackColor = Palette.SurfaceHigh
                )
            )
        }

        Spacer(Modifier.height(26.dp))
        Text("PERMISSIONS", color = Palette.Outline, fontSize = 10.sp, letterSpacing = 3.sp)
        Spacer(Modifier.height(10.dp))

        PermissionRow(
            title = "Notification access",
            detail = "Reads the title, artist and playback state from YouTube Music",
            granted = listener
        ) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }

        PermissionRow(
            title = "Show over other apps",
            detail = "Lets the standby screen open while the display is off",
            granted = overlay
        ) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + context.packageName)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }

        PermissionRow(
            title = "Notifications",
            detail = "Keeps the watcher running in the background",
            granted = notifications
        ) {
            if (Build.VERSION.SDK_INT >= 33) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (Build.VERSION.SDK_INT >= 34) {
            PermissionRow(
                title = "Full screen notifications",
                detail = "Fallback for opening the screen when overlay is not allowed",
                granted = fullScreen
            ) {
                val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                    .setData(Uri.parse("package:" + context.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            }
        }

        Spacer(Modifier.height(30.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Palette.Amber.copy(alpha = 0.12f))
                .clickable {
                    context.startActivity(
                        Intent(context, StandbyActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Preview standby", color = Palette.Amber, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "The screen is held on at about 12% brightness while standby is open. Close it with the small \u00D7 in the top right corner.",
            color = Palette.Outline,
            fontSize = 10.sp,
            lineHeight = 15.sp,
            fontFamily = FontFamily.Default
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    detail: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (granted) Palette.Teal else Palette.Rose)
        )
        Column(Modifier.weight(1f)) {
            Text(title, color = Palette.Text, fontSize = 14.sp)
            Text(detail, color = Palette.TextDim, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Text(if (granted) "OK" else "SET", color = if (granted) Palette.Teal else Palette.Amber, fontSize = 10.sp, letterSpacing = 2.sp)
    }
    Spacer(Modifier.height(8.dp))
}

@androidx.annotation.RequiresApi(34)
private fun canUseFullScreen(context: Context): Boolean {
    val manager = context.getSystemService(android.app.NotificationManager::class.java) ?: return false
    return manager.canUseFullScreenIntent()
}

private fun hasNotificationAccess(context: Context): Boolean {
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
    return enabled != null && enabled.contains(context.packageName)
}
