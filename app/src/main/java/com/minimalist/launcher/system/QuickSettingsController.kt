package com.minimalist.launcher.system

import android.app.Activity
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.annotation.DrawableRes
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.minimalist.launcher.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class QuickTileId(val label: String, @DrawableRes val iconRes: Int) {
    WIFI("Wi-Fi", R.drawable.ic_qs_wifi),
    BLUETOOTH("Bluetooth", R.drawable.ic_qs_bluetooth),
    FLASHLIGHT("Flashlight", R.drawable.ic_qs_flashlight),
    DND("Do not disturb", R.drawable.ic_qs_dnd),
    ROTATION("Auto rotate", R.drawable.ic_qs_rotation),
    AIRPLANE("Airplane mode", R.drawable.ic_qs_airplane),
    MOBILE_DATA("Mobile data", R.drawable.ic_qs_mobile_data),
    BATTERY_SAVER("Battery saver", R.drawable.ic_qs_battery_saver),
    LOCATION("Location", R.drawable.ic_qs_location),
    SOUND("Sound", R.drawable.ic_qs_sound)
}

data class QuickSettingsState(
    val wifiEnabled: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val flashlightEnabled: Boolean = false,
    val dndEnabled: Boolean = false,
    val autoRotate: Boolean = false,
    val airplaneMode: Boolean = false,
    val mobileDataEnabled: Boolean = false,
    val batterySaver: Boolean = false,
    val locationEnabled: Boolean = false,
    val soundEnabled: Boolean = true,
    val batteryLevel: Int = 0,
    val charging: Boolean = false,
    val brightness: Int = 128
) {
    fun isActive(id: QuickTileId): Boolean = when (id) {
        QuickTileId.WIFI -> wifiEnabled
        QuickTileId.BLUETOOTH -> bluetoothEnabled
        QuickTileId.FLASHLIGHT -> flashlightEnabled
        QuickTileId.DND -> dndEnabled
        QuickTileId.ROTATION -> autoRotate
        QuickTileId.AIRPLANE -> airplaneMode
        QuickTileId.MOBILE_DATA -> mobileDataEnabled
        QuickTileId.BATTERY_SAVER -> batterySaver
        QuickTileId.LOCATION -> locationEnabled
        QuickTileId.SOUND -> soundEnabled
    }
}

