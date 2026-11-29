package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.FocusSchedule
import com.example.domain.model.InstalledAppInfo
import com.example.ui.components.DotMatrixDivider
import com.example.ui.components.NothingBadge
import com.example.ui.components.NothingCard
import com.example.ui.components.NothingPillToggle
import com.example.ui.components.StrictModeCountdownDialog
import com.example.ui.components.formatTime24
import com.example.ui.theme.NothingRed
import com.example.ui.theme.OutlineActive
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun FocusScreen(
    onOpenOnboarding: () -> Unit,
    viewModel: FocusViewModel = hiltViewModel()
) {
    val settings by viewModel.focusSettings.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val showStrictDialog by viewModel.showStrictDialog.collectAsStateWithLifecycle()

    var editingStartTime by remember { mutableStateOf<Boolean?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (showStrictDialog) {
        StrictModeCountdownDialog(
            onConfirmDisable = viewModel::confirmStrictDisable,
            onCancel = viewModel::dismissStrictDialog
        )
    }

    editingStartTime?.let { isStart ->
        val initialHour = if (isStart) settings.schedule.startHour else settings.schedule.endHour
        val initialMin = if (isStart) settings.schedule.startMinute else settings.schedule.endMinute
        NothingTimePickerDialog(
            title = if (isStart) "STUDY START TIME" else "STUDY END TIME",
            initialHour = initialHour,
            initialMinute = initialMin,
            onConfirm = { h, m ->
                val updated = if (isStart) {
                    settings.schedule.copy(startHour = h, startMinute = m)
                } else {
                    settings.schedule.copy(endHour = h, endMinute = m)
                }
                viewModel.updateSchedule(updated)
                editingStartTime = null
            },
            onDismiss = { editingStartTime = null }
        )
    }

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
                        text = "FOCUS GUARD",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    NothingBadge(
                        text = "${settings.blockedPackages.size} BLOCKED",
                        showRedDot = settings.focusEnabled
                    )
                }
            }

            if (!permissions.allFocusPermissionsGranted) {
                item {
                    NothingCard(
                        isHighlighted = true,
                        onClick = onOpenOnboarding,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "PERMISSIONS INCOMPLETE",
                            style = MaterialTheme.typography.titleSmall,
                            color = NothingRed
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Grant Usage Access, Display Over Other Apps, and Accessibility so blocking triggers instantly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Master Focus + Strict Mode Card
            item {
                NothingCard(
                    isHighlighted = settings.focusEnabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "APP BLOCKER",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (settings.focusEnabled) "Blocking selected apps now" else "Paused",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        NothingPillToggle(
                            checked = settings.focusEnabled,
                            onCheckedChange = viewModel::onToggleFocusRequested,
                            modifier = Modifier.testTag("focus_master_toggle")
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    DotMatrixDivider()
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "STRICT MODE (30S WAIT)",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Requires a 30-second cool-down before turning Focus off.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        NothingPillToggle(
                            checked = settings.strictModeEnabled,
                            onCheckedChange = viewModel::setStrictMode,
                            modifier = Modifier.testTag("focus_strict_toggle")
                        )
                    }
                }
            }

            // Study Hours Schedule Card
            item {
                StudyScheduleCard(
                    schedule = settings.schedule,
                    onToggleEnabled = { enabled ->
                        viewModel.updateSchedule(settings.schedule.copy(enabled = enabled))
                    },
                    onEditStartTime = { editingStartTime = true },
                    onEditEndTime = { editingStartTime = false },
                    onToggleDay = { day ->
                        val nextDays = settings.schedule.activeDays.toMutableSet()
                        if (!nextDays.add(day)) nextDays.remove(day)
                        if (nextDays.isNotEmpty()) {
                            viewModel.updateSchedule(settings.schedule.copy(activeDays = nextDays))
                        }
                    }
                )
            }

            // Apps Picker Header & Search
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DISTRACTING APPS",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "MUSIC APPS EXEMPT",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = viewModel::updateSearchQuery,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("focus_app_search"),
                        placeholder = {
                            Text(
                                text = "Search installed apps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextTertiary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TextPrimary,
                            unfocusedBorderColor = OutlineSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = SurfaceDark,
                            unfocusedContainerColor = SurfaceDark,
                            cursorColor = NothingRed
                        )
                    )
                }
            }

            items(apps, key = { it.packageName }) { app ->
                AppSelectionRow(
                    app = app,
                    onClick = { viewModel.toggleAppBlocked(app) }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StudyScheduleCard(
    schedule: FocusSchedule,
    onToggleEnabled: (Boolean) -> Unit,
    onEditStartTime: () -> Unit,
    onEditEndTime: () -> Unit,
    onToggleDay: (Int) -> Unit
) {
    val dayLetters = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")

    NothingCard(
        isHighlighted = schedule.enabled,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "STUDY SCHEDULE",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Auto-activate Focus during study hours",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            NothingPillToggle(
                checked = schedule.enabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier.testTag("focus_schedule_toggle")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onEditStartTime,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("schedule_start_btn"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, OutlineSubtle)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "START  ${formatTime24(schedule.startHour, schedule.startMinute)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }
            }

            OutlinedButton(
                onClick = onEditEndTime,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("schedule_end_btn"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, OutlineSubtle)
            ) {
                Text(
                    text = "END  ${formatTime24(schedule.endHour, schedule.endMinute)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dayLetters.forEach { (dayNum, letter) ->
                val active = dayNum in schedule.activeDays
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (active) TextPrimary else PureBlack)
                        .border(
                            BorderStroke(1.dp, if (active) TextPrimary else OutlineSubtle),
                            CircleShape
                        )
                        .clickable { onToggleDay(dayNum) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) PureBlack else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun AppSelectionRow(
    app: InstalledAppInfo,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val iconBitmap = remember(app.packageName) {
        runCatching {
            drawableToImageBitmap(context.packageManager.getApplicationIcon(app.packageName))
        }.getOrNull()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceDark)
            .border(
                BorderStroke(1.dp, if (app.isBlocked) NothingRed else OutlineSubtle),
                RoundedCornerShape(16.dp)
            )
            .clickable(enabled = !app.isMusicApp, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("app_row_${app.packageName}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.label,
                    modifier = Modifier.size(32.dp)
                )
            } else {
                Text(
                    text = app.label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        when {
            app.isMusicApp -> {
                NothingBadge(
                    text = "EXEMPT",
                    borderColor = OutlineSubtle,
                    textColor = TextSecondary
                )
            }
            app.isBlocked -> {
                NothingBadge(
                    text = "BLOCKED",
                    showRedDot = true,
                    borderColor = NothingRed,
                    textColor = TextPrimary
                )
            }
            else -> {
                NothingBadge(
                    text = "ALLOW",
                    borderColor = OutlineSubtle,
                    textColor = TextTertiary
                )
            }
        }
    }
}

private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap.asImageBitmap()
    }
    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap.asImageBitmap()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NothingTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )

    Dialog(onDismissRequest = onDismiss) {
        NothingCard(
            containerColor = PureBlack,
            isHighlighted = false,
            contentPadding = 20.dp
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = SurfaceDark,
                    clockDialSelectedContentColor = TextPrimary,
                    clockDialUnselectedContentColor = TextSecondary,
                    selectorColor = NothingRed,
                    containerColor = PureBlack,
                    timeSelectorSelectedContainerColor = SurfaceElevated,
                    timeSelectorUnselectedContainerColor = SurfaceDark,
                    timeSelectorSelectedContentColor = TextPrimary,
                    timeSelectorUnselectedContentColor = TextSecondary
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, OutlineActive)
                ) {
                    Text("CANCEL", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
                Button(
                    onClick = { onConfirm(state.hour, state.minute) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TextPrimary,
                        contentColor = PureBlack
                    )
                ) {
                    Text("SET", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
