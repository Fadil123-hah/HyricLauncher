package com.dilzx.hyrify.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dilzx.hyrify.Config
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.ThemeMode
import com.dilzx.hyrify.ui.theme.clayPill
import com.dilzx.hyrify.ui.theme.claySurface

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    onBack: () -> Unit
) {
    val p = LocalClayPalette.current
    val context = LocalContext.current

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
            Text("Pengaturan", style = MaterialTheme.typography.headlineSmall, color = p.text)
        }

        // Theme selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .claySurface(cornerRadius = 20.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Tampilan Tema", style = MaterialTheme.typography.titleMedium, color = p.text)
            Text("Berlaku juga untuk video splash Hyric Studio (Gelap / Terang).", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ThemeMode.DARK to "Gelap",
                    ThemeMode.LIGHT to "Terang",
                    ThemeMode.SYSTEM to "Sistem"
                ).forEach { (mode, label) ->
                    val selected = themeMode == mode
                    Box(
                        modifier = Modifier
                            .clayPill(isSelected = selected)
                            .clickable { onSelectTheme(mode) }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else p.text)
                    }
                }
            }
        }

        // Permissions shortcut
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .claySurface(cornerRadius = 20.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Izin & Privasi", style = MaterialTheme.typography.titleMedium, color = p.text)
            Text(
                text = "File musik lokal di perangkat tidak pernah diunggah ke server.",
                style = MaterialTheme.typography.bodySmall,
                color = p.textSecondary
            )
            OutlinedButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                },
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Kelola Izin Aplikasi", color = p.text)
            }
        }

        // About Hyrify (TIDAK menampilkan alamat server/API internal)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .claySurface(cornerRadius = 20.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Tentang Hyrify", style = MaterialTheme.typography.titleMedium, color = p.text)
            Text("Versi ${Config.APP_VERSION}", style = MaterialTheme.typography.bodyMedium, color = p.text)
            Text("Android ${android.os.Build.VERSION.RELEASE} • ${android.os.Build.MODEL}", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
            Spacer(Modifier.height(2.dp))
            Text("Dirancang oleh Hyric Studio.", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
        }
    }
}
