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

class SongLogicTest {
    /** Loudness with a click every beat at [bpm], starting at [offsetMs]. */
    private fun clicks(bpm: Double, offsetMs: Double, seconds: Int): FloatArray {
        val hops = seconds * 100
        val beatHops = 6000.0 / bpm
        val e = FloatArray(hops) { 0.001f }
        var t = offsetMs / 10.0
        var k = 0
        while (t < hops) {
            val i = t.toInt()
            for (j in 0 until 5) if (i + j < hops) e[i + j] = if (k % 4 == 0) 1f else 0.6f
            t += beatHops; k++
        }
        return e
    }

    @Test fun findsTempoAndPhase() {
        val info = com.ishtahsoft.groovelab.song.BeatTracker.track(clicks(120.0, 250.0, 60))
        assertEquals(120.0, info.bpm, 1.0)
        val phaseErr = ((info.firstBeatMs - 250.0) % 500.0 + 500.0) % 500.0
        assertTrue("phase off by $phaseErr", phaseErr < 30 || phaseErr > 470)
    }

    @Test fun choreographyCoversSongAndRepeatsMoves() {
        val info = com.ishtahsoft.groovelab.song.BeatInfo(150.0, 0.0, List(20) { if (it % 4 == 3) 0.9f else 0.5f })
        val d = com.ishtahsoft.groovelab.song.Choreographer.make(
            "Test", info, com.ishtahsoft.groovelab.dance.DanceStyle.BOLLYWOOD, Level.ADVANCED,
        )
        assertEquals(75.0, d.danceBpm, 0.01)       // fast song danced at half time
        assertEquals(10, d.routine.steps.size)
        assertTrue(d.uniqueMoves.size in 1..5)
    }

    @Test fun everyStyleHasMoves() {
        com.ishtahsoft.groovelab.dance.DanceStyle.entries.forEach {
            assertTrue(it.label, com.ishtahsoft.groovelab.dance.movesFor(it).isNotEmpty())
        }
    }
}

class TopSongsTest {
    @Test fun dropsExplicitAndRudeTitles() {
        val json = """{"feed":{"results":[
            {"name":"Happy Dance","artistName":"A"},
            {"name":"Bad Song","artistName":"B","contentAdvisoryRating":"Explicit"},
            {"name":"Daru Party","artistName":"C"},
            {"name":"Happy Dance","artistName":"A"},
            {"name":"Sunshine","artistName":"D"}]}}"""
        val songs = com.ishtahsoft.groovelab.data.TopSongs.parse(json)
        assertEquals(listOf("Happy Dance", "Sunshine"), songs.map { it.name })
    }

    @Test fun countryCodes() {
        assertEquals("in", com.ishtahsoft.groovelab.data.TopSongs.code("India"))
        assertEquals("gb", com.ishtahsoft.groovelab.data.TopSongs.code("United Kingdom"))
        assertEquals("us", com.ishtahsoft.groovelab.data.TopSongs.code("Other"))
    }
}

class PerformanceAnalyzerTest {
    private fun seenOf(p: Pose) = SeenAngles(p.lUp, p.lFo, p.rUp, p.rFo, p.lTh, p.lSh, p.rTh, p.rSh)

    @Test fun findsLateDancerAndGoodScore() {
        val routine = Routines.all.first()
        val tl = Timeline(routine)
        val frames = mutableListOf<com.ishtahsoft.groovelab.coach.RecFrame>()
        var b = COUNT_IN.toFloat() + 0.5f
        while (b < tl.totalBeats - 1) {
            // The dancer copies the pose a quarter beat late.
            frames += com.ishtahsoft.groovelab.coach.RecFrame(b, seenOf(tl.pose(b - 0.25f)), emptyList(), 0.56f)
            b += 0.1f
        }
        val r = com.ishtahsoft.groovelab.coach.PerformanceAnalyzer.analyze(
            frames, { tl.pose(it) }, { tl.at(it).move?.name }, 120,
        )!!
        assertTrue("offset ${r.offsetMs}", r.offsetMs in 90..160)
        assertTrue("score ${r.score}", r.score > 0.9f)
        assertTrue(r.lines.first().contains("late"))
    }

