package com.bukas.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.ui.components.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.time.LocalDate

@Composable
fun DashboardScreen(
    dashboard: DashboardSummaryDto,
    onToggleBlur: () -> Unit,
    onOpenQuickCapture: (String, QuickIntent?) -> Unit,
    onOpenDebtContact: (String) -> Unit,
    onPayDebt: (DebtDto) -> Unit,
    onWaDebt: (DebtDto) -> Unit,
    onOpenNetting: () -> Unit,
    onOpenCashflow: () -> Unit,
    onLoadSampleData: () -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val blurred = dashboard.settings.privacyBlurEnabled
    val today = LocalDate.now().toEpochDay()
    var filter by remember { mutableStateOf("ALL") }

    val filterFn: (DebtDto) -> Boolean = { d ->
        when (filter) {
            "I_OWE" -> d.direction == DebtDirection.I_OWE
            "OWED_TO_ME" -> d.direction == DebtDirection.OWED_TO_ME
            else -> true
        }
    }
    val overdue = dashboard.overdueDebts.filter(filterFn)
    val dueSoon = dashboard.dueSoonDebts.filter(filterFn)
    val active = dashboard.activeDebts.filter(filterFn)
    val isCompletelyEmpty = dashboard.overdueDebts.isEmpty() &&
        dashboard.dueSoonDebts.isEmpty() &&
        dashboard.activeDebts.isEmpty() &&
        dashboard.recentTransactions.isEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: BuKas mascot + Streak + Privacy Blur toggle
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BukasMascotAvatar(size = 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BuKas",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Buku Kas & Hutang • 100% Offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
                if (dashboard.settings.onTimeStreak > 0) {
                    StatusPill(
                        text = "${dashboard.settings.onTimeStreak}x tepat",
                        containerColor = ext.warningSoft,
                        contentColor = ext.warning
                    )
                    Spacer(Modifier.width(6.dp))
                }
                IconButton(
                    onClick = onToggleBlur,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ext.softBg)
                ) {
                    Icon(
                        imageVector = if (blurred) AppIcons.EyeOff else AppIcons.Eye,
                        contentDescription = if (blurred) "Tampilkan nominal" else "Sembunyikan nominal",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Safe-to-Spend Hero Card
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(ext.heroStart, ext.heroEnd)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Uang Aman Dipakai",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                            if (dashboard.nextPaydayEpochDay > 0L) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Gajian: ${Formatters.dateId(dashboard.nextPaydayEpochDay)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        RupiahText(
                            amount = dashboard.safeToSpend,
                            blurred = blurred,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (blurred) {
                                "Saldo dompet dikurangi hutang aktif"
                            } else {
                                "Saldo ${Formatters.rupiahCompact(dashboard.totalLiquidCash)} − Hutang ${Formatters.rupiahCompact(dashboard.totalActiveIOwe)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )

                        Spacer(Modifier.height(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HeroMetricPill(
                                label = "Hutangku",
                                amount = dashboard.totalActiveIOwe,
                                blurred = blurred,
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricPill(
                                label = "Piutang Masuk",
                                amount = dashboard.totalActiveOwedToMe,
                                blurred = blurred,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (dashboard.dueBeforePaydayIOwe > 0L) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (blurred) {
                                    "Ada kewajiban sebelum tanggal gajian"
                                } else {
                                    "Siapkan ${Formatters.rupiah(dashboard.dueBeforePaydayIOwe)} sebelum gajian"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFDE6A6)
                            )
                        }
                    }
                }
            }
        }

        // Monthly cashflow mini strip
        item {
            Card(
                onClick = onOpenCashflow,
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Masuk Bulan Ini", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(AppIcons.ArrowDownLeft, contentDescription = null, tint = ext.income, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            RupiahText(
                                amount = dashboard.monthlyIncome,
                                blurred = blurred,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ext.income
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(ext.border)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Keluar Bulan Ini", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(AppIcons.ArrowUpRight, contentDescription = null, tint = ext.expense, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            RupiahText(
                                amount = dashboard.monthlyExpense,
                                blurred = blurred,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ext.expense
                            )
                        }
                    }
                    Icon(AppIcons.ChevronRight, contentDescription = null, tint = ext.mutedText, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Inline Quick Capture Bar
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenQuickCapture("", null) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ext.incomeSoft)
                    ) {
                        Icon(AppIcons.Spark, contentDescription = null, tint = ext.income, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Catat cepat 1 kalimat...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "cth: \"kopi 28rb qris\" atau \"ditalangin Raka 45rb\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText
                        )
                    }
                    Icon(
                        AppIcons.Mic,
                        contentDescription = "Input suara",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Smart Nudges (Mutual Offset / Micro-debt / Payday)
        if (dashboard.nudges.isNotEmpty()) {
            items(dashboard.nudges.take(2)) { nudge ->
                val isOffset = nudge.kind == "MUTUAL_OFFSET"
                val bg = if (isOffset) ext.warningSoft else ext.infoSoft
                val fg = if (isOffset) ext.warning else ext.info
                Card(
                    onClick = {
                        when {
                            isOffset -> onOpenNetting()
                            nudge.contactId != null -> onOpenDebtContact(nudge.contactId)
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = bg),
                    border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(nudge.title, style = MaterialTheme.typography.titleSmall, color = fg)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (blurred) "Ketuk untuk lihat detail & aksi cepat" else nudge.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(AppIcons.ChevronRight, contentDescription = null, tint = fg)
                    }
                }
            }
        }

        if (isCompletelyEmpty) {
            item {
                EmptyMascotState(
                    title = "Halo! Aku BuKas, teman rapiin uangmu",
                    subtitle = "Belum ada catatan nih. Mulai ketik 1 kalimat di atas, atau muat data contoh dulu biar langsung lihat semua fitur!",
                    action = {
                        Button(
                            onClick = onLoadSampleData,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Muat Data Contoh", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        } else {
            // Radar Urgensi header + filters
            item {
                SectionHeader(
                    title = "Radar Jatuh Tempo",
                    subtitle = "Diurutkan dari yang paling mendesak"
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "Semua", "I_OWE" to "Hutangku", "OWED_TO_ME" to "Piutang").forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            if (overdue.isNotEmpty()) {
                item {
                    Text(
                        "LEWAT JATUH TEMPO (${overdue.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.expense,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(overdue, key = { "ov_${it.id}" }) { debt ->
                    DebtCardItem(
                        debt = debt,
                        blurred = blurred,
                        todayEpochDay = today,
                        onClick = { onOpenDebtContact(debt.contactId) },
                        onPayClick = { onPayDebt(debt) },
                        onWaClick = { onWaDebt(debt) }
                    )
                }
            }

            if (dueSoon.isNotEmpty()) {
                item {
                    Text(
                        "SEGERA JATUH TEMPO ≤ 3 HARI (${dueSoon.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.warning,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(dueSoon, key = { "ds_${it.id}" }) { debt ->
                    DebtCardItem(
                        debt = debt,
                        blurred = blurred,
                        todayEpochDay = today,
                        onClick = { onOpenDebtContact(debt.contactId) },
                        onPayClick = { onPayDebt(debt) },
                        onWaClick = { onWaDebt(debt) }
                    )
                }
            }

            if (active.isNotEmpty()) {
                item {
                    Text(
                        "CATATAN AKTIF (${active.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(active, key = { "ac_${it.id}" }) { debt ->
                    DebtCardItem(
                        debt = debt,
                        blurred = blurred,
                        todayEpochDay = today,
                        onClick = { onOpenDebtContact(debt.contactId) },
                        onPayClick = { onPayDebt(debt) },
                        onWaClick = { onWaDebt(debt) }
                    )
                }
            }

            if (overdue.isEmpty() && dueSoon.isEmpty() && active.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ext.incomeSoft),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Semua beres untuk filter ini! Nggak ada hutang atau piutang aktif.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.income,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    amount: Long,
    blurred: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f)
        )
        Spacer(Modifier.height(2.dp))
        RupiahText(
            amount = amount,
            blurred = blurred,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
    }
}
