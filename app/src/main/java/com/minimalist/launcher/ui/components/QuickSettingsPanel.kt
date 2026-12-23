package com.minimalist.launcher.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalist.launcher.R

@Composable
fun QuickSettingsPanel(
    onDismiss: () -> Unit,
    onWallpapersClick: () -> Unit,
    onWidgetsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(Color(0xFF1E1E1E), RoundedCornerShape(16.dp))
    ) {
        QuickSettingTile(
            icon = R.drawable.ic_wallpaper,
            label = "Wallpapers",
            onClick = { onWallpapersClick(); onDismiss() }
        )
        Divider(color = Color(0xFF2A2A2A), thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))
        QuickSettingTile(
            icon = R.drawable.ic_widgets,
            label = "Widgets",
            onClick = { onWidgetsClick(); onDismiss() }
        )
        Divider(color = Color(0xFF2A2A2A), thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))
        QuickSettingTile(
            icon = R.drawable.ic_settings,
            label = "Settings",
            onClick = { onSettingsClick(); onDismiss() }
        )
        Divider(color = Color(0xFF2A2A2A), thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))
        QuickSettingTile(
            icon = R.drawable.ic_notification_settings,
            label = "Notification Access",
            onClick = {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                context.startActivity(intent)
                onDismiss()
            }
        )
        Divider(color = Color(0xFF2A2A2A), thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))
        QuickSettingTile(
            icon = R.drawable.ic_app_drawer,
            label = "App Drawer",
            onClick = {
                val intent = Intent(Intent.ACTION_MAIN)
                intent.addCategory(Intent.CATEGORY_HOME)
                context.startActivity(intent)
                onDismiss()
            }
        )
    }
}

@Composable
private fun QuickSettingTile(
    icon: Int,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(Color.Transparent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                fontSize = 16.sp,
                color = Color.White
            )
        }
    }
}