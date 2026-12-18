package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.Track
import com.example.ui.theme.ClayButton
import com.example.ui.theme.ClayCard
import com.example.ui.theme.LocalHyrifyClayPalette
import com.example.ui.theme.hyrifyAtmosphericBackdrop

@Composable
fun StudiosHubScreen(
    currentTrack: Track?,
    onOpenPosterStudio: () -> Unit,
    onOpenPosterFromCurrentTrack: (Track) -> Unit,
    onOpenBeatStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = LocalHyrifyClayPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 156.dp)
            .testTag("studios_hub_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Creative Studio", style = MaterialTheme.typography.headlineMedium, color = clay.textPrimary)
        Text(
            "Ubah lagu favorit menjadi poster visual siap bagikan atau marker beat untuk editor video.",
            style = MaterialTheme.typography.bodyMedium,
            color = clay.textSecondary
        )

        ClayCard(
            cornerRadius = 26.dp,
            containerColor = clay.primary.copy(alpha = 0.14f),
            onClick = onOpenPosterStudio,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier.testTag("studio_open_poster_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(clay.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Music Poster & Lyric Canvas", style = MaterialTheme.typography.titleLarge)
                        Text("1:1, 4:5, 9:16, 16:9 • Export PNG/JPG", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClayButton(
                        text = "Buka Editor",
                        onClick = onOpenPosterStudio,
                        modifier = Modifier.weight(1f)
                    )
                    if (currentTrack != null) {
                        ClayButton(
                            text = "Dari Lagu Aktif",
                            isSecondary = true,
                            onClick = { onOpenPosterFromCurrentTrack(currentTrack) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        ClayCard(
            cornerRadius = 26.dp,
            onClick = onOpenBeatStudio,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier.testTag("studio_open_beat_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(clay.primaryDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Beat Studio & Export Marker", style = MaterialTheme.typography.titleLarge)
                        Text("Analisis onset audio PCM • XML Alight Motion, CSV & JSON", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                    }
                }
                ClayButton(
                    text = "Buka Beat Studio",
                    onClick = onOpenBeatStudio,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
