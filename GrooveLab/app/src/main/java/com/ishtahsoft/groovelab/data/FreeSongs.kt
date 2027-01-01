package com.ishtahsoft.groovelab.data

import android.content.Context
import android.net.Uri
import com.ishtahsoft.groovelab.dance.DanceStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A freely licensed song (Creative Commons or public domain) found through Openverse. */
data class FreeSong(
    val id: String,
    val title: String,
    val creator: String,
    val license: String,       // e.g. "CC BY 4.0"
    val url: String,           // audio file
    val page: String,          // where the song lives, for credit
    val durationMs: Long,
) {
    val credit: String get() = "\"$title\" by $creator, $license"
}

/**
 * Free songs to dance to, so children don't need music saved on the phone. Uses the Openverse
 * audio search (openverse.org, by the WordPress Foundation), keeping only licences that allow use
 * in an app (CC0, public domain, CC BY, CC BY-SA), songs not marked mature, 1 to 6 minutes long,
 * and titles without rude words. Only the style word is sent, nothing about the child.
 * YouTube can't be used: its API terms forbid separating or storing the audio of its videos.
 */
object FreeSongs {
    private val OK_LICENSES = setOf("cc0", "pdm", "by", "by-sa")
    private val RUDE = Regex(
        "\\b(sex\\w*|f+u+c+k\\w*|sh[i1]t\\w*|b[i1]tch\\w*|ass|asshole|damn|hell|drunk|daru|kill\\w*|gun\\w*|" +
            "drug\\w*|weed|beer|vodka|whisky|booty|nsfw|hate|death|dead|blood\\w*|satan\\w*|nazi\\w*|snuff|" +
            "mafia|murder\\w*|sexy|suicide|horror|zombie\\w*|gangsta\\w*|thug\\w*)\\b",
        RegexOption.IGNORE_CASE,
    )

    /** Search words per style; results from all of them are merged (strict licences leave few per word). */
    fun queries(style: DanceStyle): List<String> = when (style) {
        DanceStyle.BOLLYWOOD -> listOf("bollywood", "indian dance", "indian fusion")
        DanceStyle.BHARATANATYAM, DanceStyle.KUCHIPUDI -> listOf("carnatic", "veena", "indian classical")
        DanceStyle.KATHAK -> listOf("kathak", "tabla", "sitar")
        DanceStyle.BHANGRA -> listOf("bhangra", "punjabi", "dhol")
        DanceStyle.FOLK -> listOf("indian folk", "garba", "folk dance")
        DanceStyle.HIPHOP -> listOf("hip hop instrumental", "hip hop beat", "breakdance")
        DanceStyle.FITNESS -> listOf("workout", "zumba", "latin dance")
        DanceStyle.WESTERN -> listOf("dance pop", "happy pop", "disco")
    }

    private fun licenseLabel(l: String, v: String) = when (l) {
        "cc0" -> "CC0 (public domain)"
        "pdm" -> "public domain"
        else -> "CC ${l.uppercase()} $v".trim()
    }

    private fun unescape(s: String) = s.replace("&#039;", "'").replace("&#39;", "'").replace("&quot;", "\"")
        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")

    /** Pure parsing and filtering, so it can be tested. */
    fun parse(json: String): List<FreeSong> {
        val arr = JSONObject(json).optJSONArray("results") ?: return emptyList()
        val out = mutableListOf<FreeSong>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val lic = o.optString("license").lowercase()
            val title = unescape(o.optString("title")).trim()
            val dur = o.optLong("duration", 0)
            val url = o.optString("url")
            val type = o.optString("filetype").lowercase()
            if (lic !in OK_LICENSES || o.optBoolean("mature", false)) continue
            if (title.isEmpty() || title.length > 80 || RUDE.containsMatchIn(title)) continue
            if (dur !in 60_000..360_000 || !url.startsWith("https://")) continue
            // Jamendo reports "mp32" for normal MP3 streams; skip only formats Android can't play.
            if (type in setOf("mid", "midi", "aiff", "aif", "wma")) continue
            val creator = unescape(o.optString("creator")).trim().ifEmpty { "unknown artist" }
            if (RUDE.containsMatchIn(creator)) continue
            out += FreeSong(o.optString("id"), title, creator, licenseLabel(lic, o.optString("license_version")),
                url, o.optString("foreign_landing_url"), dur)
        }
        return out.distinctBy { it.title.lowercase() }.take(12)
    }

    suspend fun search(style: DanceStyle): List<FreeSong> = withContext(Dispatchers.IO) {
        queries(style).flatMap { word ->
            val q = URLEncoder.encode(word, "UTF-8")
            val u = "https://api.openverse.org/v1/audio/?q=$q&license=cc0,pdm,by,by-sa&category=music&mature=false&page_size=20"
            runCatching {
                val conn = URL(u).openConnection() as HttpURLConnection
                conn.connectTimeout = 8000; conn.readTimeout = 12000
                conn.setRequestProperty("User-Agent", "GrooveGuru/1.3 (Android)")
                try { if (conn.responseCode == 200) parse(conn.inputStream.bufferedReader().readText()) else emptyList() }
                finally { conn.disconnect() }
            }.getOrDefault(emptyList())
        }.distinctBy { it.title.lowercase() }.take(12)
    }

    /** Downloads the song into the app's cache (at most 20 MB) and returns a file Uri. */
    suspend fun download(context: Context, song: FreeSong): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "free_songs").apply { mkdirs() }
        dir.listFiles()?.sortedBy { it.lastModified() }?.dropLast(4)?.forEach { it.delete() }
        val f = File(dir, song.id.filter { it.isLetterOrDigit() || it == '-' }.take(40) + ".audio")
        if (!f.exists() || f.length() == 0L) {
            var url = URL(song.url)
            var conn: HttpURLConnection
            var hops = 0
            while (true) {
                conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 10000; conn.readTimeout = 20000
                conn.instanceFollowRedirects = false
                conn.setRequestProperty("User-Agent", "GrooveGuru/1.3 (Android)")
                val code = conn.responseCode
                if (code in 300..399 && hops < 5) {
                    val next = URL(url, conn.getHeaderField("Location"))
                    conn.disconnect()
                    require(next.protocol == "https") { "insecure redirect" }
                    url = next; hops++; continue
                }
                require(code == 200) { "download failed ($code)" }
                break
            }
            val tmp = File(dir, f.name + ".part")
            try {
                conn.inputStream.use { input ->
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024); var total = 0L
                        while (true) {
                            val n = input.read(buf); if (n < 0) break
                            total += n; require(total <= 20L * 1024 * 1024) { "song too big" }
                            out.write(buf, 0, n)
                        }
                    }
                }
                tmp.renameTo(f)
            } finally { conn.disconnect(); tmp.delete() }
        }
        Uri.fromFile(f)
    }
}
