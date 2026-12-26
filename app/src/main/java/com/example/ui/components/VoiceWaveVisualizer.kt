package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RaniCyberBlue
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniNeonPink
import com.example.ui.theme.RaniNeonViolet
import kotlin.math.abs
import kotlin.math.sin

/**
 * Animated visual waveform equalizer that dynamically reacts to real-time microphone
 * audio levels (RMS dB) with spring physics and harmonic audio spectrum frequencies.
 */
@Composable
fun VoiceWaveVisualizer(
    isActive: Boolean,
    rmsDb: Float = 0f,
    modifier: Modifier = Modifier,
    barCount: Int = 15,
    maxHeight: Dp = 36.dp
) {
    // Ambient breathing oscillation
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_bars")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f, // 2 * PI
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    // Smooth microphone amplitude with spring physics
    val normalizedAudioLevel by animateFloatAsState(
        targetValue = if (isActive) (rmsDb.coerceIn(0f, 12f) / 12f) else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "audio_level"
    )

    // Frequency multipliers for natural bell-curve spectrum (higher in center, lower at edges)
    val centerIndex = barCount / 2f

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val distFromCenter = abs(i - centerIndex) / centerIndex
            val bellFactor = (1.0f - distFromCenter * 0.45f).coerceAtLeast(0.3f)

            // Harmonic wave formula combining real mic RMS dB + phase
            val harmonic = abs(sin(phase + (i * 0.45f)))
            val targetFraction = if (isActive) {
                val base = 0.18f
                val audioContribution = normalizedAudioLevel * bellFactor * 0.82f
                val ambientContribution = harmonic * 0.25f * (1.0f + normalizedAudioLevel)
                (base + audioContribution + ambientContribution).coerceIn(0.12f, 1.0f)
            } else {
                0.10f
            }

            val barHeight = maxHeight * targetFraction

            // Futuristic Neon Gradient for each bar
            val gradientBrush = Brush.verticalGradient(
                colors = when {
                    i % 3 == 0 -> listOf(RaniElectricCyan, RaniCyberBlue)
                    i % 3 == 1 -> listOf(RaniNeonPink, RaniNeonViolet)
                    else -> listOf(RaniNeonViolet, RaniElectricCyan)
                }
            )

            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (isActive) gradientBrush
                        else Brush.verticalGradient(listOf(Color.Gray.copy(alpha = 0.25f), Color.Gray.copy(alpha = 0.1f)))
                    )
            )
        }
    }
}
