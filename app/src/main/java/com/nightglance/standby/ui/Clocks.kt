package com.nightglance.standby.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.sin

/** A clock tick that wakes up exactly on the next second boundary. */
@Composable
fun rememberTick(intervalMs: Long = 1000L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            val t = System.currentTimeMillis()
            now = t
            val wait = intervalMs - (t % intervalMs)
            delay(if (wait < 40L) intervalMs else wait)
        }
    }
    return now
}

fun LocalDateTime.toDigits(): String {
    val h = hour % 12
    val hour12 = if (h == 0) 12 else h
    val ampm = if (hour < 12) "AM" else "PM"
    return "$hour12:${minute.toString().padStart(2, '0')} $ampm"
}

fun timeOf(epochMs: Long): LocalDateTime =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDateTime()

private fun DrawScope.radial(center: Offset, angleDeg: Float, radius: Float): Offset {
    val a = Math.toRadians((angleDeg - 90f).toDouble())
    return Offset(center.x + (cos(a) * radius).toFloat(), center.y + (sin(a) * radius).toFloat())
}

/** Classic analog face with a thin seconds hand. */
@Composable
fun AnalogFace(diameter: Dp, modifier: Modifier = Modifier) {
    val tick = rememberTick(1000L)
    val time = remember(tick) { timeOf(tick) }
    Canvas(modifier = modifier.size(diameter)) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)

        for (i in 0 until 60) {
            val major = i % 5 == 0
            val outer = radial(c, i * 6f, r * 0.97f)
            val inner = radial(c, i * 6f, if (major) r * 0.85f else r * 0.92f)
            drawLine(
                color = if (major) Palette.TextDim else Palette.Outline,
                start = inner,
                end = outer,
                strokeWidth = if (major) 2.4.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        val second = time.second + time.nano / 1_000_000_000f
        val minute = time.minute + second / 60f
        val hour = (time.hour % 12) + minute / 60f

        drawLine(
            color = Palette.Text,
            start = radial(c, hour * 30f, -r * 0.16f),
            end = radial(c, hour * 30f, r * 0.52f),
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Palette.Text,
            start = radial(c, minute * 6f, -r * 0.2f),
            end = radial(c, minute * 6f, r * 0.76f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Palette.Amber,
            start = radial(c, second * 6f, -r * 0.24f),
            end = radial(c, second * 6f, r * 0.82f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = Palette.Amber, radius = r * 0.045f, center = c)
        drawCircle(color = Palette.Background, radius = r * 0.018f, center = c)
    }
}

/** Three thin progress arcs (hours, minutes, seconds) around a big digital time. */
@Composable
fun RingClock(diameter: Dp, modifier: Modifier = Modifier) {
    val tick = rememberTick(1000L)
    val time = remember(tick) { timeOf(tick) }
    Canvas(modifier = modifier.size(diameter)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val second = time.second + time.nano / 1_000_000_000f
        val minute = time.minute + second / 60f
        val hour = (time.hour % 12) + minute / 60f

        fun arc(radius: Float, fraction: Float, color: Color, width: Float) {
            drawCircle(color = Palette.Outline, radius = radius, center = c, style = Stroke(width = width))
            if (fraction > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = Offset(c.x - radius, c.y - radius),
                    size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                    style = Stroke(width = width, cap = StrokeCap.Round)
                )
            }
        }

        arc(r * 0.94f, hour / 12f, Palette.TextDim, 2.dp.toPx())
        arc(r * 0.80f, minute / 60f, Palette.Teal, 5.dp.toPx())
        arc(r * 0.66f, second / 60f, Palette.Amber, 2.5.dp.toPx())
        drawCircle(color = Palette.SurfaceHigh, radius = r * 0.6f, center = c)
    }
}
