package com.example

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Random

object SoundEffects {
    private val scope = CoroutineScope(Dispatchers.Default)
    var isSoundEnabled = true

    fun playSlingTwang() {
        if (!isSoundEnabled) return
        playTone(startFreq = 450f, endFreq = 180f, durationMs = 150, volume = 0.5f, type = WaveType.TRIANGLE)
    }

    fun playExplosion() {
        if (!isSoundEnabled) return
        playNoise(durationMs = 450, volume = 0.8f, lowPass = true)
    }

    fun playIceShatter() {
        if (!isSoundEnabled) return
        scope.launch {
            playTone(startFreq = 2200f, endFreq = 1500f, durationMs = 80, volume = 0.4f, type = WaveType.SINE)
            delay(40)
            playTone(startFreq = 1900f, endFreq = 1200f, durationMs = 80, volume = 0.3f, type = WaveType.SINE)
            delay(40)
            playTone(startFreq = 1700f, endFreq = 900f, durationMs = 100, volume = 0.2f, type = WaveType.SINE)
        }
    }

    fun playLightning() {
        if (!isSoundEnabled) return
        scope.launch {
            // Crack
            playTone(startFreq = 80f, endFreq = 400f, durationMs = 120, volume = 0.7f, type = WaveType.SAWTOOTH)
            // Rumble
            playNoise(durationMs = 300, volume = 0.6f, lowPass = false)
        }
    }

    fun playMeow() {
        if (!isSoundEnabled) return
        scope.launch {
            // "Me-"
            playTone(startFreq = 650f, endFreq = 850f, durationMs = 120, volume = 0.35f, type = WaveType.SINE)
            delay(100)
            // "-ow!"
            playTone(startFreq = 850f, endFreq = 500f, durationMs = 220, volume = 0.35f, type = WaveType.SINE)
        }
    }

    fun playRatSqueak() {
        if (!isSoundEnabled) return
        scope.launch {
            playTone(startFreq = 1600f, endFreq = 1900f, durationMs = 80, volume = 0.25f, type = WaveType.SINE)
            delay(50)
            playTone(startFreq = 1750f, endFreq = 2000f, durationMs = 80, volume = 0.20f, type = WaveType.SINE)
        }
    }

    fun playBlockHit() {
        if (!isSoundEnabled) return
        playTone(startFreq = 180f, endFreq = 90f, durationMs = 100, volume = 0.4f, type = WaveType.TRIANGLE)
    }

    fun playVictory() {
        if (!isSoundEnabled) return
        scope.launch {
            val arpeggio = listOf(261.63f, 329.63f, 392.00f, 523.25f, 659.25f) // C major chord
            for (freq in arpeggio) {
                playTone(startFreq = freq, endFreq = freq, durationMs = 150, volume = 0.3f, type = WaveType.SINE)
                delay(120)
            }
            playTone(startFreq = 523.25f, endFreq = 523.25f, durationMs = 400, volume = 0.4f, type = WaveType.SINE)
        }
    }

    fun playDefeat() {
        if (!isSoundEnabled) return
        scope.launch {
            playTone(startFreq = 293.66f, endFreq = 220.00f, durationMs = 200, volume = 0.3f, type = WaveType.TRIANGLE)
            delay(180)
            playTone(startFreq = 220.00f, endFreq = 146.83f, durationMs = 350, volume = 0.3f, type = WaveType.TRIANGLE)
        }
    }

    enum class WaveType {
        SINE, TRIANGLE, SAWTOOTH
    }

    private fun playTone(startFreq: Float, endFreq: Float, durationMs: Int, volume: Float, type: WaveType) {
        scope.launch {
            try {
                val sampleRate = 22050
                val numSamples = (sampleRate * (durationMs / 1000f)).toInt()
                val samples = ShortArray(numSamples)
                var currentPhase = 0.0

                for (i in 0 until numSamples) {
                    val progress = i.toFloat() / numSamples
                    val freq = startFreq + (endFreq - startFreq) * progress
                    
                    // Increment phase based on dynamic frequency
                    currentPhase += 2.0 * Math.PI * freq / sampleRate
                    
                    val value = when (type) {
                        WaveType.SINE -> Math.sin(currentPhase)
                        WaveType.TRIANGLE -> {
                            val normalized = (currentPhase % (2.0 * Math.PI)) / (2.0 * Math.PI)
                            if (normalized < 0.5) 4.0 * normalized - 1.0 else 3.0 - 4.0 * normalized
                        }
                        WaveType.SAWTOOTH -> {
                            val normalized = (currentPhase % (2.0 * Math.PI)) / (2.0 * Math.PI)
                            2.0 * normalized - 1.0
                        }
                    }

                    // Apply linear fade-out to prevent popping
                    val fade = if (progress > 0.8f) (1.0f - progress) / 0.2f else 1.0f
                    samples[i] = (value * Short.MAX_VALUE * volume * fade).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }

                val audioTrack = AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    numSamples * 2,
                    AudioTrack.MODE_STATIC
                )
                audioTrack.write(samples, 0, numSamples)
                audioTrack.play()
                delay(durationMs + 50L)
                audioTrack.release()
            } catch (e: Exception) {
                // Fail-safe
            }
        }
    }

    private fun playNoise(durationMs: Int, volume: Float, lowPass: Boolean) {
        scope.launch {
            try {
                val sampleRate = 22050
                val numSamples = (sampleRate * (durationMs / 1000f)).toInt()
                val samples = ShortArray(numSamples)
                val random = Random()
                var lastVal = 0f

                for (i in 0 until numSamples) {
                    val progress = i.toFloat() / numSamples
                    var noise = random.nextFloat() * 2f - 1f
                    
                    if (lowPass) {
                        // Apply simple single-pole IIR low-pass filter for brownian/explosion rumble rumble
                        noise = lastVal * 0.90f + noise * 0.10f
                        lastVal = noise
                    }

                    val fade = if (progress > 0.7f) (1.0f - progress) / 0.3f else 1.0f
                    samples[i] = (noise * Short.MAX_VALUE * volume * fade).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }

                val audioTrack = AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    numSamples * 2,
                    AudioTrack.MODE_STATIC
                )
                audioTrack.write(samples, 0, numSamples)
                audioTrack.play()
                delay(durationMs + 50L)
                audioTrack.release()
            } catch (e: Exception) {
                // Fail-safe
            }
        }
    }
}
