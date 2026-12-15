package com.brutallauncher.ui.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = drawerProgress.value
                    val wipeProgress = (p * 1.45f).coerceIn(0f, 1f)
                    translationY = (1f - wipeProgress) * containerHeightPx
                    alpha = if (p > 0.001f && p < 0.999f) 1f else 0f
                }
                .background(BrutalTokens.AccentPink)
                .border(BrutalTokens.BorderWidth, BrutalTokens.BorderAndTextColor)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = drawerProgress.value
                    val contentProgress = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    translationY = (1f - contentProgress) * containerHeightPx
                }
                .background(BrutalTokens.BackgroundColor)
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
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showHiddenOnly) "HIDDEN APPS" else "ALL APPS",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BrutalTokens.BorderAndTextColor
                        )
                        if (hiddenCount > 0) {
                            BrutalButton(
                                text = if (showHiddenOnly) "BACK" else "HIDDEN ($hiddenCount)",
                                fillColor = BrutalTokens.AccentBlue,
                                onClick = onToggleShowHidden,
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(42.dp),
                                minHeight = 42.dp,
                                textStyle = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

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
                                    text = "NO MATCHING APPS",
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            sections.forEach { (letter, sectionApps) ->
                                stickyHeader(key = "header_$letter") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(BrutalTokens.BackgroundColor)
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(BrutalTokens.BorderAndTextColor)
                                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = letter.toString(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = BrutalTokens.InverseTextColor
                                            )
                                        }
                                    }
                                }

                                itemsIndexed(
                                    items = sectionApps,
                                    key = { _, app -> app.packageName }
                                ) { _, app ->
                                    val globalIdx = appGlobalIndex[app.packageName] ?: 0
                                    val fillColor = rowFillColor(globalIdx)

                                    DrawerAppRow(
                                        app = app,
                                        fillColor = fillColor,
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

private fun rowFillColor(globalIndex: Int): Color {
    return if (globalIndex % 2 == 0) {
        BrutalTokens.BackgroundColor
    } else {
        BrutalTokens.AccentCycle[(globalIndex / 2) % BrutalTokens.AccentCycle.size]
    }
}

@Composable
private fun DrawerAppRow(
    app: AppInfo,
    fillColor: Color,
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
        fillColor = fillColor,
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
        Text(
            text = app.label.uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = BrutalTokens.BorderAndTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun BrutalSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    BrutalSurface(
        modifier = Modifier.fillMaxWidth(),
        fillColor = BrutalTokens.BackgroundColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "SEARCH APPS...",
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
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (query.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .background(BrutalTokens.AccentPink)
                        .border(2.dp, BrutalTokens.BorderAndTextColor)
                        .clickable { onQueryChange("") }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "X",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrutalTokens.BorderAndTextColor
                    )
                }
            }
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrutalTokens.BackgroundColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        BrutalSurface(
            modifier = Modifier.fillMaxWidth(),
            fillColor = BrutalTokens.BackgroundColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = app.label.uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrutalTokens.BorderAndTextColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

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
