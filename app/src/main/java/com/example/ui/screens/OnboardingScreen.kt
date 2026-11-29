package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focus.PermissionHelper
import com.example.ui.components.NothingBadge
import com.example.ui.components.NothingCard
import com.example.ui.theme.NothingRed
import com.example.ui.theme.OutlineActive
import com.example.ui.theme.PureBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    canNavigateBack: Boolean = true,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val status by viewModel.permissionStatus.collectAsStateWithLifecycle()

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

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canNavigateBack) {
                        IconButton(
                            onClick = onFinished,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary
                            )
                        }
                    }
                    Text(
                        text = "SYSTEM SETUP",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }

                NothingBadge(
                    text = if (status.allFocusPermissionsGranted) "READY" else "SETUP",
                    showRedDot = !status.allFocusPermissionsGranted
                )
            }

            Text(
                text = "Re Self runs completely offline on your device. Grant these system permissions to enable Focus app blocking and screen time insights.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            PermissionStepCard(
                stepNumber = "01",
                title = "Usage Access",
                description = "Reads foreground app activity for Focus blocking, daily screen time, and your Focus score.",
                isGranted = status.usageAccessGranted,
                buttonTag = "grant_usage_access_btn",
                onGrantClick = {
                    runCatching { context.startActivity(PermissionHelper.usageAccessSettingsIntent(context)) }
                }
            )

            PermissionStepCard(
                stepNumber = "02",
                title = "Display Over Other Apps",
                description = "Shows the calm \"Stay on track\" overlay instantly when a distracting app opens.",
                isGranted = status.overlayGranted,
                buttonTag = "grant_overlay_btn",
                onGrantClick = {
                    runCatching { context.startActivity(PermissionHelper.overlaySettingsIntent(context)) }
                }
            )

            PermissionStepCard(
                stepNumber = "03",
                title = "Accessibility Guard",
                description = "Detects blocked app launches in real time with minimal battery impact.",
                isGranted = status.accessibilityEnabled,
                buttonTag = "grant_accessibility_btn",
                onGrantClick = {
                    runCatching { context.startActivity(PermissionHelper.accessibilitySettingsIntent()) }
                }
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionStepCard(
                    stepNumber = "04",
                    title = "Notifications",
                    description = "Keeps background music controls and Focus Guard active reliably.",
                    isGranted = status.notificationPermissionGranted,
                    buttonTag = "grant_notification_btn",
                    onGrantClick = {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    viewModel.markOnboardingDone()
                    onFinished()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_continue_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (status.allFocusPermissionsGranted) TextPrimary else NothingRed,
                    contentColor = if (status.allFocusPermissionsGranted) PureBlack else TextPrimary
                )
            ) {
                Text(
                    text = if (status.allFocusPermissionsGranted) "ENTER RE SELF" else "CONTINUE TO APP",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PermissionStepCard(
    stepNumber: String,
    title: String,
    description: String,
    isGranted: Boolean,
    buttonTag: String,
    onGrantClick: () -> Unit
) {
    NothingCard(
        isHighlighted = !isGranted,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isGranted) TextSecondary else NothingRed
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }

            if (isGranted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Granted",
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "GRANTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            } else {
                NothingBadge(text = "REQUIRED", showRedDot = true, borderColor = NothingRed, textColor = NothingRed)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        if (!isGranted) {
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onGrantClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag(buttonTag),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, OutlineActive)
            ) {
                Text(
                    text = "OPEN SETTINGS",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
        }
    }
}
