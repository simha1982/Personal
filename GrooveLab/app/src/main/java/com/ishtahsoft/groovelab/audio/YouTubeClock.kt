package com.ishtahsoft.groovelab.audio

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import com.ishtahsoft.groovelab.dance.COUNT_IN

/**
 * YouTube's official IFrame player in a WebView. The app never touches the audio: it only asks
 * the player to play, pause or seek, and reads the play time to keep Guru on the beat.
 * The player stays visible with YouTube's own controls and branding.
 */
class YouTubePlayer(context: Context, val videoId: String) {
    @Volatile var timeSec = 0.0; private set
    @Volatile private var timeAt = 0L
    @Volatile var playing = false; private set
    @Volatile var ready = false; private set
    @Volatile var error: Int? = null; private set
    @Volatile var ended = false; private set
    private val main = Handler(Looper.getMainLooper())

    @SuppressLint("SetJavaScriptEnabled")
    val view: WebView = WebView(context).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        webChromeClient = WebChromeClient()
        webViewClient = object : WebViewClient() {
            // Links inside the player (YouTube logo, title) must not take over the app's view.
            override fun shouldOverrideUrlLoading(v: WebView, r: android.webkit.WebResourceRequest) = true
        }
        addJavascriptInterface(Bridge(), "Guru")
        setBackgroundColor(0xFF000000.toInt())
        loadDataWithBaseURL(ORIGIN, html(videoId), "text/html", "utf-8", null)
    }

    private inner class Bridge {
        @JavascriptInterface fun time(t: Double, state: Int) {
            timeSec = t; timeAt = SystemClock.elapsedRealtime(); playing = state == 1
            if (state == 0) ended = true else if (state == 1) ended = false
        }
        @JavascriptInterface fun onReady() { ready = true }
        @JavascriptInterface fun onError(code: Int) { error = code }
    }

    /** Play time in ms, smoothed between the player's updates. */
    fun nowMs(): Double {
        val extra = if (playing) (SystemClock.elapsedRealtime() - timeAt).coerceAtMost(300) else 0
        return timeSec * 1000 + extra
    }

    private fun js(code: String) { main.post { view.evaluateJavascript(code, null) } }
    fun play() = js("guruPlay()")
    fun pause() = js("guruPause()")
    fun restart() = js("guruRestart()")
    /** YouTube's own speed setting (0.5 to 1), for slow practice. */
    fun speed(rate: Double) = js("guruSpeed($rate)")

    fun release() { main.post { runCatching {
        view.evaluateJavascript("guruPause()", null)
        (view.parent as? android.view.ViewGroup)?.removeView(view)
        view.destroy()
    } } }

    companion object {
        // YouTube asks apps to identify themselves with https://<package name> as the Referer.
        const val ORIGIN = "https://com.ishtahsoft.groovelab"
        fun html(id: String) = """
<!DOCTYPE html><html><head><meta name="referrer" content="strict-origin-when-cross-origin"><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;padding:0;background:#000;height:100%;overflow:hidden}#p{width:100%;height:100%}</style>
</head><body><div id="p"></div>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
var player;
function onYouTubeIframeAPIReady(){
  player=new YT.Player('p',{host:'https://www.youtube-nocookie.com',width:'100%',height:'100%',videoId:'$id',
    playerVars:{playsinline:1,rel:0,autoplay:0,modestbranding:1,origin:'$ORIGIN'},
    events:{onReady:function(){Guru.onReady();},onError:function(e){Guru.onError(e.data);}}});
  setInterval(function(){ if(player&&player.getCurrentTime){
    Guru.time(player.getCurrentTime(), player.getPlayerState());} },100);
}
function guruPlay(){ if(player&&player.playVideo) player.playVideo(); }
function guruPause(){ if(player&&player.pauseVideo) player.pauseVideo(); }
function guruSpeed(r){ if(player&&player.setPlaybackRate) player.setPlaybackRate(r); }
function guruRestart(){ if(player&&player.seekTo){ player.seekTo(0,true); player.playVideo(); } }
</script></body></html>"""
    }
}

/** Dance beats from the YouTube play time, with the tempo and first beat the child tapped. */
class YouTubeClock(private val player: YouTubePlayer, private val beatMs: Double, firstBeatMs: Double) : BeatClock {
    private val danceStartMs: Double
    init {
        var t = firstBeatMs
        while (t < COUNT_IN * beatMs) t += beatMs
        danceStartMs = t
    }
    override fun start() { player.restart() }
    override fun stop() { player.pause() }
    override fun beat(): Float =
        if (player.timeSec <= 0.0 && !player.playing) 0f
        else ((player.nowMs() - danceStartMs) / beatMs).toFloat() + COUNT_IN
}

/** Turns taps on the beat (in play-time ms) into a tempo and the time of the first beat. */
object TapTempo {
    data class Result(val bpm: Double, val firstBeatMs: Double)

    /** When the song's tempo is known, taps only need to find where the beats fall. */
    fun fitPhase(taps: List<Double>, bpm: Double): Result? {
        if (taps.size < 2) return null
        val b = 60_000.0 / bpm
        // Average the taps' positions within a beat, as angles so 0.95 and 0.05 average to 0.
        var sx = 0.0; var sy = 0.0
        for (t in taps) { val a = 2 * Math.PI * (((t % b) + b) % b) / b; sx += Math.cos(a); sy += Math.sin(a) }
        val a = Math.atan2(sy, sx).let { if (it < 0) it + 2 * Math.PI else it }
        return Result(bpm, a / (2 * Math.PI) * b)
    }

    fun fit(taps: List<Double>): Result? {
        if (taps.size < 5) return null
        val gaps = taps.zipWithNext { a, b -> b - a }.filter { it in 250.0..1500.0 }
        if (gaps.size < 4) return null
        val beatMs = gaps.sorted()[gaps.size / 2]
        // Least squares fit of tap i = first + n_i * beat, with n_i the nearest whole beat.
        var first = taps.first()
        val ns = taps.map { Math.round((it - first) / beatMs).toDouble() }
        val n = ns.size
        val sx = ns.sum(); val sy = taps.sum()
        val sxx = ns.sumOf { it * it }; val sxy = ns.indices.sumOf { ns[it] * taps[it] }
        val d = n * sxx - sx * sx
        val slope = if (d != 0.0) (n * sxy - sx * sy) / d else beatMs
        val b = if (slope in beatMs * 0.8..beatMs * 1.2) slope else beatMs
        first = (sy - b * sx) / n
        val phase = ((first % b) + b) % b
        return Result(60_000.0 / b, phase)
    }
}
