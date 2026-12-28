package com.bukas.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Clean header (no middle dots, no tech tagline)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BukasMascotAvatar(size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "BuKas",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                if (dashboard.settings.onTimeStreak > 0) {
                    StatusPill(
                        text = "${dashboard.settings.onTimeStreak}x tepat waktu",
                        containerColor = ext.incomeSoft,
                        contentColor = ext.income
                    )
                    Spacer(Modifier.width(6.dp))
                }
                IconButton(
                    onClick = onToggleBlur,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ext.cardBg)
                ) {
                    Icon(
                        imageVector = if (blurred) AppIcons.EyeOff else AppIcons.Eye,
                        contentDescription = if (blurred) "Tampilkan nominal" else "Sembunyikan nominal",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Solid editorial emerald Hero Card (no gradient wash, no nested glass boxes)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ext.heroSolid,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Uang aman dipakai",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.84f)
                        )
                        if (dashboard.nextPaydayEpochDay > 0L) {
                            Text(
                                text = "Gajian ${Formatters.dateId(dashboard.nextPaydayEpochDay)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.86f)
                            )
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
                            "Saldo ${Formatters.rupiah(dashboard.totalLiquidCash)} dikurangi hutang ${Formatters.rupiah(dashboard.totalActiveIOwe)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.76f)
                    )

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                    Spacer(Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hutangku", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.76f))
                            Spacer(Modifier.height(2.dp))
                            RupiahText(
                                amount = dashboard.totalActiveIOwe,
                                blurred = blurred,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Box(modifier = Modifier.width(1.dp).height(34.dp).align(Alignment.CenterVertically).background(Color.White.copy(alpha = 0.16f)))
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Piutang masuk", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.76f))
                            Spacer(Modifier.height(2.dp))
                            RupiahText(
                                amount = dashboard.totalActiveOwedToMe,
                                blurred = blurred,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }

                    if (dashboard.dueBeforePaydayIOwe > 0L) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (blurred) "Ada hutang jatuh tempo sebelum gajian"
                            else "Sisihkan ${Formatters.rupiah(dashboard.dueBeforePaydayIOwe)} sebelum gajian",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFDE68A)
                        )
                    }
                }
            }
        }

        // Inline Quick Capture bar (clean pen icon, zero sparkle slop)
        item {
            Surface(
                onClick = { onOpenQuickCapture("", null) },
                shape = RoundedCornerShape(14.dp),
                color = ext.cardBg,
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Catat cepat satu kalimat",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Contoh: kopi 28rb gopay atau ditalangin Raka 45rb",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    Icon(
                        imageVector = AppIcons.Mic,
                        contentDescription = "Input suara",
                        tint = ext.mutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Monthly cashflow shortcut strip
        item {
            GroupedSurface {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenCashflow)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Masuk bulan ini", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        Spacer(Modifier.height(2.dp))
                        RupiahText(
                            amount = dashboard.monthlyIncome,
                            blurred = blurred,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ext.income
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(ext.border))
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Keluar bulan ini", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        Spacer(Modifier.height(2.dp))
                        RupiahText(
                            amount = dashboard.monthlyExpense,
                            blurred = blurred,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(AppIcons.ChevronRight, contentDescription = null, tint = ext.mutedText, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Smart Nudges (clean white row with slim amber indicator — no pastel banner slop)
        if (dashboard.nudges.isNotEmpty()) {
            item {
                GroupedSurface {
                    dashboard.nudges.take(2).forEachIndexed { idx, nudge ->
                        val isOffset = nudge.kind == "MUTUAL_OFFSET"
                        val accent = if (isOffset) ext.warning else ext.info
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    when {
                                        isOffset -> onOpenNetting()
                                        nudge.contactId != null -> onOpenDebtContact(nudge.contactId)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(accent)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(nudge.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    if (blurred) "Ketuk untuk melihat rincian" else nudge.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText
                                )
                            }
                            Text(
                                text = if (isOffset) "Potong" else "Lihat",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                        }
                        if (idx < dashboard.nudges.take(2).lastIndex) {
                            HorizontalDivider(color = ext.border)
                        }
                    }
                }
            }
        }

        if (isCompletelyEmpty) {
            item {
                EmptyMascotState(
                    title = "Belum ada catatan",
                    subtitle = "Mulai ketik satu kalimat di atas, atau muat data contoh untuk mencoba semua fitur.",
                    action = {
                        Button(onClick = onLoadSampleData, shape = RoundedCornerShape(14.dp)) {
                            Text("Muat data contoh", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Jatuh tempo", style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
            }

            if (overdue.isNotEmpty()) {
                item {
                    DebtGroupSection(
                        heading = "Lewat tenggat (${overdue.size})",
                        headingColor = ext.expense,
                        debts = overdue,
                        blurred = blurred,
                        todayEpochDay = today,
                        onOpenContact = onOpenDebtContact,
                        onPayDebt = onPayDebt,
                        onWaDebt = onWaDebt
                    )
                }
            }

            if (dueSoon.isNotEmpty()) {
                item {
                    DebtGroupSection(
                        heading = "Segera jatuh tempo (${dueSoon.size})",
                        headingColor = ext.warning,
                        debts = dueSoon,
                        blurred = blurred,
                        todayEpochDay = today,
                        onOpenContact = onOpenDebtContact,
                        onPayDebt = onPayDebt,
                        onWaDebt = onWaDebt
                    )
                }
            }

            if (active.isNotEmpty()) {
                item {
                    DebtGroupSection(
                        heading = "Aktif lainnya (${active.size})",
                        headingColor = ext.mutedText,
                        debts = active,
                        blurred = blurred,
                        todayEpochDay = today,
                        onOpenContact = onOpenDebtContact,
                        onPayDebt = onPayDebt,
                        onWaDebt = onWaDebt
                    )
                }
            }

            if (overdue.isEmpty() && dueSoon.isEmpty() && active.isEmpty()) {
                item {
                    GroupedSurface {
                        Text(
                            text = "Tidak ada hutang atau piutang aktif untuk filter ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DebtGroupSection(
    heading: String,
    headingColor: Color,
    debts: List<DebtDto>,
    blurred: Boolean,
    todayEpochDay: Long,
    onOpenContact: (String) -> Unit,
    onPayDebt: (DebtDto) -> Unit,
    onWaDebt: (DebtDto) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.labelLarge,
            color = headingColor
        )
        GroupedSurface {
            debts.forEachIndexed { idx, debt ->
                DebtListRow(
                    debt = debt,
                    blurred = blurred,
                    todayEpochDay = todayEpochDay,
                    onClick = { onOpenContact(debt.contactId) },
                    onPayClick = { onPayDebt(debt) },
                    onWaClick = { onWaDebt(debt) }
                )
                if (idx < debts.lastIndex) {
                    HorizontalDivider(color = ext.border, modifier = Modifier.padding(horizontal = 14.dp))
                }
            }
        }
    }
}
