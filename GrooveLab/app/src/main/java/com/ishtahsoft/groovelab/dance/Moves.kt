package com.ishtahsoft.groovelab.dance

enum class Level(val label: String, val stars: Int) {
    BEGINNER("Beginner", 1), INTERMEDIATE("Intermediate", 2), ADVANCED("Advanced", 3)
}

/** A dance move: one keyframe per count, looped. All moves are original to Groove Guru. */
data class Move(
    val id: String,
    val name: String,
    val level: Level,
    val about: String,
    val counts: List<String>,   // what to do on each count, same length as frames
    val frames: List<Pose>,
)

// Arm and leg shapes reused across moves.
internal val CLAP = Pose(lUp = -35f, lFo = 120f, rUp = 35f, rFo = -120f)
internal val ARMS_UP = Pose(lUp = -160f, lFo = -165f, rUp = 160f, rFo = 165f)
internal val BEND = Pose(lTh = -22f, lSh = 6f, rTh = 22f, rSh = -6f)
internal val WIDE = Pose(lTh = -16f, lSh = -16f, rTh = 16f, rSh = 16f)

internal fun Pose.arms(o: Pose) = copy(lUp = o.lUp, lFo = o.lFo, rUp = o.rUp, rFo = o.rFo)
internal fun Pose.legs(o: Pose) = copy(lTh = o.lTh, lSh = o.lSh, rTh = o.rTh, rSh = o.rSh)

