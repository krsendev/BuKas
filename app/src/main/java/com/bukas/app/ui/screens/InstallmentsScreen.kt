package com.bukas.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.ui.components.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.time.LocalDate

@Composable
fun InstallmentsScreen(
    summary: InstallmentsSummaryDto,
    recurring: RecurringBillsSummaryDto = RecurringBillsSummaryDto(),
    blurred: Boolean,
    providerFilter: String?,
    onSelectProviderFilter: (String?) -> Unit,
    onAddInstallment: (ongoing: Boolean) -> Unit,
    onOpenPlan: (String) -> Unit,
    onPayNextTerm: (InstallmentPlanDto) -> Unit,
    onPayScheduleItem: (InstallmentScheduleItemDto) -> Unit,
    onAddRecurring: () -> Unit = {},
    onEditRecurring: (RecurringBillDto) -> Unit = {},
    onPayRecurring: (RecurringBillDto) -> Unit = {},
    onUnpayRecurring: (RecurringBillDto) -> Unit = {},
    onOpenAffordabilityCheck: () -> Unit = {}
) {
    val ext = BukasThemeDefaults.colors
    val today = LocalDate.now().toEpochDay()
    var subTab by remember { mutableIntStateOf(0) } // 0: Aktif, 1: Rutin, 2: Jadwal, 3: Lunas
    var showAddMenu by remember { mutableStateOf(false) }
    val activeProviderName = providerFilter?.let { pid ->
        summary.providers.firstOrNull { it.providerId == pid }?.providerName
            ?: InstallmentProviders.resolve(pid).displayName
    }

    val overallProgress = if (summary.totalOriginalAmount > 0L) {
        (summary.totalPaidAmount.toFloat() / summary.totalOriginalAmount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Cicilan",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (summary.activeCount + recurring.activeCount > 0L) {
                        StatusPill(
                            text = "${summary.activeCount + recurring.activeCount}",
                            containerColor = ext.softBg,
                            contentColor = ext.mutedText
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onOpenAffordabilityCheck,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ext.border),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(AppIcons.Calculator, contentDescription = "Cek aman beli", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                    }
                    Box {
                        Button(
                            onClick = {
                                if (subTab == 1) onAddRecurring() else showAddMenu = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(
                                text = if (subTab == 1) "+ Rutin" else "+ Cicilan",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        DropdownMenu(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false },
                            containerColor = ext.cardBg
                        ) {
                            DropdownMenuItem(
                                text = { Text("Cicilan baru") },
                                onClick = {
                                    showAddMenu = false
                                    onAddInstallment(false)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Cicilan sudah berjalan") },
                                onClick = {
                                    showAddMenu = false
                                    onAddInstallment(true)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Carded Summary & Provider Carousel
        if (summary.activeCount > 0L || summary.providers.isNotEmpty()) {
            item {
                GroupedSurface(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tagihan bulan ini",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.mutedText
                                )
                                Spacer(Modifier.height(3.dp))
                                RupiahText(
                                    amount = summary.dueThisMonthAmount,
                                    blurred = blurred,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = if (summary.overdueCount > 0L) ext.expense else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Sisa total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                                Spacer(Modifier.height(2.dp))
                                RupiahText(
                                    amount = summary.totalRemainingAmount,
                                    blurred = blurred,
                                    compact = true,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Overall paid progress bar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(ext.softBg)
                            ) {
                                if (!blurred && overallProgress > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(overallProgress)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                            Text(
                                text = "${(overallProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = ext.mutedText
                            )
                        }
                    }

                    if (summary.providers.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            summary.providers.forEach { p ->
                                InstallmentProviderCard(
                                    summary = p,
                                    selected = providerFilter == p.providerId,
                                    blurred = blurred,
                                    onClick = {
                                        onSelectProviderFilter(
                                            if (providerFilter == p.providerId) null else p.providerId
                                        )
                                    }
                                )
                            }
                        }
                    }

                    if (activeProviderName != null) {
                        Row(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
                            InputChip(
                                selected = true,
                                onClick = { onSelectProviderFilter(null) },
                                label = { Text(activeProviderName) },
                                trailingIcon = {
                                    Icon(AppIcons.Close, contentDescription = "Hapus filter", modifier = Modifier.size(14.dp))
                                },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }
            }
        }

        if (summary.activeCount == 0L && summary.completedCount == 0L && recurring.activeCount == 0L) {
            item {
                EmptyMascotState(
                    title = "Belum ada cicilan",
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onAddInstallment(false) },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text("+ Cicilan baru", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { onAddInstallment(true) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ext.cardBg,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text("+ Sudah berjalan", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                )
            }
        } else {
            // Segmented control: Aktif | Rutin | Jadwal | Lunas
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.softBg)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val tabs = listOf(
                        0 to "Aktif",
                        1 to "Rutin",
                        2 to "Jadwal",
                        3 to "Lunas"
                    )
                    tabs.forEach { (idx, label) ->
                        val selected = subTab == idx
                        Surface(
                            onClick = { subTab = idx },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) ext.cardBg else Color.Transparent,
                            border = if (selected) BorderStroke(1.dp, ext.border) else null,
                            modifier = Modifier.weight(1f).height(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else ext.mutedText,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            when (subTab) {
                0 -> {
                    if (summary.activePlans.isEmpty()) {
                        item {
                            EmptyMascotState(title = "Tidak ada cicilan aktif")
                        }
                    } else {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                GroupedSurface {
                                    summary.activePlans.forEachIndexed { idx, plan ->
                                        InstallmentPlanRow(
                                            plan = plan,
                                            blurred = blurred,
                                            todayEpochDay = today,
                                            onClick = { onOpenPlan(plan.id) },
                                            onPayNext = { onPayNextTerm(plan) }
                                        )
                                        if (idx < summary.activePlans.lastIndex) {
                                            HorizontalDivider(
                                                color = ext.border,
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (recurring.activeCount > 0L) {
                                GroupedSurface {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("Belum dibayar", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                            RupiahText(
                                                amount = recurring.unpaidThisMonthAmount,
                                                blurred = blurred,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (recurring.unpaidThisMonthAmount > 0L) MaterialTheme.colorScheme.onSurface else ext.income
                                            )
                                        }
                                        StatusPill(
                                            text = "${recurring.paidCountThisMonth}/${recurring.activeCount} lunas",
                                            containerColor = ext.incomeSoft,
                                            contentColor = ext.income
                                        )
                                    }
                                }
                            }
                            if (recurring.bills.isEmpty()) {
                                EmptyMascotState(
                                    title = "Belum ada tagihan rutin",
                                    action = {
                                        Button(onClick = onAddRecurring, shape = RoundedCornerShape(14.dp)) {
                                            Text("+ Rutin pertama", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                )
                            } else {
                                GroupedSurface {
                                    recurring.bills.forEachIndexed { idx, bill ->
                                        RecurringBillRow(
                                            bill = bill,
                                            blurred = blurred,
                                            todayEpochDay = today,
                                            onClick = { onEditRecurring(bill) },
                                            onPay = { onPayRecurring(bill) },
                                            onUnpay = { onUnpayRecurring(bill) }
                                        )
                                        if (idx < recurring.bills.lastIndex) {
                                            HorizontalDivider(
                                                color = ext.border,
                                                modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (summary.monthlySchedule.isEmpty()) {
                        item {
                            EmptyMascotState(title = "Jadwal kosong")
                        }
                    } else {
                        summary.monthlySchedule.forEach { monthBlock ->
                            item(key = "${monthBlock.year}-${monthBlock.month}") {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = Formatters.monthYearId(monthBlock.year, monthBlock.month),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        RupiahText(
                                            amount = monthBlock.totalAmount,
                                            blurred = blurred,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    GroupedSurface {
                                        monthBlock.items.forEachIndexed { idx, sched ->
                                            val brand = InstallmentProviders.resolve(sched.providerId, sched.providerName)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenPlan(sched.installmentId) }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ProviderIconBadge(brand = brand, size = 34.dp)
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = sched.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "${sched.termNumber}/${sched.tenorMonths}",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                            color = ext.mutedText
                                                        )
                                                        StatusPill(
                                                            text = Formatters.dueLabel(sched.dueEpochDay, today),
                                                            containerColor = if (sched.isOverdue) ext.expenseSoft else ext.softBg,
                                                            contentColor = if (sched.isOverdue) ext.expense else ext.mutedText
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Column(horizontalAlignment = Alignment.End) {
                                                    RupiahText(
                                                        amount = sched.amount,
                                                        blurred = blurred,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (sched.isOverdue) ext.expense else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Spacer(Modifier.height(4.dp))
                                                    Surface(
                                                        onClick = { onPayScheduleItem(sched) },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = ext.incomeSoft
                                                    ) {
                                                        Text(
                                                            text = "Bayar",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = ext.income,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (idx < monthBlock.items.lastIndex) {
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

                else -> {
                    if (summary.completedPlans.isEmpty()) {
                        item {
                            EmptyMascotState(title = "Belum ada yang lunas")
                        }
                    } else {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                GroupedSurface {
                                    summary.completedPlans.forEachIndexed { idx, plan ->
                                        val brand = InstallmentProviders.resolve(plan.providerId, plan.providerName)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenPlan(plan.id) }
                                                .padding(horizontal = 14.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ProviderIconBadge(brand = brand, size = 38.dp)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = plan.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${plan.providerName} ${plan.tenorMonths}x",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ext.mutedText
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Column(horizontalAlignment = Alignment.End) {
                                                RupiahText(
                                                    amount = plan.totalAmount,
                                                    blurred = blurred,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = ext.mutedText
                                                )
                                                Spacer(Modifier.height(3.dp))
                                                StatusPill("Lunas", ext.incomeSoft, ext.income)
                                            }
                                        }
                                        if (idx < summary.completedPlans.lastIndex) {
                                            HorizontalDivider(
                                                color = ext.border,
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstallmentPlanRow(
    plan: InstallmentPlanDto,
    blurred: Boolean,
    todayEpochDay: Long,
    onClick: () -> Unit,
    onPayNext: () -> Unit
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
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                Spacer(Modifier.height(2.dp))
                Text(
                    text = plan.providerName,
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

        // Visual tenor progress: segmented cells for tenor <= 12, clean flat bar for > 12
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (plan.tenorMonths <= 12) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    repeat(plan.tenorMonths) { idx ->
                        val isPaid = idx < plan.paidCount
                        val isNextOverdue = isOverdue && idx == plan.paidCount
                        val cellColor = when {
                            isPaid -> MaterialTheme.colorScheme.primary
                            isNextOverdue -> ext.expense
                            else -> ext.softBg
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(cellColor)
                        )
                    }
                }
            } else {
                val prog = (plan.paidCount.toFloat() / plan.tenorMonths.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ext.softBg)
                ) {
                    if (prog > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(prog)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(if (isOverdue) ext.expense else MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
            Text(
                text = "${plan.paidCount}/${plan.tenorMonths}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = ext.mutedText
            )
        }

        if (plan.nextUnpaidTermId != null && plan.nextUnpaidTermNumber != null) {
            OutlinedButton(
                onClick = onPayNext,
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

@Composable
private fun RecurringBillRow(
    bill: RecurringBillDto,
    blurred: Boolean,
    todayEpochDay: Long,
    onClick: () -> Unit,
    onPay: () -> Unit,
    onUnpay: () -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val dueLabel = Formatters.dueLabel(bill.dueEpochDayThisMonth, todayEpochDay)
    val isDueSoon = !bill.isPaidThisMonth && bill.dueEpochDayThisMonth in todayEpochDay..(todayEpochDay + 3)
    var confirmUndo by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RecurringServiceBadge(serviceId = bill.serviceId, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = bill.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (bill.isPaidThisMonth) ext.mutedText else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tgl ${bill.dueDayOfMonth}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText
                )
                when {
                    bill.isPaidThisMonth -> StatusPill("Lunas", ext.incomeSoft, ext.income)
                    bill.isOverdue -> StatusPill(dueLabel, ext.expenseSoft, ext.expense)
                    isDueSoon -> StatusPill(dueLabel, ext.warningSoft, ext.warning)
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            RupiahText(
                amount = bill.paidAmountThisMonth ?: bill.amount,
                blurred = blurred,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = when {
                    bill.isPaidThisMonth -> ext.income
                    bill.isOverdue -> ext.expense
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            Spacer(Modifier.height(4.dp))
            if (bill.isPaidThisMonth) {
                Text(
                    text = "Batal",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ext.mutedText,
                    modifier = Modifier.clickable { confirmUndo = true }
                )
            } else {
                Surface(
                    onClick = onPay,
                    shape = RoundedCornerShape(8.dp),
                    color = ext.incomeSoft
                ) {
                    Text(
                        text = "Bayar",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ext.income,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    if (confirmUndo) {
        AlertDialog(
            onDismissRequest = { confirmUndo = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = ext.cardBg,
            title = { Text("Batalkan bayar ${bill.title}?") },
            text = { Text("Status bulan ini kembali belum dibayar dan transaksi dompet terkait akan dihapus.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmUndo = false
                        onUnpay()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.expense)
                ) { Text("Batalkan") }
            },
            dismissButton = { TextButton(onClick = { confirmUndo = false }) { Text("Tutup") } }
        )
    }
}
