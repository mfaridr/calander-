package com.example.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm", Locale.US)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)

    fun formatDurationMs(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600
        val minutes = (totalSec % 3600) / 60
        val seconds = totalSec % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatTime(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun formatEpochDateTime(epochMs: Long): String {
        val dt = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
        return dt.format(dateTimeFormatter)
    }

    fun formatEpochTime(epochMs: Long): String {
        val dt = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
        return dt.format(timeFormatter)
    }

    fun formatEpochDate(epochMs: Long): String {
        val dt = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
        return dt.format(dateFormatter)
    }

    fun formatSpeed(speed: Float): String =
        String.format(Locale.US, "%.1fx", speed)

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }
}
