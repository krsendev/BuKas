package com.bukas.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
    onDeleteTransaction: (String) -> Unit,
    onUpdateTransactionDate: (id: String, epochDay: Long) -> Unit = { _, _ -> },
    onManageBudgets: () -> Unit = {},
    onExportPdf: () -> Unit = {},
    onExportCsv: () -> Unit = {}
) {
    val ext = BukasThemeDefaults.colors
    val activeWalletName = cashflow.wallets.firstOrNull { it.id == walletFilter }?.name

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Commanding Dompet & Saldo block (top priority hierarchy)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Dompet & Saldo",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StatusPill(
                            text = "${cashflow.wallets.size}",
                            containerColor = ext.softBg,
                            contentColor = ext.mutedText
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onTransfer,
                            enabled = cashflow.wallets.size >= 2,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ext.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Transfer,
                                contentDescription = "Transfer",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Button(
                            onClick = onAddWallet,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.incomeSoft,
                                contentColor = ext.income
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("+ Dompet", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                GroupedSurface(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Spacer(Modifier.height(16.dp))

                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        RupiahText(
                            amount = cashflow.totalLiquidCash,
                            blurred = blurred,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        cashflow.wallets.forEach { w ->
                            BrandedWalletCard(
                                wallet = w,
                                selected = walletFilter == w.id,
                                blurred = blurred,
                                onClick = { onSelectWalletFilter(if (walletFilter == w.id) null else w.id) },
                                onEdit = { onEditWallet(w) }
                            )
                        }
                    }

                    if (activeWalletName != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.padding(horizontal = 14.dp)) {
                            InputChip(
                                selected = true,
                                onClick = { onSelectWalletFilter(null) },
                                label = { Text(activeWalletName) },
                                trailingIcon = {
                                    Icon(AppIcons.Close, contentDescription = "Hapus filter", modifier = Modifier.size(14.dp))
                                },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                }
            }
        }

        // 2. Ringkasan bulanan + Month switcher
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ringkasan bulanan",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ext.cardBg,
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onChangeMonth(-1) }, modifier = Modifier.size(36.dp)) {
                                Icon(AppIcons.ChevronLeft, contentDescription = "Bulan lalu", modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = Formatters.monthYearId(cashflow.year, cashflow.month),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            IconButton(onClick = { onChangeMonth(1) }, modifier = Modifier.size(36.dp)) {
                                Icon(AppIcons.ChevronRight, contentDescription = "Bulan depan", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                GroupedSurface {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp)
                    ) {
                        MetricColumn("Masuk", cashflow.monthlyIncome, ext.income, blurred, AppIcons.ArrowDownLeft, Modifier.weight(1f))
                        Box(modifier = Modifier.width(1.dp).height(42.dp).align(Alignment.CenterVertically).background(ext.border))
                        MetricColumn("Keluar", cashflow.monthlyExpense, ext.expense, blurred, AppIcons.ArrowUpRight, Modifier.weight(1f))
                        Box(modifier = Modifier.width(1.dp).height(42.dp).align(Alignment.CenterVertically).background(ext.border))
                        MetricColumn(
                            "Selisih",
                            cashflow.monthlyNet,
                            if (cashflow.monthlyNet >= 0) MaterialTheme.colorScheme.onSurface else ext.expense,
                            blurred,
                            null,
                            Modifier.weight(1f)
                        )
                    }

                    if (cashflow.debtInflow > 0L || cashflow.debtOutflow > 0L) {
                        HorizontalDivider(color = ext.border)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Transfer,
                                contentDescription = "Mutasi hutang",
                                tint = ext.info,
                                modifier = Modifier.size(14.dp)
                            )
                            if (blurred) {
                                StatusPill("Mutasi hutang", ext.infoSoft, ext.info)
                            } else {
                                if (cashflow.debtInflow > 0L) {
                                    StatusPill("+${Formatters.rupiahCompact(cashflow.debtInflow)}", ext.incomeSoft, ext.income)
                                }
                                if (cashflow.debtOutflow > 0L) {
                                    StatusPill("-${Formatters.rupiahCompact(cashflow.debtOutflow)}", ext.expenseSoft, ext.expense)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = ext.border)

                    Box(modifier = Modifier.padding(16.dp)) {
                        CategoryDonutChart(
                            categories = cashflow.expenseByCategory,
                            totalExpense = cashflow.monthlyExpense,
                            blurred = blurred
                        )
                    }

                    HorizontalDivider(color = ext.border)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(AppIcons.Target, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                Text("Anggaran", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = "Atur",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable(onClick = onManageBudgets)
                            )
                        }
                        if (cashflow.budgets.isEmpty()) {
                            Text(
                                text = "Belum ada batas kategori",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        } else {
                            cashflow.budgets.forEach { b ->
                                val ratio = if (b.monthlyLimit > 0L) (b.spentAmount.toFloat() / b.monthlyLimit.toFloat()).coerceIn(0f, 1f) else 0f
                                val barColor = when {
                                    b.percentUsed >= 100.0 -> ext.expense
                                    b.percentUsed >= 80.0 -> ext.warning
                                    else -> ext.income
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = b.category,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (blurred) "•••" else "${Formatters.rupiahCompact(b.spentAmount)} / ${Formatters.rupiahCompact(b.monthlyLimit)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = if (b.percentUsed >= 100.0) ext.expense else ext.mutedText
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(ext.softBg)
                                    ) {
                                        if (!blurred && ratio > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(ratio)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(50))
                                                    .background(barColor)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onQuickAdd(QuickIntent.INCOME) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text("+ Pemasukan", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { onQuickAdd(QuickIntent.EXPENSE) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ext.border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ext.cardBg,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text("+ Pengeluaran", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 3. Riwayat transaksi (single clean grouped surface)
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Riwayat transaksi",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onExportPdf,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ext.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("PDF", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        }
                        OutlinedButton(
                            onClick = onExportCsv,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ext.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("CSV", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to "Semua",
                        "EXPENSE" to "Keluar",
                        "INCOME" to "Masuk",
                        "TRANSFER" to "Transfer",
                        "DEBT" to "Hutang"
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
        }

        if (cashflow.transactions.isEmpty()) {
            item {
                EmptyMascotState(title = "Belum ada transaksi")
            }
        } else {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    GroupedSurface {
                        cashflow.transactions.forEachIndexed { idx, tx ->
                            TransactionListRow(
                                tx = tx,
                                blurred = blurred,
                                onDelete = { onDeleteTransaction(tx.id) },
                                onUpdateDate = { newDay -> onUpdateTransactionDate(tx.id, newDay) }
                            )
                            if (idx < cashflow.transactions.lastIndex) {
                                HorizontalDivider(
                                    color = ext.border,
                                    modifier = Modifier.padding(start = 60.dp, end = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricColumn(
    label: String,
    amount: Long,
    valueColor: Color,
    blurred: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = valueColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = BukasThemeDefaults.colors.mutedText
            )
        }
        Spacer(Modifier.height(4.dp))
        RupiahText(
            amount = amount,
            blurred = blurred,
            compact = true,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}

@Composable
private fun TransactionListRow(
    tx: TransactionDto,
    blurred: Boolean,
    onDelete: () -> Unit,
    onUpdateDate: (Long) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    var showDetail by remember { mutableStateOf(false) }

    val walletBrand = IndonesianBrands.resolve(tx.walletName)
    val (accent, prefix) = when (tx.txType) {
        TransactionType.INCOME -> ext.income to "+"
        TransactionType.EXPENSE -> MaterialTheme.colorScheme.onSurface to "-"
        TransactionType.TRANSFER -> ext.mutedText to ""
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDetail = true }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandIconBadge(brand = walletBrand, size = 34.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val meta = if (tx.txType == TransactionType.TRANSFER && tx.toWalletName != null) {
                    "→ ${tx.toWalletName}"
                } else {
                    tx.category
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tx.isDebtRelated) {
                    StatusPill("Hutang", ext.infoSoft, ext.info)
                }
            }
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
            Text(
                text = Formatters.dateShortId(tx.occurredEpochDay),
                style = MaterialTheme.typography.labelSmall,
                color = ext.mutedText
            )
        }
    }

    if (showDetail) {
        var editedDay by remember(tx.id, tx.occurredEpochDay) { mutableLongStateOf(tx.occurredEpochDay) }
        val walletLabel = if (tx.txType == TransactionType.TRANSFER && tx.toWalletName != null) {
            "${tx.walletName} -> ${tx.toWalletName}"
        } else {
            tx.walletName
        }
        AlertDialog(
            onDismissRequest = { showDetail = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = ext.cardBg,
            title = { Text("Detail transaksi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.softBg)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = tx.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        RupiahText(
                            amount = tx.amount,
                            blurred = blurred,
                            prefix = prefix,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                        Text(
                            text = "${tx.category} (${walletLabel})",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                        if (tx.note.isNotBlank()) {
                            Text(
                                text = tx.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                    }

                    TransactionDateField(
                        label = "Tanggal transaksi",
                        epochDay = editedDay,
                        onEpochDayChange = { editedDay = it }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                showDetail = false
                                onDelete()
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = ext.expense)
                        ) {
                            Text("Hapus")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { showDetail = false }) { Text("Tutup") }
                            Button(
                                onClick = {
                                    showDetail = false
                                    if (editedDay != tx.occurredEpochDay) {
                                        onUpdateDate(editedDay)
                                    }
                                },
                                enabled = editedDay != tx.occurredEpochDay,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Simpan", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}
