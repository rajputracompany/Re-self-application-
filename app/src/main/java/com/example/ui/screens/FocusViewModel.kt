package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.prefs.SettingsDataStore
import com.example.data.repository.AppCatalogRepository
import com.example.domain.model.FocusSchedule
import com.example.domain.model.FocusSettings
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.PermissionStatus
import com.example.focus.FocusEnforcementManager
import com.example.focus.PermissionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FocusViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val appCatalogRepository: AppCatalogRepository,
    private val focusEnforcementManager: FocusEnforcementManager
) : ViewModel() {

    val focusSettings: StateFlow<FocusSettings> = settingsDataStore.focusSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusSettings())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val installedApps: StateFlow<List<InstalledAppInfo>> = combine(
        appCatalogRepository.observeInstalledApps(),
        _searchQuery
    ) { apps, query ->
        if (query.isBlank()) apps
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _permissionStatus = MutableStateFlow(PermissionHelper.getStatus(context))
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _showStrictDialog = MutableStateFlow(false)
    val showStrictDialog: StateFlow<Boolean> = _showStrictDialog.asStateFlow()

    fun refreshPermissions() {
        _permissionStatus.value = PermissionHelper.getStatus(context)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun onToggleFocusRequested(enable: Boolean) {
        val current = focusSettings.value
        if (!enable && current.focusEnabled && current.strictModeEnabled) {
            _showStrictDialog.value = true
        } else {
            viewModelScope.launch {
                settingsDataStore.setFocusEnabled(enable)
                focusEnforcementManager.syncMonitorService()
            }
        }
    }

    fun confirmStrictDisable() {
        _showStrictDialog.value = false
        viewModelScope.launch {
            settingsDataStore.setFocusEnabled(false)
            focusEnforcementManager.syncMonitorService()
        }
    }

    fun dismissStrictDialog() {
        _showStrictDialog.value = false
    }

    fun setStrictMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setStrictModeEnabled(enabled)
        }
    }

    fun toggleAppBlocked(app: InstalledAppInfo) {
        if (app.isMusicApp) return
        viewModelScope.launch {
            settingsDataStore.toggleBlockedPackage(app.packageName)
        }
    }

    fun updateSchedule(schedule: FocusSchedule) {
        viewModelScope.launch {
            settingsDataStore.updateSchedule(schedule)
            focusEnforcementManager.syncMonitorService()
        }
    }
}
