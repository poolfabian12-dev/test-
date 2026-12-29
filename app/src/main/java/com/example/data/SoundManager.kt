package com.example.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class SoundManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    var isMuted: Boolean = false

    fun playTap() = playSequence(listOf(Tone(520.0, 45, 0.22f)))

    fun playWrong() = playSequence(
        listOf(
            Tone(240.0, 95, 0.30f),
            Tone(175.0, 145, 0.28f)
        )
    )

    fun playHint() = playSequence(
        listOf(
            Tone(587.33, 75, 0.22f),
            Tone(880.0, 120, 0.22f)
        )
    )

    fun playWin() = playSequence(
        listOf(
            Tone(523.25, 80, 0.28f),
            Tone(659.25, 80, 0.28f),
            Tone(783.99, 90, 0.30f),
            Tone(1046.50, 190, 0.32f)
        )
    )

    fun playBossWin() = playSequence(
        listOf(
            Tone(523.25, 85, 0.30f),
            Tone(659.25, 85, 0.30f),
            Tone(783.99, 85, 0.30f),
            Tone(1046.50, 110, 0.32f),
            Tone(783.99, 80, 0.28f),
            Tone(1174.66, 260, 0.34f)
        )
    )

    fun playChest() = playSequence(
        listOf(
            Tone(659.25, 70, 0.26f),
            Tone(783.99, 70, 0.26f),
            Tone(987.77, 70, 0.28f),
            Tone(1318.51, 240, 0.32f)
        )
    )

    fun playMemoryNote(index: Int) {
        val freqs = listOf(440.0, 523.25, 659.25, 783.99, 880.0, 987.77)
        val f = freqs[index % freqs.size]
        playSequence(listOf(Tone(f, 110, 0.26f)))
    }

    private data class Tone(val freqHz: Double, val durationMs: Int, val volume: Float)

    private fun playSequence(tones: List<Tone>) {
        if (isMuted) return
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val totalSamples = tones.sumOf { (sampleRate * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@runCatching
                val pcm = ShortArray(totalSamples)
                var offset = 0
                for (tone in tones) {
                    val count = (sampleRate * tone.durationMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / sampleRate
                        val env = when {
                            i < count / 10 -> i.toFloat() / (count / 10f).coerceAtLeast(1f)
                            i > count * 7 / 10 -> (count - i).toFloat() / (count * 3f / 10f).coerceAtLeast(1f)
                            else -> 1f
                        }
                        val wave = sin(2.0 * PI * tone.freqHz * t)
                        pcm[offset + i] = (wave * env * tone.volume * Short.MAX_VALUE).toInt().toShort()
                    }
                    offset += count
                }
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val totalMs = tones.sumOf { it.durationMs } + 80L
                Thread.sleep(totalMs)
                track.stop()
                track.release()
            }
        }
    }
}
