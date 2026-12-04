package com.dilzx.photowidget.data

enum class WebpQualityMode(
    val label: String,
    val description: String,
    val quality: Int,
    val lossless: Boolean
) {
    HIGH("High (92%)", "Ukuran jauh lebih kecil, detail tetap tajam", 92, false),
    ULTRA("Ultra (96%)", "Kualitas mendekati lossless, hemat ruang", 96, false),
    LOSSLESS("Lossless (100%)", "Tanpa penurunan kualitas sama sekali", 100, true)
}

enum class ScaleMode(val label: String) {
    CENTER_CROP("Isi Penuh (Crop)"),
    FIT_CENTER("Pas Bingkai (Fit)")
}

enum class TapAction(val label: String) {
    NEXT_PHOTO("Ganti Foto Berikutnya"),
    OPEN_CONFIG("Buka Pengaturan Widget")
}

data class PhotoEntry(
    val id: String,
    val webpPath: String,
    val width: Int,
    val height: Int,
    val originalBytes: Long,
    val webpBytes: Long,
    val originalMime: String = "image/*"
)

data class WidgetConfig(
    val appWidgetId: Int,
    val sizePreset: String = "2x2",
    val photos: List<PhotoEntry> = emptyList(),
    val currentIndex: Int = 0,
    val cornerRadiusDp: Int = 20,
    val scaleMode: ScaleMode = ScaleMode.CENTER_CROP,
    val tapAction: TapAction = TapAction.NEXT_PHOTO,
    val slideshowIntervalMinutes: Long = 0L // 0 = manual
)

data class WidgetSizeSpec(
    val code: String,
    val label: String,
    val cols: Int,
    val rows: Int,
    val providerClassName: String
)

object WidgetSizeCatalog {
    val all: List<WidgetSizeSpec> = listOf(
        WidgetSizeSpec("1x1", "1×1", 1, 1, "com.dilzx.photowidget.widget.PhotoWidget1x1Provider"),
        WidgetSizeSpec("1x2", "1×2", 1, 2, "com.dilzx.photowidget.widget.PhotoWidget1x2Provider"),
        WidgetSizeSpec("1x3", "1×3", 1, 3, "com.dilzx.photowidget.widget.PhotoWidget1x3Provider"),
        WidgetSizeSpec("1x4", "1×4", 1, 4, "com.dilzx.photowidget.widget.PhotoWidget1x4Provider"),
        WidgetSizeSpec("2x2", "2×2", 2, 2, "com.dilzx.photowidget.widget.PhotoWidget2x2Provider"),
        WidgetSizeSpec("2x3", "2×3", 2, 3, "com.dilzx.photowidget.widget.PhotoWidget2x3Provider"),
        WidgetSizeSpec("2x4", "2×4", 2, 4, "com.dilzx.photowidget.widget.PhotoWidget2x4Provider"),
        WidgetSizeSpec("3x3", "3×3", 3, 3, "com.dilzx.photowidget.widget.PhotoWidget3x3Provider"),
        WidgetSizeSpec("4x2", "4×2", 4, 2, "com.dilzx.photowidget.widget.PhotoWidget4x2Provider"),
        WidgetSizeSpec("4x4", "4×4", 4, 4, "com.dilzx.photowidget.widget.PhotoWidget4x4Provider")
    )

    fun byCode(code: String): WidgetSizeSpec =
        all.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: all[4]
}
