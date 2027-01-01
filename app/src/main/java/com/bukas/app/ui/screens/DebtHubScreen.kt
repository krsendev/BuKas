package com.bukas.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.share.WhatsAppShareHelper
import com.bukas.app.ui.components.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.time.LocalDate

@Composable
fun DebtHubScreen(
    dashboard: DashboardSummaryDto,
    mutualOffsets: List<MutualOffsetCandidateDto>,
    groupResult: GroupSimplifyResultDto?,
    initialSubTab: Int = 0,
    onOpenContact: (String) -> Unit,
    onPayDebt: (DebtDto) -> Unit,
    onWaDebt: (DebtDto) -> Unit,
    onRequestMutualOffset: (MutualOffsetCandidateDto) -> Unit,
    onSimplifyGroup: (List<GroupDebtInput>) -> Unit,
    onAddDebt: (QuickIntent) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val context = LocalContext.current
    val blurred = dashboard.settings.privacyBlurEnabled
    val today = LocalDate.now().toEpochDay()

    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var debtFilter by remember { mutableStateOf("ALL") }
    var contactQuery by remember { mutableStateOf("") }

    var groupFrom by remember { mutableStateOf("") }
    var groupTo by remember { mutableStateOf("") }
    var groupAmt by remember { mutableStateOf("") }
    var groupEntries by remember { mutableStateOf(listOf<GroupDebtInput>()) }

    val allActive = remember(dashboard) {
        dashboard.overdueDebts + dashboard.dueSoonDebts + dashboard.activeDebts
    }
    val filteredActive = allActive.filter {
        when (debtFilter) {
            "I_OWE" -> it.direction == DebtDirection.I_OWE
            "OWED_TO_ME" -> it.direction == DebtDirection.OWED_TO_ME
            "SETTLED" -> false
            else -> true
        }
    }
    val filteredContacts = dashboard.contacts.filter {
        contactQuery.isBlank() || it.name.contains(contactQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Hutang & Piutang", style = MaterialTheme.typography.headlineMedium)
                Button(
                    onClick = { onAddDebt(QuickIntent.I_OWE) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("+ Catat", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Clean native-style segmented control
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ext.softBg)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    0 to "Aktif (${allActive.size})",
                    1 to "Kontak (${dashboard.contacts.size})",
                    2 to "Potong (${mutualOffsets.size})"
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
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ALL" to "Semua",
                            "I_OWE" to "Hutang",
                            "OWED_TO_ME" to "Piutang",
                            "SETTLED" to "Lunas (${dashboard.recentSettledDebts.size})"
                        ).forEach { (k, l) ->
                            FilterChip(
                                selected = debtFilter == k,
                                onClick = { debtFilter = k },
                                label = { Text(l) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }
                val listToShow = if (debtFilter == "SETTLED") dashboard.recentSettledDebts else filteredActive
                if (listToShow.isEmpty()) {
                    item {
                        EmptyMascotState(title = "Belum ada catatan")
                    }
                } else {
                    item {
                        GroupedSurface {
                            listToShow.forEachIndexed { idx, debt ->
                                DebtListRow(
                                    debt = debt,
                                    blurred = blurred,
                                    todayEpochDay = today,
                                    onClick = { onOpenContact(debt.contactId) },
                                    onPayClick = if (debt.remainingAmount > 0) ({ onPayDebt(debt) }) else null,
                                    onWaClick = if (debt.remainingAmount > 0) ({ onWaDebt(debt) }) else null
                                )
                                if (idx < listToShow.lastIndex) {
                                    HorizontalDivider(color = ext.border, modifier = Modifier.padding(horizontal = 14.dp))
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    OutlinedTextField(
                        value = contactQuery,
                        onValueChange = { contactQuery = it },
                        placeholder = { Text("Cari nama kontak") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (filteredContacts.isEmpty()) {
                    item {
                        EmptyMascotState(title = "Belum ada kontak")
                    }
                } else {
                    item {
                        GroupedSurface {
                            filteredContacts.forEachIndexed { idx, c ->
                                ContactListRow(c = c, blurred = blurred, onClick = { onOpenContact(c.id) })
                                if (idx < filteredContacts.lastIndex) {
                                    HorizontalDivider(color = ext.border, modifier = Modifier.padding(start = 66.dp, end = 14.dp))
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    SectionHeader(title = "Saling potong")
                }
                if (mutualOffsets.isEmpty()) {
                    item {
                        GroupedSurface {
                            Text(
                                text = "Belum ada saldo silang",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.mutedText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    item {
                        GroupedSurface {
                            mutualOffsets.forEachIndexed { idx, cand ->
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ContactAvatar(cand.contactName, cand.avatarColorHex, 38.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            cand.contactName,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        val netColor = when (cand.netAfterDirection) {
                                            "OWED_TO_ME" -> ext.income
                                            "I_OWE" -> ext.expense
                                            else -> ext.mutedText
                                        }
                                        StatusPill(
                                            text = if (cand.netAfterDirection == "SETTLED") "Impas"
                                            else if (blurred) "Sisa •••"
                                            else "Sisa ${Formatters.rupiahCompact(cand.netAfterAmount)}",
                                            containerColor = ext.softBg,
                                            contentColor = netColor
                                        )
                                    }

                                    // Visual 2-way balance strip
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ext.softBg)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(AppIcons.ArrowUpRight, contentDescription = "Hutang", tint = ext.expense, modifier = Modifier.size(14.dp))
                                            RupiahText(
                                                amount = cand.totalIOwe,
                                                blurred = blurred,
                                                compact = true,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = ext.expense
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(ext.warningSoft)
                                        ) {
                                            Icon(AppIcons.Transfer, contentDescription = null, tint = ext.warning, modifier = Modifier.size(15.dp))
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(AppIcons.ArrowDownLeft, contentDescription = "Piutang", tint = ext.income, modifier = Modifier.size(14.dp))
                                            RupiahText(
                                                amount = cand.totalOwedToMe,
                                                blurred = blurred,
                                                compact = true,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = ext.income
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { onRequestMutualOffset(cand) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().height(42.dp)
                                    ) {
                                        Text(
                                            if (blurred) "Potong" else "Potong ${Formatters.rupiahCompact(cand.offsetAmount)}",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (idx < mutualOffsets.lastIndex) {
                                    HorizontalDivider(color = ext.border)
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Patungan grup",
                        trailing = {
                            TextButton(onClick = {
                                val demo = listOf(
                                    GroupDebtInput("Andi", "Budi", 50_000L),
                                    GroupDebtInput("Budi", "Citra", 50_000L),
                                    GroupDebtInput("Citra", "Andi", 30_000L)
                                )
                                groupEntries = demo
                                onSimplifyGroup(demo)
                            }) { Text("Contoh") }
                        }
                    )
                }

                item {
                    GroupedSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = groupFrom,
                                    onValueChange = { groupFrom = it },
                                    label = { Text("Yang hutang") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = groupTo,
                                    onValueChange = { groupTo = it },
                                    label = { Text("Ke siapa") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = groupAmt,
                                    onValueChange = { groupAmt = it.filter { c -> c.isDigit() } },
                                    label = { Text("Nominal (Rp)") },
                                    visualTransformation = RupiahVisualTransformation,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val amt = groupAmt.toLongOrNull() ?: 0L
                                        if (groupFrom.isNotBlank() && groupTo.isNotBlank() && amt > 0L) {
                                            val next = groupEntries + GroupDebtInput(groupFrom.trim(), groupTo.trim(), amt)
                                            groupEntries = next
                                            groupFrom = ""
                                            groupTo = ""
                                            groupAmt = ""
                                            onSimplifyGroup(next)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(52.dp)
                                ) { Text("Tambah") }
                            }

                            groupEntries.forEachIndexed { idx, e ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${e.from} ke ${e.to}: ${Formatters.rupiah(e.amount, blurred)}", style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = {
                                        val next = groupEntries.toMutableList().also { it.removeAt(idx) }
                                        groupEntries = next
                                        onSimplifyGroup(next)
                                    }) { Text("Hapus", color = ext.expense) }
                                }
                            }

                            groupResult?.let { res ->
                                HorizontalDivider(color = ext.border)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatusPill(
                                        text = "${res.originalTransactionCount} → ${res.simplifiedTransferCount} transfer",
                                        containerColor = ext.incomeSoft,
                                        contentColor = ext.income
                                    )
                                }
                                res.transfers.forEach { t ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "${t.from} → ${t.to}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        RupiahText(
                                            amount = t.amount,
                                            blurred = blurred,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        WhatsAppShareHelper.copyText(context, "Ringkasan Grup BuKas", res.whatsappSummary)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(AppIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Salin WA")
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
private fun ContactListRow(
    c: ContactSummaryDto,
    blurred: Boolean,
    onClick: () -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val netColor = when {
        c.netBalance > 0 -> ext.income
        c.netBalance < 0 -> ext.expense
        else -> ext.mutedText
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatar(c.name, c.avatarColorHex, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(c.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (c.mutualOffsetAmount > 0) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ext.warningSoft)
                    ) {
                        Icon(
                            imageVector = AppIcons.Transfer,
                            contentDescription = "Bisa saling potong",
                            tint = ext.warning,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                when {
                    c.activeDebtCount == 0L -> {
                        Text("${c.settledDebtCount} lunas", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                    }
                    c.netBalance > 0 -> {
                        Icon(AppIcons.ArrowDownLeft, contentDescription = null, tint = ext.income, modifier = Modifier.size(12.dp))
                        Text("Piutang", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                    }
                    c.netBalance < 0 -> {
                        Icon(AppIcons.ArrowUpRight, contentDescription = null, tint = ext.expense, modifier = Modifier.size(12.dp))
                        Text("Hutang", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                    }
                    else -> {
                        Text("Impas", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            RupiahText(
                amount = kotlin.math.abs(c.netBalance),
                blurred = blurred,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = netColor
            )
            Icon(AppIcons.ChevronRight, contentDescription = null, tint = ext.mutedText, modifier = Modifier.size(16.dp))
        }
    }
}
