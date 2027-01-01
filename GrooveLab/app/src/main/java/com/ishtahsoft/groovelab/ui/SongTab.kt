package com.ishtahsoft.groovelab.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ishtahsoft.groovelab.coach.Teacher
import com.ishtahsoft.groovelab.dance.DanceStyle
import com.ishtahsoft.groovelab.dance.Move
import com.ishtahsoft.groovelab.dance.poseAt
import com.ishtahsoft.groovelab.data.ChartSong
import com.ishtahsoft.groovelab.data.FreeSong
import com.ishtahsoft.groovelab.data.FreeSongs
import com.ishtahsoft.groovelab.data.Progress
import com.ishtahsoft.groovelab.data.TopSongs
import com.ishtahsoft.groovelab.data.Usage
import com.ishtahsoft.groovelab.data.levelFor
import com.ishtahsoft.groovelab.data.stylesFor
import com.ishtahsoft.groovelab.song.Choreographer
import com.ishtahsoft.groovelab.song.SongAnalyzer
import com.ishtahsoft.groovelab.song.SongDance
import com.ishtahsoft.groovelab.song.SongInfo
import kotlinx.coroutines.launch

/** Kept by the app so it survives opening a move lesson and coming back. */
class SongState {
    var info by mutableStateOf<SongInfo?>(null)
    var style by mutableStateOf<DanceStyle?>(null)
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var chart by mutableStateOf<List<ChartSong>?>(null)
    var chartCountry by mutableStateOf("")
    var looking by mutableStateOf<ChartSong?>(null)
    var free by mutableStateOf<List<FreeSong>?>(null)
    var freeFor by mutableStateOf<DanceStyle?>(null)
    var credit by mutableStateOf<FreeSong?>(null)
}

/**
 * "My Song": the child picks any song on their phone; the app finds its beat, makes a dance for
 * it, teaches the steps one by one, then they dance to the song, with or without the camera coach.
 */
