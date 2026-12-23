package com.minimalist.launcher.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.minimalist.launcher.R
import com.minimalist.launcher.data.AppInfo
import com.minimalist.launcher.settings.LauncherSettingsRepository
import com.minimalist.launcher.ui.components.AppIcon

private val AccentPalette = listOf(
    0xFFEAEAEAL to "Soft white",
    0xFFCFCFCFL to "Silver",
    0xFFA8A8A8L to "Gray",
    0xFF808080L to "Slate",
    0xFF565656L to "Charcoal",
    0xFF333333L to "Graphite"
)

@Composable
fun SettingsOverlay(
    viewModel: MainViewModel,
    apps: List<AppInfo>,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val settingsRepo = viewModel.settingsRepository
    val settings by settingsRepo.settings.collectAsState()
    val quickAppChoices = remember(apps) { apps.distinctBy { it.packageName } }
    val writeSecureGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.WRITE_SECURE_SETTINGS
    ) == PackageManager.PERMISSION_GRANTED
    val adbGrantCommand =
        "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = "Close settings",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Settings",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "appearance_header") { SettingsSection("Appearance") }
            item(key = "dark_theme") {
                SettingsSwitchRow(
                    title = "Dark theme",
                    subtitle = "Minimal dark interface",
                    checked = settings.darkTheme,
                    onCheckedChange = settingsRepo::setDarkTheme
                )
            }
            item(key = "accent") {
                AccentPicker(
                    selected = settings.accentColor,
                    onSelect = settingsRepo::setAccentColor
                )
            }

            item(key = "home_header") { SettingsSection("Home screen") }
            item(key = "clock_widget") {
                SettingsSwitchRow(
                    title = "Clock & date widget",
                    subtitle = "Show a minimal clock at the top of the app list",
                    checked = settings.showClockWidget,
                    onCheckedChange = settingsRepo::setShowClockWidget
                )
            }
            item(key = "music_widget") {
                SettingsSwitchRow(
                    title = "Music widget",
                    subtitle = "Show now-playing controls with monochrome artwork on the home screen",
                    checked = settings.showMusicWidget,
                    onCheckedChange = settingsRepo::setShowMusicWidget
                )
            }
            item(key = "quick_buttons") {
                SettingsSwitchRow(
                    title = "Quick app buttons",
                    subtitle = "Show pinned app shortcuts on the home screen",
                    checked = settings.showQuickButtons,
                    onCheckedChange = settingsRepo::setShowQuickButtons
                )
            }
            item(key = "search_bar") {
                SettingsSwitchRow(
                    title = "Swipe up to search",
                    subtitle = "Open search by swiping up anywhere on the home screen except the alphabet bar",
                    checked = settings.showSearchBar,
                    onCheckedChange = settingsRepo::setShowSearchBar
                )
            }
            item(key = "notification_previews") {
                SettingsSwitchRow(
                    title = "Notification previews",
                    subtitle = "Show inline notification text under apps",
                    checked = settings.showNotificationPreviews,
                    onCheckedChange = settingsRepo::setShowNotificationPreviews
                )
            }
            item(key = "compact_list") {
                SettingsSwitchRow(
                    title = "Compact app list",
                    subtitle = "Tighter rows so more apps fit on screen",
                    checked = settings.compactAppList,
                    onCheckedChange = settingsRepo::setCompactAppList
                )
            }

            item(key = "quickapps_header") {
                SettingsSection(
                    "Quick buttons (${settings.pinnedQuickApps.size}/${LauncherSettingsRepository.MAX_QUICK_APPS})"
                )
            }
            item(key = "quickapps_hint") {
                Text(
                    text = "Pick up to ${LauncherSettingsRepository.MAX_QUICK_APPS} apps to show as one-tap buttons on your home screen.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            items(
                items = quickAppChoices,
                key = { it.packageName }
            ) { app ->
                val selected = app.packageName in settings.pinnedQuickApps
                val limitReached = !selected &&
                    settings.pinnedQuickApps.size >= LauncherSettingsRepository.MAX_QUICK_APPS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable(enabled = !limitReached) {
                            settingsRepo.toggleQuickApp(app.packageName)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIcon(
                        packageName = app.packageName,
                        contentDescription = app.label,
                        size = 36.dp,
                        cornerRadius = 10.dp
                    )
                    Text(
                        text = app.label,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = selected,
                        onCheckedChange = { settingsRepo.toggleQuickApp(app.packageName) },
                        enabled = !limitReached
                    )
                }
            }

            item(key = "shade_header") { SettingsSection("Notification shade & quick tiles") }
            item(key = "shade_hint") {
                Text(
                    text = "The system status bar is hidden inside the launcher. Pull down from the custom top handle (or anywhere on the top bar) or tap the bell to open the custom notification shade. Use the edit icon inside the shade to pin and reorder quick tiles. Tiles toggle directly where Android allows and show a hint instead of opening Settings when blocked. Samsung's system-wide One UI shade can only be replaced by a privileged/system app; an extreme top-edge swipe may still reveal system bars on some devices.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }

            item(key = "setup_header") { SettingsSection("Permissions") }
            item(key = "notif_access") {
                SettingsActionRow(
                    title = "Notification access",
                    subtitle = "Required to show notifications in the shade",
                    buttonLabel = "Open",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
            }
            item(key = "dnd_access") {
                SettingsActionRow(
                    title = "Do Not Disturb access",
                    subtitle = "Required to toggle Do Not Disturb and silent sound directly",
                    buttonLabel = "Open",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
            }
            item(key = "write_settings") {
                SettingsActionRow(
                    title = "Modify system settings",
                    subtitle = "Required to save brightness and auto-rotate toggles",
                    buttonLabel = "Open",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                    Uri.parse("package:${context.packageName}")
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
            }
            item(key = "secure_settings") {
                SettingsActionRow(
                    title = if (writeSecureGranted) {
                        "Direct system toggles (granted)"
                    } else {
                        "Direct system toggles"
                    },
                    subtitle = if (writeSecureGranted) {
                        "WRITE_SECURE_SETTINGS is granted. Airplane mode, mobile data, battery saver and location toggle directly; Wi-Fi and Bluetooth still depend on the device's restrictions."
                    } else {
                        "Grant WRITE_SECURE_SETTINGS once via ADB for airplane mode, mobile data, battery saver and location (restart the app after granting):\n$adbGrantCommand"
                    },
                    buttonLabel = "Copy",
                    onClick = {
                        runCatching {
                            val clipboard =
                                context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText("ADB grant command", adbGrantCommand)
                            )
                            Toast.makeText(context, "ADB command copied", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            item(key = "run_setup") {
                SettingsActionRow(
                    title = "Run setup again",
                    subtitle = "Revisit default launcher and permissions",
                    buttonLabel = "Start",
                    onClick = { settingsRepo.resetOnboarding() }
                )
            }

            item(key = "about_header") { SettingsSection("About") }
            item(key = "about") {
                Text(
                    text = "Minimalist Launcher 1.0.0\nMonochrome black, white & gray. 100% free, no paid tier or locked features.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AccentPicker(
    selected: Long,
    onSelect: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Accent color",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AccentPalette.forEach { (colorValue, _) ->
                val isSelected = selected == colorValue
                val borderWidth by animateDpAsState(
                    targetValue = if (isSelected) 2.dp else 0.dp,
                    animationSpec = tween(180),
                    label = "accentBorder"
                )
                val selectionScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.12f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "accentScale"
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .graphicsLayer {
                            scaleX = selectionScale
                            scaleY = selectionScale
                        }
                        .clip(CircleShape)
                        .background(Color(colorValue))
                        .border(
                            width = borderWidth,
                            color = MaterialTheme.colorScheme.onSurface,
                            shape = CircleShape
                        )
                        .clickable { onSelect(colorValue) }
                )
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
        TextButton(onClick = onClick) {
            Text(
                text = buttonLabel,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
