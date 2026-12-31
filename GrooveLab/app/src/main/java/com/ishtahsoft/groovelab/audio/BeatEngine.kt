package com.ishtahsoft.groovelab.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/**
 * Loops a synthesised drum bar and reports the current beat from the audio playback position,
 * so the dancer on screen stays in time with what you hear.
 */
class BeatEngine {
    @Volatile private var running = false
    private var track: AudioTrack? = null
    private var thread: Thread? = null
    private var samplesPerBeat = BeatSynth.samplesPerBeat(100)
    private var bpm = 100
    @Volatile var muted = false
        set(value) { field = value; track?.setVolume(if (value) 0f else 1f) }

    val isRunning get() = running

    fun start(bpm: Int, style: BeatSynth.Style) {
        stop()
        this.bpm = bpm
        samplesPerBeat = BeatSynth.samplesPerBeat(bpm)
        val bar = BeatSynth.bar(bpm, style)
        val minBuf = AudioTrack.getMinBufferSize(
            BeatSynth.RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
        )
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(BeatSynth.RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build(),
            )
            .setBufferSizeInBytes(maxOf(minBuf, 4096) * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        t.setVolume(if (muted) 0f else 1f)
        track = t
        running = true
        t.play()
        thread = Thread {
            while (running) {
                val w = t.write(bar, 0, bar.size)
                if (w < 0) break
            }
        }.apply { name = "beat"; start() }
    }

    /** Beats heard since start (0.0 = first beat), taken from the audio playback position. */
    fun beat(): Float {
        val t = track ?: return 0f
        if (!running) return 0f
        val head = t.playbackHeadPosition.toLong() and 0xFFFFFFFFL
        return head.toFloat() / samplesPerBeat
    }

    fun stop() {
        running = false
        track?.let {
            runCatching { it.pause(); it.flush() }
            thread?.join(300)
            runCatching { it.stop() }
            it.release()
        }
        track = null
        thread = null
    }
}
