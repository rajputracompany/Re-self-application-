package com.example.domain.model

import android.net.Uri

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isMusicApp: Boolean,
    val isBlocked: Boolean
)

data class AppUsageStat(
    val packageName: String,
    val appName: String,
    val totalTimeMs: Long,
    val isDistracting: Boolean,
    val isMusicApp: Boolean
)

data class DailyUsageSummary(
    val dateKey: String,
    val dayLabel: String,
    val totalScreenTimeMs: Long,
    val focusedTimeMs: Long,
    val distractedTimeMs: Long,
    val unlockCount: Int,
    val blockedAttempts: Int,
    val dailyScore: Int,
    val topApps: List<AppUsageStat>
)

data class FocusSchedule(
    val enabled: Boolean = false,
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 17,
    val endMinute: Int = 0,
    val activeDays: Set<Int> = setOf(1, 2, 3, 4, 5) // 1=Mon..7=Sun (java.time.DayOfWeek value)
)

data class FocusSettings(
    val focusEnabled: Boolean = false,
    val strictModeEnabled: Boolean = false,
    val blockedPackages: Set<String> = emptySet(),
    val schedule: FocusSchedule = FocusSchedule(),
    val onboardingDismissed: Boolean = false
)

data class PermissionStatus(
    val usageAccessGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val audioPermissionGranted: Boolean = false,
    val notificationPermissionGranted: Boolean = false
) {
    val allFocusPermissionsGranted: Boolean
        get() = usageAccessGranted && overlayGranted && accessibilityEnabled
}

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri?
)

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val songCount: Int,
    val albumArtUri: Uri?,
    val songs: List<Song>
)

data class Artist(
    val name: String,
    val albumCount: Int,
    val songCount: Int,
    val songs: List<Song>
)

data class PlaylistWithSongs(
    val id: Long,
    val name: String,
    val songs: List<Song>
)

enum class RepeatModeOption {
    OFF, ALL, ONE
}

data class PlaybackUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF
)
