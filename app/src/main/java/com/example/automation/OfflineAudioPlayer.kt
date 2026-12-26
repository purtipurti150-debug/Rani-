package com.example.automation

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

data class OfflineTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val baseFreqHz: Double,
    val chordMultipliers: List<Double>
)

/**
 * 100% Offline Built-in Audio Synthesizer using Android AudioTrack.
 * Generates relaxing ambient chords and focus beats directly on-device with zero internet or permissions.
 */
class OfflineAudioPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentTrackTitle = MutableStateFlow<String?>(null)
    val currentTrackTitle: StateFlow<String?> = _currentTrackTitle.asStateFlow()

    val tracks = listOf(
        OfflineTrack("lofi_chill", "Midnight Lo-Fi Pad", "Warm harmonic chord (Offline)", 220.0, listOf(1.0, 1.25, 1.5, 1.875)),
        OfflineTrack("focus_432", "Deep Focus 432Hz", "Calm study resonance (Offline)", 216.0, listOf(1.0, 1.5, 2.0)),
        OfflineTrack("cyber_synth", "Cyberpunk Neon Wave", "Futuristic synth drone (Offline)", 196.0, listOf(1.0, 1.2, 1.5, 2.0)),
        OfflineTrack("sleep_calm", "Romantic Night Breeze", "Soft soothing pad (Offline)", 174.61, listOf(1.0, 1.25, 1.5))
    )

    fun playTrack(track: OfflineTrack = tracks.first()) {
        stop()
        _isPlaying.value = true
        _currentTrackTitle.value = track.title

        playJob = scope.launch {
            val sampleRate = 22050
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val trackOut = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                _isPlaying.value = false
                _currentTrackTitle.value = null
                return@launch
            }

            audioTrack = trackOut
            try {
                trackOut.play()
                val chunkSamples = 1024
                val pcm = ShortArray(chunkSamples)
                var sampleIndex = 0L

                while (isActive && _isPlaying.value) {
                    for (i in 0 until chunkSamples) {
                        val t = sampleIndex.toDouble() / sampleRate
                        // Gentle slow breathing envelope + soft harmonic chord
                        val lfo = 0.65 + 0.35 * sin(2.0 * PI * 0.25 * t)
                        var sum = 0.0
                        for (mult in track.chordMultipliers) {
                            sum += sin(2.0 * PI * (track.baseFreqHz * mult) * t)
                        }
                        val normalized = (sum / track.chordMultipliers.size) * lfo * 0.28
                        pcm[i] = (normalized * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        sampleIndex++
                    }
                    trackOut.write(pcm, 0, chunkSamples)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    trackOut.stop()
                    trackOut.release()
                } catch (_: Exception) {}
            }
        }
    }

    fun playByQuery(query: String) {
        val lower = query.lowercase()
        val chosen = when {
            lower.contains("focus") || lower.contains("study") -> tracks[1]
            lower.contains("cyber") || lower.contains("party") || lower.contains("workout") -> tracks[2]
            lower.contains("sleep") || lower.contains("romantic") || lower.contains("arijit") -> tracks[3]
            else -> tracks[0]
        }
        playTrack(chosen)
    }

    fun stop() {
        _isPlaying.value = false
        _currentTrackTitle.value = null
        playJob?.cancel()
        playJob = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {}
        audioTrack = null
    }
}
