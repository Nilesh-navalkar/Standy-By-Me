package com.nightglance.standby.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DatePage(modifier: Modifier = Modifier) {
    val tick = rememberTick(30_000L)
    val today = remember(tick) { LocalDate.now() }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(Locale.getDefault()),
            color = Palette.Teal,
            fontSize = 14.sp,
            letterSpacing = 4.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        // Month and day share one size, so they always look level with each other.
        Text(
            text = today.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(Locale.getDefault()) +
                " " + today.dayOfMonth,
            color = Palette.Text,
            fontSize = 46.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "${today.year}",
            color = Palette.TextDim,
            fontSize = 17.sp,
            letterSpacing = 5.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun CalendarPage(modifier: Modifier = Modifier) {
    val tick = rememberTick(60_000L)
    val today = remember(tick) { LocalDate.now() }
    val first = today.withDayOfMonth(1)
    // Sunday-first grid: dayOfWeek.value is 1 for Monday ... 7 for Sunday.
    val leading = first.dayOfWeek.value % 7
    val daysInMonth = today.lengthOfMonth()
    val cells = leading + daysInMonth

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.Center) {
        Text(
            text = first.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).uppercase(Locale.getDefault()) + " " + today.year,
            color = Palette.TextDim,
            fontSize = 11.sp,
            letterSpacing = 3.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { label ->
                Text(
                    text = label,
                    color = Palette.Outline,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        var day = 1
        var index = 0
        while (index < cells) {
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val cellIndex = index + col
                    if (cellIndex < leading || day > daysInMonth) {
                        Box(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val number = day
                        val isToday = number == today.dayOfMonth
                        Box(
                            modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .fillMaxWidth()
                                    .background(
                                        if (isToday) Palette.Amber.copy(alpha = 0.18f) else Color.Transparent,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$number",
                                    color = if (isToday) Palette.Amber else Palette.TextDim,
                                    fontSize = 12.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                        day++
                    }
                }
            }
            index += 7
        }
    }
}
