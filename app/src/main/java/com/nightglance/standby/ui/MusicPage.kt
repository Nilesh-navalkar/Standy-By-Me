package com.nightglance.standby.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nightglance.standby.media.LyricsRepository
import com.nightglance.standby.media.LyricsResult
import com.nightglance.standby.media.NowPlaying
import kotlinx.coroutines.delay

@Composable
fun MusicPage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val player = remember { NowPlaying(context) }

    LaunchedEffect(player) {
        runCatching { player.start() }
        try {
            while (true) {
                // One bad read must not stop the loop or the page.
                runCatching { player.tick() }
                delay(500)
            }
        } finally {
            runCatching { player.stop() }
        }
    }

    val title = player.title
    val artist = player.artist
    val duration = player.durationMs
    val position = player.positionMs

    var lyrics by remember { mutableStateOf<LyricsResult?>(null) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(title, artist, duration) {
        if (title.isBlank()) {
            lyrics = null
            loading = false
            return@LaunchedEffect
        }
        loading = true
        lyrics = runCatching { LyricsRepository.fetch(title, artist, duration) }.getOrNull()
        loading = false
        return@LaunchedEffect
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(42.dp)) {
                    drawCircle(color = Palette.SurfaceHigh)
                    drawCircle(color = Palette.Amber.copy(alpha = 0.55f), radius = size.minDimension * 0.13f)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = when {
                        player.connected -> title.ifBlank { "Nothing playing" }
                        !player.hasAccess -> "Allow notification access"
                        else -> "Nothing playing"
                    },
                    color = Palette.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (player.connected) artist.ifBlank { "\u2014" } else "YouTube Music, Spotify and others",
                    color = Palette.TextDim,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Box(Modifier.fillMaxWidth().height(2.dp)) {
            Box(Modifier.fillMaxWidth().height(2.dp).background(Palette.Outline))
            val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth(fraction).height(2.dp).background(Palette.Teal))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(position), color = Palette.TextDim, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text(formatDuration(duration), color = Palette.TextDim, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { runCatching { player.previous() } }) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Palette.Text)
            }
            Spacer(Modifier.width(10.dp))
            IconButton(
                onClick = { runCatching { player.toggle() } },
                modifier = Modifier.size(54.dp).background(Palette.SurfaceHigh, CircleShape)
            ) {
                Icon(
                    imageVector = if (player.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (player.playing) "Pause" else "Play",
                    tint = Palette.Amber
                )
            }
            Spacer(Modifier.width(10.dp))
            IconButton(onClick = { runCatching { player.next() } }) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Palette.Text)
            }
        }

        Spacer(Modifier.height(10.dp))

        LyricsBlock(
            result = lyrics,
            loading = loading,
            positionMs = position,
            hasTrack = title.isNotBlank()
        )
    }
}

@Composable
private fun LyricsBlock(
    result: LyricsResult?,
    loading: Boolean,
    positionMs: Long,
    hasTrack: Boolean
) {
    when {
        loading -> {
            Text(
                text = "Finding lyrics\u2026",
                color = Palette.TextDim,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        result == null -> {
            Text(
                text = if (hasTrack) "No lyrics found for this track." else "Lyrics appear when a song plays.",
                color = Palette.Outline,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        result.synced -> {
            if (result.lines.isEmpty()) {
                Text(
                    text = "Lyrics appear when a song plays.",
                    color = Palette.Outline,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
            val index = result.lines.indexOfLast { it.atMs <= positionMs }.coerceAtLeast(0)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                for (offset in -1..2) {
                    val line = result.lines.getOrNull(index + offset) ?: continue
                    val target = when (offset) {
                        0 -> 1f
                        -1, 1 -> 0.42f
                        else -> 0.2f
                    }
                    val alpha by animateFloatAsState(targetValue = target, label = "lyricAlpha")
                    Text(
                        text = line.text,
                        color = if (offset == 0) Palette.Amber else Palette.Text.copy(alpha = alpha),
                        fontSize = if (offset == 0) 15.sp else 12.sp,
                        fontWeight = if (offset == 0) FontWeight.Medium else FontWeight.Normal,
                        // Long lyric lines wrap to a second or third row, not to "...".
                        maxLines = if (offset == 0) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp)
                    )
                }
            }
            }
        }

        else -> {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                result.lines.take(5).forEach { line ->
                    Text(
                        text = line.text,
                        color = Palette.TextDim,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 1.dp)
                    )
                }
                Text(
                    text = "UNSYNCED",
                    color = Palette.Outline,
                    fontSize = 8.sp,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}
