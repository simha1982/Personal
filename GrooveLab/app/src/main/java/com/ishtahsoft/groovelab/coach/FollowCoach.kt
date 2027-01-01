package com.ishtahsoft.groovelab.coach

import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Camera feedback for "dance along with the video". Guru can't see the dance in the video, so it
 * can't say if a step matched. It measures what it honestly can: how much the child moved their
 * arms and legs, and how steadily they kept dancing through the song.
 */
class FollowCoach {
    private var last: List<Point>? = null
    private var lastAt = 0L
    private val arms = mutableListOf<Float>()
    private val legs = mutableListOf<Float>()
    private val hips = mutableListOf<Float>()
    var seenFrames = 0; private set
    private var totalFrames = 0

    /** Movement per second, in body lengths (shoulder-to-hip), for the latest frame. */
    var now = 0f; private set

    fun add(points: List<Point>?, atMs: Long) {
        totalFrames++
        if (points == null || points.size < 29) { last = null; return }
        val torso = hypot(points[11].x - points[23].x, points[11].y - points[23].y)
            .coerceAtLeast(hypot(points[12].x - points[24].x, points[12].y - points[24].y))
        if (torso < 0.05f) { last = null; return }
        seenFrames++
        val prev = last
        val dt = (atMs - lastAt) / 1000f
        last = points; lastAt = atMs
        if (prev == null || dt <= 0f || dt > 0.5f) return
        fun d(i: Int) = hypot(points[i].x - prev[i].x, points[i].y - prev[i].y) / torso / dt
        val a = (d(15) + d(16)) / 2; val l = (d(27) + d(28)) / 2; val h = (d(23) + d(24)) / 2
        arms += a; legs += l; hips += h
        now = (a + l + h) / 3
    }

    data class Result(val stars: Int, val score: Int, val lines: List<String>)

    fun result(): Result {
        if (arms.size < 20) return Result(1, 0, listOf("I couldn't see you well. Stand back so I can see all of you, head to toe."))
        val a = arms.average().toFloat(); val l = legs.average().toFloat(); val h = hips.average().toFloat()
        // A frame counts as dancing when the body is clearly moving.
        val moving = arms.indices.count { (arms[it] + legs[it] + hips[it]) / 3 > 0.25f }.toFloat() / arms.size
        val energy = ((a + l + h) / 3 / 0.9f).coerceIn(0f, 1f)
        val score = ((0.6f * moving + 0.4f * energy) * 100).roundToInt().coerceIn(0, 100)
        val stars = when { score >= 80 -> 5; score >= 65 -> 4; score >= 50 -> 3; score >= 30 -> 2; else -> 1 }
        val lines = mutableListOf<String>()
        lines += "You kept dancing for ${(moving * 100).roundToInt()}% of the song."
        lines += when {
            energy > 0.8f -> "Super energy! Your moves were big and strong."
            energy > 0.5f -> "Good energy. Make your moves a little bigger, like the dancer."
            else -> "Try bigger moves: stretch your arms and step wider, like the dancer."
        }
        if (a < 0.6f * l) lines += "Your feet were busy, but use your arms more."
        else if (l < 0.5f * a) lines += "Great arms! Now step your feet to the beat too."
        if (seenFrames < totalFrames * 0.6f) lines += "I lost you sometimes. Stay inside the camera picture."
        lines += "Guru checks how well you keep moving, not each step of the video."
        return Result(stars, score, lines)
    }
}
