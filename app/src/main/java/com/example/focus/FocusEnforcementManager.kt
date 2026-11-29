package com.example.focus

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.example.data.prefs.SettingsDataStore
import com.example.data.repository.AppCatalogRepository
import com.example.data.repository.UsageRepository
import com.example.domain.model.FocusSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FocusEnforcementManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val appCatalogRepository: AppCatalogRepository,
    private val usageRepository: UsageRepository,
    private val blockOverlayController: BlockOverlayController
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _currentSettings = MutableStateFlow(FocusSettings())
    val currentSettings: StateFlow<FocusSettings> = _currentSettings.asStateFlow()

    private val lastBlockedTimestamp = AtomicLong(0L)
    @Volatile
    private var lastBlockedPkg: String? = null

    init {
        scope.launch {
            settingsDataStore.focusSettings.collect { settings ->
                _currentSettings.value = settings
            }
        }
    }

    fun isFocusActiveNow(): Boolean {
        val settings = _currentSettings.value
        return settings.focusEnabled || SettingsDataStore.isScheduleActiveNow(settings.schedule)
    }

    fun shouldBlockPackage(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        if (!isFocusActiveNow()) return false
        if (packageName == context.packageName) return false
        if (packageName == "com.android.systemui" || packageName == "android") return false
        if (packageName in appCatalogRepository.getHomeLauncherPackages()) return false
        if (appCatalogRepository.isMusicApp(packageName)) return false

        return packageName in _currentSettings.value.blockedPackages
    }

    fun onForegroundPackageDetected(packageName: String?) {
        if (packageName == null) return

        // Dismiss overlay automatically if user returned to Home or Re Self
        if (packageName == context.packageName || packageName in appCatalogRepository.getHomeLauncherPackages()) {
            mainHandler.post { blockOverlayController.dismiss() }
            return
        }

        if (!shouldBlockPackage(packageName)) return

        val now = System.currentTimeMillis()
        val prevTs = lastBlockedTimestamp.get()
        if (packageName == lastBlockedPkg && (now - prevTs) < 1_500L && blockOverlayController.isShowing) {
            return
        }

        lastBlockedPkg = packageName
        lastBlockedTimestamp.set(now)
        val appName = appCatalogRepository.getAppLabel(packageName)

        scope.launch {
            usageRepository.recordBlockedAttempt()
        }

        mainHandler.post {
            if (Settings.canDrawOverlays(context)) {
                blockOverlayController.show(appName) {
                    navigateHome()
                }
            } else {
                val intent = Intent(context, BlockActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(BlockActivity.EXTRA_APP_NAME, appName)
                }
                context.startActivity(intent)
            }
        }
    }

    fun navigateHome() {
        blockOverlayController.dismiss()
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(homeIntent)
    }

    fun syncMonitorService() {
        val settings = _currentSettings.value
        if (settings.focusEnabled || settings.schedule.enabled) {
            FocusMonitorService.start(context)
        } else {
            FocusMonitorService.stop(context)
        }
    }
}
