package com.dilzx.photowidget.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Mengonversi foto galeri (.jpg, .png, .heic, .heif, .bmp, .webp) menjadi .webp
 * dengan mempertahankan 100% resolusi piksel asli (tanpa downscale).
 */
object WebpImageProcessor {

    suspend fun importAsFullResWebp(
        context: Context,
        sourceUri: Uri,
        appWidgetId: Int,
        qualityMode: WebpQualityMode
    ): PhotoEntry? = withContext(Dispatchers.IO) {
        try {
            val mime = context.contentResolver.getType(sourceUri) ?: "image/*"
            val originalBytes = queryFileSize(context, sourceUri)

            val bitmap = decodeFullResolutionBitmap(context, sourceUri) ?: return@withContext null
            val width = bitmap.width
            val height = bitmap.height

            val dir = File(context.filesDir, "widgets/widget_$appWidgetId").apply { mkdirs() }
            val entryId = UUID.randomUUID().toString().replace("-", "").take(12)
            val outFile = File(dir, "photo_${System.currentTimeMillis()}_$entryId.webp")

            val compressFormat = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && qualityMode.lossless ->
                    Bitmap.CompressFormat.WEBP_LOSSLESS
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
                    Bitmap.CompressFormat.WEBP_LOSSY
                else -> @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
            }

            FileOutputStream(outFile).use { fos ->
                bitmap.compress(compressFormat, qualityMode.quality, fos)
            }
            bitmap.recycle()

            val webpBytes = outFile.length()
            PhotoEntry(
                id = entryId,
                webpPath = outFile.absolutePath,
                width = width,
                height = height,
                originalBytes = if (originalBytes > 0) originalBytes else webpBytes,
                webpBytes = webpBytes,
                originalMime = mime
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun decodeFullResolutionBitmap(context: Context, uri: Uri): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder mendukung native JPG, PNG, HEIC/HEIF, WEBP, BMP + auto orientasi EXIF
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
            }
        } else {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null

            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            applyExifRotation(raw, orientation)
        }
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) cursor.getLong(idx) else 0L
                } else 0L
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    /**
     * Merender bitmap WebP master menjadi bitmap siap tampil untuk RemoteViews
     * sesuai dimensi aktual widget di Home Screen (mencegah TransactionTooLargeException)
     * lengkap dengan corner radius dan mode skala Fill/Fit.
     */
    fun renderForWidget(
        webpPath: String,
        targetWidthPx: Int,
        targetHeightPx: Int,
        cornerRadiusPx: Float,
        scaleMode: ScaleMode
    ): Bitmap? {
        val file = File(webpPath)
        if (!file.exists()) return null

        // Batasi sisi terpanjang agar total piksel aman untuk Binder IPC RemoteViews (~1.1MP max)
        val maxPixels = 1_100_000.0
        var outW = max(120, targetWidthPx)
        var outH = max(120, targetHeightPx)
        val totalPixels = outW.toDouble() * outH.toDouble()
        if (totalPixels > maxPixels) {
            val scale = kotlin.math.sqrt(maxPixels / totalPixels)
            outW = max(120, (outW * scale).roundToInt())
            outH = max(120, (outH * scale).roundToInt())
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(webpPath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, outW, outH)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(webpPath, decodeOpts) ?: return null

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val rect = RectF(0f, 0f, outW.toFloat(), outH.toFloat())
        val radius = min(cornerRadiusPx, min(outW, outH) / 2f)

        val clipPath = Path().apply {
            addRoundRect(rect, radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val srcW = decoded.width.toFloat()
        val srcH = decoded.height.toFloat()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (scaleMode == ScaleMode.FIT_CENTER) {
            canvas.drawColor(Color.parseColor("#0F172A"))
            val scale = min(outW / srcW, outH / srcH)
            val drawW = srcW * scale
            val drawH = srcH * scale
            val left = (outW - drawW) / 2f
            val top = (outH - drawH) / 2f
            val dst = RectF(left, top, left + drawW, top + drawH)
            canvas.drawBitmap(decoded, null, dst, paint)
        } else {
            val scale = max(outW / srcW, outH / srcH)
            val drawW = srcW * scale
            val drawH = srcH * scale
            val left = (outW - drawW) / 2f
            val top = (outH - drawH) / 2f
            val dst = RectF(left, top, left + drawW, top + drawH)
            canvas.drawBitmap(decoded, null, dst, paint)
        }

        canvas.restore()
        decoded.recycle()
        return output
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
