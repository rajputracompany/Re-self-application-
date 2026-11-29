package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.prefs.SettingsDataStore
import com.example.domain.model.InstalledAppInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppCatalogRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val packageManager: PackageManager,
    private val settingsDataStore: SettingsDataStore
) {
    private val labelCache = ConcurrentHashMap<String, String>()
    private val musicAppCache = ConcurrentHashMap<String, Boolean>()

    fun observeInstalledApps(): Flow<List<InstalledAppInfo>> {
        return settingsDataStore.focusSettings.map { settings ->
            loadInstalledLauncherApps(settings.blockedPackages)
        }.flowOn(Dispatchers.IO)
    }

    suspend fun loadInstalledLauncherApps(blockedPackages: Set<String>): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(launcherIntent, 0)
            }

            val homePackages = getHomeLauncherPackages()
            val ownPackage = context.packageName

            resolveInfos
                .mapNotNull { info -> info.activityInfo?.applicationInfo }
                .distinctBy { it.packageName }
                .filter { appInfo ->
                    appInfo.packageName != ownPackage && appInfo.packageName !in homePackages
                }
                .map { appInfo ->
                    val pkg = appInfo.packageName
                    val label = appInfo.loadLabel(packageManager).toString().ifBlank { pkg }
                    labelCache[pkg] = label
                    val isMusic = isMusicApplication(appInfo)
                    musicAppCache[pkg] = isMusic
                    InstalledAppInfo(
                        packageName = pkg,
                        label = label,
                        isMusicApp = isMusic,
                        isBlocked = !isMusic && pkg in blockedPackages
                    )
                }
                .sortedWith(compareByDescending<InstalledAppInfo> { it.isBlocked }.thenBy { it.label.lowercase() })
        }

    fun getAppLabel(packageName: String): String {
        labelCache[packageName]?.let { return it }
        return try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            val label = packageManager.getApplicationLabel(appInfo).toString()
            labelCache[packageName] = label
            label
        } catch (_: Exception) {
            packageName.substringAfterLast('.')
        }
    }

    fun isMusicApp(packageName: String): Boolean {
        if (packageName == context.packageName) return true
        musicAppCache[packageName]?.let { return it }
        return try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            val result = isMusicApplication(appInfo)
            musicAppCache[packageName] = result
            result
        } catch (_: Exception) {
            isKnownMusicPackage(packageName)
        }
    }

    fun getHomeLauncherPackages(): Set<String> {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(homeIntent, 0)
        }
        return resolveInfos.mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    private fun isMusicApplication(appInfo: ApplicationInfo): Boolean {
        if (appInfo.category == ApplicationInfo.CATEGORY_AUDIO) return true
        return isKnownMusicPackage(appInfo.packageName)
    }

    private fun isKnownMusicPackage(packageName: String): Boolean {
        val lower = packageName.lowercase()
        val knownKeywords = listOf(
            "spotify",
            "apple.android.music",
            "youtube.music",
            "tidal",
            "deezer",
            "soundcloud",
            "pandora",
            "audiomack",
            "bandcamp",
            "musicolet",
            "poweramp",
            "foobar2000",
            "blackplayer",
            "phonograph",
            "pulsar",
            "retro.music",
            "mediamonkey",
            "vlc",
            "musicplayer",
            "android.music"
        )
        return knownKeywords.any { lower.contains(it) }
    }
}
