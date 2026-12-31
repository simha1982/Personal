package com.ishtahsoft.groovelab.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Makes one bar (4 beats) of drum beat as 16-bit PCM. Everything is synthesised here, so the
 * app needs no music files and no licences.
 */
object BeatSynth {
    const val RATE = 44100

    enum class Style(val label: String) { POP("Pop"), HIPHOP("Hip-hop"), DHOL("Dhol"), CLASSICAL("Mridangam") }

    fun samplesPerBeat(bpm: Int): Int = RATE * 60 / bpm

    fun bar(bpm: Int, style: Style): ShortArray {
        val spb = samplesPerBeat(bpm)
        val out = FloatArray(spb * 4)
        val rnd = Random(7)
        val eighth = spb / 2
        val sixteenth = spb / 4

        fun add(at: Int, sound: FloatArray, gain: Float) {
            for (i in sound.indices) {
                val j = at + i
                if (j >= out.size) break
                out[j] += sound[i] * gain
            }
        }

        val kick = kick()
        val snare = snare(rnd)
        val hat = hat(rnd)
        val clap = clap(rnd)
        val tom = tom()
        val ki = ki(rnd)

        when (style) {
            Style.POP -> {
                for (b in 0 until 4) add(b * spb, kick, 0.9f)
                add(spb, snare, 0.6f); add(3 * spb, snare, 0.6f)
                add(spb, clap, 0.35f); add(3 * spb, clap, 0.35f)
                for (e in 0 until 8) add(e * eighth, hat, if (e % 2 == 1) 0.35f else 0.2f)
            }
            Style.HIPHOP -> {
                add(0, kick, 1f); add(spb + eighth + sixteenth, kick, 0.7f); add(2 * spb + eighth, kick, 0.9f)
                add(spb, snare, 0.7f); add(3 * spb, snare, 0.7f)
                for (s in 0 until 16) if (s % 2 == 0 || s == 7 || s == 15) add(s * sixteenth, hat, 0.22f)
            }
            Style.DHOL -> {
                // Bhangra-style "chaal": a low boom and a high slap in a skipping rhythm.
                for (b in 0 until 4) {
                    add(b * spb, tom, 0.9f)
                    add(b * spb + eighth + sixteenth, tom, 0.55f)
                    add(b * spb + eighth, clap, if (b % 2 == 1) 0.45f else 0.25f)
                }
                for (e in 0 until 8) add(e * eighth, hat, 0.12f)
            }
            Style.CLASSICAL -> {
                // "Tha ka dhi mi" on the four beats: deep stroke, light strokes, and a tala clap on 1.
                add(0, tom, 1f); add(0, clap, 0.2f)
                add(eighth, ki, 0.35f)
                add(spb, ki, 0.6f); add(spb + eighth, ki, 0.3f)
                add(2 * spb, tom, 0.75f); add(2 * spb + sixteenth * 3, ki, 0.3f)
                add(3 * spb, ki, 0.6f); add(3 * spb + eighth, tom, 0.5f)
            }
        }
        // Soft clip and convert.
        return ShortArray(out.size) { i ->
            val v = out[i]
            val c = v / (1f + kotlin.math.abs(v))
            (c * 32000f).toInt().toShort()
        }
    }

    private fun env(n: Int, decay: Float, f: (Int, Float) -> Float): FloatArray =
        FloatArray(n) { i -> val t = i.toFloat() / RATE; f(i, t) * exp(-t / decay) }

    private fun kick(): FloatArray {
        var phase = 0.0
        return env((RATE * 0.3).toInt(), 0.09f) { _, t ->
            val freq = 50 + 110 * exp(-t / 0.03)
            phase += 2 * PI * freq / RATE
            sin(phase).toFloat()
        }
    }

    private fun tom(): FloatArray {
        var phase = 0.0
        return env((RATE * 0.35).toInt(), 0.12f) { _, t ->
            val freq = 75 + 60 * exp(-t / 0.05)
            phase += 2 * PI * freq / RATE
            sin(phase).toFloat()
        }
    }

    private fun ki(rnd: Random): FloatArray {
        var phase = 0.0
        return env((RATE * 0.12).toInt(), 0.035f) { _, _ ->
            phase += 2 * PI * 420 / RATE
            sin(phase).toFloat() * 0.8f + (rnd.nextFloat() * 2 - 1) * 0.25f
        }
    }

    private fun snare(rnd: Random) = env((RATE * 0.2).toInt(), 0.05f) { _, t ->
        (rnd.nextFloat() * 2 - 1) * 0.7f + sin(2 * PI * 185 * t).toFloat() * 0.4f
    }

    private fun clap(rnd: Random) = env((RATE * 0.15).toInt(), 0.03f) { i, _ ->
        // A few quick bursts make it sound like hands rather than a single hit.
        val burst = if (i < RATE * 0.03 && (i / (RATE / 100)) % 2 == 1) 0.3f else 1f
        (rnd.nextFloat() * 2 - 1) * burst
    }

    private fun hat(rnd: Random): FloatArray {
        var prev = 0f
        return env((RATE * 0.05).toInt(), 0.012f) { _, _ ->
            val n = rnd.nextFloat() * 2 - 1
            val hp = n - prev   // crude high-pass so it sounds bright
            prev = n
            hp * 0.6f
        }
    }
}
