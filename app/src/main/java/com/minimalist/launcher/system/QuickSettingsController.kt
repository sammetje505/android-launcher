package com.minimalist.launcher.system

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.telephony.TelephonyManager
import android.widget.Toast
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
    private val mainHandler = Handler(Looper.getMainLooper())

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
        addAction(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED)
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

    private fun refreshSoon(delayMs: Long = 600L) {
        mainHandler.postDelayed({ refresh() }, delayMs)
    }

    fun hasWriteSecureSettings(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun readState(): QuickSettingsState {
        val cr = appContext.contentResolver

        val wm = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val wifi = isWifiEnabled(wm)

        val bluetooth = runCatching {
            (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)
                ?.adapter?.isEnabled
        }.getOrNull() ?: (Settings.Global.getInt(cr, Settings.Global.BLUETOOTH_ON, 0) == 1)

        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val dnd = runCatching {
            nm?.currentInterruptionFilter != null &&
                nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)

        val autoRotate = runCatching {
            Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        }.getOrDefault(false)

        val airplane = runCatching {
            Settings.Global.getInt(cr, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)

        val mobileData = readMobileDataEnabled()

        val power = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batterySaver = runCatching { power?.isPowerSaveMode == true }.getOrDefault(false)

        val location = runCatching {
            val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm?.isLocationEnabled == true
            } else {
                @Suppress("DEPRECATION")
                Settings.Secure.getInt(cr, Settings.Secure.LOCATION_MODE, 0) != 0
            }
        }.getOrDefault(false)

        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val sound = runCatching {
            audio?.ringerMode == AudioManager.RINGER_MODE_NORMAL
        }.getOrDefault(true)

        val brightness = runCatching {
            Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128)
                .coerceIn(0, 255)
        }.getOrDefault(128)

        val batteryManager =
            appContext.getSystemService(Context.BATTERY_SERVICE) as? android.os.BatteryManager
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

    private fun isWifiEnabled(wm: WifiManager?): Boolean {
        return runCatching {
            @Suppress("DEPRECATION")
            wm?.isWifiEnabled == true
        }.getOrElse {
            Settings.Global.getInt(appContext.contentResolver, Settings.Global.WIFI_ON, 0) == 1
        }
    }

    private fun readMobileDataEnabled(): Boolean {
        val cr = appContext.contentResolver
        val tm = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val apiValue = runCatching {
            @Suppress("DEPRECATION")
            tm?.isDataEnabled
        }.getOrNull()
        if (apiValue != null) return apiValue

        val setting = runCatching {
            Settings.Global.getInt(cr, "mobile_data", -1)
        }.getOrDefault(-1)
        return setting == 1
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
            QuickTileId.WIFI -> toggleWifi()
            QuickTileId.BLUETOOTH -> toggleBluetooth()
            QuickTileId.FLASHLIGHT -> toggleTorch()
            QuickTileId.DND -> toggleDnd()
            QuickTileId.ROTATION -> toggleRotation()
            QuickTileId.AIRPLANE -> toggleAirplaneMode()
            QuickTileId.MOBILE_DATA -> toggleMobileData()
            QuickTileId.BATTERY_SAVER -> toggleBatterySaver()
            QuickTileId.LOCATION -> toggleLocation()
            QuickTileId.SOUND -> cycleSoundMode()
        }
        refresh()
        refreshSoon()
    }

    private fun toast(message: String) {
        mainHandler.post {
            Toast.makeText(appContext, message, Toast.LENGTH_LONG).show()
        }
    }

    private fun toastSecureSettingsNeeded(feature: String) {
        toast("$feature needs WRITE_SECURE_SETTINGS. Grant it once via ADB (Settings → Permissions).")
    }

    private fun toggleWifi() {
        val wm = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (wm == null) {
            toast("Wi-Fi is unavailable")
            return
        }
        val enable = !isWifiEnabled(wm)
        var toggled = runCatching {
            @Suppress("DEPRECATION")
            wm.setWifiEnabled(enable)
        }.getOrDefault(false)

        if (!toggled) {
            if (!hasWriteSecureSettings()) {
                toastSecureSettingsNeeded("Wi-Fi toggle")
                return
            }
            toggled = runCatching {
                Settings.Global.putInt(
                    appContext.contentResolver,
                    Settings.Global.WIFI_ON,
                    if (enable) 1 else 0
                )
            }.getOrDefault(false)
        }
        if (!toggled) {
            toast("Wi-Fi could not be toggled directly on this device")
            return
        }
        mainHandler.postDelayed({
            refresh()
            val actual = runCatching { isWifiEnabled(wm) }.getOrNull()
            if (actual != null && actual != enable) {
                toast("This device blocks direct Wi-Fi toggles for non-system apps")
            }
        }, 900L)
    }

    private fun toggleBluetooth() {
        val adapter = (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        val enable = adapter?.let { !it.isEnabled } ?: run {
            Settings.Global.getInt(
                appContext.contentResolver,
                Settings.Global.BLUETOOTH_ON,
                0
            ) == 0
        }

        val toggledByApi = adapter != null && runCatching {
            if (enable) adapter.enable() else adapter.disable()
        }.getOrDefault(false)
        if (toggledByApi) {
            refreshSoon(700L)
            return
        }

        if (!hasWriteSecureSettings()) {
            toastSecureSettingsNeeded("Bluetooth toggle")
            return
        }
        // Android 13+ blocks direct adapter calls for normal apps. On some OEM
        // builds the persisted Bluetooth setting still asks the service to switch.
        val wroteSetting = runCatching {
            Settings.Global.putInt(
                appContext.contentResolver,
                Settings.Global.BLUETOOTH_ON,
                if (enable) 1 else 0
            )
        }.getOrDefault(false)
        if (!wroteSetting) {
            toast("Could not toggle Bluetooth")
            return
        }
        mainHandler.postDelayed({
            refresh()
            val actual = runCatching { adapter?.isEnabled }.getOrNull()
            if (actual != null && actual != enable) {
                toast("Bluetooth could not be toggled directly on this device")
            }
        }, 1000L)
    }

    private fun toggleTorch() {
        val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: run {
            toast("Flashlight is unavailable")
            return
        }
        runCatching {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return
            torchOn = !torchOn
            cameraManager.setTorchMode(cameraId, torchOn)
        }.onFailure {
            torchOn = false
            toast("Flashlight is unavailable")
        }
    }

    private fun toggleDnd() {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (nm == null) {
            toast("Do Not Disturb is unavailable")
            return
        }
        if (!nm.isNotificationPolicyAccessGranted) {
            toast("Do Not Disturb needs DND access. Grant it in Settings → Permissions.")
            return
        }
        val enable = nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
        runCatching {
            nm.setInterruptionFilter(
                if (enable) NotificationManager.INTERRUPTION_FILTER_NONE
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
        }.onFailure {
            toast("Could not toggle Do Not Disturb")
        }
    }

    private fun cycleSoundMode() {
        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audio == null) {
            toast("Sound is unavailable")
            return
        }
        val next = when (audio.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        val changed = runCatching {
            audio.ringerMode = next
            true
        }.getOrDefault(false)
        if (!changed) {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (nm != null && !nm.isNotificationPolicyAccessGranted) {
                toast("Silent / vibrate needs DND access. Grant it in Settings → Permissions.")
            } else {
                toast("Could not change sound mode")
            }
        }
    }

    private fun toggleRotation() {
        if (!Settings.System.canWrite(appContext)) {
            toast("Auto-rotate needs Modify system settings access in Settings → Permissions.")
            return
        }
        val current = runCatching {
            Settings.System.getInt(
                appContext.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                0
            ) == 1
        }.getOrDefault(false)
        val ok = runCatching {
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (!current) 1 else 0
            )
        }.getOrDefault(false)
        if (!ok) toast("Could not toggle auto-rotate")
    }

    private fun toggleAirplaneMode() {
        if (!hasWriteSecureSettings()) {
            toastSecureSettingsNeeded("Airplane mode")
            return
        }
        val cr = appContext.contentResolver
        val enable = runCatching {
            Settings.Global.getInt(cr, Settings.Global.AIRPLANE_MODE_ON, 0) == 0
        }.getOrDefault(true)
        val ok = runCatching {
            Settings.Global.putInt(
                cr,
                Settings.Global.AIRPLANE_MODE_ON,
                if (enable) 1 else 0
            )
        }.getOrDefault(false)
        if (!ok) {
            toast("Could not toggle airplane mode")
            return
        }
        // System components observe Settings.Global.AIRPLANE_MODE_ON. The
        // ACTION_AIRPLANE_MODE_CHANGED broadcast itself is protected, so a
        // normal app cannot send it; this direct write works on builds that
        // observe the setting and is rejected/ignored on locked-down OEMs.
        refreshSoon()
    }

    private fun toggleMobileData() {
        if (!hasWriteSecureSettings()) {
            toastSecureSettingsNeeded("Mobile data toggle")
            return
        }
        val current = readMobileDataEnabled()
        val enable = !current
        val cr = appContext.contentResolver
        val tm = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

        val viaTelephony = runCatching {
            @Suppress("DEPRECATION")
            tm?.setDataEnabled(enable)
            true
        }.getOrDefault(false)
        val viaSetting = runCatching {
            Settings.Global.putInt(cr, "mobile_data", if (enable) 1 else 0)
        }.getOrDefault(false)

        if (!viaTelephony && !viaSetting) {
            toast("Could not toggle mobile data")
            return
        }
        mainHandler.postDelayed({
            refresh()
            val actual = readMobileDataEnabled()
            if (actual != enable) {
                toast("This device blocks direct mobile data toggles for non-system apps")
            }
        }, 1000L)
    }

    private fun toggleBatterySaver() {
        if (!hasWriteSecureSettings()) {
            toastSecureSettingsNeeded("Battery saver toggle")
            return
        }
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val enable = runCatching { pm?.isPowerSaveMode != true }.getOrDefault(true)
        val ok = runCatching {
            Settings.Global.putInt(
                appContext.contentResolver,
                "low_power_mode",
                if (enable) 1 else 0
            )
        }.getOrDefault(false)
        if (!ok) {
            toast("Could not toggle battery saver")
            return
        }
        // BatterySaverStateMachine observes Settings.Global.LOW_POWER_MODE.
        mainHandler.postDelayed({
            refresh()
            val actual = runCatching { pm?.isPowerSaveMode }.getOrNull()
            if (actual != null && actual != enable) {
                toast("Battery saver could not be toggled directly on this device")
            }
        }, 900L)
    }

    private fun toggleLocation() {
        if (!hasWriteSecureSettings()) {
            toastSecureSettingsNeeded("Location toggle")
            return
        }
        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val enabled = runCatching { lm?.isLocationEnabled == true }.getOrDefault(false)
        val ok = runCatching {
            Settings.Secure.putInt(
                appContext.contentResolver,
                Settings.Secure.LOCATION_MODE,
                if (enabled) Settings.Secure.LOCATION_MODE_OFF
                else Settings.Secure.LOCATION_MODE_HIGH_ACCURACY
            )
        }.getOrDefault(false)
        if (!ok) {
            toast("Could not toggle location")
            return
        }
        mainHandler.postDelayed({
            refresh()
            val actual = runCatching { lm?.isLocationEnabled }.getOrNull()
            if (actual != null && actual == enabled) {
                toast("Location could not be toggled directly on this device")
            }
        }, 900L)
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
        if (!Settings.System.canWrite(appContext)) {
            toast("Brightness needs Modify system settings access to persist.")
            return
        }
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

    private fun openSettings(intent: Intent) {
        runCatching {
            appContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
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
