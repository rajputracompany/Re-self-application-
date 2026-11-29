package com.example.focus

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

class FocusAccessibilityService : AccessibilityService() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface FocusAccessibilityEntryPoint {
        fun focusEnforcementManager(): FocusEnforcementManager
    }

    private val enforcementManager: FocusEnforcementManager by lazy {
        EntryPointAccessors.fromApplication(
            applicationContext,
            FocusAccessibilityEntryPoint::class.java
        ).focusEnforcementManager()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()
            if (!pkg.isNullOrBlank()) {
                enforcementManager.onForegroundPackageDetected(pkg)
            }
        }
    }

    override fun onInterrupt() {
        // No ongoing speech or feedback to interrupt
    }
}
