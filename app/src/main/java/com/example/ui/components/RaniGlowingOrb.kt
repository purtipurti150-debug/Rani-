package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OrbColorIdleInner
import com.example.ui.theme.OrbColorIdleOuter
import com.example.ui.theme.OrbColorListenInner
import com.example.ui.theme.OrbColorListenOuter
import com.example.ui.theme.OrbColorSpeakInner
import com.example.ui.theme.OrbColorSpeakOuter
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniNeonPink
import com.example.ui.theme.RaniNeonViolet
import kotlin.math.cos
import kotlin.math.sin

enum class OrbState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

/**
 * Centerpiece animated glowing circular AI orb representing RANI.
 * Reacts with real-time audio shockwaves, flare ripples, and orbital rotation
 * to the microphone audio input levels (RMS dB) when listening to the user.
 */
@Composable
fun RaniGlowingOrb(
    state: OrbState,
    rmsDb: Float = 0f,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_anim")

    // Smooth physics-based audio reaction to microphone levels
    val smoothRms by animateFloatAsState(
        targetValue = if (state == OrbState.LISTENING) rmsDb.coerceIn(0f, 12f) else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "smooth_rms"
    )

    // Breathing pulse
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    // Fast rotation for tech aura rings
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    OrbState.THINKING -> 2800
                    OrbState.LISTENING -> (6000 - (smoothRms * 300).toInt()).coerceAtLeast(1500)
                    else -> 9000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // Acoustic wave ring expansion
    val waveScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.40f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (state == OrbState.LISTENING) 850 else 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_scale"
    )

    val waveAlpha by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (state == OrbState.LISTENING) 850 else 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_alpha"
    )

    val (innerColor, outerColor) = when (state) {
        OrbState.IDLE -> Pair(OrbColorIdleInner, OrbColorIdleOuter)
        OrbState.LISTENING -> Pair(OrbColorListenInner, OrbColorListenOuter)
        OrbState.THINKING -> Pair(RaniElectricCyan, RaniNeonViolet)
        OrbState.SPEAKING -> Pair(OrbColorSpeakInner, OrbColorSpeakOuter)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(240.dp)
            .testTag("rani_glowing_orb")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 120.dp),
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = (size.minDimension / 2.9f)

            // Dynamic microphone audio boost
            val audioBoost = smoothRms * 4.2f
            val currentRadius = (baseRadius * pulseScale) + audioBoost

            // 1. Microphone Audio Reactive Shockwave Ripple (only when listening & speaking into mic)
            if (state == OrbState.LISTENING && smoothRms > 1.2f) {
                val shockwaveRadius = currentRadius + (smoothRms * 6.5f)
                val shockAlpha = (smoothRms / 12f).coerceIn(0.2f, 0.85f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RaniElectricCyan.copy(alpha = shockAlpha * 0.5f),
                            RaniNeonPink.copy(alpha = shockAlpha * 0.2f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = shockwaveRadius * 1.3f
                    ),
                    center = center,
                    radius = shockwaveRadius * 1.3f
                )

                drawCircle(
                    color = RaniElectricCyan.copy(alpha = shockAlpha),
                    center = center,
                    radius = shockwaveRadius,
                    style = Stroke(width = (2.dp.toPx() + smoothRms * 0.4f))
                )
            }

            // 2. Outer ambient glow aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        outerColor.copy(alpha = 0.50f + (smoothRms * 0.03f)),
                        outerColor.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = currentRadius * 1.6f
                ),
                center = center,
                radius = currentRadius * 1.6f
            )

            // 3. Expanding acoustic wave ring
            drawCircle(
                color = innerColor.copy(alpha = waveAlpha),
                center = center,
                radius = baseRadius * waveScale + audioBoost,
                style = Stroke(width = 3.dp.toPx())
            )

            // 4. Rotating holographic orbital ring with tech nodes
            val orbitalRadius = currentRadius * 1.18f
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        RaniNeonViolet.copy(alpha = 0.85f),
                        RaniElectricCyan.copy(alpha = 0.85f),
                        RaniNeonPink.copy(alpha = 0.85f),
                        RaniNeonViolet.copy(alpha = 0.85f)
                    ),
                    center = center
                ),
                center = center,
                radius = orbitalRadius,
                style = Stroke(width = (2.5f + smoothRms * 0.25f).dp.toPx())
            )

            // Orbital energy satellites/nodes
            val nodeCount = if (state == OrbState.THINKING) 6 else 4
            for (i in 0 until nodeCount) {
                val rad = Math.toRadians((rotationAngle + (i * 360f / nodeCount)).toDouble())
                val nodeX = center.x + (orbitalRadius * cos(rad)).toFloat()
                val nodeY = center.y + (orbitalRadius * sin(rad)).toFloat()
                val nodeRadius = (4.dp.toPx() + (smoothRms * 0.4f))
                drawCircle(
                    color = if (state == OrbState.LISTENING) RaniElectricCyan else innerColor,
                    center = Offset(nodeX, nodeY),
                    radius = nodeRadius
                )
            }

            // 5. Main Glowing Sphere Core (intensity flares with speech)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.98f),
                        innerColor.copy(alpha = 0.92f),
                        outerColor.copy(alpha = 0.85f),
                        outerColor.copy(alpha = 0.45f)
                    ),
                    center = Offset(center.x - currentRadius * 0.25f, center.y - currentRadius * 0.25f),
                    radius = currentRadius
                ),
                center = center,
                radius = currentRadius
            )

            // 6. Specular Hologram Highlights
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.75f + (smoothRms * 0.02f)).coerceAtMost(0.95f)),
                        Color.Transparent
                    ),
                    center = Offset(center.x - currentRadius * 0.35f, center.y - currentRadius * 0.35f),
                    radius = currentRadius * 0.45f
                ),
                center = Offset(center.x - currentRadius * 0.35f, center.y - currentRadius * 0.35f),
                radius = currentRadius * 0.45f
            )
        }
    }
}
