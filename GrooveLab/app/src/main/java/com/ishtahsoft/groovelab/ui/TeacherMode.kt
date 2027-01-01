package com.ishtahsoft.groovelab.ui

import android.content.Intent
import android.os.SystemClock
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ishtahsoft.groovelab.audio.BeatEngine
import com.ishtahsoft.groovelab.dance.COUNT_IN
import com.ishtahsoft.groovelab.dance.Move
import com.ishtahsoft.groovelab.dance.Moves
import com.ishtahsoft.groovelab.dance.poseAt
import com.ishtahsoft.groovelab.dance.style
import com.ishtahsoft.groovelab.data.MoveMedia
import kotlin.random.Random

/** A simple grown-up check, as used in many children's apps, before Teacher mode opens. */
@Composable
fun ParentGate(onPass: () -> Unit, onCancel: () -> Unit) {
    val a = remember { Random.nextInt(6, 10) }
    val b = remember { Random.nextInt(6, 10) }
    var answer by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("For grown-ups", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Teacher mode is for a parent or dance teacher to film the moves. What is $a × $b?")
        OutlinedTextField(
            value = answer, onValueChange = { answer = it.filter(Char::isDigit).take(3) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.padding(vertical = 12.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCancel) { Text("Cancel") }
            Button(onClick = { if (answer.toIntOrNull() == a * b) onPass() else answer = "" }) { Text("Continue") }
        }
    }
}

/** Teacher mode: list of moves, which ones have a real dancer video, record or share them. */
@Composable
fun TeacherModeScreen(onRecord: (Move) -> Unit, onBack: () -> Unit, version: Int) {
    val context = LocalContext.current
    val filmed = remember(version) { MoveMedia.filmed(context) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") }
            Text("Teacher mode", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            "Film a real dancer for each move. The app plays the beat with a count-in, so the dancer moves in time. " +
                "Only film adults who agree to appear in the app. Filmed moves replace the cartoon dancer on this phone.",
            color = Color.White.copy(alpha = 0.8f),
        )
        Text("${filmed.size} of ${Moves.all.size} moves filmed", color = Gold, modifier = Modifier.padding(vertical = 8.dp))
        Button(
            enabled = filmed.isNotEmpty(),
            onClick = {
                val uris = ArrayList(filmed.flatMap { id ->
                    listOf(MoveMedia.videoFile(context, id), MoveMedia.metaFile(context, id))
                }.map { FileProvider.getUriForFile(context, "${context.packageName}.files", it) })
                val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(send, "Send the dance videos"))
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Share filmed videos (to add them to the app for everyone)") }
        LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
            items(Moves.all, key = { it.id }) { m ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).background(Card)
                        .clickable { onRecord(m) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(m.name, fontWeight = FontWeight.Bold)
                        Text("${m.style.label} · ${m.frames.size} counts", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                    }
                    Text(if (m.id in filmed) "Filmed ✓" else "Film", color = if (m.id in filmed) Lime else Pink)
                }
            }
        }
    }
}

private enum class RecPhase { READY, RECORDING, REVIEW }

/**
 * Films one move: the beat plays with a 5-6-7-8 count-in while the camera records, then the dancer
 * does the move twice. The cartoon dancer is shown as a guide. Afterwards, check the timing and save.
 */
