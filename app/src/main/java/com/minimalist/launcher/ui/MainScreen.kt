package com.minimalist.launcher.ui

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.minimalist.launcher.R
import com.minimalist.launcher.data.AppInfo
import com.minimalist.launcher.data.MediaState
import com.minimalist.launcher.data.NotificationPreview
import com.minimalist.launcher.data.SearchResult
import com.minimalist.launcher.data.SearchType
import com.minimalist.launcher.settings.LauncherSettings
import com.minimalist.launcher.ui.components.AppIcon
import com.minimalist.launcher.ui.components.AppListItem
import com.minimalist.launcher.ui.components.HomeTextStyle
import com.minimalist.launcher.ui.components.LetterHeader
import com.minimalist.launcher.ui.components.MusicWidget
import com.minimalist.launcher.ui.components.SearchBar
import com.minimalist.launcher.ui.components.SearchResultsSheet
import com.minimalist.launcher.ui.shade.NotificationShade
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val settings by viewModel.settingsRepository.settings.collectAsState()
    val apps by observeLiveData(viewModel.apps, emptyList())
    val notifications by observeLiveData(viewModel.notifications, emptyMap())
    val mediaState by viewModel.mediaState.collectAsState()
    val mediaArtwork by viewModel.mediaArtwork.collectAsState()

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenHeightPx = with(density) {
        LocalConfiguration.current.screenHeightDp.dp.toPx()
    }.coerceAtLeast(1f)

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshMedia()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        viewModel.refreshMedia()
    }

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var shadeOpen by remember { mutableStateOf(false) }
    val shadeProgress = remember { Animatable(0f) }
    val shadeVisible by remember {
        derivedStateOf { shadeOpen || shadeProgress.value > 0f }
    }

    val shadeSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun animateShadeTo(target: Float) {
        scope.launch { shadeProgress.animateTo(target, shadeSpring) }
    }

    fun openShade() {
        if (shadeOpen) return
        shadeOpen = true
        animateShadeTo(1f)
    }

    fun closeShade() {
        shadeOpen = false
        animateShadeTo(0f)
    }

    fun settleShadeAfterDrag() {
        if (shadeProgress.value < 0.85f) {
            shadeOpen = false
            animateShadeTo(0f)
        } else {
            shadeOpen = true
            animateShadeTo(1f)
        }
    }

    BackHandler(enabled = showSettings || shadeOpen || showSearch) {
        when {
            showSettings -> showSettings = false
            shadeOpen -> closeShade()
            showSearch -> {
                keyboard?.hide()
                showSearch = false
                searchQuery = ""
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = shadeProgress.value
                    val scale = 1f - 0.06f * progress
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - 0.35f * progress
                }
        ) {
            TopBar(
                onShadeClick = { openShade() },
                onSettingsClick = { showSettings = true },
                onShadeDrag = { dragAmount ->
                    if (!shadeOpen) {
                        scope.launch {
                            shadeProgress.snapTo(
                                (shadeProgress.value + dragAmount / screenHeightPx).coerceIn(0f, 1f)
                            )
                        }
                    }
                },
                onShadeRelease = {
                    if (shadeProgress.value > 0.22f) {
                        openShade()
                    } else {
                        animateShadeTo(0f)
                    }
                },
                onShadeCancel = {
                    if (!shadeOpen) animateShadeTo(0f)
                }
            )

            HomeContent(
                apps = apps,
                notifications = notifications,
                settings = settings,
                mediaState = mediaState,
                mediaArtwork = mediaArtwork,
                onAppClick = { app -> launchApp(context, app.packageName, app.componentName) },
                onPlayPause = { viewModel.togglePlayPause() },
                onNext = { viewModel.skipNext() },
                onPrevious = { viewModel.skipPrevious() },
                searchGestureEnabled = settings.showSearchBar,
                onSwipeUpSearch = { showSearch = true }
            )
        }

        AnimatedVisibility(
            visible = showSearch,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(160))
        ) {
            SearchOverlay(
                query = searchQuery,
                results = viewModel.performSearch(searchQuery),
                onQueryChange = {
                    searchQuery = it
                    viewModel.onSearchQueryChange(it)
                },
                onResultClick = { result ->
                    keyboard?.hide()
                    handleSearchResult(context, result)
                    showSearch = false
                    searchQuery = ""
                },
                onDismiss = {
                    keyboard?.hide()
                    showSearch = false
                    searchQuery = ""
                }
            )
        }

        if (shadeVisible) {
            NotificationShade(
                viewModel = viewModel,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val progress = shadeProgress.value
                        translationY = -(1f - progress) * size.height
                        alpha = 0.7f + 0.3f * progress
                    },
                onClose = { closeShade() },
                onShadeDrag = { dragAmount ->
                    if (shadeOpen) {
                        scope.launch {
                            shadeProgress.snapTo(
                                (shadeProgress.value + dragAmount / screenHeightPx).coerceIn(0f, 1f)
                            )
                        }
                    }
                },
                onShadeRelease = { settleShadeAfterDrag() },
                onOpenSettings = {
                    closeShade()
                    showSettings = true
                }
            )
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn(tween(220)) + slideInVertically(
                initialOffsetY = { it / 12 },
                animationSpec = tween(320, easing = FastOutSlowInEasing)
            ),
            exit = fadeOut(tween(160)) + slideOutVertically(
                targetOffsetY = { it / 14 },
                animationSpec = tween(220, easing = FastOutLinearInEasing)
            )
        ) {
            SettingsOverlay(
                viewModel = viewModel,
                apps = apps,
                onDismiss = { showSettings = false }
            )
        }
    }
}

