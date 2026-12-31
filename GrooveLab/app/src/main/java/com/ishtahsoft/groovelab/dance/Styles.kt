package com.ishtahsoft.groovelab.dance

import com.ishtahsoft.groovelab.audio.BeatSynth

/** Dance styles. Indian classical and folk moves are simple beginner steps inspired by each form. */
enum class DanceStyle(val label: String, val emoji: String, val about: String, val beat: BeatSynth.Style) {
    BOLLYWOOD("Bollywood", "🎬", "Fun film-song moves: thumkas, light bulbs and shimmies.", BeatSynth.Style.DHOL),
    BHARATANATYAM("Bharatanatyam", "🪷", "Classical dance from Tamil Nadu. Starts from aramandi, the half-sitting position.", BeatSynth.Style.CLASSICAL),
    KUCHIPUDI("Kuchipudi", "🌺", "Graceful classical dance from Andhra Pradesh, with gliding steps and soft sways.", BeatSynth.Style.CLASSICAL),
    KATHAK("Kathak", "💫", "Classical dance from North India, famous for footwork (tatkar) and spins (chakkar).", BeatSynth.Style.CLASSICAL),
    BHANGRA("Bhangra", "🥁", "High-energy folk dance from Punjab. Hands up and bounce!", BeatSynth.Style.DHOL),
    FOLK("Garba & Folk", "🪘", "Garba, Dandiya and Kolatam: clapping and stick-tapping circle dances.", BeatSynth.Style.DHOL),
    WESTERN("Western", "🕺", "Classic steps used in pop, jazz and musical theatre.", BeatSynth.Style.POP),
    HIPHOP("Hip-hop", "🧢", "Street-dance grooves: waves, robot arms, slides and freezes.", BeatSynth.Style.HIPHOP),
    FITNESS("Dance Fitness", "💪", "Aerobic dance moves to get your heart pumping.", BeatSynth.Style.POP),
}

private val baseStyles = mapOf(
    "march_clap" to DanceStyle.FITNESS, "bounce_clap" to DanceStyle.FITNESS, "side_sway" to DanceStyle.FITNESS,
    "jumping_jack" to DanceStyle.FITNESS, "step_touch" to DanceStyle.WESTERN, "disco_point" to DanceStyle.WESTERN,
    "grapevine" to DanceStyle.WESTERN, "box_step" to DanceStyle.WESTERN, "kick_ball_change" to DanceStyle.WESTERN,
    "hop_shuffle" to DanceStyle.WESTERN, "arm_wave" to DanceStyle.HIPHOP, "heel_toe" to DanceStyle.HIPHOP,
    "robot" to DanceStyle.HIPHOP, "slide_glide" to DanceStyle.HIPHOP, "spin_freeze" to DanceStyle.HIPHOP,
    "bhangra" to DanceStyle.BHANGRA,
)

val Move.style: DanceStyle get() = baseStyles[id] ?: StyleMoves.styleOf[id] ?: DanceStyle.WESTERN

fun movesFor(style: DanceStyle): List<Move> = Moves.all.filter { it.style == style }
