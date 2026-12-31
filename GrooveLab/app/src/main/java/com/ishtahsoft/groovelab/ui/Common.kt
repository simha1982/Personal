package com.ishtahsoft.groovelab.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/** A beat counter driven by the clock, for silent previews in lists. */
@Composable
fun rememberPreviewBeat(bpm: Int = 100): Float {
    var beat by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(bpm) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now -> beat = (now - start) / 1e9f * bpm / 60f }
        }
    }
    return beat
}

/** Calls [onLeave] when the app goes to the background (to stop the music). */
@Composable
fun OnBackground(onLeave: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val cb by rememberUpdatedState(onLeave)
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) cb() }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
}
