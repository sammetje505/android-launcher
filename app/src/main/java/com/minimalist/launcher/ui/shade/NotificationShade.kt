package com.minimalist.launcher.ui.shade

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.minimalist.launcher.R
import com.minimalist.launcher.data.NotificationPreview
import com.minimalist.launcher.system.QuickSettingsController
import com.minimalist.launcher.system.QuickSettingsState
import com.minimalist.launcher.system.QuickTileId
import com.minimalist.launcher.system.isNotificationAccessGranted
import com.minimalist.launcher.ui.MainViewModel
import com.minimalist.launcher.ui.components.AppIcon
import com.minimalist.launcher.ui.observeLiveData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotificationShade(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onShadeDrag: (Float) -> Unit = {},
    onShadeRelease: () -> Unit = {}
) {
    val context = LocalContext.current
    val controller = viewModel.quickSettings
    val systemState by controller.state.collectAsState()
    val pinnedTiles by controller.pinnedTiles.collectAsState()
    val notificationMap by observeLiveData(viewModel.notifications, emptyMap())
    val notifications = remember(notificationMap) {
        notificationMap.values.sortedByDescending { it.timestamp }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var listenerEnabled by remember { mutableStateOf(isNotificationAccessGranted(context)) }
    var editMode by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerEnabled = isNotificationAccessGranted(context)
                controller.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        controller.refresh()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D))
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        ShadeHeader(
            editMode = editMode,
            onToggleEdit = { editMode = !editMode },
            onOpenSettings = onOpenSettings,
            onDrag = onShadeDrag,
            onRelease = onShadeRelease
        )

        AnimatedContent(
            targetState = editMode,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically(
                    animationSpec = tween(280, easing = FastOutSlowInEasing)
                ) { it / 18 }) togetherWith
                    (fadeOut(tween(140)) + slideOutVertically(
                        animationSpec = tween(200, easing = FastOutSlowInEasing)
                    ) { -it / 24 })
            },
            label = "shadeMode"
        ) { editing ->
            if (editing) {
                TileEditor(
                    controller = controller,
                    pinned = pinnedTiles,
                    state = systemState
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    item(key = "brightness") {
                        BrightnessSlider(
                            controller = controller,
                            systemBrightness = systemState.brightness
                        )
                    }
                    item(key = "tiles") {
                        QuickTilesGrid(
                            controller = controller,
                            pinned = pinnedTiles,
                            state = systemState
                        )
                    }
                    if (!listenerEnabled) {
                        item(key = "listener_prompt") {
                            NotificationAccessCard(
                                onEnable = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            )
                        }
                    }
                    item(key = "notif_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Notifications",
                                color = Color(0xFFEDEDED),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            if (notifications.isNotEmpty()) {
                                TextButton(onClick = { viewModel.clearAllNotifications() }) {
                                    Text(
                                        text = "Clear all",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                    if (notifications.isEmpty()) {
                        item(key = "notif_empty") {
                            EmptyNotifications()
                        }
                    } else {
                        items(
                            items = notifications,
                            key = { it.packageName }
                        ) { preview ->
                            NotificationCard(
                                preview = preview,
                                onClick = {
                                    viewModel.launchApp(preview.packageName, null)
                                    onClose()
                                },
                                onDismiss = { viewModel.dismissNotification(preview) },
                                modifier = Modifier.animateItemPlacement(
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShadeHeader(
    editMode: Boolean,
    onToggleEdit: () -> Unit,
    onOpenSettings: () -> Unit,
    onDrag: (Float) -> Unit,
    onRelease: () -> Unit
) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            val wait = 30_000L - (now % 30_000L)
            kotlinx.coroutines.delay(if (wait <= 0L) 1000L else wait)
        }
    }
    val timeText = remember(now / 30_000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
    }
    val dateText = remember(now / 3_600_000L) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(now))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount)
                    },
                    onDragEnd = { onRelease() },
                    onDragCancel = { onRelease() }
                )
            }
            .padding(top = 10.dp, bottom = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF3A3A3A))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Crossfade(
                targetState = editMode,
                animationSpec = tween(200),
                label = "shadeHeader",
                modifier = Modifier.weight(1f)
            ) { editing ->
                if (editing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quick settings",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onToggleEdit) {
                            Text(
                                text = "Done",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = timeText,
                                color = Color.White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 30.sp
                            )
                            Text(
                                text = dateText,
                                color = Color(0xFF9E9E9E),
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = onToggleEdit) {
                            Icon(
                                painter = painterResource(R.drawable.ic_qs_edit),
                                contentDescription = "Edit quick settings",
                                tint = Color(0xFFC8C8C8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings),
                                contentDescription = "Launcher settings",
                                tint = Color(0xFFC8C8C8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrightnessSlider(
    controller: QuickSettingsController,
    systemBrightness: Int
) {
    val context = LocalContext.current
    var value by remember { mutableStateOf(systemBrightness / 255f) }
    var dragging by remember { mutableStateOf(false) }

    LaunchedEffect(systemBrightness) {
        if (!dragging) value = systemBrightness / 255f
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF141414))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_qs_brightness),
            contentDescription = "Brightness",
            tint = Color(0xFFB0B0B0),
            modifier = Modifier.size(18.dp)
        )
        Slider(
            value = value,
            onValueChange = {
                dragging = true
                value = it
                controller.applyWindowBrightness(context, it)
            },
            onValueChangeFinished = {
                dragging = false
                controller.persistBrightness((value * 255).toInt())
            },
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color(0xFF2A2A2A)
            )
        )
        Text(
            text = "${(value * 100).toInt()}%",
            color = Color(0xFFB0B0B0),
            fontSize = 11.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun QuickTilesGrid(
    controller: QuickSettingsController,
    pinned: List<QuickTileId>,
    state: QuickSettingsState
) {
    Crossfade(
        targetState = pinned,
        animationSpec = tween(220),
        label = "quickTiles"
    ) { tiles ->
        if (tiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF141414))
                    .clickable { }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No quick tiles pinned — tap the edit icon to add some",
                    color = Color(0xFF9E9E9E),
                    fontSize = 12.sp
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                tiles.chunked(4).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            QuickTile(
                                tile = tile,
                                active = state.isActive(tile),
                                onClick = { controller.onTileClick(tile) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(4 - rowTiles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    tile: QuickTileId,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "quickTilePress"
    )
    val background by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primary else Color(0xFF1C1C1C),
        animationSpec = tween(220),
        label = "quickTileBackground"
    )
    val iconTint by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.onPrimary else Color(0xFFD0D0D0),
        animationSpec = tween(220),
        label = "quickTileIcon"
    )
    val labelColor by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.onPrimary else Color(0xFFB0B0B0),
        animationSpec = tween(220),
        label = "quickTileLabel"
    )
    Column(
        modifier = modifier
            .height(72.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(
            painter = painterResource(tile.iconRes),
            contentDescription = tile.label,
            tint = iconTint,
            modifier = Modifier.size(23.dp)
        )
        Text(
            text = tile.label,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TileEditor(
    controller: QuickSettingsController,
    pinned: List<QuickTileId>,
    state: QuickSettingsState
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "hint") {
            Text(
                text = "Pin the tiles you use and reorder them. Changes are saved automatically.",
                color = Color(0xFF9E9E9E),
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        items(
            items = QuickTileId.values().toList(),
            key = { it.name }
        ) { tile ->
            val index = pinned.indexOf(tile)
            val isPinned = index >= 0
            val canMoveUp = isPinned && index > 0
            val canMoveDown = isPinned && index < pinned.lastIndex
            val active = state.isActive(tile)
            val tileBackground by animateColorAsState(
                targetValue = if (active) MaterialTheme.colorScheme.primary else Color(0xFF262626),
                animationSpec = tween(220),
                label = "editorTileBackground"
            )
            val tileTint by animateColorAsState(
                targetValue = if (active) MaterialTheme.colorScheme.onPrimary else Color.White,
                animationSpec = tween(220),
                label = "editorTileTint"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF141414))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tileBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(tile.iconRes),
                        contentDescription = null,
                        tint = tileTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tile.label,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    AnimatedVisibility(
                        visible = isPinned,
                        enter = fadeIn(tween(160)) + expandVertically(tween(180)),
                        exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
                    ) {
                        Text(
                            text = "Position ${index + 1}",
                            color = Color(0xFF9E9E9E),
                            fontSize = 11.sp
                        )
                    }
                }
                AnimatedVisibility(
                    visible = isPinned,
                    enter = fadeIn(tween(160)) + expandHorizontally(tween(200)),
                    exit = fadeOut(tween(120)) + shrinkHorizontally(tween(160))
                ) {
                    Row {
                        IconButton(
                            onClick = { controller.movePinned(tile, -1) },
                            enabled = canMoveUp,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_qs_arrow_up),
                                contentDescription = "Move up",
                                tint = if (canMoveUp) Color(0xFFC8C8C8) else Color(0xFF3A3A3A),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { controller.movePinned(tile, 1) },
                            enabled = canMoveDown,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_qs_arrow_down),
                                contentDescription = "Move down",
                                tint = if (canMoveDown) Color(0xFFC8C8C8) else Color(0xFF3A3A3A),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Switch(
                    checked = isPinned,
                    onCheckedChange = { controller.setPinned(tile, it) }
                )
            }
        }
    }
}

@Composable
private fun NotificationAccessCard(onEnable: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF141414))
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Notification access is off",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Grant access to see notifications here",
                color = Color(0xFF9E9E9E),
                fontSize = 11.sp
            )
        }
        TextButton(onClick = onEnable) {
            Text(
                text = "Enable",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun EmptyNotifications() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_qs_bell),
            contentDescription = null,
            tint = Color(0xFF3A3A3A),
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = "All clear",
            color = Color(0xFFC8C8C8),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "No notifications right now",
            color = Color(0xFF7A7A7A),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun NotificationCard(
    preview: NotificationPreview,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appName = remember(preview.packageName, preview.appName) {
        preview.appName.ifBlank {
            runCatching {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(preview.packageName, 0)).toString()
            }.getOrDefault(preview.packageName)
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "notificationPress"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF141414))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppIcon(
            packageName = preview.packageName,
            contentDescription = appName,
            size = 36.dp,
            cornerRadius = 10.dp
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = appName,
                    color = Color(0xFF9E9E9E),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatNotificationTime(preview.timestamp),
                    color = Color(0xFF7A7A7A),
                    fontSize = 11.sp
                )
            }
            if (preview.title.isNotBlank()) {
                Text(
                    text = preview.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (preview.text.isNotBlank()) {
                Text(
                    text = preview.text,
                    color = Color(0xFFC8C8C8),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!preview.isOngoing) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = "Dismiss notification",
                    tint = Color(0xFF7A7A7A),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

private fun formatNotificationTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    return when {
        diff < 60_000L -> "now"
        diff < 3_600_000L -> "${diff / 60_000L}m"
        diff < 86_400_000L -> "${diff / 3_600_000L}h"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}
