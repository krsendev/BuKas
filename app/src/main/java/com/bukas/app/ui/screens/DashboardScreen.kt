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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.ui.components.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import com.bukas.app.update.AppReleaseInfo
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
    onOpenInstallments: () -> Unit = {},
    activeInstallments: List<InstallmentPlanDto> = emptyList(),
    onOpenInstallmentDetail: (String) -> Unit = {},
    onPayInstallment: (InstallmentPlanDto) -> Unit = {},
    recurringBills: List<RecurringBillDto> = emptyList(),
    onPayRecurring: (RecurringBillDto) -> Unit = {},
    onOpenAffordabilityCheck: () -> Unit = {},
    hasQuickCaptureDraft: Boolean = false,
    availableUpdate: AppReleaseInfo? = null,
    onOpenUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    onLoadSampleData: (() -> Unit)? = null
) {
    val ext = BukasThemeDefaults.colors
    val blurred = dashboard.settings.privacyBlurEnabled
    val today = LocalDate.now().toEpochDay()
    var filter by remember { mutableStateOf("ALL") }

    val filterFn: (DebtDto) -> Boolean = { d ->
        when (filter) {
            "I_OWE" -> d.direction == DebtDirection.I_OWE
            "OWED_TO_ME" -> d.direction == DebtDirection.OWED_TO_ME
            "INSTALLMENT", "RECURRING" -> false
            else -> true
        }
    }
    val overdue = dashboard.overdueDebts.filter(filterFn)
    val dueSoon = dashboard.dueSoonDebts.filter(filterFn)
    val active = dashboard.activeDebts.filter(filterFn)

    val showInst = filter == "ALL" || filter == "INSTALLMENT"
    val overdueInst = if (showInst) activeInstallments.filter { it.nextDueEpochDay != null && it.nextDueEpochDay < today } else emptyList()
    val dueSoonInst = if (showInst) activeInstallments.filter { it.nextDueEpochDay != null && it.nextDueEpochDay in today..(today + 3) } else emptyList()
    val upcomingInst = if (showInst) activeInstallments.filter { it.nextDueEpochDay == null || it.nextDueEpochDay > today + 3 } else emptyList()

    val showRec = filter == "ALL" || filter == "RECURRING"
    val unpaidRec = if (showRec) recurringBills.filter { it.isActive && !it.isPaidThisMonth } else emptyList()
    val overdueRec = unpaidRec.filter { it.dueEpochDayThisMonth < today }
    val dueSoonRec = unpaidRec.filter { it.dueEpochDayThisMonth in today..(today + 3) }
    val upcomingRec = unpaidRec.filter { it.dueEpochDayThisMonth > today + 3 }

    val isCompletelyEmpty = dashboard.overdueDebts.isEmpty() &&
        dashboard.dueSoonDebts.isEmpty() &&
        dashboard.activeDebts.isEmpty() &&
        dashboard.recentTransactions.isEmpty() &&
        dashboard.activeInstallmentCount == 0L &&
        dashboard.activeRecurringCount == 0L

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
                            text = "Uang aman",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.84f)
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable(onClick = onToggleBlur),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (blurred) AppIcons.EyeOff else AppIcons.Eye,
                                contentDescription = if (blurred) "Tampilkan nominal" else "Sembunyikan nominal",
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    RupiahText(
                        amount = dashboard.safeToSpend,
                        blurred = blurred,
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    Spacer(Modifier.height(14.dp))

                    // Visual liquidity proportion bar: white = safe cash, amber = active debt share
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        if (!blurred) {
                            val totalCash = dashboard.totalLiquidCash
                            val activeDebt = dashboard.totalActiveIOwe
                            val dueInst = dashboard.dueBeforePaydayInstallments + dashboard.dueBeforePaydayRecurring
                            when {
                                totalCash > 0L -> {
                                    val debtRatio = (activeDebt.toFloat() / totalCash.toFloat()).coerceIn(0f, 1f)
                                    val instRatio = (dueInst.toFloat() / totalCash.toFloat()).coerceIn(0f, (1f - debtRatio).coerceAtLeast(0f))
                                    val safeRatio = (1f - debtRatio - instRatio).coerceIn(0f, 1f)
                                    if (safeRatio > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .weight(safeRatio)
                                                .fillMaxHeight()
                                                .background(Color.White.copy(alpha = 0.92f))
                                        )
                                    }
                                    if (safeRatio > 0f && (debtRatio > 0f || instRatio > 0f)) {
                                        Spacer(Modifier.width(2.dp))
                                    }
                                    if (debtRatio > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .weight(debtRatio)
                                                .fillMaxHeight()
                                                .background(Color(0xFFFDE68A))
                                        )
                                    }
                                    if (debtRatio > 0f && instRatio > 0f) {
                                        Spacer(Modifier.width(2.dp))
                                    }
                                    if (instRatio > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .weight(instRatio)
                                                .fillMaxHeight()
                                                .background(Color(0xFF93C5FD))
                                        )
                                    }
                                }
                                activeDebt > 0L || dueInst > 0L -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(if (activeDebt > 0L) Color(0xFFFDE68A) else Color(0xFF93C5FD))
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                    Spacer(Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFDE68A))
                                )
                                Text("Hutang", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1)
                            }
                            Spacer(Modifier.height(3.dp))
                            RupiahText(
                                amount = dashboard.totalActiveIOwe,
                                blurred = blurred,
                                compact = true,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Box(modifier = Modifier.width(1.dp).height(34.dp).align(Alignment.CenterVertically).background(Color.White.copy(alpha = 0.16f)))
                        Spacer(Modifier.width(10.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenInstallments)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF93C5FD))
                                )
                                Text(
                                    text = if (dashboard.dueBeforePaydayRecurring > 0L) "Tagihan" else "Cicilan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            RupiahText(
                                amount = dashboard.dueBeforePaydayInstallments + dashboard.dueBeforePaydayRecurring,
                                blurred = blurred,
                                compact = true,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Box(modifier = Modifier.width(1.dp).height(34.dp).align(Alignment.CenterVertically).background(Color.White.copy(alpha = 0.16f)))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.ArrowDownLeft,
                                    contentDescription = null,
                                    tint = Color(0xFFA7F3D0),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text("Piutang", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1)
                            }
                            Spacer(Modifier.height(3.dp))
                            RupiahText(
                                amount = dashboard.totalActiveOwedToMe,
                                blurred = blurred,
                                compact = true,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Compact update card (only shown when a newer GitHub Release exists)
        if (availableUpdate != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ext.incomeSoft,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "BuKas ${availableUpdate.tagName} tersedia",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onOpenUpdate,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Update", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onDismissUpdate, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = "Tutup info update",
                                tint = ext.mutedText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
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
                        .height(48.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = if (hasQuickCaptureDraft) "Lanjutkan draf..." else "Catat cepat...",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (hasQuickCaptureDraft) FontWeight.Medium else FontWeight.Normal
                        ),
                        color = if (hasQuickCaptureDraft) MaterialTheme.colorScheme.primary else ext.mutedText,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onOpenAffordabilityCheck, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = AppIcons.Calculator,
                            contentDescription = "Cek aman beli",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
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

        // Monthly cashflow shortcut strip with visual ratio bar
        item {
            GroupedSurface {
                Column(modifier = Modifier.clickable(onClick = onOpenCashflow)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(AppIcons.ArrowDownLeft, contentDescription = null, tint = ext.income, modifier = Modifier.size(13.dp))
                                Text("Masuk", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            }
                            Spacer(Modifier.height(2.dp))
                            RupiahText(
                                amount = dashboard.monthlyIncome,
                                blurred = blurred,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ext.income
                            )
                        }
                        Box(modifier = Modifier.width(1.dp).height(28.dp).background(ext.border))
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(AppIcons.ArrowUpRight, contentDescription = null, tint = ext.expense, modifier = Modifier.size(13.dp))
                                Text("Keluar", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            }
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

                    val totalFlow = (dashboard.monthlyIncome + dashboard.monthlyExpense).coerceAtLeast(0L)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(ext.softBg)
                    ) {
                        if (!blurred && totalFlow > 0L) {
                            val inRatio = dashboard.monthlyIncome.toFloat() / totalFlow.toFloat()
                            val outRatio = dashboard.monthlyExpense.toFloat() / totalFlow.toFloat()
                            if (inRatio > 0f) {
                                Box(Modifier.weight(inRatio).fillMaxHeight().background(ext.income))
                            }
                            if (outRatio > 0f) {
                                Box(Modifier.weight(outRatio).fillMaxHeight().background(ext.expense.copy(alpha = 0.8f)))
                            }
                        }
                    }
                }
            }
        }

        // Compact Cicilan shortcut card when active installments exist
        if (dashboard.activeInstallmentCount > 0L) {
            item {
                val paidInst = (dashboard.totalOriginalInstallments - dashboard.totalRemainingInstallments).coerceAtLeast(0L)
                val instProgress = if (dashboard.totalOriginalInstallments > 0L) {
                    (paidInst.toFloat() / dashboard.totalOriginalInstallments.toFloat()).coerceIn(0f, 1f)
                } else 0f
                GroupedSurface {
                    Column(modifier = Modifier.clickable(onClick = onOpenInstallments)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Installment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Cicilan bulan ini",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
                            if (dashboard.urgentInstallmentCount > 0L) {
                                StatusPill(
                                    text = "${dashboard.urgentInstallmentCount} segera",
                                    containerColor = ext.expenseSoft,
                                    contentColor = ext.expense
                                )
                            } else {
                                StatusPill(
                                    text = "${dashboard.activeInstallmentCount}",
                                    containerColor = ext.softBg,
                                    contentColor = ext.mutedText
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            RupiahText(
                                amount = dashboard.monthlyInstallmentDue,
                                blurred = blurred,
                                compact = true,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (dashboard.urgentInstallmentCount > 0L) ext.expense else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(AppIcons.ChevronRight, contentDescription = null, tint = ext.mutedText, modifier = Modifier.size(18.dp))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(ext.softBg)
                        ) {
                            if (!blurred && instProgress > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(instProgress)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact visual Smart Nudges (zero multi-line prose)
        if (dashboard.nudges.isNotEmpty()) {
            item {
                GroupedSurface {
                    dashboard.nudges.take(2).forEachIndexed { idx, nudge ->
                        val isOffset = nudge.kind == "MUTUAL_OFFSET"
                        val accent = if (isOffset) ext.warning else ext.info
                        val accentSoft = if (isOffset) ext.warningSoft else ext.infoSoft
                        val contact = nudge.contactId?.let { id -> dashboard.contacts.firstOrNull { it.id == id } }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    when {
                                        isOffset -> onOpenNetting()
                                        nudge.contactId != null -> onOpenDebtContact(nudge.contactId)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (contact != null) {
                                ContactAvatar(name = contact.name, colorHex = contact.avatarColorHex, size = 30.dp)
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(
                                text = contact?.name ?: nudge.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            if (nudge.amount > 0L) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(accentSoft)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    if (isOffset) {
                                        Icon(
                                            imageVector = AppIcons.Transfer,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = if (blurred) "Rp •••" else Formatters.rupiahCompact(nudge.amount),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = accent
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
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
                    action = {
                        if (onLoadSampleData != null) {
                            Button(onClick = onLoadSampleData, shape = RoundedCornerShape(14.dp)) {
                                Text("Muat data contoh", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = { onOpenQuickCapture("", null) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("+ Catatan pertama", fontWeight = FontWeight.Bold)
                            }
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
                        listOf(
                            "ALL" to "Semua",
                            "I_OWE" to "Hutang",
                            "INSTALLMENT" to "Cicilan",
                            "RECURRING" to "Rutin",
                            "OWED_TO_ME" to "Piutang"
                        ).forEach { (key, label) ->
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

            if (overdue.isNotEmpty() || overdueInst.isNotEmpty() || overdueRec.isNotEmpty()) {
                item {
                    DueGroupSection(
                        heading = "Lewat tenggat (${overdue.size + overdueInst.size + overdueRec.size})",
                        headingColor = ext.expense,
                        installments = overdueInst,
                        recurring = overdueRec,
                        debts = overdue,
                        blurred = blurred,
                        todayEpochDay = today,
                        onOpenContact = onOpenDebtContact,
                        onPayDebt = onPayDebt,
                        onWaDebt = onWaDebt,
                        onOpenInstallment = onOpenInstallmentDetail,
                        onPayInstallment = onPayInstallment,
                        onPayRecurring = onPayRecurring
                    )
                }
            }

            if (dueSoon.isNotEmpty() || dueSoonInst.isNotEmpty() || dueSoonRec.isNotEmpty()) {
                item {
                    DueGroupSection(
                        heading = "Segera (${dueSoon.size + dueSoonInst.size + dueSoonRec.size})",
                        headingColor = ext.warning,
                        installments = dueSoonInst,
                        recurring = dueSoonRec,
                        debts = dueSoon,
                        blurred = blurred,
                        todayEpochDay = today,
                        onOpenContact = onOpenDebtContact,
                        onPayDebt = onPayDebt,
                        onWaDebt = onWaDebt,
                        onOpenInstallment = onOpenInstallmentDetail,
                        onPayInstallment = onPayInstallment,
                        onPayRecurring = onPayRecurring
                    )
                }
            }

            if (active.isNotEmpty() || upcomingInst.isNotEmpty() || upcomingRec.isNotEmpty()) {
                item {
                    DueGroupSection(
                        heading = "Aktif (${active.size + upcomingInst.size + upcomingRec.size})",
                        headingColor = ext.mutedText,
                        installments = upcomingInst,
                        recurring = upcomingRec,
                        debts = active,
                        blurred = blurred,
                        todayEpochDay = today,
                        onOpenContact = onOpenDebtContact,
                        onPayDebt = onPayDebt,
                        onWaDebt = onWaDebt,
                        onOpenInstallment = onOpenInstallmentDetail,
                        onPayInstallment = onPayInstallment,
                        onPayRecurring = onPayRecurring
                    )
                }
            }

            if (overdue.isEmpty() && overdueInst.isEmpty() && overdueRec.isEmpty() &&
                dueSoon.isEmpty() && dueSoonInst.isEmpty() && dueSoonRec.isEmpty() &&
                active.isEmpty() && upcomingInst.isEmpty() && upcomingRec.isEmpty()
            ) {
                item {
                    GroupedSurface {
                        Text(
                            text = "Kosong untuk filter ini",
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
private fun DueGroupSection(
    heading: String,
    headingColor: Color,
    installments: List<InstallmentPlanDto>,
    recurring: List<RecurringBillDto>,
    debts: List<DebtDto>,
    blurred: Boolean,
    todayEpochDay: Long,
    onOpenContact: (String) -> Unit,
    onPayDebt: (DebtDto) -> Unit,
    onWaDebt: (DebtDto) -> Unit,
    onOpenInstallment: (String) -> Unit,
    onPayInstallment: (InstallmentPlanDto) -> Unit,
    onPayRecurring: (RecurringBillDto) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val totalCount = installments.size + recurring.size + debts.size
    var rendered = 0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.labelLarge,
            color = headingColor
        )
        GroupedSurface {
            installments.forEach { plan ->
                DashboardInstallmentDueRow(
                    plan = plan,
                    blurred = blurred,
                    todayEpochDay = todayEpochDay,
                    onClick = { onOpenInstallment(plan.id) },
                    onPayClick = { onPayInstallment(plan) }
                )
                rendered++
                if (rendered < totalCount) {
                    HorizontalDivider(color = ext.border, modifier = Modifier.padding(horizontal = 14.dp))
                }
            }
            recurring.forEach { bill ->
                DashboardRecurringDueRow(
                    bill = bill,
                    blurred = blurred,
                    todayEpochDay = todayEpochDay,
                    onPayClick = { onPayRecurring(bill) }
                )
                rendered++
                if (rendered < totalCount) {
                    HorizontalDivider(color = ext.border, modifier = Modifier.padding(horizontal = 14.dp))
                }
            }
            debts.forEach { debt ->
                DebtListRow(
                    debt = debt,
                    blurred = blurred,
                    todayEpochDay = todayEpochDay,
                    onClick = { onOpenContact(debt.contactId) },
                    onPayClick = { onPayDebt(debt) },
                    onWaClick = { onWaDebt(debt) }
                )
                rendered++
                if (rendered < totalCount) {
                    HorizontalDivider(color = ext.border, modifier = Modifier.padding(horizontal = 14.dp))
                }
            }
        }
    }
}

@Composable
private fun DashboardRecurringDueRow(
    bill: RecurringBillDto,
    blurred: Boolean,
    todayEpochDay: Long,
    onPayClick: () -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val dueLabel = Formatters.dueLabel(bill.dueEpochDayThisMonth, todayEpochDay)
    val isDueSoon = bill.dueEpochDayThisMonth in todayEpochDay..(todayEpochDay + 3)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RecurringServiceBadge(serviceId = bill.serviceId, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(bill.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Tagihan rutin", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                RupiahText(
                    amount = bill.amount,
                    blurred = blurred,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (bill.isOverdue) ext.expense else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(3.dp))
                val (lbl, bg, fg) = when {
                    bill.isOverdue -> Triple(dueLabel, ext.expenseSoft, ext.expense)
                    isDueSoon -> Triple(dueLabel, ext.warningSoft, ext.warning)
                    else -> Triple("Tgl ${bill.dueDayOfMonth}", ext.softBg, ext.mutedText)
                }
                StatusPill(lbl, bg, fg)
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onPayClick,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ext.border),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier.fillMaxWidth().height(38.dp)
        ) {
            Icon(AppIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("Bayar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun DashboardInstallmentDueRow(
    plan: InstallmentPlanDto,
    blurred: Boolean,
    todayEpochDay: Long,
    onClick: () -> Unit,
    onPayClick: () -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val brand = InstallmentProviders.resolve(plan.providerId, plan.providerName)
    val nextDue = plan.nextDueEpochDay
    val isOverdue = nextDue != null && nextDue < todayEpochDay
    val isDueSoon = nextDue != null && nextDue in todayEpochDay..(todayEpochDay + 3)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProviderIconBadge(brand = brand, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${plan.providerName} ${plan.paidCount}/${plan.tenorMonths}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                RupiahText(
                    amount = plan.nextDueAmount ?: plan.monthlyAmount,
                    blurred = blurred,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isOverdue) ext.expense else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(3.dp))
                val (badgeLabel, badgeBg, badgeFg) = when {
                    isOverdue -> Triple(Formatters.dueLabel(nextDue, todayEpochDay), ext.expenseSoft, ext.expense)
                    isDueSoon -> Triple(Formatters.dueLabel(nextDue, todayEpochDay), ext.warningSoft, ext.warning)
                    else -> Triple("Tgl ${plan.dueDayOfMonth}", ext.softBg, ext.mutedText)
                }
                StatusPill(badgeLabel, badgeBg, badgeFg)
            }
        }
        if (plan.nextUnpaidTermNumber != null) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onPayClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ext.border),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier.fillMaxWidth().height(38.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Bayar ke-${plan.nextUnpaidTermNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
