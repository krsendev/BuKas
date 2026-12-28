package com.bukas.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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

    // Group simplifier state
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("Hutang & Piutang", style = MaterialTheme.typography.headlineMedium)
                    Text("Kontak, anti-sungkan & saling potong", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                TextButton(onClick = { onAddDebt(QuickIntent.I_OWE) }) {
                    Text("+ Catat")
                }
            }
        }

        // Sub-tab segmented bar
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf(
                    0 to "Aktif (${allActive.size})",
                    1 to "Kontak (${dashboard.contacts.size})",
                    2 to "Potong (${mutualOffsets.size})"
                )
                tabs.forEach { (idx, label) ->
                    FilterChip(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "ALL" to "Semua Aktif",
                            "I_OWE" to "Hutangku",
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
                        EmptyMascotState(
                            title = "Belum ada catatan di sini",
                            subtitle = "Catat hutang atau piutang agar BuKas bisa mengingatkan tepat waktu!"
                        )
                    }
                } else {
                    items(listToShow, key = { it.id }) { debt ->
                        DebtCardItem(
                            debt = debt,
                            blurred = blurred,
                            todayEpochDay = today,
                            onClick = { onOpenContact(debt.contactId) },
                            onPayClick = if (debt.remainingAmount > 0) ({ onPayDebt(debt) }) else null,
                            onWaClick = if (debt.remainingAmount > 0) ({ onWaDebt(debt) }) else null
                        )
                    }
                }
            }

            1 -> {
                item {
                    OutlinedTextField(
                        value = contactQuery,
                        onValueChange = { contactQuery = it },
                        placeholder = { Text("Cari nama kontak...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (filteredContacts.isEmpty()) {
                    item {
                        EmptyMascotState(
                            title = "Belum ada kontak",
                            subtitle = "Kontak akan otomatis dibuat saat kamu mencatat hutang atau piutang pertama."
                        )
                    }
                } else {
                    items(filteredContacts, key = { it.id }) { c ->
                        ContactSummaryCard(c = c, blurred = blurred, onClick = { onOpenContact(c.id) })
                    }
                }
            }

            2 -> {
                item {
                    SectionHeader(
                        title = "Saling Potong Otomatis (2 Arah)",
                        subtitle = "Potong hutang-piutang tanpa perlu transfer"
                    )
                }
                if (mutualOffsets.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = ext.softBg),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Belum ada kontak dengan saldo dua arah (kamu hutang & dia juga hutang kamu).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.mutedText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(mutualOffsets, key = { it.contactId }) { cand ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                            border = BorderStroke(1.5.dp, ext.warning.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ContactAvatar(cand.contactName, cand.avatarColorHex, 40.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cand.contactName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            if (blurred) "Hutang & piutang saling silang" else "Hutang ${Formatters.rupiahCompact(cand.totalIOwe)} ↔ Piutang ${Formatters.rupiahCompact(cand.totalOwedToMe)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.mutedText
                                        )
                                    }
                                    StatusPill(
                                        text = if (blurred) "Bisa Potong" else "Potong ${Formatters.rupiahCompact(cand.offsetAmount)}",
                                        containerColor = ext.warningSoft,
                                        contentColor = ext.warning
                                    )
                                }
                                Button(
                                    onClick = { onRequestMutualOffset(cand) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ext.warning),
                                    modifier = Modifier.fillMaxWidth().height(42.dp)
                                ) {
                                    Text("Saling Potong 1-Klik", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Group Bill Simplifier
                item {
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = ext.border)
                    Spacer(Modifier.height(6.dp))
                    SectionHeader(
                        title = "Simplifikasi Grup Patungan",
                        subtitle = "Minimalkan jumlah transfer antar teman nongkrong / trip",
                        trailing = {
                            TextButton(onClick = {
                                val demo = listOf(
                                    GroupDebtInput("Andi", "Budi", 50_000L),
                                    GroupDebtInput("Budi", "Citra", 50_000L),
                                    GroupDebtInput("Citra", "Andi", 30_000L)
                                )
                                groupEntries = demo
                                onSimplifyGroup(demo)
                            }) {
                                Text("Contoh")
                            }
                        }
                    )
                }

                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = groupFrom,
                                    onValueChange = { groupFrom = it },
                                    label = { Text("Yang hutang") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = groupTo,
                                    onValueChange = { groupTo = it },
                                    label = { Text("Ke siapa") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = groupAmt,
                                    onValueChange = { groupAmt = it.filter { c -> c.isDigit() } },
                                    label = { Text("Nominal (Rp)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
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
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Text("Tambah")
                                }
                            }

                            groupEntries.forEachIndexed { idx, e ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${e.from} → ${e.to}: ${Formatters.rupiah(e.amount, blurred)}", style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = {
                                        val next = groupEntries.toMutableList().also { it.removeAt(idx) }
                                        groupEntries = next
                                        onSimplifyGroup(next)
                                    }) { Text("Hapus", color = ext.expense) }
                                }
                            }

                            groupResult?.let { res ->
                                HorizontalDivider(color = ext.border)
                                Text(
                                    "Disederhanakan: ${res.originalTransactionCount} transaksi → ${res.simplifiedTransferCount} transfer!",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ext.income
                                )
                                res.transfers.forEach { t ->
                                    Text(
                                        "• ${t.from} transfer ke ${t.to}: ${Formatters.rupiah(t.amount, blurred)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        WhatsAppShareHelper.copyText(context, "Ringkasan Grup BuKas", res.whatsappSummary)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(AppIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Salin Ringkasan ke Grup WA")
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun ContactSummaryCard(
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
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardBg),
        border = BorderStroke(1.dp, if (c.mutualOffsetAmount > 0) ext.warning.copy(alpha = 0.45f) else ext.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(c.name, c.avatarColorHex, 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val subtitle = when {
                    c.activeDebtCount == 0L -> "Tidak ada saldo aktif • ${c.settledDebtCount} lunas"
                    c.netBalance > 0 -> "Dia hutang kamu"
                    c.netBalance < 0 -> "Kamu hutang dia"
                    else -> "Saldo impas dua arah"
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                if (c.mutualOffsetAmount > 0) {
                    Spacer(Modifier.height(4.dp))
                    StatusPill("Bisa Saling Potong", ext.warningSoft, ext.warning)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                RupiahText(
                    amount = kotlin.math.abs(c.netBalance),
                    blurred = blurred,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = netColor
                )
                Icon(AppIcons.ChevronRight, contentDescription = null, tint = ext.mutedText, modifier = Modifier.size(18.dp))
            }
        }
    }
}
