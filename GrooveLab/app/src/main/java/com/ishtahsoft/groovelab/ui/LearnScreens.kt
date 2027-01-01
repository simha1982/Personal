package com.ishtahsoft.groovelab.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ishtahsoft.groovelab.audio.BeatEngine
import com.ishtahsoft.groovelab.audio.BeatSynth
import com.ishtahsoft.groovelab.dance.LEAD
import com.ishtahsoft.groovelab.dance.Level
import com.ishtahsoft.groovelab.dance.Move
import com.ishtahsoft.groovelab.dance.Moves
import com.ishtahsoft.groovelab.dance.Pose
import com.ishtahsoft.groovelab.dance.poseAt
import com.ishtahsoft.groovelab.coach.Teacher
import com.ishtahsoft.groovelab.data.Progress
import com.ishtahsoft.groovelab.data.Usage
import com.ishtahsoft.groovelab.data.Coach
import com.ishtahsoft.groovelab.data.MoveMedia
import androidx.compose.ui.platform.LocalContext
import com.ishtahsoft.groovelab.data.levelFor
import com.ishtahsoft.groovelab.data.stylesFor
import com.ishtahsoft.groovelab.dance.movesFor
import com.ishtahsoft.groovelab.dance.style
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.saveable.rememberSaveable

@Composable
fun LearnTab(progress: Progress, learned: Set<String>, onOpen: (Move) -> Unit) {
    val beat = rememberPreviewBeat(96)
    val styles = remember(progress.country) { stylesFor(progress.country) }
    var style by rememberSaveable { mutableStateOf(styles.first()) }
    val moves = movesFor(style)
    val suggestLevel = levelFor(progress.age)
    val firstToLearn = moves.filter { it.level <= suggestLevel && it.id !in learned }.minByOrNull { it.level }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(2) }) {
            Column {
                Text("Learn to dance", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${learned.size} of ${Moves.all.size} moves learned", color = Color.White.copy(alpha = 0.7f))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    styles.forEachIndexed { i, st ->
                        FilterChip(
                            selected = style == st, onClick = { style = st; Usage.event("style_select", mapOf("style" to st.name)) },
                            label = { Text("${st.emoji} ${st.label}" + if (i < 3) " ★" else "") },
                        )
                    }
                }
                Text(style.about, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    TeacherPortrait(style, Modifier.size(96.dp, 140.dp).clip(RoundedCornerShape(16.dp)))
                    Spacer(Modifier.width(12.dp))
                    Text("${Coach.persona.greeting} I'm ${Coach.name}, your ${style.label} teacher.",
                        fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                }
                if (firstToLearn != null) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp))
                            .background(Cyan.copy(alpha = 0.15f)).clickable { onOpen(firstToLearn) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TeacherAvatar(style, 52.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${Coach.name} suggests", color = Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Start with ${firstToLearn.name}. Tap and I'll teach you!")
                        }
                    }
                }
            }
        }
        Level.entries.forEach { level ->
            val inLevel = moves.filter { it.level == level }
            if (inLevel.isNotEmpty()) {
                item(span = { GridItemSpan(2) }) { LevelHeader(level) }
                items(inLevel, key = { it.id }) { move ->
                    MoveCard(move, beat, move.id in learned) { onOpen(move) }
                }
            }
        }
    }
}

@Composable
fun LevelHeader(level: Level) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(levelColor(level.ordinal)))
        Spacer(Modifier.width(8.dp))
        Text(level.label, style = MaterialTheme.typography.titleMedium, color = levelColor(level.ordinal))
        Spacer(Modifier.width(6.dp))
        Text("★".repeat(level.stars), color = levelColor(level.ordinal))
    }
}

@Composable
private fun MoveCard(move: Move, beat: Float, learned: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Card)
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Box {
            TeacherMove(move.id, beat, poseAt(move.frames, beat), Modifier.fillMaxWidth().height(130.dp))
            if (learned) {
                Icon(Icons.Filled.Check, "Learned", tint = Night,
                    modifier = Modifier.align(Alignment.TopEnd).clip(CircleShape).background(Lime).padding(2.dp).size(18.dp))
            }
        }
        Text(move.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("${move.frames.size} counts", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
    }
}

