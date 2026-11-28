package com.sweetheart.ai.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class OrbState { IDLE, LISTENING, THINKING, SPEAKING }

@Composable
fun AiOrb(state: OrbState, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "orb")
    val duration = when (state) {
        OrbState.IDLE -> 2600
        OrbState.LISTENING -> 600
        OrbState.THINKING -> 1000
        OrbState.SPEAKING -> 380
    }
    val pulse by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier.size(220.dp)) {
        val base = size.minDimension / 2f * 0.55f * pulse
        val glow = if (state == OrbState.LISTENING) NeonPink else NeonPurple
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(alpha = 0.6f), Color.Transparent),
                center = center,
                radius = base * 1.8f
            ),
            radius = base * 1.8f,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFC2F0), NeonPink, NeonPurple, Color(0xFF1A0838)),
                center = center,
                radius = base
            ),
            radius = base,
            center = center
        )
    }
}
