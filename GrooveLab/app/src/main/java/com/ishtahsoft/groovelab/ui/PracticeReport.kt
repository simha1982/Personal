package com.ishtahsoft.groovelab.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ishtahsoft.groovelab.coach.Limb
import com.ishtahsoft.groovelab.coach.PoseCoach
import com.ishtahsoft.groovelab.coach.RecFrame
import com.ishtahsoft.groovelab.coach.Report
import com.ishtahsoft.groovelab.dance.Pose

/** The AI report after a camera practice: findings, body-part marks, moves, and a side-by-side replay. */
@Composable
fun PracticeReportView(report: Report, frames: List<RecFrame>, targetAt: (Float) -> Pose, moveAt: (Float) -> String?, bpm: Int, aiTips: List<String>?, aiLoading: Boolean, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp)) {
        Text("🤖 Your AI dance report", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("★".repeat(report.stars) + "☆".repeat(3 - report.stars), fontSize = 32.sp, color = Gold)
            Spacer(Modifier.width(10.dp))
            Text("${(report.score * 100).toInt()} / 100", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        report.lines.forEach { Text("• $it", modifier = Modifier.padding(vertical = 3.dp)) }
        if (aiLoading || aiTips != null) {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp))
                .background(Cyan.copy(alpha = 0.15f)).padding(12.dp)) {
                Text("✨ ${com.ishtahsoft.groovelab.data.Coach.name}'s AI tips", fontWeight = FontWeight.Bold, color = Cyan)
                if (aiTips == null) Text("Thinking about your dance…", color = Color.White.copy(alpha = 0.7f))
                else aiTips.forEach { Text("• $it", modifier = Modifier.padding(vertical = 2.dp)) }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Replay: you and ${com.ishtahsoft.groovelab.data.Coach.name}", fontWeight = FontWeight.Bold, color = Cyan)
        Replay(frames, targetAt, moveAt, bpm)

        Spacer(Modifier.height(12.dp))
        Text("Arms and legs", fontWeight = FontWeight.Bold, color = Cyan)
        Limb.entries.forEach { l ->
            val v = report.limbAccuracy[l] ?: return@forEach
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                Text("${l.side.replaceFirstChar { it.uppercase() }} ${l.label}", Modifier.width(140.dp), fontSize = 14.sp)
                LinearProgressIndicator(progress = { v }, modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)),
                    color = if (v >= 0.75f) Lime else if (v >= 0.55f) Gold else Pink)
                Text(" " + verdict(v), fontSize = 13.sp, modifier = Modifier.width(92.dp),
                    color = if (v >= 0.75f) Lime else if (v >= 0.55f) Gold else Pink)
            }
        }
        if (report.moves.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Moves", fontWeight = FontWeight.Bold, color = Cyan)
            report.moves.forEach { m ->
                val stars = PoseCoach.stars((m.score * 1.15f).coerceAtMost(1f))
                Column(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp))
                    .background(Night.copy(alpha = 0.5f)).padding(10.dp)) {
                    Text("${m.name}  " + "★".repeat(stars) + "☆".repeat(3 - stars), fontWeight = FontWeight.Bold)
                    Text(moveWords(m.score, m.tip), color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Made by the pose AI on this phone. No video was saved or sent.", fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.5f))
        Spacer(Modifier.height(8.dp))
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
    }
}

