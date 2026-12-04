package com.dilzx.photowidget.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dilzx.photowidget.data.PhotoEntry
import com.dilzx.photowidget.data.ScaleMode
import com.dilzx.photowidget.data.TapAction
import com.dilzx.photowidget.data.WebpImageProcessor
import com.dilzx.photowidget.data.WidgetConfig
import com.dilzx.photowidget.data.WidgetRepository
import com.dilzx.photowidget.data.WidgetSizeCatalog
import com.dilzx.photowidget.ui.theme.PhotoWidgetTheme
import com.dilzx.photowidget.widget.SlideshowWorker
import com.dilzx.photowidget.widget.WidgetUpdater
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setResult(Activity.RESULT_CANCELED)
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val repo = WidgetRepository(this)
        val detectedPreset = WidgetUpdater.detectSizePreset(this, appWidgetId)
        val initialConfig = repo.getWidgetConfig(appWidgetId) ?: WidgetConfig(
            appWidgetId = appWidgetId,
            sizePreset = detectedPreset
        )

        setContent {
            PhotoWidgetTheme {
                WidgetConfigScreen(
                    initialConfig = initialConfig,
                    onCancel = { finish() },
                    onSave = { updatedConfig ->
                        repo.saveWidgetConfig(updatedConfig)
                        WidgetUpdater.updateWidget(this, appWidgetId)
                        SlideshowWorker.schedule(
                            context = this,
                            appWidgetId = appWidgetId,
                            intervalMinutes = updatedConfig.slideshowIntervalMinutes,
                            photoCount = updatedConfig.photos.size
                        )
                        val result = Intent().putExtra(
                            AppWidgetManager.EXTRA_APPWIDGET_ID,
                            appWidgetId
                        )
                        setResult(Activity.RESULT_OK, result)
                        finish()
                    }
                )
            }
        }
    }
}

