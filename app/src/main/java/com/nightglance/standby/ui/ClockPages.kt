package com.nightglance.standby.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AnalogClockPage(modifier: Modifier = Modifier) {
    val tick = rememberTick(1000L)
    val time = remember(tick) { timeOf(tick) }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnalogFace(diameter = 200.dp)
        Spacer(Modifier.height(18.dp))
        Text(
            text = time.toDigits(),
            color = Palette.Text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Light,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun CircleClockPage(modifier: Modifier = Modifier) {
    val tick = rememberTick(1000L)
    val time = remember(tick) { timeOf(tick) }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
            RingClock(diameter = 220.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format("%02d:%02d", time.hour, time.minute),
                    color = Palette.Text,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = if (time.hour < 12) "AM" else "PM",
                    color = Palette.TextDim,
                    fontSize = 12.sp,
                    letterSpacing = 3.sp
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = time.dayOfWeek.name.take(3) + " " + time.dayOfMonth,
            color = Palette.TextDim,
            fontSize = 13.sp,
            letterSpacing = 2.sp
        )
    }
}
