package com.brutallauncher.ui.drawer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brutallauncher.ui.components.BrutalSurface
import com.brutallauncher.ui.theme.BrutalMonoFontFamily
import com.brutallauncher.ui.theme.BrutalTokens

private val INDEX_LETTERS: List<Char> = ('A'..'Z').toList() + '#'

@Composable
fun AlphabetIndexBar(
    availableLetters: Set<Char>,
    onLetterSelected: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    var barHeightPx by remember { mutableIntStateOf(1) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var fingerY by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current

    val bubbleScale by animateFloatAsState(
        targetValue = if (activeLetter != null) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = 900f
        ),
        label = "indexBubbleScale"
    )

    val density = LocalDensity.current
    val bubbleSizePx = with(density) { 72.dp.toPx() }

    fun letterAtY(y: Float): Char {
        val fraction = (y / barHeightPx.coerceAtLeast(1)).coerceIn(0f, 0.999f)
        val index = (fraction * INDEX_LETTERS.size).toInt().coerceIn(0, INDEX_LETTERS.lastIndex)
        return INDEX_LETTERS[index]
    }

    Box(
        modifier = modifier.fillMaxHeight(),
        contentAlignment = Alignment.TopEnd
    ) {
        val displayLetter = activeLetter
        if (bubbleScale > 0.01f && displayLetter != null) {
            val clampedY = (fingerY - bubbleSizePx / 2f)
                .coerceIn(0f, (barHeightPx - bubbleSizePx).coerceAtLeast(0f))

            BrutalSurface(
                fillColor = BrutalTokens.accentForLetter(displayLetter),
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = (-42).dp)
                    .size(72.dp)
                    .graphicsLayer {
                        translationY = clampedY
                        scaleX = bubbleScale
                        scaleY = bubbleScale
                        alpha = bubbleScale.coerceIn(0f, 1f)
                    }
            ) {
                Box(
                    modifier = Modifier.size(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayLetter.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = BrutalTokens.BorderAndTextColor
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(30.dp)
                .background(BrutalTokens.CardColor)
                .border(BrutalTokens.BorderWidth, BrutalTokens.BorderAndTextColor)
                .padding(vertical = 3.dp)
                .onSizeChanged { barHeightPx = it.height }
                .pointerInput(availableLetters) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            fingerY = offset.y
                            val letter = letterAtY(offset.y)
                            activeLetter = letter
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (letter in availableLetters) {
                                onLetterSelected(letter)
                            }
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            fingerY = change.position.y
                            val letter = letterAtY(change.position.y)
                            if (letter != activeLetter) {
                                activeLetter = letter
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (letter in availableLetters) {
                                    onLetterSelected(letter)
                                }
                            }
                        },
                        onDragEnd = { activeLetter = null },
                        onDragCancel = { activeLetter = null }
                    )
                }
                .pointerInput(availableLetters) {
                    detectTapGestures(
                        onPress = { offset ->
                            fingerY = offset.y
                            val letter = letterAtY(offset.y)
                            activeLetter = letter
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (letter in availableLetters) {
                                onLetterSelected(letter)
                            }
                            tryAwaitRelease()
                            activeLetter = null
                        }
                    )
                }
        ) {
            INDEX_LETTERS.forEach { letter ->
                val hasApps = letter in availableLetters
                val isActive = letter == activeLetter
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(
                            if (isActive) BrutalTokens.accentForLetter(letter) else Color.Transparent
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter.toString(),
                        fontFamily = BrutalMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (hasApps) {
                            BrutalTokens.BorderAndTextColor
                        } else {
                            BrutalTokens.BorderAndTextColor.copy(alpha = 0.25f)
                        }
                    )
                }
            }
        }
    }
}
