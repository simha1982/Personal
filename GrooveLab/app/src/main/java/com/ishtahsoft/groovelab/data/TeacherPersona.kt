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
    val outfit: Long,      // shirt/cap colour of the cartoon teacher
    val region: String,    // folder for that country's bundled teacher videos
)

object Teachers {
    private val INDIA = TeacherPersona("Guru", "Namaste!", Locale("en", "IN"), "🙏", 0xFFFF9933, "in")

    fun forCountry(country: String): TeacherPersona = when (country) {
        "India" -> INDIA
        "Sri Lanka" -> INDIA.copy(greeting = "Ayubowan!", region = "lk")
        "Nepal" -> INDIA.copy(greeting = "Namaste!", region = "np")
        "Bangladesh" -> INDIA.copy(greeting = "Nomoskar!", region = "bd")
        "United States" -> TeacherPersona("Coach Jay", "Hey there!", Locale.US, "🧢", 0xFF4DD0E1, "us")
        "Canada" -> TeacherPersona("Coach Jay", "Hey there!", Locale.CANADA, "🧢", 0xFFFF5252, "ca")
        "United Kingdom" -> TeacherPersona("Coach Sam", "Hiya!", Locale.UK, "🎩", 0xFF7C4DFF, "uk")
        "Australia" -> TeacherPersona("Coach Riley", "G'day!", Locale("en", "AU"), "🦘", 0xFF69F0AE, "au")
        "United Arab Emirates", "Saudi Arabia" -> TeacherPersona("Coach Zara", "Marhaba!", Locale("en", "AE"), "🌙", 0xFF26A69A, "ae")
        "Singapore", "Malaysia" -> TeacherPersona("Coach Mei", "Hello lah!", Locale("en", "SG"), "🌺", 0xFFFF4081, "sg")
        else -> TeacherPersona("Coach Groove", "Hello!", Locale.US, "🧑‍🏫", 0xFFFF80AB, "intl")
    }
}

/** The current teacher, set from the profile when the app starts or the country changes. */
object Coach {
    @Volatile var persona: TeacherPersona = Teachers.forCountry("")
    val name: String get() = persona.name
}
