package com.emulax.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object EX {
    val Bg = Color(0xFF0D1117)
    val Surface = Color(0xFF161B22)
    val Surface2 = Color(0xFF21262D)
    val Border = Color(0xFF30363D)
    val Text = Color(0xFFE6EDF3)
    val Muted = Color(0xFF8B949E)
    val Accent = Color(0xFF00E5FF)
    val Accent2 = Color(0xFF7C4DFF)
    val Ok = Color(0xFF3FB950)
    val Warn = Color(0xFFD29922)
    val Hot = Color(0xFFFF4D4D)
}

fun String.toColor() = Color(android.graphics.Color.parseColor(this))

@Composable
fun EmulaxTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        background = EX.Bg, surface = EX.Surface, primary = EX.Accent, secondary = EX.Accent2,
        onBackground = EX.Text, onSurface = EX.Text,
    ),
    content = content,
)
