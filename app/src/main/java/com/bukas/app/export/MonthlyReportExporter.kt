package com.bukas.app.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.bukas.app.core.*
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

object MonthlyReportExporter {

    private fun safeCsvCell(raw: String): String {
        val trimmed = raw.replace("\r", " ").replace("\n", " ")
        val neutralized = if (trimmed.isNotEmpty() && trimmed[0] in charArrayOf('=', '+', '-', '@', '\t')) {
            "'$trimmed"
        } else {
            trimmed
        }
        return "\"${neutralized.replace("\"", "\"\"")}\""
    }

    fun exportCsvToUri(
        context: Context,
        uri: Uri,
        cashflow: CashflowSummaryDto
    ) {
        val out = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Tidak bisa membuka lokasi penyimpanan CSV")
        out.use { stream ->
            // UTF-8 BOM so Excel/Spreadsheet reads characters properly
            stream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            OutputStreamWriter(stream, StandardCharsets.UTF_8).use { writer ->
                writer.write("Tanggal,Jenis,Judul,Kategori,Dompet,Nominal,Catatan\n")
                cashflow.transactions.forEach { tx ->
                    val cols = listOf(
                        safeCsvCell(Formatters.dateId(tx.occurredEpochDay)),
                        safeCsvCell(tx.txType.label),
                        safeCsvCell(tx.title),
                        safeCsvCell(tx.category),
                        safeCsvCell(tx.walletName),
                        tx.amount.toString(),
                        safeCsvCell(tx.note)
                    )
                    writer.write(cols.joinToString(",") + "\n")
                }
                writer.flush()
            }
        }
    }

    fun exportPdfToUri(
        context: Context,
        uri: Uri,
        dashboard: DashboardSummaryDto,
        cashflow: CashflowSummaryDto,
        installments: InstallmentsSummaryDto,
        recurring: RecurringBillsSummaryDto
    ) {
        val pageW = 595 // A4 pt
        val pageH = 842
        val margin = 36f
        val contentW = pageW - margin * 2f

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas: Canvas = page.canvas
        var y = 36f

        val emerald = Color.parseColor("#0B5442")
        val emeraldLight = Color.parseColor("#E6F4F0")
        val ink = Color.parseColor("#111827")
        val muted = Color.parseColor("#667085")
        val border = Color.parseColor("#E4E7EC")
        val danger = Color.parseColor("#D92D20")
        val success = Color.parseColor("#0D7A5F")

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = border
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val h2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val smallMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 9f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageH - 42f) {
                // footer on current page
                smallMutedPaint.textAlign = Paint.Align.CENTER
                canvas.drawText("BuKas - Laporan Bulanan (Hal. $pageNum)", pageW / 2f, pageH - 20f, smallMutedPaint)
                smallMutedPaint.textAlign = Paint.Align.LEFT
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                canvas = page.canvas
                y = 40f
            }
        }

        // Header banner
        fillPaint.color = emerald
        canvas.drawRoundRect(RectF(margin, y, margin + contentW, y + 66f), 12f, 12f, fillPaint)
        canvas.drawText("BuKas", margin + 18f, y + 29f, titlePaint)
        val subHeader = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCF0E4")
            textSize = 11f
        }
        canvas.drawText(
            "Laporan Keuangan ${Formatters.monthYearId(cashflow.year, cashflow.month)}",
            margin + 18f,
            y + 49f,
            subHeader
        )
        subHeader.textAlign = Paint.Align.RIGHT
        canvas.drawText("Offline & Privat", margin + contentW - 18f, y + 39f, subHeader)
        y += 84f

        // 4 KPI summary boxes
        val boxGap = 8f
        val boxW = (contentW - boxGap * 3f) / 4f
        val kpis = listOf(
            Triple("Saldo Dompet", Formatters.rupiah(cashflow.totalLiquidCash), ink),
            Triple("Uang Aman", Formatters.rupiah(dashboard.safeToSpend), success),
            Triple("Pemasukan", Formatters.rupiah(cashflow.monthlyIncome), success),
            Triple("Pengeluaran", Formatters.rupiah(cashflow.monthlyExpense), danger)
        )
        kpis.forEachIndexed { i, (label, value, color) ->
            val bx = margin + i * (boxW + boxGap)
            fillPaint.color = if (i == 1) emeraldLight else Color.parseColor("#F5F6F8")
            canvas.drawRoundRect(RectF(bx, y, bx + boxW, y + 50f), 8f, 8f, fillPaint)
            canvas.drawText(label, bx + 10f, y + 18f, smallMutedPaint)
            val valPaint = Paint(boldBodyPaint).apply {
                this.color = color
                textSize = 10.5f
            }
            canvas.drawText(value, bx + 10f, y + 37f, valPaint)
        }
        y += 68f

        // Category breakdown & Budgets
        if (cashflow.budgets.isNotEmpty() || cashflow.expenseByCategory.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawText("Pengeluaran & Anggaran per Kategori", margin, y, h2Paint)
            y += 14f
            if (cashflow.budgets.isNotEmpty()) {
                cashflow.budgets.forEach { b ->
                    ensureSpace(22f)
                    canvas.drawText(b.category, margin, y + 10f, boldBodyPaint)
                    val pctText = "${Formatters.rupiah(b.spentAmount)} / ${Formatters.rupiah(b.monthlyLimit)} (${b.percentUsed.toInt()}%)"
                    val pRight = Paint(bodyPaint).apply {
                        textAlign = Paint.Align.RIGHT
                        color = if (b.percentUsed >= 100.0) danger else ink
                    }
                    canvas.drawText(pctText, margin + contentW, y + 10f, pRight)
                    y += 19f
                }
            } else {
                cashflow.expenseByCategory.take(6).forEach { c ->
                    ensureSpace(20f)
                    canvas.drawText(c.category, margin, y + 10f, bodyPaint)
                    val pRight = Paint(boldBodyPaint).apply { textAlign = Paint.Align.RIGHT }
                    canvas.drawText("${Formatters.rupiah(c.amount)} (${c.percent.toInt()}%)", margin + contentW, y + 10f, pRight)
                    y += 17f
                }
            }
            y += 12f
        }

        // Active Installments
        if (installments.activePlans.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawText("Cicilan Aktif (${installments.activeCount})", margin, y, h2Paint)
            y += 14f
            installments.activePlans.forEach { plan ->
                ensureSpace(20f)
                canvas.drawText("${plan.providerName} - ${plan.title} (${plan.paidCount}/${plan.tenorMonths})", margin, y + 10f, bodyPaint)
                val pRight = Paint(boldBodyPaint).apply { textAlign = Paint.Align.RIGHT }
                canvas.drawText("Sisa ${Formatters.rupiah(plan.remainingAmount)}", margin + contentW, y + 10f, pRight)
                y += 17f
            }
            y += 12f
        }

        // Recurring Bills
        if (recurring.bills.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawText("Tagihan Rutin (${recurring.activeCount})", margin, y, h2Paint)
            y += 14f
            recurring.bills.filter { it.isActive }.forEach { b ->
                ensureSpace(20f)
                val statusLabel = if (b.isPaidThisMonth) "Lunas" else "Belum bayar"
                canvas.drawText("${b.title} (Tgl ${b.dueDayOfMonth})", margin, y + 10f, bodyPaint)
                val pRight = Paint(boldBodyPaint).apply {
                    textAlign = Paint.Align.RIGHT
                    color = if (b.isPaidThisMonth) success else danger
                }
                canvas.drawText("${Formatters.rupiah(b.amount)}  [$statusLabel]", margin + contentW, y + 10f, pRight)
                y += 17f
            }
            y += 12f
        }

        // Active Debts & Receivables
        val allDebts = dashboard.overdueDebts + dashboard.dueSoonDebts + dashboard.activeDebts
        if (allDebts.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawText("Hutang & Piutang Aktif (${allDebts.size})", margin, y, h2Paint)
            y += 14f
            allDebts.take(20).forEach { d ->
                ensureSpace(20f)
                val dir = if (d.direction == DebtDirection.I_OWE) "Hutang" else "Piutang"
                canvas.drawText("$dir: ${d.contactName} - ${d.title}", margin, y + 10f, bodyPaint)
                val pRight = Paint(boldBodyPaint).apply {
                    textAlign = Paint.Align.RIGHT
                    color = if (d.direction == DebtDirection.I_OWE) danger else success
                }
                canvas.drawText(Formatters.rupiah(d.remainingAmount), margin + contentW, y + 10f, pRight)
                y += 17f
            }
            y += 12f
        }

        // Transactions table
        ensureSpace(44f)
        canvas.drawText("Riwayat Transaksi (${cashflow.transactions.size})", margin, y, h2Paint)
        y += 14f
        fillPaint.color = Color.parseColor("#F5F6F8")
        canvas.drawRect(RectF(margin, y, margin + contentW, y + 20f), fillPaint)
        canvas.drawText("Tanggal", margin + 6f, y + 13f, boldBodyPaint)
        canvas.drawText("Judul", margin + 84f, y + 13f, boldBodyPaint)
        canvas.drawText("Dompet", margin + 320f, y + 13f, boldBodyPaint)
        val amtHdr = Paint(boldBodyPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Nominal", margin + contentW - 6f, y + 13f, amtHdr)
        y += 22f

        cashflow.transactions.forEach { tx ->
            ensureSpace(20f)
            canvas.drawText(Formatters.dateShortId(tx.occurredEpochDay), margin + 6f, y + 12f, smallMutedPaint)
            val titleClipped = if (tx.title.length > 36) tx.title.take(35) + "..." else tx.title
            canvas.drawText(titleClipped, margin + 84f, y + 12f, bodyPaint)
            canvas.drawText(tx.walletName, margin + 320f, y + 12f, smallMutedPaint)
            val prefix = when (tx.txType) {
                TransactionType.INCOME -> "+"
                TransactionType.EXPENSE -> "-"
                TransactionType.TRANSFER -> ""
            }
            val valP = Paint(boldBodyPaint).apply {
                textAlign = Paint.Align.RIGHT
                color = when (tx.txType) {
                    TransactionType.INCOME -> success
                    TransactionType.EXPENSE -> ink
                    TransactionType.TRANSFER -> muted
                }
            }
            canvas.drawText("$prefix${Formatters.rupiah(tx.amount)}", margin + contentW - 6f, y + 12f, valP)
            canvas.drawLine(margin, y + 17f, margin + contentW, y + 17f, strokePaint)
            y += 19f
        }

        // Last page footer
        smallMutedPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("BuKas - Laporan Bulanan (Hal. $pageNum)", pageW / 2f, pageH - 20f, smallMutedPaint)
        doc.finishPage(page)

        val out = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Tidak bisa membuka lokasi penyimpanan PDF")
        out.use { stream ->
            doc.writeTo(stream)
        }
        doc.close()
    }
}
