package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.creative.GuitarChordHelper
import com.example.creative.GuitarChordShape
import com.example.data.network.LrcParser
import com.example.domain.model.AppPreferences
import com.example.domain.model.AudioEffectsState
import com.example.domain.model.AudioStylePreset
import com.example.domain.model.LyricsDocument
import com.example.domain.model.PlaybackQueue
import com.example.domain.model.PlaybackState
import com.example.domain.model.PlayerStatus
import com.example.domain.model.RepeatMode
import com.example.domain.model.SleepTimerState
import com.example.domain.model.Track
import com.example.ui.theme.ClayButton
import com.example.ui.theme.ClayCard
import com.example.ui.theme.ClayChip
import com.example.ui.theme.ClayIconButton
import com.example.ui.theme.HyrifyEmptyState
import com.example.ui.theme.HyrifyError
import com.example.ui.theme.LocalHyrifyClayPalette
import com.example.ui.theme.claySurface
import com.example.ui.theme.hyrifyAtmosphericBackdrop
import com.example.ui.viewmodel.UiLoadState
import kotlin.math.roundToInt

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    val clay = LocalHyrifyClayPalette.current
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .claySurface(
                cornerRadius = 22.dp,
                surfaceColor = clay.surface,
                palette = clay
            )
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = null,
        shadowElevation = 0.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackArtwork(
                    artworkUrl = track.artworkUrl,
                    contentDescription = track.title,
                    size = 44.dp,
                    cornerRadius = 12.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = clay.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (playbackState.status) {
                            PlayerStatus.LOADING, PlayerStatus.BUFFERING -> "Memuat audio..."
                            PlayerStatus.ERROR -> playbackState.errorMessage ?: "Gagal memutar"
                            else -> track.artistName
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (playbackState.status == PlayerStatus.ERROR) HyrifyError else clay.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_play_pause_button")
                ) {
                    if (playbackState.status == PlayerStatus.LOADING || playbackState.status == PlayerStatus.BUFFERING) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = clay.primary)
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Jeda" else "Putar",
                            tint = clay.primary
                        )
                    }
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("mini_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Berikutnya",
                        tint = clay.textPrimary
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = clay.primary,
                trackColor = clay.surfaceSecondary
            )
        }
    }
}

/**
 * Auvalys-inspired Dynamic Island floating pill: compact waveform/artwork pill that expands inline on tap
 * to reveal controls & active lyric snippet, or restores the full player.
 */
