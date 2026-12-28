package com.bukas.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.ui.components.*
import com.bukas.app.ui.theme.BukasThemeDefaults

@Composable
fun CashflowScreen(
    cashflow: CashflowSummaryDto,
    blurred: Boolean,
    walletFilter: String?,
    typeFilter: String,
    onChangeMonth: (Int) -> Unit,
    onSelectWalletFilter: (String?) -> Unit,
    onSelectTypeFilter: (String) -> Unit,
    onAddWallet: () -> Unit,
    onEditWallet: (WalletDto) -> Unit,
    onTransfer: () -> Unit,
    onQuickAdd: (QuickIntent) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val ext = BukasThemeDefaults.colors

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Month switcher
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("Arus Kas", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Dompet & mutasi sadar-hutang",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ext.softBg)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(onClick = { onChangeMonth(-1) }, modifier = Modifier.size(32.dp)) {
                        Icon(AppIcons.ChevronLeft, contentDescription = "Bulan lalu", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = Formatters.monthYearId(cashflow.year, cashflow.month),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(onClick = { onChangeMonth(1) }, modifier = Modifier.size(32.dp)) {
                        Icon(AppIcons.ChevronRight, contentDescription = "Bulan depan", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Wallets carousel
        item {
            SectionHeader(
                title = "Dompet & Saldo",
                subtitle = if (blurred) "Total disensor" else "Total ${Formatters.rupiah(cashflow.totalLiquidCash)}",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onTransfer, enabled = cashflow.wallets.size >= 2) {
                            Text("Transfer")
                        }
                        TextButton(onClick = onAddWallet) {
                            Text("+ Dompet")
                        }
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                cashflow.wallets.forEach { w ->
                    val selected = walletFilter == w.id
                    val accent = Color(Formatters.parseColorSafe(w.colorHex))
                    Card(
                        onClick = { onSelectWalletFilter(if (selected) null else w.id) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) accent.copy(alpha = 0.14f) else ext.cardBg
                        ),
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else ext.border),
                        modifier = Modifier.width(156.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                StatusPill(w.walletType.label, accent.copy(alpha = 0.14f), accent)
                                TextButton(
                                    onClick = { onEditWallet(w) },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.height(22.dp)
                                ) {
                                    Text("Edit", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(w.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            RupiahText(
                                amount = w.currentBalance,
                                blurred = blurred,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Pure Cashflow summary + chart
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SummaryBox("Pemasukan", cashflow.monthlyIncome, ext.income, ext.incomeSoft, blurred, Modifier.weight(1f))
                        SummaryBox("Pengeluaran", cashflow.monthlyExpense, ext.expense, ext.expenseSoft, blurred, Modifier.weight(1f))
                        SummaryBox(
                            "Selisih",
                            cashflow.monthlyNet,
                            if (cashflow.monthlyNet >= 0) ext.income else ext.expense,
                            ext.softBg,
                            blurred,
                            Modifier.weight(1f)
                        )
                    }
                    if (cashflow.debtInflow > 0L || cashflow.debtOutflow > 0L) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ext.infoSoft)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (blurred) {
                                    "Mutasi hutang/talangan dipisah dari grafik jajan"
                                } else {
                                    "Mutasi hutang terpisah: Masuk ${Formatters.rupiahCompact(cashflow.debtInflow)} • Keluar ${Formatters.rupiahCompact(cashflow.debtOutflow)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.info
                            )
                        }
                    }
                    HorizontalDivider(color = ext.border)
                    Text("Komposisi Pengeluaran Murni", style = MaterialTheme.typography.titleSmall)
                    CategoryDonutChart(
                        categories = cashflow.expenseByCategory,
                        totalExpense = cashflow.monthlyExpense,
                        blurred = blurred
                    )
                }
            }
        }

        // Quick action buttons
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onQuickAdd(QuickIntent.INCOME) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.income),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("+ Pemasukan", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { onQuickAdd(QuickIntent.EXPENSE) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.expense),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("+ Pengeluaran", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Filters & Transaction list
        item {
            SectionHeader(title = "Riwayat Transaksi")
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "ALL" to "Semua",
                    "EXPENSE" to "Keluar",
                    "INCOME" to "Masuk",
                    "TRANSFER" to "Transfer",
                    "DEBT" to "Mutasi Hutang"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = typeFilter == key,
                        onClick = { onSelectTypeFilter(key) },
                        label = { Text(label) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }

        if (cashflow.transactions.isEmpty()) {
            item {
                EmptyMascotState(
                    title = "Belum ada transaksi bulan ini",
                    subtitle = "Catat pemasukan atau pengeluaran pertamamu supaya saldo dompet selalu akurat!"
                )
            }
        } else {
            items(cashflow.transactions, key = { it.id }) { tx ->
                TransactionRow(tx = tx, blurred = blurred, onDelete = { onDeleteTransaction(tx.id) })
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun SummaryBox(
    label: String,
    amount: Long,
    accent: Color,
    bg: Color,
    blurred: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
        Spacer(Modifier.height(4.dp))
        RupiahText(
            amount = amount,
            blurred = blurred,
            compact = true,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}

@Composable
private fun TransactionRow(
    tx: TransactionDto,
    blurred: Boolean,
    onDelete: () -> Unit
) {
    val ext = BukasThemeDefaults.colors
    var confirmDelete by remember { mutableStateOf(false) }

    val (icon, accent, bg, prefix) = when (tx.txType) {
        TransactionType.INCOME -> Quad(AppIcons.ArrowDownLeft, ext.income, ext.incomeSoft, "+")
        TransactionType.EXPENSE -> Quad(AppIcons.ArrowUpRight, ext.expense, ext.expenseSoft, "-")
        TransactionType.TRANSFER -> Quad(AppIcons.Debt, ext.info, ext.infoSoft, "")
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardBg),
        border = BorderStroke(1.dp, ext.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(bg)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val sub = if (tx.txType == TransactionType.TRANSFER && tx.toWalletName != null) {
                        "${tx.walletName} → ${tx.toWalletName}"
                    } else {
                        "${tx.category} • ${tx.walletName}"
                    }
                    Text(sub, style = MaterialTheme.typography.labelSmall, color = ext.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (tx.isDebtRelated) {
                        StatusPill("Hutang", ext.infoSoft, ext.info)
                    }
                }
                Text(Formatters.dateId(tx.occurredEpochDay), style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                RupiahText(
                    amount = tx.amount,
                    blurred = blurred,
                    prefix = prefix,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
                IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(26.dp)) {
                    Icon(AppIcons.Delete, contentDescription = "Hapus", tint = ext.mutedText, modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus transaksi ini?") },
            text = { Text("${tx.title} (${Formatters.rupiah(tx.amount)}) akan dihapus dari riwayat.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.expense)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } }
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
