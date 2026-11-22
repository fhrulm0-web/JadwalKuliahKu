package com.jadwalkuliahku.app.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class RelativeTimeFormatterTest {

    private val baseTimeMillis = 1_700_000_000_000L // arbitrary fixed epoch millis

    @Test
    fun `format returns Belum sinkron when lastSyncMillis is 0 or negative`() {
        assertEquals("Belum sinkron", RelativeTimeFormatter.format(0L, baseTimeMillis))
        assertEquals("Belum sinkron", RelativeTimeFormatter.format(-100L, baseTimeMillis))
    }

    @Test
    fun `format returns Baru saja when difference is less than 1 minute or in future`() {
        // Exactly now
        assertEquals("Pembaruan: Baru saja", RelativeTimeFormatter.format(baseTimeMillis, baseTimeMillis))
        // 30 seconds ago
        assertEquals("Pembaruan: Baru saja", RelativeTimeFormatter.format(baseTimeMillis - 30_000L, baseTimeMillis))
        // 59 seconds ago
        assertEquals("Pembaruan: Baru saja", RelativeTimeFormatter.format(baseTimeMillis - 59_000L, baseTimeMillis))
        // Clock drift (last sync reported 10 seconds ahead)
        assertEquals("Pembaruan: Baru saja", RelativeTimeFormatter.format(baseTimeMillis + 10_000L, baseTimeMillis))
    }

    @Test
    fun `format returns minutes ago when difference is between 1 and 59 minutes`() {
        // 1 minute ago
        assertEquals("Pembaruan: 1 mnt lalu", RelativeTimeFormatter.format(baseTimeMillis - 60_000L, baseTimeMillis))
        // 5 minutes ago
        assertEquals("Pembaruan: 5 mnt lalu", RelativeTimeFormatter.format(baseTimeMillis - 300_000L, baseTimeMillis))
        // 59 minutes ago
        assertEquals("Pembaruan: 59 mnt lalu", RelativeTimeFormatter.format(baseTimeMillis - 59 * 60_000L, baseTimeMillis))
    }

    @Test
    fun `format returns hours ago when difference is between 1 and 23 hours`() {
        // 1 hour ago (60 minutes)
        assertEquals("Pembaruan: 1 jam lalu", RelativeTimeFormatter.format(baseTimeMillis - 60 * 60_000L, baseTimeMillis))
        // 5 hours ago
        assertEquals("Pembaruan: 5 jam lalu", RelativeTimeFormatter.format(baseTimeMillis - 5 * 3600_000L, baseTimeMillis))
        // 23 hours ago
        assertEquals("Pembaruan: 23 jam lalu", RelativeTimeFormatter.format(baseTimeMillis - 23 * 3600_000L, baseTimeMillis))
    }

    @Test
    fun `format returns more than 1 day ago when difference is 24 hours or greater`() {
        // Exactly 24 hours ago
        assertEquals("Pembaruan: > 1 hari lalu", RelativeTimeFormatter.format(baseTimeMillis - 24 * 3600_000L, baseTimeMillis))
        // 3 days ago
        assertEquals("Pembaruan: > 1 hari lalu", RelativeTimeFormatter.format(baseTimeMillis - 72 * 3600_000L, baseTimeMillis))
    }
}
