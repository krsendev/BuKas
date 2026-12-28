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
import com.bukas.app.ui.components.IndonesianBrands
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
        val pad = 64f
        val innerPad = 56f
        val cardLeft = pad
        val cardRight = width - pad
        val contentLeft = cardLeft + innerPad
        val contentRight = cardRight - innerPad

        val visibleItems = if (includeItems) items.take(8) else emptyList()
        val visibleAccounts = if (includeAccounts) accounts.take(4) else emptyList()
        val qrisBitmap = if (includeAccounts && !qrisImagePath.isNullOrBlank()) {
            Formatters.decodeSafeAppImage(context, qrisImagePath, maxDim = 768)
        } else null

        var estHeight = 580f
        if (visibleItems.isNotEmpty()) estHeight += 80f + visibleItems.size * 76f
        if (visibleAccounts.isNotEmpty()) estHeight += 90f + visibleAccounts.size * 86f
        if (qrisBitmap != null) estHeight += 360f
        estHeight += 210f
        val height = estHeight.toInt().coerceAtLeast(1020)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgCanvas = Color.parseColor("#F5F6F8")
        val cardWhite = Color.WHITE
        val ink = Color.parseColor("#111827")
        val muted = Color.parseColor("#667085")
        val border = Color.parseColor("#E4E7EC")
        val accent = if (direction == DebtDirection.OWED_TO_ME) {
            Color.parseColor("#0D7A5F")
        } else {
            Color.parseColor("#D92D20")
        }
        val accentSoft = if (direction == DebtDirection.OWED_TO_ME) {
            Color.parseColor("#E6F4F0")
        } else {
            Color.parseColor("#FEF3F2")
        }

        canvas.drawColor(bgCanvas)

        val cardRect = RectF(cardLeft, 56f, cardRight, height - 56f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardWhite }
        canvas.drawRoundRect(cardRect, 36f, 36f, cardPaint)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, strokePaint)

        var y = 112f

        val mascot = BitmapFactory.decodeResource(context.resources, R.drawable.mascot_bukas)
        if (mascot != null) {
            val badgeSize = 96f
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
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 25f
        }
        canvas.drawText("BuKas", contentLeft + 122f, y + 42f, brandPaint)
        canvas.drawText("Buku Kas & Hutang", contentLeft + 122f, y + 78f, subBrandPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 25f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(Formatters.dateId(LocalDate.now().toEpochDay()), contentRight, y + 54f, datePaint)

        y += 148f

        val statusLabel = if (direction == DebtDirection.OWED_TO_ME) "Ringkasan piutang" else "Ringkasan hutang"
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillWidth = pillTextPaint.measureText(statusLabel) + 48f
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentSoft }
        canvas.drawRoundRect(RectF(contentLeft, y, contentLeft + pillWidth, y + 52f), 26f, 26f, pillPaint)
        canvas.drawText(statusLabel, contentLeft + 24f, y + 35f, pillTextPaint)
        y += 96f

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 28f
        }
        canvas.drawText(
            if (direction == DebtDirection.OWED_TO_ME) "Catatan untuk $contactName" else "Catatan ke $contactName",
            contentLeft,
            y,
            labelPaint
        )
        y += 86f

        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 84f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(Formatters.rupiah(netAmount), contentLeft, y, amountPaint)
        y += 40f

        if (totalOriginal > netAmount && totalOriginal > 0) {
            val paid = (totalOriginal - netAmount).coerceAtLeast(0L)
            val ratio = (paid.toFloat() / totalOriginal.toFloat()).coerceIn(0f, 1f)
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#ECEEF2") }
            canvas.drawRoundRect(RectF(contentLeft, y, contentRight, y + 18f), 9f, 9f, trackPaint)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            canvas.drawRoundRect(
                RectF(contentLeft, y, contentLeft + (contentRight - contentLeft) * ratio, y + 18f),
                9f,
                9f,
                fillPaint
            )
            y += 48f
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

        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border
            strokeWidth = 2f
        }
        y += 20f
        canvas.drawLine(contentLeft, y, contentRight, y, divPaint)
        y += 52f

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 25f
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
            canvas.drawText("Rincian catatan", contentLeft, y, sectionPaint)
            y += 48f
            for (item in visibleItems) {
                val titleText = if (item.title.length > 26) item.title.take(25) + "…" else item.title
                canvas.drawText(titleText, contentLeft, y, itemTitlePaint)
                canvas.drawText(Formatters.rupiah(item.remainingAmount), contentRight, y, itemAmtPaint)
                if (!item.dueDateLabel.isNullOrBlank()) {
                    y += 30f
                    canvas.drawText("Tenggat ${item.dueDateLabel}", contentLeft, y, itemMetaPaint)
                    y += 42f
                } else {
                    y += 60f
                }
            }
            y += 10f
            canvas.drawLine(contentLeft, y, contentRight, y, divPaint)
            y += 50f
        }

        if (visibleAccounts.isNotEmpty()) {
            canvas.drawText("Info pembayaran", contentLeft, y, sectionPaint)
            y += 40f
            for (acc in visibleAccounts) {
                val brand = IndonesianBrands.resolve(acc.bankName)
                val logoBmp = brand.logoRes?.let { resId ->
                    try { BitmapFactory.decodeResource(context.resources, resId) } catch (_: Exception) { null }
                }
                var textX = contentLeft
                if (logoBmp != null) {
                    val boxW = 112f
                    val boxH = 54f
                    val boxRect = RectF(contentLeft, y, contentLeft + boxW, y + boxH)
                    canvas.drawRoundRect(boxRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
                    canvas.drawRoundRect(boxRect, 10f, 10f, strokePaint)
                    val maxW = boxW - 18f
                    val maxH = boxH - 14f
                    val ratio = minOf(maxW / logoBmp.width.toFloat(), maxH / logoBmp.height.toFloat())
                    val dw = logoBmp.width * ratio
                    val dh = logoBmp.height * ratio
                    val lx = contentLeft + (boxW - dw) / 2f
                    val ly = y + (boxH - dh) / 2f
                    canvas.drawBitmap(logoBmp, null, RectF(lx, ly, lx + dw, ly + dh), null)
                    textX = contentLeft + boxW + 22f
                }
                canvas.drawText(
                    acc.accountNumber,
                    textX,
                    y + 30f,
                    Paint(itemTitlePaint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
                )
                val sub = if (acc.accountHolder.isNotBlank()) "${acc.bankName}, a.n. ${acc.accountHolder}" else acc.bankName
                canvas.drawText(sub, textX, y + 58f, itemMetaPaint)
                y += 84f
            }
            y += 8f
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
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Dicatat dengan BuKas",
            width / 2f,
            height - 92f,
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
        // Cleanup stale exported cards so sensitive debt images don't accumulate in cache
        val cutoffMs = System.currentTimeMillis() - 3_600_000L
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.lastModified() < cutoffMs) {
                f.delete()
            }
        }
        dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }?.drop(2)?.forEach { it.delete() }
        val safeName = contactName.lowercase().replace("[^a-z0-9]".toRegex(), "_").take(20).ifEmpty { "teman" }
        val file = File(dir, "bukas_${safeName}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