private val SLIDESHOW_OPTIONS = listOf(
    0L to "Manual",
    15L to "15m",
    30L to "30m",
    60L to "1j",
    180L to "3j",
    360L to "6j",
    1440L to "24j"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetConfigScreen(
    initialConfig: WidgetConfig,
    onCancel: () -> Unit,
    onSave: (WidgetConfig) -> Unit
) {
    val context = LocalContext.current
    val repo = remember { WidgetRepository(context) }
    val scope = rememberCoroutineScope()
    val spec = WidgetSizeCatalog.byCode(initialConfig.sizePreset)

    var photos by remember { mutableStateOf(initialConfig.photos) }
    var selectedIndex by remember {
        mutableIntStateOf(initialConfig.currentIndex.coerceIn(0, (initialConfig.photos.size - 1).coerceAtLeast(0)))
    }
    var cornerRadius by remember { mutableFloatStateOf(initialConfig.cornerRadiusDp.toFloat()) }
    var scaleMode by remember { mutableStateOf(initialConfig.scaleMode) }
    var tapAction by remember { mutableStateOf(initialConfig.tapAction) }
    var intervalMinutes by remember { mutableLongStateOf(initialConfig.slideshowIntervalMinutes) }

    var isProcessing by remember { mutableStateOf(false) }
    var processedCount by remember { mutableIntStateOf(0) }
    var totalToProcess by remember { mutableIntStateOf(0) }

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        scope.launch {
            isProcessing = true
            processedCount = 0
            totalToProcess = uris.size
            val qualityMode = repo.getQualityMode()
            val imported = mutableListOf<PhotoEntry>()
            for (uri in uris) {
                val entry = WebpImageProcessor.importAsFullResWebp(
                    context = context,
                    sourceUri = uri,
                    appWidgetId = initialConfig.appWidgetId,
                    qualityMode = qualityMode
                )
                if (entry != null) {
                    imported.add(entry)
                }
                processedCount++
            }
            if (imported.isNotEmpty()) {
                photos = photos + imported
                if (selectedIndex >= photos.size) selectedIndex = 0
            }
            isProcessing = false
        }
    }

    val singlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) importUris(listOf(uri))
    }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
        if (uris.isNotEmpty()) importUris(uris)
    }

    val previewPhoto = photos.getOrNull(selectedIndex) ?: photos.firstOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Atur Widget ${spec.label}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Otomatis kompres ke WebP resolusi asli",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Button(
                    onClick = {
                        onSave(
                            initialConfig.copy(
                                photos = photos,
                                currentIndex = selectedIndex.coerceIn(0, (photos.size - 1).coerceAtLeast(0)),
                                cornerRadiusDp = cornerRadius.roundToInt(),
                                scaleMode = scaleMode,
                                tapAction = tapAction,
                                slideshowIntervalMinutes = intervalMinutes
                            )
                        )
                    },
                    enabled = photos.isNotEmpty() && !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (photos.isEmpty()) "Pilih Foto Terlebih Dahulu" else "Simpan & Terapkan Widget",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Live Preview
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val ratio = spec.cols.toFloat() / spec.rows.toFloat()
                        val boxMod = if (ratio >= 1f) {
                            Modifier
                                .width(200.dp)
                                .aspectRatio(ratio)
                        } else {
                            Modifier
                                .height(200.dp)
                                .aspectRatio(ratio)
                        }

                        Box(
                            modifier = boxMod
                                .clip(RoundedCornerShape(cornerRadius.dp))
                                .background(Color(0xFF0F172A)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (previewPhoto != null && File(previewPhoto.webpPath).exists()) {
                                AsyncImage(
                                    model = File(previewPhoto.webpPath),
                                    contentDescription = null,
                                    contentScale = if (scaleMode == ScaleMode.CENTER_CROP) {
                                        ContentScale.Crop
                                    } else {
                                        ContentScale.Fit
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Preview ${spec.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFCBD5E1)
                                    )
                                }
                            }
                        }

                        if (previewPhoto != null) {
                            Spacer(Modifier.height(10.dp))
                            val pct = formatSavingsPercent(previewPhoto.originalBytes, previewPhoto.webpBytes)
                            val stats = buildString {
                                append("${previewPhoto.width}×${previewPhoto.height} px • ")
                                append("${formatBytes(previewPhoto.webpBytes)} WebP")
                                if (pct > 0) append(" (hemat $pct%)")
                            }
                            Text(
                                text = stats,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Tombol Pilih 1 Foto atau Banyak Foto
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                singlePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Photo,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Pilih 1 Foto")
                        }

                        Button(
                            onClick = {
                                multiPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Pilih Banyak")
                        }
                    }

                    if (isProcessing) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = {
                                    if (totalToProcess > 0) processedCount.toFloat() / totalToProcess.toFloat() else 0f
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Text(
                                text = "Mengonversi ke WebP resolusi asli ($processedCount/$totalToProcess)...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 3. Daftar Foto Terpilih
            if (photos.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Foto Terpilih (${photos.size})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(photos, key = { _, item -> item.id }) { index, item ->
                                val isSelected = index == selectedIndex
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { selectedIndex = index }
                                ) {
                                    AsyncImage(
                                        model = File(item.webpPath),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .clickable {
                                                repo.deletePhotoFile(item.webpPath)
                                                photos = photos.filterNot { it.id == item.id }
                                                if (selectedIndex >= photos.size) {
                                                    selectedIndex = (photos.size - 1).coerceAtLeast(0)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Hapus",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Tampilan (Corner Radius & Scale Mode)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Sudut Melengkung",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${cornerRadius.roundToInt()} dp",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = cornerRadius,
                            onValueChange = { cornerRadius = it },
                            valueRange = 0f..32f,
                            steps = 15
                        )

                        Text(
                            text = "Mode Skala Foto",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScaleMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = scaleMode == mode,
                                    onClick = { scaleMode = mode },
                                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Pengaturan Slideshow (jika multi foto)
            if (photos.size > 1) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Interval Ganti Foto Otomatis",
                                style = MaterialTheme.typography.titleSmall
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(SLIDESHOW_OPTIONS) { _, (mins, label) ->
                                    FilterChip(
                                        selected = intervalMinutes == mins,
                                        onClick = { intervalMinutes = mins },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            Text(
                                text = "Aksi Saat Widget Diketuk",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TapAction.entries.forEach { action ->
                                    FilterChip(
                                        selected = tapAction == action,
                                        onClick = { tapAction = action },
                                        label = { Text(action.label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
