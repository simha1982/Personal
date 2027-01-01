package com.ishtahsoft.groovelab.song

import com.ishtahsoft.groovelab.dance.DanceStyle
import com.ishtahsoft.groovelab.dance.Level
import com.ishtahsoft.groovelab.dance.Move
import com.ishtahsoft.groovelab.dance.Moves
import com.ishtahsoft.groovelab.dance.Routine
import com.ishtahsoft.groovelab.dance.Step
import com.ishtahsoft.groovelab.dance.movesFor

/** A dance made for one song. */
data class SongDance(
    val routine: Routine,
    val uniqueMoves: List<Move>,   // the steps to learn, in the order they first appear
    val danceBpm: Double,          // counts per minute (may be half or double the song's tempo)
    val beatMs: Double,
)

/**
 * Makes a dance for a song: quiet parts get easy steps, energetic parts (usually the chorus) get
 * the bigger moves. It reuses a small set of moves so children can learn the whole dance.
 */
object Choreographer {
    private const val MAX_PHRASES = 32   // about 4 minutes at 120 BPM

    fun make(title: String, info: BeatInfo, style: DanceStyle, maxLevel: Level, only: List<String> = emptyList()): SongDance {
        // Keep counts at a comfortable speed: very fast songs are danced at half time.
        var bpm = info.bpm
        var phraseFactor = 1
        if (bpm > 140) { bpm /= 2; phraseFactor = 2 }
        if (bpm < 65) { bpm *= 2; phraseFactor = 0 }
        val beatMs = 60_000.0 / bpm

        val fixed = only.mapNotNull { id -> Moves.all.firstOrNull { it.id == id } }
        val pool = fixed.ifEmpty { movesFor(style).ifEmpty { Moves.all } }
        val easy = pool.filter { it.level == Level.BEGINNER }.ifEmpty { pool }
        val allowed = pool.filter { it.level <= maxLevel }.ifEmpty { easy }
        val mid = allowed.filter { it.level <= Level.INTERMEDIATE }.ifEmpty { easy }
        val big = allowed.sortedByDescending { it.level }.ifEmpty { mid }

        // A small set per energy band: 1 intro move, 2 verse moves, 2 chorus moves.
        val intro = listOf(easy.first())
        val verse = mid.shuffled(kotlin.random.Random(title.hashCode())).take(2).ifEmpty { intro }
        val chorus = big.take(2).ifEmpty { verse }

        val energies = info.phraseEnergy
            .let {
                when (phraseFactor) {
                    2 -> it.chunked(2).map { c -> c.average().toFloat() }
                    0 -> it.flatMap { e -> listOf(e, e) }
                    else -> it
                }
            }
            .take(MAX_PHRASES)
            .ifEmpty { List(8) { 0.5f } }

        var verseTurn = 0; var chorusTurn = 0
        val steps = energies.mapIndexed { i, e ->
            val move = when {
                i == 0 || e < 0.3f -> intro.first()
                e < 0.7f -> verse[verseTurn++ % verse.size]
                else -> chorus[chorusTurn++ % chorus.size]
            }
            Step(move.id, if (move.frames.size >= 8) 1 else 2)
        }
        val unique = steps.map { it.moveId }.distinct().map { Moves.get(it) }
        val level = unique.maxOfOrNull { it.level } ?: Level.BEGINNER
        val routine = Routine(
            "song", title, level, bpm.toInt(),
            "A ${style.label} dance made for your song.", steps,
        )
        return SongDance(routine, unique, bpm, beatMs)
    }
}
