package com.ishtahsoft.groovelab

import com.ishtahsoft.groovelab.coach.CountScorer
import com.ishtahsoft.groovelab.coach.Point
import com.ishtahsoft.groovelab.coach.PoseCoach
import com.ishtahsoft.groovelab.coach.SeenAngles
import com.ishtahsoft.groovelab.dance.COUNT_IN
import com.ishtahsoft.groovelab.dance.Level
import com.ishtahsoft.groovelab.dance.Moves
import com.ishtahsoft.groovelab.dance.Pose
import com.ishtahsoft.groovelab.dance.Routines
import com.ishtahsoft.groovelab.dance.Timeline
import com.ishtahsoft.groovelab.dance.poseAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DanceLogicTest {
    @Test fun everyMoveHasOneCountTextPerFrame() {
        Moves.all.forEach { m ->
            assertEquals(m.id, m.frames.size, m.counts.size)
            assertTrue(m.id, m.frames.size == 4 || m.frames.size == 8)
        }
        assertEquals(Moves.all.size, Moves.all.map { it.id }.toSet().size)
    }

    @Test fun routinesUseKnownMoves() {
        Routines.all.forEach { r -> r.steps.forEach { Moves.get(it.moveId) } }
    }

    @Test fun poseLandsExactlyOnEachCount() {
        val m = Moves.get("jumping_jack")
        for (i in m.frames.indices) assertEquals(m.frames[i], poseAt(m.frames, i.toFloat()))
    }

    @Test fun mirrorTwiceIsIdentity() {
        Moves.all.flatMap { it.frames }.forEach { assertEquals(it, it.mirrored().mirrored()) }
    }

    @Test fun timelineCountsInThenDances() {
        val r = Routines.all.first()
        val t = Timeline(r)
        assertTrue(t.at(0f).countIn)
        assertEquals(5, t.at(0f).count)
        val first = t.at(COUNT_IN.toFloat())
        assertEquals(0, first.stepIndex)
        assertEquals(1, first.count)
        assertTrue(t.at(t.totalBeats.toFloat()).finished)
        val second = Moves.get(r.steps[0].moveId).frames.size * r.steps[0].loops + COUNT_IN
        assertEquals(1, t.at(second.toFloat()).stepIndex)
    }

    @Test fun diceStaysWithinLevel() {
        repeat(20) {
            val d = Routines.dice(Level.BEGINNER, Random(it))
            assertEquals(4, d.steps.size)
            d.steps.forEach { s -> assertEquals(Level.BEGINNER, Moves.get(s.moveId).level) }
        }
    }

    @Test fun angleConvention() {
        val a = Point(0.5f, 0.5f)
        assertEquals(0f, PoseCoach.angle(a, Point(0.5f, 0.8f), 1f), 0.01f)      // down
        assertEquals(90f, PoseCoach.angle(a, Point(0.8f, 0.5f), 1f), 0.01f)     // right
        assertEquals(180f, kotlin.math.abs(PoseCoach.angle(a, Point(0.5f, 0.2f), 1f)), 0.01f) // up
        assertEquals(-20f, PoseCoach.diff(170f, -170f), 0.01f)
    }

    private fun seenOf(p: Pose) = SeenAngles(p.lUp, p.lFo, p.rUp, p.rFo, p.lTh, p.lSh, p.rTh, p.rSh)

    @Test fun perfectMatchScoresFullAndNoTip() {
        val target = Moves.get("disco_point").frames[0]
        val c = PoseCoach.check(target, seenOf(target))!!
        assertEquals(1f, c.score, 0.001f)
        assertNull(c.tip)
    }

    @Test fun lowArmGetsLiftTip() {
        val target = Pose(lUp = -160f, lFo = -165f, rUp = 160f, rFo = 165f)
        val seen = seenOf(target).copy(lUp = -20f, lFo = -20f)
        val c = PoseCoach.check(target, seen)!!
        assertTrue(c.score < 0.8f)
        assertEquals("Lift your left arm higher", c.tip)
    }

    @Test fun tooFewLimbsGivesNoScore() {
        val s = SeenAngles(10f, null, null, null, null, null, null, null)
        assertNull(PoseCoach.check(Pose.STAND, s))
    }

    @Test fun seenPicksSidesByScreenPosition() {
        // A body facing the camera with arms straight out; labels swapped on purpose.
        val pts = MutableList(33) { Point(0.5f, 0.5f, 0f) }
        fun set(i: Int, x: Float, y: Float) { pts[i] = Point(x, y, 1f) }
        set(11, 0.6f, 0.3f); set(13, 0.75f, 0.3f); set(15, 0.9f, 0.3f)   // "left" on screen-right
        set(12, 0.4f, 0.3f); set(14, 0.25f, 0.3f); set(16, 0.1f, 0.3f)
        set(23, 0.55f, 0.6f); set(25, 0.56f, 0.75f); set(27, 0.57f, 0.9f)
        set(24, 0.45f, 0.6f); set(26, 0.44f, 0.75f); set(28, 0.43f, 0.9f)
        val s = PoseCoach.seen(pts, 1f)!!
        assertEquals(-90f, s.lUp!!, 0.5f)
        assertEquals(90f, s.rUp!!, 0.5f)
        assertTrue(s.lTh!! < 0f && s.rTh!! > 0f)
    }

    @Test fun scorerKeepsBestPerCount() {
        val sc = CountScorer()
        val t = Pose.STAND
        sc.add(4, PoseCoach.check(t, seenOf(t).copy(lUp = 60f))!!)
        sc.add(4, PoseCoach.check(t, seenOf(t))!!)
        assertEquals(1, sc.counted)
        assertNotNull(sc.forCount(4))
        assertEquals(1f, sc.average, 0.001f)
    }
}
