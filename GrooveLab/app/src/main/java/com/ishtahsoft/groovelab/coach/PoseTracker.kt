package com.ishtahsoft.groovelab.coach

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** One camera frame (mirrored, upright) and the body points found in it. */
class Frame(val image: Bitmap, val points: List<Point>?)

/**
 * Finds the dancer's body in camera frames with MediaPipe's pose model, bundled in the app and
 * run fully on the phone. Frames are never saved or sent anywhere.
 */
class PoseTracker(context: Context) {
    private val _frames = MutableStateFlow<Frame?>(null)
    val frames: StateFlow<Frame?> = _frames
    @Volatile private var pending: Bitmap? = null
    private var lastTs = 0L
    val error = MutableStateFlow<String?>(null)
    // The camera thread feeds frames while the screen may close the model: never let both happen
    // at once, or MediaPipe's native code crashes.
    private val lock = Any()
    @Volatile private var closed = false

    private val landmarker: PoseLandmarker? = runCatching {
        val options = PoseLandmarker.PoseLandmarkerOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetPath("pose_landmarker_lite.task")
                    .setDelegate(Delegate.CPU)
                    .build(),
            )
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumPoses(1)
            .setMinPoseDetectionConfidence(0.5f)
            .setMinPosePresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setResultListener { result, _ ->
                val img = pending ?: return@setResultListener
                val pts = result.landmarks().firstOrNull()?.map {
                    Point(it.x(), it.y(), it.visibility().orElse(1f))
                }
                _frames.value = Frame(img, pts)
            }
            .setErrorListener { e -> error.value = e.message }
            .build()
        PoseLandmarker.createFromOptions(context, options)
    }.onFailure {
        android.util.Log.e("PoseTracker", "Pose model failed to load", it)
        error.value = "The camera coach can't run on this phone, but you can still dance along!"
    }.getOrNull()

    /** CameraX analyzer: turn the frame upright, mirror it like a mirror, and look for a body. */
    fun analyze(proxy: ImageProxy) {
        if (closed) { proxy.close(); return }
        try {
            val raw = proxy.toBitmap()
            val m = Matrix().apply {
                postRotate(proxy.imageInfo.rotationDegrees.toFloat())
                postScale(-1f, 1f)
            }
            val upright = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
            val lm = landmarker
            if (lm == null) {
                _frames.value = Frame(upright, null)
                return
            }
            var ts = SystemClock.uptimeMillis()
            if (ts <= lastTs) ts = lastTs + 1
            lastTs = ts
            synchronized(lock) {
                if (closed) return
                pending = upright
                lm.detectAsync(BitmapImageBuilder(upright).build(), ts)
            }
        } catch (e: Exception) {
            error.value = e.message
        } finally {
            proxy.close()
        }
    }

    fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            runCatching { landmarker?.close() }
        }
    }
}
