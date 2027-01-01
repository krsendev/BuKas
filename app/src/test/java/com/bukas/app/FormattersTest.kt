package com.bukas.app

import com.bukas.app.core.Formatters
import com.bukas.app.ui.components.RupiahInputFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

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

    @Test
    fun shortDateFormatting() {
        val sameYearDay = LocalDate.of(2026, 12, 28).toEpochDay()
        val nextYearDay = LocalDate.of(2027, 1, 25).toEpochDay()
        assertEquals("28 Des", Formatters.dayMonthId(sameYearDay))
        assertEquals("28 Des", Formatters.dateShortId(sameYearDay, todayYear = 2026))
        assertEquals("25 Jan 2027", Formatters.dateShortId(nextYearDay, todayYear = 2026))
        assertEquals("27/1/2026", Formatters.dateSlashId(LocalDate.of(2026, 1, 27).toEpochDay()))
    }

    @Test
    fun rupiahInputFormatterAndOffsetMapping() {
        val cases = listOf(
            "" to "",
            "5" to "Rp 5",
            "22500" to "Rp 22.500",
            "1500000" to "Rp 1.500.000",
            "-50000" to "-Rp 50.000",
            "-" to "-Rp "
        )
        cases.forEach { (raw, expected) ->
            val res = RupiahInputFormatter.format(raw)
            assertEquals("format($raw)", expected, res.text)
            assertEquals(raw.length + 1, res.origToTrans.size)
            assertEquals(expected.length + 1, res.transToOrig.size)
            for (i in res.origToTrans.indices) {
                assertTrue(res.origToTrans[i] in 0..expected.length)
                if (i > 0) assertTrue(res.origToTrans[i] >= res.origToTrans[i - 1])
            }
            for (i in res.transToOrig.indices) {
                assertTrue(res.transToOrig[i] in 0..raw.length)
                if (i > 0) assertTrue(res.transToOrig[i] >= res.transToOrig[i - 1])
            }
        }
    }
}
