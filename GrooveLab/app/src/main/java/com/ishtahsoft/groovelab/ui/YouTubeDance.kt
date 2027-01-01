package com.ishtahsoft.groovelab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.ishtahsoft.groovelab.dance.Move
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ishtahsoft.groovelab.audio.TapTempo
import com.ishtahsoft.groovelab.audio.YouTubeClock
import com.ishtahsoft.groovelab.audio.YouTubePlayer
import com.ishtahsoft.groovelab.coach.Teacher
import com.ishtahsoft.groovelab.dance.DanceStyle
import com.ishtahsoft.groovelab.data.Progress
import com.ishtahsoft.groovelab.data.Usage
import com.ishtahsoft.groovelab.data.YtSong
import com.ishtahsoft.groovelab.data.levelFor
import com.ishtahsoft.groovelab.song.BeatInfo
import com.ishtahsoft.groovelab.song.Choreographer
import kotlinx.coroutines.delay

/**
 * Dance to a YouTube song: the song plays in YouTube's own player at the top. The child taps
 * along to the beat, Guru makes a dance for that tempo, then dances with the video.
 */
/** Kept by the app while a YouTube song is open, so a step lesson can be opened and closed. */
class YtSession(context: android.content.Context, val song: YtSong, val style: DanceStyle) {
    val player = YouTubePlayer(context, song.id)
    val taps = mutableStateListOf<Double>()
    var tempo by mutableStateOf<TapTempo.Result?>(null)
    var camera by mutableStateOf(false)
    var slow by mutableStateOf(false)
    fun close() = player.release()
}

@Composable
fun YouTubeDanceScreen(yt: YtSession, progress: Progress, teacher: Teacher, onLearn: (Move) -> Unit, onNext: (() -> Unit)? = null, onExit: () -> Unit) {
    val song = yt.song; val style = yt.style; val player = yt.player
    var err by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(player) { while (true) { err = player.error; delay(500) } }

    val taps = yt.taps
    var go by remember { mutableIntStateOf(0) }
    // Guru already knows some songs' tempo: then a few taps only find where the beat falls.
    val known = song.bpm?.let { if (it > 140) it / 2 else it }
    val need = if (known != null) 4 else 6
    val dance = remember(yt.tempo, song.id, style) {
        val t = yt.tempo ?: return@remember null
        val beatMs = 60_000.0 / t.bpm
        val beats = ((song.secs.coerceAtLeast(60) * 1000 - t.firstBeatMs) / beatMs).toInt()
        val phrases = (beats / 8 - 1).coerceIn(4, 40)
        val energy = List(phrases) { i -> if (i == 0) 0.2f else if (i % 4 < 2) 0.5f else 0.85f }
        Choreographer.make(song.title, BeatInfo(t.bpm, t.firstBeatMs, energy), style, levelFor(progress.age), song.moves)
    }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            IconButton(onClick = onExit) { Icon(Icons.Filled.Close, "Close") }
            Column(Modifier.weight(1f)) {
                Text(song.title, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(song.channel + " · YouTube", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f), maxLines = 1)
            }
        }
        // YouTube's player, always visible, with its own controls.
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)) {
            AndroidView(factory = { (player.view.parent as? android.view.ViewGroup)?.removeView(player.view); player.view }, modifier = Modifier.fillMaxSize())
        }
        err?.let {
            Column(Modifier.padding(12.dp)) {
                Text("This video can't play here right now (YouTube code $it).", color = Pink)
                if (onNext != null) Button(onClick = onNext, modifier = Modifier.padding(top = 6.dp)) { Text("▶ Try the next song") }
            }
        }

        val t = yt.tempo
        Box(Modifier.fillMaxWidth().weight(1f)) {
            if (song.follow) {
                FollowAlong(yt, teacher)
            } else if (go > 0 && t != null && dance != null) {
                LaunchedEffect(go) { player.speed(if (yt.slow) 0.75 else 1.0); Usage.event("youtube_dance", mapOf("style" to style.name, "camera" to yt.camera, "slow" to yt.slow)) }
                SessionScreen(dance.routine, yt.camera, { YouTubeClock(player, dance.beatMs, t.firstBeatMs) }, progress, teacher) { onExit() }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("1. Press play on the video.  2. Tap the big button on every beat, like clapping along.",
                        textAlign = TextAlign.Center, color = Color.White.copy(alpha = 0.85f))
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (!player.playing) { player.play(); return@Button }
                            val now = player.nowMs()
                            if (taps.isNotEmpty() && now - taps.last() > 2000) taps.clear()
                            taps.add(now)
                            if (taps.size > 16) taps.removeAt(0)
                            yt.tempo = if (known != null) TapTempo.fitPhase(taps, known) else TapTempo.fit(taps)
                        },
                        modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(24.dp)),
                    ) { Text(if (taps.isEmpty()) "👏 Tap on the beat" else "👏 ${taps.size}", fontSize = 26.sp, fontWeight = FontWeight.Black) }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            t == null || taps.size < need -> "Tap ${need - taps.size} more times on the beat so I can feel it."
                            else -> "Got it: ${t.bpm.toInt()} beats a minute!"
                        }, color = Gold,
                    )
                    if (dance != null && taps.size >= need) {
                        Spacer(Modifier.height(12.dp))
                        Text("Steps for this song (${dance.uniqueMoves.size})", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                        Text(if (song.moves.isNotEmpty()) "This practice track is for exactly these steps. Learn them, then dance with the video."
                            else "These are Guru's ${style.label} steps to this song's beat, not the dance from the film. Learn each one, then dance with the video.",
                            fontSize = 12.sp, color = Color.White.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth())
                        dance.uniqueMoves.forEachIndexed { i, m ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
                                .background(Night.copy(alpha = 0.5f)).clickable { player.pause(); onLearn(m) }
                                .padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${i + 1}", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(m.name, fontWeight = FontWeight.Bold)
                                    Text(m.about, fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f), maxLines = 2)
                                }
                                Text("Learn ›", color = Lime)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !yt.camera, onClick = { yt.camera = false }, label = { Text("Just dance") })
                        FilterChip(selected = yt.camera, onClick = { yt.camera = true }, label = { Text("📷 Camera coach") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !yt.slow, onClick = { yt.slow = false }, label = { Text("Full speed") })
                        FilterChip(selected = yt.slow, onClick = { yt.slow = true }, label = { Text("🐢 Slow practice") })
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { player.pause(); go++ }, enabled = t != null && taps.size >= need,
                        modifier = Modifier.fillMaxWidth()) { Text("Make my dance and start", fontSize = 18.sp) }
                    Spacer(Modifier.height(8.dp))
                    Text("The song plays in YouTube's player. Guru never downloads or records it.",
                        fontSize = 11.sp, color = Color.White.copy(alpha = 0.5f), textAlign = TextAlign.Center)
                }
            }
        }
    }
}