class QuickSettingsController(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("quick_settings", Context.MODE_PRIVATE)
    private var torchOn = false

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<QuickSettingsState> = _state.asStateFlow()

    private val _pinnedTiles = MutableStateFlow(loadPinned())
    val pinnedTiles: StateFlow<List<QuickTileId>> = _pinnedTiles.asStateFlow()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refresh()
        }
    }

    private val filter = IntentFilter().apply {
        addAction(Intent.ACTION_BATTERY_CHANGED)
        addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
        addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
        addAction(LocationManager.MODE_CHANGED_ACTION)
    }

    init {
        runCatching {
            ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        }
        refresh()
    }

    fun refresh() {
        _state.value = readState()
    }

    private fun readState(): QuickSettingsState {
        val wifi = runCatching {
            @Suppress("DEPRECATION")
            (appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.isWifiEnabled == true
        }.getOrDefault(false)

        val bluetooth = runCatching {
            (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter?.isEnabled == true
        }.getOrDefault(false)

        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val dnd = runCatching {
            nm?.currentInterruptionFilter != null &&
                nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)

        val autoRotate = runCatching {
            Settings.System.getInt(appContext.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        }.getOrDefault(false)

        val airplane = runCatching {
            Settings.Global.getInt(appContext.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)

        val mobileData = runCatching {
            val tm = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            tm?.isDataEnabled == true
        }.getOrDefault(false)

        val power = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batterySaver = power?.isPowerSaveMode == true

        val location = runCatching {
            val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm?.isLocationEnabled == true
            } else {
                @Suppress("DEPRECATION")
                Settings.Secure.getInt(appContext.contentResolver, Settings.Secure.LOCATION_MODE, 0) != 0
            }
        }.getOrDefault(false)

        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val sound = runCatching {
            audio?.ringerMode == AudioManager.RINGER_MODE_NORMAL
        }.getOrDefault(true)

        val brightness = runCatching {
            Settings.System.getInt(appContext.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
                .coerceIn(0, 255)
        }.getOrDefault(128)

        val batteryManager = appContext.getSystemService(Context.BATTERY_SERVICE) as? android.os.BatteryManager
        val battery = runCatching {
            batteryManager?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0
        }.getOrDefault(0).coerceIn(0, 100)
        val charging = runCatching { batteryManager?.isCharging == true }.getOrDefault(false)

        return QuickSettingsState(
            wifiEnabled = wifi,
            bluetoothEnabled = bluetooth,
            flashlightEnabled = torchOn,
            dndEnabled = dnd,
            autoRotate = autoRotate,
            airplaneMode = airplane,
            mobileDataEnabled = mobileData,
            batterySaver = batterySaver,
            locationEnabled = location,
            soundEnabled = sound,
            batteryLevel = battery,
            charging = charging,
            brightness = brightness
        )
    }

    private fun loadPinned(): List<QuickTileId> {
        val raw = prefs.getString(KEY_PINNED, null) ?: return DEFAULT_PINNED
        val parsed = raw.split(',').mapNotNull { name ->
            QuickTileId.entries.firstOrNull { it.name == name }
        }
        return if (parsed.isEmpty()) DEFAULT_PINNED else parsed
    }

    fun setPinned(id: QuickTileId, pinned: Boolean) {
        val current = _pinnedTiles.value.toMutableList()
        if (pinned) {
            if (id !in current) current.add(id)
        } else {
            current.remove(id)
        }
        savePinned(current)
    }

    fun movePinned(id: QuickTileId, delta: Int) {
        val current = _pinnedTiles.value.toMutableList()
        val index = current.indexOf(id)
        val target = index + delta
        if (index < 0 || target !in current.indices) return
        val item = current.removeAt(index)
        current.add(target, item)
        savePinned(current)
    }

    private fun savePinned(list: List<QuickTileId>) {
        _pinnedTiles.value = list
        prefs.edit().putString(KEY_PINNED, list.joinToString(",") { it.name }).apply()
    }

    fun onTileClick(id: QuickTileId) {
        when (id) {
            QuickTileId.WIFI -> openPanelOrSettings(Settings.Panel.ACTION_WIFI, Settings.ACTION_WIFI_SETTINGS)
            QuickTileId.BLUETOOTH -> openSettings(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            QuickTileId.FLASHLIGHT -> toggleTorch()
            QuickTileId.DND -> toggleDnd()
            QuickTileId.ROTATION -> toggleRotation()
            QuickTileId.AIRPLANE -> openSettings(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
            QuickTileId.MOBILE_DATA -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    openPanelOrSettings(Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIRELESS_SETTINGS)
                } else {
                    openSettings(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                }
            }
            QuickTileId.BATTERY_SAVER -> openSettings(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
            QuickTileId.LOCATION -> openSettings(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            QuickTileId.SOUND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    openPanelOrSettings(Settings.Panel.ACTION_VOLUME, Settings.ACTION_SOUND_SETTINGS)
                } else {
                    openSettings(Intent(Settings.ACTION_SOUND_SETTINGS))
                }
            }
        }
        refresh()
    }

    private fun toggleTorch() {
        val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        runCatching {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return
            torchOn = !torchOn
            cameraManager.setTorchMode(cameraId, torchOn)
        }.onFailure {
            torchOn = false
        }
    }

    private fun toggleDnd() {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!nm.isNotificationPolicyAccessGranted) {
            openSettings(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            return
        }
        val enable = nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
        runCatching {
            nm.setInterruptionFilter(
                if (enable) NotificationManager.INTERRUPTION_FILTER_NONE
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
        }
    }

    private fun toggleRotation() {
        if (!Settings.System.canWrite(appContext)) {
            openSettings(
                Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:${appContext.packageName}")
                )
            )
            return
        }
        val current = runCatching {
            Settings.System.getInt(appContext.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        }.getOrDefault(false)
        runCatching {
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (!current) 1 else 0
            )
        }
    }

    private fun openPanelOrSettings(panelAction: String, fallbackAction: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val opened = runCatching {
                appContext.startActivity(Intent(panelAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            if (opened) return
        }
        openSettings(Intent(fallbackAction))
    }

    private fun openSettings(intent: Intent) {
        runCatching {
            appContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun applyWindowBrightness(context: Context, fraction: Float) {
        val activity = context.findActivity() ?: return
        runCatching {
            val params = activity.window.attributes
            params.screenBrightness = fraction.coerceIn(0.02f, 1f)
            activity.window.attributes = params
        }
    }

    fun persistBrightness(value: Int) {
        if (!Settings.System.canWrite(appContext)) return
        runCatching {
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value.coerceIn(0, 255)
            )
        }
        refresh()
    }

    fun hasWriteSettings(): Boolean = Settings.System.canWrite(appContext)

    fun openWriteSettings() {
        openSettings(
            Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${appContext.packageName}")
            )
        )
    }

    companion object {
        private const val KEY_PINNED = "pinned_tiles"
        val DEFAULT_PINNED = listOf(
            QuickTileId.WIFI,
            QuickTileId.BLUETOOTH,
            QuickTileId.FLASHLIGHT,
            QuickTileId.DND,
            QuickTileId.ROTATION,
            QuickTileId.AIRPLANE,
            QuickTileId.MOBILE_DATA,
            QuickTileId.BATTERY_SAVER
        )
    }
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

fun isNotificationAccessGranted(context: Context): Boolean {
    return runCatching {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }.getOrDefault(false)
}
