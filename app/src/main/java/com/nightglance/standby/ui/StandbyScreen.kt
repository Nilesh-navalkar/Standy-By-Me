package com.nightglance.standby.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@Composable
fun StandbyScreen(onExit: () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Palette.Background)
    ) {
        val gap = 16.dp
        val outer = 12.dp
        val available = (maxWidth - outer * 2 - gap) / 2
        val side = minOf(available, maxHeight - outer * 2).coerceAtLeast(120.dp)

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CarouselCard(modifier = Modifier.size(side), pageCount = 6) { page ->
                when (page) {
                    0 -> AnalogClockPage(Modifier.fillMaxSize())
                    1 -> CircleClockPage(Modifier.fillMaxSize())
                    2 -> CalculatorPage(Modifier.fillMaxSize())
                    3 -> TimerPage(Modifier.fillMaxSize())
                    4 -> TodoPage(Modifier.fillMaxSize())
                    else -> DashboardPage(Modifier.fillMaxSize())
                }
            }
            CarouselCard(modifier = Modifier.size(side), pageCount = 6) { page ->
                when (page) {
                    0 -> DatePage(Modifier.fillMaxSize())
                    1 -> CalendarPage(Modifier.fillMaxSize())
                    2 -> MusicPage(Modifier.fillMaxSize())
                    3 -> StopwatchPage(Modifier.fillMaxSize())
                    4 -> QuotePage(Modifier.fillMaxSize())
                    else -> QuickControlsPage(Modifier.fillMaxSize())
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(30.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onExit
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close standby", tint = Palette.Outline, modifier = Modifier.size(18.dp))
        }
    }
}

/** One rounded square with a vertical pager. Only the user moves it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CarouselCard(
    modifier: Modifier,
    pageCount: Int,
    content: @Composable (Int) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { pageCount })

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(Palette.Surface)
            .border(1.dp, Palette.Outline, RoundedCornerShape(28.dp))
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            pageSpacing = 0.dp,
            userScrollEnabled = true
        ) { page ->
            Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                content(page)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            repeat(pageCount) { index ->
                val active = index == pagerState.currentPage
                Box(
                    Modifier
                        .size(if (active) 5.dp else 3.dp)
                        .background(if (active) Palette.Amber else Palette.Outline, CircleShape)
                )
            }
        }
    }
}
