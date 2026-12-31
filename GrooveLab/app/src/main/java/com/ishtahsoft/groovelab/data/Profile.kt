package com.ishtahsoft.groovelab.data

import com.ishtahsoft.groovelab.dance.DanceStyle
import com.ishtahsoft.groovelab.dance.DanceStyle.BHANGRA
import com.ishtahsoft.groovelab.dance.DanceStyle.BHARATANATYAM
import com.ishtahsoft.groovelab.dance.DanceStyle.BOLLYWOOD
import com.ishtahsoft.groovelab.dance.DanceStyle.FITNESS
import com.ishtahsoft.groovelab.dance.DanceStyle.FOLK
import com.ishtahsoft.groovelab.dance.DanceStyle.HIPHOP
import com.ishtahsoft.groovelab.dance.DanceStyle.KATHAK
import com.ishtahsoft.groovelab.dance.DanceStyle.KUCHIPUDI
import com.ishtahsoft.groovelab.dance.DanceStyle.WESTERN
import com.ishtahsoft.groovelab.dance.Level

val COUNTRIES = listOf(
    "India", "United States", "United Kingdom", "Canada", "Australia", "United Arab Emirates",
    "Singapore", "Malaysia", "Sri Lanka", "Nepal", "Bangladesh", "Saudi Arabia", "Other",
)

val GENDERS = listOf("Girl", "Boy", "Other", "Prefer not to say")

/** Dance styles in the order we suggest them for a country: local dances first. */
fun stylesFor(country: String): List<DanceStyle> = when (country) {
    "India" -> listOf(BOLLYWOOD, KUCHIPUDI, BHARATANATYAM, KATHAK, BHANGRA, FOLK, HIPHOP, WESTERN, FITNESS)
    "Sri Lanka", "Nepal", "Bangladesh" -> listOf(BOLLYWOOD, BHARATANATYAM, KATHAK, FOLK, BHANGRA, KUCHIPUDI, HIPHOP, WESTERN, FITNESS)
    "United Arab Emirates", "Saudi Arabia", "Singapore", "Malaysia" ->
        listOf(BOLLYWOOD, HIPHOP, FITNESS, WESTERN, BHANGRA, FOLK, BHARATANATYAM, KUCHIPUDI, KATHAK)
    else -> listOf(HIPHOP, WESTERN, FITNESS, BOLLYWOOD, BHANGRA, FOLK, BHARATANATYAM, KATHAK, KUCHIPUDI)
}

/** The hardest level we suggest for an age. Everyone can still open every move. */
fun levelFor(age: Int): Level = when {
    age in 1..11 -> Level.BEGINNER
    age in 12..15 -> Level.INTERMEDIATE
    else -> Level.ADVANCED
}
