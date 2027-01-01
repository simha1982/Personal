package com.ishtahsoft.groovelab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ishtahsoft.groovelab.dance.Moves
import com.ishtahsoft.groovelab.dance.poseAt
import com.ishtahsoft.groovelab.data.COUNTRIES
import com.ishtahsoft.groovelab.data.GENDERS
import com.ishtahsoft.groovelab.data.Progress

/** First launch: a few questions to suggest the right dances. Answers stay on this phone. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(progress: Progress, onDone: () -> Unit) {
    var age by remember { mutableIntStateOf(progress.age) }
    var gender by remember { mutableStateOf(progress.gender) }
    var country by remember { mutableStateOf(progress.country) }
    val beat = rememberPreviewBeat(100)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TeacherMove("light_bulb", beat, poseAt(Moves.get("light_bulb").frames, beat), Modifier.fillMaxWidth().height(170.dp))
        Text("Welcome to Groove Guru!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("I'm your dance teacher. Tell me a little about you so I can pick your dances, and the right teacher for you.",
            color = Color.White.copy(alpha = 0.8f))

        Spacer(Modifier.height(16.dp))
        Text("How old are you?", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (9..20).forEach { a ->
                FilterChip(selected = age == a, onClick = { age = a }, label = { Text(if (a == 20) "20+" else "$a") })
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("You are a… (optional)", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GENDERS.forEach { g -> FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) }) }
        }

        Spacer(Modifier.height(12.dp))
        Text("Which country are you from?", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            COUNTRIES.forEach { c -> FilterChip(selected = country == c, onClick = { country = c }, label = { Text(c) }) }
        }

        Spacer(Modifier.height(12.dp))
        Text("Your answers stay on this phone. No sign-in, no ads. The app only sends anonymous usage data, like which lessons are used (turn it off in Safety).", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        Button(
            enabled = age > 0 && country.isNotEmpty(),
            onClick = {
                progress.age = age; progress.gender = gender; progress.country = country
                onDone()
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text("Let's dance!", fontSize = 18.sp) }
    }
}
