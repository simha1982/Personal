package com.ishtahsoft.groovelab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ishtahsoft.groovelab.audio.BeatClock
import com.ishtahsoft.groovelab.coach.Check
import com.ishtahsoft.groovelab.coach.CountScorer
import com.ishtahsoft.groovelab.coach.Limb
import com.ishtahsoft.groovelab.coach.PerformanceAnalyzer
import com.ishtahsoft.groovelab.coach.PoseCoach
import com.ishtahsoft.groovelab.coach.PracticeRecorder
import com.ishtahsoft.groovelab.coach.Report
import com.ishtahsoft.groovelab.coach.Teacher
import com.ishtahsoft.groovelab.dance.COUNT_IN
import com.ishtahsoft.groovelab.dance.Moves
import com.ishtahsoft.groovelab.dance.Routine
import com.ishtahsoft.groovelab.dance.Timeline
import com.ishtahsoft.groovelab.data.AiTips
import com.ishtahsoft.groovelab.data.Progress
import com.ishtahsoft.groovelab.dance.style
import com.ishtahsoft.groovelab.data.Usage
import kotlin.math.floor

private enum class Phase { READY, DANCING, DONE }

/**
 * A dance-along: count-in, the beat, the on-screen dancer and, with the camera on, Guru
 * watching and giving feedback on every count.
 */
