package com.ishtahsoft.groovelab.coach

import com.ishtahsoft.groovelab.dance.Pose
import kotlin.math.abs
import kotlin.math.roundToInt

/** One camera frame of a practice: where the dancer's body was, at which beat. Kept in memory only. */
data class RecFrame(val beat: Float, val seen: SeenAngles, val points: List<Point>, val aspect: Float)

/** Records the dancer's body lines (not the video) during a camera practice. */
class PracticeRecorder {
    val frames = mutableListOf<RecFrame>()
    fun add(beat: Float, seen: SeenAngles, points: List<Point>, aspect: Float) {
        if (frames.size < MAX) frames += RecFrame(beat, seen, REPLAY.map { points.getOrElse(it) { Point(0f, 0f, 0f) } }, aspect)
    }
    fun reset() = frames.clear()

    companion object {
        private const val MAX = 12_000
        /** MediaPipe points kept for the replay: nose, shoulders, elbows, wrists, hips, knees, ankles. */
        val REPLAY = listOf(0, 11, 12, 13, 14, 15, 16, 23, 24, 25, 26, 27, 28)
    }
}

data class MoveResult(val name: String, val score: Float, val tip: String?)

data class Report(
    val score: Float,
    val stars: Int,
    val offsetMs: Int,                 // + = late, - = early
    val limbAccuracy: Map<Limb, Float>,
    val moves: List<MoveResult>,
    val firstHalf: Float,
    val secondHalf: Float,
    val lines: List<String>,           // kid-friendly findings, most useful first
)

/**
 * Studies a whole practice after it ends, using the pose AI's body lines: overall mark, whether the
 * dancer was early or late to the beat, which arms and legs were right, which moves need work,
 * and whether they got better or more tired. Runs on the phone.
 */
object PerformanceAnalyzer {
    private const val MIN_FRAMES = 20

    fun analyze(
        frames: List<RecFrame>,
        targetAt: (Float) -> Pose,       // the (mirrored) pose the dancer should copy at a beat
        moveAt: (Float) -> String?,      // the move name at a beat
        bpm: Int,
    ): Report? {
        if (frames.size < MIN_FRAMES) return null

        fun avgAt(shift: Float): Float {
            var sum = 0f; var n = 0
            for (f in frames) { val c = PoseCoach.check(targetAt(f.beat - shift), f.seen) ?: continue; sum += c.score; n++ }
            return if (n == 0) 0f else sum / n
        }
        // Timing: which shift makes the dancer match best? (+ = dancer matches an earlier pose = late)
        val onBeat = avgAt(0f)
        var bestShift = 0f; var bestScore = onBeat
        var s = -0.5f
        while (s <= 0.5001f) { val v = avgAt(s); if (v > bestScore + 1e-4f) { bestScore = v; bestShift = s }; s += 0.0625f }
        val timingMatters = bestScore - onBeat > 0.03f && abs(bestShift) >= 0.125f
        val offsetMs = if (timingMatters) (bestShift * 60000f / bpm).roundToInt() else 0

        // Body parts and moves, judged at the dancer's own timing so a late dancer isn't marked down twice.
        val shift = if (timingMatters) bestShift else 0f
        val limbSum = mutableMapOf<Limb, Float>(); val limbN = mutableMapOf<Limb, Int>()
        val moveScores = linkedMapOf<String, MutableList<Float>>(); val moveTips = mutableMapOf<String, MutableList<String>>()
        val scores = mutableListOf<Float>()
        for (f in frames) {
            val c = PoseCoach.check(targetAt(f.beat - shift), f.seen) ?: continue
            scores += c.score
            c.limbScores.forEach { (l, v) -> limbSum[l] = (limbSum[l] ?: 0f) + v; limbN[l] = (limbN[l] ?: 0) + 1 }
            val m = moveAt(f.beat - shift) ?: continue
            moveScores.getOrPut(m) { mutableListOf() } += c.score
            c.tip?.let { moveTips.getOrPut(m) { mutableListOf() } += it }
        }
        if (scores.size < MIN_FRAMES) return null
        val limbs = limbSum.mapValues { (l, v) -> v / limbN.getValue(l) }
        val moves = moveScores.map { (m, v) ->
            MoveResult(m, v.average().toFloat(), moveTips[m]?.groupingBy { it }?.eachCount()?.maxByOrNull { it.value }?.key)
        }
        val half = scores.size / 2
        val first = scores.subList(0, half).average().toFloat()
        val second = scores.subList(half, scores.size).average().toFloat()
        // Frame scores are stricter than best-per-count marks; lift them onto the same scale.
        val score = (scores.average().toFloat() * 1.15f).coerceAtMost(1f)

        val lines = mutableListOf<String>()
        when {
            offsetMs >= 120 -> lines += "You were a little late, about ${offsetMs / 10 * 10} ms behind the beat. Listen for the drum and move on it."
            offsetMs <= -120 -> lines += "You were a little early, about ${-offsetMs / 10 * 10} ms ahead of the beat. Wait for the drum."
            else -> lines += "Your timing was right on the beat. Great rhythm!"
        }
        val arms = listOf(Limb.L_UP, Limb.L_FO, Limb.R_UP, Limb.R_FO).mapNotNull { limbs[it] }
        val legs = listOf(Limb.L_TH, Limb.L_SH, Limb.R_TH, Limb.R_SH).mapNotNull { limbs[it] }
        if (arms.isNotEmpty() && legs.isNotEmpty()) {
            val a = arms.average(); val l = legs.average()
            lines += if (a - l > 0.1) "Your arms were great. Now focus on your feet and legs."
            else if (l - a > 0.1) "Your footwork was great. Now make your arm shapes sharper."
            else "Your arms and legs worked well together."
        }
        val weakest = limbs.minByOrNull { it.value }
        if (weakest != null && weakest.value < 0.6f) lines += "Watch your ${weakest.key.side} ${weakest.key.label} most."
        val hardest = moves.filter { it.score < 0.6f }.minByOrNull { it.score }
        val bestMove = moves.maxByOrNull { it.score }
        if (bestMove != null && bestMove.score >= 0.6f) lines += "Your best move was ${bestMove.name}!"
        if (hardest != null && hardest.name != bestMove?.name) {
            lines += "Practise ${hardest.name} again" + (hardest.tip?.let { ": ${it.replaceFirstChar { c -> c.lowercase() }}." } ?: ".")
        }
        when {
            second - first > 0.08f -> lines += "You got better and better as you danced!"
            first - second > 0.08f -> lines += "You got a bit tired at the end. Take a sip of water and try again."
        }
        return Report(score, PoseCoach.stars(score), offsetMs, limbs, moves, first, second, lines)
    }
}
