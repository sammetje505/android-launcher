package com.minimalist.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.minimalist.launcher.nativecore.NativeCore

interface AppRepository {
    val apps: LiveData<List<AppInfo>>
    fun getAppsByLetter(letter: Char): List<AppInfo>
    val availableLetters: List<Char>
    fun launchApp(context: Context, packageName: String, componentName: String?): Boolean
    fun getAppInfo(packageName: String): AppInfo?
    fun refreshApps()
}

class AppRepositoryImpl(private val context: Context) : AppRepository {

    private val _apps = MutableLiveData<List<AppInfo>>(emptyList())
    override val apps: LiveData<List<AppInfo>> = _apps

    private val appsByLetter: MutableMap<Char, MutableList<AppInfo>> = mutableMapOf()
    override var availableLetters: List<Char> = listOf()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var loading = false

    init {
        loadAppsAsync()
    }

    override fun getAppsByLetter(letter: Char): List<AppInfo> {
        return appsByLetter[letter]?.toList() ?: emptyList()
    }

    override fun launchApp(context: Context, packageName: String, componentName: String?): Boolean {
        val pm = context.packageManager
        val intent = if (componentName != null) {
            Intent().apply {
                setClassName(packageName, componentName)
                action = Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_LAUNCHER)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
        } else {
            pm.getLaunchIntentForPackage(packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            } ?: return false
        }

        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun getAppInfo(packageName: String): AppInfo? {
        return _apps.value?.find { it.packageName == packageName }
    }

    override fun refreshApps() {
        loadAppsAsync()
    }

    private fun loadAppsAsync() {
        if (loading) return
        loading = true
        Thread({
            try {
                val pm = context.packageManager
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolveInfos = pm.queryIntentActivities(intent, PackageManager.GET_META_DATA)

                val rawApps = resolveInfos
                    .map { AppInfo.fromResolveInfo(it, pm) }
                    .filter { it.packageName != context.packageName }
                    .distinctBy { it.packageName to it.componentName }
                val order = NativeCore.sortIndicesByLabel(rawApps.map { it.label })
                val apps = order.mapNotNull { rawApps.getOrNull(it) }

                mainHandler.post {
                    val grouped = apps.groupBy { it.firstLetter }
                        .mapValues { (_, list) -> list.toMutableList() }
                    appsByLetter.clear()
                    appsByLetter.putAll(grouped)
                    availableLetters = grouped.keys.toList().sorted()
                    _apps.value = apps
                    loading = false
                }
            } catch (e: Exception) {
                loading = false
            }
        }, "AppListLoader").start()
    }
}
