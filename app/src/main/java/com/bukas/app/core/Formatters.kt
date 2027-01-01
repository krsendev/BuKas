package com.bukas.app.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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

    fun dateSlashId(epochDay: Long): String {
        val d = LocalDate.ofEpochDay(epochDay)
        return "${d.dayOfMonth}/${d.monthValue}/${d.year}"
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

    private const val MAX_IMAGE_BYTES = 10L * 1024L * 1024L
    const val MAX_BACKUP_BYTES = 10L * 1024L * 1024L
    private val ALLOWED_IMAGE_FOLDERS = setOf("receipts", "qris")

    fun copyUriToInternalStorage(context: Context, uri: Uri, folder: String, prefix: String): String? {
        if (folder !in ALLOWED_IMAGE_FOLDERS) return null
        val safePrefix = prefix.lowercase().replace("[^a-z0-9_-]".toRegex(), "").take(16).ifEmpty { "img" }
        val mime = context.contentResolver.getType(uri)?.lowercase()
        val ext = when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val dir = File(context.filesDir, folder).apply { mkdirs() }
        val target = File(dir, "${safePrefix}_${UUID.randomUUID().toString().take(8)}.$ext")
        return try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output ->
                    val buf = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > MAX_IMAGE_BYTES) return@use false
                        output.write(buf, 0, n)
                    }
                    total > 0L
                }
            } ?: false
            if (!copied) {
                target.delete()
                return null
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(target.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                target.delete()
                return null
            }
            target.absolutePath
        } catch (_: Exception) {
            target.delete()
            null
        }
    }

    fun decodeSafeAppImage(context: Context, path: String?, maxDim: Int = 1280): Bitmap? {
        if (path.isNullOrBlank()) return null
        return try {
            val candidate = File(path).canonicalFile
            val allowedRoots = ALLOWED_IMAGE_FOLDERS.map { File(context.filesDir, it).canonicalFile }
            val insideAllowed = allowedRoots.any { root ->
                candidate.path.startsWith(root.path + File.separator)
            }
            if (!insideAllowed || !candidate.isFile) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(candidate.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sampleSize = 1
            val largest = maxOf(bounds.outWidth, bounds.outHeight)
            while (largest / sampleSize > maxDim) {
                sampleSize *= 2
            }
            BitmapFactory.decodeFile(
                candidate.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            )
        } catch (_: Exception) {
            null
        }
    }

    fun readUtf8TextBounded(context: Context, uri: Uri, maxBytes: Long = MAX_BACKUP_BYTES): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > maxBytes) return null
                    out.write(buf, 0, n)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } catch (_: Exception) {
            null
        }
    }
}
