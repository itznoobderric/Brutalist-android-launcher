package com.brutallauncher.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.brutallauncher.ui.components.BrutalChip
import com.brutallauncher.ui.components.BrutalPressBox
import com.brutallauncher.ui.components.BrutalProgressBar
import com.brutallauncher.ui.components.BrutalSurface
import com.brutallauncher.ui.components.dotGrid
import com.brutallauncher.ui.theme.BrutalTokens
import com.brutallauncher.util.SystemIntents
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private data class BatteryState(val percent: Int, val charging: Boolean)

private fun readBattery(context: Context): BatteryState {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val percent = if (level >= 0 && scale > 0) (level * 100) / scale else 0
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    return BatteryState(percent, charging)
}

private fun greetingFor(hour: Int): String = when (hour) {
    in 5..11 -> "GOOD MORNING"
    in 12..16 -> "GOOD AFTERNOON"
    in 17..21 -> "GOOD EVENING"
    else -> "NIGHT OWL MODE"
}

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
            addAction(Intent.ACTION_BATTERY_CHANGED)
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

    val is24Hour = remember { android.text.format.DateFormat.is24HourFormat(context) }
    val timeFormatter = remember(is24Hour) {
        DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm", Locale.getDefault())
    }
    val amPmFormatter = remember { DateTimeFormatter.ofPattern("a", Locale.getDefault()) }
    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("EEE dd MMM yyyy", Locale.getDefault())
    }
    val weekdayFormatter = remember { DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()) }
    val monthYearFormatter = remember {
        DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    }

    val zonedDateTime = remember(nowMillis) {
        Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault())
    }
    val timeText = remember(zonedDateTime) { timeFormatter.format(zonedDateTime) }
    val amPmText = remember(zonedDateTime, is24Hour) {
        if (is24Hour) null else amPmFormatter.format(zonedDateTime).uppercase(Locale.getDefault())
    }
    val dateText = remember(zonedDateTime) {
        dateFormatter.format(zonedDateTime).uppercase(Locale.getDefault())
    }
    val weekdayText = remember(zonedDateTime) {
        weekdayFormatter.format(zonedDateTime).uppercase(Locale.getDefault())
    }
    val monthYearText = remember(zonedDateTime) {
        monthYearFormatter.format(zonedDateTime).uppercase(Locale.getDefault())
    }
    val dayProgress = remember(zonedDateTime) {
        (zonedDateTime.hour * 60 + zonedDateTime.minute) / 1440f
    }
    val greeting = remember(zonedDateTime) { greetingFor(zonedDateTime.hour) }
    val battery = remember(nowMillis) { readBattery(context) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BrutalTokens.BackgroundColor)
            .dotGrid()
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
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                StaggeredEntrance(trigger = entranceTrigger, delayMs = 0L) {
                    TapeStrip()
                }

                Spacer(modifier = Modifier.height(22.dp))

                StaggeredEntrance(trigger = entranceTrigger, delayMs = 45L) {
                    ClockCard(
                        timeText = timeText,
                        amPmText = amPmText,
                        dateText = dateText,
                        greeting = greeting,
                        dayProgress = dayProgress
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                StaggeredEntrance(trigger = entranceTrigger, delayMs = 90L) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            label = if (battery.charging) "CHARGING" else "BATTERY",
                            value = "${battery.percent}%",
                            fill = BrutalTokens.AccentGreen,
                            modifier = Modifier.weight(1f)
                        ) {
                            BrutalProgressBar(
                                progress = battery.percent / 100f,
                                fillColor = BrutalTokens.AccentYellow,
                                barHeight = 16.dp
                            )
                        }
                        StatCard(
                            label = weekdayText,
                            value = zonedDateTime.dayOfMonth.toString(),
                            fill = BrutalTokens.AccentBlue,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = monthYearText,
                                style = MaterialTheme.typography.labelSmall,
                                color = BrutalTokens.BorderAndTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DockTile(
                        index = "01",
                        label = "PHONE",
                        color = BrutalTokens.AccentYellow,
                        trigger = entranceTrigger,
                        delayMs = 120L,
                        onClick = { SystemIntents.openDefaultPhone(context) },
                        modifier = Modifier.weight(1f)
                    )
                    DockTile(
                        index = "02",
                        label = "MSGS",
                        color = BrutalTokens.AccentPink,
                        trigger = entranceTrigger,
                        delayMs = 155L,
                        onClick = { SystemIntents.openDefaultMessages(context) },
                        modifier = Modifier.weight(1f)
                    )
                    DockTile(
                        index = "03",
                        label = "CAM",
                        color = BrutalTokens.AccentBlue,
                        trigger = entranceTrigger,
                        delayMs = 190L,
                        onClick = { SystemIntents.openDefaultCamera(context) },
                        modifier = Modifier.weight(1f)
                    )
                    DockTile(
                        index = "04",
                        label = "WEB",
                        color = BrutalTokens.AccentGreen,
                        trigger = entranceTrigger,
                        delayMs = 225L,
                        onClick = { SystemIntents.openDefaultBrowser(context) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                StaggeredEntrance(trigger = entranceTrigger, delayMs = 260L) {
                    AppsButton(onClick = onOpenDrawer)
                }
            }
        }
    }
}

