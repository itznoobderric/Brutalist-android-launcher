package com.brutallauncher.data

import androidx.compose.runtime.Immutable

@Immutable
data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val sectionLetter: Char
)
