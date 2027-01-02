package com.ishtahsoft.groovelab.data

import android.content.Context
import java.time.LocalDate

/** Everything is stored only on this phone. Nothing is sent anywhere. */
class Progress(context: Context) {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    var learned: Set<String>
        get() = prefs.getStringSet("learned", emptySet())!!.toSet()
        private set(v) { prefs.edit().putStringSet("learned", v).apply() }

    fun toggleLearned(id: String) {
        learned = if (id in learned) learned - id else learned + id
    }

    fun bestStars(routineId: String): Int = prefs.getInt("stars_$routineId", 0)
    val routinesDone: Int get() = prefs.getInt("routines_done", 0)
    val diceDone: Int get() = prefs.getInt("dice_done", 0)
    val danceSeconds: Long get() = prefs.getLong("dance_seconds", 0)
    val streak: Int get() {
        val last = prefs.getString("last_day", null)?.let(LocalDate::parse) ?: return 0
        val today = LocalDate.now()
        return if (last == today || last == today.minusDays(1)) prefs.getInt("streak", 0) else 0
    }
    val bestStreak: Int get() = prefs.getInt("best_streak", 0)

    var soundOn: Boolean
        get() = prefs.getBoolean("sound_on", true)
        set(v) { prefs.edit().putBoolean("sound_on", v).apply() }

    /**
     * Ask our server for AI-written tips after a camera practice (sends only anonymous scores).
     * Never for children under 13: the online AI service is for teens and adults only.
     */
    var aiTips: Boolean
        get() = age >= 13 && prefs.getBoolean("ai_tips", true)
        set(v) { prefs.edit().putBoolean("ai_tips", v).apply() }

    // Profile: asked once at first launch, kept only on this phone.
    var age: Int
        get() = prefs.getInt("age", 0)
        set(v) { prefs.edit().putInt("age", v).apply() }
    var gender: String
        get() = prefs.getString("gender", "") ?: ""
        set(v) { prefs.edit().putString("gender", v).apply() }
    var country: String
        get() = prefs.getString("country", "") ?: ""
        set(v) { prefs.edit().putString("country", v).apply() }
    val hasProfile: Boolean get() = age > 0 && country.isNotEmpty()

    var voiceOn: Boolean
        get() = prefs.getBoolean("voice_on", true)
        set(v) { prefs.edit().putBoolean("voice_on", v).apply() }

    /** Record a finished dance. [stars] is 1..3. */
    fun recordDance(routineId: String, stars: Int, seconds: Long) {
        val e = prefs.edit()
        when {
            routineId == "dice" -> e.putInt("dice_done", diceDone + 1)
            routineId.startsWith("move_") -> Unit // single-move practice: only best stars
            else -> e.putInt("routines_done", routinesDone + 1)
        }
        if (routineId != "dice" && stars > bestStars(routineId)) e.putInt("stars_$routineId", stars)
        e.putLong("dance_seconds", danceSeconds + seconds)
        val today = LocalDate.now()
        val last = prefs.getString("last_day", null)?.let(LocalDate::parse)
        val s = when (last) {
            today -> prefs.getInt("streak", 1)
            today.minusDays(1) -> prefs.getInt("streak", 0) + 1
            else -> 1
        }
        e.putString("last_day", today.toString()).putInt("streak", s)
        if (s > bestStreak) e.putInt("best_streak", s)
        e.apply()
    }

    fun recordPractice(seconds: Long) {
        prefs.edit().putLong("dance_seconds", danceSeconds + seconds).apply()
    }
}

data class Badge(val name: String, val how: String, val earned: Boolean)

fun badges(p: Progress, totalMoves: Int, totalRoutines: Int, threeStarCount: Int): List<Badge> = listOf(
    Badge("First Steps", "Finish any dance", p.routinesDone + p.diceDone >= 1),
    Badge("Move Collector", "Mark 5 moves as learned", p.learned.size >= 5),
    Badge("Move Master", "Learn all $totalMoves moves", p.learned.size >= totalMoves),
    Badge("Dice Roller", "Finish 3 Dance Dice challenges", p.diceDone >= 3),
    Badge("On Fire", "Dance 3 days in a row", p.bestStreak >= 3),
    Badge("Dedicated", "Dance 7 days in a row", p.bestStreak >= 7),
    Badge("Superstar", "Get 3 stars on every routine", threeStarCount >= totalRoutines),
    Badge("Marathon", "Dance for 30 minutes in total", p.danceSeconds >= 1800),
)
