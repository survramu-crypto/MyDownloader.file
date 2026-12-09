package com.mydownloader.app.core

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object StartupSoundPlayer {

    suspend fun playStartupChime() = withContext(Dispatchers.Default) {
        runCatching {
            val sampleRate = 44100
            val durationSec = 1.9
            val numSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(numSamples)

            // Soft layered ambient chord (C5, G5, B5, D6) with gentle staggered shimmer
            val notes = listOf(
                Triple(523.25, 0.00, 0.34),
                Triple(659.25, 0.12, 0.28),
                Triple(783.99, 0.24, 0.24),
                Triple(1046.50, 0.38, 0.18)
            )

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                var sample = 0.0
                for ((freq, startSec, amp) in notes) {
                    if (t >= startSec) {
                        val dt = t - startSec
                        val attack = (dt / 0.09).coerceIn(0.0, 1.0)
                        val decay = exp(-dt * 2.4)
                        val wave = sin(2.0 * PI * freq * dt) + 0.22 * sin(2.0 * PI * (freq * 2.0) * dt)
                        sample += wave * amp * attack * decay
                    }
                }
                val masterFadeOut = ((durationSec - t) / 0.25).coerceIn(0.0, 1.0)
                val clamped = (sample * masterFadeOut * 0.45).coerceIn(-0.95, 0.95)
                pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            delay(1950)
            track.stop()
            track.release()
        }
    }
}
