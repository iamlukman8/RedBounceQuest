package com.redbounce.quest.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Every sound effect in the game. */
enum class Sfx(val volume: Float) {
    JUMP(0.55f), LAND(0.45f), COIN(0.5f), RING(0.6f), SPRING(0.6f), CHECKPOINT(0.6f),
    EXIT_OPEN(0.65f), ENTER_EXIT(0.6f), DEATH(0.7f), LEVEL_COMPLETE(0.75f), GAME_OVER(0.75f), CLICK(0.4f)
}

/**
 * A tiny retro synthesizer. It builds every sound effect and the background music
 * from square, triangle and noise waves, like old 8-bit consoles did, so the game
 * needs no audio files at all. Pure Kotlin: no Android code here.
 */
object SoundSynth {
    const val SAMPLE_RATE = 22050

    private enum class Wave { SQUARE, TRIANGLE, SINE, NOISE }

    // ------------------------------------------------------------------ sound effects

    fun render(sfx: Sfx): ShortArray {
        val b = Builder()
        when (sfx) {
            Sfx.JUMP -> b.tone(0.13f, 260f, 640f, Wave.SQUARE, 0.5f, duty = 0.25f)
            Sfx.LAND -> b.tone(0.07f, 160f, 70f, Wave.NOISE, 0.35f)
            Sfx.COIN -> {
                b.tone(0.06f, note(83), note(83), Wave.SQUARE, 0.4f, duty = 0.5f, decay = false)
                b.tone(0.22f, note(88), note(88), Wave.SQUARE, 0.4f, duty = 0.5f)
            }
            Sfx.RING -> for ((i, n) in listOf(84, 88, 91, 96).withIndex()) {
                b.tone(if (i == 3) 0.22f else 0.055f, note(n), note(n), Wave.SQUARE, 0.38f, duty = 0.25f, decay = i == 3)
            }
            Sfx.SPRING -> b.tone(0.32f, 180f, 1100f, Wave.TRIANGLE, 0.7f, vibrato = 18f)
            Sfx.CHECKPOINT -> for (n in listOf(79, 84, 88)) b.tone(0.09f, note(n), note(n), Wave.SQUARE, 0.35f, duty = 0.5f)
            Sfx.EXIT_OPEN -> for (n in listOf(72, 76, 79, 84, 88, 91)) b.tone(0.07f, note(n), note(n), Wave.TRIANGLE, 0.6f)
            Sfx.ENTER_EXIT -> b.tone(0.45f, 300f, 1500f, Wave.SQUARE, 0.35f, duty = 0.125f, vibrato = 12f)
            Sfx.DEATH -> {
                b.tone(0.08f, note(76), note(76), Wave.SQUARE, 0.4f, decay = false)
                b.tone(0.5f, 620f, 90f, Wave.SQUARE, 0.4f, duty = 0.5f, vibrato = 9f)
                b.mixNoise(0f, 0.25f, 0.25f)
            }
            Sfx.LEVEL_COMPLETE -> {
                for (n in listOf(72, 76, 79, 84)) b.tone(0.11f, note(n), note(n), Wave.SQUARE, 0.35f, duty = 0.25f)
                b.tone(0.1f, note(79), note(79), Wave.SQUARE, 0.35f, duty = 0.25f)
                b.tone(0.5f, note(84), note(84), Wave.SQUARE, 0.4f, duty = 0.25f, vibrato = 6f)
            }
            Sfx.GAME_OVER -> {
                for (n in listOf(72, 67, 64)) b.tone(0.22f, note(n), note(n), Wave.TRIANGLE, 0.7f)
                b.tone(0.7f, note(60), note(55), Wave.TRIANGLE, 0.7f, vibrato = 5f)
            }
            Sfx.CLICK -> b.tone(0.035f, 1200f, 900f, Wave.SQUARE, 0.3f, duty = 0.5f)
        }
        return b.toPcm()
    }

    // ------------------------------------------------------------------ background music

