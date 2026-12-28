package com.bukas.app.core

import android.content.Context
import android.net.Uri
import android.graphics.Color as AndroidColor
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.UUID
import kotlin.math.abs

object Formatters {
    private val MONTHS_ID = arrayOf(
        "", "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Ags", "Sep", "Okt", "Nov", "Des"
    )
    private val MONTHS_FULL_ID = arrayOf(
        "", "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    fun rupiah(amount: Long, blurred: Boolean = false): String {
        if (blurred) return "Rp ••••••"
        val negative = amount < 0
        val digits = abs(amount).toString()
        val sb = StringBuilder()
        if (negative) sb.append("-")
        sb.append("Rp")
        for (i in digits.indices) {
            if (i > 0 && (digits.length - i) % 3 == 0) {
                sb.append('.')
            }
            sb.append(digits[i])
        }
        return sb.toString()
    }

    fun rupiahCompact(amount: Long, blurred: Boolean = false): String {
        if (blurred) return "Rp •••"
        val neg = if (amount < 0) "-" else ""
        val a = abs(amount)
        return when {
            a >= 1_000_000_000L -> "${neg}Rp%.1fM".format(a / 1_000_000_000.0).replace('.', ',')
            a >= 1_000_000L -> {
                val m = a / 1_000_000.0
                if (m == m.toLong().toDouble()) "${neg}Rp${m.toLong()}jt"
                else "${neg}Rp%.1fjt".format(m).replace('.', ',')
            }
            a >= 1_000L -> {
                val k = a / 1_000.0
                if (k == k.toLong().toDouble()) "${neg}Rp${k.toLong()}rb"
                else "${neg}Rp%.1frb".format(k).replace('.', ',')
            }
            else -> rupiah(amount)
        }
    }

    fun dateId(epochDay: Long): String {
        val d = LocalDate.ofEpochDay(epochDay)
        return "${d.dayOfMonth} ${MONTHS_ID[d.monthValue]} ${d.year}"
    }

    fun dayMonthId(epochDay: Long): String {
        val d = LocalDate.ofEpochDay(epochDay)
        return "${d.dayOfMonth} ${MONTHS_ID[d.monthValue]}"
    }

    fun dateShortId(epochDay: Long, todayYear: Int = LocalDate.now().year): String {
        val d = LocalDate.ofEpochDay(epochDay)
        return if (d.year == todayYear) "${d.dayOfMonth} ${MONTHS_ID[d.monthValue]}" else dateId(epochDay)
    }

    fun monthYearId(year: Int, month: Int): String {
        return "${MONTHS_FULL_ID[month.coerceIn(1, 12)]} $year"
    }

    fun dueLabel(dueEpochDay: Long?, todayEpochDay: Long = LocalDate.now().toEpochDay()): String {
        if (dueEpochDay == null) return "Tanpa tenggat"
        val diff = dueEpochDay - todayEpochDay
        return when {
            diff == 0L -> "Hari ini"
            diff == 1L -> "Besok"
            diff == 2L -> "Lusa"
            diff in 3..7 -> "$diff hari lagi"
            diff < 0L -> "Telat ${-diff} hari"
            else -> dateId(dueEpochDay)
        }
    }

    fun initials(name: String): String {
        val parts = name.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
        }
    }

    fun parseColorSafe(hex: String, fallback: Int = AndroidColor.parseColor("#0F6B54")): Int {
        return try {
            AndroidColor.parseColor(hex.trim())
        } catch (_: Exception) {
            fallback
        }
    }

    fun copyUriToInternalStorage(context: Context, uri: Uri, folder: String, prefix: String): String? {
        return try {
            val dir = File(context.filesDir, folder).apply { mkdirs() }
            val ext = context.contentResolver.getType(uri)?.substringAfterLast('/')?.take(4) ?: "jpg"
            val target = File(dir, "${prefix}_${UUID.randomUUID().toString().take(8)}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            target.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
