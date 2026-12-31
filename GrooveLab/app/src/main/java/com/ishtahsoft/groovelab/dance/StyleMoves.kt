package com.ishtahsoft.groovelab.dance

// Positions shared by the Indian classical moves.
private val ARAMANDI = Pose(lTh = -50f, lSh = 8f, rTh = 50f, rSh = -8f)          // half-sitting, knees out
private val NATYA = Pose(lUp = -95f, lFo = -80f, rUp = 95f, rFo = 80f)            // arms stretched sideways
private val WAIST = Pose(lUp = -40f, lFo = 40f, rUp = 40f, rFo = -40f)            // hands on waist
private val NAMASTE = Pose(lUp = -25f, lFo = 135f, rUp = 25f, rFo = -135f)
private val ANJALI_UP = Pose(lUp = -150f, lFo = 160f, rUp = 150f, rFo = -160f)    // palms joined above head

/**
 * Moves for the style-specific lessons. These are simple, beginner-friendly steps inspired by each
 * dance form, not a replacement for a trained guru or teacher.
 */
object StyleMoves {
    val styleOf = mutableMapOf<String, DanceStyle>()

    private fun m(style: DanceStyle, move: Move): Move { styleOf[move.id] = style; return move }

    val all: List<Move> = listOf(
        // ---------- Bollywood ----------
        m(DanceStyle.BOLLYWOOD, Move(
            "thumka", "Thumka", Level.BEGINNER,
            "The famous Bollywood hip pop! Push your hip to the side with one hand up.",
            listOf("Hip pops right, hand up", "Centre", "Hip pops right again", "Centre, clap"),
            listOf(
                Pose(x = 0.1f, torso = -10f, head = -8f, rUp = 150f, rFo = 130f, lUp = -40f, lFo = 40f, rTh = -2f, rSh = 14f),
                BEND.copy(lUp = -40f, lFo = 40f, rUp = 60f, rFo = 100f),
                Pose(x = 0.1f, torso = -10f, head = -8f, rUp = 150f, rFo = 130f, lUp = -40f, lFo = 40f, rTh = -2f, rSh = 14f),
                BEND.arms(CLAP),
            ),
        )),
        m(DanceStyle.BOLLYWOOD, Move(
            "light_bulb", "Light Bulb", Level.BEGINNER,
            "Screw in a light bulb up high with one hand, then the other, while you bounce.",
            listOf("Right hand screws the bulb", "Bounce", "Left hand screws the bulb", "Bounce"),
            listOf(
                Pose(x = 0.08f, rUp = 165f, rFo = 170f, lUp = -30f, lFo = -60f, rTh = 12f, rSh = 12f, head = 8f),
                BEND.copy(rUp = 150f, rFo = 150f, lUp = -30f, lFo = -60f),
                Pose(x = -0.08f, lUp = -165f, lFo = -170f, rUp = 30f, rFo = 60f, lTh = -12f, lSh = -12f, head = -8f),
                BEND.copy(lUp = -150f, lFo = -150f, rUp = 30f, rFo = 60f),
            ),
        )),
        m(DanceStyle.BOLLYWOOD, Move(
            "shoulder_shimmy", "Shoulder Shimmy", Level.INTERMEDIATE,
            "Elbows out, shake your shoulders and lean side to side. Big smile!",
            listOf("Shimmy right", "Shimmy left", "Shimmy right", "Pose with hands up"),
            listOf(
                BEND.copy(x = 0.06f, torso = 6f, lUp = -70f, lFo = 30f, rUp = 80f, rFo = -20f),
                BEND.copy(x = -0.06f, torso = -6f, lUp = -80f, lFo = 20f, rUp = 70f, rFo = -30f),
                BEND.copy(x = 0.06f, torso = 6f, lUp = -70f, lFo = 30f, rUp = 80f, rFo = -20f),
                WIDE.copy(lUp = -140f, lFo = -150f, rUp = 140f, rFo = 150f, head = 10f),
            ),
        )),

        // ---------- Bharatanatyam ----------
        m(DanceStyle.BHARATANATYAM, Move(
            "alarippu_arms", "Namaskaram & Arms", Level.BEGINNER,
            "Begin like a Bharatanatyam dancer: namaste, palms up high, then sit in aramandi with arms stretched out.",
            listOf("Namaste at chest", "Palms joined above head", "Aramandi, arms out", "Back to namaste"),
            listOf(
                NAMASTE,
                ANJALI_UP,
                ARAMANDI.arms(NATYA).copy(head = 10f),
                NAMASTE.copy(head = -6f),
            ),
        )),
        m(DanceStyle.BHARATANATYAM, Move(
            "tatta_adavu", "Tatta Adavu (Stamping)", Level.BEGINNER,
            "Sit in aramandi with hands on your waist. Lift a foot and stamp it flat on the beat.",
            listOf("Lift right foot", "Stamp", "Lift left foot", "Stamp"),
            listOf(
                ARAMANDI.arms(WAIST).copy(rTh = 40f, rSh = -30f),
                ARAMANDI.arms(WAIST),
                ARAMANDI.arms(WAIST).copy(lTh = -40f, lSh = 30f),
                ARAMANDI.arms(WAIST),
            ),
        )),
        m(DanceStyle.BHARATANATYAM, Move(
            "natta_adavu", "Natta Adavu (Stretch)", Level.INTERMEDIATE,
            "From aramandi, stretch one leg out onto the heel and reach the same arm along it.",
            listOf("Aramandi, arms out", "Stretch right leg and arm", "Aramandi, arms out", "Stretch left leg and arm"),
            listOf(
                ARAMANDI.arms(NATYA),
                Pose(torso = -5f, head = 10f, lTh = -45f, lSh = 5f, rTh = 70f, rSh = 70f, lUp = -95f, lFo = -80f, rUp = 110f, rFo = 110f),
                ARAMANDI.arms(NATYA),
                Pose(torso = -5f, head = 10f, lTh = -45f, lSh = 5f, rTh = 70f, rSh = 70f, lUp = -95f, lFo = -80f, rUp = 110f, rFo = 110f).mirrored(),
            ),
        )),

        // ---------- Kuchipudi ----------
        m(DanceStyle.KUCHIPUDI, Move(
            "kuchipudi_sway", "Graceful Sway", Level.BEGINNER,
            "Kuchipudi is soft and flowing. Sway your body, tilt your head and keep your knees relaxed.",
            listOf("Sway right, arm out", "Centre", "Sway left, arm out", "Centre"),
            listOf(
                Pose(x = 0.1f, torso = -12f, head = 12f, rUp = 95f, rFo = 120f, lUp = -40f, lFo = 40f, lTh = -14f, lSh = -4f, rTh = 18f, rSh = 6f),
                ARAMANDI.copy(lTh = -30f, rTh = 30f, lSh = 6f, rSh = -6f).arms(NAMASTE),
                Pose(x = 0.1f, torso = -12f, head = 12f, rUp = 95f, rFo = 120f, lUp = -40f, lFo = 40f, lTh = -14f, lSh = -4f, rTh = 18f, rSh = 6f).mirrored(),
                ARAMANDI.copy(lTh = -30f, rTh = 30f, lSh = 6f, rSh = -6f).arms(NAMASTE),
            ),
        )),
        m(DanceStyle.KUCHIPUDI, Move(
            "kuchipudi_jaru", "Glide (Jaru)", Level.INTERMEDIATE,
            "Glide sideways in aramandi with one arm curved above your head, like floating.",
            listOf("Glide right", "Glide right", "Glide back left", "Glide back left"),
            listOf(
                ARAMANDI.copy(x = 0.15f, torso = -6f, head = 8f, lUp = -150f, lFo = -120f, rUp = 95f, rFo = 80f),
                ARAMANDI.copy(x = 0.3f, torso = -8f, head = 10f, lUp = -155f, lFo = -125f, rUp = 95f, rFo = 85f),
                ARAMANDI.copy(x = 0.15f, torso = 6f, head = -8f, rUp = 150f, rFo = 120f, lUp = -95f, lFo = -80f),
                ARAMANDI.copy(x = 0f, torso = 8f, head = -10f, rUp = 155f, rFo = 125f, lUp = -95f, lFo = -85f),
            ),
        )),

        // ---------- Kathak ----------
        m(DanceStyle.KATHAK, Move(
            "tatkar", "Tatkar (Footwork)", Level.BEGINNER,
            "Kathak footwork: stamp with flat feet, ta-thei-thei-tat, with one arm curved above your head.",
            listOf("Ta: right foot", "Thei: left foot", "Thei: right foot", "Tat: left foot"),
            listOf(
                Pose(rUp = 160f, rFo = -150f, lUp = -90f, lFo = -80f, rTh = 10f, rSh = -14f),
                Pose(rUp = 160f, rFo = -150f, lUp = -90f, lFo = -80f, lTh = -10f, lSh = 14f),
                Pose(rUp = 160f, rFo = -150f, lUp = -90f, lFo = -80f, rTh = 10f, rSh = -14f),
                Pose(rUp = 160f, rFo = -150f, lUp = -90f, lFo = -80f, lTh = -10f, lSh = 14f, head = 8f),
            ),
        )),
        m(DanceStyle.KATHAK, Move(
            "chakkar", "Chakkar (Spin)", Level.ADVANCED,
            "Kathak dancers spin fast and stop in a perfect pose. Spot a point in front of you!",
            listOf("Half turn, arms out", "Full turn", "Stop in pose", "Stand"),
            listOf(
                Pose(turn = 0.5f, lUp = -85f, lFo = -85f, rUp = 85f, rFo = 85f),
                Pose(turn = 1f, lUp = -85f, lFo = -85f, rUp = 85f, rFo = 85f),
                Pose(turn = 1f, rUp = 165f, rFo = 150f, lUp = -60f, lFo = 20f, head = 10f, rTh = 10f, rSh = -12f),
                Pose(turn = 1f, lUp = -40f, lFo = 40f, rUp = 40f, rFo = -40f),
            ),
        )),

        // ---------- Bhangra ----------
        m(DanceStyle.BHANGRA, Move(
            "dhamaal", "Dhamaal Jump", Level.INTERMEDIATE,
            "Hands up high, hop and lift one knee, then the other. Shout \"Balle balle!\"",
            listOf("Hop, right knee up", "Land", "Hop, left knee up", "Land"),
            listOf(
                ARMS_UP.copy(air = 0.12f, rTh = 50f, rSh = 0f),
                BEND.copy(lUp = -150f, lFo = -160f, rUp = 150f, rFo = 160f),
                ARMS_UP.copy(air = 0.12f, lTh = -50f, lSh = 0f),
                BEND.copy(lUp = -150f, lFo = -160f, rUp = 150f, rFo = 160f),
            ),
        )),

        // ---------- Garba & folk ----------
        m(DanceStyle.FOLK, Move(
            "garba_clap", "Garba Clap", Level.BEGINNER,
            "Step and clap to each side, then clap in front. Garba is danced in a big circle!",
            listOf("Step right, clap high right", "Step left, clap low left", "Clap in front", "Turn and open arms"),
            listOf(
                Pose(x = 0.12f, torso = -8f, lUp = -170f, lFo = 150f, rUp = 150f, rFo = -170f, rTh = 14f, rSh = 14f),
                BEND.copy(x = -0.12f, torso = 8f, lUp = -45f, lFo = 30f, rUp = -10f, rFo = -60f),
                BEND.arms(CLAP),
                Pose(turn = 0f, lUp = -80f, lFo = -100f, rUp = 80f, rFo = 100f, head = 8f),
            ),
        )),
        m(DanceStyle.FOLK, Move(
            "dandiya", "Dandiya & Kolatam Tap", Level.INTERMEDIATE,
            "Pretend to hold two sticks. Tap them together on each side, like Dandiya or Telugu Kolatam.",
            listOf("Tap sticks up right", "Open", "Tap sticks up left", "Open"),
            listOf(
                Pose(x = 0.1f, torso = -5f, lUp = -20f, lFo = 150f, rUp = 20f, rFo = -150f, rTh = 12f, rSh = 12f),
                BEND.copy(lUp = -70f, lFo = -120f, rUp = 70f, rFo = 120f),
                Pose(x = -0.1f, torso = 5f, lUp = -20f, lFo = 150f, rUp = 20f, rFo = -150f, lTh = -12f, lSh = -12f),
                BEND.copy(lUp = -70f, lFo = -120f, rUp = 70f, rFo = 120f),
            ),
        )),

        // ---------- Dance fitness ----------
        m(DanceStyle.FITNESS, Move(
            "punch_step", "Punch Step", Level.BEGINNER,
            "Step to the side and punch across your body. Keep your fists soft and your core tight!",
            listOf("Step right, left punch", "Together", "Step left, right punch", "Together"),
            listOf(
                Pose(x = 0.12f, torso = 6f, lUp = 80f, lFo = 85f, rUp = 30f, rFo = -110f, rTh = 16f, rSh = 16f),
                BEND.copy(lUp = -30f, lFo = 110f, rUp = 30f, rFo = -110f),
                Pose(x = 0.12f, torso = 6f, lUp = 80f, lFo = 85f, rUp = 30f, rFo = -110f, rTh = 16f, rSh = 16f).mirrored(),
                BEND.copy(lUp = -30f, lFo = 110f, rUp = 30f, rFo = -110f),
            ),
        )),
        m(DanceStyle.FITNESS, Move(
            "squat_reach", "Squat & Reach", Level.INTERMEDIATE,
            "Squat down low with a clap, then stand and reach for the sky.",
            listOf("Squat, clap", "Stand, reach up", "Squat, clap", "Stand, reach up"),
            listOf(
                Pose(lTh = -42f, lSh = 10f, rTh = 42f, rSh = -10f).arms(CLAP),
                Pose(lTh = -14f, lSh = -14f, rTh = 14f, rSh = 14f).arms(ARMS_UP),
                Pose(lTh = -42f, lSh = 10f, rTh = 42f, rSh = -10f).arms(CLAP),
                Pose(lTh = -14f, lSh = -14f, rTh = 14f, rSh = 14f).arms(ARMS_UP),
            ),
        )),
    )
}
