package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ResponseLengthMode
import com.example.ui.theme.RaniCardBorder
import com.example.ui.theme.RaniCardSurface
import com.example.ui.theme.RaniDarkBackground
import com.example.ui.theme.RaniDeepSurface
import com.example.ui.theme.RaniElectricCyan
import com.example.ui.theme.RaniHotPink
import com.example.ui.theme.RaniNeonPink
import com.example.ui.theme.RaniNeonViolet
import com.example.ui.theme.RaniTextPrimary
import com.example.ui.theme.RaniTextSecondary

/**
 * Full-screen Emotional Live Voice Call overlay inspired by ChatGPT Live Voice.
 * Supports smooth animated Orb states, auto-mic loop, and instant barge-in interrupt.
 */
@Composable
fun LiveVoiceCallOverlay(
    orbState: OrbState,
    rmsDb: Float,
    liveSpokenText: String,
    lastRaniLine: String,
    activeEngineLabel: String,
    lengthMode: ResponseLengthMode,
    isMicMuted: Boolean,
    onInterruptAndListen: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleLengthMode: () -> Unit,
    onEndCall: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        RaniDarkBackground,
                        RaniDeepSurface,
                        RaniDarkBackground
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("live_voice_call_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Status Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "रानी AI • लाइव कॉल",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RaniTextPrimary
                    )
                    Text(
                        text = activeEngineLabel,
                        fontSize = 12.sp,
                        color = RaniElectricCyan
                    )
                }

                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(RaniCardSurface)
                        .border(1.dp, RaniCardBorder, RoundedCornerShape(24.dp))
                        .clickable { onToggleLengthMode() }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("call_length_mode_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lengthMode.shortLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RaniNeonPink
                    )
                }
            }

            // Center Emotional Animated Orb + Caption
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                RaniGlowingOrb(
                    state = orbState,
                    rmsDb = rmsDb,
                    onClick = onInterruptAndListen
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = when (orbState) {
                        OrbState.LISTENING -> "मैं ध्यान से सुन रही हूँ..."
                        OrbState.THINKING -> "सोच व समझ रही हूँ..."
                        OrbState.SPEAKING -> "बोल रही हूँ — टोकने के लिए ओर्ब दबाएं"
                        OrbState.IDLE -> "बोलने के लिए ओर्ब पर टैप करें"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = RaniTextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                VoiceWaveVisualizer(
                    isActive = orbState == OrbState.LISTENING || orbState == OrbState.SPEAKING,
                    rmsDb = rmsDb,
                    barCount = 15,
                    maxHeight = 28.dp
                )

                Spacer(modifier = Modifier.height(16.dp))

                val captionText = when {
                    orbState == OrbState.LISTENING && liveSpokenText.isNotBlank() -> "“$liveSpokenText”"
                    lastRaniLine.isNotBlank() -> lastRaniLine.take(180)
                    else -> "मधुर व पतली हिंदी आवाज़ तैयार है। आप कुछ भी पूछ सकते हैं।"
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(RaniCardSurface.copy(alpha = 0.85f))
                        .border(1.dp, RaniCardBorder, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = captionText,
                        fontSize = 14.sp,
                        color = if (orbState == OrbState.LISTENING) RaniElectricCyan else RaniTextSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 21.sp
                    )
                }
            }

            // Bottom Full-Duplex Call Controls (all >= 48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(if (isMicMuted) RaniHotPink.copy(alpha = 0.25f) else RaniCardSurface)
                        .border(1.dp, if (isMicMuted) RaniHotPink else RaniCardBorder, CircleShape)
                        .clickable { onToggleMute() }
                        .testTag("call_mute_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = if (isMicMuted) "माइक चालू करें" else "माइक म्यूट करें",
                        tint = if (isMicMuted) RaniHotPink else RaniElectricCyan,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (orbState == OrbState.SPEAKING) listOf(RaniNeonViolet, RaniNeonPink)
                                else listOf(RaniElectricCyan, RaniNeonViolet)
                            )
                        )
                        .clickable { onInterruptAndListen() }
                        .testTag("call_interrupt_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (orbState == OrbState.SPEAKING) Icons.Default.Stop else Icons.Default.RecordVoiceOver,
                        contentDescription = if (orbState == OrbState.SPEAKING) "बीच में टोककर बोलें" else "अभी सुनें",
                        tint = RaniDarkBackground,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(RaniHotPink)
                        .clickable { onEndCall() }
                        .testTag("call_end_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "कॉल बंद करें",
                        tint = RaniTextPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}
