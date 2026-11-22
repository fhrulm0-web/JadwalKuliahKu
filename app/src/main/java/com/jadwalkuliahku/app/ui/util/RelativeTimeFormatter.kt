package com.jadwalkuliahku.app.ui.util

object RelativeTimeFormatter {

    fun format(
        lastSyncMillis: Long,
        currentMillis: Long = System.currentTimeMillis()
    ): String {
        if (lastSyncMillis <= 0L) return "Belum sinkron"
        val diffMillis = (currentMillis - lastSyncMillis).coerceAtLeast(0L)
        val diffMinutes = diffMillis / (60 * 1000)

        return when {
            diffMinutes < 1 -> "Pembaruan: Baru saja"
            diffMinutes < 60 -> "Pembaruan: $diffMinutes mnt lalu"
            diffMinutes < 1440 -> "Pembaruan: ${diffMinutes / 60} jam lalu"
            else -> "Pembaruan: > 1 hari lalu"
        }
    }
}
