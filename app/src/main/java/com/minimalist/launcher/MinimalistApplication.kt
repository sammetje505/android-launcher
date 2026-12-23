package com.minimalist.launcher

import android.app.Application
import androidx.room.Room
import com.minimalist.launcher.data.AppDatabase
import com.minimalist.launcher.data.AppRepository
import com.minimalist.launcher.data.AppRepositoryImpl
import com.minimalist.launcher.data.ContactRepository
import com.minimalist.launcher.data.ContactRepositoryImpl
import com.minimalist.launcher.data.NotificationRepository
import com.minimalist.launcher.data.NotificationRepositoryImpl
import com.minimalist.launcher.media.MediaRepository
import com.minimalist.launcher.media.MediaRepositoryImpl
import com.minimalist.launcher.media.MediaWidgetController
import com.minimalist.launcher.settings.LauncherSettingsRepository
import com.minimalist.launcher.system.QuickSettingsController

class MinimalistApplication : Application() {

    private val database by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "minimalist_launcher.db")
            .fallbackToDestructiveMigration()
            .build()
    }

    val appRepository: AppRepository by lazy {
        AppRepositoryImpl(this)
    }

    val notificationRepository: NotificationRepository by lazy {
        NotificationRepositoryImpl()
    }

    val contactRepository: ContactRepository by lazy {
        ContactRepositoryImpl(this)
    }

    val mediaRepository: MediaRepository by lazy {
        MediaRepositoryImpl()
    }

    val mediaWidgetController: MediaWidgetController by lazy {
        MediaWidgetController(this)
    }

    val quickSettingsController: QuickSettingsController by lazy {
        QuickSettingsController(this)
    }

    val settingsRepository: LauncherSettingsRepository by lazy {
        LauncherSettingsRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        // Do not start foreground services from Application.onCreate:
        // Android 12+ throws ForegroundServiceStartNotAllowedException when
        // the process is created in the background.
    }
}
