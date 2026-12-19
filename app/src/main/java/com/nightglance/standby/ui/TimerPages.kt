package com.nightglance.standby.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

fun formatDuration(ms: Long): String {
    val total = (ms.coerceAtLeast(0)) / 1000
    val m = total / 60
    val s = total % 60
    return String.format("%02d:%02d", m, s)
}

fun formatStopwatch(ms: Long): String {
    val total = ms.coerceAtLeast(0)
    val cs = (total % 1000) / 10
    val s = (total / 1000) % 60
    val m = (total / 60_000) % 60
    val h = total / 3_600_000
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
    else String.format("%02d:%02d.%02d", m, s, cs)
}

@Composable
private fun ProgressRing(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f - 6.dp.toPx()
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = Palette.Outline, radius = r, center = c, style = Stroke(6.dp.toPx()))
        if (fraction > 0.001f) {
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(c.x - r, c.y - r),
                size = Size(r * 2, r * 2),
                style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun SmallButton(label: String, tint: Color = Palette.Text, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .background(Palette.SurfaceHigh, CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = tint, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
    }
}

/** Countdown timer with quick presets. */
@Composable
fun TimerPage(modifier: Modifier = Modifier) {
    var totalMs by remember { mutableLongStateOf(5 * 60_000L) }
    var remainingMs by remember { mutableLongStateOf(5 * 60_000L) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running, totalMs) {
        if (!running) return@LaunchedEffect
        var last = System.currentTimeMillis()
        while (running && remainingMs > 0) {
            delay(100)
            val now = System.currentTimeMillis()
            remainingMs = (remainingMs - (now - last)).coerceAtLeast(0)
            last = now
            if (remainingMs == 0L) running = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            ProgressRing(
                fraction = if (totalMs > 0) remainingMs.toFloat() / totalMs else 0f,
                color = if (remainingMs == 0L) Palette.Rose else Palette.Amber,
                modifier = Modifier.size(150.dp)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (remainingMs == 0L) "00:00" else formatDuration(remainingMs),
                    color = if (remainingMs == 0L) Palette.Rose else Palette.Text,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = if (remainingMs == 0L) "TIME IS UP" else "TIMER",
                    color = Palette.TextDim,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(1, 3, 5, 10).forEach { minutes ->
                Text(
                    text = "${minutes}m",
                    color = if (totalMs == minutes * 60_000L) Palette.Amber else Palette.TextDim,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .background(Palette.SurfaceHigh, CircleShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            totalMs = minutes * 60_000L
                            remainingMs = totalMs
                            running = false
                        }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SmallButton(if (running) "HOLD" else "START", Palette.Amber) {
                if (remainingMs == 0L) {
                    remainingMs = totalMs
                    running = true
                } else {
                    running = !running
                }
            }
            SmallButton("RESET", Palette.TextDim) {
                running = false
                remainingMs = totalMs
            }
        }
    }
}

@Composable
fun StopwatchPage(modifier: Modifier = Modifier) {
    var elapsed by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = System.currentTimeMillis()
        while (running) {
            delay(47)
            val now = System.currentTimeMillis()
            elapsed += now - last
            last = now
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = formatStopwatch(elapsed),
            color = Palette.Text,
            fontSize = 40.sp,
            fontWeight = FontWeight.Light,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "STOPWATCH",
            color = Palette.TextDim,
            fontSize = 9.sp,
            letterSpacing = 3.sp
        )
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SmallButton(if (running) "STOP" else "START", if (running) Palette.Rose else Palette.Teal) {
                running = !running
            }
            SmallButton("RESET", Palette.TextDim) {
                running = false
                elapsed = 0L
            }
        }
    }
}
