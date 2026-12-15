package com.brutallauncher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object BrutalTokens {
    // Core palette
    val BackgroundColor = Color(0xFFFFF4DA)
    val CardColor = Color(0xFFFFFFFF)
    val BorderAndTextColor = Color(0xFF0A0A0A)
    val InverseTextColor = Color(0xFFFFFFFF)
    val DotColor = Color(0x26000000)

    // Flat saturated accents
    val AccentYellow = Color(0xFFFFD93D)
    val AccentPink = Color(0xFFFF5C93)
    val AccentBlue = Color(0xFF4D8DFF)
    val AccentGreen = Color(0xFF5BD68A)
    val AccentOrange = Color(0xFFFF9A3D)
    val AccentLilac = Color(0xFFB89BFF)

    val AccentCycle = listOf(
        AccentYellow,
        AccentPink,
        AccentBlue,
        AccentGreen,
        AccentOrange,
        AccentLilac
    )

    /** Every letter of the alphabet always gets the same accent colour. */
    fun accentForLetter(letter: Char): Color {
        val index = if (letter in 'A'..'Z') letter - 'A' else 26
        return AccentCycle[index % AccentCycle.size]
    }

    // Geometry
    val BorderWidth = 3.dp
    val ShadowOffset = 5.dp
    val MinRowHeight = 60.dp

    // Motion tuning
    const val PressDurationMs = 80
    const val ReleaseDampingRatio = 0.55f
    const val ReleaseStiffness = 650f

    const val DrawerOpenDurationMs = 340
    const val DrawerCloseDurationMs = 240

    const val ListRowStaggerMs = 18
    const val MaxAnimatedListRows = 12
}
