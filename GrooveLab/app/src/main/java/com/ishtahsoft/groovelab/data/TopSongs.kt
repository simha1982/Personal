package com.ishtahsoft.groovelab.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ChartSong(val name: String, val artist: String)

/**
 * Popular songs right now in the child's country, from Apple Music's public "Top Songs" chart feed
 * (rss.marketingtools.apple.com). Only the country code is in the request; nothing about the
 * child is sent. Songs Apple marks Explicit, and titles with rude words, are left out.
 * The list is kept for 12 hours so the app works offline.
 */
object TopSongs {
    private const val KEEP_MS = 12 * 60 * 60 * 1000L
    private const val SHOW = 15

    fun code(country: String): String = when (country) {
        "India" -> "in"; "United States" -> "us"; "United Kingdom" -> "gb"; "Canada" -> "ca"
        "Australia" -> "au"; "United Arab Emirates" -> "ae"; "Singapore" -> "sg"; "Malaysia" -> "my"
        "Sri Lanka" -> "lk"; "Nepal" -> "np"; "Bangladesh" -> "bd"; "Saudi Arabia" -> "sa"
        else -> "us"
    }

    private val RUDE = Regex(
        "\\b(sex\\w*|f+u+c+k\\w*|sh[i1]t\\w*|b[i1]tch\\w*|ass|asshole|damn|hell|drunk|daru|sharaab\\w*|" +
            "nasha|weed|high|kill\\w*|gun\\w*|bandook|desi kalakaar|whisky|vodka|beer|booty|nsfw|wap)\\b",
        RegexOption.IGNORE_CASE,
    )

    /** Parses the Apple feed and keeps only songs suitable for the app (pure, for tests). */
    fun parse(json: String): List<ChartSong> {
        val results = JSONObject(json).getJSONObject("feed").optJSONArray("results") ?: return emptyList()
        val out = mutableListOf<ChartSong>()
        for (i in 0 until results.length()) {
            val o = results.getJSONObject(i)
            if (o.optString("contentAdvisoryRating").equals("Explicit", true)) continue
            val name = o.optString("name").trim()
            val artist = o.optString("artistName").trim()
            if (name.isEmpty() || RUDE.containsMatchIn(name)) continue
            if (out.none { it.name.equals(name, true) }) out += ChartSong(name, artist)
            if (out.size >= SHOW) break
        }
        return out
    }

    suspend fun load(context: Context, country: String): List<ChartSong> = withContext(Dispatchers.IO) {
        val cc = code(country)
        val prefs = context.getSharedPreferences("top_songs", Context.MODE_PRIVATE)
        val cached = prefs.getString("json_$cc", null)
        val fresh = System.currentTimeMillis() - prefs.getLong("at_$cc", 0) < KEEP_MS
        if (cached != null && fresh) return@withContext runCatching { parse(cached) }.getOrDefault(emptyList())
        val downloaded = runCatching {
            val conn = URL("https://rss.marketingtools.apple.com/api/v2/$cc/music/most-played/50/songs.json")
                .openConnection() as HttpURLConnection
            conn.connectTimeout = 8000; conn.readTimeout = 8000
            conn.setRequestProperty("User-Agent", "GrooveGuru")
            try { conn.inputStream.bufferedReader().readText() } finally { conn.disconnect() }
        }.getOrNull()
        val json = downloaded?.takeIf { runCatching { parse(it) }.isSuccess } ?: cached
        if (downloaded != null && json == downloaded) {
            prefs.edit().putString("json_$cc", downloaded).putLong("at_$cc", System.currentTimeMillis()).apply()
        }
        json?.let { runCatching { parse(it) }.getOrDefault(emptyList()) } ?: emptyList()
    }
}