@Composable
fun FloatingPlayerBubble(
    playbackState: PlaybackState,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
    activeLyricLine: String? = null,
    onTogglePlayPause: () -> Unit = {},
    onNext: () -> Unit = {}
) {
    val clay = LocalHyrifyClayPalette.current
    val track = playbackState.currentTrack
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var islandExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = { islandExpanded = !islandExpanded },
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
            .claySurface(
                cornerRadius = 28.dp,
                surfaceColor = Color(0xFF0C1213),
                palette = clay,
                isAccent = !islandExpanded
            )
            .testTag("floating_player_bubble"),
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        border = null,
        shadowElevation = 0.dp
    ) {
        AnimatedContent(targetState = islandExpanded, label = "dynamic_island") { expanded ->
            if (!expanded) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (track != null) {
                        TrackArtwork(
                            artworkUrl = track.artworkUrl,
                            contentDescription = track.title,
                            size = 28.dp,
                            cornerRadius = 8.dp
                        )
                    }
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                        contentDescription = "Dynamic Island",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    if (track != null) {
                        Text(
                            text = track.title,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 120.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(min = 248.dp, max = 300.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (track != null) {
                            TrackArtwork(
                                artworkUrl = track.artworkUrl,
                                contentDescription = track.title,
                                size = 36.dp,
                                cornerRadius = 10.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track?.title ?: "Hyrify",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeLyricLine?.takeIf { it.isNotBlank() } ?: track?.artistName.orEmpty(),
                                color = clay.primaryLight,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onRestore) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Buka pemutar penuh",
                                tint = Color.White
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onTogglePlayPause) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) "Jeda" else "Putar",
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = onNext) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Berikutnya",
                                tint = Color.White
                            )
                        }
                        ClayChip(
                            label = "Buka",
                            selected = true,
                            onClick = onRestore
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpandedPlayerOverlay(
    playbackState: PlaybackState,
    queue: PlaybackQueue,
    isLiked: Boolean,
    lyricsState: UiLoadState<LyricsDocument>,
    preferences: AppPreferences,
    audioEffects: AudioEffectsState,
    sleepTimer: SleepTimerState,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onClearUpcomingQueue: () -> Unit,
    onSelectEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (String) -> Unit,
    onChangeBandLevel: (Int, Int) -> Unit,
    onChangeSpeedPitch: (Float, Float) -> Unit,
    onStartSleepTimer: (Int, Boolean) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onLyricsFontChange: (Float) -> Unit,
    onLyricsOffsetChange: (Long) -> Unit,
    onOpenArtist: (String, String) -> Unit,
    onCreatePosterFromTrack: (Track, String?) -> Unit,
    onSelectAudioStyle: (AudioStylePreset) -> Unit = {},
    translatedLyrics: List<String> = emptyList(),
    isTranslatingLyrics: Boolean = false,
    showLyricsTranslation: Boolean = false,
    onToggleLyricsTranslation: () -> Unit = {}
) {
    BackHandler(onBack = onDismiss)
    val track = playbackState.currentTrack ?: return
    val clay = LocalHyrifyClayPalette.current

    var showQueueSheet by remember { mutableStateOf(false) }
    var showAudioControlSheet by remember { mutableStateOf(false) }
    var showLyricsView by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("expanded_player_screen")
    ) {
        if (showLyricsView) {
            LyricsViewScreen(
                track = track,
                lyricsState = lyricsState,
                positionMs = playbackState.positionMs,
                preferences = preferences,
                onBack = { showLyricsView = false },
                onSeekToLine = onSeek,
                onFontSizeChange = onLyricsFontChange,
                onOffsetChange = onLyricsOffsetChange,
                onCreateLyricPoster = { quote ->
                    onDismiss()
                    onCreatePosterFromTrack(track, quote)
                },
                translatedLines = translatedLyrics,
                isTranslating = isTranslatingLyrics,
                showTranslation = showLyricsTranslation,
                onToggleTranslation = onToggleLyricsTranslation
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClayIconButton(
                        onClick = onDismiss,
                        icon = Icons.Rounded.ExpandMore,
                        contentDescription = "Tutup pemutar",
                        modifier = Modifier.testTag("player_collapse_button")
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("SEDANG DIPUTAR", style = MaterialTheme.typography.labelSmall, color = clay.primary)
                        Text(queue.contextLabel, style = MaterialTheme.typography.labelMedium, color = clay.textSecondary)
                    }
                    ClayIconButton(
                        onClick = { showAudioControlSheet = true },
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Kontrol audio dan equalizer",
                        modifier = Modifier.testTag("player_audio_controls_button")
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                TrackArtwork(
                    artworkUrl = track.artworkUrl,
                    contentDescription = "Sampul ${track.title}",
                    size = 264.dp,
                    cornerRadius = 30.dp
                )

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onDismiss()
                                onOpenArtist(track.artistId, track.artistName)
                            }
                    ) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = clay.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artistName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = clay.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onToggleLike(track) },
                        modifier = Modifier.testTag("expanded_like_button")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Sukai lagu",
                            tint = if (isLiked) clay.primary else clay.textSecondary
                        )
                    }
                }

                if (playbackState.errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = playbackState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = HyrifyError
                    )
                } else if (playbackState.preloadedTrackId != null && queue.nextTrack?.id == playbackState.preloadedTrackId) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Berikutnya siap: ${queue.nextTrack?.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = clay.primary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                val dur = playbackState.durationMs.coerceAtLeast(1L)
                val sliderPos = (playbackState.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                Slider(
                    value = sliderPos,
                    onValueChange = { fraction -> onSeek((fraction * dur).toLong()) },
                    colors = SliderDefaults.colors(
                        thumbColor = clay.primary,
                        activeTrackColor = clay.primary,
                        inactiveTrackColor = clay.surfaceSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_seek_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatDurationMs(playbackState.positionMs), style = MaterialTheme.typography.labelSmall, color = clay.textSecondary)
                    Text(formatDurationMs(playbackState.durationMs), style = MaterialTheme.typography.labelSmall, color = clay.textSecondary)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.testTag("player_shuffle_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Acak",
                            tint = if (queue.shuffleEnabled) clay.primary else clay.textSecondary
                        )
                    }
                    ClayIconButton(
                        onClick = onPrevious,
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Lagu sebelumnya",
                        modifier = Modifier.testTag("player_prev_button")
                    )
                    Surface(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("player_play_pause_button"),
                        shape = CircleShape,
                        color = clay.primary,
                        shadowElevation = 8.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (playbackState.status == PlayerStatus.BUFFERING || playbackState.status == PlayerStatus.LOADING) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
                            } else {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playbackState.isPlaying) "Jeda" else "Putar",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                    ClayIconButton(
                        onClick = onNext,
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Lagu berikutnya",
                        modifier = Modifier.testTag("player_next_button")
                    )
                    IconButton(onClick = onCycleRepeat, modifier = Modifier.testTag("player_repeat_button")) {
                        Icon(
                            imageVector = if (queue.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Ulangi",
                            tint = if (queue.repeatMode != RepeatMode.OFF) clay.primary else clay.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayChip(
                        label = "Lirik",
                        selected = false,
                        leadingIcon = Icons.Rounded.Lyrics,
                        onClick = { showLyricsView = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("player_lyrics_button")
                    )
                    ClayChip(
                        label = "Antrean (${queue.items.size})",
                        selected = false,
                        leadingIcon = Icons.Rounded.QueueMusic,
                        onClick = { showQueueSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("player_queue_button")
                    )
                    ClayChip(
                        label = "Poster",
                        selected = false,
                        leadingIcon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            onDismiss()
                            onCreatePosterFromTrack(track, null)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("player_poster_button")
                    )
                }

                if (sleepTimer.active) {
                    Spacer(modifier = Modifier.height(12.dp))
                    ClayCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sleep Timer: ${formatDurationMs(sleepTimer.remainingMs)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = clay.primary
                            )
                            TextButton(onClick = onCancelSleepTimer) {
                                Text("Batalkan")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = clay.surface,
            contentColor = clay.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("queue_sheet")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Antrean Pemutaran", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onClearUpcomingQueue) {
                        Text("Bersihkan")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(queue.items) { idx, item ->
                        val isActive = idx == queue.currentIndex
                        ClayCard(
                            cornerRadius = 16.dp,
                            containerColor = if (isActive) clay.primary.copy(alpha = 0.14f) else clay.surface,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TrackArtwork(artworkUrl = item.artworkUrl, contentDescription = item.title, size = 44.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(item.artistName, style = MaterialTheme.typography.bodySmall, color = clay.textSecondary, maxLines = 1)
                                }
                                if (!isActive) {
                                    if (idx > 0) {
                                        IconButton(onClick = { onMoveQueueItem(idx, idx - 1) }) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Naik")
                                        }
                                    }
                                    if (idx < queue.items.lastIndex) {
                                        IconButton(onClick = { onMoveQueueItem(idx, idx + 1) }) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Turun")
                                        }
                                    }
                                    IconButton(onClick = { onRemoveQueueItem(idx) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus")
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showAudioControlSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAudioControlSheet = false },
            containerColor = clay.surface,
            contentColor = clay.textPrimary
        ) {
            AdvancedAudioControlSheetContent(
                playbackState = playbackState,
                audioEffects = audioEffects,
                sleepTimer = sleepTimer,
                onSelectAudioStyle = onSelectAudioStyle,
                onSelectEqEnabled = onSelectEqEnabled,
                onSelectEqPreset = onSelectEqPreset,
                onChangeBandLevel = onChangeBandLevel,
                onChangeSpeedPitch = onChangeSpeedPitch,
                onStartSleepTimer = onStartSleepTimer,
                onCancelSleepTimer = onCancelSleepTimer
            )
        }
    }
}

@Composable
private fun AdvancedAudioControlSheetContent(
    playbackState: PlaybackState,
    audioEffects: AudioEffectsState,
    sleepTimer: SleepTimerState,
    onSelectAudioStyle: (AudioStylePreset) -> Unit,
    onSelectEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (String) -> Unit,
    onChangeBandLevel: (Int, Int) -> Unit,
    onChangeSpeedPitch: (Float, Float) -> Unit,
    onStartSleepTimer: (Int, Boolean) -> Unit,
    onCancelSleepTimer: () -> Unit
) {
    val clay = LocalHyrifyClayPalette.current
    var fadeOut by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("audio_control_sheet"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Kontrol Audio & Gaya Auvalys", style = MaterialTheme.typography.titleLarge)

        // Auvalys Audio Style Presets (Normal, Slowed+Reverb, Sped Up, Nightcore, Lo-Fi, 8D, Concert)
        ClayCard(cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gaya Pemutaran Audio", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AudioStylePreset.entries) { style ->
                        ClayChip(
                            label = style.label,
                            selected = audioEffects.activeStyle == style,
                            onClick = { onSelectAudioStyle(style) }
                        )
                    }
                }
            }
        }

        // Equalizer Section
        ClayCard(cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = clay.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Equalizer Perangkat", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (audioEffects.eqSupported) "Siap pada sesi audio ${playbackState.audioSessionId}" else "Tidak didukung di driver audio ini",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = audioEffects.eqEnabled,
                        onCheckedChange = onSelectEqEnabled,
                        enabled = audioEffects.eqSupported
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(audioEffects.availablePresets) { preset ->
                        ClayChip(
                            label = preset,
                            selected = audioEffects.selectedPreset == preset,
                            onClick = { onSelectEqPreset(preset) }
                        )
                    }
                }

                audioEffects.bands.forEach { band ->
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${band.centerFreqHz} Hz", style = MaterialTheme.typography.labelSmall)
                            Text("${band.levelMb / 100} dB", style = MaterialTheme.typography.labelSmall, color = clay.primary)
                        }
                        Slider(
                            value = band.levelMb.toFloat(),
                            valueRange = band.minMb.toFloat()..band.maxMb.toFloat().coerceAtLeast(band.minMb + 1f),
                            onValueChange = { onChangeBandLevel(band.index, it.roundToInt()) },
                            enabled = audioEffects.eqSupported
                        )
                    }
                }
            }
        }

        // Dolby Atmos Honest Capability Check
        ClayCard(cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (audioEffects.dolbyAtmosSupported) "Dolby Atmos Didukung" else "Status Dolby Atmos",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = audioEffects.dolbyAtmosStatusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }
        }

        // Tempo & Pitch
        ClayCard(cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = clay.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tempo & Pitch", style = MaterialTheme.typography.titleSmall)
                }
                Text("Kecepatan: ${String.format("%.2fx", playbackState.speed)}", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = playbackState.speed,
                    valueRange = 0.5f..2.0f,
                    onValueChange = { onChangeSpeedPitch(it, playbackState.pitch) }
                )
                Text("Pitch: ${String.format("%.2fx", playbackState.pitch)}", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = playbackState.pitch,
                    valueRange = 0.5f..2.0f,
                    onValueChange = { onChangeSpeedPitch(playbackState.speed, it) }
                )
                TextButton(onClick = { onChangeSpeedPitch(1.0f, 1.0f) }) {
                    Text("Reset 1.0x")
                }
            }
        }

        // Sleep Timer
        ClayCard(cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = clay.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sleep Timer", style = MaterialTheme.typography.titleSmall)
                    }
                    if (sleepTimer.active) {
                        TextButton(onClick = onCancelSleepTimer) { Text("Matikan") }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Fade-out lembut 8 detik terakhir", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = fadeOut, onCheckedChange = { fadeOut = it })
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(10, 15, 30, 60)) { mins ->
                        ClayChip(
                            label = "$mins mnt",
                            selected = false,
                            onClick = { onStartSleepTimer(mins, fadeOut) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun LyricsViewScreen(
    track: Track,
    lyricsState: UiLoadState<LyricsDocument>,
    positionMs: Long,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onSeekToLine: (Long) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onOffsetChange: (Long) -> Unit,
    onCreateLyricPoster: (String?) -> Unit,
    translatedLines: List<String> = emptyList(),
    isTranslating: Boolean = false,
    showTranslation: Boolean = false,
    onToggleTranslation: () -> Unit = {}
) {
    val clay = LocalHyrifyClayPalette.current
    val listState = rememberLazyListState()
    var showChordsPanel by remember { mutableStateOf(false) }
    var transposeSteps by remember { mutableIntStateOf(0) }
    var capoFret by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("lyrics_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artistName, style = MaterialTheme.typography.bodySmall, color = clay.primary)
            }
            ClayIconButton(
                onClick = onBack,
                icon = Icons.Rounded.Close,
                contentDescription = "Tutup lirik"
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Font size & timing offset bar + Auvalys Translation & Guitar Chords chips
        ClayCard(cornerRadius = 18.dp, contentPadding = PaddingValues(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onFontSizeChange(preferences.lyricsFontSizeSp - 2f) }) { Text("A-") }
                        Text("${preferences.lyricsFontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { onFontSizeChange(preferences.lyricsFontSizeSp + 2f) }) { Text("A+") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onOffsetChange(preferences.lyricsOffsetMs - 250L) }) { Text("-0.25s") }
                        Text("${preferences.lyricsOffsetMs}ms", style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { onOffsetChange(preferences.lyricsOffsetMs + 250L) }) { Text("+0.25s") }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayChip(
                        label = if (isTranslating) "Menerjemahkan..." else "Terjemahan ID",
                        selected = showTranslation,
                        leadingIcon = Icons.Rounded.Translate,
                        onClick = onToggleTranslation,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lyrics_translate_chip")
                    )
                    ClayChip(
                        label = "Kord Gitar",
                        selected = showChordsPanel,
                        leadingIcon = Icons.Rounded.MusicNote,
                        onClick = { showChordsPanel = !showChordsPanel },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lyrics_chords_chip")
                    )
                }
            }
        }

        if (showChordsPanel) {
            Spacer(modifier = Modifier.height(10.dp))
            val docText = (lyricsState as? UiLoadState.Success)?.data?.let { d ->
                d.plainLyrics.ifBlank { d.lines.joinToString("\n") { it.text } }
            }.orEmpty()
            val detectedChords = remember(docText) { GuitarChordHelper.extractChordsFromLyrics(docText) }
            val hasEmbeddedChords = detectedChords.isNotEmpty()
            val baseChords = if (hasEmbeddedChords) detectedChords else GuitarChordHelper.referenceProgression(track.genre)
            val netSemitones = transposeSteps - capoFret
            val transposedChords = baseChords.map { GuitarChordHelper.transposeChord(it, netSemitones) }

            ClayCard(cornerRadius = 18.dp, contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Transpose:", style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = { transposeSteps = (transposeSteps - 1).coerceAtLeast(-6) }) { Text("-1") }
                            Text("${if (transposeSteps > 0) "+" else ""}$transposeSteps", style = MaterialTheme.typography.labelMedium, color = clay.primary)
                            TextButton(onClick = { transposeSteps = (transposeSteps + 1).coerceAtMost(6) }) { Text("+1") }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Capo:", style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = { capoFret = (capoFret - 1).coerceAtLeast(0) }) { Text("-") }
                            Text("$capoFret", style = MaterialTheme.typography.labelMedium, color = clay.primary)
                            TextButton(onClick = { capoFret = (capoFret + 1).coerceAtMost(7) }) { Text("+") }
                        }
                    }

                    if (!hasEmbeddedChords) {
                        Text(
                            text = "Catatan: Server lirik belum menyediakan lembar kord khusus untuk lagu ini. Menampilkan progresi latihan (${track.genre ?: "Pop"}) dengan diagram jari:",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(transposedChords) { chordName ->
                            val shape = GuitarChordHelper.lookupShape(chordName)
                            GuitarChordDiagramCard(shape = shape)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (lyricsState) {
            is UiLoadState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = clay.primary)
                }
            }

            is UiLoadState.Error -> {
                HyrifyEmptyState(
                    title = "Lirik Belum Tersedia",
                    subtitle = lyricsState.message,
                    icon = Icons.Rounded.Lyrics,
                    actionLabel = "Buat Poster Lagu",
                    onAction = { onCreateLyricPoster(null) }
                )
            }

            is UiLoadState.Success -> {
                val doc = lyricsState.data
                if (doc.isSynced && doc.lines.isNotEmpty()) {
                    val activeIdx = LrcParser.activeLineIndex(
                        lines = doc.lines,
                        positionMs = positionMs,
                        offsetMs = preferences.lyricsOffsetMs
                    )
                    LaunchedEffect(activeIdx) {
                        if (activeIdx >= 0) {
                            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 24.dp)
                    ) {
                        itemsIndexed(doc.lines) { idx, line ->
                            val isActive = idx == activeIdx
                            val translated = if (showTranslation) translatedLines.getOrNull(idx) else null
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSeekToLine(line.startTimeMs) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = line.text,
                                    fontSize = preferences.lyricsFontSizeSp.sp,
                                    lineHeight = (preferences.lyricsFontSizeSp + 8f).sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isActive) clay.primary else clay.textSecondary.copy(alpha = 0.72f),
                                    textAlign = TextAlign.Start
                                )
                                if (!translated.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = translated,
                                        fontSize = (preferences.lyricsFontSizeSp - 4f).coerceAtLeast(12f).sp,
                                        color = clay.textPrimary.copy(alpha = 0.76f)
                                    )
                                }
                            }
                        }
                    }
                    val quote = doc.lines.getOrNull(activeIdx.coerceAtLeast(0))?.text
                    ClayButton(
                        text = "Jadikan Poster Kutipan Lirik",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { onCreateLyricPoster(quote) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val plainList = remember(doc.plainLyrics) {
                        doc.plainLyrics.lines().filter { it.isNotBlank() }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (plainList.isEmpty()) {
                            item {
                                Text(
                                    text = "Lirik tidak tersedia.",
                                    fontSize = preferences.lyricsFontSizeSp.sp,
                                    color = clay.textPrimary
                                )
                            }
                        } else {
                            itemsIndexed(plainList) { idx, line ->
                                Column {
                                    Text(
                                        text = line,
                                        fontSize = preferences.lyricsFontSizeSp.sp,
                                        lineHeight = (preferences.lyricsFontSizeSp + 8f).sp,
                                        color = clay.textPrimary
                                    )
                                    val translated = if (showTranslation) translatedLines.getOrNull(idx) else null
                                    if (!translated.isNullOrBlank()) {
                                        Text(
                                            text = translated,
                                            fontSize = (preferences.lyricsFontSizeSp - 4f).coerceAtLeast(12f).sp,
                                            color = clay.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ClayButton(
                        text = "Buat Poster dari Lagu Ini",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { onCreateLyricPoster(plainList.firstOrNull()) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun GuitarChordDiagramCard(shape: GuitarChordShape) {
    val clay = LocalHyrifyClayPalette.current
    ClayCard(
        cornerRadius = 14.dp,
        containerColor = clay.surfaceSecondary,
        contentPadding = PaddingValues(10.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = shape.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = clay.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Canvas(modifier = Modifier.size(width = 70.dp, height = 74.dp)) {
                val strings = 6
                val frets = 4
                val topPad = 14.dp.toPx()
                val sidePad = 6.dp.toPx()
                val gridW = size.width - sidePad * 2
                val gridH = size.height - topPad - 6.dp.toPx()
                val colStep = gridW / (strings - 1)
                val rowStep = gridH / frets

                // Nut bar
                drawLine(
                    color = clay.textPrimary,
                    start = Offset(sidePad, topPad),
                    end = Offset(size.width - sidePad, topPad),
                    strokeWidth = 2.5.dp.toPx()
                )
                // Horizontal fret lines
                for (r in 1..frets) {
                    val y = topPad + r * rowStep
                    drawLine(
                        color = clay.textSecondary.copy(alpha = 0.45f),
                        start = Offset(sidePad, y),
                        end = Offset(size.width - sidePad, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                // Vertical strings & finger dots
                for (s in 0 until strings) {
                    val x = sidePad + s * colStep
                    drawLine(
                        color = clay.textSecondary.copy(alpha = 0.65f),
                        start = Offset(x, topPad),
                        end = Offset(x, topPad + gridH),
                        strokeWidth = 1.dp.toPx()
                    )
                    val fret = shape.frets.getOrElse(s) { -1 }
                    when {
                        fret == 0 -> {
                            drawCircle(
                                color = clay.primary,
                                radius = 3.dp.toPx(),
                                center = Offset(x, topPad - 7.dp.toPx())
                            )
                        }
                        fret in 1..frets -> {
                            val cy = topPad + (fret - 0.5f) * rowStep
                            drawCircle(
                                color = clay.primary,
                                radius = 4.2.dp.toPx(),
                                center = Offset(x, cy)
                            )
                        }
                    }
                }
            }
        }
    }
}
