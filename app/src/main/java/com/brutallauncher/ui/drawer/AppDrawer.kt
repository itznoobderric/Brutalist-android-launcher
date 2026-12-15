package com.brutallauncher.ui.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.brutallauncher.data.AppInfo
import com.brutallauncher.ui.components.BrutalButton
import com.brutallauncher.ui.components.BrutalPressBox
import com.brutallauncher.ui.components.BrutalSurface
import com.brutallauncher.ui.components.dotGrid
import com.brutallauncher.ui.theme.BrutalTokens
import com.brutallauncher.util.SystemIntents
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerOverlay(
    isOpen: Boolean,
    openSession: Int,
    apps: List<AppInfo>,
    hiddenCount: Int,
    showHiddenOnly: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onHideApp: (String) -> Unit,
    onUnhideApp: (String) -> Unit,
    onToggleShowHidden: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawerProgress = remember { Animatable(0f) }
    var containerHeightPx by remember { mutableIntStateOf(1) }

    LaunchedEffect(isOpen) {
        if (isOpen) {
            drawerProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = BrutalTokens.DrawerOpenDurationMs,
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            drawerProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = BrutalTokens.DrawerCloseDurationMs,
                    easing = FastOutLinearInEasing
                )
            )
        }
    }

    if (!isOpen && drawerProgress.value <= 0.001f) {
        return
    }

    BackHandler(enabled = isOpen) {
        onClose()
    }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var menuTargetApp by remember(openSession) { mutableStateOf<AppInfo?>(null) }

    var allowInitialStagger by remember(openSession) { mutableStateOf(true) }
    LaunchedEffect(openSession) {
        listState.scrollToItem(0)
        delay((BrutalTokens.MaxAnimatedListRows * BrutalTokens.ListRowStaggerMs + 320).toLong())
        allowInitialStagger = false
    }
    LaunchedEffect(searchQuery, listState.isScrollInProgress) {
        if (searchQuery.isNotEmpty() || listState.isScrollInProgress) {
            allowInitialStagger = false
        }
    }

    val groupedData by remember(apps) {
        derivedStateOf {
            val grouped = LinkedHashMap<Char, MutableList<AppInfo>>()
            for (app in apps) {
                grouped.getOrPut(app.sectionLetter) { ArrayList() }.add(app)
            }
            val letterToIndex = HashMap<Char, Int>(grouped.size)
            val appGlobalIndex = HashMap<String, Int>(apps.size)
            var lazyIndex = 0
            var rowCounter = 0
            for ((letter, sectionApps) in grouped) {
                letterToIndex[letter] = lazyIndex
                lazyIndex += 1
                for (app in sectionApps) {
                    appGlobalIndex[app.packageName] = rowCounter
                    rowCounter += 1
                    lazyIndex += 1
                }
            }
            Triple(grouped, letterToIndex, appGlobalIndex)
        }
    }
    val sections = groupedData.first
    val letterToLazyIndex = groupedData.second
    val appGlobalIndex = groupedData.third
    val availableLetters = remember(sections) { sections.keys }

    val closeOnOverscrollConnection = remember(listState, onClose) {
        object : NestedScrollConnection {
            var downwardOverscroll = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) {
                    downwardOverscroll = 0f
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val atTop = listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
                if (atTop && available.y > 0f && source == NestedScrollSource.UserInput) {
                    downwardOverscroll += available.y
                    if (downwardOverscroll > 96f) {
                        downwardOverscroll = 0f
                        focusManager.clearFocus()
                        onClose()
                    }
                } else {
                    downwardOverscroll = 0f
                }
                return Offset.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerHeightPx = it.height.coerceAtLeast(1) }
    ) {
        // Shutter wipe: black edge, then pink, then the real drawer content.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = drawerProgress.value
                    val wipeProgress = (p * 1.9f).coerceIn(0f, 1f)
                    translationY = (1f - wipeProgress) * containerHeightPx
                    alpha = if (p > 0.001f && p < 0.999f) 1f else 0f
                }
                .background(BrutalTokens.BorderAndTextColor)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = drawerProgress.value
                    val wipeProgress = (p * 1.55f).coerceIn(0f, 1f)
                    translationY = (1f - wipeProgress) * containerHeightPx
                    alpha = if (p > 0.001f && p < 0.999f) 1f else 0f
                }
                .background(BrutalTokens.AccentPink)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = drawerProgress.value
                    val contentProgress = ((p - 0.16f) / 0.84f).coerceIn(0f, 1f)
                    translationY = (1f - contentProgress) * containerHeightPx
                }
                .background(BrutalTokens.BackgroundColor)
                .dotGrid()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(onClose) {
                            var dragTotal = 0f
                            var closed = false
                            detectVerticalDragGestures(
                                onDragStart = {
                                    dragTotal = 0f
                                    closed = false
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    dragTotal += dragAmount
                                    if (!closed && dragTotal > 72f) {
                                        closed = true
                                        focusManager.clearFocus()
                                        onClose()
                                    }
                                }
                            )
                        }
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .graphicsLayer { rotationZ = -2f }
                                    .background(
                                        if (showHiddenOnly) BrutalTokens.AccentPink
                                        else BrutalTokens.AccentYellow
                                    )
                                    .border(
                                        BrutalTokens.BorderWidth,
                                        BrutalTokens.BorderAndTextColor
                                    )
                                    .padding(horizontal = 12.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (showHiddenOnly) "HIDDEN" else "APPS",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = BrutalTokens.BorderAndTextColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${apps.size} ${if (apps.size == 1) "ENTRY" else "ENTRIES"} / HOLD FOR OPTIONS",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrutalTokens.BorderAndTextColor
                            )
                        }
                        if (hiddenCount > 0) {
                            BrutalButton(
                                text = if (showHiddenOnly) "BACK" else "HIDDEN $hiddenCount",
                                fillColor = BrutalTokens.AccentBlue,
                                onClick = onToggleShowHidden,
                                modifier = Modifier
                                    .width(112.dp)
                                    .height(42.dp),
                                minHeight = 42.dp,
                                textStyle = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    BrutalSearchField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onSubmit = {
                            if (apps.size == 1) {
                                focusManager.clearFocus()
                                SystemIntents.launchApp(context, apps.first())
                                onClose()
                            } else {
                                focusManager.clearFocus()
                            }
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (apps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BrutalSurface(fillColor = BrutalTokens.AccentYellow) {
                                Text(
                                    text = "NOTHING FOUND",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrutalTokens.BorderAndTextColor,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(closeOnOverscrollConnection),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 48.dp,
                                top = 4.dp,
                                bottom = 28.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            sections.forEach { (letter, sectionApps) ->
                                stickyHeader(key = "header_$letter") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(BrutalTokens.BackgroundColor)
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(BrutalTokens.accentForLetter(letter))
                                                .border(
                                                    BrutalTokens.BorderWidth,
                                                    BrutalTokens.BorderAndTextColor
                                                )
                                                .padding(horizontal = 14.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = letter.toString(),
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = BrutalTokens.BorderAndTextColor
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(4.dp)
                                                .background(BrutalTokens.BorderAndTextColor)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = sectionApps.size.toString().padStart(2, '0'),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BrutalTokens.BorderAndTextColor
                                        )
                                    }
                                }

                                itemsIndexed(
                                    items = sectionApps,
                                    key = { _, app -> app.packageName }
                                ) { _, app ->
                                    val globalIdx = appGlobalIndex[app.packageName] ?: 0

                                    DrawerAppRow(
                                        app = app,
                                        accent = BrutalTokens.accentForLetter(letter),
                                        globalIndex = globalIdx,
                                        openSession = openSession,
                                        shouldAnimateEntry = allowInitialStagger &&
                                            globalIdx < BrutalTokens.MaxAnimatedListRows,
                                        onClick = {
                                            focusManager.clearFocus()
                                            SystemIntents.launchApp(context, app)
                                            onClose()
                                        },
                                        onLongClick = {
                                            focusManager.clearFocus()
                                            menuTargetApp = app
                                        },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }

                        if (searchQuery.isBlank() && !showHiddenOnly) {
                            AlphabetIndexBar(
                                availableLetters = availableLetters,
                                onLetterSelected = { letter ->
                                    val targetIndex = letterToLazyIndex[letter] ?: return@AlphabetIndexBar
                                    coroutineScope.launch {
                                        listState.scrollToItem(targetIndex)
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 8.dp, top = 4.dp, bottom = 12.dp)
                            )
                        }
                    }
                }
            }

            val selectedApp = menuTargetApp
            if (selectedApp != null) {
                AppActionMenuOverlay(
                    app = selectedApp,
                    isHiddenView = showHiddenOnly,
                    onDismiss = { menuTargetApp = null },
                    onAppInfo = {
                        menuTargetApp = null
                        SystemIntents.openAppInfo(context, selectedApp.packageName)
                    },
                    onUninstall = {
                        menuTargetApp = null
                        SystemIntents.requestUninstall(context, selectedApp.packageName)
                    },
                    onToggleHide = {
                        menuTargetApp = null
                        if (showHiddenOnly) {
                            onUnhideApp(selectedApp.packageName)
                        } else {
                            onHideApp(selectedApp.packageName)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DrawerAppRow(
    app: AppInfo,
    accent: Color,
    globalIndex: Int,
    openSession: Int,
    shouldAnimateEntry: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slideOffsetPx = with(LocalDensity.current) { 24.dp.toPx() }
    val entryProgress = remember(openSession, app.packageName) {
        Animatable(if (shouldAnimateEntry) 0f else 1f)
    }

    LaunchedEffect(openSession, shouldAnimateEntry) {
        if (shouldAnimateEntry && entryProgress.value < 1f) {
            delay((globalIndex * BrutalTokens.ListRowStaggerMs).toLong())
            entryProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.65f,
                    stiffness = 750f
                )
            )
        }
    }

    BrutalPressBox(
        onClick = onClick,
        onLongClick = onLongClick,
        fillColor = BrutalTokens.CardColor,
        pressedFillColor = accent,
        minHeight = BrutalTokens.MinRowHeight,
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(BrutalTokens.MinRowHeight + BrutalTokens.ShadowOffset)
            .graphicsLayer {
                val p = entryProgress.value
                translationY = (1f - p) * slideOffsetPx
                alpha = p.coerceIn(0f, 1f)
            }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(14.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(BrutalTokens.BorderAndTextColor)
            )
            Text(
                text = app.label.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = BrutalTokens.BorderAndTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp)
            )
            Text(
                text = "\u2192",
                style = MaterialTheme.typography.titleLarge,
                color = BrutalTokens.BorderAndTextColor,
                modifier = Modifier.padding(end = 14.dp)
            )
        }
    }
}

@Composable
private fun BrutalSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val focusProgress by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "searchFocus"
    )
    val fill = lerp(BrutalTokens.CardColor, BrutalTokens.AccentYellow, focusProgress)

    BrutalSurface(
        modifier = Modifier.fillMaxWidth(),
        fillColor = fill
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(BrutalTokens.BorderAndTextColor)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "FIND",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrutalTokens.InverseTextColor
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "TYPE TO SEARCH",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrutalTokens.BorderAndTextColor.copy(alpha = 0.45f)
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        color = BrutalTokens.BorderAndTextColor
                    ),
                    cursorBrush = SolidColor(BrutalTokens.BorderAndTextColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = { onSubmit() },
                        onDone = { onSubmit() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                )
            }

            if (query.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .background(BrutalTokens.AccentPink)
                        .border(2.dp, BrutalTokens.BorderAndTextColor)
                        .clickable { onQueryChange("") }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "X",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrutalTokens.BorderAndTextColor
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))
        }
    }
}

