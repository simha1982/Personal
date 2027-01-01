package com.ishtahsoft.groovelab.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ishtahsoft.groovelab.dance.DanceStyle
import com.ishtahsoft.groovelab.dance.Moves
import com.ishtahsoft.groovelab.dance.Pose
import com.ishtahsoft.groovelab.dance.style
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.exp
import kotlin.math.floor
import com.ishtahsoft.groovelab.data.Coach
import com.ishtahsoft.groovelab.data.TeacherPhotos

/** Round photo of this style's teacher, or the country emoji when there is no photo. */
@Composable
fun TeacherAvatar(style: DanceStyle?, size: Dp = 48.dp) {
    val context = LocalContext.current
    val bmp = remember(style, Coach.persona.region) { TeacherPhotos.photo(context, style) }
    if (bmp != null) {
        Image(
            bmp.asImageBitmap(), contentDescription = "${Coach.name}, your teacher (AI-made picture)",
            contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
            modifier = Modifier.size(size).clip(CircleShape).border(2.dp, Cyan, CircleShape),
        )
    } else {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) { Text(Coach.persona.emoji, fontSize = (size.value * 0.55f).sp) }
    }
}

/** The teacher's full photo, for the Learn tab's welcome card. */
@Composable
fun TeacherPortrait(style: DanceStyle?, modifier: Modifier) {
    val context = LocalContext.current
    val bmp = remember(style, Coach.persona.region) { TeacherPhotos.photo(context, style) } ?: return
    Image(bmp.asImageBitmap(), "${Coach.name}, your teacher (AI-made picture)", modifier,
        contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
}

/**
 * The teacher showing a move: her AI-made photo in the move's key pose, gently bouncing on the beat.
 * Falls back to the drawn dancer for countries that have no teacher photos yet.
 */
@Composable
fun TeacherMove(moveId: String?, beat: Float, pose: Pose, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val move = remember(moveId) { moveId?.let { id -> runCatching { Moves.get(id) }.getOrNull() } }
    val bmp = remember(moveId, Coach.persona.region) {
        val st = move?.style
        moveId?.let { TeacherPhotos.pose(context, it, st) } ?: TeacherPhotos.photo(context, st)
    }
    // Flipbook: when the move has a photo per key pose, show the one closest to the pose now.
    val frames = remember(moveId, Coach.persona.region) {
        move?.let { m -> TeacherPhotos.frames(context, m.id, m.style, m.frames.size) }
    }
    if (bmp == null) { StickDancer(pose, modifier); return }
    val shown = if (frames != null && move != null) {
        val k = move.frames.indices.minByOrNull { i ->
            val f = move.frames[i]
            minOf(poseDistance(f, pose), poseDistance(f.mirrored(), pose))
        } ?: 0
        frames[k] ?: bmp
    } else bmp
    // A small bounce on each beat so the picture feels alive and shows the rhythm.
    val phase = beat - floor(beat)
    val bounce = 1f + 0.035f * exp(-phase * 6f)
    Image(
        shown.asImageBitmap(), contentDescription = "${Coach.name} showing the move (AI-made picture)",
        contentScale = ContentScale.Fit,
        modifier = modifier.graphicsLayer { scaleX = bounce; scaleY = bounce; transformOrigin = TransformOrigin(0.5f, 1f) },
    )
}

internal fun poseDistance(a: Pose, b: Pose): Float =
    kotlin.math.abs(a.lUp - b.lUp) + kotlin.math.abs(a.lFo - b.lFo) + kotlin.math.abs(a.rUp - b.rUp) +
        kotlin.math.abs(a.rFo - b.rFo) + kotlin.math.abs(a.lTh - b.lTh) + kotlin.math.abs(a.rTh - b.rTh) +
        kotlin.math.abs(a.torso - b.torso) + 100f * kotlin.math.abs(a.x - b.x)
