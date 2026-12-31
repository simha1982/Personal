package com.ishtahsoft.groovelab.dance

import kotlin.math.floor

/**
 * One body position of the stick dancer, seen from the front.
 *
 * Limb angles are in degrees and absolute: 0 points straight down, 90 points to the
 * dancer's screen-right, -90 to screen-left and 180 straight up. The hip height is worked
 * out when drawing so the lowest foot stays on the floor; [air] lifts the whole body (jumps).
 */
data class Pose(
    val x: Float = 0f,          // sideways shift, in body units (torso = 0.6)
    val air: Float = 0f,        // jump height, in body units
    val torso: Float = 0f,      // lean, degrees (positive = towards screen-right)
    val head: Float = 0f,       // head tilt, degrees
    val turn: Float = 0f,       // spin progress, 0..1 is one full turn
    val lUp: Float = -12f, val lFo: Float = -8f,   // left arm (screen-left): upper arm, forearm
    val rUp: Float = 12f, val rFo: Float = 8f,     // right arm
    val lTh: Float = -6f, val lSh: Float = -4f,    // left leg: thigh, shin
    val rTh: Float = 6f, val rSh: Float = 4f,      // right leg
) {
    fun mirrored(): Pose = Pose(
        x = -x, air = air, torso = -torso, head = -head, turn = -turn,
        lUp = -rUp, lFo = -rFo, rUp = -lUp, rFo = -lFo,
        lTh = -rTh, lSh = -rSh, rTh = -lTh, rSh = -lSh,
    )

    companion object {
        val STAND = Pose()

        fun lerp(a: Pose, b: Pose, t: Float): Pose {
            fun m(p: Float, q: Float) = p + (q - p) * t
            return Pose(
                m(a.x, b.x), m(a.air, b.air), m(a.torso, b.torso), m(a.head, b.head), m(a.turn, b.turn),
                m(a.lUp, b.lUp), m(a.lFo, b.lFo), m(a.rUp, b.rUp), m(a.rFo, b.rFo),
                m(a.lTh, b.lTh), m(a.lSh, b.lSh), m(a.rTh, b.rTh), m(a.rSh, b.rSh),
            )
        }

        /** Ease in and out so each count "hits" its position on the beat. */
        fun ease(t: Float): Float {
            val c = t.coerceIn(0f, 1f)
            // Reach the pose in the first 60% of the count, then hold it: looks punchier.
            val s = (c / 0.6f).coerceAtMost(1f)
            return s * s * (3 - 2 * s)
        }
    }
}

/** How far ahead of the beat a move starts, so each pose lands right on its count. */
const val LEAD = 0.6f

/**
 * Pose for a beat position in a looping list of keyframes. Frame i is the pose on count i+1
 * (beat i, counting from 0); the dancer moves into it just before the beat.
 */
fun poseAt(frames: List<Pose>, beat: Float): Pose {
    if (frames.isEmpty()) return Pose.STAND
    val n = frames.size
    val shifted = beat + LEAD
    val b = ((shifted % n) + n) % n
    val i = floor(b).toInt().coerceIn(0, n - 1)
    val from = frames[(i - 1 + n) % n]
    var to = frames[i]
    // Spins only turn forward: a jump back from turn 1.0 to 0.0 looks the same, so skip it.
    if (to.turn < from.turn) to = to.copy(turn = to.turn + kotlin.math.ceil(from.turn - to.turn))
    return Pose.lerp(from, to, Pose.ease(b - i))
}
