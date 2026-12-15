package com.brutallauncher.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.brutallauncher.ui.components.BrutalButton
import com.brutallauncher.ui.components.BrutalSurface
import com.brutallauncher.ui.theme.BrutalTokens
import com.brutallauncher.util.SystemIntents
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    entranceTrigger: Int,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    DisposableEffect(context, lifecycleOwner) {
        val timeReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                nowMillis = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            timeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                nowMillis = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            runCatching { context.unregisterReceiver(timeReceiver) }
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }
    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("EEE dd MMM yyyy", Locale.getDefault())
    }
    val zonedDateTime = remember(nowMillis) {
        Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault())
    }
    val timeText = remember(zonedDateTime) { timeFormatter.format(zonedDateTime) }
    val dateText = remember(zonedDateTime) {
        dateFormatter.format(zonedDateTime).uppercase(Locale.getDefault())
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BrutalTokens.BackgroundColor)
            .pointerInput(onOpenDrawer) {
                var accumulatedDrag = 0f
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = {
                        accumulatedDrag = 0f
                        triggered = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                        if (!triggered && accumulatedDrag < -72f) {
                            triggered = true
                            onOpenDrawer()
                        }
                    }
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            StaggeredEntrance(
                trigger = entranceTrigger,
                delayMs = 0L
            ) {
                BrutalSurface(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = BrutalTokens.AccentYellow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 26.dp)
                    ) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.displayLarge,
                            color = BrutalTokens.BorderAndTextColor
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.titleMedium,
                            color = BrutalTokens.BorderAndTextColor
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShortcutSlot(
                        label = "PHONE",
                        color = BrutalTokens.AccentYellow,
                        trigger = entranceTrigger,
                        delayMs = 45L,
                        onClick = { SystemIntents.openDefaultPhone(context) },
                        modifier = Modifier.weight(1f)
                    )
                    ShortcutSlot(
                        label = "MSGS",
                        color = BrutalTokens.AccentPink,
                        trigger = entranceTrigger,
                        delayMs = 85L,
                        onClick = { SystemIntents.openDefaultMessages(context) },
                        modifier = Modifier.weight(1f)
                    )
                    ShortcutSlot(
                        label = "CAM",
                        color = BrutalTokens.AccentBlue,
                        trigger = entranceTrigger,
                        delayMs = 125L,
                        onClick = { SystemIntents.openDefaultCamera(context) },
                        modifier = Modifier.weight(1f)
                    )
                    ShortcutSlot(
                        label = "WEB",
                        color = BrutalTokens.AccentGreen,
                        trigger = entranceTrigger,
                        delayMs = 165L,
                        onClick = { SystemIntents.openDefaultBrowser(context) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                StaggeredEntrance(
                    trigger = entranceTrigger,
                    delayMs = 205L
                ) {
                    BrutalButton(
                        text = "APPS",
                        fillColor = BrutalTokens.BackgroundColor,
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .width(190.dp)
                            .height(62.dp),
                        minHeight = 62.dp,
                        textStyle = MaterialTheme.typography.headlineMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutSlot(
    label: String,
    color: Color,
    trigger: Int,
    delayMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    StaggeredEntrance(
        trigger = trigger,
        delayMs = delayMs,
        modifier = modifier
    ) {
        BrutalButton(
            text = label,
            fillColor = color,
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            minHeight = 64.dp,
            textStyle = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun StaggeredEntrance(
    trigger: Int,
    delayMs: Long,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val startOffsetPx = with(LocalDensity.current) { 26.dp.toPx() }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        if (delayMs > 0L) delay(delayMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.68f,
                stiffness = 650f
            )
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            translationY = (1f - p) * startOffsetPx
            alpha = p.coerceIn(0f, 1f)
        }
    ) {
        content()
    }
}
