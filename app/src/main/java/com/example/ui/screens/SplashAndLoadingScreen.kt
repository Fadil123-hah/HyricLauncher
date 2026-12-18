package com.example.ui.screens

import android.os.Build
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.ui.theme.LocalHyrifyClayPalette
import com.example.ui.viewmodel.BootstrapStage
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun SplashAndLoadingScreen(
    stage: BootstrapStage,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    onSplashVideoCompleted: () -> Unit = {},
    onSkipSplash: () -> Unit = {}
) {
    val clay = LocalHyrifyClayPalette.current
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val isRobolectric = remember {
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.MODEL.contains("robolectric", ignoreCase = true)
    }
    val latestOnCompleted by rememberUpdatedState(onSplashVideoCompleted)

    val splashResId = if (clay.isDark) R.raw.hyric_splash_dark else R.raw.hyric_splash_light
    val backdropColor = if (clay.isDark) Color.Black else Color.White

    // Ensure reduceMotion or Robolectric/test environment doesn't stall on MediaCodec
    LaunchedEffect(reduceMotion, isInspection, isRobolectric) {
        if (isInspection) return@LaunchedEffect
        if (isRobolectric) {
            delay(300L)
            latestOnCompleted()
        } else if (reduceMotion) {
            delay(1400L)
            latestOnCompleted()
        }
    }

    val exoPlayer = remember(splashResId, isInspection, isRobolectric) {
        if (isInspection || isRobolectric) {
            null
        } else {
            runCatching {
                ExoPlayer.Builder(context).build().apply {
                    val uri = RawResourceDataSource.buildRawResourceUri(splashResId)
                    setMediaItem(MediaItem.fromUri(uri))
                    repeatMode = Player.REPEAT_MODE_OFF
                    volume = 0f
                    videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                    playWhenReady = true
                    prepare()
                }
            }.getOrNull()
        }
    }

    if (exoPlayer == null && !isInspection && !isRobolectric) {
        LaunchedEffect(Unit) {
            latestOnCompleted()
        }
    }

    DisposableEffect(exoPlayer) {
        if (exoPlayer == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        latestOnCompleted()
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    latestOnCompleted()
                }
            }
            exoPlayer.addListener(listener)
            onDispose {
                exoPlayer.removeListener(listener)
                exoPlayer.release()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropColor)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        if (exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(backdropColor.toArgb())
                        setBackgroundColor(backdropColor.toArgb())
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                    view.setShutterBackgroundColor(backdropColor.toArgb())
                    view.setBackgroundColor(backdropColor.toArgb())
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("splash_video_player")
            )
        }

        // Unobtrusive top-right Skip pill with 48.dp touch target
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(clay.surfaceSecondary.copy(alpha = 0.72f))
                    .clickable(role = Role.Button, onClick = onSkipSplash)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("splash_skip_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Lewati",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = clay.textSecondary
                )
            }
        }

        // Subtle bottom progress strip shown when async catalog hydration outlasts video
        AnimatedVisibility(
            visible = stage == BootstrapStage.ASYNC_LOADING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.testTag("hyric_loading_stage")
            ) {
                Text(
                    text = "Menyiapkan katalog musik...",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = clay.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(168.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = clay.primary,
                    trackColor = clay.surfaceSecondary
                )
            }
        }
    }
}
