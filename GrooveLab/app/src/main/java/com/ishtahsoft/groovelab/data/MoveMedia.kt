package com.ishtahsoft.groovelab.data

import android.content.Context
import android.net.Uri
import com.ishtahsoft.groovelab.dance.Moves
import com.ishtahsoft.groovelab.dance.style
import org.json.JSONObject
import java.io.File

/**
 * A real dancer's video of one move, filmed to the app's beat. [startMs] is where count 1 lands;
 * each later count is one beat at [bpm] after it.
 */
data class MoveVideo(
    val uri: Uri, val bpm: Int, val startMs: Long, val bundled: Boolean,
    /** False for AI-made clips: they show the move but aren't filmed to a beat, so they just loop. */
    val sync: Boolean = true,
    val ai: Boolean = false,
) {
    val beatMs: Double get() = 60_000.0 / bpm
    fun countMs(count: Int): Long = startMs + (count * beatMs).toLong()
}

/**
 * Finds the video for a move: one filmed on this phone in Teacher mode (files/teacher/<id>.mp4),
 * otherwise one shipped inside the app (assets/moves/<id>.mp4). Each has a small JSON file with the
 * tempo and where count 1 starts.
 */
object MoveMedia {
    fun dir(context: Context) = File(context.filesDir, "teacher").apply { mkdirs() }

    fun videoFile(context: Context, id: String) = File(dir(context), "$id.mp4")
    fun metaFile(context: Context, id: String) = File(dir(context), "$id.json")

    fun find(context: Context, id: String): MoveVideo? {
        val f = videoFile(context, id)
        val m = metaFile(context, id)
        if (f.exists() && m.exists()) {
            runCatching {
                val j = JSONObject(m.readText())
                return MoveVideo(Uri.fromFile(f), j.getInt("bpm"), j.getLong("startMs"), bundled = false)
            }
        }
        // Bundled videos: this country's teacher first (assets/moves/<region>/), then the shared set.
        val style = runCatching { Moves.get(id).style }.getOrNull()
        // Then the Indian teacher's clips, so every country sees a moving teacher until it has its own.
        val folders = (TeacherPhotos.regions(style) + TeacherPhotos.regions(style).map { if (it.endsWith("-classical")) "in-classical" else "in" })
            .distinct().map { "moves/$it" } + "moves"
        for (folder in folders) {
            runCatching {
                val j = JSONObject(context.assets.open("$folder/$id.json").bufferedReader().readText())
                context.assets.open("$folder/$id.mp4").close()
                return MoveVideo(Uri.parse("asset:///$folder/$id.mp4"), j.getInt("bpm"), j.getLong("startMs"), bundled = true,
                    sync = j.optBoolean("sync", true), ai = j.optBoolean("ai", false))
            }
        }
        return null
    }

    fun save(context: Context, id: String, bpm: Int, startMs: Long) {
        metaFile(context, id).writeText(JSONObject().put("move", id).put("bpm", bpm).put("startMs", startMs).toString())
    }

    fun delete(context: Context, id: String) {
        videoFile(context, id).delete(); metaFile(context, id).delete()
    }

    fun filmed(context: Context): Set<String> =
        dir(context).listFiles { f -> f.name.endsWith(".mp4") }?.map { it.nameWithoutExtension }
            ?.filter { metaFile(context, it).exists() }?.toSet() ?: emptySet()
}
