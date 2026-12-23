package com.minimalist.launcher.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LauncherSettings(
    val darkTheme: Boolean = true,
    val accentColor: Long = 0xFFEAEAEAL,
    val showClockWidget: Boolean = true,
    val showQuickButtons: Boolean = true,
    val showMusicWidget: Boolean = true,
    val showSearchBar: Boolean = true,
    val showNotificationPreviews: Boolean = true,
    val compactAppList: Boolean = false,
    val pinnedQuickApps: List<String> = emptyList(),
    val onboardingCompleted: Boolean = false
)

class LauncherSettingsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("launcher_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private fun read(): LauncherSettings {
        return LauncherSettings(
            darkTheme = prefs.getBoolean("dark_theme", true),
            accentColor = prefs.getLong("accent_tone", 0xFFEAEAEAL),
            showClockWidget = prefs.getBoolean("show_clock_widget", true),
            showQuickButtons = prefs.getBoolean("show_quick_buttons", true),
            showMusicWidget = prefs.getBoolean("show_music_widget", true),
            showSearchBar = prefs.getBoolean("show_search_bar", true),
            showNotificationPreviews = prefs.getBoolean("show_notification_previews", true),
            compactAppList = prefs.getBoolean("compact_app_list", false),
            pinnedQuickApps = prefs.getString("pinned_quick_apps", "")
                ?.split(',')
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            onboardingCompleted = prefs.getBoolean("onboarding_completed", false)
        )
    }

    private fun update(transform: (LauncherSettings) -> LauncherSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putBoolean("dark_theme", next.darkTheme)
            .putLong("accent_tone", next.accentColor)
            .putBoolean("show_clock_widget", next.showClockWidget)
            .putBoolean("show_quick_buttons", next.showQuickButtons)
            .putBoolean("show_music_widget", next.showMusicWidget)
            .putBoolean("show_search_bar", next.showSearchBar)
            .putBoolean("show_notification_previews", next.showNotificationPreviews)
            .putBoolean("compact_app_list", next.compactAppList)
            .putString("pinned_quick_apps", next.pinnedQuickApps.joinToString(","))
            .putBoolean("onboarding_completed", next.onboardingCompleted)
            .apply()
    }

    fun setDarkTheme(value: Boolean) = update { it.copy(darkTheme = value) }
    fun setAccentColor(value: Long) = update { it.copy(accentColor = value) }
    fun setShowClockWidget(value: Boolean) = update { it.copy(showClockWidget = value) }
    fun setShowQuickButtons(value: Boolean) = update { it.copy(showQuickButtons = value) }
    fun setShowMusicWidget(value: Boolean) = update { it.copy(showMusicWidget = value) }
    fun setShowSearchBar(value: Boolean) = update { it.copy(showSearchBar = value) }
    fun setShowNotificationPreviews(value: Boolean) = update { it.copy(showNotificationPreviews = value) }
    fun setCompactAppList(value: Boolean) = update { it.copy(compactAppList = value) }
    fun completeOnboarding() = update { it.copy(onboardingCompleted = true) }
    fun resetOnboarding() = update { it.copy(onboardingCompleted = false) }

    fun toggleQuickApp(packageName: String) {
        update { current ->
            val apps = current.pinnedQuickApps.toMutableList()
            if (packageName in apps) {
                apps.remove(packageName)
            } else if (apps.size < MAX_QUICK_APPS) {
                apps.add(packageName)
            } else {
                return@update current
            }
            current.copy(pinnedQuickApps = apps)
        }
    }

    companion object {
        const val MAX_QUICK_APPS = 6
    }
}
