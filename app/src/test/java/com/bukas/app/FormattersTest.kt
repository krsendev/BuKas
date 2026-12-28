package com.bukas.app

import com.bukas.app.core.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun rupiahFormattingAndBlur() {
        assertEquals("Rp45.000", Formatters.rupiah(45_000L))
        assertEquals("-Rp1.500.000", Formatters.rupiah(-1_500_000L))
        assertEquals("Rp ••••••", Formatters.rupiah(45_000L, blurred = true))
        assertEquals("Rp1,5jt", Formatters.rupiahCompact(1_500_000L))
        assertEquals("Rp250rb", Formatters.rupiahCompact(250_000L))
    }

    @Test
    fun dueLabelsAndInitials() {
        assertEquals("Hari ini", Formatters.dueLabel(100L, todayEpochDay = 100L))
        assertEquals("Besok", Formatters.dueLabel(101L, todayEpochDay = 100L))
        assertEquals("Telat 3 hari", Formatters.dueLabel(97L, todayEpochDay = 100L))
        assertEquals("BS", Formatters.initials("Bu Siti"))
        assertEquals("RA", Formatters.initials("Raka"))
    }
}
