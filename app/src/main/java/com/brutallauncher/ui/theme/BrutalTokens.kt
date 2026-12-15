package com.brutallauncher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object BrutalTokens {
    // Core palette
    val BackgroundColor = Color(0xFFF4EFE6)
    val BorderAndTextColor = Color(0xFF000000)
    val InverseTextColor = Color(0xFFFFFFFF)

    // Flat saturated accents
    val AccentYellow = Color(0xFFFFD93D)
    val AccentPink = Color(0xFFFF6B9D)
    val AccentBlue = Color(0xFF4D96FF)
    val AccentGreen = Color(0xFF6BCB77)

    val AccentCycle = listOf(
        AccentYellow,
        AccentPink,
        AccentBlue,
        AccentGreen
    )

    // Geometry
    val BorderWidth = 3.dp
    val ShadowOffset = 4.dp
    val MinRowHeight = 56.dp

    // Motion tuning
    const val PressDurationMs = 90
    const val ReleaseDampingRatio = 0.58f
    const val ReleaseStiffness = 700f

    const val DrawerOpenDurationMs = 320
    const val DrawerCloseDurationMs = 240

    const val ListRowStaggerMs = 18
    const val MaxAnimatedListRows = 12
}