@Composable
private fun Replay(frames: List<RecFrame>, targetAt: (Float) -> Pose, moveAt: (Float) -> String?, bpm: Int) {
    if (frames.isEmpty()) return
    var idx by remember { mutableFloatStateOf(0f) }
    var playing by remember { mutableStateOf(true) }
    LaunchedEffect(playing) {
        var last = 0L
        var playBeat = frames[idx.toInt().coerceIn(0, frames.lastIndex)].beat
        while (playing) {
            withFrameNanos { now ->
                if (last != 0L) {
                    playBeat += (now - last) / 1e9f * bpm / 60f
                    var i = idx.toInt().coerceIn(0, frames.lastIndex)
                    while (i < frames.lastIndex && frames[i + 1].beat <= playBeat) i++
                    if (i >= frames.lastIndex) { i = 0; playBeat = frames[0].beat }
                    idx = i.toFloat()
                }
                last = now
            }
        }
    }
    val f = frames[idx.toInt().coerceIn(0, frames.lastIndex)]
    Row(Modifier.fillMaxWidth().height(240.dp).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(16.dp)).background(Night)) {
            Skeleton(f, Modifier.fillMaxSize().padding(8.dp))
            Text("You", Modifier.align(Alignment.TopStart).padding(8.dp), color = Lime, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(16.dp)).background(Night)) {
            TeacherMove(moveAt(f.beat), f.beat, targetAt(f.beat), Modifier.fillMaxSize().padding(8.dp))
            Text("Teacher", Modifier.align(Alignment.TopStart).padding(8.dp), color = Pink, fontWeight = FontWeight.Bold)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { playing = !playing }) { Text(if (playing) "Pause" else "Play") }
        Slider(value = idx, onValueChange = { playing = false; idx = it }, valueRange = 0f..frames.lastIndex.toFloat(),
            modifier = Modifier.weight(1f).padding(start = 8.dp))
    }
}

/** The dancer's recorded body lines, fitted into the box. */
@Composable
private fun Skeleton(f: RecFrame, modifier: Modifier) {
    Canvas(modifier) {
        val pts = f.points
        val vis = pts.filter { it.visible >= 0.5f }
        if (vis.isEmpty()) return@Canvas
        val minX = vis.minOf { it.x * f.aspect }; val maxX = vis.maxOf { it.x * f.aspect }
        val minY = vis.minOf { it.y }; val maxY = vis.maxOf { it.y }
        val scale = minOf(size.width / (maxX - minX + 0.2f), size.height / (maxY - minY + 0.15f))
        val ox = size.width / 2 - (minX + maxX) / 2 * scale
        val oy = size.height / 2 - (minY + maxY) / 2 * scale
        fun p(i: Int) = Offset(pts[i].x * f.aspect * scale + ox, pts[i].y * scale + oy)
        // Indexes into PracticeRecorder.REPLAY: 0 nose, 1/2 shoulders, 3/4 elbows, 5/6 wrists, 7/8 hips, 9/10 knees, 11/12 ankles
        val bones = listOf(1 to 2, 1 to 3, 3 to 5, 2 to 4, 4 to 6, 1 to 7, 2 to 8, 7 to 8, 7 to 9, 9 to 11, 8 to 10, 10 to 12)
        for ((a, b) in bones) {
            if (pts[a].visible < 0.5f || pts[b].visible < 0.5f) continue
            drawLine(Lime, p(a), p(b), strokeWidth = size.minDimension * 0.035f, cap = StrokeCap.Round)
        }
        if (pts[0].visible >= 0.5f) drawCircle(Lime, size.minDimension * 0.06f, p(0))
    }
}

private fun verdict(v: Float) = when { v >= 0.85f -> "Perfect"; v >= 0.75f -> "Great"; v >= 0.55f -> "Good"; else -> "Needs work" }

/** A sentence about one move, so the child gets words and not only stars. */
private fun moveWords(score: Float, tip: String?): String {
    val s = (score * 1.15f).coerceAtMost(1f)
    val head = when {
        s >= 0.85f -> "Beautiful! You danced this one just like the teacher."
        s >= 0.7f -> "Nicely done. A little more practice and it'll be perfect."
        s >= 0.5f -> "Good try. You have the idea, now make the shapes clearer."
        else -> "This one is tricky. Watch the teacher slowly, then try again."
    }
    return if (tip != null && s < 0.85f) "$head Tip: $tip." else head
}
