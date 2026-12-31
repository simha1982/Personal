// Ishtah Insights client for Android (Kotlin). No dependencies beyond the Android SDK.
// Spec: ishtah-insights/SPEC.md. Change PACKAGE below to the app's package.
package com.ishtah.puzzlealarm

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

object Insights {
    private const val ENDPOINT = "https://apps.ishtahsoft.com/insights/api/events"
    private const val PREFS = "ishtah_insights"
    private const val MAX_DISK = 500
    private const val BATCH = 30
    private const val MIN_RETRY_MS = 60_000L

    private val exec = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "insights").apply { isDaemon = true } }
    private val queue = ArrayList<JSONObject>()
    private lateinit var prefs: SharedPreferences
    private var app = ""
    private var ver = ""
    private var kids = false
    private var iid: String? = null
    private var sid = UUID.randomUUID().toString()
    private var started = 0
    private var openedAt = 0L
    private var lastAttempt = 0L
    private var failed = false
    @Volatile private var ready = false

    /** Call once from Application.onCreate(). kids = true for children's apps (no install id). */
    fun init(application: Application, appId: String, versionName: String, kids: Boolean = false, defaultOn: Boolean = !kids) {
        if (ready) return
        prefs = application.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        app = appId; ver = versionName; this.kids = kids
        if (!prefs.contains("enabled")) prefs.edit().putBoolean("enabled", defaultOn).apply()
        if (!kids) {
            iid = prefs.getString("iid", null) ?: UUID.randomUUID().toString().also { prefs.edit().putString("iid", it).apply() }
        }
        ready = true
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(a: Activity) {
                if (started++ == 0) { sid = UUID.randomUUID().toString(); openedAt = System.currentTimeMillis(); event("app_open") }
            }
            override fun onActivityStopped(a: Activity) {
                if (--started == 0) {
                    event("app_close", mapOf("secs" to ((System.currentTimeMillis() - openedAt) / 1000)))
                    flush()
                }
            }
            override fun onActivityCreated(a: Activity, b: Bundle?) {}
            override fun onActivityResumed(a: Activity) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
        exec.scheduleWithFixedDelay({ flush() }, 60, 60, TimeUnit.SECONDS)
    }

    var enabled: Boolean
        get() = ready && prefs.getBoolean("enabled", !kids)
        set(v) {
            if (!ready) return
            prefs.edit().putBoolean("enabled", v).apply()
            if (!v) exec.execute { synchronized(queue) { queue.clear() }; prefs.edit().remove("pending").apply() }
        }

    fun screen(name: String) = event("screen", screen = name)
    fun tap(screen: String, id: String) = event("tap", screen = screen, id = id)

    /** Records an event. Props: at most 8, values String/Number/Boolean, strings cut to 64 chars. Never pass personal data. */
    fun event(name: String, props: Map<String, Any?>? = null, screen: String? = null, id: String? = null) {
        if (!enabled) return
        try {
            val e = JSONObject().put("t", System.currentTimeMillis()).put("n", name)
            screen?.let { e.put("s", it.take(64)) }
            id?.let { e.put("id", it.take(64)) }
            if (!props.isNullOrEmpty()) {
                val p = JSONObject()
                props.entries.take(8).forEach { (k, v) ->
                    when (v) { is String -> p.put(k, v.take(64)); is Number, is Boolean -> p.put(k, v); else -> {} }
                }
                e.put("p", p)
            }
            val size = synchronized(queue) { queue.add(e); queue.size }
            if (size >= BATCH) flush()
        } catch (_: Throwable) { }
    }

    /** Sends queued events in the background. Never throws, never blocks the caller. */
    fun flush() {
        if (!ready) return
        exec.execute {
            try { send() } catch (_: Throwable) { }
        }
    }

    private fun send() {
        if (!enabled) return
        val now = System.currentTimeMillis()
        // Merge memory queue into the disk queue (cap 500, drop oldest).
        val pending = loadPending()
        synchronized(queue) { queue.forEach { pending.put(it) }; queue.clear() }
        var arr = pending
        if (arr.length() > MAX_DISK) {
            val trimmed = JSONArray(); for (i in arr.length() - MAX_DISK until arr.length()) trimmed.put(arr.get(i)); arr = trimmed
        }
        savePending(arr)
        if (arr.length() == 0) return
        // After a failure, wait at least 60 s before trying again.
        if (failed && now - lastAttempt < MIN_RETRY_MS) return
        lastAttempt = now
        var sent = 0
        while (sent < arr.length()) {
            val chunk = JSONArray(); var i = sent
            while (i < arr.length() && chunk.length() < 100) { chunk.put(arr.get(i)); i++ }
            if (!post(chunk)) { failed = true; break }
            sent = i
        }
        if (sent > 0) {
            val rest = JSONArray(); for (i in sent until arr.length()) rest.put(arr.get(i))
            savePending(rest)
            if (sent == arr.length()) failed = false
        }
    }

    private fun post(events: JSONArray): Boolean {
        val body = JSONObject()
            .put("app", app).put("ver", ver)
            .put("os", "android ${Build.VERSION.RELEASE}")
            .put("lang", Locale.getDefault().language)
            .put("iid", if (kids) JSONObject.NULL else iid)
            .put("sid", sid)
            .put("events", events)
        val c = URL(ENDPOINT).openConnection() as HttpURLConnection
        return try {
            c.requestMethod = "POST"; c.connectTimeout = 10_000; c.readTimeout = 10_000; c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = c.responseCode
            code in 200..299 || code == 400 // 400 = rejected batch; drop it rather than retry forever
        } catch (_: Throwable) { false } finally { c.disconnect() }
    }

    private fun loadPending(): JSONArray = try { JSONArray(prefs.getString("pending", "[]")) } catch (_: Throwable) { JSONArray() }
    private fun savePending(a: JSONArray) { prefs.edit().putString("pending", a.toString()).apply() }
}
