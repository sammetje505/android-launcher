package com.minimalist.launcher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.minimalist.launcher.MinimalistApplication
import com.minimalist.launcher.data.AppRepository
import com.minimalist.launcher.data.ContactRepository
import com.minimalist.launcher.data.NotificationPreview
import com.minimalist.launcher.data.NotificationRepository
import com.minimalist.launcher.data.SearchResult
import com.minimalist.launcher.data.SearchType
import com.minimalist.launcher.media.MediaWidgetController
import com.minimalist.launcher.notification.NotificationListener
import com.minimalist.launcher.nativecore.NativeCore
import com.minimalist.launcher.settings.LauncherSettingsRepository
import com.minimalist.launcher.system.QuickSettingsController

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MinimalistApplication
    private val appRepository: AppRepository = app.appRepository
    private val notificationRepository: NotificationRepository = app.notificationRepository
    private val contactRepository: ContactRepository = app.contactRepository
    private val mediaController: MediaWidgetController = app.mediaWidgetController

    val quickSettings: QuickSettingsController = app.quickSettingsController
    val settingsRepository: LauncherSettingsRepository = app.settingsRepository

    val apps = appRepository.apps
    val notifications = notificationRepository.notifications
    val contacts = contactRepository.contacts
    val availableLetters = appRepository.availableLetters

    val mediaState = mediaController.state
    val mediaArtwork = mediaController.artwork

    fun onSearchQueryChange(query: String) {
        // Filtering happens in performSearch
    }

    fun launchApp(packageName: String, componentName: String?) {
        appRepository.launchApp(getApplication(), packageName, componentName)
    }

    fun dismissNotification(preview: NotificationPreview) {
        notificationRepository.removeNotification(preview.packageName)
        NotificationListener.dismiss(preview.key)
    }

    fun clearAllNotifications() {
        val keys = notificationRepository.notifications.value?.values?.map { it.key } ?: emptyList()
        notificationRepository.clearAll()
        NotificationListener.dismissAll(keys)
    }

    fun refreshContacts() {
        contactRepository.refreshContacts()
    }

    fun refreshMedia() {
        mediaController.refresh()
    }

    fun togglePlayPause() = mediaController.playPause()
    fun skipNext() = mediaController.skipNext()
    fun skipPrevious() = mediaController.skipPrevious()

    fun performSearch(query: String): List<SearchResult> {
        if (query.isBlank()) return emptyList()
        // Rust core search is used instead of Kotlin filtering.
        val results = mutableListOf<SearchResult>()

        val appsList = apps.value ?: emptyList()
        val matchedIndices = NativeCore.searchIndices(query, appsList.map { it.label }, 8)
        matchedIndices.forEach { idx ->
            val app = appsList.getOrNull(idx) ?: return@forEach
            results.add(
                SearchResult(
                    type = SearchType.APP,
                    label = app.label,
                    subtitle = app.packageName,
                    action = "launch_app",
                    data = app.packageName
                )
            )
        }

        contactRepository.searchContacts(query).take(4).forEach { contact ->
            results.add(
                SearchResult(
                    type = SearchType.CONTACT,
                    label = contact.name,
                    subtitle = contact.phoneNumber,
                    action = "call_contact",
                    data = contact.phoneNumber
                )
            )
        }

        if (query.contains(" ") || query.contains(".")) {
            results.add(
                SearchResult(
                    type = SearchType.WEB,
                    label = "Search web for \"$query\"",
                    action = "web_search",
                    data = query
                )
            )
        }

        return results
    }
}
