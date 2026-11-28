package com.teslaflyingsim.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class SoundSynthesizer {
    @Volatile private var running = false
    @Volatile private var paused = false
    @Volatile private var audioEnabled = true
    @Volatile private var masterVolume = 0.78f

    @Volatile private var speedKmh = 0f
    @Volatile private var isFlying = false
    @Volatile private var engineOn = true
    @Volatile private var hornActive = false
    @Volatile private var braking = false
    @Volatile private var chimeTimer = 0f
    @Volatile private var chimeFreq = 660f

    private var audioThread: Thread? = null
    private var track: AudioTrack? = null

    fun start() {
        if (running) return
        running = true
        audioThread = thread(start = true, isDaemon = true, name = "TeslaAudioSynth") {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(1024)

            val audioTrack = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBuf * 2)
                    .build()
            } catch (_: Throwable) {
                running = false
                return@thread
            }

            track = audioTrack
            try {
                audioTrack.play()
            } catch (_: Throwable) {
                running = false
                return@thread
            }

            val chunkSamples = 512
            val buffer = ShortArray(chunkSamples)
            var motorPhase = 0.0
            var turbinePhase = 0.0
            var hornPhaseA = 0.0
            var hornPhaseB = 0.0
            var chimePhase = 0.0
            var noiseSeed = 1234567

            val twoPi = 2.0 * PI
            val dt = 1.0 / sampleRate

            while (running) {
                if (paused || !audioEnabled || masterVolume <= 0.01f) {
                    try {
                        if (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            audioTrack.pause()
                            audioTrack.flush()
                        }
                        Thread.sleep(60)
                    } catch (_: Throwable) {
                        break
                    }
                    continue
                }
                if (audioTrack.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    try {
                        audioTrack.play()
                    } catch (_: Throwable) {
                        break
                    }
                }

                val vol = masterVolume.toDouble()
                val spd = speedKmh.toDouble()
                val motorFreq = 70.0 + spd * 1.45
                val motorGain = if (engineOn) (0.04 + (spd / 220.0).coerceIn(0.0, 0.12)) else 0.0
                val turbineGain = if (isFlying && engineOn) (0.06 + (spd / 280.0).coerceIn(0.0, 0.14)) else 0.0
                val hornGain = if (hornActive) 0.24 else 0.0
                val brakeGain = if (braking && !isFlying && spd > 18.0) 0.06 else 0.0

                for (i in 0 until chunkSamples) {
                    var sample = 0.0

                    if (motorGain > 0.0) {
                        motorPhase += twoPi * motorFreq * dt
                        if (motorPhase > twoPi) motorPhase -= twoPi
                        sample += (sin(motorPhase) + 0.35 * sin(motorPhase * 2.0)) * motorGain
                    }

                    if (turbineGain > 0.0) {
                        turbinePhase += twoPi * (160.0 + spd * 1.1) * dt
                        if (turbinePhase > twoPi) turbinePhase -= twoPi
                        noiseSeed = (noiseSeed * 1664525 + 1013904223)
                        val white = ((noiseSeed ushr 16) and 0xFFFF) / 32768.0 - 1.0
                        sample += (sin(turbinePhase) * 0.55 + white * 0.45) * turbineGain
                    }

                    if (hornGain > 0.0) {
                        hornPhaseA += twoPi * 400.0 * dt
                        hornPhaseB += twoPi * 500.0 * dt
                        if (hornPhaseA > twoPi) hornPhaseA -= twoPi
                        if (hornPhaseB > twoPi) hornPhaseB -= twoPi
                        sample += (sin(hornPhaseA) + sin(hornPhaseB)) * 0.5 * hornGain
                    }

                    if (brakeGain > 0.0) {
                        noiseSeed = (noiseSeed * 1664525 + 1013904223)
                        val white = ((noiseSeed ushr 16) and 0xFFFF) / 32768.0 - 1.0
                        sample += white * brakeGain
                    }

                    if (chimeTimer > 0f) {
                        chimePhase += twoPi * chimeFreq.toDouble() * dt
                        if (chimePhase > twoPi) chimePhase -= twoPi
                        sample += sin(chimePhase) * 0.16 * (chimeTimer / 0.18f).coerceIn(0f, 1f)
                        chimeTimer = (chimeTimer - dt.toFloat()).coerceAtLeast(0f)
                    }

                    val clamped = (sample * vol).coerceIn(-0.95, 0.95)
                    buffer[i] = (clamped * 32767.0).toInt().toShort()
                }

                try {
                    audioTrack.write(buffer, 0, chunkSamples)
                } catch (_: Throwable) {
                    break
                }
            }

            try {
                audioTrack.stop()
                audioTrack.release()
            } catch (_: Throwable) {
            }
            track = null
        }
    }

    fun updateState(
        speedKmh: Float,
        isFlying: Boolean,
        engineOn: Boolean,
        hornActive: Boolean,
        braking: Boolean,
    ) {
        this.speedKmh = abs(speedKmh)
        this.isFlying = isFlying
        this.engineOn = engineOn
        this.hornActive = hornActive
        this.braking = braking
    }

    fun setAudioConfig(enabled: Boolean, volume: Float) {
        audioEnabled = enabled
        masterVolume = volume.coerceIn(0f, 1f)
    }

    fun playChime(high: Boolean = true) {
        chimeFreq = if (high) 780f else 480f
        chimeTimer = 0.18f
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun stop() {
        running = false
        audioThread?.interrupt()
        audioThread = null
    }
}
