package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.domain.model.RepeatModeOption
import com.example.ui.components.NothingBadge
import com.example.ui.components.formatTrackTime
import com.example.ui.theme.NothingRed
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PlayerScreen(
    viewModel: MusicViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.playbackState.collectAsStateWithLifecycle()
    val song = state.currentSong

    var showQueueSheet by remember { mutableStateOf(false) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }

    val duration = state.durationMs.coerceAtLeast(1L)
    val displayedFraction = if (isSeeking) {
        seekFraction
    } else {
        (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    if (showQueueSheet) {
        QueueBottomSheet(
            queue = state.queue,
            currentIndex = state.currentIndex,
            onPlayIndex = viewModel::playFromQueue,
            onRemoveIndex = viewModel::removeFromQueue,
            onDismiss = { showQueueSheet = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }

                NothingBadge(
                    text = if (state.isPlaying) "PLAYING" else "PAUSED",
                    showRedDot = state.isPlaying
                )

                IconButton(
                    onClick = { showQueueSheet = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_queue_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Queue",
                        tint = TextPrimary
                    )
                }
            }

            // Large Album Art
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceDark)
                        .border(BorderStroke(1.dp, OutlineSubtle), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (song?.albumArtUri != null) {
                        AsyncImage(
                            model = song.albumArtUri,
                            contentDescription = song.album,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        DotMatrixVinylArt(isPlaying = state.isPlaying)
                    }
                }
            }

            // Track Info + Progress + Controls
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = song?.title ?: "No Track Selected",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (song != null) "${song.artist} — ${song.album}" else "Pick a song from your library",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Thin Progress Line Slider
                Slider(
                    value = displayedFraction,
                    onValueChange = { fraction ->
                        isSeeking = true
                        seekFraction = fraction
                    },
                    onValueChangeFinished = {
                        val targetMs = (seekFraction * duration).toLong()
                        viewModel.seekTo(targetMs)
                        isSeeking = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_progress_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = NothingRed,
                        activeTrackColor = NothingRed,
                        inactiveTrackColor = OutlineSubtle
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val shownPosition = if (isSeeking) (seekFraction * duration).toLong() else state.positionMs
                    Text(
                        text = formatTrackTime(shownPosition),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = formatTrackTime(state.durationMs),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Minimal Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = viewModel::toggleShuffle,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("player_shuffle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (state.shuffleEnabled) NothingRed else TextSecondary
                        )
                    }

                    IconButton(
                        onClick = viewModel::skipPrevious,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("player_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = TextPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(TextPrimary)
                            .border(
                                BorderStroke(2.dp, if (state.isPlaying) NothingRed else TextPrimary),
                                CircleShape
                            )
                            .clickable(onClick = viewModel::togglePlayPause)
                            .testTag("player_play_pause_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = PureBlack,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    IconButton(
                        onClick = viewModel::skipNext,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("player_next_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next track",
                            tint = TextPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    IconButton(
                        onClick = viewModel::cycleRepeatMode,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("player_repeat_btn")
                    ) {
                        val icon = when (state.repeatMode) {
                            RepeatModeOption.ONE -> Icons.Filled.RepeatOne
                            else -> Icons.Filled.Repeat
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "Repeat mode",
                            tint = if (state.repeatMode != RepeatModeOption.OFF) NothingRed else TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DotMatrixVinylArt(isPlaying: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension * 0.38f

        val rings = 5
        for (ring in 1..rings) {
            val radius = maxRadius * (ring.toFloat() / rings.toFloat())
            val dotCount = 12 + ring * 8
            val dotSize = 2.6.dp.toPx()
            val dotColor = if (ring == rings && isPlaying) Color.White else OutlineSubtle

            for (i in 0 until dotCount) {
                val angle = (2.0 * Math.PI * i / dotCount)
                val x = center.x + (radius * cos(angle)).toFloat()
                val y = center.y + (radius * sin(angle)).toFloat()
                drawCircle(
                    color = dotColor,
                    radius = dotSize,
                    center = Offset(x, y)
                )
            }
        }

        // Center red dot
        drawCircle(
            color = NothingRed,
            radius = 12.dp.toPx(),
            center = center
        )
    }
}