@Composable
fun SongTab(
    state: SongState,
    progress: Progress,
    learned: Set<String>,
    teacher: Teacher,
    onLearn: (Move) -> Unit,
    onDance: (SongDance, SongInfo, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val styles = remember(progress.country) { stylesFor(progress.country) }
    val style = state.style ?: styles.first()
    val beat = rememberPreviewBeat(100)
    LaunchedEffect(progress.country) {
        if (state.chartCountry != progress.country || state.chart == null) {
            state.chart = TopSongs.load(context, progress.country)
            state.chartCountry = progress.country
        }
    }

    fun analyzeSong(getUri: suspend () -> Uri, title: String?, credit: FreeSong?) {
        state.busy = true; state.error = null
        teacher.say("Let me listen to your song.")
        scope.launch {
            runCatching { SongAnalyzer.analyze(context, getUri(), title) }
                .onSuccess { info ->
                    state.info = info
                    Usage.event("song_ready", mapOf("bpm" to (info.beats.bpm.toInt() / 10 * 10)))
                    val d = Choreographer.make(info.title, info.beats, style, levelFor(progress.age))
                    teacher.say(
                        "Your song has ${d.danceBpm.toInt()} beats per minute. I made a ${style.label} dance " +
                            "with ${d.uniqueMoves.size} steps. Let's learn them one by one!",
                    )
                }
                .onFailure { Usage.event("song_failed"); state.error = "I couldn't read that song. Try another one. (${it.message})" }
            state.credit = if (state.error == null) credit else null
            state.busy = false
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        Usage.event("song_pick")
        analyzeSong({ uri }, null, null)
    }
    LaunchedEffect(style) {
        if (state.freeFor != style || state.free == null) {
            state.free = null
            state.free = FreeSongs.search(style)
            state.freeFor = style
        }
    }

    val info = state.info
    val dance = remember(info, style) { info?.let { Choreographer.make(it.title, it.beats, style, levelFor(progress.age)) } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Dance to my song", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Pick any song saved on your phone. I'll find the beat, make a dance for it and teach you the steps.",
            color = Color.White.copy(alpha = 0.75f))
        Spacer(Modifier.height(12.dp))

        Text("Dance style", fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            styles.forEach { st ->
                FilterChip(selected = style == st, onClick = { state.style = st }, label = { Text("${st.emoji} ${st.label}") })
            }
        }
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = { picker.launch(arrayOf("audio/*")) },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text(if (info == null) "🎵 Pick a song from my phone" else "🎵 Pick another song", fontSize = 18.sp) }
        if (info != null && !state.busy) {
            OutlinedButton(onClick = { state.info = null; state.credit = null },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) { Text("🎶 Choose a free song instead") }
        }

        if (state.busy) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Text("Listening to your song and finding the beat…")
            }
        }
        state.error?.let { Text(it, color = Pink, modifier = Modifier.padding(top = 8.dp)) }

        val free = state.free
        if (info == null && !state.busy) {
            Spacer(Modifier.height(16.dp))
            Text("🎶 Free ${style.label} songs to dance to", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("No song on your phone? Tap one of these. They're free to use.", fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.65f))
            when {
                free == null -> Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("Finding songs…")
                }
                free.isEmpty() -> Text("I couldn't find free songs right now. Check the internet, or pick a song from your phone.",
                    color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(vertical = 6.dp))
                else -> free.forEach { song ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
                            .background(Night.copy(alpha = 0.5f))
                            .clickable {
                                Usage.event("free_song_pick", mapOf("style" to style.name))
                                analyzeSong({ FreeSongs.download(context, song) }, song.title, song)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("▶", color = Lime, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                        Column(Modifier.weight(1f)) {
                            Text(song.title, fontWeight = FontWeight.Bold, maxLines = 1)
                            val secs = song.durationMs / 1000
                            Text("${song.creator} · ${secs / 60}:${"%02d".format(secs % 60)}", fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.6f), maxLines = 1)
                        }
                    }
                }
            }
            Text("Free songs come from Openverse (Creative Commons and public domain music). " +
                "Groove Guru is made using Openverse but is not endorsed or certified by Openverse.",
                fontSize = 11.sp, color = Color.White.copy(alpha = 0.45f), modifier = Modifier.padding(top = 4.dp))
        }

        val chart = state.chart.orEmpty()
        if (info == null && chart.isNotEmpty() && !state.busy) {
            Spacer(Modifier.height(16.dp))
            val place = if (progress.country.isBlank() || progress.country == "Other") "the charts" else progress.country
            Text("🔥 Popular in $place now", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("These are in the charts. If you have one saved on your phone, tap it and pick it.", fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.65f))
            chart.forEachIndexed { i, song ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (state.looking == song) Card.copy(alpha = 1f) else Night.copy(alpha = 0.5f))
                        .clickable {
                            state.looking = song
                            Usage.event("chart_song_tap", mapOf("rank" to i + 1))
                            teacher.say("Great choice! Now find ${song.name} on your phone.")
                            picker.launch(arrayOf("audio/*"))
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${i + 1}", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                    Column(Modifier.weight(1f)) {
                        Text(song.name, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(song.artist, fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f), maxLines = 1)
                    }
                    Text("🎵", fontSize = 18.sp)
                }
            }
            Text("Chart: Apple Music Top Songs. Songs marked explicit are hidden. Grown-ups, please check new songs too.",
                fontSize = 11.sp, color = Color.White.copy(alpha = 0.45f), modifier = Modifier.padding(top = 4.dp))
        }

        if (info != null && dance != null && !state.busy) {
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card).padding(16.dp)) {
                Text(info.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                val secs = info.durationMs / 1000
                Text("${dance.danceBpm.toInt()} BPM · ${secs / 60}:${"%02d".format(secs % 60)} · ${style.label}",
                    color = Gold)
                state.credit?.let { c ->
                    Text("Music: ${c.credit}, via Openverse", fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
                }
                Spacer(Modifier.height(10.dp))
                Text("Step 1: learn these moves", fontWeight = FontWeight.Bold, color = Cyan)
                dance.uniqueMoves.forEachIndexed { i, m ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp))
                            .background(Night.copy(alpha = 0.5f)).clickable { onLearn(m) }.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TeacherMove(m.id, beat, poseAt(m.frames, beat), Modifier.size(56.dp, 76.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${i + 1}. ${m.name}", fontWeight = FontWeight.Bold)
                            Text(if (m.id in learned) "Learned ✓" else "Tap to learn", fontSize = 13.sp,
                                color = if (m.id in learned) Lime else Color.White.copy(alpha = 0.6f))
                        }
                        if (m.id in learned) Icon(Icons.Filled.Check, null, tint = Lime)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Step 2: dance to your song", fontWeight = FontWeight.Bold, color = Cyan)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    OutlinedButton(onClick = { onDance(dance, info, false) }) { Text("Dance") }
                    Button(
                        onClick = { onDance(dance, info, true) },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night),
                    ) { Text("Dance with camera coach") }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Your song is only played on this phone. It is never uploaded.", fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.5f))
    }
}