@Composable
private fun AppActionMenuOverlay(
    app: AppInfo,
    isHiddenView: Boolean,
    onDismiss: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onToggleHide: () -> Unit
) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f)
        )
    }
    val accent = BrutalTokens.accentForLetter(app.sectionLetter)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrutalTokens.BackgroundColor)
            .dotGrid()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        BrutalSurface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val p = enter.value
                    scaleX = 0.88f + 0.12f * p
                    scaleY = 0.88f + 0.12f * p
                    translationY = (1f - p) * 48f
                    alpha = p.coerceIn(0f, 1f)
                },
            shadowOffset = 7.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accent)
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = app.label.uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrutalTokens.BorderAndTextColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(BrutalTokens.BorderAndTextColor)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BrutalButton(
                        text = "APP INFO",
                        fillColor = BrutalTokens.AccentYellow,
                        onClick = onAppInfo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    )

                    BrutalButton(
                        text = "UNINSTALL",
                        fillColor = BrutalTokens.AccentPink,
                        onClick = onUninstall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    )

                    BrutalButton(
                        text = if (isHiddenView) "UNHIDE" else "HIDE",
                        fillColor = BrutalTokens.AccentBlue,
                        onClick = onToggleHide,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    )

                    BrutalButton(
                        text = "CANCEL",
                        fillColor = BrutalTokens.BackgroundColor,
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    )
                }
            }
        }
    }
}
