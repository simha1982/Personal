package com.ishtahsoft.groovelab.audio

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import com.ishtahsoft.groovelab.dance.COUNT_IN

/** Something that plays music and says which beat of the dance we're on. */
interface BeatClock {
    fun start()
    fun stop()
    /** Dance beat: below [COUNT_IN] is the count-in, then the routine's beats. */
    fun beat(): Float
}

/** The app's own drums. */
class DrumClock(private val bpm: Int, private val style: BeatSynth.Style, private val muted: Boolean) : BeatClock {
    private val engine = BeatEngine()
    override fun start() { engine.muted = muted; engine.start(bpm, style) }
    override fun stop() = engine.stop()
    override fun beat(): Float = engine.beat()
}

/**
 * The child's own song from their phone, played with MediaPlayer. The routine starts on a
 * detected beat at least [COUNT_IN] beats into the song, so there is always a count-in.
 */
class SongClock(
    private val context: Context,
    private val uri: Uri,
    private val beatMs: Double,
    firstBeatMs: Double,
) : BeatClock {
    private var player: MediaPlayer? = null
    private val danceStartMs: Double
    private var lastPos = -1
    private var lastPosAt = 0L

    init {
        var t = firstBeatMs
        while (t < COUNT_IN * beatMs) t += beatMs
        danceStartMs = t
    }

    override fun start() {
        stop()
        player = runCatching {
            MediaPlayer().apply {
                setDataSource(context, uri)
                prepare()
                start()
            }
        }.getOrNull()
    }

    override fun stop() {
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
        lastPos = -1
    }

    override fun beat(): Float {
        val p = player ?: return 0f
        val pos = runCatching { p.currentPosition }.getOrDefault(0)
        val now = SystemClock.elapsedRealtime()
        // MediaPlayer's position updates in steps; smooth between updates.
        if (pos != lastPos) { lastPos = pos; lastPosAt = now }
        val smooth = if (p.isPlaying) pos + (now - lastPosAt).coerceAtMost(200) else pos.toLong()
        return ((smooth - danceStartMs) / beatMs).toFloat() + COUNT_IN
    }
}
