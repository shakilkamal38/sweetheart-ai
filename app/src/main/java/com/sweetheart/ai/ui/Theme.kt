package com.sweetheart.ai.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NeonPink = Color(0xFFFF4FD8)
val NeonPurple = Color(0xFF9B5CFF)

private val SweetheartDark = darkColorScheme(
    primary = NeonPink,
    secondary = NeonPurple,
    background = Color(0xFF05050D),
    surface = Color(0xFF12101F),
    onBackground = Color.White,
    onSurface = Color.White,
    onPrimary = Color.Black
)

@Composable
fun SweetheartTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SweetheartDark, content = content)
}