@Composable
fun SessionScreen(
    routine: Routine,
    useCamera: Boolean,
    makeClock: () -> BeatClock,
    progress: Progress,
    teacher: Teacher,
    onExit: () -> Unit,
) {
    val engine = remember { makeClock() }
    val timeline = remember(routine) { Timeline(routine) }
    val scorer = remember { CountScorer() }
    val recorder = remember { PracticeRecorder() }
    var report by remember { mutableStateOf<Report?>(null) }
    var showReport by remember { mutableStateOf(false) }
    var aiTips by remember { mutableStateOf<List<String>?>(null) }
    var aiLoading by remember { mutableStateOf(false) }
    LaunchedEffect(report) {
        val r = report ?: return@LaunchedEffect
        if (!progress.aiTips) return@LaunchedEffect
        aiLoading = true
        val style = timeline.routine.steps.map { Moves.get(it.moveId).style.label }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: "Western"
        aiTips = AiTips.fetch(r, style, progress.age)
        aiLoading = false
    }
    var phase by remember { mutableStateOf(Phase.READY) }
    var beat by remember { mutableFloatStateOf(0f) }
    var feedback by remember { mutableStateOf("") }
    var lastCheck by remember { mutableStateOf<Check?>(null) }
    var limbScores by remember { mutableStateOf<Map<Limb, Float>>(emptyMap()) }
    var startedAt by remember { mutableStateOf(0L) }
    var selfStars by remember { mutableIntStateOf(0) }
    var spokenCount by remember { mutableIntStateOf(-1) }

    fun stopAll() { engine.stop(); teacher.stop() }
    DisposableEffect(Unit) { onDispose { stopAll() } }
    OnBackground { if (phase == Phase.DANCING) { stopAll(); phase = Phase.READY; scorer.reset() } }

    LaunchedEffect(phase) {
        if (phase != Phase.DANCING) return@LaunchedEffect
        while (phase == Phase.DANCING) {
            withFrameNanos { beat = engine.beat() }
            if (beat >= timeline.totalBeats + 0.5f) {
                engine.stop()
                phase = Phase.DONE
                Usage.event("dance_finish", mapOf("kind" to Usage.kind(routine.id), "camera" to useCamera))
                if (useCamera && scorer.counted > 0) Usage.event("camera_score", mapOf("stars" to PoseCoach.stars(scorer.average)))
                val secs = (System.currentTimeMillis() - startedAt) / 1000
                if (useCamera) {
                    report = PerformanceAnalyzer.analyze(
                        recorder.frames, { b -> timeline.pose(b).mirrored() },
                        { b -> timeline.at(b).takeIf { !it.countIn && !it.finished }?.move?.name }, routine.bpm,
                    )
                    report?.let { Usage.event("ai_report", mapOf("stars" to it.stars)) }
                }
                if (useCamera && scorer.counted > 0) {
                    val stars = PoseCoach.stars(scorer.average)
                    progress.recordDance(routine.id, stars, secs)
                    val words = report?.lines?.take(3)?.joinToString(" ")
                        ?: (scorer.mainTip()?.let { "Next time, $it." } ?: "Brilliant dancing!")
                    teacher.say("Finished! ${PoseCoach.praise(scorer.average)} $words")
                } else if (!useCamera) {
                    teacher.say("Finished! Great dancing. How did it go?")
                } else {
                    progress.recordDance(routine.id, 1, secs)
                    teacher.say("Finished! I couldn't see you on camera. Try standing further back next time.")
                }
            }
        }
    }

    val pos = timeline.at(beat)
    val countKey = floor(beat + 0.2f).toInt()

    // Spoken cues: count-in numbers, then the name of each new move.
    LaunchedEffect(countKey, phase) {
        if (phase != Phase.DANCING || countKey == spokenCount) return@LaunchedEffect
        spokenCount = countKey
        if (countKey in 0 until COUNT_IN) return@LaunchedEffect // the drums do the count-in
        val p = timeline.at(countKey.toFloat())
        val next = timeline.at(countKey + 2f)
        if (!p.finished && next.stepIndex != p.stepIndex && !next.finished && next.move != null) {
            teacher.say("Next, ${next.move.name}")
        } else if (useCamera && countKey >= COUNT_IN && (countKey - COUNT_IN) % 8 == 7) {
            val c = lastCheck
            if (c != null) teacher.say(c.tip ?: PoseCoach.praise(c.score))
        }
    }

    // The target pose on screen: the dancer is mirrored so children copy it like a mirror.
    val target = timeline.pose(beat).mirrored()

    val r = report
    if (showReport && r != null) {
        Box(Modifier.fillMaxSize().padding(12.dp)) {
            PracticeReportView(r, recorder.frames, { b -> timeline.pose(b).mirrored() }, { b -> timeline.at(b).move?.id }, routine.bpm, aiTips, aiLoading) { showReport = false }
        }
        return
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { stopAll(); onExit() }) { Icon(Icons.Filled.Close, "Close") }
            Column(Modifier.weight(1f)) {
                Text(routine.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${routine.bpm} BPM · ${routine.level.label}", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
            }
        }
        LinearProgressIndicator(
            progress = { (beat / timeline.totalBeats).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )

        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Card)) {
            if (useCamera) {
                CameraPermissionGate {
                    CameraCoachView(
                        limbScores = limbScores,
                        onFrame = { f ->
                            if (phase != Phase.DANCING || pos.countIn || pos.finished) return@CameraCoachView
                            val pts = f.points ?: run { feedback = "Step back so I can see all of you"; return@CameraCoachView }
                            val aspect = f.image.width.toFloat() / f.image.height
                            val seen = PoseCoach.seen(pts, aspect) ?: return@CameraCoachView
                            recorder.add(beat, seen, pts, aspect)
                            // Compare with the pose for the nearest count (dancers may be a bit late).
                            val key = floor(beat + 0.2f).toInt()
                            val p = timeline.at(key.toFloat())
                            val move = p.move ?: return@CameraCoachView
                            val frameIdx = ((p.beatInMove.toInt() % move.frames.size) + move.frames.size) % move.frames.size
                            val want = move.frames[frameIdx].mirrored()
                            val check = PoseCoach.check(want, seen)
                            if (check == null) { feedback = "Step back so I can see your arms and legs"; return@CameraCoachView }
                            scorer.add(key, check)
                            lastCheck = check
                            limbScores = check.limbScores
                            feedback = check.tip ?: PoseCoach.praise(check.score)
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                // The teacher dancer in the corner.
                Box(
                    Modifier.align(Alignment.TopEnd).padding(8.dp).size(width = 110.dp, height = 160.dp)
                        .clip(RoundedCornerShape(16.dp)).background(Night.copy(alpha = 0.8f))
                        .border(2.dp, Pink, RoundedCornerShape(16.dp)),
                ) { TeacherShow(pos.move?.id ?: routine.steps.first().moveId, beat, target, Modifier.fillMaxSize().padding(6.dp)) }
            } else {
                TeacherShow(pos.move?.id ?: routine.steps.first().moveId, beat, target, Modifier.fillMaxSize().padding(16.dp))
            }

            // Big count number.
            if (phase == Phase.DANCING) {
                Text(
                    if (pos.countIn) "${pos.count}" else "${pos.count}",
                    fontSize = 56.sp, fontWeight = FontWeight.Black,
                    color = if (pos.countIn) Pink else Gold,
                    modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        when (phase) {
            Phase.READY -> {
                Text(
                    if (useCamera) "Put the phone down so the camera can see you from head to toe, step back about 2 metres, then tap Start."
                    else "Clear some space around you, then tap Start. Copy the dancer like a mirror!",
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    scorer.reset(); recorder.reset(); report = null; aiTips = null; showReport = false; feedback = ""; spokenCount = -1
                    engine.start()
                    startedAt = System.currentTimeMillis()
                    phase = Phase.DANCING
                }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Start", fontSize = 20.sp) }
            }
            Phase.DANCING -> {
                val move = pos.move
                val now = if (pos.countIn) "Get ready… 5, 6, 7, 8!" else move?.name ?: ""
                Text(now, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (move != null && !pos.countIn) {
                    val idx = ((pos.beatInMove + 0.25f).toInt() % move.frames.size + move.frames.size) % move.frames.size
                    Text(move.counts[idx], color = Cyan, fontSize = 18.sp)
                }
                val upcoming = routine.steps.getOrNull(pos.stepIndex + 1)?.let { Moves.get(it.moveId).name }
                if (upcoming != null) Text("Next: $upcoming", color = Color.White.copy(alpha = 0.6f))
                if (useCamera && feedback.isNotEmpty()) {
                    Text(feedback, color = Lime, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp))
                }
            }
            Phase.DONE -> DoneCard(useCamera, scorer, selfStars, report?.lines.orEmpty(), aiTips, aiLoading,
                hasReport = report != null, onReport = { showReport = true }, onRate = { s ->
                selfStars = s
                progress.recordDance(routine.id, s, (System.currentTimeMillis() - startedAt) / 1000)
            }, onAgain = { phase = Phase.READY }, onExit = onExit)
        }
    }
}

@Composable
private fun DoneCard(useCamera: Boolean, scorer: CountScorer, selfStars: Int, notes: List<String>, aiTips: List<String>?, aiLoading: Boolean, hasReport: Boolean, onReport: () -> Unit, onRate: (Int) -> Unit, onAgain: () -> Unit, onExit: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (useCamera && scorer.counted > 0) {
            val score = (scorer.average * 100).toInt()
            val stars = PoseCoach.stars(scorer.average)
            Text("★".repeat(stars) + "☆".repeat(3 - stars), fontSize = 40.sp, color = Gold)
            Text("Score: $score", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(PoseCoach.praise(scorer.average), color = Lime, fontSize = 18.sp)
            if (notes.isEmpty()) scorer.mainTip()?.let { Text("Coach's tip: $it", color = Cyan, textAlign = TextAlign.Center) }
            if (notes.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp))
                    .background(Card).padding(12.dp)) {
                    Text("What ${com.ishtahsoft.groovelab.data.Coach.name} noticed", fontWeight = FontWeight.Bold, color = Cyan)
                    notes.forEach { Text("• $it", modifier = Modifier.padding(vertical = 2.dp)) }
                }
            }
            if (aiLoading || aiTips != null) {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp))
                    .background(Cyan.copy(alpha = 0.15f)).padding(12.dp)) {
                    Text("✨ AI tips for next time", fontWeight = FontWeight.Bold, color = Cyan)
                    if (aiTips == null) Text("Thinking about your dance…", color = Color.White.copy(alpha = 0.7f))
                    else aiTips.forEach { Text("• $it", modifier = Modifier.padding(vertical = 2.dp)) }
                }
            }
        } else if (useCamera) {
            Text("I couldn't see you clearly. Stand back so your whole body fits on the screen.", textAlign = TextAlign.Center)
        } else if (selfStars == 0) {
            Text("How did it go?", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onRate(1) }) { Text("Still learning") }
                OutlinedButton(onClick = { onRate(2) }) { Text("Pretty good") }
                OutlinedButton(onClick = { onRate(3) }) { Text("Nailed it!") }
            }
        } else {
            Text("★".repeat(selfStars) + "☆".repeat(3 - selfStars), fontSize = 40.sp, color = Gold)
            Text("Saved! Keep dancing every day for a streak.")
        }
        if (hasReport) {
            Button(onClick = onReport, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night),
            ) { Text("🤖 See my full AI report and replay", fontSize = 18.sp) }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onAgain) { Text("Again") }
            Button(onClick = onExit) { Text("Done") }
        }
    }
}

