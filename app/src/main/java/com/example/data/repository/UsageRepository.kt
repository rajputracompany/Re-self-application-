package com.example.data.repository

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.example.data.db.DailyUsageEntity
import com.example.data.db.ReSelfDao
import com.example.data.prefs.SettingsDataStore
import com.example.domain.model.AppUsageStat
import com.example.domain.model.DailyUsageSummary
import com.example.focus.PermissionHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class UsageRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val usageStatsManager: UsageStatsManager,
    private val reSelfDao: ReSelfDao,
    private val appCatalogRepository: AppCatalogRepository,
    private val settingsDataStore: SettingsDataStore
) {
    fun observeWeeklyUsage(): Flow<List<DailyUsageSummary>> {
        return combine(
            reSelfDao.observeRecentUsage(),
            settingsDataStore.focusSettings
        ) { dbEntries, settings ->
            buildSevenDaySummaries(dbEntries, settings.blockedPackages)
        }
    }

    suspend fun refreshTodayUsage() = withContext(Dispatchers.IO) {
        if (!PermissionHelper.hasUsageAccess(context)) return@withContext
        val today = LocalDate.now()
        val settings = settingsDataStore.focusSettings.first()
        val summary = computeDayFromUsageEvents(today, settings.blockedPackages)
        val existing = reSelfDao.getDailyUsage(summary.dateKey)
        val mergedUnlocks = maxOf(summary.unlockCount, existing?.unlockCount ?: 0)
        val mergedBlocked = maxOf(summary.blockedAttempts, existing?.blockedAttempts ?: 0)
        val mergedScore = computeDailyScore(
            focusedTimeMs = summary.focusedTimeMs,
            distractedTimeMs = summary.distractedTimeMs,
            blockedAttempts = mergedBlocked
        )
        reSelfDao.upsertDailyUsage(
            DailyUsageEntity(
                dateKey = summary.dateKey,
                totalScreenTimeMs = summary.totalScreenTimeMs,
                focusedTimeMs = summary.focusedTimeMs,
                distractedTimeMs = summary.distractedTimeMs,
                unlockCount = mergedUnlocks,
                blockedAttempts = mergedBlocked,
                dailyScore = mergedScore
            )
        )
    }

    suspend fun getTodaySummary(): DailyUsageSummary = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        val settings = settingsDataStore.focusSettings.first()
        val dateKey = today.toString()
        val dbEntry = reSelfDao.getDailyUsage(dateKey)
        if (!PermissionHelper.hasUsageAccess(context)) {
            return@withContext DailyUsageSummary(
                dateKey = dateKey,
                dayLabel = today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(),
                totalScreenTimeMs = dbEntry?.totalScreenTimeMs ?: 0L,
                focusedTimeMs = dbEntry?.focusedTimeMs ?: 0L,
                distractedTimeMs = dbEntry?.distractedTimeMs ?: 0L,
                unlockCount = dbEntry?.unlockCount ?: 0,
                blockedAttempts = dbEntry?.blockedAttempts ?: 0,
                dailyScore = dbEntry?.dailyScore ?: 100,
                topApps = emptyList()
            )
        }
        val computed = computeDayFromUsageEvents(today, settings.blockedPackages)
        val mergedUnlocks = maxOf(computed.unlockCount, dbEntry?.unlockCount ?: 0)
        val mergedBlocked = maxOf(computed.blockedAttempts, dbEntry?.blockedAttempts ?: 0)
        val score = computeDailyScore(computed.focusedTimeMs, computed.distractedTimeMs, mergedBlocked)
        computed.copy(
            unlockCount = mergedUnlocks,
            blockedAttempts = mergedBlocked,
            dailyScore = score
        )
    }

    suspend fun recordUnlock() = withContext(Dispatchers.IO) {
        val dateKey = LocalDate.now().toString()
        val updated = reSelfDao.incrementUnlockCount(dateKey)
        if (updated == 0) {
            reSelfDao.upsertDailyUsage(
                DailyUsageEntity(
                    dateKey = dateKey,
                    unlockCount = 1,
                    dailyScore = 100
                )
            )
        }
    }

    suspend fun recordBlockedAttempt() = withContext(Dispatchers.IO) {
        val dateKey = LocalDate.now().toString()
        val updated = reSelfDao.incrementBlockedAttempts(dateKey)
        if (updated == 0) {
            reSelfDao.upsertDailyUsage(
                DailyUsageEntity(
                    dateKey = dateKey,
                    blockedAttempts = 1,
                    dailyScore = 98
                )
            )
        }
    }

    private suspend fun buildSevenDaySummaries(
        dbEntries: List<DailyUsageEntity>,
        blockedPackages: Set<String>
    ): List<DailyUsageSummary> = withContext(Dispatchers.IO) {
        val byDate = dbEntries.associateBy { it.dateKey }
        val today = LocalDate.now()
        val hasUsageAccess = PermissionHelper.hasUsageAccess(context)

        (6 downTo 0).map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            val dateKey = date.toString()
            val dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                .take(3)
                .uppercase()
            val cached = byDate[dateKey]

            if (hasUsageAccess && (daysAgo == 0 || cached == null)) {
                val computed = computeDayFromUsageEvents(date, blockedPackages)
                val unlocks = maxOf(computed.unlockCount, cached?.unlockCount ?: 0)
                val blocked = maxOf(computed.blockedAttempts, cached?.blockedAttempts ?: 0)
                val score = computeDailyScore(computed.focusedTimeMs, computed.distractedTimeMs, blocked)
                if (daysAgo > 0 && computed.totalScreenTimeMs > 0L) {
                    reSelfDao.upsertDailyUsage(
                        DailyUsageEntity(
                            dateKey = dateKey,
                            totalScreenTimeMs = computed.totalScreenTimeMs,
                            focusedTimeMs = computed.focusedTimeMs,
                            distractedTimeMs = computed.distractedTimeMs,
                            unlockCount = unlocks,
                            blockedAttempts = blocked,
                            dailyScore = score
                        )
                    )
                }
                computed.copy(
                    dayLabel = dayLabel,
                    unlockCount = unlocks,
                    blockedAttempts = blocked,
                    dailyScore = score
                )
            } else {
                val topApps = if (hasUsageAccess && daysAgo == 0) {
                    computeDayFromUsageEvents(date, blockedPackages).topApps
                } else {
                    emptyList()
                }
                DailyUsageSummary(
                    dateKey = dateKey,
                    dayLabel = dayLabel,
                    totalScreenTimeMs = cached?.totalScreenTimeMs ?: 0L,
                    focusedTimeMs = cached?.focusedTimeMs ?: 0L,
                    distractedTimeMs = cached?.distractedTimeMs ?: 0L,
                    unlockCount = cached?.unlockCount ?: 0,
                    blockedAttempts = cached?.blockedAttempts ?: 0,
                    dailyScore = cached?.dailyScore ?: 100,
                    topApps = topApps
                )
            }
        }
    }

    private fun computeDayFromUsageEvents(
        date: LocalDate,
        blockedPackages: Set<String>
    ): DailyUsageSummary {
        val zone = ZoneId.systemDefault()
        val startMs = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val nowMs = System.currentTimeMillis()
        val endOfDayMs = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = minOf(nowMs, endOfDayMs)

        if (endMs <= startMs) {
            return DailyUsageSummary(
                dateKey = date.toString(),
                dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3).uppercase(),
                totalScreenTimeMs = 0L,
                focusedTimeMs = 0L,
                distractedTimeMs = 0L,
                unlockCount = 0,
                blockedAttempts = 0,
                dailyScore = 100,
                topApps = emptyList()
            )
        }

        val events = usageStatsManager.queryEvents(startMs, endMs)
        val event = UsageEvents.Event()
        val activeStartByPkg = mutableMapOf<String, Long>()
        val durationByPkg = mutableMapOf<String, Long>()
        var unlockEvents = 0

        val homePackages = appCatalogRepository.getHomeLauncherPackages()
        val ignoredPackages = homePackages + setOf("com.android.systemui")

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    activeStartByPkg[pkg] = event.timeStamp
                }
                UsageEvents.Event.ACTIVITY_PAUSED -> {
                    val start = activeStartByPkg.remove(pkg)
                    if (start != null && event.timeStamp >= start) {
                        val delta = event.timeStamp - start
                        if (delta < 12 * 3600_000L) {
                            durationByPkg[pkg] = (durationByPkg[pkg] ?: 0L) + delta
                        }
                    }
                }
                18 -> { // UsageEvents.Event.KEYGUARD_HIDDEN
                    unlockEvents++
                }
            }
        }

        // Close any still-foreground activity up to endMs (only if today)
        if (date == LocalDate.now()) {
            activeStartByPkg.forEach { (pkg, start) ->
                if (endMs > start && (endMs - start) < 4 * 3600_000L) {
                    durationByPkg[pkg] = (durationByPkg[pkg] ?: 0L) + (endMs - start)
                }
            }
        }

        val appStats = durationByPkg.entries
            .filter { (pkg, ms) -> pkg !in ignoredPackages && ms >= 1_000L }
            .map { (pkg, ms) ->
                val isMusic = appCatalogRepository.isMusicApp(pkg)
                AppUsageStat(
                    packageName = pkg,
                    appName = appCatalogRepository.getAppLabel(pkg),
                    totalTimeMs = ms,
                    isDistracting = !isMusic && pkg in blockedPackages,
                    isMusicApp = isMusic
                )
            }
            .sortedByDescending { it.totalTimeMs }

        val totalScreenTimeMs = appStats.sumOf { it.totalTimeMs }
        val distractedTimeMs = appStats.filter { it.isDistracting }.sumOf { it.totalTimeMs }
        val focusedTimeMs = (totalScreenTimeMs - distractedTimeMs).coerceAtLeast(0L)
        val score = computeDailyScore(focusedTimeMs, distractedTimeMs, 0)

        return DailyUsageSummary(
            dateKey = date.toString(),
            dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3).uppercase(),
            totalScreenTimeMs = totalScreenTimeMs,
            focusedTimeMs = focusedTimeMs,
            distractedTimeMs = distractedTimeMs,
            unlockCount = unlockEvents,
            blockedAttempts = 0,
            dailyScore = score,
            topApps = appStats
        )
    }

    private fun computeDailyScore(
        focusedTimeMs: Long,
        distractedTimeMs: Long,
        blockedAttempts: Int
    ): Int {
        val total = focusedTimeMs + distractedTimeMs
        if (total == 0L) {
            return (100 - blockedAttempts * 2).coerceIn(0, 100)
        }
        val focusRatio = focusedTimeMs.toDouble() / total.toDouble()
        val rawScore = (focusRatio * 100.0).roundToInt() - (blockedAttempts * 2).coerceAtMost(20)
        return rawScore.coerceIn(0, 100)
    }

    fun getCurrentForegroundPackage(): String? {
        if (!PermissionHelper.hasUsageAccess(context)) return null
        val end = System.currentTimeMillis()
        val start = end - 30_000L
        val events = usageStatsManager.queryEvents(start, end)
        val event = UsageEvents.Event()
        var latestPkg: String? = null
        var latestTs = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED && event.timeStamp >= latestTs) {
                latestTs = event.timeStamp
                latestPkg = event.packageName
            }
        }
        return latestPkg
    }
}
