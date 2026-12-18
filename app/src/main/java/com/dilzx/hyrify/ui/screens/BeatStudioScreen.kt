package com.dilzx.hyrify.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.dilzx.hyrify.media.PlaybackUiState
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.claySurface
import com.dilzx.hyrify.util.AlightMotionXmlExporter

@Composable
fun BeatStudioScreen(
    playback: PlaybackUiState,
    onBack: () -> Unit
) {
    val p = LocalClayPalette.current
    val context = LocalContext.current
    val markers = remember { mutableStateListOf<Long>() }
    var lastExportedXml by remember { mutableStateOf("") }

    val projectTitle = playback.currentTrack?.title ?: "Hyrify Beat Project"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = p.text)
            }
            Column {
                Text("Beat Studio", style = MaterialTheme.typography.headlineSmall, color = p.text)
                Text("Format XML Alight Motion 5.0", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .claySurface(cornerRadius = 20.dp)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(projectTitle, style = MaterialTheme.typography.titleMedium, color = p.text)
            Text(
                text = "Posisi saat ini: ${playback.positionMs} ms • Total beat: ${markers.size}",
                style = MaterialTheme.typography.bodySmall,
                color = p.textSecondary
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val ms = if (playback.positionMs > 0L) playback.positionMs else (markers.lastOrNull() ?: 0L) + 500L
                        if (!markers.contains(ms)) {
                            markers.add(ms)
                            markers.sort()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HyrifyPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Tambah Beat")
                }
                OutlinedButton(
                    onClick = { markers.clear(); lastExportedXml = "" },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = p.textSecondary)
                    Spacer(Modifier.width(6.dp))
                    Text("Reset", color = p.text)
                }
            }
        }

        if (markers.isNotEmpty()) {
            Text("Daftar Bookmark (ms)", style = MaterialTheme.typography.titleSmall, color = p.text)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(markers) { ms ->
                    Box(
                        modifier = Modifier
                            .claySurface(cornerRadius = 12.dp, elevation = 3.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("${ms}ms", style = MaterialTheme.typography.labelMedium, color = HyrifyPrimary)
                    }
                }
            }
        }

        Button(
            onClick = {
                val xml = AlightMotionXmlExporter.exportBookmarksXml(
                    title = projectTitle,
                    totalDurationMs = maxOf(playback.durationMs, markers.lastOrNull() ?: 1000L),
                    beatTimestampsMs = markers.toList()
                )
                lastExportedXml = xml
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/xml"
                    putExtra(Intent.EXTRA_SUBJECT, "$projectTitle.xml")
                    putExtra(Intent.EXTRA_TEXT, xml)
                }
                context.startActivity(Intent.createChooser(share, "Bagikan XML Beat Studio"))
            },
            enabled = markers.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = HyrifyPrimary, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Export & Bagikan XML Alight Motion")
        }

        if (lastExportedXml.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .claySurface(cornerRadius = 16.dp, useSecondary = true)
                    .padding(12.dp)
            ) {
                Text(
                    text = lastExportedXml,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = p.text
                )
            }
        }
    }
}
