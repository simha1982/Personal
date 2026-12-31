package com.ishtahsoft.groovelab.data

import java.util.Locale

/**
 * The dance teacher a child meets, chosen by the country picked at first launch: name, greeting,
 * spoken accent and look. Real teacher videos filmed for that country are used first (see MoveMedia).
 */
data class TeacherPersona(
    val name: String,
    val greeting: String,
    val locale: Locale,
    val emoji: String,
    val outfit: Long,      // main top colour
    val region: String,    // folder for that country's bundled teacher videos
    val look: Look = Look(),
)

/** How the drawn teacher character looks: skin, hair and a modest dance outfit. */
data class Look(
    val skin: Long = 0xFFC68642,
    val hair: Long = 0xFF2B1B14,
    val top: Long = 0xFFFF9933,
    val trim: Long = 0xFFFFD54F,
    val pants: Long = 0xFFF5F5F5,
    val shoes: Long = 0xFF5D4037,
    val longTop: Boolean = false,   // kurta / tunic that reaches the thighs
    val fullSleeves: Boolean = false,
    val bun: Boolean = false,
)

object Teachers {
    private val INDIA = TeacherPersona(
        "Guru", "Namaste!", Locale("en", "IN"), "🙏", 0xFFFF9933, "in",
        Look(skin = 0xFFB97A4A, top = 0xFFFF9933, trim = 0xFFFFD54F, pants = 0xFFFFF8E1, shoes = 0xFF8D6E63,
            longTop = true, fullSleeves = false, bun = true),
    )

    fun forCountry(country: String): TeacherPersona = when (country) {
        "India" -> INDIA
        "Sri Lanka" -> INDIA.copy(greeting = "Ayubowan!", region = "lk")
        "Nepal" -> INDIA.copy(greeting = "Namaste!", region = "np")
        "Bangladesh" -> INDIA.copy(greeting = "Nomoskar!", region = "bd")
        "United States" -> TeacherPersona("Coach Jay", "Hey there!", Locale.US, "🧢", 0xFF4DD0E1, "us",
            Look(skin = 0xFF8D5524, hair = 0xFF1B1B1B, top = 0xFF00ACC1, trim = 0xFFFFFFFF, pants = 0xFF283593, shoes = 0xFFFFFFFF))
        "Canada" -> TeacherPersona("Coach Jay", "Hey there!", Locale.CANADA, "🧢", 0xFFFF5252, "ca",
            Look(skin = 0xFFE0AC69, hair = 0xFF4E342E, top = 0xFFE53935, trim = 0xFFFFFFFF, pants = 0xFF37474F, shoes = 0xFFFFFFFF))
        "United Kingdom" -> TeacherPersona("Coach Sam", "Hiya!", Locale.UK, "🎩", 0xFF7C4DFF, "uk",
            Look(skin = 0xFFF1C27D, hair = 0xFF6D4C41, top = 0xFF7C4DFF, trim = 0xFFFFFFFF, pants = 0xFF424242, shoes = 0xFF212121))
        "Australia" -> TeacherPersona("Coach Riley", "G'day!", Locale("en", "AU"), "🦘", 0xFF69F0AE, "au",
            Look(skin = 0xFFF1C27D, hair = 0xFFC49A6C, top = 0xFF43A047, trim = 0xFFFFD54F, pants = 0xFF1565C0, shoes = 0xFFFFFFFF))
        "United Arab Emirates", "Saudi Arabia" -> TeacherPersona("Coach Zara", "Marhaba!", Locale("en", "AE"), "🌙", 0xFF26A69A, "ae",
            Look(skin = 0xFFD1A06B, top = 0xFF26A69A, trim = 0xFFFFD54F, pants = 0xFF37474F, shoes = 0xFF212121,
                longTop = true, fullSleeves = true))
        "Singapore", "Malaysia" -> TeacherPersona("Coach Mei", "Hello lah!", Locale("en", "SG"), "🌺", 0xFFFF4081, "sg",
            Look(skin = 0xFFF0C8A0, hair = 0xFF1B1B1B, top = 0xFFFF4081, trim = 0xFFFFFFFF, pants = 0xFF263238, shoes = 0xFFFFFFFF))
        else -> TeacherPersona("Coach Groove", "Hello!", Locale.US, "🧑‍🏫", 0xFFFF80AB, "intl",
            Look(skin = 0xFFC68642, top = 0xFFAB47BC, trim = 0xFFFFFFFF, pants = 0xFF263238, shoes = 0xFFFFFFFF))
    }
}

/** The current teacher, set from the profile when the app starts or the country changes. */
object Coach {
    @Volatile var persona: TeacherPersona = Teachers.forCountry("")
    val name: String get() = persona.name
}