    private const val STEP = 0.2f   // one eighth note at 150 BPM

    // Melody, one entry per eighth note. A number is a MIDI note, 0 holds the previous note, -1 is a rest.
    private val MELODY = intArrayOf(
        72, 0, 76, 0, 79, 0, 76, 0,
        74, 0, 79, 0, 83, 0, 79, 0,
        76, 0, 81, 79, 77, 0, 76, 0,
        77, 0, 74, 0, 79, 0, 0, -1,
        84, 0, 83, 81, 79, 0, 76, 0,
        77, 0, 81, 0, 84, 0, 81, 0,
        83, 81, 79, 77, 76, 0, 74, 0,
        72, 0, 79, 0, 72, 0, 0, -1,
    )

    // Bass line, one entry per quarter note.
    private val BASS = intArrayOf(
        48, 55, 48, 55,  43, 50, 43, 50,  45, 52, 45, 52,  41, 48, 43, 50,
        48, 55, 48, 55,  41, 48, 41, 48,  43, 50, 43, 50,  48, 55, 48, 43,
    )

    fun renderMusic(): ShortArray {
        val total = (MELODY.size * STEP * SAMPLE_RATE).toInt()
        val mix = FloatArray(total)

        // Lead voice
        var i = 0
        while (i < MELODY.size) {
            val n = MELODY[i]
            if (n <= 0) { i++; continue }
            var len = 1
            while (i + len < MELODY.size && MELODY[i + len] == 0) len++
            addNote(mix, (i * STEP * SAMPLE_RATE).toInt(), len * STEP * 0.92f, note(n), Wave.SQUARE, 0.16f, 0.25f)
            // quiet echo an octave down gives a fuller sound
            addNote(mix, (i * STEP * SAMPLE_RATE).toInt(), len * STEP * 0.92f, note(n - 12), Wave.TRIANGLE, 0.08f, 0.5f)
            i += len
        }
        // Bass voice
        for ((q, n) in BASS.withIndex()) {
            addNote(mix, (q * 2 * STEP * SAMPLE_RATE).toInt(), 2 * STEP * 0.85f, note(n), Wave.TRIANGLE, 0.32f, 0.5f)
        }
        // Hi-hat on the off-beats
        val rnd = Random(7)
        for (s in MELODY.indices) {
            if (s % 2 == 1) {
                val start = (s * STEP * SAMPLE_RATE).toInt()
                val len = (0.03f * SAMPLE_RATE).toInt()
                for (k in 0 until len) {
                    if (start + k >= total) break
                    mix[start + k] += (rnd.nextFloat() * 2f - 1f) * 0.05f * (1f - k.toFloat() / len)
                }
            }
        }
        return toPcm(mix)
    }

    private fun addNote(out: FloatArray, start: Int, seconds: Float, freq: Float, wave: Wave, volume: Float, duty: Float) {
        val len = (seconds * SAMPLE_RATE).toInt()
        var phase = 0f
        val attack = (0.005f * SAMPLE_RATE).toInt()
        val release = (0.03f * SAMPLE_RATE).toInt()
        for (k in 0 until len) {
            val idx = start + k
            if (idx >= out.size) break
            val env = when {
                k < attack -> k.toFloat() / attack
                k > len - release -> (len - k).toFloat() / release
                else -> 0.75f + 0.25f * exp(-k / (0.08f * SAMPLE_RATE))
            }
            out[idx] += oscillator(wave, phase, duty, null) * volume * env
            phase = (phase + freq / SAMPLE_RATE) % 1f
        }
    }

    // ------------------------------------------------------------------ helpers

    private fun note(midi: Int): Float = 440f * 2f.pow((midi - 69) / 12f)

