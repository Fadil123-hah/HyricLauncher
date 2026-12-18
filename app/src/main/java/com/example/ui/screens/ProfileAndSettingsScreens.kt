package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.config.Config
import com.example.creative.PosterRenderer
import com.example.domain.model.AccountState
import com.example.domain.model.AnalyticsPeriod
import com.example.domain.model.AnalyticsSummary
import com.example.domain.model.AppPreferences
import com.example.domain.model.AudioEffectsState
import com.example.domain.model.ThemeMode
import com.example.domain.model.UiSurfaceStyle
import com.example.ui.theme.ClayButton
import com.example.ui.theme.ClayCard
import com.example.ui.theme.ClayChip
import com.example.ui.theme.ClayIconButton
import com.example.ui.theme.HyrifyEmptyState
import com.example.ui.theme.HyrifyError
import com.example.ui.theme.HyrifySuccess
import com.example.ui.theme.HyrifyWarning
import com.example.ui.theme.LocalHyrifyClayPalette
import com.example.ui.theme.hyrifyAtmosphericBackdrop
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    accountState: AccountState,
    summary: AnalyticsSummary,
    selectedPeriod: AnalyticsPeriod,
    likedCount: Int,
    playlistCount: Int,
    followedArtistsCount: Int,
    surfaceStyle: UiSurfaceStyle,
    onSelectSurfaceStyle: (UiSurfaceStyle) -> Unit,
    onSelectPeriod: (AnalyticsPeriod) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAuth: () -> Unit,
    onLogout: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = LocalHyrifyClayPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val displayName = when (accountState) {
        is AccountState.Authenticated -> accountState.user.displayName
        AccountState.Guest -> "Pendengar Tamu"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 156.dp)
            .testTag("profile_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Profil & Statistik", style = MaterialTheme.typography.headlineMedium, color = clay.textPrimary)
            ClayIconButton(
                onClick = onOpenSettings,
                icon = Icons.Rounded.Settings,
                contentDescription = "Buka pengaturan",
                modifier = Modifier.testTag("profile_settings_button")
            )
        }

        // Account Hero Card (Claymorphism style, compact & clean)
        ClayCard(cornerRadius = 26.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(clay.primary.copy(alpha = 0.16f))
                            .border(2.dp, clay.primary.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = clay.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = clay.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (accountState) {
                                is AccountState.Authenticated -> accountState.user.email
                                AccountState.Guest -> "Data tersimpan lokal di perangkat"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (accountState is AccountState.Authenticated) HyrifySuccess.copy(alpha = 0.14f)
                                    else clay.surfaceSecondary
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            if (accountState is AccountState.Authenticated) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = HyrifySuccess,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = if (accountState is AccountState.Authenticated) "Tersinkron Awan" else "Mode Tamu",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (accountState is AccountState.Authenticated) HyrifySuccess else clay.textSecondary
                            )
                        }
                    }
                }

                // Integrated 3-column mini stat row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(clay.surfaceSecondary.copy(alpha = 0.55f))
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$likedCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = clay.primary)
                        Text("Disukai", style = MaterialTheme.typography.labelSmall, color = clay.textSecondary)
                    }
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(clay.border.copy(alpha = 0.4f)))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$playlistCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = clay.primary)
                        Text("Playlist", style = MaterialTheme.typography.labelSmall, color = clay.textSecondary)
                    }
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(clay.border.copy(alpha = 0.4f)))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$followedArtistsCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = clay.primary)
                        Text("Diikuti", style = MaterialTheme.typography.labelSmall, color = clay.textSecondary)
                    }
                }

                if (accountState is AccountState.Guest) {
                    ClayButton(
                        text = "Masuk / Daftar untuk Sinkronisasi",
                        onClick = onOpenAuth,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Streak & 100-Day Milestone Visual
        ClayCard(
            cornerRadius = 24.dp,
            isAccent = false
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(HyrifyWarning.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Streak mendengarkan",
                        tint = HyrifyWarning,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${summary.streak.currentDays} Hari Streak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = clay.textPrimary
                        )
                        if (summary.streak.milestone100Reached) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Milestone 100 Hari",
                                tint = clay.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = if (summary.streak.milestone100Reached) {
                            "Selamat! Anda mencapai tonggak 100 hari mendengarkan!"
                        } else {
                            "Terpanjang: ${summary.streak.longestDays} hari • Target 100 hari (${summary.streak.currentDays}/100)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val streakFrac = (summary.streak.currentDays / 100f).coerceIn(0.03f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(clay.surfaceSecondary)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(streakFrac)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(HyrifyWarning)
                        )
                    }
                }
            }
        }

        // Period Selector
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AnalyticsPeriod.entries) { period ->
                ClayChip(
                    label = period.label,
                    selected = selectedPeriod == period,
                    onClick = { onSelectPeriod(period) },
                    modifier = Modifier.testTag("analytics_period_${period.name.lowercase()}")
                )
            }
        }

        // Summary Metrics
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ClayCard(modifier = Modifier.weight(1f), cornerRadius = 20.dp) {
                Column {
                    Text("${summary.totalMinutes} mnt", style = MaterialTheme.typography.headlineSmall, color = clay.primary)
                    Text("Waktu Dengar", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                }
            }
            ClayCard(modifier = Modifier.weight(1f), cornerRadius = 20.dp) {
                Column {
                    Text("${summary.totalPlays}x", style = MaterialTheme.typography.headlineSmall, color = clay.primary)
                    Text("Pemutaran", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                }
            }
            ClayCard(modifier = Modifier.weight(1f), cornerRadius = 20.dp) {
                Column {
                    Text("${summary.uniqueTracks}", style = MaterialTheme.typography.headlineSmall, color = clay.primary)
                    Text("Lagu Unik", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                }
            }
        }

        if (summary.totalPlays == 0) {
            HyrifyEmptyState(
                title = "Belum Ada Aktivitas Mendengarkan",
                subtitle = "Putar lagu di Hyrify untuk melihat grafik waktu dengar, artis teratas, genre favorit, dan streak harian Anda."
            )
        } else {
            ClayCard(cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Aktivitas 7 Hari Terakhir", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    val maxMin = summary.dailyMinutes.maxOfOrNull { it.minutes }?.coerceAtLeast(1) ?: 1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        summary.dailyMinutes.forEach { day ->
                            val frac = (day.minutes.toFloat() / maxMin.toFloat()).coerceIn(0.08f, 1f)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${day.minutes}m", style = MaterialTheme.typography.labelSmall, color = clay.textSecondary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height((76 * frac).dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (day.minutes > 0) clay.primary else clay.surfaceSecondary)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(day.dayLabel, style = MaterialTheme.typography.labelSmall, color = clay.textPrimary)
                            }
                        }
                    }
                }
            }

            if (summary.topArtists.isNotEmpty()) {
                ClayCard(cornerRadius = 22.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Artis Teratas", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        summary.topArtists.forEachIndexed { idx, stat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${idx + 1}. ${stat.name}", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                                Text("${stat.count}x (${stat.minutes}m)", style = MaterialTheme.typography.bodySmall, color = clay.primary)
                            }
                        }
                    }
                }
            }

            if (summary.topGenres.isNotEmpty()) {
                ClayCard(cornerRadius = 22.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Genre Teratas", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                        summary.topGenres.forEachIndexed { idx, stat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${idx + 1}. ${stat.name}", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                                Text("${stat.minutes} menit", style = MaterialTheme.typography.bodySmall, color = clay.primary)
                            }
                        }
                    }
                }
            }
        }

        ClayButton(
            text = "Simpan Kartu Recap ke Galeri",
            icon = Icons.Rounded.Share,
            onClick = {
                scope.launch {
                    val res = PosterRenderer.exportRecapCard(context, summary, displayName)
                    onToast(res.getOrElse { "Gagal membuat Recap: ${it.localizedMessage}" })
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("export_recap_button")
        )

        if (accountState is AccountState.Authenticated) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TextButton(
                    onClick = onLogout,
                    modifier = Modifier.testTag("profile_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = HyrifyError,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Keluar dari Akun",
                        style = MaterialTheme.typography.labelLarge,
                        color = HyrifyError,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    audioEffects: AudioEffectsState,
    storageUsageBytes: Long,
    onBack: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectSurfaceStyle: (UiSurfaceStyle) -> Unit,
    onToggleAutoMinimize: (Boolean) -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onChangePreloadSec: (Int) -> Unit,
    onToggleReduceMotion: (Boolean) -> Unit,
    onToggleHistoryPaused: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onClearCache: () -> Unit
) {
    BackHandler(onBack = onBack)
    val clay = LocalHyrifyClayPalette.current
    val context = LocalContext.current

    val audioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val hasAudioPerm = ContextCompat.checkSelfPermission(context, audioPerm) == PackageManager.PERMISSION_GRANTED
    val hasNotifPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 156.dp)
            .testTag("settings_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ClayIconButton(
                onClick = onBack,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali"
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text("Pengaturan", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
        }

        // 1. Gaya Permukaan (Claymorphism 3D vs Liquid Glass iOS)
        ClayCard(cornerRadius = 24.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Gaya Visual", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                Text(
                    "Pilih mode Claymorphism 3D timbul sebagai gaya utama atau Liquid Glass ala iPhone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UiSurfaceStyle.entries.forEach { style ->
                        ClayChip(
                            label = style.label,
                            selected = preferences.surfaceStyle == style,
                            onClick = { onSelectSurfaceStyle(style) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("surface_style_${style.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 2. Mode Tema (Putih Terang vs Hitam Gelap)
        ClayCard(cornerRadius = 24.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tema Warna", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ThemeMode.entries) { mode ->
                        ClayChip(
                            label = mode.label,
                            selected = preferences.themeMode == mode,
                            onClick = { onSelectTheme(mode) },
                            modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kurangi animasi (Reduce Motion)", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                    Switch(checked = preferences.reduceMotionOverride, onCheckedChange = onToggleReduceMotion)
                }
            }
        }

        // 3. Pemutaran & Audio
        ClayCard(cornerRadius = 24.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pemutaran & Audio", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Floating Bubble Otomatis (5 dtk)", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                        Text("Perkecil mini player menjadi bubble mengambang", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                    }
                    Switch(
                        checked = preferences.autoMinimizeBubble,
                        onCheckedChange = onToggleAutoMinimize,
                        modifier = Modifier.testTag("settings_auto_minimize_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Autoplay Kontekstual", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                        Text("Putar lagu serupa saat antrean selesai", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                    }
                    Switch(checked = preferences.autoplayEnabled, onCheckedChange = onToggleAutoplay)
                }
                Text(
                    text = "Preload Lagu Berikutnya: ${preferences.preloadThresholdSec} detik tersisa",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textPrimary
                )
                Slider(
                    value = preferences.preloadThresholdSec.toFloat(),
                    valueRange = 40f..60f,
                    onValueChange = { onChangePreloadSec(it.toInt()) }
                )
                Text(
                    text = "Status Audio FX: EQ ${if (audioEffects.eqSupported) "Didukung" else "Tidak tersedia"} • ${audioEffects.dolbyAtmosStatusMessage}",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }
        }

        // 4. Penyimpanan & Privasi
        ClayCard(cornerRadius = 24.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Penyimpanan & Privasi", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                val mbUsed = String.format("%.2f MB", storageUsageBytes / (1024f * 1024f))
                Text("Penggunaan cache & unduhan offline: $mbUsed", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Jeda pencatatan riwayat", style = MaterialTheme.typography.bodyMedium, color = clay.textPrimary)
                    Switch(checked = preferences.historyPaused, onCheckedChange = onToggleHistoryPaused)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClayButton(
                        text = "Hapus Riwayat",
                        icon = Icons.Rounded.DeleteSweep,
                        isSecondary = true,
                        onClick = onClearHistory,
                        modifier = Modifier.weight(1f)
                    )
                    ClayButton(
                        text = "Hapus Cache",
                        isSecondary = true,
                        onClick = onClearCache,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Izin Perangkat
        ClayCard(cornerRadius = 24.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Izin Perangkat", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                Text(
                    text = "Akses Musik Lokal: ${if (hasAudioPerm) "Diizinkan" else "Belum diminta/ditolak"}\nNotifikasi Kontrol Media: ${if (hasNotifPerm) "Aktif" else "Belum aktif"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasAudioPerm) HyrifySuccess else clay.textSecondary
                )
                TextButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    }
                ) {
                    Text("Buka Pengaturan Izin Aplikasi")
                }
            }
        }

        // 6. Tentang Hyrify (Tanpa mengekspos endpoint/API internal)
        ClayCard(cornerRadius = 24.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Tentang Hyrify", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                Text("Hyrify — Stream Music v1.0", style = MaterialTheme.typography.bodySmall, color = clay.textPrimary)
                Text(Config.deviceSummary(), style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                Text(
                    "Seluruh pemutaran audio, metadata, lirik tersinkron, poster musik, dan ekspor beat berjalan aman melalui layanan Hyrify.",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }
        }
    }
}