    @Test fun tooFewFramesGivesNoReport() {
        assertEquals(null, com.ishtahsoft.groovelab.coach.PerformanceAnalyzer.analyze(emptyList(), { Pose() }, { null }, 100))
    }
}

class FreeSongsTest {
    @Test fun keepsOnlyAppSafeLicencesAndKidSafeTitles() {
        val json = """{"results":[
            {"id":"a","title":"Sunny Dance","creator":"Asha","license":"by","license_version":"4.0","url":"https://x/a.mp3","filetype":"mp3","duration":180000,"mature":false,"foreign_landing_url":"https://x/a"},
            {"id":"b","title":"Noncommercial Tune","creator":"B","license":"by-nc","license_version":"3.0","url":"https://x/b.mp3","duration":180000},
            {"id":"c","title":"Kill the Lights","creator":"C","license":"cc0","url":"https://x/c.mp3","duration":180000},
            {"id":"d","title":"Tiny Jingle","creator":"D","license":"cc0","url":"https://x/d.mp3","duration":20000},
            {"id":"e","title":"Grown-up Song","creator":"E","license":"by","url":"https://x/e.mp3","duration":180000,"mature":true},
            {"id":"f","title":"Folk Joy","creator":"F","license":"cc0","url":"https://x/f.mp3","duration":200000},
            {"id":"g","title":"Bollywood Snuff Movie","creator":"G","license":"by-sa","url":"https://x/g","filetype":"mp32","duration":90000},
            {"id":"h","title":"Bollywood","creator":"H","license":"by-sa","license_version":"3.0","url":"https://x/h","filetype":"mp32","duration":275000}]}"""
        val songs = com.ishtahsoft.groovelab.data.FreeSongs.parse(json)
        assertEquals(listOf("Sunny Dance", "Folk Joy", "Bollywood"), songs.map { it.title })
        assertEquals("CC BY 4.0", songs[0].license)
        assertEquals("CC0 (public domain)", songs[1].license)
    }
}

class YouTubeTest {
    @Test fun tapTempoFindsBeatAndPhase() {
        // 100 BPM (600 ms), first beat at 250 ms, taps a little uneven.
        val jitter = listOf(10.0, -15.0, 5.0, 20.0, -10.0, 0.0, 12.0, -8.0)
        val taps = jitter.mapIndexed { i, j -> 250.0 + 600.0 * (i + 3) + j }
        val r = com.ishtahsoft.groovelab.audio.TapTempo.fit(taps)!!
        assertTrue("bpm ${r.bpm}", r.bpm in 97.0..103.0)
        assertTrue("phase ${r.firstBeatMs}", kotlin.math.abs(r.firstBeatMs - 250.0) < 40)
        assertNull(com.ishtahsoft.groovelab.audio.TapTempo.fit(listOf(0.0, 500.0)))
    }

    @Test fun picksParseAndDropBadIds() {
        val json = """{"kuchipudi":[{"id":"abcdefghijk","title":"A","channel":"C","secs":200,"bpm":90},
            {"id":"bad id","title":"B","channel":"C","secs":200,"bpm":null}],"bollywood":[]}"""
        val m = com.ishtahsoft.groovelab.data.YouTubePicks.parse(json)
        assertEquals(1, m["kuchipudi"]!!.size)
        assertEquals(90.0, m["kuchipudi"]!![0].bpm!!, 0.01)
        assertTrue(m["bollywood"]!!.isEmpty())
    }
}

class TapPhaseTest {
    @Test fun phaseFromKnownTempo() {
        // 120 BPM (500 ms), beats at 480 + 500k ms, taps wobble around them.
        val taps = listOf(980.0 + 20, 1480.0 - 15, 1980.0 + 5, 2480.0 - 10)
        val r = com.ishtahsoft.groovelab.audio.TapTempo.fitPhase(taps, 120.0)!!
        assertEquals(120.0, r.bpm, 0.001)
        assertTrue("phase ${r.firstBeatMs}", kotlin.math.abs(r.firstBeatMs - 480.0) < 25)
    }
}
