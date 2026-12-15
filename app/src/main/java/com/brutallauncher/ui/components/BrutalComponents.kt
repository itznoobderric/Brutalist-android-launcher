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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.brutallauncher.ui.theme.BrutalTokens

@Composable
fun BrutalSurface(
    modifier: Modifier = Modifier,
    fillColor: Color = BrutalTokens.BackgroundColor,
    shadowOffset: Dp = BrutalTokens.ShadowOffset,
    borderWidth: Dp = BrutalTokens.BorderWidth,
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
                .background(BrutalTokens.BorderAndTextColor)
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
    fillColor: Color = BrutalTokens.BackgroundColor,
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

    LaunchedEffect(isPressed) {
        if (isPressed) {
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
                .background(BrutalTokens.BorderAndTextColor)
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
                .background(fillColor)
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
    textStyle: TextStyle = MaterialTheme.typography.labelLarge
) {
    BrutalPressBox(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = minHeight),
        fillColor = fillColor,
        minHeight = minHeight,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            style = textStyle,
            color = BrutalTokens.BorderAndTextColor,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}
