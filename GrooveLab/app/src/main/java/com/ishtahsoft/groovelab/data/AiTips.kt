package com.ishtahsoft.groovelab.data

import com.ishtahsoft.groovelab.coach.Report
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * AI-written coaching tips. Sends only anonymous numbers from the on-phone [Report] (no video, no
 * name, no ID) to Ishtah's own server, which asks Groq's AI. Returns null when off, offline or busy.
 */
object AiTips {
    private const val URL_TIPS = "https://apps.ishtahsoft.com/grooveguru/api/tips"

    fun ageBand(age: Int) = when { age <= 12 -> "9-12"; age <= 15 -> "13-15"; else -> "16-20" }

    fun payload(report: Report, style: String, age: Int): JSONObject = JSONObject().apply {
        put("style", style)
        put("age", ageBand(age))
        put("score", (report.score * 100).toInt())
        put("offsetMs", report.offsetMs)
        put("limbs", JSONObject().apply { report.limbAccuracy.forEach { (l, v) -> put("${l.side} ${l.label}", (v * 100).toInt()) } })
        put("moves", JSONArray().apply {
            report.moves.take(12).forEach { m -> put(JSONObject().put("name", m.name).put("score", (m.score * 100).toInt())) }
        })
        put("lang", "en")
    }

    suspend fun fetch(report: Report, style: String, age: Int): List<String>? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL(URL_TIPS).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"; conn.doOutput = true
            conn.connectTimeout = 8000; conn.readTimeout = 15000
            conn.setRequestProperty("Content-Type", "application/json")
            try {
                conn.outputStream.use { it.write(payload(report, style, age).toString().toByteArray()) }
                if (conn.responseCode != 200) return@runCatching null
                val arr = JSONObject(conn.inputStream.bufferedReader().readText()).getJSONArray("tips")
                (0 until arr.length()).map { arr.getString(it) }.filter { it.isNotBlank() }.take(3).ifEmpty { null }
            } finally { conn.disconnect() }
        }.getOrNull()
    }
}
