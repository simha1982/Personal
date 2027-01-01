package com.ishtahsoft.groovelab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import com.ishtahsoft.groovelab.audio.BeatClock
import com.ishtahsoft.groovelab.audio.BeatSynth
import com.ishtahsoft.groovelab.audio.DrumClock
import com.ishtahsoft.groovelab.audio.SongClock
import com.ishtahsoft.groovelab.ui.OnboardingScreen
import com.ishtahsoft.groovelab.ui.SongState
import com.ishtahsoft.groovelab.ui.SongTab
import com.ishtahsoft.groovelab.coach.Teacher
import com.ishtahsoft.groovelab.dance.Move
import com.ishtahsoft.groovelab.dance.Routine
import com.ishtahsoft.groovelab.dance.Step
import com.ishtahsoft.groovelab.data.Analytics
import com.ishtahsoft.groovelab.data.Coach
import com.ishtahsoft.groovelab.data.Teachers
import com.ishtahsoft.groovelab.ui.CameraPermissionGate
import com.ishtahsoft.groovelab.ui.ParentGate
import com.ishtahsoft.groovelab.ui.RecordMoveScreen
import com.ishtahsoft.groovelab.ui.TeacherModeScreen
import com.ishtahsoft.groovelab.data.Progress
import com.ishtahsoft.groovelab.data.Usage
import androidx.compose.runtime.LaunchedEffect
import com.ishtahsoft.groovelab.ui.AboutTab
import com.ishtahsoft.groovelab.ui.DanceTab
import com.ishtahsoft.groovelab.ui.GrooveTheme
import com.ishtahsoft.groovelab.ui.LearnTab
import com.ishtahsoft.groovelab.ui.MoveScreen
import com.ishtahsoft.groovelab.ui.ProgressTab
import com.ishtahsoft.groovelab.ui.SessionScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { GrooveTheme { App() } }
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    LEARN("Learn", Icons.Filled.Home), SONG("My Song", Icons.Filled.Favorite), DANCE("Dance", Icons.Filled.PlayArrow),
    PROGRESS("Progress", Icons.Filled.Star), ABOUT("Safety", Icons.Filled.Info),
}

private data class SessionArgs(val routine: Routine, val camera: Boolean, val makeClock: () -> BeatClock)

