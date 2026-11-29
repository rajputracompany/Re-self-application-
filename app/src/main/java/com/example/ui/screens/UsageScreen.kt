package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focus.PermissionHelper
import com.example.ui.components.DotBarEntry
import com.example.ui.components.DotMatrixBarChart
import com.example.ui.components.DotMatrixDivider
import com.example.ui.components.NothingBadge
import com.example.ui.components.NothingCard
import com.example.ui.components.formatDurationShort
import com.example.ui.theme.NothingRed
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun UsageScreen(
    viewModel: UsageViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val weeklyUsage by viewModel.weeklyUsage.collectAsStateWithLifecycle()
    val hasUsageAccess by viewModel.hasUsageAccess.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val today = weeklyUsage.lastOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "USAGE LOG",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    NothingBadge(
                        text = "7D HISTORY",
                        showRedDot = hasUsageAccess
                    )
                }
            }

            if (!hasUsageAccess) {
                item {
                    NothingCard(
                        isHighlighted = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QueryStats,
                            contentDescription = null,
                            tint = NothingRed,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "USAGE ACCESS REQUIRED",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Allow Usage Access in Android Settings to view per-app screen time, unlocks, weekly trends, and your daily Focus score.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(PermissionHelper.usageAccessSettingsIntent(context))
                                }
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("usage_grant_permission_btn"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TextPrimary,
                                contentColor = PureBlack
                            )
                        ) {
                            Text("OPEN USAGE SETTINGS", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (today != null) {
                // Daily Score + Focused vs Distracted
                item {
                    val total = (today.focusedTimeMs + today.distractedTimeMs).coerceAtLeast(1L)
                    val focusedFraction = (today.focusedTimeMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)

                    NothingCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "DAILY SCORE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${today.dailyScore} / 100",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = if (today.dailyScore >= 70) TextPrimary else NothingRed
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "FOCUSED ${formatDurationShort(today.focusedTimeMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "DISTRACTED ${formatDurationShort(today.distractedTimeMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NothingRed
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Minimal ratio bar: Focused (white) vs Distracted (red)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (today.distractedTimeMs > 0L) NothingRed else SurfaceElevated)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(focusedFraction)
                                    .height(6.dp)
                                    .background(TextPrimary)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        DotMatrixDivider()
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricColumn("SCREEN TIME", formatDurationShort(today.totalScreenTimeMs))
                            MetricColumn("UNLOCKS", "${today.unlockCount}")
                            MetricColumn("BLOCKED", "${today.blockedAttempts}", accent = today.blockedAttempts > 0)
                        }
                    }
                }

                // Per-App Usage Dot Matrix Chart
                item {
                    val topApps = today.topApps.take(5)
                    NothingCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "TOP APPS TODAY",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Red columns mark apps selected in Focus Guard.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        if (topApps.isEmpty()) {
                            Text(
                                text = "No app activity recorded yet today.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextTertiary
                            )
                        } else {
                            val maxAppMs = topApps.maxOf { it.totalTimeMs }.coerceAtLeast(1L)
                            DotMatrixBarChart(
                                entries = topApps.map { app ->
                                    DotBarEntry(
                                        label = app.appName.take(6).uppercase(),
                                        valueText = formatDurationShort(app.totalTimeMs),
                                        fraction = app.totalTimeMs.toFloat() / maxAppMs.toFloat(),
                                        isAccent = app.isDistracting
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Weekly 7-Day Trend Chart
            if (weeklyUsage.isNotEmpty()) {
                item {
                    val maxWeekMs = weeklyUsage.maxOf { it.totalScreenTimeMs }.coerceAtLeast(1L)
                    NothingCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WEEKLY VIEW",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            val avgScore = weeklyUsage.map { it.dailyScore }.average().toInt()
                            Text(
                                text = "AVG SCORE $avgScore",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))

                        DotMatrixBarChart(
                            entries = weeklyUsage.mapIndexed { idx, day ->
                                DotBarEntry(
                                    label = day.dayLabel,
                                    valueText = formatDurationShort(day.totalScreenTimeMs),
                                    fraction = if (day.totalScreenTimeMs == 0L) 0f
                                    else day.totalScreenTimeMs.toFloat() / maxWeekMs.toFloat(),
                                    isAccent = idx == weeklyUsage.lastIndex
                                )
                            }
                        )
                    }
                }
            }

            // Full App Breakdown List
            if (today != null && today.topApps.isNotEmpty()) {
                item {
                    Text(
                        text = "ALL APPS TODAY",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(today.topApps, key = { it.packageName }) { app ->
                    NothingCard(
                        isHighlighted = app.isDistracting,
                        contentPadding = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (app.isDistracting) NothingRed else OutlineSubtle)
                                )
                                Column {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (app.isDistracting) {
                                        Text(
                                            text = "DISTRACTING",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NothingRed
                                        )
                                    } else if (app.isMusicApp) {
                                        Text(
                                            text = "MUSIC EXEMPT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                            Text(
                                text = formatDurationShort(app.totalTimeMs),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String,
    accent: Boolean = false
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = if (accent) NothingRed else TextPrimary
        )
    }
}
