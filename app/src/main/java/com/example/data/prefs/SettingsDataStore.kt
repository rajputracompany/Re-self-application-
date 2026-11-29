package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.FocusSchedule
import com.example.domain.model.FocusSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

private val Context.reSelfDataStore: DataStore<Preferences> by preferencesDataStore(name = "reself_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val FOCUS_ENABLED = booleanPreferencesKey("focus_enabled")
        val STRICT_MODE_ENABLED = booleanPreferencesKey("strict_mode_enabled")
        val BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
        val SCHEDULE_ENABLED = booleanPreferencesKey("schedule_enabled")
        val SCHEDULE_START_HOUR = intPreferencesKey("schedule_start_hour")
        val SCHEDULE_START_MINUTE = intPreferencesKey("schedule_start_minute")
        val SCHEDULE_END_HOUR = intPreferencesKey("schedule_end_hour")
        val SCHEDULE_END_MINUTE = intPreferencesKey("schedule_end_minute")
        val SCHEDULE_DAYS = stringSetPreferencesKey("schedule_days")
        val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
    }

    val focusSettings: Flow<FocusSettings> = context.reSelfDataStore.data.map { prefs ->
        val daySet = prefs[Keys.SCHEDULE_DAYS]
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: setOf(1, 2, 3, 4, 5)
        FocusSettings(
            focusEnabled = prefs[Keys.FOCUS_ENABLED] ?: false,
            strictModeEnabled = prefs[Keys.STRICT_MODE_ENABLED] ?: false,
            blockedPackages = prefs[Keys.BLOCKED_PACKAGES] ?: emptySet(),
            schedule = FocusSchedule(
                enabled = prefs[Keys.SCHEDULE_ENABLED] ?: false,
                startHour = prefs[Keys.SCHEDULE_START_HOUR] ?: 9,
                startMinute = prefs[Keys.SCHEDULE_START_MINUTE] ?: 0,
                endHour = prefs[Keys.SCHEDULE_END_HOUR] ?: 17,
                endMinute = prefs[Keys.SCHEDULE_END_MINUTE] ?: 0,
                activeDays = daySet
            ),
            onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false
        )
    }

    suspend fun setFocusEnabled(enabled: Boolean) {
        context.reSelfDataStore.edit { prefs ->
            prefs[Keys.FOCUS_ENABLED] = enabled
        }
    }

    suspend fun setStrictModeEnabled(enabled: Boolean) {
        context.reSelfDataStore.edit { prefs ->
            prefs[Keys.STRICT_MODE_ENABLED] = enabled
        }
    }

    suspend fun toggleBlockedPackage(packageName: String) {
        context.reSelfDataStore.edit { prefs ->
            val current = prefs[Keys.BLOCKED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.BLOCKED_PACKAGES] = current
        }
    }

    suspend fun updateSchedule(schedule: FocusSchedule) {
        context.reSelfDataStore.edit { prefs ->
            prefs[Keys.SCHEDULE_ENABLED] = schedule.enabled
            prefs[Keys.SCHEDULE_START_HOUR] = schedule.startHour
            prefs[Keys.SCHEDULE_START_MINUTE] = schedule.startMinute
            prefs[Keys.SCHEDULE_END_HOUR] = schedule.endHour
            prefs[Keys.SCHEDULE_END_MINUTE] = schedule.endMinute
            prefs[Keys.SCHEDULE_DAYS] = schedule.activeDays.map { it.toString() }.toSet()
        }
    }

    suspend fun setOnboardingDismissed(dismissed: Boolean) {
        context.reSelfDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DISMISSED] = dismissed
        }
    }

    companion object {
        fun isScheduleActiveNow(schedule: FocusSchedule, now: LocalDateTime = LocalDateTime.now()): Boolean {
            if (!schedule.enabled) return false
            val dayValue = now.dayOfWeek.value // 1=Mon .. 7=Sun
            if (dayValue !in schedule.activeDays) return false

            val currentMinutes = now.hour * 60 + now.minute
            val startMinutes = schedule.startHour * 60 + schedule.startMinute
            val endMinutes = schedule.endHour * 60 + schedule.endMinute

            return if (startMinutes <= endMinutes) {
                currentMinutes in startMinutes until endMinutes
            } else {
                // Overnight study schedule (e.g., 22:00 to 06:00)
                currentMinutes >= startMinutes || currentMinutes < endMinutes
            }
        }
    }
}