@Composable
private fun TapeStrip(modifier: Modifier = Modifier) {
    val tapeText = remember { "BRUTAL LAUNCHER /// NO ICONS /// NO MERCY /// ".repeat(6) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { rotationZ = -1.2f }
            .height(32.dp)
            .background(BrutalTokens.BorderAndTextColor)
            .clipToBounds(),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = tapeText,
            style = MaterialTheme.typography.labelMedium,
            color = BrutalTokens.AccentYellow,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }
}

@Composable
private fun ClockCard(
    timeText: String,
    amPmText: String?,
    dateText: String,
    greeting: String,
    dayProgress: Float,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth()) {
        BrutalSurface(
            modifier = Modifier.fillMaxWidth(),
            fillColor = BrutalTokens.AccentYellow,
            shadowOffset = 7.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 18.dp)
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge,
                        color = BrutalTokens.BorderAndTextColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (amPmText != null) {
                        Text(
                            text = amPmText,
                            style = MaterialTheme.typography.titleMedium,
                            color = BrutalTokens.BorderAndTextColor,
                            modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = BrutalTokens.BorderAndTextColor
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "DAY PROGRESS",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrutalTokens.BorderAndTextColor
                    )
                    Text(
                        text = "${(dayProgress * 100f).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrutalTokens.BorderAndTextColor
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                BrutalProgressBar(
                    progress = dayProgress,
                    fillColor = BrutalTokens.AccentPink
                )
            }
        }

        BrutalChip(
            text = greeting,
            fillColor = BrutalTokens.BorderAndTextColor,
            contentColor = BrutalTokens.InverseTextColor,
            shadowColor = BrutalTokens.AccentPink,
            rotation = -3f,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 14.dp, y = (-13).dp)
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    fill: Color,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit
) {
    BrutalSurface(
        modifier = modifier,
        fillColor = fill
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = BrutalTokens.BorderAndTextColor,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = BrutalTokens.BorderAndTextColor,
                maxLines = 1,
                softWrap = false
            )
            footer()
        }
    }
}

@Composable
private fun DockTile(
    index: String,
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
        BrutalPressBox(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp),
            fillColor = color,
            minHeight = 88.dp,
            contentAlignment = Alignment.TopStart
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = index,
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrutalTokens.BorderAndTextColor
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = BrutalTokens.BorderAndTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
private fun AppsButton(onClick: () -> Unit) {
    BrutalPressBox(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp),
        fillColor = BrutalTokens.BorderAndTextColor,
        shadowColor = BrutalTokens.AccentPink,
        minHeight = 74.dp,
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "APPS",
                style = MaterialTheme.typography.headlineLarge,
                color = BrutalTokens.InverseTextColor
            )
            Text(
                text = "SWIPE UP ↑",
                style = MaterialTheme.typography.labelMedium,
                color = BrutalTokens.AccentYellow
            )
        }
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
