package com.example.creative

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.network.NetworkModule
import com.example.domain.model.AnalyticsSummary
import com.example.domain.model.PosterBackgroundMode
import com.example.domain.model.PosterFontChoice
import com.example.domain.model.PosterLayerType
import com.example.domain.model.PosterProject
import com.example.domain.model.PosterTextAlignment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object PosterRenderer {

    suspend fun exportToGallery(
        context: Context,
        project: PosterProject,
        asPng: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val w = project.aspectRatio.width
            val h = project.aspectRatio.height
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val bgArtwork = loadBitmapFromSource(context, project.artworkUrl)
            val cutoutBitmap = if (project.removeBgActive) {
                loadBitmapFromSource(context, project.cutoutPhotoUri)
            } else null
            val photoBitmap = if (project.backgroundMode == PosterBackgroundMode.PHOTO) {
                loadBitmapFromSource(context, project.photoUri)
            } else null
            val secondaryCovers = project.secondaryTracks.take(5).associate { tr ->
                tr.id to loadBitmapFromSource(context, tr.artworkUrl)
            }
            val typeface = resolveTypeface(context, project.fontChoice)

            try {
                renderPosterFrame(
                    canvas = canvas,
                    w = w.toFloat(),
                    h = h.toFloat(),
                    project = project,
                    artworkBitmap = cutoutBitmap ?: bgArtwork,
                    bgArtworkBitmap = bgArtwork,
                    photoBitmap = photoBitmap,
                    secondaryCovers = secondaryCovers,
                    typeface = typeface,
                    animPhase = 0f
                )

                val ext = if (asPng) "png" else "jpg"
                val mime = if (asPng) "image/png" else "image/jpeg"
                val fileName = "Hyrify_Poster_${System.currentTimeMillis()}.$ext"
                saveBitmapToMediaStore(context, bitmap, fileName, mime, asPng)
                "Poster disimpan ke Galeri ($fileName)"
            } finally {
                bitmap.recycle()
                bgArtwork?.recycle()
                cutoutBitmap?.recycle()
                photoBitmap?.recycle()
                secondaryCovers.values.forEach { it?.recycle() }
            }
        }
    }

    suspend fun exportAnimatedClipToGallery(
        context: Context,
        project: PosterProject
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            // Compute encoder-friendly dimensions (multiples of 16) matching aspect ratio
            val rawRatio = project.aspectRatio.height.toFloat() / project.aspectRatio.width.toFloat()
            val width = 720
            val height = (((width * rawRatio) / 16f).roundToInt() * 16).coerceIn(480, 1280)
            val fps = 24
            val durationSec = 4
            val totalFrames = fps * durationSec
            val frameDurationUs = 1_000_000L / fps

            val bgArtwork = loadBitmapFromSource(context, project.artworkUrl)
            val cutoutBitmap = if (project.removeBgActive) {
                loadBitmapFromSource(context, project.cutoutPhotoUri)
            } else null
            val photoBitmap = if (project.backgroundMode == PosterBackgroundMode.PHOTO) {
                loadBitmapFromSource(context, project.photoUri)
            } else null
            val secondaryCovers = project.secondaryTracks.take(5).associate { tr ->
                tr.id to loadBitmapFromSource(context, tr.artworkUrl)
            }
            val typeface = resolveTypeface(context, project.fontChoice)

            val tempFile = File(context.cacheDir, "poster_clip_${System.currentTimeMillis()}.mp4")
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 3_200_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            var muxer: MediaMuxer? = null
            var muxerStarted = false
            var trackIndex = -1
            var inputSurface: android.view.Surface? = null

            try {
                encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                inputSurface = encoder.createInputSurface()
                encoder.start()
                muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

                val bufferInfo = MediaCodec.BufferInfo()

                fun drainEncoder(endOfStream: Boolean) {
                    if (endOfStream) encoder.signalEndOfInputStream()
                    while (true) {
                        val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                        if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                            if (!endOfStream) break
                        } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            check(!muxerStarted) { "Format changed twice" }
                            trackIndex = muxer!!.addTrack(encoder.outputFormat)
                            muxer!!.start()
                            muxerStarted = true
                        } else if (outIdx >= 0) {
                            val encodedData = encoder.getOutputBuffer(outIdx) ?: break
                            if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                                bufferInfo.size = 0
                            }
                            if (bufferInfo.size > 0 && muxerStarted) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                muxer!!.writeSampleData(trackIndex, encodedData, bufferInfo)
                            }
                            encoder.releaseOutputBuffer(outIdx, false)
                            if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                break
                            }
                        }
                    }
                }

                for (frameIdx in 0 until totalFrames) {
                    drainEncoder(false)
                    val phase = frameIdx.toFloat() / totalFrames.toFloat()
                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        renderPosterFrame(
                            canvas = canvas,
                            w = width.toFloat(),
                            h = height.toFloat(),
                            project = project,
                            artworkBitmap = cutoutBitmap ?: bgArtwork,
                            bgArtworkBitmap = bgArtwork,
                            photoBitmap = photoBitmap,
                            secondaryCovers = secondaryCovers,
                            typeface = typeface,
                            animPhase = phase
                        )
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                }
                drainEncoder(true)

                val fileName = "Hyrify_Clip_${System.currentTimeMillis()}.mp4"
                saveVideoToMediaStore(context, tempFile, fileName)
                "Video klip animasi disimpan ke Galeri ($fileName)"
            } finally {
                runCatching { encoder.stop() }
                runCatching { encoder.release() }
                runCatching { inputSurface?.release() }
                if (muxerStarted) runCatching { muxer?.stop() }
                runCatching { muxer?.release() }
                runCatching { tempFile.delete() }
                bgArtwork?.recycle()
                cutoutBitmap?.recycle()
                photoBitmap?.recycle()
                secondaryCovers.values.forEach { it?.recycle() }
            }
        }
    }

    private fun renderPosterFrame(
        canvas: Canvas,
        w: Float,
        h: Float,
        project: PosterProject,
        artworkBitmap: Bitmap?,
        bgArtworkBitmap: Bitmap?,
        photoBitmap: Bitmap?,
        secondaryCovers: Map<String, Bitmap?>,
        typeface: Typeface?,
        animPhase: Float
    ) {
        drawBackground(canvas, w, h, project, bgArtworkBitmap, photoBitmap)

        val scaleFactor = w / 360f
        val floatOffsetY = (sin(animPhase * 2.0 * PI) * 4.0 * scaleFactor).toFloat()
        val cardRect = RectF(
            w * 0.08f,
            h * 0.10f + floatOffsetY * 0.4f,
            w * 0.92f,
            h * 0.90f + floatOffsetY * 0.4f
        )
        val cardRadiusPx = project.cardCornerRadiusDp * scaleFactor

        // Clean grounded drop shadow (no outer neon glow)
        if (project.cardShadowIntensity > 0.05f) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((project.cardShadowIntensity * 120).toInt().coerceIn(0, 175), 0, 0, 0)
            }
            canvas.drawRoundRect(
                RectF(
                    cardRect.left + 2f * scaleFactor,
                    cardRect.top + 8f * scaleFactor,
                    cardRect.right + 2f * scaleFactor,
                    cardRect.bottom + 10f * scaleFactor
                ),
                cardRadiusPx,
                cardRadiusPx,
                shadowPaint
            )
        }

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (project.backgroundMode) {
                PosterBackgroundMode.GLASS -> Color.argb(62, 255, 255, 255)
                PosterBackgroundMode.BLUR_ART -> Color.argb(92, 16, 28, 30)
                else -> Color.argb(48, 255, 255, 255)
            }
        }
        canvas.drawRoundRect(cardRect, cardRadiusPx, cardRadiusPx, cardBgPaint)

        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * scaleFactor
            color = Color.argb(128, 255, 255, 255)
        }
        canvas.drawRoundRect(cardRect, cardRadiusPx, cardRadiusPx, cardStrokePaint)

        for (layer in project.layers.filter { it.visible }.sortedBy { it.zIndex }) {
            canvas.save()
            val cx = layer.xFraction * w
            val cy = layer.yFraction * h + (if (layer.type == PosterLayerType.LYRIC_QUOTE) floatOffsetY * 0.5f else 0f)
            canvas.translate(cx, cy)
            canvas.rotate(layer.rotationDeg)
            canvas.scale(layer.scale, layer.scale)

            when (layer.type) {
                PosterLayerType.ARTWORK -> {
                    val boxSize = min(w, h) * 0.38f
                    val rect = RectF(-boxSize / 2f, -boxSize / 2f, boxSize / 2f, boxSize / 2f)
                    val artRadius = min(cardRadiusPx * 0.72f, 34f * scaleFactor)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        alpha = (layer.alpha * 255).toInt().coerceIn(0, 255)
                    }
                    if (artworkBitmap != null) {
                        if (!project.removeBgActive) {
                            val path = Path().apply {
                                addRoundRect(rect, artRadius, artRadius, Path.Direction.CW)
                            }
                            canvas.clipPath(path)
                        }
                        canvas.drawBitmap(artworkBitmap, null, rect, paint)
                    } else {
                        paint.shader = LinearGradient(
                            rect.left, rect.top, rect.right, rect.bottom,
                            Color.parseColor("#1FD1C8"),
                            Color.parseColor("#0B857F"),
                            Shader.TileMode.CLAMP
                        )
                        canvas.drawRoundRect(rect, artRadius, artRadius, paint)
                    }
                }

                PosterLayerType.PLAYBACK_BAR -> {
                    val barW = cardRect.width() * 0.76f
                    val progress = 0.28f + animPhase * 0.55f
                    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(95, 255, 255, 255)
                        strokeWidth = 5f * scaleFactor
                        strokeCap = Paint.Cap.ROUND
                    }
                    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#14B8B0")
                        strokeWidth = 5f * scaleFactor
                        strokeCap = Paint.Cap.ROUND
                    }
                    canvas.drawLine(-barW / 2f, 0f, barW / 2f, 0f, trackPaint)
                    canvas.drawLine(-barW / 2f, 0f, -barW / 2f + barW * progress, 0f, fillPaint)
                    canvas.drawCircle(-barW / 2f + barW * progress, 0f, 7.5f * scaleFactor, fillPaint)

                    val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(215, 255, 255, 255)
                        textSize = 11f * scaleFactor
                        this.typeface = typeface
                    }
                    val curSec = (48 + animPhase * 90).toInt()
                    val timeStr = String.format("%02d:%02d", curSec / 60, curSec % 60)
                    canvas.drawText(timeStr, -barW / 2f, 21f * scaleFactor, timePaint)
                    timePaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText("03:24", barW / 2f, 21f * scaleFactor, timePaint)
                }

                PosterLayerType.TEXT, PosterLayerType.LYRIC_QUOTE, PosterLayerType.BRAND_WATERMARK -> {
                    val paintAlign = when (project.textAlignment) {
                        PosterTextAlignment.START -> Paint.Align.LEFT
                        PosterTextAlignment.CENTER -> Paint.Align.CENTER
                        PosterTextAlignment.END -> Paint.Align.RIGHT
                    }
                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = layer.colorArgb.toInt()
                        alpha = (layer.alpha * 255).toInt().coerceIn(0, 255)
                        textSize = layer.fontSizeSp * scaleFactor
                        textAlign = if (layer.type == PosterLayerType.BRAND_WATERMARK) Paint.Align.CENTER else paintAlign
                        this.typeface = typeface
                        isFakeBoldText = layer.type == PosterLayerType.TEXT || layer.type == PosterLayerType.LYRIC_QUOTE
                    }
                    val lines = wrapText(layer.content, textPaint, cardRect.width() * 0.84f)
                    val lineHeight = textPaint.fontSpacing
                    var yOffset = -((lines.size - 1) * lineHeight) / 2f
                    val xOrigin = when (textPaint.textAlign) {
                        Paint.Align.LEFT -> -cardRect.width() * 0.38f
                        Paint.Align.RIGHT -> cardRect.width() * 0.38f
                        else -> 0f
                    }
                    lines.forEach { line ->
                        canvas.drawText(line, xOrigin, yOffset, textPaint)
                        yOffset += lineHeight
                    }
                }
            }
            canvas.restore()
        }

        // Auvalys Multi-Song Card Stack (up to 5 song cards rendered crisply inside card footer)
        val extraTracks = project.secondaryTracks.take(5)
        if (extraTracks.isNotEmpty()) {
            val itemHeight = 28f * scaleFactor
            val gap = 5f * scaleFactor
            val totalStackHeight = extraTracks.size * itemHeight + (extraTracks.size - 1) * gap
            var topY = cardRect.bottom - 26f * scaleFactor - totalStackHeight
            val itemLeft = cardRect.left + 16f * scaleFactor
            val itemRight = cardRect.right - 16f * scaleFactor

            val itemBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(66, 0, 0, 0)
            }
            val itemStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.9f * scaleFactor
                color = Color.argb(95, 255, 255, 255)
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 10.5f * scaleFactor
                isFakeBoldText = true
                this.typeface = typeface
            }
            val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(200, 225, 248, 246)
                textSize = 9f * scaleFactor
                this.typeface = typeface
            }

            extraTracks.forEach { tr ->
                val itemRect = RectF(itemLeft, topY, itemRight, topY + itemHeight)
                canvas.drawRoundRect(itemRect, 10f * scaleFactor, 10f * scaleFactor, itemBgPaint)
                canvas.drawRoundRect(itemRect, 10f * scaleFactor, 10f * scaleFactor, itemStrokePaint)

                val thumbSize = itemHeight - 8f * scaleFactor
                val thumbRect = RectF(
                    itemLeft + 5f * scaleFactor,
                    topY + 4f * scaleFactor,
                    itemLeft + 5f * scaleFactor + thumbSize,
                    topY + 4f * scaleFactor + thumbSize
                )
                val cover = secondaryCovers[tr.id]
                if (cover != null) {
                    canvas.save()
                    val clipPath = Path().apply {
                        addRoundRect(thumbRect, 5f * scaleFactor, 5f * scaleFactor, Path.Direction.CW)
                    }
                    canvas.clipPath(clipPath)
                    canvas.drawBitmap(cover, null, thumbRect, null)
                    canvas.restore()
                } else {
                    val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#14B8B0") }
                    canvas.drawRoundRect(thumbRect, 5f * scaleFactor, 5f * scaleFactor, thumbPaint)
                }

                val textX = thumbRect.right + 8f * scaleFactor
                val maxTextW = itemRight - textX - 10f * scaleFactor
                val clippedTitle = ellipsizeText(tr.title, titlePaint, maxTextW)
                val clippedArtist = ellipsizeText(tr.artistName, artistPaint, maxTextW)
                canvas.drawText(clippedTitle, textX, topY + 13f * scaleFactor, titlePaint)
                canvas.drawText(clippedArtist, textX, topY + 23f * scaleFactor, artistPaint)

                topY += itemHeight + gap
            }
        }
    }

    suspend fun exportRecapCard(
        context: Context,
        summary: AnalyticsSummary,
        displayName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val w = 1080
            val h = 1350
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        Color.parseColor("#000000"),
                        Color.parseColor("#0B857F"),
                        Color.parseColor("#14B8B0")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(46, 255, 255, 255)
            }
            canvas.drawRoundRect(RectF(72f, 110f, w - 72f, h - 110f), 64f, 64f, cardPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 68f
                isFakeBoldText = true
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8EF0EA")
                textSize = 38f
            }
            val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 46f
                isFakeBoldText = true
            }

            canvas.drawText("Hyrify Recap", 128f, 230f, titlePaint)
            canvas.drawText("$displayName • ${summary.period.label}", 128f, 295f, subPaint)

            canvas.drawText("${summary.totalMinutes} menit didengarkan", 128f, 430f, statPaint)
            canvas.drawText("${summary.totalPlays} kali pemutaran", 128f, 510f, statPaint)
            canvas.drawText("Streak: ${summary.streak.currentDays} hari (Terbaik ${summary.streak.longestDays})", 128f, 590f, statPaint)

            canvas.drawText("Artis Teratas:", 128f, 720f, subPaint)
            summary.topArtists.take(4).forEachIndexed { idx, stat ->
                canvas.drawText("${idx + 1}. ${stat.name} (${stat.count}x)", 128f, 790f + idx * 65f, statPaint)
            }

            canvas.drawText("Genre Teratas:", 128f, 1080f, subPaint)
            val genresLine = summary.topGenres.take(3).joinToString(" • ") { it.name }.ifBlank { "-" }
            canvas.drawText(genresLine, 128f, 1145f, statPaint)

            val fileName = "Hyrify_Recap_${System.currentTimeMillis()}.png"
            saveBitmapToMediaStore(context, bitmap, fileName, "image/png", true)
            bitmap.recycle()
            "Kartu Recap disimpan ke Galeri ($fileName)"
        }
    }

    private fun resolveTypeface(context: Context, choice: PosterFontChoice): Typeface? {
        val resId = when (choice) {
            PosterFontChoice.OUTFIT -> R.font.outfit
            PosterFontChoice.JAKARTA -> R.font.plus_jakarta_sans
            PosterFontChoice.MONO -> R.font.jetbrains_mono
        }
        return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull()
    }

    private fun drawBackground(
        canvas: Canvas,
        w: Float,
        h: Float,
        project: PosterProject,
        bgArtwork: Bitmap?,
        photoBitmap: Bitmap?
    ) {
        when (project.backgroundMode) {
            PosterBackgroundMode.SOLID -> {
                canvas.drawColor(project.primaryColorArgb.toInt())
            }

            PosterBackgroundMode.GRADIENT -> {
                val paint = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, w, h,
                        project.primaryColorArgb.toInt(),
                        project.secondaryColorArgb.toInt(),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, paint)
            }

            PosterBackgroundMode.GLASS, PosterBackgroundMode.BLUR_ART -> {
                if (bgArtwork != null) {
                    val tiny = Bitmap.createScaledBitmap(bgArtwork, 24, 24, true)
                    val blurred = Bitmap.createScaledBitmap(tiny, w.toInt(), h.toInt(), true)
                    canvas.drawBitmap(blurred, 0f, 0f, null)
                    canvas.drawColor(Color.argb(95, 0, 12, 14))
                    tiny.recycle()
                    blurred.recycle()
                } else {
                    val paint = Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, w, h,
                            project.primaryColorArgb.toInt(),
                            project.secondaryColorArgb.toInt(),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, paint)
                }
            }

            PosterBackgroundMode.PHOTO -> {
                if (photoBitmap != null) {
                    canvas.drawBitmap(photoBitmap, null, RectF(0f, 0f, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
                    canvas.drawColor(Color.argb(72, 0, 0, 0))
                } else {
                    canvas.drawColor(project.secondaryColorArgb.toInt())
                }
            }
        }
    }

    private fun loadBitmapFromSource(context: Context, source: String?): Bitmap? {
        if (source.isNullOrBlank()) return null
        return runCatching {
            when {
                source.startsWith("http") -> {
                    val req = Request.Builder().url(source).build()
                    NetworkModule.backendOkHttpClient.newCall(req).execute().use { res ->
                        res.body?.byteStream()?.let { BitmapFactory.decodeStream(it) }
                    }
                }
                source.startsWith("file://") -> {
                    val file = File(Uri.parse(source).path.orEmpty())
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                }
                source.startsWith("/") -> {
                    val file = File(source)
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                }
                else -> {
                    context.contentResolver.openInputStream(Uri.parse(source))?.use {
                        BitmapFactory.decodeStream(it)
                    }
                }
            }
        }.getOrNull()
    }

    private fun saveBitmapToMediaStore(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        mimeType: String,
        asPng: Boolean
    ) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Hyrify")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("MediaStore URI gagal dibuat")
        resolver.openOutputStream(uri)?.use { out ->
            val format = if (asPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            bitmap.compress(format, if (asPng) 100 else 92, out)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
    }

    private fun saveVideoToMediaStore(
        context: Context,
        sourceFile: File,
        fileName: String
    ) {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Hyrify")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("MediaStore Video URI gagal dibuat")
        resolver.openOutputStream(uri)?.use { out ->
            FileInputStream(sourceFile).use { input ->
                input.copyTo(out)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
    }

    private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        if (words.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (w in words) {
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(w)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
