package com.dilzx.hyrify.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.dilzx.hyrify.data.model.Track
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.HyrifyPrimaryDark
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.clayPill
import com.dilzx.hyrify.ui.theme.claySurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private suspend fun renderPosterBitmap(
    context: Context,
    track: Track?,
    preset: String
): Bitmap = withContext(Dispatchers.IO) {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val (topColor, bottomColor, textColor) = when (preset) {
        "Midnight Wave" -> Triple(0xFF101B1C.toInt(), 0xFF192829.toInt(), 0xFFF1FAF9.toInt())
        "Clean Polaroid" -> Triple(0xFFF5FAFA.toInt(), 0xFFEAF4F3.toInt(), 0xFF173536.toInt())
        else -> Triple(0xFF20B8B0.toInt(), 0xFF138F8A.toInt(), 0xFFFFFFFF.toInt())
    }

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, height.toFloat(), topColor, bottomColor, Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        alpha = 200
        textSize = 34f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("HYRIFY NOW PLAYING", 84f, 118f, labelPaint)

    // Cover artwork box
    val coverRect = RectF(84f, 180f, width - 84f, 180f + (width - 168f))
    val clipPath = android.graphics.Path().apply { addRoundRect(coverRect, 48f, 48f, android.graphics.Path.Direction.CW) }
    canvas.save()
    canvas.clipPath(clipPath)

    val artworkUrl = track?.thumbnail.orEmpty()
    val coverBitmap: Bitmap? = if (artworkUrl.isNotBlank()) {
        runCatching {
            val loader = ImageLoader(context)
            val req = ImageRequest.Builder(context)
                .data(artworkUrl)
                .allowHardware(false)
                .build()
            (loader.execute(req) as? SuccessResult)?.drawable?.toBitmap()
        }.getOrNull()
    } else null

    if (coverBitmap != null) {
        canvas.drawBitmap(coverBitmap, null, coverRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    } else {
        val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            alpha = 40
        }
        canvas.drawRect(coverRect, placeholderPaint)
    }
    canvas.restore()

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 56f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        alpha = 215
        textSize = 38f
        typeface = Typeface.DEFAULT
    }
    val titleText = (track?.title ?: "Judul Lagu").take(28)
    val artistText = (track?.artist ?: "Artis").take(36)
    canvas.drawText(titleText, 84f, height - 150f, titlePaint)
    canvas.drawText(artistText, 84f, height - 92f, artistPaint)

    bitmap
}

private fun savePosterToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
    return runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Hyrify")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        true
    }.getOrDefault(false)
}

private fun sharePosterPng(context: Context, bitmap: Bitmap, fileName: String) {
    val dir = File(context.cacheDir, "posters").apply { mkdirs() }
    val file = File(dir, fileName)
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan Poster Hyrify"))
}

@Composable
fun PosterStudioScreen(
    track: Track?,
    onBack: () -> Unit
) {
    val p = LocalClayPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val presets = listOf("Clay Turquoise", "Midnight Wave", "Clean Polaroid")
    var selectedPreset by remember { mutableStateOf(presets.first()) }
    var isExporting by remember { mutableStateOf(false) }

    val cardBrush = when (selectedPreset) {
        "Midnight Wave" -> Brush.verticalGradient(listOf(Color(0xFF101B1C), Color(0xFF192829)))
        "Clean Polaroid" -> Brush.verticalGradient(listOf(Color(0xFFF5FAFA), Color(0xFFEAF4F3)))
        else -> Brush.verticalGradient(listOf(HyrifyPrimary, HyrifyPrimaryDark))
    }
    val cardTextColor = if (selectedPreset == "Clean Polaroid") Color(0xFF173536) else Color.White

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = p.text)
            }
            Text("Poster Studio", style = MaterialTheme.typography.headlineSmall, color = p.text)
        }

        // Preview Card
        Box(
            modifier = Modifier
                .fillMaxWidth(0.80f)
                .aspectRatio(4f / 5f)
                .claySurface(cornerRadius = 26.dp, elevation = 14.dp)
                .background(cardBrush)
                .padding(22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("HYRIFY NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = cardTextColor.copy(alpha = 0.78f))
                if (!track?.thumbnail.isNullOrBlank()) {
                    AsyncImage(
                        model = track?.thumbnail,
                        contentDescription = track?.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Putar lagu untuk membuat poster", color = cardTextColor, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Column {
                    Text(
                        text = track?.title ?: "Judul Lagu",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cardTextColor
                    )
                    Text(
                        text = track?.artist ?: "Artis",
                        style = MaterialTheme.typography.bodySmall,
                        color = cardTextColor.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { preset ->
                Box(
                    modifier = Modifier
                        .clayPill(isSelected = preset == selectedPreset)
                        .clickable { selectedPreset = preset }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (preset == selectedPreset) Color.White else p.text
                    )
                }
            }
        }

        Spacer(Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    scope.launch {
                        isExporting = true
                        val bmp = renderPosterBitmap(context, track, selectedPreset)
                        val ok = savePosterToGallery(context, bmp, "hyrify_poster_${System.currentTimeMillis()}.png")
                        Toast.makeText(
                            context,
                            if (ok) "Poster disimpan ke Galeri (Pictures/Hyrify)" else "Gagal menyimpan poster",
                            Toast.LENGTH_SHORT
                        ).show()
                        isExporting = false
                    }
                },
                enabled = !isExporting,
                colors = ButtonDefaults.buttonColors(containerColor = HyrifyPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Simpan PNG")
                }
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        isExporting = true
                        val bmp = renderPosterBitmap(context, track, selectedPreset)
                        sharePosterPng(context, bmp, "hyrify_poster_${System.currentTimeMillis()}.png")
                        isExporting = false
                    }
                },
                enabled = !isExporting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = p.text, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Bagikan", color = p.text)
            }
        }
    }
}
