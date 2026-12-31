package com.ishtahsoft.groovelab.dance

import kotlin.random.Random

data class Step(val moveId: String, val loops: Int)

data class Routine(
    val id: String,
    val name: String,
    val level: Level,
    val bpm: Int,
    val about: String,
    val steps: List<Step>,
)

object Routines {
    val all = listOf(
        Routine("bollywood_party", "Bollywood Party", Level.BEGINNER, 108,
            "Thumkas, light bulbs and shimmies, filmi style!",
            listOf(Step("thumka", 2), Step("light_bulb", 2), Step("shoulder_shimmy", 2), Step("thumka", 2))),
        Routine("classical_basics", "Classical Basics", Level.BEGINNER, 84,
            "First steps of Bharatanatyam and Kuchipudi.",
            listOf(Step("alarippu_arms", 2), Step("tatta_adavu", 2), Step("natta_adavu", 2), Step("kuchipudi_sway", 2))),
        Routine("garba_night", "Garba Night", Level.INTERMEDIATE, 112,
            "Clap, tap and jump like it's Navratri.",
            listOf(Step("garba_clap", 2), Step("dandiya", 2), Step("garba_clap", 2), Step("dhamaal", 2))),
        Routine("fitness_blast", "Dance Fitness Blast", Level.BEGINNER, 120,
            "Get sweaty! Marches, punches and squats to the beat.",
            listOf(Step("march_clap", 2), Step("punch_step", 2), Step("squat_reach", 2), Step("jumping_jack", 2))),
        Routine("warmup", "Warm-Up", Level.BEGINNER, 96,
            "Get your body moving before you dance.",
            listOf(Step("march_clap", 2), Step("bounce_clap", 2), Step("side_sway", 2), Step("arm_wave", 2))),
        Routine("first_groove", "First Groove", Level.BEGINNER, 104,
            "Your first full dance. Easy steps, big energy.",
            listOf(Step("step_touch", 2), Step("disco_point", 2), Step("jumping_jack", 2), Step("step_touch", 2))),
        Routine("desi_party", "Desi Party", Level.INTERMEDIATE, 112,
            "Bhangra-inspired bounce with kicks and twists.",
            listOf(Step("bhangra", 2), Step("kick_ball_change", 2), Step("heel_toe", 2), Step("bhangra", 2))),
        Routine("robot_funk", "Robot Funk", Level.INTERMEDIATE, 108,
            "Sharp robot arms mixed with travelling steps.",
            listOf(Step("robot", 1), Step("box_step", 2), Step("grapevine", 1), Step("robot", 1))),
        Routine("pro_combo", "Pro Combo", Level.ADVANCED, 120,
            "Slides, hops and a spin. For confident dancers.",
            listOf(Step("grapevine", 1), Step("slide_glide", 2), Step("hop_shuffle", 2), Step("spin_freeze", 1))),
    )

    /** A random 4-move challenge using moves up to [max] level. */
    fun dice(max: Level, random: Random = Random.Default): Routine {
        val pool = Moves.all.filter { it.level <= max }
        val picks = pool.shuffled(random).take(4)
        return Routine("dice", "Dance Dice", max, 100 + 6 * max.ordinal,
            "A surprise mix. Roll again for a new one!",
            picks.map { Step(it.id, if (it.frames.size >= 8) 1 else 2) })
    }
}

/** Beats of "5, 6, 7, 8" count-in before a routine starts. */
const val COUNT_IN = 4

/** Where a routine is at a given beat. */
data class Position(
    val countIn: Boolean,
    val stepIndex: Int,      // -1 during the count-in
    val move: Move?,
    val beatInMove: Float,   // beat position inside the current move (loops included)
    val count: Int,          // 1..8 count shown to the dancer (5..8 during the count-in)
    val finished: Boolean,
)

class Timeline(val routine: Routine) {
    private val starts: IntArray
    val totalBeats: Int

    init {
        var b = COUNT_IN
        starts = IntArray(routine.steps.size)
        routine.steps.forEachIndexed { i, s ->
            starts[i] = b
            b += Moves.get(s.moveId).frames.size * s.loops
        }
        totalBeats = b
    }

    fun at(beat: Float): Position {
        if (beat < COUNT_IN) {
            val c = 5 + beat.toInt().coerceIn(0, 3)
            return Position(true, -1, null, 0f, c, false)
        }
        if (beat >= totalBeats) {
            val last = routine.steps.lastIndex
            return Position(false, last, Moves.get(routine.steps[last].moveId), 0f, 8, true)
        }
        var i = starts.size - 1
        while (i > 0 && beat < starts[i]) i--
        val move = Moves.get(routine.steps[i].moveId)
        val inMove = beat - starts[i]
        val count = ((beat - COUNT_IN).toInt() % 8) + 1
        return Position(false, i, move, inMove, count, false)
    }

    /** Pose at a beat: stand during the count-in, then follow each move's keyframes. */
    fun pose(beat: Float): Pose {
        val p = at(beat)
        val move = p.move ?: return Pose.STAND
        if (p.finished) return Pose.STAND
        return poseAt(move.frames, p.beatInMove)
    }
}
