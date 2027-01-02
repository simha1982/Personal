package com.ishtahsoft.groovelab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ishtahsoft.groovelab.audio.BeatSynth
import com.ishtahsoft.groovelab.dance.Level
import com.ishtahsoft.groovelab.dance.Moves
import com.ishtahsoft.groovelab.dance.Routine
import com.ishtahsoft.groovelab.dance.Routines
import com.ishtahsoft.groovelab.dance.Timeline
import com.ishtahsoft.groovelab.data.Progress
import com.ishtahsoft.groovelab.data.badges
import com.ishtahsoft.groovelab.data.Usage
import com.ishtahsoft.groovelab.data.Coach

private fun styleFor(r: Routine) = when (r.id) {
    "desi_party", "bollywood_party", "garba_night" -> BeatSynth.Style.DHOL
    "classical_basics" -> BeatSynth.Style.CLASSICAL
    "robot_funk", "pro_combo" -> BeatSynth.Style.HIPHOP
    else -> BeatSynth.Style.POP
}

@Composable
fun DanceTab(progress: Progress, version: Int, onDance: (Routine, Boolean, BeatSynth.Style) -> Unit) {
    var diceLevel by remember { mutableStateOf(Level.BEGINNER) }
    val beat = rememberPreviewBeat(100)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Dance along", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Turn on the camera coach and ${Coach.name} will score every count.",
            color = Color.White.copy(alpha = 0.7f))
        Spacer(Modifier.height(12.dp))

        // Dance Dice
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Pink.copy(alpha = 0.18f)).padding(16.dp),
        ) {
            Text("🎲 Dance Dice", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Roll for 4 surprise moves. Every roll is a new dance!")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                Level.entries.forEach { l ->
                    FilterChip(selected = diceLevel == l, onClick = { diceLevel = l }, label = { Text(l.label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { Usage.event("dice_roll", mapOf("level" to diceLevel.name)); onDance(Routines.dice(diceLevel), false, BeatSynth.Style.POP) }) { Text("Roll & dance") }
                OutlinedButton(onClick = { Usage.event("dice_roll", mapOf("level" to diceLevel.name)); onDance(Routines.dice(diceLevel), true, BeatSynth.Style.POP) }) { Text("With camera") }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Routines", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Routines.all.forEach { r ->
            val stars = remember(version) { progress.bestStars(r.id) }
            val tl = remember(r) { Timeline(r) }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(20.dp)).background(Card).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TeacherMove(tl.at(beat % (tl.totalBeats - 4) + 4).move?.id, beat, tl.pose(beat % (tl.totalBeats - 4) + 4), Modifier.size(80.dp, 110.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("${r.level.label} · ${r.bpm} BPM · ${(tl.totalBeats * 60 / r.bpm)} sec",
                        color = levelColor(r.level.ordinal), fontSize = 13.sp)
                    Text(r.about, fontSize = 14.sp, color = Color.White.copy(alpha = 0.8f))
                    Text(r.steps.joinToString(" → ") { Moves.get(it.moveId).name }, fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.55f))
                    Text("★".repeat(stars) + "☆".repeat(3 - stars), color = Gold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onDance(r, false, styleFor(r)) }) { Text("Dance") }
                        Button(
                            onClick = { onDance(r, true, styleFor(r)) },
                            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night),
                        ) { Text("Camera coach") }
                    }
                }
            }
        }
    }
}

