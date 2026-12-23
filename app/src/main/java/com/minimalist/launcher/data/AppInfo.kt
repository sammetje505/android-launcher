package com.minimalist.launcher.data

import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

@Serializable
data class AppInfo(
    val packageName: String,
    val label: String,
    val iconRes: String? = null,
    val isSystem: Boolean = false,
    val firstLetter: Char = '#',
    val componentName: String? = null
) {
    companion object {
        fun fromResolveInfo(info: ResolveInfo, pm: android.content.pm.PackageManager): AppInfo {
            val appInfo = info.activityInfo.applicationInfo
            val label = info.loadLabel(pm).toString()
            val firstChar = label.firstOrNull()?.uppercase()?.first() ?: '#'
            val letter = if (firstChar.isLetter()) firstChar else '#'
            
            return AppInfo(
                packageName = appInfo.packageName,
                label = label,
                iconRes = null,
                isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                firstLetter = letter,
                componentName = info.activityInfo.name
            )
        }
    }
}

@Serializable
data class NotificationPreview(
    val packageName: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val iconRes: String? = null,
    val isOngoing: Boolean = false,
    val key: String = "",
    val appName: String = ""
)

@Serializable
data class MediaState(
    val packageName: String,
    val title: String,
    val artist: String,
    val artworkUri: String? = null,
    val isPlaying: Boolean = false,
    val position: Long = 0,
    val duration: Long = 0,
    val actions: Set<MediaAction> = emptySet()
)

enum class MediaAction {
    PLAY_PAUSE, NEXT, PREVIOUS, STOP, REWIND, FAST_FORWARD
}

@Serializable
data class ContactInfo(
    val name: String,
    val phoneNumber: String,
    val photoUri: String? = null,
    val firstLetter: Char = '#'
) {
    companion object {
        fun fromCursor(cursor: android.database.Cursor): ContactInfo {
            val name = cursor.getString(cursor.getColumnIndexOrThrow(android.provider.ContactsContract.Contacts.DISPLAY_NAME)) ?: ""
            val id = cursor.getString(cursor.getColumnIndexOrThrow(android.provider.ContactsContract.Contacts._ID)) ?: ""
            val firstChar = name.firstOrNull()?.uppercase()?.first() ?: '#'
            val letter = if (firstChar.isLetter()) firstChar else '#'
            return ContactInfo(name = name, phoneNumber = "", photoUri = null, firstLetter = letter)
        }
    }
}

@Serializable
data class SearchResult(
    val type: SearchType,
    val label: String,
    val subtitle: String? = null,
    val iconRes: String? = null,
    val action: String,
    val data: String? = null
)

enum class SearchType { APP, CONTACT, WEB, SHORTCUT }