@Composable
fun RecordMoveScreen(move: Move, onDone: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val bpm = 90
    val totalBeats = COUNT_IN + move.frames.size * 2
    val engine = remember { BeatEngine() }
    var phase by remember { mutableStateOf(RecPhase.READY) }
    var front by remember { mutableStateOf(false) }
    var beat by remember { mutableFloatStateOf(0f) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var recStartAt by remember { mutableStateOf(0L) }
    var beatStartAt by remember { mutableStateOf(0L) }
    var nudgeMs by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    val previewView = remember { PreviewView(context) }
    val file = remember { java.io.File(MoveMedia.dir(context), "${move.id}.tmp.mp4") }

    DisposableEffect(owner, front) {
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            provider = future.get()
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build()
            val vc = VideoCapture.withOutput(recorder)
            videoCapture = vc
            runCatching {
                provider?.unbindAll()
                provider?.bindToLifecycle(
                    owner, if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA, preview, vc,
                )
            }.onFailure { error = "Camera not available: ${it.message}" }
        }, ContextCompat.getMainExecutor(context))
        onDispose { recording?.stop(); provider?.unbindAll(); engine.stop() }
    }

    LaunchedEffect(phase) {
        if (phase != RecPhase.RECORDING) return@LaunchedEffect
        while (phase == RecPhase.RECORDING) {
            withFrameNanos { beat = engine.beat() }
            if (beat >= totalBeats + 0.5f) {
                engine.stop()
                recording?.stop()
                recording = null
            }
        }
    }

    fun startRecording() {
        val vc = videoCapture ?: return
        error = null
        recording = vc.output.prepareRecording(context, FileOutputOptions.Builder(file).build())
            .start(ContextCompat.getMainExecutor(context)) { e ->
                when (e) {
                    is VideoRecordEvent.Start -> {
                        recStartAt = SystemClock.elapsedRealtime()
                        engine.start(bpm, move.style.beat)
                        beatStartAt = SystemClock.elapsedRealtime()
                        phase = RecPhase.RECORDING
                    }
                    is VideoRecordEvent.Finalize -> {
                        engine.stop()
                        if (e.hasError()) { error = "Recording failed (${e.error}). Try again."; phase = RecPhase.READY }
                        else phase = RecPhase.REVIEW
                    }
                }
            }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { recording?.stop(); engine.stop(); file.delete(); onDone() }) { Icon(Icons.Filled.ArrowBack, "Back") }
            Column {
                Text("Film: ${move.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("$bpm BPM · count-in 5-6-7-8, then the move twice", fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f))
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)).background(Color.Black)) {
            if (phase == RecPhase.REVIEW) {
                val startMs = (beatStartAt - recStartAt) + COUNT_IN * 60_000L / bpm + nudgeMs
                val video = com.ishtahsoft.groovelab.data.MoveVideo(android.net.Uri.fromFile(file), bpm, startMs, false)
                val clock = rememberPreviewBeat(bpm)
                MoveVideoView(video, move.frames.size * 2, { clock }, bpm, null, mirror = false, modifier = Modifier.fillMaxSize())
                TeacherMove(move.id, clock, poseAt(move.frames, clock), Modifier.align(Alignment.TopEnd).size(90.dp, 130.dp).padding(6.dp))
            } else {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                TeacherMove(move.id, beat, poseAt(move.frames, beat - COUNT_IN), Modifier.align(Alignment.TopEnd).size(90.dp, 130.dp)
                    .background(Night.copy(alpha = 0.7f)).padding(6.dp))
                if (phase == RecPhase.RECORDING) {
                    val label = if (beat < COUNT_IN) "${5 + beat.toInt()}" else "${((beat - COUNT_IN).toInt() % move.frames.size) + 1}"
                    Text(label, fontSize = 64.sp, fontWeight = FontWeight.Black, color = if (beat < COUNT_IN) Pink else Gold,
                        modifier = Modifier.padding(16.dp))
                    Text("● REC", color = Color.Red, modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
                }
            }
            error?.let { Text(it, color = Pink, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(16.dp)) }
        }
        Spacer(Modifier.height(8.dp))
        when (phase) {
            RecPhase.READY -> {
                Text("Stand the phone up so the whole body is in view. The dancer faces the camera and starts on count 1.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                    FilterChip(selected = !front, onClick = { front = false }, label = { Text("Back camera") })
                    FilterChip(selected = front, onClick = { front = true }, label = { Text("Front camera") })
                }
                Button(onClick = { startRecording() }, modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red, contentColor = Color.White)) {
                    Text("Start filming", fontSize = 18.sp)
                }
            }
            RecPhase.RECORDING -> Text("Dance! Filming stops by itself.", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            RecPhase.REVIEW -> {
                Text("Check the timing: the dancer should match the cartoon. Nudge if needed.")
                Text("Timing: ${if (nudgeMs >= 0) "+" else ""}$nudgeMs ms")
                Slider(value = nudgeMs.toFloat(), valueRange = -400f..400f, steps = 15, onValueChange = { nudgeMs = it.toInt() })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { file.delete(); nudgeMs = 0; phase = RecPhase.READY }) { Text("Film again") }
                    Button(onClick = {
                        val startMs = (beatStartAt - recStartAt) + COUNT_IN * 60_000L / bpm + nudgeMs
                        val dest = MoveMedia.videoFile(context, move.id)
                        dest.delete(); file.renameTo(dest)
                        MoveMedia.save(context, move.id, bpm, startMs)
                        onDone()
                    }) { Text("Save") }
                }
            }
        }
    }
}
