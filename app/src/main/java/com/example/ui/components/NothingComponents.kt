package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.domain.model.PlaybackUiState
import com.example.ui.theme.NothingRed
import com.example.ui.theme.OutlineActive
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.delay

@Composable
fun NothingCard(
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    containerColor: Color = SurfaceDark,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor = if (isHighlighted) NothingRed else OutlineSubtle
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun NothingBadge(
    text: String,
    modifier: Modifier = Modifier,
    showRedDot: Boolean = false,
    borderColor: Color = OutlineSubtle,
    textColor: Color = TextSecondary
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showRedDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(NothingRed)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun NothingPillToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val trackColor = if (checked) SurfaceElevated else PureBlack
    val borderColor = if (checked) NothingRed else OutlineActive
    val thumbAlignment by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        label = "toggle_thumb"
    )
    Box(
        modifier = modifier
            .size(width = 56.dp, height = 32.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(50))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = (24f * thumbAlignment).dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (checked) NothingRed else TextSecondary)
            )
        }
    }
}

@Composable
fun DotMatrixDivider(
    modifier: Modifier = Modifier,
    dotColor: Color = OutlineSubtle
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
    ) {
        val radius = 1.4.dp.toPx()
        val spacing = 8.dp.toPx()
        var x = radius
        val y = size.height / 2f
        while (x < size.width) {
            drawCircle(
                color = dotColor,
                radius = radius,
                center = Offset(x, y)
            )
            x += spacing
        }
    }
}

data class DotBarEntry(
    val label: String,
    val valueText: String,
    val fraction: Float,
    val isAccent: Boolean = false
)

@Composable
fun DotMatrixBarChart(
    entries: List<DotBarEntry>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 128.dp
) {
    if (entries.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val count = entries.size
            val colWidth = size.width / count.toFloat()
            val dotRadius = 3.2.dp.toPx()
            val dotGapY = 9.5.dp.toPx()
            val maxRows = ((size.height - dotRadius * 2) / dotGapY).toInt().coerceAtLeast(1)

            entries.forEachIndexed { index, entry ->
                val centerX = colWidth * index + colWidth / 2f
                val activeRows = (entry.fraction.coerceIn(0f, 1f) * maxRows).toInt()
                    .let { if (entry.fraction > 0f && it == 0) 1 else it }

                for (row in 0 until maxRows) {
                    val y = size.height - dotRadius - row * dotGapY
                    val isLit = row < activeRows
                    val color = when {
                        isLit && entry.isAccent -> NothingRed
                        isLit -> TextPrimary
                        else -> OutlineSubtle
                    }
                    // Draw 2 side-by-side dots per column for authentic dot-matrix column feel
                    val xOffset = dotRadius * 1.45f
                    drawCircle(
                        color = color,
                        radius = dotRadius,
                        center = Offset(centerX - xOffset, y)
                    )
                    drawCircle(
                        color = color,
                        radius = dotRadius,
                        center = Offset(centerX + xOffset, y)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            entries.forEach { entry ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (entry.isAccent) NothingRed else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.valueText,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackUiState,
    onOpenPlayer: () -> Unit,
    onOpenLibrary: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playbackState.currentSong
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable {
                if (song != null) onOpenPlayer() else onOpenLibrary()
            }
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, OutlineSubtle),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceElevated)
                        .border(BorderStroke(1.dp, OutlineSubtle), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (song?.albumArtUri != null) {
                        AsyncImage(
                            model = song.albumArtUri,
                            contentDescription = "Album art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(42.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = if (song != null) NothingRed else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song?.title ?: "NO AUDIO PLAYING",
                        style = if (song != null) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song?.artist ?: "Tap to open offline library",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (song != null) {
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mini_player_play_pause")
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = TextPrimary
                        )
                    }
                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mini_player_next")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next track",
                            tint = TextSecondary
                        )
                    }
                }
            }

            // Thin 2dp progress line at bottom of mini player
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(OutlineSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.dp)
                        .background(NothingRed)
                )
            }
        }
    }
}

@Composable
fun StrictModeCountdownDialog(
    onConfirmDisable: () -> Unit,
    onCancel: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(30) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1_000L)
            secondsLeft--
        }
    }

    Dialog(onDismissRequest = onCancel) {
        NothingCard(
            isHighlighted = true,
            containerColor = PureBlack,
            contentPadding = 24.dp
        ) {
            NothingBadge(text = "STRICT MODE", showRedDot = true)

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "PAUSE FOCUS?",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Strict mode requires a 30-second cool-down before disabling app blocking.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (secondsLeft > 0) "${secondsLeft}s" else "READY",
                    style = MaterialTheme.typography.displayMedium,
                    color = if (secondsLeft > 0) NothingRed else TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, OutlineActive)
                ) {
                    Text(
                        text = "STAY FOCUSED",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onConfirmDisable,
                    enabled = secondsLeft == 0,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("strict_confirm_disable_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NothingRed,
                        contentColor = TextPrimary,
                        disabledContainerColor = SurfaceElevated,
                        disabledContentColor = TextTertiary
                    )
                ) {
                    Text(
                        text = if (secondsLeft > 0) "WAIT (${secondsLeft})" else "DISABLE",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
