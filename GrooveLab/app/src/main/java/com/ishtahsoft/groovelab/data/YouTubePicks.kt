package com.ishtahsoft.groovelab.data

import android.content.Context
import com.ishtahsoft.groovelab.dance.DanceStyle
import org.json.JSONObject

/** A YouTube song Guru picked for a style. It plays only in YouTube's own player, inside the app. */
data class YtSong(
    val id: String, val title: String, val channel: String, val secs: Int, val bpm: Double?,
    /** "follow": a dancer in the video shows the song's steps, so the child copies the video. */
    val kind: String = "guru",
    /** For practice tracks of one step (e.g. Natta Adavu): Guru teaches exactly these moves. */
    val moves: List<String> = emptyList(),
) { val follow get() = kind == "follow" }

/**
 * Guru's YouTube picks per dance style (assets/youtube_picks.json): checked to be embeddable and
 * suitable for children. No search and no API key, so children only see songs on this list.
 */
object YouTubePicks {
    private var cache: Map<String, List<YtSong>>? = null

    fun key(style: DanceStyle) = when (style) {
        DanceStyle.BOLLYWOOD -> "bollywood"; DanceStyle.KUCHIPUDI -> "kuchipudi"
        DanceStyle.BHARATANATYAM -> "bharatanatyam"; DanceStyle.KATHAK -> "kathak"
        DanceStyle.BHANGRA -> "bhangra"; DanceStyle.FOLK -> "folk"; DanceStyle.HIPHOP -> "hiphop"
        DanceStyle.WESTERN -> "western"; DanceStyle.FITNESS -> "fitness"
    }

    fun parse(json: String): Map<String, List<YtSong>> {
        val o = JSONObject(json)
        val idOk = Regex("^[A-Za-z0-9_-]{11}$")
        return o.keys().asSequence().associateWith { k ->
            val arr = o.optJSONArray(k) ?: return@associateWith emptyList()
            (0 until arr.length()).map { arr.getJSONObject(it) }.mapNotNull { s ->
                val id = s.optString("id")
                if (!idOk.matches(id)) null
                else YtSong(id, s.optString("title"), s.optString("channel"), s.optInt("secs"),
                    if (s.isNull("bpm")) null else s.optDouble("bpm").takeIf { it in 60.0..200.0 },
                    s.optString("kind", "guru"),
                    s.optJSONArray("moves")?.let { m -> (0 until m.length()).map { m.getString(it) } } ?: emptyList())
            }
        }
    }

    fun forStyle(context: Context, style: DanceStyle): List<YtSong> {
        val all = cache ?: runCatching {
            parse(context.assets.open("youtube_picks.json").bufferedReader().readText())
        }.getOrDefault(emptyMap()).also { cache = it }
        // Dance-along videos first: their steps are the song's real steps.
        return all[key(style)].orEmpty().sortedBy { if (it.follow) 0 else 1 }
    }
}