/**
 * Dance along: a dancer in the video shows the song's real steps, so the child copies the video.
 * With the camera on, Guru scores how well they keep moving (it can't see the video's dance).
 */
@Composable
private fun FollowAlong(yt: YtSession, teacher: Teacher) {
    val player = yt.player
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<com.ishtahsoft.groovelab.coach.FollowCoach.Result?>(null) }
    val coach = remember { mutableStateOf(com.ishtahsoft.groovelab.coach.FollowCoach()) }
    var meter by remember { mutableStateOf(0f) }

    fun finish() {
        running = false
        if (yt.camera) {
            val r = coach.value.result()
            result = r
            teacher.say("Well done! " + r.lines.take(2).joinToString(" "))
            Usage.event("follow_done", mapOf("stars" to r.stars))
        } else teacher.say("Brilliant dancing! Want to try again with the camera coach?")
    }
    LaunchedEffect(running) {
        while (running) { if (player.ended) finish(); delay(400) }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("👯 Dance along", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text("The dancer in the video shows this song's steps. Copy them like a mirror! Use Slow practice to learn, then full speed.",
            textAlign = TextAlign.Center, color = Color.White.copy(alpha = 0.8f))
        Spacer(Modifier.height(8.dp))
        if (!running) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !yt.camera, onClick = { yt.camera = false }, label = { Text("Just dance") })
                FilterChip(selected = yt.camera, onClick = { yt.camera = true }, label = { Text("📷 Camera coach") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !yt.slow, onClick = { yt.slow = false }, label = { Text("Full speed") })
                FilterChip(selected = yt.slow, onClick = { yt.slow = true }, label = { Text("🐢 Slow practice") })
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                result = null; coach.value = com.ishtahsoft.groovelab.coach.FollowCoach()
                player.speed(if (yt.slow) 0.75 else 1.0); player.restart(); running = true
                Usage.event("follow_start", mapOf("camera" to yt.camera, "slow" to yt.slow))
            }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("▶ Start dancing", fontSize = 18.sp) }
        } else {
            Button(onClick = { player.pause(); finish() }, modifier = Modifier.fillMaxWidth()) { Text("■ I'm done") }
        }
        if (running && yt.camera) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black)) {
                CameraPermissionGate {
                    CameraCoachView(
                        limbScores = emptyMap(),
                        onFrame = { f -> coach.value.add(f.points, android.os.SystemClock.elapsedRealtime()); meter = coach.value.now },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Text(if (meter > 0.25f) "💃 Moving!" else "Keep moving!", color = if (meter > 0.25f) Lime else Gold,
                    fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopStart).padding(10.dp))
            }
        }
        result?.let { r ->
            Spacer(Modifier.height(12.dp))
            Text("⭐".repeat(r.stars), fontSize = 28.sp)
            Text("Energy score ${r.score}", fontWeight = FontWeight.Bold, color = Gold)
            r.lines.forEach { Text("• $it", modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) }
        }
    }
}
