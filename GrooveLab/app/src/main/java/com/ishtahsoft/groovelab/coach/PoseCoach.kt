package com.ishtahsoft.groovelab.coach

import com.ishtahsoft.groovelab.dance.Pose
import kotlin.math.abs
import kotlin.math.atan2

/** A body point from the camera, in the mirrored on-screen image (0..1 on both axes). */
data class Point(val x: Float, val y: Float, val visible: Float = 1f)

/** Limb angles seen on camera, same convention as [Pose]; null when the limb can't be seen. */
data class SeenAngles(
    val lUp: Float?, val lFo: Float?, val rUp: Float?, val rFo: Float?,
    val lTh: Float?, val lSh: Float?, val rTh: Float?, val rSh: Float?,
)

enum class Limb(val label: String, val side: String, val weight: Float) {
    L_UP("upper arm", "left", 1f), L_FO("forearm", "left", 0.8f),
    R_UP("upper arm", "right", 1f), R_FO("forearm", "right", 0.8f),
    L_TH("thigh", "left", 0.7f), L_SH("shin", "left", 0.5f),
    R_TH("thigh", "right", 0.7f), R_SH("shin", "right", 0.5f),
}

data class Check(
    val score: Float,                 // 0..1
    val limbScores: Map<Limb, Float>, // 0..1 per visible limb
    val tip: String?,                 // what to fix, null when it looks good
)

/**
 * Compares a dancer's body on camera with the move's target pose and turns the difference into
 * kid-friendly feedback. Everything runs on the phone; no image ever leaves it.
 *
 * Works in screen space on a mirrored camera image, so "left" is the dancer's own left, just
 * like looking in a mirror.
 */
object PoseCoach {
    // MediaPipe pose landmark indexes.
    private const val SH_A = 11; private const val SH_B = 12
    private const val EL_A = 13; private const val EL_B = 14
    private const val WR_A = 15; private const val WR_B = 16
    private const val HIP_A = 23; private const val HIP_B = 24
    private const val KN_A = 25; private const val KN_B = 26
    private const val AN_A = 27; private const val AN_B = 28

    private const val MIN_VIS = 0.5f
    private const val TOLERANCE = 70f   // degrees off at which a limb scores 0

    /** Angle of the line a -> b; 0 = straight down, +90 = screen-right. [aspect] = width / height. */
    fun angle(a: Point, b: Point, aspect: Float): Float =
        Math.toDegrees(atan2(((b.x - a.x) * aspect).toDouble(), (b.y - a.y).toDouble())).toFloat()

    fun diff(a: Float, b: Float): Float {
        var d = (a - b) % 360f
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        return d
    }

    fun seen(points: List<Point>, aspect: Float): SeenAngles? {
        if (points.size < 29) return null
        // Pick sides by where they are on screen, not by the model's left/right labels.
        val aIsLeft = points[SH_A].x <= points[SH_B].x
        val (sL, eL, wL) = if (aIsLeft) Triple(SH_A, EL_A, WR_A) else Triple(SH_B, EL_B, WR_B)
        val (sR, eR, wR) = if (aIsLeft) Triple(SH_B, EL_B, WR_B) else Triple(SH_A, EL_A, WR_A)
        val hipAIsLeft = points[HIP_A].x <= points[HIP_B].x
        val (hL, kL, aL) = if (hipAIsLeft) Triple(HIP_A, KN_A, AN_A) else Triple(HIP_B, KN_B, AN_B)
        val (hR, kR, aR) = if (hipAIsLeft) Triple(HIP_B, KN_B, AN_B) else Triple(HIP_A, KN_A, AN_A)

        fun seg(i: Int, j: Int): Float? {
            val p = points[i]; val q = points[j]
            return if (p.visible >= MIN_VIS && q.visible >= MIN_VIS) angle(p, q, aspect) else null
        }
        return SeenAngles(
            seg(sL, eL), seg(eL, wL), seg(sR, eR), seg(eR, wR),
            seg(hL, kL), seg(kL, aL), seg(hR, kR), seg(kR, aR),
        )
    }

