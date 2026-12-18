package com.dilzx.hyrify.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dilzx.hyrify.data.model.RecapData
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.HyrifyPrimaryDark
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.claySurface

@Composable
fun ProfileScreen(
    userName: String?,
    userEmail: String?,
    isSignedIn: Boolean,
    recap: RecapData,
    onOpenAuth: () -> Unit,
    onLogout: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val p = LocalClayPalette.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(HyrifyPrimary, HyrifyPrimaryDark))),
                    contentAlignment = Alignment.Center
                ) {
                    Text((userName?.take(2) ?: "HY").uppercase(), style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(userName ?: "Mode Tamu", style = MaterialTheme.typography.headlineSmall, color = p.text)
                    Text(userEmail ?: "Masuk opsional untuk sinkronisasi", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan", tint = p.text)
                }
            }
        }

        // Auth Action
        item {
            if (isSignedIn) {
                OutlinedButton(
                    onClick = onLogout,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Logout, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Keluar dari Akun", color = p.text)
                }
            } else {
                Button(
                    onClick = onOpenAuth,
                    colors = ButtonDefaults.buttonColors(containerColor = HyrifyPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Masuk atau Daftar Akun")
                }
            }
        }

        // Recap & Streak metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(label = "Menit Dengar", value = "${recap.totalListeningMinutes}", modifier = Modifier.weight(1f))
                StatCard(label = "Total Putar", value = "${recap.totalPlays}", modifier = Modifier.weight(1f))
                StatCard(label = "Streak Hari", value = "${recap.streakDays}", highlight = true, modifier = Modifier.weight(1f))
            }
        }

        item {
            Text("Lagu Teratas", style = MaterialTheme.typography.titleMedium, color = p.text)
        }

        if (recap.topTracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .claySurface(cornerRadius = 18.dp)
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Putar beberapa lagu untuk melihat rekap statistikmu.", color = p.textSecondary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(recap.topTracks) { t ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .claySurface(cornerRadius = 14.dp, elevation = 3.dp)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(t.title, style = MaterialTheme.typography.titleSmall, color = p.text)
                        Text(t.artist, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    }
                    Text("${t.plays}x", style = MaterialTheme.typography.labelMedium, color = HyrifyPrimary)
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = LocalClayPalette.current
    Column(
        modifier = modifier
            .claySurface(cornerRadius = 18.dp, elevation = 6.dp)
            .padding(vertical = 16.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (highlight) {
            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = HyrifyPrimary, modifier = Modifier.size(18.dp))
        }
        Text(value, style = MaterialTheme.typography.headlineSmall, color = if (highlight) HyrifyPrimary else p.text)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.textSecondary)
    }
}
