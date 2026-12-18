package com.dilzx.hyrify.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.dilzx.hyrify.Config
import com.dilzx.hyrify.R
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import kotlinx.coroutines.delay

/**
 * Approved splash sequence:
 * 1) 2 seconds Hyrify claymorphism logo photo
 * 2) Hyric Studio claymorphism video (black for dark theme, white for light theme)
 */
@Composable
fun SplashScreen(
    isDarkTheme: Boolean,
    onFinished: () -> Unit
) {
    val palette = LocalClayPalette.current
    var showVideo by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(Config.SPLASH_LOGO_DURATION_MS)
        showVideo = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = !showVideo,
            enter = fadeIn(tween(350)),
            exit = fadeOut(tween(250))
        ) {
            Image(
                painter = painterResource(id = R.drawable.hyrify_logo),
                contentDescription = "Hyrify",
                modifier = Modifier.size(210.dp),
                contentScale = ContentScale.Fit
            )
        }

        if (showVideo) {
            SplashVideoPlayer(
                rawResId = if (isDarkTheme) R.raw.splash_hyric_dark else R.raw.splash_hyric_light,
                onVideoEnded = onFinished
            )
        }
    }
}

@Composable
private fun SplashVideoPlayer(
    rawResId: Int,
    onVideoEnded: () -> Unit
) {
    val context = LocalContext.current
    val player = remember(rawResId) {
        ExoPlayer.Builder(context).build().apply {
            val uri = Uri.parse("android.resource://${context.packageName}/$rawResId")
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_OFF
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) onVideoEnded()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                this.player = player
            }
        }
    )
}