@Composable
fun MoveScreen(
    move: Move,
    progress: Progress,
    teacher: Teacher,
    learned: Boolean,
    onToggleLearned: () -> Unit,
    onPractice: (camera: Boolean, bpm: Int, style: BeatSynth.Style) -> Unit,
    onBack: () -> Unit,
) {
    val engine = remember { BeatEngine() }
    var playing by remember { mutableStateOf(false) }
    var bpm by remember { mutableIntStateOf(if (move.level == Level.BEGINNER) 90 else 80) }
    var style by remember { mutableStateOf(move.style.beat) }
    var mirror by remember { mutableStateOf(true) }
    var beat by remember { mutableFloatStateOf(-LEAD) }
    var playedFrom by remember { mutableStateOf(0L) }
    // Lesson: Guru explains each count while the dancer holds that position.
    var teaching by remember { mutableStateOf(false) }
    var teachIndex by remember { mutableIntStateOf(0) }
    var coachLine by remember { mutableStateOf("Tap \"Teach me\" and I'll show you this move step by step.") }
    val teachBeat by animateFloatAsState(teachIndex.toFloat(), tween(650), label = "teach")

    fun stop() {
        if (playing) progress.recordPractice((System.currentTimeMillis() - playedFrom) / 1000)
        engine.stop(); playing = false
    }
    fun start() {
        engine.muted = !progress.soundOn
        engine.start(bpm, style); playing = true; playedFrom = System.currentTimeMillis()
    }

    val scope = rememberCoroutineScope()
    var lesson by remember { mutableStateOf<Job?>(null) }
    fun endLesson() { lesson?.cancel(); lesson = null; teaching = false; teacher.stop() }
    fun startLesson() {
        endLesson()
        lesson = scope.launch {
            stop()
            teachIndex = 0
            teaching = true
            Usage.event("lesson_start", mapOf("move" to move.id))
            coachLine = "${Coach.persona.greeting} Let's learn ${move.name}! ${move.about}"
            teacher.sayAndWait(coachLine)
            for (i in move.counts.indices) {
                teachIndex = i
                coachLine = "Count ${i + 1}: ${move.counts[i]}"
                teacher.sayAndWait(coachLine)
                delay(500)
            }
            Usage.event("lesson_complete", mapOf("move" to move.id))
            coachLine = "Now let's try it slowly with the music. Copy me like a mirror!"
            teacher.sayAndWait(coachLine)
            teaching = false
            bpm = 72
            start()
            delay((move.frames.size * 2 * 60_000L) / 72 + 600)
            stop()
            coachLine = "Well done! When you're ready, tap \"Practise with camera\" and I'll watch you and tell you how you're doing."
            teacher.say(coachLine)
            lesson = null
        }
    }

    DisposableEffect(Unit) { onDispose { stop(); teacher.stop() } }
    OnBackground { stop(); endLesson() }
    LaunchedEffect(playing) {
        while (playing) withFrameNanos { beat = engine.beat() }
    }

    val context = LocalContext.current
    val video = remember(move.id) { MoveMedia.find(context, move.id) }
    var useVideo by remember { mutableStateOf(true) }
    val idleBeat = if (video != null && useVideo && !playing) rememberPreviewBeat(video.bpm) else 0f
    val shownBeat = if (teaching) teachBeat else beat
    val pose = poseAt(move.frames, shownBeat).let { if (mirror) it.mirrored() else it }
    val countIndex = if (teaching) teachIndex
        else (((beat + 0.25f).toInt() % move.frames.size) + move.frames.size) % move.frames.size
    val showCount = playing || teaching

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") }
            Column(Modifier.weight(1f)) {
                Text(move.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${move.level.label} " + "★".repeat(move.level.stars), color = levelColor(move.level.ordinal))
            }
        }
        Text(move.about, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(vertical = 8.dp))

        Box(
            Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(24.dp)).background(Card),
            contentAlignment = Alignment.TopStart,
        ) {
            if (video != null && useVideo) {
                MoveVideoView(
                    video = video, loopCounts = move.frames.size * 2,
                    beat = { if (playing) beat else idleBeat }, bpm = if (playing) bpm else video.bpm,
                    holdCount = if (teaching) teachIndex else null, mirror = mirror,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                TeacherMove(move.id, if (playing) beat else idleBeat, pose, Modifier.fillMaxSize().padding(12.dp))
            }
            if (video != null && useVideo && video.ai) {
                Text("AI-made video", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                        .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
            }
            if (showCount) {
                Text("${countIndex + 1}", fontSize = 44.sp, fontWeight = FontWeight.Black, color = Gold,
                    modifier = Modifier.padding(16.dp))
            }
        }

        if (video != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                FilterChip(selected = useVideo, onClick = { useVideo = true }, label = { Text(if (video.ai) "🎬 Moving teacher" else "📹 Real dancer") })
                FilterChip(selected = !useVideo, onClick = { useVideo = false }, label = { Text("Photo") })
            }
        }
        // Guru's speech bubble.
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp))
                .background(Cyan.copy(alpha = 0.15f)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TeacherAvatar(move.style, 56.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(Coach.name, fontWeight = FontWeight.Bold, color = Cyan, fontSize = 13.sp)
                Text(coachLine)
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { if (lesson != null) endLesson() else startLesson() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Night),
        ) { Text(if (lesson != null) "Stop lesson" else "1. Teach me", fontSize = 18.sp) }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { endLesson(); if (playing) stop() else { start(); Usage.event("beat_practice", mapOf("move" to move.id)) } },
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            if (!playing) Icon(Icons.Filled.PlayArrow, null)
            Text(if (playing) "Stop" else "2. Practise with the beat", fontSize = 18.sp)
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { endLesson(); stop(); onPractice(true, bpm, style) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night),
        ) { Text("3. Practise with camera", fontSize = 18.sp) }
        val best = progress.bestStars("move_${move.id}")
        if (best > 0) Text("Your best: " + "★".repeat(best) + "☆".repeat(3 - best), color = Gold,
            modifier = Modifier.padding(top = 4.dp))

        Spacer(Modifier.height(12.dp))
        Text("Counts", style = MaterialTheme.typography.titleMedium)
        move.counts.forEachIndexed { i, c ->
            val now = showCount && i == countIndex
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (now) Pink.copy(alpha = 0.3f) else Color.Transparent).padding(8.dp),
            ) {
                Text("${i + 1}", fontWeight = FontWeight.Bold, color = Gold, modifier = Modifier.width(28.dp))
                Text(c)
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Speed: $bpm BPM " + when { bpm < 80 -> "(slow)"; bpm < 110 -> "(normal)"; else -> "(fast)" })
        Slider(
            value = bpm.toFloat(), valueRange = 60f..140f, steps = 15,
            onValueChange = { bpm = it.toInt() },
            onValueChangeFinished = { if (playing) { stop(); start() } },
        )
        Text("Beat")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BeatSynth.Style.entries.forEach { s ->
                FilterChip(selected = style == s, onClick = { style = s; if (playing) { stop(); start() } },
                    label = { Text(s.label) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Mirror mode")
                Text("Copy the dancer like a mirror", fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f))
            }
            Switch(checked = mirror, onCheckedChange = { mirror = it })
        }

        if (learned) {
            OutlinedButton(onClick = onToggleLearned, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Check, null, tint = Lime); Text("  Learned! Tap to undo")
            }
        } else {
            Button(
                onClick = onToggleLearned, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Night),
            ) { Text("I learned this move!") }
        }
        Spacer(Modifier.height(24.dp))
    }
}