    fun check(target: Pose, seen: SeenAngles): Check? {
        val pairs = listOf(
            Limb.L_UP to (target.lUp to seen.lUp), Limb.L_FO to (target.lFo to seen.lFo),
            Limb.R_UP to (target.rUp to seen.rUp), Limb.R_FO to (target.rFo to seen.rFo),
            Limb.L_TH to (target.lTh to seen.lTh), Limb.L_SH to (target.lSh to seen.lSh),
            Limb.R_TH to (target.rTh to seen.rTh), Limb.R_SH to (target.rSh to seen.rSh),
        )
        val scores = mutableMapOf<Limb, Float>()
        var sum = 0f; var weights = 0f
        var worst: Limb? = null; var worstMiss = 0f
        for ((limb, tv) in pairs) {
            val (want, got) = tv
            if (got == null) continue
            val d = abs(diff(want, got))
            val s = (1f - d / TOLERANCE).coerceIn(0f, 1f)
            scores[limb] = s
            sum += s * limb.weight; weights += limb.weight
            val miss = d * limb.weight
            if (miss > worstMiss) { worstMiss = miss; worst = limb }
        }
        // Need at least both arms or so to say anything useful.
        if (weights < 2f) return null
        val score = sum / weights
        val tip = if (worst != null && worstMiss > 30f) tipFor(worst, target, seen) else null
        return Check(score, scores, tip)
    }

    private fun tipFor(limb: Limb, t: Pose, s: SeenAngles): String {
        val side = limb.side
        return when (limb) {
            Limb.L_UP, Limb.R_UP -> {
                val want = if (limb == Limb.L_UP) t.lUp else t.rUp
                val got = (if (limb == Limb.L_UP) s.lUp else s.rUp)!!
                if (abs(want) > abs(got)) "Lift your $side arm higher" else "Bring your $side arm lower"
            }
            Limb.L_FO, Limb.R_FO -> {
                val up = if (limb == Limb.L_FO) t.lUp else t.rUp
                val fo = if (limb == Limb.L_FO) t.lFo else t.rFo
                val seenUp = (if (limb == Limb.L_FO) s.lUp else s.rUp) ?: up
                val seenFo = (if (limb == Limb.L_FO) s.lFo else s.rFo)!!
                if (abs(diff(fo, up)) > abs(diff(seenFo, seenUp))) "Bend your $side elbow more"
                else "Straighten your $side arm"
            }
            Limb.L_TH, Limb.R_TH -> {
                val want = if (limb == Limb.L_TH) t.lTh else t.rTh
                val got = (if (limb == Limb.L_TH) s.lTh else s.rTh)!!
                if (abs(want) > abs(got)) "Step your $side foot out wider" else "Bring your $side foot in closer"
            }
            Limb.L_SH, Limb.R_SH -> {
                val th = if (limb == Limb.L_SH) t.lTh else t.rTh
                val sh = if (limb == Limb.L_SH) t.lSh else t.rSh
                if (abs(diff(sh, th)) > 12f) "Bend your $side knee" else "Stand tall on your $side leg"
            }
        }
    }

    fun praise(score: Float): String = when {
        score >= 0.85f -> listOf("Perfect!", "Amazing!", "You nailed it!", "Superstar!").random()
        score >= 0.7f -> listOf("Great job!", "Looking good!", "Nice moves!").random()
        score >= 0.5f -> listOf("Good try!", "Almost there!", "Keep going!").random()
        else -> listOf("Keep practising!", "Watch the dancer and try again!", "You can do it!").random()
    }

    fun stars(score: Float): Int = when {
        score >= 0.8f -> 3
        score >= 0.6f -> 2
        else -> 1
    }
}

/**
 * Collects the best match for each count while dancing: dancers are allowed to be a little late,
 * so the best frame near each beat counts.
 */
class CountScorer {
    private val best = mutableMapOf<Int, Check>()

    fun add(count: Int, check: Check) {
        val old = best[count]
        if (old == null || check.score > old.score) best[count] = check
    }

    fun forCount(count: Int): Check? = best[count]

    val counted: Int get() = best.size
    val average: Float get() = if (best.isEmpty()) 0f else best.values.map { it.score }.average().toFloat()

    /** The tip that came up most often, to give as the main thing to work on. */
    fun mainTip(): String? = best.values.mapNotNull { it.tip }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key

    fun reset() = best.clear()
}
