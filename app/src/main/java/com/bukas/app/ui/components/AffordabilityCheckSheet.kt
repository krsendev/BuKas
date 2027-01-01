package com.bukas.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bukas.app.core.DashboardSummaryDto
import com.bukas.app.core.Formatters
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AffordabilityCheckSheet(
    dashboard: DashboardSummaryDto,
    onDismiss: () -> Unit,
    onProceedCashExpense: (title: String, amount: Long) -> Unit,
    onProceedInstallment: (title: String, monthlyAmount: Long, tenorMonths: Int) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    var mode by remember { mutableStateOf("CASH") } // CASH | INSTALLMENT
    var itemName by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var tenorMonths by remember { mutableIntStateOf(6) }
    var monthlyInterestPct by remember { mutableDoubleStateOf(0.0) }

    val price = priceText.toLongOrNull() ?: 0L
    val today = LocalDate.now().toEpochDay()
    val daysToPayday = (dashboard.nextPaydayEpochDay - today).coerceAtLeast(1L)
    val safeBefore = dashboard.safeToSpend
    val monthlyIncome = dashboard.monthlyIncome
    val existingMonthlyCommit = (dashboard.dueBeforePaydayInstallments + dashboard.totalMonthlyRecurring).coerceAtLeast(0L)

    // Cash simulation
    val safeAfterCash = safeBefore - price
    val dailySafeAfter = (safeAfterCash.coerceAtLeast(0L)) / daysToPayday
    val monthlySurplus = (monthlyIncome - dashboard.monthlyExpense).coerceAtLeast(0L)
    val savingMonthsNeeded = if (price > safeBefore && monthlySurplus > 0L) {
        ceil((price - safeBefore.coerceAtLeast(0L)).toDouble() / monthlySurplus.toDouble()).toInt()
    } else 0

    // Installment simulation (flat monthly interest common in ID PayLater)
    val totalInterest = (price * (monthlyInterestPct / 100.0) * tenorMonths).roundToLong()
    val totalInstallmentPay = price + totalInterest
    val newMonthlyTerm = if (tenorMonths > 0) (totalInstallmentPay + tenorMonths - 1L) / tenorMonths else 0L
    val combinedMonthlyCommit = existingMonthlyCommit + newMonthlyTerm
    val ratioPct = if (monthlyIncome > 0L) (combinedMonthlyCommit.toDouble() / monthlyIncome.toDouble() * 100.0) else -1.0

    // Verdict computation
    data class Verdict(val label: String, val reason: String, val fg: Color, val bg: Color)
    val verdict: Verdict? = if (price <= 0L) null else if (mode == "CASH") {
        when {
            safeAfterCash < 0L -> Verdict(
                "Tahan dulu",
                if (savingMonthsNeeded > 0) "Kurang ${Formatters.rupiahCompact(-safeAfterCash)} dari uang aman (nabung ~$savingMonthsNeeded bln)"
                else "Melebihi uang aman sebesar ${Formatters.rupiahCompact(-safeAfterCash)}",
                ext.expense,
                ext.expenseSoft
            )
            dailySafeAfter < 50_000L -> Verdict(
                "Pertimbangkan",
                "Sisa harian tinggal ${Formatters.rupiahCompact(dailySafeAfter)} sampai gajian",
                ext.warning,
                ext.warningSoft
            )
            else -> Verdict(
                "Aman",
                "Sisa harian masih ${Formatters.rupiahCompact(dailySafeAfter)} sampai gajian",
                ext.income,
                ext.incomeSoft
            )
        }
    } else {
        when {
            ratioPct < 0.0 -> {
                if (newMonthlyTerm > safeBefore) Verdict(
                    "Tahan dulu",
                    "Cicilan bulanan melebihi uang aman saat ini",
                    ext.expense,
                    ext.expenseSoft
                ) else Verdict(
                    "Pertimbangkan",
                    "Catat pemasukan agar rasio beban bisa dihitung akurat",
                    ext.warning,
                    ext.warningSoft
                )
            }
            ratioPct > 35.0 || newMonthlyTerm > safeBefore -> Verdict(
                "Tahan dulu",
                "Beban bulanan mencapai ${ratioPct.toInt()}% dari pemasukan (ideal < 30%)",
                ext.expense,
                ext.expenseSoft
            )
            ratioPct > 20.0 -> Verdict(
                "Pertimbangkan",
                "Beban bulanan naik ke ${ratioPct.toInt()}% dari pemasukan",
                ext.warning,
                ext.warningSoft
            )
            else -> Verdict(
                "Aman",
                "Beban bulanan ${ratioPct.toInt()}% dari pemasukan, masih longgar",
                ext.income,
                ext.incomeSoft
            )
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ext.cardBg,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Cek aman beli",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Mode segmented control: Beli Tunai vs Ambil Cicilan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ext.softBg)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("CASH" to "Beli Tunai", "INSTALLMENT" to "Ambil Cicilan").forEach { (key, label) ->
                    val selected = mode == key
                    Surface(
                        onClick = { mode = key },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) ext.cardBg else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, ext.border) else null,
                        modifier = Modifier.weight(1f).height(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onSurface else ext.mutedText
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = itemName,
                onValueChange = { itemName = it },
                label = { Text("Barang / rencana (opsional)") },
                placeholder = { Text("Sepatu, HP baru, servis motor...") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it.filter { c -> c.isDigit() } },
                label = { Text("Harga barang (Rp)") },
                visualTransformation = RupiahVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (mode == "INSTALLMENT") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tenor", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 6, 12, 24).forEach { m ->
                            FilterChip(
                                selected = tenorMonths == m,
                                onClick = { tenorMonths = m },
                                label = { Text("${m}x") },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Estimasi bunga flat / bulan", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0.0 to "0%", 1.5 to "1,5%", 2.6 to "2,6%", 3.0 to "3%").forEach { (rate, lbl) ->
                            FilterChip(
                                selected = monthlyInterestPct == rate,
                                onClick = { monthlyInterestPct = rate },
                                label = { Text(lbl) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }
            }

            if (verdict != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = verdict.bg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = verdict.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = verdict.fg
                        )
                        Text(
                            text = verdict.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = verdict.fg.copy(alpha = 0.9f)
                        )
                    }
                }

                // Impact summary card
                GroupedSurface {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (mode == "CASH") {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Uang aman sekarang", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                    RupiahText(safeBefore, false, MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), MaterialTheme.colorScheme.onSurface, compact = true)
                                }
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text("Setelah beli", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                    RupiahText(safeAfterCash, false, MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), if (safeAfterCash < 0L) ext.expense else ext.income, compact = true)
                                }
                            }
                            val stayRatio = if (safeBefore > 0L) (safeAfterCash.coerceAtLeast(0L).toFloat() / safeBefore.toFloat()).coerceIn(0f, 1f) else 0f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(ext.softBg)
                            ) {
                                if (stayRatio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(stayRatio)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(verdict.fg)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Batas harian (${daysToPayday} hari)", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                RupiahText(dailySafeAfter, false, MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), MaterialTheme.colorScheme.onSurface, compact = true)
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Cicilan / bulan", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                    RupiahText(newMonthlyTerm, false, MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), MaterialTheme.colorScheme.onSurface, compact = true)
                                }
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text("Total bunga", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                    RupiahText(totalInterest, false, MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), if (totalInterest > 0L) ext.warning else ext.income, compact = true)
                                }
                            }
                            if (monthlyIncome > 0L) {
                                val oldShare = (existingMonthlyCommit.toFloat() / monthlyIncome.toFloat()).coerceIn(0f, 1f)
                                val newShare = (newMonthlyTerm.toFloat() / monthlyIncome.toFloat()).coerceIn(0f, (1f - oldShare).coerceAtLeast(0f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(ext.softBg)
                                ) {
                                    if (oldShare > 0f) {
                                        Box(Modifier.weight(oldShare).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
                                    }
                                    if (newShare > 0f) {
                                        Box(Modifier.weight(newShare).fillMaxHeight().background(verdict.fg))
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Total komitmen/bln", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                    Text(
                                        "${Formatters.rupiahCompact(combinedMonthlyCommit)} (${ratioPct.toInt()}%)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                        color = verdict.fg
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total dibayar (${tenorMonths}x)", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                RupiahText(totalInstallmentPay, false, MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), MaterialTheme.colorScheme.onSurface, compact = true)
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        if (mode == "CASH") {
                            onProceedCashExpense(itemName.trim(), price)
                        } else {
                            onProceedInstallment(itemName.trim(), newMonthlyTerm, tenorMonths)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        if (mode == "CASH") "Catat pengeluaran" else "Lanjut catat cicilan",
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    text = "Masukkan harga barang untuk melihat dampaknya ke uang aman dan beban bulanan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
            }
        }
    }
}
