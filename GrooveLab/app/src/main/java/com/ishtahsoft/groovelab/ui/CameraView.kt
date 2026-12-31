package com.ishtahsoft.groovelab.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ishtahsoft.groovelab.coach.Frame
import com.ishtahsoft.groovelab.coach.Limb
import com.ishtahsoft.groovelab.coach.Point
import com.ishtahsoft.groovelab.coach.PoseTracker
import java.util.concurrent.Executors
import kotlin.math.min

/** Asks for the camera if needed, then shows [content]; explains why the camera is used. */
@Composable
fun CameraPermissionGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    if (granted) content() else {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "${com.ishtahsoft.groovelab.data.Coach.name} uses the camera to watch you dance and tell you how you're doing.\n\n" +
                    "Everything happens on this phone. Nothing is recorded, saved or sent anywhere.",
                textAlign = TextAlign.Center,
            )
            Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }, modifier = Modifier.padding(top = 16.dp)) {
                Text("Turn on camera")
            }
        }
    }
}

/**
 * Front camera, mirrored like a mirror, with the dancer's body lines drawn on top: green where it
 * matches the move, orange where it's close and red where it needs work.
 */
@Composable
fun CameraCoachView(
    limbScores: Map<Limb, Float>,
    onFrame: (Frame) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val tracker = remember { PoseTracker(context) }
    val frame by tracker.frames.collectAsState()
    val err by tracker.error.collectAsState()
    val latest by rememberUpdatedState(onFrame)

    DisposableEffect(owner) {
        val executor = Executors.newSingleThreadExecutor()
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            provider = future.get()
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
                .also { it.setAnalyzer(executor) { img -> tracker.analyze(img) } }
            runCatching {
                provider?.unbindAll()
                provider?.bindToLifecycle(owner, CameraSelector.DEFAULT_FRONT_CAMERA, analysis)
            }.onFailure { tracker.error.value = "Camera not available: ${it.message}" }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            provider?.unbindAll()
            executor.shutdown()
            tracker.close()
        }
    }

    LaunchedEffect(frame) { frame?.let { latest(it) } }

    Box(modifier.background(Color.Black)) {
        val f = frame
        if (f != null && err != null) {
            Text(err ?: "", color = Color.White, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).background(Color.Black.copy(alpha = 0.6f)).padding(8.dp))
        }
        if (f != null) {
            val bmp = remember(f) { f.image.asImageBitmap() }
            Canvas(Modifier.fillMaxSize()) {
                // Fill the box, cropping the edges, and use the same mapping for the body lines.
                val scale = maxOf(size.width / bmp.width, size.height / bmp.height)
                val w = bmp.width * scale; val h = bmp.height * scale
                val left = (size.width - w) / 2; val top = (size.height - h) / 2
                drawImage(
                    bmp, dstOffset = IntOffset(left.toInt(), top.toInt()),
                    dstSize = IntSize(w.toInt(), h.toInt()),
                )
                val pts = f.points ?: return@Canvas
                fun at(p: Point) = Offset(left + p.x * w, top + p.y * h)
                val stroke = min(size.width, size.height) * 0.018f
                // Pair each landmark chain with the limb it scores (picked by screen side).
                val aLeft = pts[11].x <= pts[12].x
                val hLeft = pts[23].x <= pts[24].x
                val chains = listOf(
                    Triple(if (aLeft) 11 else 12, if (aLeft) 13 else 14, Limb.L_UP),
                    Triple(if (aLeft) 13 else 14, if (aLeft) 15 else 16, Limb.L_FO),
                    Triple(if (aLeft) 12 else 11, if (aLeft) 14 else 13, Limb.R_UP),
                    Triple(if (aLeft) 14 else 13, if (aLeft) 16 else 15, Limb.R_FO),
                    Triple(if (hLeft) 23 else 24, if (hLeft) 25 else 26, Limb.L_TH),
                    Triple(if (hLeft) 25 else 26, if (hLeft) 27 else 28, Limb.L_SH),
                    Triple(if (hLeft) 24 else 23, if (hLeft) 26 else 25, Limb.R_TH),
                    Triple(if (hLeft) 26 else 25, if (hLeft) 28 else 27, Limb.R_SH),
                )
                val white = Color.White.copy(alpha = 0.7f)
                for ((i, j) in listOf(11 to 12, 23 to 24, 11 to 23, 12 to 24)) {
                    if (pts[i].visible > 0.5f && pts[j].visible > 0.5f)
                        drawLine(white, at(pts[i]), at(pts[j]), stroke * 0.7f, StrokeCap.Round)
                }
                for ((i, j, limb) in chains) {
                    if (pts[i].visible < 0.5f || pts[j].visible < 0.5f) continue
                    val s = limbScores[limb]
                    val c = when {
                        s == null -> white
                        s >= 0.7f -> Color(0xFF69F0AE)
                        s >= 0.45f -> Color(0xFFFFB74D)
                        else -> Color(0xFFFF5252)
                    }
                    drawLine(c, at(pts[i]), at(pts[j]), stroke, StrokeCap.Round)
                    drawCircle(c, stroke * 0.8f, at(pts[j]))
                }
            }
        } else {
            Text(err ?: "Starting camera…", color = Color.White, modifier = Modifier.align(Alignment.Center).padding(16.dp),
                textAlign = TextAlign.Center)
        }
    }
}
