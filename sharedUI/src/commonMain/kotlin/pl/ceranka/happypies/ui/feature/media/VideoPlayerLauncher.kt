package pl.ceranka.happypies.ui.feature.media

import androidx.compose.runtime.Composable

fun interface VideoPlayerLauncher {
    fun play(url: String)
}

@Composable
expect fun rememberVideoPlayerLauncher(): VideoPlayerLauncher