@Composable
fun TopBar(
    onShadeClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onShadeDrag: (Float) -> Unit = {},
    onShadeRelease: () -> Unit = {},
    onShadeCancel: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.displayCutout)
            .height(56.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        onShadeDrag(dragAmount)
                    },
                    onDragEnd = { onShadeRelease() },
                    onDragCancel = { onShadeCancel() }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 3.dp)
                .width(66.dp)
                .height(24.dp)
                .clickable(onClick = onShadeClick),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0x99C8C8C8))
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onShadeClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_qs_bell),
                    contentDescription = "Open notification shade",
                    tint = Color(0xFFF2F2F2),
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(onClick = onSettingsClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = "Settings",
                    tint = Color(0xFFF2F2F2),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeContent(
    apps: List<AppInfo>,
    notifications: Map<String, NotificationPreview>,
    settings: LauncherSettings,
    mediaState: MediaState?,
    mediaArtwork: ImageBitmap?,
    onAppClick: (AppInfo) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    searchGestureEnabled: Boolean,
    onSwipeUpSearch: () -> Unit
) {
    val grouped = remember(apps) { apps.groupBy { it.firstLetter } }
    val letters = remember(grouped) { grouped.keys.sorted() }
    val quickApps = remember(apps, settings.pinnedQuickApps) {
        settings.pinnedQuickApps.mapNotNull { pkg ->
            apps.firstOrNull { it.packageName == pkg }
        }
    }
    val showTopWidgets = settings.showClockWidget || settings.showMusicWidget
    val showQuickButtonsRow = settings.showQuickButtons && quickApps.isNotEmpty()
    val appsEmpty = apps.isEmpty()

    val letterToIndex = remember(grouped, letters, showTopWidgets, showQuickButtonsRow, appsEmpty) {
        val map = linkedMapOf<Char, Int>()
        var index = 0
        if (showTopWidgets) index++
        if (showQuickButtonsRow) index++
        if (appsEmpty) index++
        letters.forEach { letter ->
            map[letter] = index
            index += 1 + grouped[letter].orEmpty().size
        }
        map
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val activeLetter by remember(letterToIndex, letters) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            letterToIndex.entries.lastOrNull { it.value <= first }?.key
                ?: letters.firstOrNull()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Swipe up anywhere on the home content (except the alphabet bar overlay)
        // to open search.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (searchGestureEnabled) {
                        Modifier.swipeUpToSearch(onSwipeUpSearch)
                    } else {
                        Modifier
                    }
                )
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 6.dp, end = 30.dp, top = 0.dp, bottom = 36.dp)
            ) {
                if (showTopWidgets) {
                    item(key = "top_widgets") {
                        TopWidgetsRow(
                            settings = settings,
                            mediaState = mediaState,
                            mediaArtwork = mediaArtwork,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            onPrevious = onPrevious
                        )
                    }
                }
                if (showQuickButtonsRow) {
                    item(key = "quick_buttons") {
                        QuickAppsRow(
                            apps = quickApps,
                            onAppClick = onAppClick
                        )
                    }
                }
                if (appsEmpty) {
                    item(key = "apps_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Loading apps…",
                                color = Color(0xFFB8B8B8),
                                fontSize = 13.sp,
                                style = HomeTextStyle
                            )
                        }
                    }
                }
                letters.forEach { letter ->
                    val letterApps = grouped[letter].orEmpty()
                    item(key = "header_$letter") {
                        LetterHeader(
                            letter = letter,
                            modifier = Modifier.animateItemPlacement(
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        )
                    }
                    items(
                        items = letterApps,
                        key = { app -> "${app.packageName}#${app.componentName ?: app.label}" }
                    ) { app ->
                        AppListItem(
                            app = app,
                            notification = if (settings.showNotificationPreviews) notifications[app.packageName] else null,
                            compact = settings.compactAppList,
                            onClick = { onAppClick(app) },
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

        AlphabetBar(
            letters = letters,
            activeLetter = activeLetter,
            onLetterSelected = { letter ->
                letterToIndex[letter]?.let { target ->
                    scope.launch { listState.animateScrollToItem(target) }
                }
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
        )
    }
}

private fun Modifier.swipeUpToSearch(onSwipeUp: () -> Unit): Modifier =
    this.pointerInput(Unit) {
        val threshold = 46.dp.toPx()
        val alphabetBarWidth = 32.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // The alphabet bar on the right edge handles its own drag gestures.
            if (down.position.x >= size.width - alphabetBarWidth) {
                return@awaitEachGesture
            }
            val startX = down.position.x
            val startY = down.position.y
            var triggered = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val dx = change.position.x - startX
                val dy = change.position.y - startY
                if (!triggered && -dy > threshold && abs(dy) > abs(dx) * 1.2f) {
                    triggered = true
                    onSwipeUp()
                }
                if (triggered) {
                    event.changes.forEach { it.consume() }
                }
            }
        }
    }

@Composable
private fun AlphabetBar(
    letters: List<Char>,
    activeLetter: Char?,
    onLetterSelected: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    if (letters.isEmpty()) return
    val currentOnSelect by rememberUpdatedState(onLetterSelected)
    val letterHeight = 15.dp

    Box(
        modifier = modifier
            .width(30.dp)
            .pointerInput(letters) {
                val letterHeightPx = 15.dp.toPx()
                val totalHeight = letterHeightPx * letters.size
                val top = ((size.height - totalHeight) / 2f).coerceAtLeast(0f)

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    var lastPicked = -1
                    fun pick(y: Float) {
                        val rel = (y - top) / letterHeightPx
                        val idx = rel.toInt().coerceIn(0, letters.lastIndex)
                        if (idx != lastPicked) {
                            lastPicked = idx
                            currentOnSelect(letters[idx])
                        }
                    }
                    pick(down.position.y)
                    drag(down.id) { change ->
                        change.consume()
                        pick(change.position.y)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            letters.forEach { letter ->
                val isActive = letter == activeLetter
                val letterColor by animateColorAsState(
                    targetValue = if (isActive) Color.White else Color(0xFFB4B4B4),
                    animationSpec = tween(160),
                    label = "alphabetColor"
                )
                val letterScale by animateFloatAsState(
                    targetValue = if (isActive) 1.2f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "alphabetScale"
                )
                Box(
                    modifier = Modifier
                        .width(30.dp)
                        .height(letterHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter.toString(),
                        color = letterColor,
                        fontSize = 10.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        style = HomeTextStyle,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            scaleX = letterScale
                            scaleY = letterScale
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopWidgetsRow(
    settings: LauncherSettings,
    mediaState: MediaState?,
    mediaArtwork: ImageBitmap?,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (settings.showClockWidget) {
            ClockWidget(
                modifier = Modifier.weight(if (settings.showMusicWidget) 0.42f else 1f)
            )
        }
        if (settings.showMusicWidget) {
            MusicWidget(
                state = mediaState,
                artwork = mediaArtwork,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                modifier = Modifier.weight(if (settings.showClockWidget) 0.58f else 1f)
            )
        }
    }
}

@Composable
private fun ClockWidget(modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            val delayMs = 30_000L - (now % 30_000L)
            delay(if (delayMs <= 0L) 1000L else delayMs)
        }
    }

    val timeText = remember(now / 30_000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
    }
    val dateText = remember(now / 3_600_000L) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(now))
    }

    Column(
        modifier = modifier.padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(
            text = timeText,
            color = Color(0xFFF4F4F4),
            fontSize = 42.sp,
            fontWeight = FontWeight.Light,
            lineHeight = 44.sp,
            maxLines = 1,
            softWrap = false,
            style = HomeTextStyle
        )
        Text(
            text = dateText,
            color = Color(0xFFCFCFCF),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = HomeTextStyle
        )
    }
}

@Composable
private fun QuickAppsRow(
    apps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        apps.forEach { app ->
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (pressed) 0.94f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "quickAppPress"
            )
            Column(
                modifier = Modifier
                    .width(64.dp)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = { onAppClick(app) }
                    )
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppIcon(
                    packageName = app.packageName,
                    contentDescription = app.label,
                    size = 46.dp,
                    cornerRadius = 13.dp
                )
                Text(
                    text = app.label,
                    color = Color(0xFFF0F0F0),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = HomeTextStyle
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SearchOverlay(
    query: String,
    results: List<SearchResult>,
    onQueryChange: (String) -> Unit,
    onResultClick: (SearchResult) -> Unit,
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var entered by remember { mutableStateOf(false) }
    val enterProgress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "searchEnter"
    )
    val density = LocalDensity.current
    val enterOffset = with(density) { 26.dp.toPx() }

    LaunchedEffect(Unit) {
        entered = true
        delay(190)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { keyboard?.hide() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE000000))
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = enterProgress
                    translationY = (1f - enterProgress) * enterOffset
                }
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            SearchBar(
                query = query,
                onQueryChange = onQueryChange,
                focusRequester = focusRequester,
                onClose = {
                    keyboard?.hide()
                    onDismiss()
                }
            )
            HorizontalDivider(
                color = Color(0xFF2A2A2A),
                thickness = 1.dp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            val bodyState = when {
                query.isBlank() -> SearchBodyState("", emptyList())
                results.isEmpty() -> SearchBodyState(query, emptyList())
                else -> SearchBodyState(query, results)
            }
            Crossfade(
                targetState = bodyState,
                animationSpec = tween(180),
                label = "searchBody"
            ) { state ->
                if (state.query.isBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 72.dp, start = 24.dp, end = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Search apps, contacts or the web",
                            color = Color(0xFFBDBDBD),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Swipe up anywhere on the home screen anytime",
                            color = Color(0xFF7E7E7E),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (state.results.isEmpty()) {
                    Text(
                        text = "No results for \"${state.query}\"",
                        color = Color(0xFF9E9E9E),
                        fontSize = 13.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 72.dp, start = 24.dp, end = 24.dp),
                        textAlign = TextAlign.Center
                    )
                } else {
                    SearchResultsSheet(
                        results = state.results,
                        onResultClick = onResultClick,
                        onDismiss = onDismiss,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

private fun launchApp(context: Context, packageName: String, componentName: String?) {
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
        } ?: return
    }

    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        // Ignore launch failures (app removed, etc.)
    }
}

private data class SearchBodyState(
    val query: String,
    val results: List<SearchResult>
)

private fun handleSearchResult(context: Context, result: SearchResult) {
    when (result.type) {
        SearchType.APP -> {
            result.data?.let { launchApp(context, it, null) }
        }
        SearchType.CONTACT -> {
            result.data?.let { phone ->
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                runCatching { context.startActivity(intent) }
            }
        }
        SearchType.WEB -> {
            result.data?.let { query ->
                val intent = Intent(Intent.ACTION_WEB_SEARCH)
                    .putExtra(SearchManager.QUERY, query)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            }
        }
        SearchType.SHORTCUT -> { /* Future support */ }
    }
}
