package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.UsageRepository
import com.example.domain.model.DailyUsageSummary
import com.example.focus.PermissionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UsageViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val usageRepository: UsageRepository
) : ViewModel() {

    val weeklyUsage: StateFlow<List<DailyUsageSummary>> = usageRepository.observeWeeklyUsage()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _hasUsageAccess = MutableStateFlow(PermissionHelper.hasUsageAccess(context))
    val hasUsageAccess: StateFlow<Boolean> = _hasUsageAccess.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _hasUsageAccess.value = PermissionHelper.hasUsageAccess(context)
        viewModelScope.launch {
            usageRepository.refreshTodayUsage()
        }
    }
}
