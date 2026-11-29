package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.prefs.SettingsDataStore
import com.example.data.repository.UsageRepository
import com.example.domain.model.DailyUsageSummary
import com.example.domain.model.FocusSettings
import com.example.domain.model.PermissionStatus
import com.example.focus.FocusEnforcementManager
import com.example.focus.PermissionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val usageRepository: UsageRepository,
    private val focusEnforcementManager: FocusEnforcementManager
) : ViewModel() {

    val focusSettings: StateFlow<FocusSettings> = settingsDataStore.focusSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusSettings())

    private val _todaySummary = MutableStateFlow(
        DailyUsageSummary(
            dateKey = "",
            dayLabel = "",
            totalScreenTimeMs = 0L,
            focusedTimeMs = 0L,
            distractedTimeMs = 0L,
            unlockCount = 0,
            blockedAttempts = 0,
            dailyScore = 100,
            topApps = emptyList()
        )
    )
    val todaySummary: StateFlow<DailyUsageSummary> = _todaySummary.asStateFlow()

    private val _permissionStatus = MutableStateFlow(PermissionHelper.getStatus(context))
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _showStrictDialog = MutableStateFlow(false)
    val showStrictDialog: StateFlow<Boolean> = _showStrictDialog.asStateFlow()

    init {
        refreshStatus()
        viewModelScope.launch {
            while (isActive) {
                _todaySummary.value = usageRepository.getTodaySummary()
                delay(15_000L)
            }
        }
    }

    fun refreshStatus() {
        _permissionStatus.value = PermissionHelper.getStatus(context)
        viewModelScope.launch {
            usageRepository.refreshTodayUsage()
            _todaySummary.value = usageRepository.getTodaySummary()
        }
        focusEnforcementManager.syncMonitorService()
    }

    fun onToggleFocusRequested(enable: Boolean) {
        val current = focusSettings.value
        if (!enable && current.focusEnabled && current.strictModeEnabled) {
            _showStrictDialog.value = true
        } else {
            setFocusEnabled(enable)
        }
    }

    fun confirmStrictDisable() {
        _showStrictDialog.value = false
        setFocusEnabled(false)
    }

    fun dismissStrictDialog() {
        _showStrictDialog.value = false
    }

    private fun setFocusEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setFocusEnabled(enabled)
            focusEnforcementManager.syncMonitorService()
        }
    }
}
