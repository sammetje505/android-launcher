package com.minimalist.launcher.notification

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.minimalist.launcher.MinimalistApplication
import com.minimalist.launcher.data.NotificationPreview
import com.minimalist.launcher.data.NotificationRepository

class NotificationListener : NotificationListenerService() {

    private var notificationRepository: NotificationRepository? = null
    private val appNameCache = mutableMapOf<String, String>()

    override fun onCreate() {
        super.onCreate()
        instance = this
        notificationRepository = (applicationContext as MinimalistApplication).notificationRepository
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        super.onNotificationPosted(sbn)
        processNotification(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        super.onNotificationRemoved(sbn)
        val current = notificationRepository?.getNotification(sbn.packageName)
        if (current == null || current.key.isBlank() || current.key == sbn.key) {
            notificationRepository?.removeNotification(sbn.packageName)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            notificationRepository?.clearAll()
            activeNotifications?.forEach { processNotification(it) }
            (applicationContext as? MinimalistApplication)?.mediaWidgetController?.refresh()
        } catch (e: Exception) {
            // Listener may not be ready yet
        }
    }

    private fun processNotification(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return

        val notification = sbn.notification
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString() ?: ""
        val displayText = if (text.isNotBlank()) text else subText

        if (title.isBlank() && displayText.isBlank()) return

        val preview = NotificationPreview(
            packageName = sbn.packageName,
            title = title,
            text = displayText,
            timestamp = sbn.postTime,
            isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0,
            key = sbn.key,
            appName = resolveAppName(sbn.packageName)
        )
        notificationRepository?.updateNotification(preview)
    }

    private fun resolveAppName(pkg: String): String {
        return appNameCache.getOrPut(pkg) {
            runCatching {
                val pm = packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)
        }
    }

    companion object {
        @Volatile
        private var instance: NotificationListener? = null

        fun dismiss(key: String) {
            if (key.isBlank()) return
            runCatching { instance?.cancelNotification(key) }
        }

        fun dismissAll(keys: Collection<String>) {
            keys.forEach { dismiss(it) }
        }
    }
}
