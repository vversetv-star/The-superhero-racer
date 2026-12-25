package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Unified real-time software audio mixer using a single MODE_STREAM AudioTrack.
 * Delivers:
 *  - Continuous heroic cinematic superhero Background Music (BGM)
 *  - Reactive vehicle engine rumble modulated by speed/RPM
 *  - Zero-latency polyphonic SFX (blasts, waves, jumps, web zip, sword, collisions, chimes)
 */
class SoundEngine {
    @Volatile var enabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                for (i in voiceSlots.indices) voiceSlots[i] = null
                engineRpm = 0f
            }
        }

    @Volatile var musicEnabled: Boolean = true
    @Volatile var engineRpm: Float = 0f      // 0f = off, 0.08..1f = active car/bike RPM
    @Volatile var actionIntensity: Float = 0f // 0 = menu/calm, 1 = driving/flying/combat

    private val sampleRate = 22050
    private val chunkSize = 512

    private class SfxVoice(
        val samples: FloatArray,
        var pos: Int = 0,
    )

    private val voiceSlots = arrayOfNulls<SfxVoice>(8)
    private val nextVoiceSlot = AtomicInteger(0)
    private var thread: Thread? = null
    @Volatile private var running = false
    @Volatile private var paused = false

    // Pre-synthesized crisp SFX buffers for instant zero-allocation playback
    private val sfxBlast = makeToneSweep(980f, 160f, 0.24f, 0.42f, harmonic = true)
    private val sfxWave = makeToneSweep(360f, 52f, 0.58f, 0.48f, harmonic = true)
    private val sfxJump = makeToneSweep(165f, 480f, 0.17f, 0.30f)
    private val sfxWebZip = makeNoiseBurst(0.19f, 0.34f, 1650f)
    private val sfxSword = makeNoiseBurst(0.16f, 0.36f, 2400f)
    private val sfxShield = makeToneSweep(280f, 760f, 0.26f, 0.32f, harmonic = true)
    private val sfxFlight = makeToneSweep(190f, 560f, 0.32f, 0.34f, harmonic = true)
    private val sfxDoor = makeToneSweep(125f, 62f, 0.14f, 0.38f)
    private val sfxCollision = makeNoiseBurst(0.22f, 0.46f, 420f)
    private val sfxCheckpoint = makeChime(floatArrayOf(523.25f, 659.25f, 783.99f), 0.11f, 0.34f)
    private val sfxMissionComplete = makeChime(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.16f, 0.40f)
    private val sfxClick = makeToneSweep(620f, 880f, 0.055f, 0.20f)

    // Cinematic superhero BGM progression: Am - F - C - G (freqs in Hz)
    private val bassRoots = floatArrayOf(55.0f, 43.65f, 65.41f, 49.0f)
    private val padChords = arrayOf(
        floatArrayOf(220.0f, 261.63f, 329.63f), // Am
        floatArrayOf(174.61f, 220.0f, 261.63f), // F
        floatArrayOf(196.0f, 261.63f, 329.63f), // C
        floatArrayOf(196.0f, 246.94f, 293.66f), // G
    )
    private val arpNotes = arrayOf(
        floatArrayOf(220f, 329.63f, 440f, 329.63f, 523.25f, 440f, 329.63f, 261.63f),
        floatArrayOf(174.61f, 261.63f, 349.23f, 261.63f, 440f, 349.23f, 261.63f, 220f),
        floatArrayOf(261.63f, 329.63f, 392f, 523.25f, 392f, 329.63f, 261.63f, 329.63f),
        floatArrayOf(196f, 246.94f, 293.66f, 392f, 493.88f, 392f, 293.66f, 246.94f),
    )

    fun start() {
        if (running) {
            paused = false
            return
        }
        running = true
        paused = false
        thread = Thread({ mixerLoop() }, "JNSP-AudioMixer").also { it.start() }
    }

    fun pause() {
        paused = true
        engineRpm = 0f
    }

    fun resume() {
        paused = false
        if (!running) start()
    }

    fun stop() {
        running = false
        thread?.interrupt()
        thread = null
        for (i in voiceSlots.indices) voiceSlots[i] = null
    }

    fun playEnergyBlast() = trigger(sfxBlast)
    fun playEnergyWave() = trigger(sfxWave)
    fun playJump() = trigger(sfxJump)
    fun playWebZip() = trigger(sfxWebZip)
    fun playSwordSlash() = trigger(sfxSword)
    fun playShieldToggle() = trigger(sfxShield)
    fun playFlightToggle() = trigger(sfxFlight)
    fun playVehicleDoor() = trigger(sfxDoor)
    fun playCollision() = trigger(sfxCollision)
    fun playCheckpoint() = trigger(sfxCheckpoint)
    fun playMissionComplete() = trigger(sfxMissionComplete)
    fun playUiClick() = trigger(sfxClick)

    private fun trigger(buf: FloatArray) {
        if (!enabled || paused) return
        val slot = (nextVoiceSlot.getAndIncrement() and 0x7FFFFFFF) % voiceSlots.size
        voiceSlots[slot] = SfxVoice(buf)
    }

    private fun mixerLoop() {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        } catch (_: Throwable) {
        }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(chunkSize * 4)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            running = false
            return
        }

        val pcm = ShortArray(chunkSize)
        var musicSample = 0L
        val samplesPerBar = (sampleRate * 2.0).toInt() // 120 BPM, 4 beats per bar
        val samplesPerStep = samplesPerBar / 8
        val samplesPerBeat = samplesPerBar / 4

        var bassPhase = 0.0
        var padPhase0 = 0.0
        var padPhase1 = 0.0
        var padPhase2 = 0.0
        var arpPhase = 0.0
        var engPhase = 0.0
        var smoothRpm = 0f

        try {
            track.play()
            while (running) {
                if (paused || !enabled) {
                    pcm.fill(0)
                    track.write(pcm, 0, chunkSize)
                    Thread.sleep(25)
                    continue
                }

                val intensity = actionIntensity
                val targetRpm = engineRpm

                for (i in 0 until chunkSize) {
                    var mix = 0f

                    // --- 1. Continuous Cinematic Superhero BGM ---
                    if (musicEnabled) {
                        val barIdx = ((musicSample / samplesPerBar) % 4).toInt()
                        val inBar = (musicSample % samplesPerBar).toInt()
                        val stepIdx = (inBar / samplesPerStep) % 8
                        val inStep = inBar % samplesPerStep
                        val stepT = inStep.toFloat() / samplesPerStep
                        val inBeat = inBar % samplesPerBeat
                        val beatT = inBeat.toFloat() / samplesPerBeat

                        // Warm deep bass pulse
                        val root = bassRoots[barIdx]
                        bassPhase += 2.0 * PI * root / sampleRate
                        val bassEnv = 0.35f + 0.65f * exp(-beatT * 4.5f)
                        val bass = (sin(bassPhase) * 0.72 + sin(bassPhase * 2.0) * 0.28).toFloat() * bassEnv * (0.14f + intensity * 0.05f)

                        // Heroic synth pad chord
                        val chord = padChords[barIdx]
                        padPhase0 += 2.0 * PI * chord[0] / sampleRate
                        padPhase1 += 2.0 * PI * chord[1] / sampleRate
                        padPhase2 += 2.0 * PI * chord[2] / sampleRate
                        val pad = ((sin(padPhase0) + sin(padPhase1) + sin(padPhase2)) * 0.33f).toFloat() * 0.065f

                        // Driving arpeggio lead
                        val arpFreq = arpNotes[barIdx][stepIdx]
                        arpPhase += 2.0 * PI * arpFreq / sampleRate
                        val arpEnv = exp(-stepT * 5.2f)
                        val arp = sin(arpPhase).toFloat() * arpEnv * (0.045f + intensity * 0.055f)

                        // Punchy kick drum on beats
                        var kick = 0f
                        if (beatT < 0.28f) {
                            val kEnv = exp(-beatT * 18f)
                            val kFreq = 46f + 110f * exp(-beatT * 24f)
                            kick = sin(2.0 * PI * kFreq * (inBeat.toDouble() / sampleRate)).toFloat() * kEnv * (0.14f + intensity * 0.10f)
                        }

                        // Subtle crisp hi-hat on off-steps during action
                        var hat = 0f
                        if (intensity > 0.15f && stepT < 0.12f && stepIdx % 2 == 1) {
                            hat = (Random.nextFloat() * 2f - 1f) * exp(-stepT * 38f) * 0.045f * intensity
                        }

                        mix += bass + pad + arp + kick + hat
                        musicSample++
                    }

                    // --- 2. Reactive Vehicle Engine Rumble ---
                    smoothRpm += (targetRpm - smoothRpm) * 0.004f
                    if (smoothRpm > 0.02f) {
                        val engFreq = 48f + smoothRpm * 135f
                        engPhase += 2.0 * PI * engFreq / sampleRate
                        val rumble = (sin(engPhase) * 0.55 + sin(engPhase * 2.0) * 0.30 + sin(engPhase * 3.0) * 0.15).toFloat()
                        mix += rumble * (0.09f + smoothRpm * 0.10f)
                    }

                    // --- 3. Polyphonic Zero-Allocation SFX Voices ---
                    for (slotIdx in voiceSlots.indices) {
                        val v = voiceSlots[slotIdx] ?: continue
                        val idx = v.pos
                        if (idx < v.samples.size) {
                            mix += v.samples[idx]
                            v.pos = idx + 1
                        } else {
                            voiceSlots[slotIdx] = null
                        }
                    }

                    // Soft limiter keeps sound rich, loud, and distortion-free
                    val limited = tanh(mix.toDouble() * 1.15).toFloat()
                    pcm[i] = (limited * 30000f).toInt().coerceIn(-32767, 32767).toShort()
                }
                track.write(pcm, 0, chunkSize)
            }
        } catch (_: InterruptedException) {
        } catch (_: Throwable) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
            running = false
        }
    }

    private fun makeToneSweep(startHz: Float, endHz: Float, durSec: Float, vol: Float, harmonic: Boolean = false): FloatArray {
        val count = (sampleRate * durSec).toInt()
        val buf = FloatArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 4.2f)
            var s = sin(phase).toFloat()
            if (harmonic) s = s * 0.65f + sin(phase * 1.98).toFloat() * 0.35f
            buf[i] = s * env * vol
        }
        return buf
    }

    private fun makeNoiseBurst(durSec: Float, vol: Float, filterHz: Float): FloatArray {
        val count = (sampleRate * durSec).toInt()
        val buf = FloatArray(count)
        val alpha = (filterHz / sampleRate).coerceIn(0.05f, 0.85f)
        var prev = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val white = Random.nextFloat() * 2f - 1f
            prev += alpha * (white - prev)
            buf[i] = prev * (1f - t) * exp(-t * 3.0f) * vol
        }
        return buf
    }

    private fun makeChime(notes: FloatArray, noteDur: Float, vol: Float): FloatArray {
        val perNote = (sampleRate * noteDur).toInt()
        val buf = FloatArray(perNote * notes.size)
        notes.forEachIndexed { idx, freq ->
            var phase = 0.0
            for (i in 0 until perNote) {
                val t = i.toFloat() / perNote
                phase += 2.0 * PI * freq / sampleRate
                val env = exp(-t * 3.5f)
                buf[idx * perNote + i] = ((sin(phase) * 0.72 + sin(phase * 2.0) * 0.28).toFloat()) * env * vol
            }
        }
        return buf
    }
}
