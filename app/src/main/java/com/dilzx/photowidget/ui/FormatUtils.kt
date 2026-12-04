package com.dilzx.photowidget.ui

import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}

fun formatSavingsPercent(originalBytes: Long, webpBytes: Long): Int {
    if (originalBytes <= 0L || webpBytes >= originalBytes) return 0
    return (((originalBytes - webpBytes).toDouble() / originalBytes.toDouble()) * 100.0).toInt()
}
