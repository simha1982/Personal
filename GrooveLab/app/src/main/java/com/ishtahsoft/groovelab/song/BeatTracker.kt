package com.ishtahsoft.groovelab.song

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt

/** Result of listening to a song: its tempo, where the beats fall, and how energetic each phrase is. */
data class BeatInfo(
    val bpm: Double,
    val firstBeatMs: Double,
    val phraseEnergy: List<Float>,   // one value per 8 beats, 0..1
) {
    val beatMs: Double get() = 60_000.0 / bpm
}

/**
 * Finds the beat in a song from its loudness over time (one value every [HOP_MS] ms). Pure Kotlin
 * so it can be unit-tested; [SongAnalyzer] feeds it from the decoded audio.
 */
object BeatTracker {
    const val HOP_MS = 10.0

    fun onsets(energy: FloatArray): FloatArray {
        val n = energy.size
        val log = FloatArray(n) { ln(1e-6f + energy[it]) }
        val flux = FloatArray(n) { i -> if (i == 0) 0f else max(0f, log[i] - log[i - 1]) }
        // Remove the local average so steady loud parts don't count as beats.
        val win = 25
        val out = FloatArray(n)
        var sum = 0f
        for (i in 0 until n) {
            sum += flux[i]
            if (i >= 2 * win + 1) sum -= flux[i - 2 * win - 1]
            val count = minOf(i + 1, 2 * win + 1)
            val centre = i - win
            if (centre >= 0) out[centre] = max(0f, flux[centre] - sum / count)
        }
        return out
    }

    /** Average onset strength on a grid of beats; [period] and [phase] are in hops. */
    private fun comb(onset: FloatArray, period: Double, phase: Double, limit: Int): Double {
        var s = 0.0; var k = 0
        var t = phase
        while (t < limit) {
            val i = t.roundToInt()
            if (i in onset.indices) {
                // Small window: tolerate one hop either way.
                s += max(onset[i].toDouble(), 0.6 * max(onset.getOrElse(i - 1) { 0f }, onset.getOrElse(i + 1) { 0f }).toDouble())
            }
            k++
            t += period
        }
        return if (k == 0) 0.0 else s / k
    }

    private fun bestPhase(onset: FloatArray, period: Double, limit: Int): Pair<Double, Double> {
        var best = 0.0; var bestPhase = 0.0
        var ph = 0.0
        while (ph < period) {
            val c = comb(onset, period, ph, limit)
            if (c > best) { best = c; bestPhase = ph }
            ph += 1.0
        }
        return best to bestPhase
    }

    fun track(energy: FloatArray): BeatInfo {
        val onset = onsets(energy)
        val n = onset.size
        val hopsPerMin = 60_000.0 / HOP_MS
        val searchLimit = minOf(n, (120_000 / HOP_MS).toInt())

        // 1. Coarse tempo search, gently preferring dance tempos around 115 BPM.
        var bestBpm = 110.0; var bestScore = -1.0
        var bpm = 70.0
        while (bpm <= 170.0) {
            val (score, _) = bestPhase(onset, hopsPerMin / bpm, searchLimit)
            val octaves = ln(bpm / 115.0) / ln(2.0)
            val weighted = score * exp(-0.5 * (octaves / 0.9) * (octaves / 0.9))
            if (weighted > bestScore) { bestScore = weighted; bestBpm = bpm }
            bpm += 0.5
        }
        // 2. Fine tempo over the whole song so the beat doesn't drift by the end.
        var fineBpm = bestBpm; var fineScore = -1.0; var finePhase = 0.0
        var f = bestBpm - 0.5
        while (f <= bestBpm + 0.5) {
            val (score, phase) = bestPhase(onset, hopsPerMin / f, n)
            if (score > fineScore) { fineScore = score; fineBpm = f; finePhase = phase }
            f += 0.02
        }
        val beatHops = hopsPerMin / fineBpm
        val firstBeatMs = finePhase * HOP_MS

        // 3. Energy of each 8-beat phrase, scaled 0..1.
        val phraseHops = beatHops * 8
        val raw = mutableListOf<Float>()
        var start = finePhase
        while (start + phraseHops <= energy.size) {
            var s = 0.0
            val a = start.toInt(); val b = (start + phraseHops).toInt()
            for (i in a until b) s += energy[i]
            raw += (s / (b - a)).toFloat()
            start += phraseHops
        }
        val sorted = raw.sorted()
        val lo = sorted.getOrElse((sorted.size * 0.1).toInt()) { 0f }
        val hi = sorted.getOrElse((sorted.size * 0.9).toInt()) { 1f }
        val norm = raw.map { if (hi > lo) ((it - lo) / (hi - lo)).coerceIn(0f, 1f) else 0.5f }
        return BeatInfo(fineBpm, firstBeatMs, norm)
    }
}
