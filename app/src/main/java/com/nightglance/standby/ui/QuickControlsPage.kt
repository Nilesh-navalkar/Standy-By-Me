package com.nightglance.standby.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun QuickControlsPage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audio = remember(context) {
        runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
    }

    // Brightness of the standby window only, so the rest of the phone is not changed.
    var brightness by remember {
        val start = runCatching { activity?.window?.attributes?.screenBrightness }
            .getOrNull()?.takeIf { it > 0f } ?: 0.12f
        mutableFloatStateOf(start.coerceIn(0.01f, 1f))
    }

    var volume by remember {
        val cur = runCatching { audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0 }.getOrDefault(0)
        val max = runCatching { audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 1 }.getOrDefault(1).coerceAtLeast(1)
        mutableIntStateOf((cur * 100 / max).coerceIn(0, 100))
    }

    var torchOn by remember { mutableStateOf(false) }
    val torchId = remember(context) {
        runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            cm?.cameraIdList?.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }
    val cameraManager = remember(context) {
        runCatching { context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }.getOrNull()
    }

    fun setBrightness(value: Float) {
        brightness = value.coerceIn(0.01f, 1f)
        runCatching {
            val window = activity?.window ?: return@runCatching
            val attrs = window.attributes
            attrs.screenBrightness = brightness
            window.attributes = attrs
        }
    }

    fun setVolume(percent: Int) {
        volume = percent.coerceIn(0, 100)
        runCatching {
            val am = audio ?: return@runCatching
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, (max * volume / 100f).toInt().coerceIn(0, max), 0)
        }
    }

    fun setTorch(on: Boolean) {
        val id = torchId ?: return
        runCatching {
            cameraManager?.setTorchMode(id, on)
            torchOn = on
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.Center) {
        Text("CONTROLS", color = Palette.TextDim, fontSize = 10.sp, letterSpacing = 3.sp, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(12.dp))
        ControlSlider(
            label = "BRIGHTNESS",
            value = "${(brightness * 100f).toInt()}%",
            fraction = brightness,
            onChange = { setBrightness(it) }
        )

        Spacer(Modifier.height(14.dp))
        ControlSlider(
            label = "VOLUME",
            value = "$volume%",
            fraction = volume / 100f,
            onChange = { setVolume((it * 100f).toInt()) }
        )

        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("FLASHLIGHT", color = Palette.TextDim, fontSize = 9.sp, letterSpacing = 2.sp)
                Text(
                    text = when {
                        torchId == null -> "No flashlight on this phone"
                        torchOn -> "On"
                        else -> "Off"
                    },
                    color = Palette.TextDim.copy(alpha = 0.7f),
                    fontSize = 10.sp
                )
            }
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(if (torchOn) Palette.Amber.copy(alpha = 0.2f) else Palette.SurfaceHigh)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = torchId != null
                    ) { setTorch(!torchOn) }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (torchOn) "TURN OFF" else "TURN ON",
                    color = if (torchId == null) Palette.Outline else if (torchOn) Palette.Amber else Palette.Text,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun ControlSlider(
    label: String,
    value: String,
    fraction: Float,
    onChange: (Float) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Palette.TextDim, fontSize = 9.sp, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
            Text(value, color = Palette.Text, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Slider(
            value = fraction.coerceIn(0f, 1f),
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().height(32.dp),
            colors = SliderDefaults.colors(
                thumbColor = Palette.Amber,
                activeTrackColor = Palette.Teal,
                inactiveTrackColor = Palette.Outline,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            )
        )
    }
}
