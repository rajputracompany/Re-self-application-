package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.prefs.SettingsDataStore
import com.example.ui.components.DotMatrixDivider
import com.example.ui.components.NothingBadge
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingPillToggle
import com.example.ui.components.StrictModeCountdownDialog
import com.example.ui.components.formatDurationShort
import com.example.ui.components.formatTime24
import com.example.ui.theme.NothingRed
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PureBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    onOpenUsage: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenOnboarding: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val settings by viewModel.focusSettings.collectAsStateWithLifecycle()
    val summary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val showStrictDialog by viewModel.showStrictDialog.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1_000L)
        }
    }

    val scheduleActive = SettingsDataStore.isScheduleActiveNow(settings.schedule, now)
    val isFocusEffective = settings.focusEnabled || scheduleActive

    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val secFormatter = remember { DateTimeFormatter.ofPattern("ss") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE dd MMM", Locale.ENGLISH) }

    if (showStrictDialog) {
        StrictModeCountdownDialog(
            onConfirmDisable = viewModel::confirmStrictDisable,
            onCancel = viewModel::dismissStrictDialog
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
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Minimal Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isFocusEffective) NothingRed else TextTertiary)
                    )
                    Text(
                        text = "RE SELF",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                }

                IconButton(
                    onClick = onOpenOnboarding,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(
                            BorderStroke(
                                1.dp,
                                if (permissions.allFocusPermissionsGranted) OutlineSubtle else NothingRed
                            ),
                            CircleShape
                        )
                        .testTag("home_permissions_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = "Permissions setup",
                        tint = if (permissions.allFocusPermissionsGranted) TextSecondary else NothingRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Big Dot-Matrix Clock Hero
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = now.format(dateFormatter).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = now.format(timeFormatter),
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = now.format(secFormatter),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isFocusEffective) NothingRed else TextTertiary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                NothingBadge(
                    text = when {
                        settings.focusEnabled -> "FOCUS MODE ACTIVE"
                        scheduleActive -> "SCHEDULED STUDY HOURS"
                        else -> "STANDBY"
                    },
                    showRedDot = isFocusEffective,
                    borderColor = if (isFocusEffective) NothingRed else OutlineSubtle,
                    textColor = if (isFocusEffective) TextPrimary else TextSecondary
                )
            }

            DotMatrixDivider()

            // Focus Quick Toggle Card
            NothingCard(
                isHighlighted = isFocusEffective,
                onClick = onOpenFocus,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_focus_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "FOCUS GUARD",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary
                            )
                            if (settings.strictModeEnabled) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Strict mode enabled",
                                    tint = NothingRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val blockedCount = settings.blockedPackages.size
                        val statusLine = when {
                            settings.schedule.enabled -> {
                                val start = formatTime24(settings.schedule.startHour, settings.schedule.startMinute)
                                val end = formatTime24(settings.schedule.endHour, settings.schedule.endMinute)
                                "$blockedCount apps selected · Study $start–$end"
                            }
                            blockedCount == 0 -> "Tap to select distracting apps"
                            else -> "$blockedCount distracting app${if (blockedCount == 1) "" else "s"} guarded"
                        }
                        Text(
                            text = statusLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    NothingPillToggle(
                        checked = settings.focusEnabled,
                        onCheckedChange = viewModel::onToggleFocusRequested,
                        modifier = Modifier.testTag("home_focus_toggle")
                    )
                }

                if (!permissions.allFocusPermissionsGranted) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(BorderStroke(1.dp, NothingRed), RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenOnboarding)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GRANT FOCUS PERMISSIONS",
                            style = MaterialTheme.typography.labelMedium,
                            color = NothingRed
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Setup permissions",
                            tint = NothingRed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Today's Screen Time Card
            NothingCard(
                onClick = onOpenUsage,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_usage_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TODAY'S SCREEN TIME",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open usage dashboard",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (!permissions.usageAccessGranted) {
                    Text(
                        text = "USAGE ACCESS NEEDED",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enable Usage Access to track screen time, unlocks, and daily score.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = formatDurationShort(summary.totalScreenTimeMs),
                                style = MaterialTheme.typography.displaySmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${summary.unlockCount} unlocks · ${summary.blockedAttempts} blocked",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "SCORE",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "${summary.dailyScore}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = if (summary.dailyScore >= 70) TextPrimary else NothingRed
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