@Composable
private fun App() {
    val context = LocalContext.current
    val progress = remember { Progress(context) }
    val teacher = remember { Teacher(context).also { it.enabled = progress.voiceOn } }
    val analytics = remember {
        Analytics(context, appVersion = BuildConfig.VERSION_NAME).also { Usage.analytics = it; it.appOpened() }
    }
    var shareUsage by remember { mutableStateOf(analytics.enabled) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        var wasStopped = false
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            when (e) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> { wasStopped = true; analytics.appBackgrounded() }
                androidx.lifecycle.Lifecycle.Event.ON_START -> if (wasStopped) { wasStopped = false; analytics.appOpened() }
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    DisposableEffect(Unit) { onDispose { teacher.shutdown() } }

    var tab by remember { mutableStateOf(Tab.LEARN) }
    var openMove by remember { mutableStateOf<Move?>(null) }
    var session by remember { mutableStateOf<SessionArgs?>(null) }
    var ytDance by remember { mutableStateOf<com.ishtahsoft.groovelab.ui.YtSession?>(null) }
    var version by remember { mutableIntStateOf(0) }   // bumps to refresh progress views
    var learned by remember { mutableStateOf(progress.learned) }
    var voiceOn by remember { mutableStateOf(progress.voiceOn) }
    var onboarded by remember { mutableStateOf(progress.hasProfile) }
    var teacherScreen by remember { mutableStateOf(0) }   // 0 off, 1 grown-up check, 2 list
    var recordMove by remember { mutableStateOf<Move?>(null) }
    remember(onboarded) { Coach.persona = Teachers.forCountry(progress.country); onboarded }
    LaunchedEffect(onboarded) { teacher.applyLocale(Coach.persona.locale) }
    val songState = remember { SongState() }
    fun drums(r: Routine, style: BeatSynth.Style): () -> BeatClock = { DrumClock(r.bpm, style, !progress.soundOn) }

    LaunchedEffect(onboarded) { Usage.screen(if (onboarded) "Learn" else "Welcome") }
    if (!onboarded) {
        Scaffold { pad ->
            Box(Modifier.fillMaxSize().padding(pad)) { OnboardingScreen(progress) { onboarded = true; Usage.event("onboarding_done") } }
        }
        return
    }

    Scaffold(
        bottomBar = {
            if (session == null && openMove == null && teacherScreen == 0) {
                NavigationBar {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t, onClick = { tab = t; Usage.screen(t.label) },
                            icon = { Icon(t.icon, null) }, label = { Text(t.label) },
                        )
                    }
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            val s = session
            val m = openMove
            val rm = recordMove
            when {
                rm != null -> {
                    BackHandler { recordMove = null }
                    CameraPermissionGate { RecordMoveScreen(rm) { recordMove = null; version++ } }
                }
                teacherScreen == 1 -> {
                    BackHandler { teacherScreen = 0 }
                    ParentGate(onPass = { teacherScreen = 2 }, onCancel = { teacherScreen = 0 })
                }
                teacherScreen == 2 -> {
                    BackHandler { teacherScreen = 0 }
                    TeacherModeScreen(onRecord = { recordMove = it }, onBack = { teacherScreen = 0 }, version = version)
                }
                s != null -> {
                    BackHandler { session = null; version++ }
                    LaunchedEffect(s) {
                        Usage.screen("Dance")
                        Usage.event("dance_start", mapOf("kind" to Usage.kind(s.routine.id), "camera" to s.camera) +
                            (if (Usage.kind(s.routine.id) == "routine") mapOf("routine" to s.routine.id) else emptyMap()))
                    }
                    SessionScreen(s.routine, s.camera, s.makeClock, progress, teacher) { session = null; version++ }
                }
                m != null -> {
                    LaunchedEffect(m) { Usage.screen("Move"); Usage.event("move_open", mapOf("move" to m.id)) }
                    BackHandler { openMove = null }
                    MoveScreen(
                        move = m, progress = progress, teacher = teacher,
                        learned = m.id in learned,
                        onToggleLearned = { progress.toggleLearned(m.id); learned = progress.learned; version++ },
                        onPractice = { cam, bpm, style ->
                            val loops = maxOf(2, 16 / m.frames.size)
                            val r = Routine("move_${m.id}", m.name, m.level, bpm, m.about, listOf(Step(m.id, loops)))
                            session = SessionArgs(r, cam, drums(r, style))
                        },
                        onBack = { openMove = null },
                    )
                }
                ytDance != null -> {
                    val yt = ytDance!!
                    BackHandler { yt.close(); ytDance = null; version++ }
                    LaunchedEffect(yt) { Usage.screen("YouTubeDance") }
                    androidx.compose.runtime.key(yt.song.id) { com.ishtahsoft.groovelab.ui.YouTubeDanceScreen(yt, progress, teacher, onLearn = { openMove = it },
                        onNext = {
                            val list = com.ishtahsoft.groovelab.data.YouTubePicks.forStyle(context, yt.style)
                            val i = list.indexOfFirst { it.id == yt.song.id }
                            list.getOrNull(i + 1)?.let { n -> yt.close(); ytDance = com.ishtahsoft.groovelab.ui.YtSession(context, n, yt.style) }
                        }) { yt.close(); ytDance = null; version++ } }
                }
                else -> when (tab) {
                    Tab.LEARN -> LearnTab(progress, learned) { openMove = it }
                    Tab.SONG -> SongTab(
                        songState, progress, learned, teacher,
                        onLearn = { openMove = it },
                        onDance = { d, info, cam ->
                            session = SessionArgs(d.routine, cam) {
                                SongClock(context, info.uri, d.beatMs, info.beats.firstBeatMs)
                            }
                        },
                        onYouTube = { song, st -> ytDance = com.ishtahsoft.groovelab.ui.YtSession(context, song, st) },
                    )
                    Tab.DANCE -> DanceTab(progress, version) { r, cam, style -> session = SessionArgs(r, cam, drums(r, style)) }
                    Tab.PROGRESS -> ProgressTab(progress, version)
                    Tab.ABOUT -> AboutTab(
                        progress, onSoundChange = { },
                        voiceOn = voiceOn,
                        onVoiceChange = { voiceOn = it; progress.voiceOn = it; teacher.enabled = it },
                        onEditProfile = { onboarded = false },
                        shareUsage = shareUsage,
                        onShareUsageChange = { shareUsage = it; analytics.enabled = it },
                        onTeacherMode = { teacherScreen = 1 },
                    )
                }
            }
        }
    }
}
