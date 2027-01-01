package com.ishtahsoft.groovelab.ui

import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.ishtahsoft.groovelab.data.MoveVideo
import kotlin.math.abs

/**
 * Shows the real dancer for a move.
 * - [holdCount] set: paused on that count (used by the step-by-step lesson).
 * - otherwise: plays in step with [beat] (counts from 0) at [bpm], looping over [loopCounts].
 */
@OptIn(UnstableApi::class)
@Composable
fun MoveVideoView(
    video: MoveVideo,
    loopCounts: Int,
    beat: () -> Float,
    bpm: Int,
    holdCount: Int?,
    mirror: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val player = remember(video.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(video.uri))
            volume = 0f
            prepare()
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    val currentBeat by rememberUpdatedState(beat)

    LaunchedEffect(player, holdCount, bpm, loopCounts) {
        if (!video.sync) {
            // AI teacher clip: loop it as it is; slower while Guru is teaching the counts.
            player.repeatMode = Player.REPEAT_MODE_ALL
            player.playbackParameters = PlaybackParameters(if (holdCount != null) 0.6f else 1f)
            player.play()
            return@LaunchedEffect
        }
        if (holdCount != null) {
            player.pause()
            // A moment after the beat, when the dancer has arrived in the position.
            player.seekTo(video.countMs(holdCount) + (video.beatMs * 0.15).toLong())
            return@LaunchedEffect
        }
        player.playbackParameters = PlaybackParameters((bpm.toFloat() / video.bpm).coerceIn(0.25f, 4f))
        player.play()
        while (true) {
            withFrameNanos { }
            val b = currentBeat()
            val inLoop = ((b % loopCounts) + loopCounts) % loopCounts
            val target = video.startMs + (inLoop * video.beatMs).toLong()
            // Only correct drift once the video is ready; seeking every frame would freeze it.
            if (player.playbackState == Player.STATE_READY && abs(player.currentPosition - target) > 350) {
                player.seekTo(target)
            }
            if (!player.playWhenReady) player.play()
        }
    }

    AndroidView(
        factory = {
            PlayerView(it).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                this.player = player
            }
        },
        update = { it.player = player },
        modifier = modifier.graphicsLayer { scaleX = if (mirror) -1f else 1f },
    )
}

/**
 * The teacher for a dance screen: the move's video when there is one (looping AI clip or a filmed one
 * in step with the beat), otherwise her photos.
 */
@Composable
fun TeacherShow(moveId: String, beat: Float, target: com.ishtahsoft.groovelab.dance.Pose, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val video = remember(moveId) { com.ishtahsoft.groovelab.data.MoveMedia.find(context, moveId) }
    if (video == null) {
        TeacherMove(moveId, beat, target, modifier)
        return
    }
    val frames = remember(moveId) { runCatching { com.ishtahsoft.groovelab.dance.Moves.get(moveId).frames.size }.getOrDefault(4) }
    androidx.compose.foundation.layout.Box(modifier) {
        androidx.compose.runtime.key(moveId) {
            MoveVideoView(video, frames * 2, { beat }, video.bpm, null, mirror = false, modifier = Modifier.matchParentSize())
        }
    }
}