    private fun oscillator(wave: Wave, phase: Float, duty: Float, rnd: Random?): Float = when (wave) {
        Wave.SQUARE -> if (phase < duty) 1f else -1f
        Wave.TRIANGLE -> 4f * abs(phase - 0.5f) - 1f
        Wave.SINE -> sin(2f * PI.toFloat() * phase)
        Wave.NOISE -> (rnd ?: Random.Default).nextFloat() * 2f - 1f
    }

    private class Builder {
        private val samples = ArrayList<Float>()
        private val rnd = Random(42)

        /** Appends a tone that slides from [f0] to [f1] Hz. */
        fun tone(
            seconds: Float, f0: Float, f1: Float, wave: Wave, volume: Float,
            duty: Float = 0.5f, decay: Boolean = true, vibrato: Float = 0f,
        ) {
            val len = (seconds * SAMPLE_RATE).toInt()
            var phase = 0f
            var noiseHold = 0f
            var noiseCounter = 0f
            val attack = (0.003f * SAMPLE_RATE).toInt().coerceAtLeast(1)
            for (k in 0 until len) {
                val t = k.toFloat() / len
                var f = f0 + (f1 - f0) * t
                if (vibrato > 0f) f *= 1f + 0.03f * sin(2f * PI.toFloat() * vibrato * k / SAMPLE_RATE)
                val env = (if (k < attack) k.toFloat() / attack else 1f) * (if (decay) (1f - t) * (1f - t) * 0.8f + 0.2f * (1f - t) else 1f - 0.15f * t)
                val v = if (wave == Wave.NOISE) {
                    // "pitched" noise: hold each random value for a while, lower f = rougher
                    noiseCounter += f / SAMPLE_RATE
                    if (noiseCounter >= 1f) { noiseCounter -= 1f; noiseHold = rnd.nextFloat() * 2f - 1f }
                    noiseHold
                } else oscillator(wave, phase, duty, rnd)
                samples += v * volume * env
                phase = (phase + f / SAMPLE_RATE) % 1f
            }
        }

        /** Mixes a burst of noise on top of what is already there, starting at [startSec]. */
        fun mixNoise(startSec: Float, seconds: Float, volume: Float) {
            val start = (startSec * SAMPLE_RATE).toInt()
            val len = (seconds * SAMPLE_RATE).toInt()
            for (k in 0 until len) {
                val idx = start + k
                val v = (rnd.nextFloat() * 2f - 1f) * volume * (1f - k.toFloat() / len)
                if (idx < samples.size) samples[idx] = samples[idx] + v else samples += v
            }
        }

        fun toPcm(): ShortArray = toPcm(samples.toFloatArray())
    }

    private fun toPcm(mix: FloatArray): ShortArray {
        // Short fade-out avoids clicks.
        val fade = minOf(mix.size, (0.004f * SAMPLE_RATE).toInt())
        for (k in 0 until fade) mix[mix.size - 1 - k] *= k.toFloat() / fade
        return ShortArray(mix.size) { (mix[it].coerceIn(-1f, 1f) * 30000f).toInt().toShort() }
    }

    /** Wraps 16-bit mono samples in a standard .wav file. */
    fun toWav(pcm: ShortArray): ByteArray {
        val dataLen = pcm.size * 2
        val out = ByteArray(44 + dataLen)
        fun str(at: Int, s: String) { for (k in s.indices) out[at + k] = s[k].code.toByte() }
        fun int32(at: Int, v: Int) { for (k in 0..3) out[at + k] = (v shr (8 * k)).toByte() }
        fun int16(at: Int, v: Int) { out[at] = v.toByte(); out[at + 1] = (v shr 8).toByte() }
        str(0, "RIFF"); int32(4, 36 + dataLen); str(8, "WAVE")
        str(12, "fmt "); int32(16, 16); int16(20, 1); int16(22, 1)
        int32(24, SAMPLE_RATE); int32(28, SAMPLE_RATE * 2); int16(32, 2); int16(34, 16)
        str(36, "data"); int32(40, dataLen)
        var o = 44
        for (s in pcm) { int16(o, s.toInt()); o += 2 }
        return out
    }
}
