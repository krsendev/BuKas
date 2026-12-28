package com.bukas.app.card

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.bukas.app.R
import com.bukas.app.core.DebtDirection
import com.bukas.app.core.Formatters
import com.bukas.app.core.PaymentAccountDto
import com.bukas.app.core.WaItemInput
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

object DebtCardRenderer {
    fun renderCardBitmap(
        context: Context,
        contactName: String,
        direction: DebtDirection,
        netAmount: Long,
        totalOriginal: Long,
        items: List<WaItemInput>,
        accounts: List<PaymentAccountDto>,
        includeItems: Boolean,
        includeAccounts: Boolean,
        qrisImagePath: String?
    ): Bitmap {
        val width = 1080
        val pad = 72f
        val innerPad = 56f
        val cardLeft = pad
        val cardRight = width - pad
        val contentLeft = cardLeft + innerPad
        val contentRight = cardRight - innerPad

        val visibleItems = if (includeItems) items.take(8) else emptyList()
        val visibleAccounts = if (includeAccounts) accounts.take(4) else emptyList()
        val qrisBitmap = if (includeAccounts && !qrisImagePath.isNullOrBlank()) {
            try {
                File(qrisImagePath).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath) }
            } catch (_: Exception) {
                null
            }
        } else null

        // Calculate dynamic height
        var estHeight = 600f
        if (visibleItems.isNotEmpty()) estHeight += 80f + visibleItems.size * 76f
        if (visibleAccounts.isNotEmpty()) estHeight += 90f + visibleAccounts.size * 68f
        if (qrisBitmap != null) estHeight += 360f
        estHeight += 150f
        val height = estHeight.toInt().coerceAtLeast(980)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Palette
        val bgCream = Color.parseColor("#F5EFE3")
        val cardWhite = Color.WHITE
        val ink = Color.parseColor("#171B19")
        val muted = Color.parseColor("#5B635E")
        val border = Color.parseColor("#E5DFD3")
        val accent = if (direction == DebtDirection.OWED_TO_ME) {
            Color.parseColor("#0F6B54")
        } else {
            Color.parseColor("#C84B31")
        }
        val accentSoft = if (direction == DebtDirection.OWED_TO_ME) {
            Color.parseColor("#E6F4EF")
        } else {
            Color.parseColor("#FCECE8")
        }

        // Outer background
        canvas.drawColor(bgCream)

        // Card container with soft shadow
        val cardRect = RectF(cardLeft, 64f, cardRight, height - 64f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14000000")
        }
        canvas.drawRoundRect(RectF(cardLeft, 72f, cardRight, height - 54f), 44f, 44f, shadowPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardWhite }
        canvas.drawRoundRect(cardRect, 44f, 44f, cardPaint)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 44f, 44f, strokePaint)

        var y = 128f

        // Header: BuKas Mascot badge + Brand
        val mascot = BitmapFactory.decodeResource(context.resources, R.drawable.mascot_bukas)
        if (mascot != null) {
            val badgeSize = 112f
            val clipPath = Path().apply {
                addCircle(contentLeft + badgeSize / 2f, y + badgeSize / 2f, badgeSize / 2f, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(mascot, null, RectF(contentLeft, y, contentLeft + badgeSize, y + badgeSize), null)
            canvas.restore()
            canvas.drawCircle(contentLeft + badgeSize / 2f, y + badgeSize / 2f, badgeSize / 2f, strokePaint)
        }

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 26f
        }
        canvas.drawText("BuKas", contentLeft + 138f, y + 48f, brandPaint)
        canvas.drawText("Buku Kas & Hutang", contentLeft + 138f, y + 88f, subBrandPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 26f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(Formatters.dateId(LocalDate.now().toEpochDay()), contentRight, y + 58f, datePaint)

        y += 164f

        // Status pill
        val statusLabel = if (direction == DebtDirection.OWED_TO_ME) "RINGKASAN PIUTANG" else "RINGKASAN HUTANG"
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillWidth = pillTextPaint.measureText(statusLabel) + 52f
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentSoft }
        canvas.drawRoundRect(RectF(contentLeft, y, contentLeft + pillWidth, y + 56f), 28f, 28f, pillPaint)
        canvas.drawText(statusLabel, contentLeft + 26f, y + 37f, pillTextPaint)
        y += 102f

        // Contact name & big amount
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 30f
        }
        canvas.drawText(
            if (direction == DebtDirection.OWED_TO_ME) "Catatan untuk $contactName" else "Catatan ke $contactName",
            contentLeft,
            y,
            labelPaint
        )
        y += 88f

        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 86f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(Formatters.rupiah(netAmount), contentLeft, y, amountPaint)
        y += 44f

        // Progress bar when partial payments exist
        if (totalOriginal > netAmount && totalOriginal > 0) {
            val paid = (totalOriginal - netAmount).coerceAtLeast(0L)
            val ratio = (paid.toFloat() / totalOriginal.toFloat()).coerceIn(0f, 1f)
            val barRect = RectF(contentLeft, y, contentRight, y + 20f)
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = border }
            canvas.drawRoundRect(barRect, 10f, 10f, trackPaint)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            canvas.drawRoundRect(
                RectF(contentLeft, y, contentLeft + (contentRight - contentLeft) * ratio, y + 20f),
                10f,
                10f,
                fillPaint
            )
            y += 52f
            val progTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = muted
                textSize = 24f
            }
            canvas.drawText(
                "Terbayar ${Formatters.rupiah(paid)} dari ${Formatters.rupiah(totalOriginal)}",
                contentLeft,
                y,
                progTextPaint
            )
            y += 28f
        }

        // Divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border
            strokeWidth = 2f
        }
        y += 20f
        canvas.drawLine(contentLeft, y, contentRight, y, divPaint)
        y += 54f

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val itemTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 30f
        }
        val itemMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 24f
        }
        val itemAmtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        if (visibleItems.isNotEmpty()) {
            canvas.drawText("RINCIAN CATATAN", contentLeft, y, sectionPaint)
            y += 46f
            for (item in visibleItems) {
                val titleText = if (item.title.length > 26) item.title.take(25) + "…" else item.title
                canvas.drawText(titleText, contentLeft, y, itemTitlePaint)
                canvas.drawText(Formatters.rupiah(item.remainingAmount), contentRight, y, itemAmtPaint)
                if (!item.dueDateLabel.isNullOrBlank()) {
                    y += 30f
                    canvas.drawText("Tenggat: ${item.dueDateLabel}", contentLeft, y, itemMetaPaint)
                    y += 42f
                } else {
                    y += 60f
                }
            }
            y += 12f
            canvas.drawLine(contentLeft, y, contentRight, y, divPaint)
            y += 52f
        }

        if (visibleAccounts.isNotEmpty()) {
            canvas.drawText("INFO PEMBAYARAN", contentLeft, y, sectionPaint)
            y += 46f
            for (acc in visibleAccounts) {
                val accLine = "${acc.bankName}  •  ${acc.accountNumber}"
                canvas.drawText(accLine, contentLeft, y, Paint(itemTitlePaint).apply {
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                })
                if (acc.accountHolder.isNotBlank()) {
                    y += 30f
                    canvas.drawText("a.n. ${acc.accountHolder}", contentLeft, y, itemMetaPaint)
                    y += 38f
                } else {
                    y += 54f
                }
            }
            y += 12f
        }

        if (qrisBitmap != null) {
            val qrSize = 260f
            val left = (width - qrSize) / 2f
            canvas.drawRoundRect(RectF(left - 18f, y - 12f, left + qrSize + 18f, y + qrSize + 18f), 20f, 20f, strokePaint)
            canvas.drawBitmap(qrisBitmap, null, RectF(left, y + 3f, left + qrSize, y + qrSize + 3f), null)
            y += qrSize + 52f
            canvas.drawText("Scan QRIS untuk transfer praktis", width / 2f, y, Paint(itemMetaPaint).apply {
                textAlign = Paint.Align.CENTER
            })
            y += 42f
        }

        // Gentle footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Dicatat rapi di BuKas • 100% Offline & Privat",
            width / 2f,
            height - 102f,
            footerPaint
        )

        return bitmap
    }

    fun renderAndSaveShareUri(
        context: Context,
        contactName: String,
        direction: DebtDirection,
        netAmount: Long,
        totalOriginal: Long,
        items: List<WaItemInput>,
        accounts: List<PaymentAccountDto>,
        includeItems: Boolean,
        includeAccounts: Boolean,
        qrisImagePath: String?
    ): Uri {
        val bmp = renderCardBitmap(
            context = context,
            contactName = contactName,
            direction = direction,
            netAmount = netAmount,
            totalOriginal = totalOriginal,
            items = items,
            accounts = accounts,
            includeItems = includeItems,
            includeAccounts = includeAccounts,
            qrisImagePath = qrisImagePath
        )
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val safeName = contactName.lowercase().replace("[^a-z0-9]".toRegex(), "_").take(20).ifEmpty { "teman" }
        val file = File(dir, "bukas_${safeName}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