object Moves {
    private val base: List<Move> = listOf(
        Move(
            "march_clap", "March & Clap", Level.BEGINNER,
            "A warm-up march. Lift your knees and clap on the beat.",
            listOf("Left knee up, clap", "Step down", "Right knee up, clap", "Step down"),
            listOf(
                CLAP.copy(lTh = -30f, lSh = 12f, torso = 3f),
                Pose(lUp = -25f, lFo = -15f, rUp = 25f, rFo = 15f),
                CLAP.copy(rTh = 30f, rSh = -12f, torso = -3f),
                Pose(lUp = -25f, lFo = -15f, rUp = 25f, rFo = 15f),
            ),
        ),
        Move(
            "bounce_clap", "Bounce & Clap", Level.BEGINNER,
            "Feel the beat: bend your knees and clap, then stand tall.",
            listOf("Bend and clap", "Stand", "Bend and clap", "Stand, arms open"),
            listOf(
                BEND.arms(CLAP),
                Pose.STAND,
                BEND.arms(CLAP),
                Pose(lUp = -40f, lFo = -55f, rUp = 40f, rFo = 55f),
            ),
        ),
        Move(
            "step_touch", "Step Touch", Level.BEGINNER,
            "The most useful step in dance. Step to the side, bring the other foot in and touch.",
            listOf("Step right", "Touch left foot in, clap", "Step left", "Touch right foot in, clap"),
            listOf(
                WIDE.copy(x = 0.15f, lUp = -40f, lFo = -50f, rUp = 40f, rFo = 50f),
                BEND.copy(x = 0.22f, lTh = 6f, lSh = 10f, torso = 4f).arms(CLAP),
                WIDE.copy(x = -0.15f, lUp = -40f, lFo = -50f, rUp = 40f, rFo = 50f),
                BEND.copy(x = -0.22f, rTh = -6f, rSh = -10f, torso = -4f).arms(CLAP),
            ),
        ),
        Move(
            "arm_wave", "Arm Wave", Level.BEGINNER,
            "Arms out to the sides. Let the wave travel from one hand to the other.",
            listOf("Left hand down, right hand up", "Switch", "Left hand down, right hand up", "Switch"),
            listOf(
                Pose(lUp = -90f, lFo = -55f, rUp = 90f, rFo = 125f, head = -5f),
                BEND.copy(lUp = -90f, lFo = -125f, rUp = 90f, rFo = 55f, head = 5f),
                Pose(lUp = -90f, lFo = -55f, rUp = 90f, rFo = 125f, head = -5f),
                BEND.copy(lUp = -90f, lFo = -125f, rUp = 90f, rFo = 55f, head = 5f),
            ),
        ),
        Move(
            "side_sway", "Side Sway", Level.BEGINNER,
            "Shift your weight side to side and let your arms swing with you.",
            listOf("Sway right", "Centre, bend", "Sway left", "Centre, bend"),
            listOf(
                WIDE.copy(x = 0.12f, torso = -8f, head = -6f, lUp = -25f, lFo = -45f, rUp = 15f, rFo = 25f),
                WIDE.legs(BEND),
                WIDE.copy(x = 0.12f, torso = -8f, head = -6f, lUp = -25f, lFo = -45f, rUp = 15f, rFo = 25f).mirrored(),
                WIDE.legs(BEND),
            ),
        ),
        Move(
            "jumping_jack", "Jumping Jack", Level.BEGINNER,
            "Jump out wide with arms up, then jump back in. Land softly with bent knees.",
            listOf("Jump out, arms up", "Jump in", "Jump out, arms up", "Jump in"),
            listOf(
                ARMS_UP.copy(air = 0.1f, lTh = -22f, lSh = -22f, rTh = 22f, rSh = 22f),
                BEND,
                ARMS_UP.copy(air = 0.1f, lTh = -22f, lSh = -22f, rTh = 22f, rSh = 22f),
                Pose.STAND,
            ),
        ),
        Move(
            "disco_point", "Disco Point", Level.BEGINNER,
            "Point up to the sky, then down across your body. Hand on hip!",
            listOf("Point up high", "Point down across", "Point up high", "Point down across"),
            listOf(
                Pose(rUp = 145f, rFo = 150f, lUp = -40f, lFo = 40f, torso = -6f, rTh = 14f, rSh = 14f),
                BEND.copy(rUp = -15f, rFo = -40f, lUp = -40f, lFo = 40f, torso = 4f),
                Pose(rUp = 145f, rFo = 150f, lUp = -40f, lFo = 40f, torso = -6f, rTh = 14f, rSh = 14f),
                BEND.copy(rUp = -15f, rFo = -40f, lUp = -40f, lFo = 40f, torso = 4f),
            ),
        ),
        Move(
            "grapevine", "Grapevine", Level.INTERMEDIATE,
            "Travel sideways: step, cross behind, step, touch. Then go back the other way.",
            listOf("Step right", "Left foot crosses behind", "Step right", "Touch and clap",
                "Step left", "Right foot crosses behind", "Step left", "Touch and clap"),
            listOf(
                Pose(x = 0.2f, lTh = -8f, lSh = -8f, rTh = 18f, rSh = 18f, lUp = -30f, rUp = 30f),
                Pose(x = 0.35f, lTh = 14f, lSh = 20f, rTh = 4f, rSh = -2f, lUp = -20f, rUp = 20f),
                Pose(x = 0.55f, lTh = -8f, lSh = -8f, rTh = 18f, rSh = 18f, lUp = -30f, rUp = 30f),
                BEND.copy(x = 0.55f, lTh = 4f, lSh = 12f).arms(CLAP),
                Pose(x = 0.35f, lTh = -18f, lSh = -18f, rTh = 8f, rSh = 8f, lUp = -30f, rUp = 30f),
                Pose(x = 0.2f, rTh = -14f, rSh = -20f, lTh = -4f, lSh = 2f, lUp = -20f, rUp = 20f),
                Pose(x = 0.0f, lTh = -18f, lSh = -18f, rTh = 8f, rSh = 8f, lUp = -30f, rUp = 30f),
                BEND.copy(x = 0.0f, rTh = -4f, rSh = -12f).arms(CLAP),
            ),
        ),
        Move(
            "box_step", "Box Step", Level.INTERMEDIATE,
            "Draw a square on the floor with your feet: cross, back, side, together.",
            listOf("Right foot crosses in front", "Left foot steps back", "Right foot steps out", "Together, clap"),
            listOf(
                Pose(x = -0.05f, rTh = -10f, rSh = -14f, lUp = -30f, lFo = -20f, rUp = 20f, rFo = 60f),
                Pose(x = -0.05f, lTh = -18f, lSh = -18f, rTh = -6f, rSh = -8f, lUp = -20f, lFo = -60f, rUp = 30f, rFo = 20f),
                Pose(x = 0.05f, lTh = -16f, lSh = -16f, rTh = 16f, rSh = 16f, lUp = -45f, lFo = -60f, rUp = 45f, rFo = 60f),
                BEND.arms(CLAP),
            ),
        ),
        Move(
            "heel_toe", "Heel-Toe Twist", Level.INTERMEDIATE,
            "Twist your knees in and out while your hips move side to side.",
            listOf("Knees in", "Knees out", "Knees in", "Knees out"),
            listOf(
                Pose(x = 0.05f, torso = 5f, lTh = 10f, lSh = -14f, rTh = -10f, rSh = 14f, lUp = -50f, lFo = 20f, rUp = 50f, rFo = -20f),
                Pose(x = -0.05f, torso = -5f, lTh = -28f, lSh = 8f, rTh = 28f, rSh = -8f, lUp = -60f, lFo = -100f, rUp = 60f, rFo = 100f),
                Pose(x = 0.05f, torso = 5f, lTh = 10f, lSh = -14f, rTh = -10f, rSh = 14f, lUp = -50f, lFo = 20f, rUp = 50f, rFo = -20f),
                Pose(x = -0.05f, torso = -5f, lTh = -28f, lSh = 8f, rTh = 28f, rSh = -8f, lUp = -60f, lFo = -100f, rUp = 60f, rFo = 100f),
            ),
        ),
        Move(
            "robot", "Robot Arms", Level.INTERMEDIATE,
            "Move like a robot: sharp, straight lines and a stop on every count.",
            listOf("Left forearm up", "Switch", "Forearms out", "Arms up in an L",
                "T-arms, look left", "Look right", "Diamond in front", "Reset"),
            listOf(
                Pose(lUp = -90f, lFo = 180f, rUp = 90f, rFo = 0f, head = -10f),
                Pose(lUp = -90f, lFo = 0f, rUp = 90f, rFo = 180f, head = 10f),
                BEND.copy(lUp = -5f, lFo = -90f, rUp = 5f, rFo = 90f),
                Pose(lUp = -170f, lFo = -90f, rUp = 170f, rFo = 90f),
                Pose(lUp = -90f, lFo = -90f, rUp = 90f, rFo = 90f, head = -15f),
                Pose(lUp = -90f, lFo = -90f, rUp = 90f, rFo = 90f, head = 15f),
                BEND.copy(lUp = -45f, lFo = 45f, rUp = 45f, rFo = -45f),
                Pose(lUp = -5f, lFo = -5f, rUp = 5f, rFo = 5f, lTh = -4f, lSh = -4f, rTh = 4f, rSh = 4f),
            ),
        ),
        Move(
            "kick_ball_change", "Kick Ball Change", Level.INTERMEDIATE,
            "Kick out to the side, then change feet quickly on the balls of your feet.",
            listOf("Kick right", "Ball change", "Kick left", "Ball change"),
            listOf(
                Pose(torso = -8f, lTh = -4f, lSh = -4f, rTh = 55f, rSh = 55f, lUp = -80f, lFo = -70f, rUp = 70f, rFo = 80f),
                BEND.copy(x = 0.05f, lUp = -30f, lFo = 60f, rUp = 30f, rFo = -60f),
                Pose(torso = -8f, lTh = -4f, lSh = -4f, rTh = 55f, rSh = 55f, lUp = -80f, lFo = -70f, rUp = 70f, rFo = 80f).mirrored(),
                BEND.copy(x = -0.05f, lUp = -30f, lFo = 60f, rUp = 30f, rFo = -60f),
            ),
        ),
        Move(
            "bhangra", "Bhangra Shoulders", Level.INTERMEDIATE,
            "Inspired by Punjabi folk dance: hands high, bounce your shoulders and lift a knee.",
            listOf("Hands up, right knee lifts", "Bounce", "Hands up, left knee lifts", "Bounce"),
            listOf(
                BEND.copy(air = 0.04f, rTh = 45f, rSh = -10f).arms(ARMS_UP),
                WIDE.copy(lUp = -140f, lFo = -160f, rUp = 140f, rFo = 160f),
                BEND.copy(air = 0.04f, rTh = 45f, rSh = -10f).arms(ARMS_UP).mirrored(),
                WIDE.copy(lUp = -140f, lFo = -160f, rUp = 140f, rFo = 160f),
            ),
        ),
        Move(
            "slide_glide", "Slide & Glide", Level.ADVANCED,
            "A smooth slide: reach out with one leg, sweep your arms, glide your feet together.",
            listOf("Slide right, arms sweep", "Glide together", "Slide left, arms sweep", "Glide together"),
            listOf(
                Pose(x = 0.25f, torso = -10f, head = -8f, lTh = -6f, lSh = -2f, rTh = 34f, rSh = 34f, lUp = -105f, lFo = -115f, rUp = -20f, rFo = -60f),
                BEND.copy(x = 0.3f, lUp = -25f, lFo = -10f, rUp = 25f, rFo = 10f),
                Pose(x = 0.25f, torso = -10f, head = -8f, lTh = -6f, lSh = -2f, rTh = 34f, rSh = 34f, lUp = -105f, lFo = -115f, rUp = -20f, rFo = -60f).mirrored(),
                BEND.copy(x = -0.3f, lUp = -25f, lFo = -10f, rUp = 25f, rFo = 10f),
            ),
        ),
        Move(
            "hop_shuffle", "Hop Shuffle", Level.ADVANCED,
            "Hop on one foot, land wide, hop on the other. Keep it light and bouncy.",
            listOf("Hop on right foot", "Land wide", "Hop on left foot", "Land together, clap"),
            listOf(
                Pose(air = 0.1f, lTh = -40f, lSh = 30f, lUp = -75f, lFo = -60f, rUp = 75f, rFo = 60f),
                WIDE.legs(BEND).copy(lTh = -26f, rTh = 26f, lUp = -30f, rUp = 30f),
                Pose(air = 0.1f, rTh = 40f, rSh = -30f, lUp = -75f, lFo = -60f, rUp = 75f, rFo = 60f),
                BEND.arms(CLAP),
            ),
        ),
        Move(
            "spin_freeze", "Spin & Freeze", Level.ADVANCED,
            "Bend, spin all the way round, then freeze in a superstar pose. Spin on a smooth floor only!",
            listOf("Get ready", "Half spin", "Full spin", "Freeze!", "Hold it", "Bend, clap", "Jump star", "Stand"),
            listOf(
                BEND.copy(turn = 0f, lUp = -30f, lFo = 80f, rUp = 30f, rFo = -80f),
                Pose(turn = 0.5f, lUp = -25f, lFo = 85f, rUp = 25f, rFo = -85f),
                Pose(turn = 1f, lUp = -80f, lFo = -80f, rUp = 80f, rFo = 80f),
                WIDE.copy(turn = 1f, rUp = 140f, rFo = 140f, lUp = -40f, lFo = 40f, torso = -6f, head = -10f),
                WIDE.copy(turn = 1f, rUp = 145f, rFo = 145f, lUp = -40f, lFo = 40f, torso = -8f, head = 10f),
                BEND.copy(turn = 1f).arms(CLAP),
                ARMS_UP.copy(turn = 1f, air = 0.14f, lUp = -135f, lFo = -135f, rUp = 135f, rFo = 135f, lTh = -24f, lSh = -24f, rTh = 24f, rSh = 24f),
                Pose(turn = 1f),
            ),
        ),
    )

    val all: List<Move> = base + StyleMoves.all

    private val byId = all.associateBy { it.id }
    fun get(id: String): Move = byId.getValue(id)
}
