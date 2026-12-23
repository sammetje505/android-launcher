package com.minimalist.launcher.data

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

interface NotificationRepository {
    val notifications: LiveData<Map<String, NotificationPreview>>
    fun getNotification(packageName: String): NotificationPreview?
    fun updateNotification(preview: NotificationPreview)
    fun removeNotification(packageName: String)
    fun clearAll()
}

class NotificationRepositoryImpl : NotificationRepository {

    private val _notifications = MutableLiveData<Map<String, NotificationPreview>>(emptyMap())
    override val notifications: LiveData<Map<String, NotificationPreview>> = _notifications

    override fun getNotification(packageName: String): NotificationPreview? {
        return _notifications.value?.get(packageName)
    }

    override fun updateNotification(preview: NotificationPreview) {
        val current = _notifications.value ?: emptyMap()
        _notifications.value = current + (preview.packageName to preview)
    }

    override fun removeNotification(packageName: String) {
        val current = _notifications.value ?: emptyMap()
        val newMap = current.toMutableMap()
        newMap.remove(packageName)
        _notifications.value = newMap
    }

    override fun clearAll() {
        _notifications.value = emptyMap()
    }
}