@Composable
fun ProgressTab(progress: Progress, version: Int) {
    val learned = progress.learned
    val threeStar = Routines.all.count { progress.bestStars(it.id) >= 3 }
    val list = badges(progress, Moves.all.size, Routines.all.size, threeStar)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("My progress", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("🔥", "${progress.streak}", "day streak", Modifier.weight(1f))
            Stat("💃", "${learned.size}/${Moves.all.size}", "moves", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("🎵", "${progress.routinesDone + progress.diceDone}", "dances", Modifier.weight(1f))
            Stat("⏱️", "${progress.danceSeconds / 60}", "minutes", Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Text("Badges", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        list.forEach { b ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (b.earned) Gold.copy(alpha = 0.2f) else Card).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (b.earned) "🏅" else "🔒", fontSize = 26.sp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(b.name, fontWeight = FontWeight.Bold)
                    Text(b.how, fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Stat(icon: String, value: String, label: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(Card).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(icon, fontSize = 26.sp)
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Gold)
        Text(label, fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
    }
}

@Composable
fun AboutTab(
    progress: Progress,
    onSoundChange: (Boolean) -> Unit,
    voiceOn: Boolean,
    onVoiceChange: (Boolean) -> Unit,
    onEditProfile: () -> Unit,
    shareUsage: Boolean,
    onShareUsageChange: (Boolean) -> Unit,
    onTeacherMode: () -> Unit,
) {
    var sound by remember { mutableStateOf(progress.soundOn) }
    var aiTips by remember { mutableStateOf(progress.aiTips) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Safety & settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        SettingRow("Music", "Play the built-in beats", sound) { sound = it; progress.soundOn = it; onSoundChange(it) }
        SettingRow("${Coach.name}'s voice", "Spoken lessons and feedback", voiceOn, onVoiceChange)
        SettingRow("Share anonymous usage data", "Helps us see which lessons are popular. No names or IDs.", shareUsage, onShareUsageChange)
        if (progress.age >= 13) {
            SettingRow("AI coaching tips", "After a camera practice, sends only your scores (no video) to get tips.", aiTips) {
                aiTips = it; progress.aiTips = it
            }
        }
        OutlinedButton(onClick = onEditProfile, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Text("Change age or country (${progress.age}, ${progress.country})")
        }
        OutlinedButton(onClick = onTeacherMode, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Text("📹 Teacher mode (for grown-ups): film real dance videos")
        }
        Spacer(Modifier.height(16.dp))
        Text("Dance safely", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        listOf(
            "Warm up first. Try the Warm-Up routine.",
            "Clear space around you. Move furniture and toys out of the way.",
            "Dance in trainers or bare feet on a non-slip floor. Spin only on a smooth floor.",
            "Drink water and take breaks.",
            "Stop if anything hurts, and tell a grown-up.",
            "When using the camera, prop the phone up safely so it can't fall.",
        ).forEach { Text("• $it", modifier = Modifier.padding(vertical = 3.dp)) }
        Spacer(Modifier.height(16.dp))
        Text("Privacy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "Groove Guru has no ads and no accounts. Your age, gender and country, your progress and your songs " +
                "stay only on this phone. The camera coach looks at your body on this phone only: no video or " +
                "photos are recorded, saved or sent anywhere.\n\n" +
                "To improve the app, it sends anonymous usage data to Ishtah Software Solutions' own server in " +
                "India: which screens, lessons and dances are used, the app version, Android version and " +
                "language. It has no name, account, device ID or advertising ID, so it can't be linked to you. " +
                "It is kept for 180 days, never shared or sold, and you can turn it off above.\n\n" +
                "YouTube songs on My Song are a list picked by Groove Guru. They play in YouTube's own player, " +
                "so YouTube's terms and privacy policy apply while one plays (youtube.com/t/terms, " +
                "policies.google.com/privacy), and YouTube may show ads. The app never downloads or records them.\n\n" +
                "Free songs on My Song are found with Openverse (openverse.org); only the dance style word is sent " +
                "in the search, nothing about you. The chosen song is downloaded to this phone to find its beat.\n\n" +
                "The teacher photos are made with AI. They show invented people, not real persons.\n\n" +
                "The camera practice report is made by the pose AI on this phone; no video is saved or sent. " +
                "If AI coaching tips are on, the app then sends only the numbers from the report (marks for each " +
                "move, arm and leg, beat timing, dance style and an age range like 9-12) to Ishtah Software " +
                "Solutions' server, which asks Groq's AI to write three tips. Nothing is stored. You can turn it off above.",
        )
        Spacer(Modifier.height(16.dp))
        Text("All dance moves, routines and beats in Groove Guru are original and made for this app.",
            color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        Text("Made by Ishtah Software Solutions", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
    }
}

@Composable
private fun SettingRow(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(sub, fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f))
        }
        Switch(checked = on, onCheckedChange = onChange)
    }
}
