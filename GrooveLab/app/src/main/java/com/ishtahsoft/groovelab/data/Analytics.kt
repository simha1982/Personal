package com.ishtahsoft.groovelab.data

import android.content.Context
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

/**
 * Anonymous usage events in the shared "Ishtah Insights" format (project file analytics/SPEC.md),
 * set up for a children's app (Google Play Families policy, COPPA, India's DPDP Act):
 *
 * - No install id (iid is always null), no advertising ID, no Android ID. Only a random session id
 *   made fresh at every launch, so sessions can't be linked to each other or to a child.
 * - Never sent: the profile (age, gender, country), camera images, song names, or anything typed.
 * - First-party: sent only to Ishtah's own server. Can be switched off in Settings.
 */
class Analytics(context: Context, private val appVersion: String) {
    private val settings = context.getSharedPreferences("progress", Context.MODE_PRIVATE)
    private val queueFile = File(context.filesDir, "usage_queue.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = ArrayList<JSONObject>()
    private val sessionId = UUID.randomUUID().toString()
    private var openedAt = System.currentTimeMillis()
    @Volatile private var sending = false

    var enabled: Boolean
        get() = settings.getBoolean("share_usage", true)
        set(v) {
            settings.edit().putBoolean("share_usage", v).apply()
            if (!v) synchronized(queue) { queue.clear(); queueFile.delete() }
        }

    init {
        // Events kept on disk while offline in earlier launches.
        runCatching {
            if (queueFile.exists()) {
                val arr = JSONArray(queueFile.readText())
                synchronized(queue) { for (i in 0 until arr.length()) queue += arr.getJSONObject(i) }
            }
        }
        scope.launch {
            while (isActive) {
                delay(60_000)
                send()
            }
        }
    }

    fun event(name: String, screen: String? = null, id: String? = null, props: Map<String, Any>? = null) {
        if (!enabled) return
        val e = JSONObject().put("t", System.currentTimeMillis()).put("n", name)
        screen?.let { e.put("s", it) }
        id?.let { e.put("id", it) }
        if (!props.isNullOrEmpty()) {
            val p = JSONObject()
            props.entries.take(8).forEach { (k, v) -> p.put(k, if (v is String) v.take(64) else v) }
            e.put("p", p)
        }
        val size = synchronized(queue) {
            queue += e
            while (queue.size > MAX_QUEUE) queue.removeAt(0)
            queue.size
        }
        if (size >= BATCH) scope.launch { send() }
    }

    fun appOpened() { openedAt = System.currentTimeMillis(); event("app_open") }

    /** App went to the background: close the session, send now, keep anything unsent on disk. */
    fun appBackgrounded() {
        event("app_close", props = mapOf("secs" to (System.currentTimeMillis() - openedAt) / 1000))
        scope.launch { send(); save() }
    }

    private fun save() {
        val copy = synchronized(queue) { queue.toList() }
        runCatching { if (copy.isEmpty()) queueFile.delete() else queueFile.writeText(JSONArray(copy).toString()) }
    }

    private fun send() {
        if (!enabled || sending) return
        sending = true
        try {
            while (true) {
                val batch = synchronized(queue) { queue.take(MAX_BATCH) }
                if (batch.isEmpty()) break
                val body = JSONObject()
                    .put("app", "groovelab")
                    .put("ver", appVersion)
                    .put("os", "android-${Build.VERSION.SDK_INT}")
                    .put("lang", Locale.getDefault().toLanguageTag())
                    .put("iid", JSONObject.NULL)
                    .put("sid", sessionId)
                    .put("events", JSONArray(batch))
                if (!post(body.toString())) break
                synchronized(queue) { repeat(batch.size) { if (queue.isNotEmpty()) queue.removeAt(0) } }
            }
        } finally {
            sending = false
        }
    }

    private fun post(json: String): Boolean = runCatching {
        val c = URL(ENDPOINT).openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 10_000; c.readTimeout = 10_000
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.outputStream.use { it.write(json.toByteArray()) }
        val ok = c.responseCode in 200..299
        c.disconnect()
        ok
    }.getOrDefault(false)

    companion object {
        const val ENDPOINT = "https://apps.ishtahsoft.com/insights/api/events"
        private const val BATCH = 30
        private const val MAX_BATCH = 100
        private const val MAX_QUEUE = 500
    }
}

/** App-wide access so screens can log with one line. */
object Usage {
    @Volatile var analytics: Analytics? = null

    fun screen(name: String) { analytics?.event("screen", screen = name) }
    fun event(name: String, props: Map<String, Any> = emptyMap()) { analytics?.event(name, props = props) }

    /** Groups routine ids so one-off ids (songs, single moves) are reported as a kind. */
    fun kind(routineId: String) = when {
        routineId == "song" -> "song"
        routineId == "dice" -> "dice"
        routineId.startsWith("move_") -> "move_practice"
        else -> "routine"
    }
}
