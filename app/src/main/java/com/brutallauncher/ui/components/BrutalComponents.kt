package com.brutallauncher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.brutallauncher.ui.theme.BrutalTokens

/**
 * Paper-with-dots texture. Drawn once and cached, so it costs almost nothing.
 */
fun Modifier.dotGrid(
    dotColor: Color = BrutalTokens.DotColor,
    spacing: Dp = 20.dp,
    dotSize: Dp = 2.dp
): Modifier = this.drawWithCache {
    val step = spacing.toPx()
    val strokePx = dotSize.toPx()
    val points = ArrayList<Offset>()
    var y = step / 2f
    while (y < size.height) {
        var x = step / 2f
        while (x < size.width) {
            points.add(Offset(x, y))
            x += step
        }
        y += step
    }
    onDrawBehind {
        drawPoints(
            points = points,
            pointMode = PointMode.Points,
            color = dotColor,
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun BrutalSurface(
    modifier: Modifier = Modifier,
    fillColor: Color = BrutalTokens.CardColor,
    shadowOffset: Dp = BrutalTokens.ShadowOffset,
    borderWidth: Dp = BrutalTokens.BorderWidth,
    shadowColor: Color = BrutalTokens.BorderAndTextColor,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val shadowPx = with(LocalDensity.current) { shadowOffset.toPx() }

    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    translationX = shadowPx
                    translationY = shadowPx
                }
                .background(shadowColor)
        )

        Box(
            modifier = Modifier
                .background(fillColor)
                .border(borderWidth, BrutalTokens.BorderAndTextColor),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BrutalPressBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    fillColor: Color = BrutalTokens.CardColor,
    pressedFillColor: Color = fillColor,
    shadowColor: Color = BrutalTokens.BorderAndTextColor,
    shadowOffset: Dp = BrutalTokens.ShadowOffset,
    borderWidth: Dp = BrutalTokens.BorderWidth,
    minHeight: Dp = BrutalTokens.MinRowHeight,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress = remember { Animatable(0f) }
    val shadowPx = with(LocalDensity.current) { shadowOffset.toPx() }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(isPressed) {
        if (isPressed) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            pressProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = BrutalTokens.PressDurationMs,
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            pressProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = BrutalTokens.ReleaseDampingRatio,
                    stiffness = BrutalTokens.ReleaseStiffness
                )
            )
        }
    }

    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val p = pressProgress.value.coerceIn(0f, 1f)
                    translationX = shadowPx
                    translationY = shadowPx
                    scaleX = 1f - p
                    scaleY = 1f - p
                    transformOrigin = TransformOrigin(1f, 1f)
                }
                .background(shadowColor)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .defaultMinSize(minHeight = minHeight)
                .graphicsLayer {
                    val p = pressProgress.value
                    translationX = shadowPx * p
                    translationY = shadowPx * p
                }
                .drawBehind {
                    val p = pressProgress.value.coerceIn(0f, 1f)
                    drawRect(color = lerp(fillColor, pressedFillColor, p))
                }
                .border(borderWidth, BrutalTokens.BorderAndTextColor)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}

@Composable
fun BrutalButton(
    text: String,
    fillColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = BrutalTokens.MinRowHeight,
    shadowColor: Color = BrutalTokens.BorderAndTextColor,
    contentColor: Color = BrutalTokens.BorderAndTextColor,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge
) {
    BrutalPressBox(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = minHeight),
        fillColor = fillColor,
        shadowColor = shadowColor,
        minHeight = minHeight,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            style = textStyle,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

/**
 * A small sticker-style label. Can be rotated for that slapped-on look.
 */
@Composable
fun BrutalChip(
    text: String,
    modifier: Modifier = Modifier,
    fillColor: Color = BrutalTokens.AccentYellow,
    contentColor: Color = BrutalTokens.BorderAndTextColor,
    shadowColor: Color = BrutalTokens.BorderAndTextColor,
    rotation: Float = 0f,
    textStyle: TextStyle = MaterialTheme.typography.labelMedium
) {
    BrutalSurface(
        modifier = modifier.graphicsLayer { rotationZ = rotation },
        fillColor = fillColor,
        shadowColor = shadowColor,
        shadowOffset = 3.dp,
        borderWidth = 2.dp
    ) {
        Text(
            text = text,
            style = textStyle,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

/**
 * Chunky segmented progress bar with hard edges and tick marks.
 */
@Composable
fun BrutalProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = BrutalTokens.AccentPink,
    trackColor: Color = BrutalTokens.CardColor,
    barHeight: Dp = 22.dp
) {
    val p = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .background(trackColor)
            .drawBehind {
                val inset = BrutalTokens.BorderWidth.toPx()
                val innerWidth = size.width - inset * 2f
                val innerHeight = size.height - inset * 2f
                drawRect(
                    color = fillColor,
                    topLeft = Offset(inset, inset),
                    size = Size(innerWidth * p, innerHeight)
                )
                val tickHeight = 5.dp.toPx()
                val segments = 10
                for (i in 1 until segments) {
                    val x = inset + innerWidth * i / segments
                    drawLine(
                        color = BrutalTokens.BorderAndTextColor,
                        start = Offset(x, size.height - inset - tickHeight),
                        end = Offset(x, size.height - inset),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
            .border(BrutalTokens.BorderWidth, BrutalTokens.BorderAndTextColor)
    )
}
