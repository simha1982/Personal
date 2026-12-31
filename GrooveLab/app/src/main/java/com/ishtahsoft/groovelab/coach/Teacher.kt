package com.ishtahsoft.groovelab.coach

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Guru's voice. Uses the phone's own text-to-speech engine; if no voice is installed
 * the app still works and shows the same words on screen.
 */
class Teacher(context: Context) {
    private val waiting = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
    @Volatile private var ready = false
    var enabled = true

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            applyLocale(com.ishtahsoft.groovelab.data.Coach.persona.locale)
            tts.setSpeechRate(0.95f)
            tts.setPitch(1.1f)
        }
    }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String) {}
            override fun onDone(id: String) { waiting.remove(id)?.complete(Unit) }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String) { waiting.remove(id)?.complete(Unit) }
        })
    }

    /** Speak without waiting (feedback while dancing). Drops anything still being said. */
    fun say(text: String) {
        if (!enabled || !ready) return
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    /** Speak and wait until finished (lessons). Falls back to a reading-time pause. */
    suspend fun sayAndWait(text: String) {
        if (!enabled || !ready) {
            delay(600L + text.length * 55L)
            return
        }
        val id = UUID.randomUUID().toString()
        val done = CompletableDeferred<Unit>()
        waiting[id] = done
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        withTimeoutOrNull(8000L + text.length * 80L) { done.await() }
    }

    /** Use the teacher's accent if the phone has that voice, else English. */
    fun applyLocale(locale: Locale) {
        if (!ready) return
        tts.language = if (tts.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE) locale else Locale.US
    }

    fun stop() { if (ready) tts.stop() }

    fun shutdown() { tts.stop(); tts.shutdown() }
}
