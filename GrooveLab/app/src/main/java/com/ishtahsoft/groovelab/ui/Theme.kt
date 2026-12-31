package com.ishtahsoft.groovelab.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Night = Color(0xFF1A1033)
val Card = Color(0xFF2A1B4F)
val Cyan = Color(0xFF4DD0E1)
val Pink = Color(0xFFFF80AB)
val Gold = Color(0xFFFFD54F)
val Lime = Color(0xFFB2FF59)

fun levelColor(ordinal: Int) = when (ordinal) { 0 -> Lime; 1 -> Gold; else -> Pink }

@Composable
fun GrooveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Pink, onPrimary = Color(0xFF2B1B4A),
            secondary = Cyan, onSecondary = Color(0xFF0D2A30),
            tertiary = Gold,
            background = Night, surface = Card, surfaceVariant = Color(0xFF3A2A66),
            onBackground = Color.White, onSurface = Color.White,
        ),
        content = content,
    )
}
