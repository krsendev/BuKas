package com.bukas.app.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditInstallmentSheet(
    existing: InstallmentPlanDto? = null,
    initialTitle: String = "",
    initialMonthlyAmount: Long? = null,
    initialTenorMonths: Int? = null,
    monthlyIncome: Long = 0L,
    existingMonthlyCommit: Long = 0L,
    onDismiss: () -> Unit,
    onCreate: (
        providerId: String,
        providerName: String,
        title: String,
        totalAmount: Long,
        monthlyAmount: Long,
        tenorMonths: Int,
        dueDayOfMonth: Int,
        firstUnpaidYear: Int,
        firstUnpaidMonth: Int,
        alreadyPaidCount: Int,
        note: String
    ) -> Unit,
    onUpdate: (
        id: String,
        providerId: String,
        providerName: String,
        title: String,
        dueDayOfMonth: Int,
        note: String
    ) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val isEdit = existing != null
    val initialBrand = existing?.let { InstallmentProviders.resolve(it.providerId, it.providerName) }
        ?: InstallmentProviders.all.first()

    var category by remember { mutableStateOf(initialBrand.category) }
    var selectedBrand by remember { mutableStateOf(initialBrand) }
    var customProviderName by remember {
        mutableStateOf(
            if (existing != null && (initialBrand.id == "credit_card" || initialBrand.id == "other")) existing.providerName else ""
        )
    }
    var title by remember { mutableStateOf(existing?.title ?: initialTitle) }
    var amountMode by remember { mutableStateOf("MONTHLY") } // MONTHLY | TOTAL
    var amountText by remember { mutableStateOf(if (existing == null && initialMonthlyAmount != null && initialMonthlyAmount > 0L) initialMonthlyAmount.toString() else "") }
    var tenorMonths by remember { mutableIntStateOf(existing?.tenorMonths ?: initialTenorMonths ?: 6) }
    var customTenorText by remember { mutableStateOf((existing?.tenorMonths ?: initialTenorMonths ?: 6).toString()) }
    var dueDay by remember { mutableIntStateOf(existing?.dueDayOfMonth ?: initialBrand.defaultDueDay) }
    var startNextMonth by remember { mutableStateOf(false) }
    var alreadyPaidCount by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val safeTenor = tenorMonths.coerceIn(1, 120)
    val rawAmount = amountText.toLongOrNull() ?: 0L
    val computedMonthly = when {
        rawAmount <= 0L -> 0L
        amountMode == "MONTHLY" -> rawAmount
        else -> (rawAmount + safeTenor - 1L) / safeTenor
    }
    val computedTotal = when {
        rawAmount <= 0L -> 0L
        amountMode == "MONTHLY" -> rawAmount * safeTenor
        else -> rawAmount
    }
    val clampedAlreadyPaid = alreadyPaidCount.coerceIn(0, (safeTenor - 1).coerceAtLeast(0))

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
                text = if (isEdit) "Edit cicilan" else "Tambah cicilan",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Provider category segmented tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ext.softBg)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                InstallmentProviderCategory.entries.forEach { cat ->
                    val selected = category == cat
                    Surface(
                        onClick = {
                            category = cat
                            val first = InstallmentProviders.forCategory(cat).first()
                            selectedBrand = first
                            if (!isEdit) dueDay = first.defaultDueDay
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) ext.cardBg else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, ext.border) else null,
                        modifier = Modifier.weight(1f).height(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onSurface else ext.mutedText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            InstallmentProviderPicker(
                providers = InstallmentProviders.forCategory(category),
                selectedId = selectedBrand.id,
                onSelect = { brand ->
                    selectedBrand = brand
                    if (!isEdit) dueDay = brand.defaultDueDay
                    if (brand.id != "credit_card" && brand.id != "other") {
                        customProviderName = ""
                    }
                }
            )

            if (selectedBrand.id == "credit_card" || selectedBrand.id == "other") {
                OutlinedTextField(
                    value = customProviderName,
                    onValueChange = { customProviderName = it },
                    label = { Text(if (selectedBrand.id == "credit_card") "Nama bank / kartu kredit" else "Nama provider") },
                    placeholder = { Text(if (selectedBrand.id == "credit_card") "BCA Card, Mandiri..." else "Koperasi, Toko...") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text("Barang / keperluan") },
                placeholder = { Text("HP, monitor, tiket kereta...") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (!isEdit) {
                // Amount mode toggle: Per bulan vs Total
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MONTHLY" to "Per bulan", "TOTAL" to "Total").forEach { (key, label) ->
                            FilterChip(
                                selected = amountMode == key,
                                onClick = { amountMode = key },
                                label = { Text(label) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it.filter { c -> c.isDigit() }
                            validationError = null
                        },
                        label = { Text(if (amountMode == "MONTHLY") "Nominal per bulan (Rp)" else "Total cicilan (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    // Live 2-column calculation strip
                    if (rawAmount > 0L) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ext.softBg)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Per bulan", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                RupiahText(
                                    amount = computedMonthly,
                                    blurred = false,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Box(modifier = Modifier.width(1.dp).height(26.dp).background(ext.border))
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Total $safeTenor bln", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                RupiahText(
                                    amount = computedTotal,
                                    blurred = false,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (monthlyIncome > 0L) {
                            val newTotalCommit = existingMonthlyCommit + computedMonthly
                            val pct = (newTotalCommit.toDouble() / monthlyIncome.toDouble() * 100.0).toInt()
                            val (lbl, fg, bg) = when {
                                pct > 35 -> Triple("Beban $pct% (berat)", ext.expense, ext.expenseSoft)
                                pct > 20 -> Triple("Beban $pct% (hati-hati)", ext.warning, ext.warningSoft)
                                else -> Triple("Beban $pct% (aman)", ext.income, ext.incomeSoft)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg)
                                Text(
                                    "${Formatters.rupiahCompact(newTotalCommit)}/bln",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = fg
                                )
                            }
                        }
                    }
                }

                // Tenor presets + custom input
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tenor (bulan)", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 3, 6, 12, 18, 24).forEach { m ->
                            FilterChip(
                                selected = tenorMonths == m,
                                onClick = {
                                    tenorMonths = m
                                    customTenorText = m.toString()
                                    if (alreadyPaidCount >= m) alreadyPaidCount = (m - 1).coerceAtLeast(0)
                                },
                                label = { Text("${m}x") },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customTenorText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }
                            customTenorText = clean
                            clean.toIntOrNull()?.let { v ->
                                if (v in 1..120) {
                                    tenorMonths = v
                                    if (alreadyPaidCount >= v) alreadyPaidCount = (v - 1).coerceAtLeast(0)
                                }
                            }
                        },
                        label = { Text("Tenor kustom (1-120 bulan)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Due day of month
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Jatuh tempo bulanan", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { dueDay = (dueDay - 1).coerceAtLeast(1) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(34.dp)
                        ) { Text("-") }
                        Text(
                            text = "Tgl $dueDay",
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(56.dp)
                        )
                        OutlinedButton(
                            onClick = { dueDay = (dueDay + 1).coerceAtMost(31) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(34.dp)
                        ) { Text("+") }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 5, 10, 15, 25).forEach { d ->
                        FilterChip(
                            selected = dueDay == d,
                            onClick = { dueDay = d },
                            label = { Text("Tgl $d") },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            if (!isEdit) {
                // First unpaid month toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tagihan berikutnya", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !startNextMonth,
                            onClick = { startNextMonth = false },
                            label = { Text("Bulan ini") },
                            shape = RoundedCornerShape(50)
                        )
                        FilterChip(
                            selected = startNextMonth,
                            onClick = { startNextMonth = true },
                            label = { Text("Bulan depan") },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }

                // Already paid stepper
                if (safeTenor > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Sudah dibayar", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { alreadyPaidCount = (alreadyPaidCount - 1).coerceAtLeast(0) },
                                enabled = clampedAlreadyPaid > 0,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(34.dp)
                            ) { Text("-") }
                            Text(
                                text = "$clampedAlreadyPaid/$safeTenor",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(56.dp)
                            )
                            OutlinedButton(
                                onClick = { alreadyPaidCount = (alreadyPaidCount + 1).coerceAtMost(safeTenor - 1) },
                                enabled = clampedAlreadyPaid < safeTenor - 1,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(34.dp)
                            ) { Text("+") }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan (opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            validationError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.expense
                )
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val finalProviderName = when (selectedBrand.id) {
                        "credit_card", "other" -> customProviderName.trim().ifBlank { selectedBrand.displayName }
                        else -> selectedBrand.displayName
                    }
                    if (cleanTitle.isEmpty()) {
                        validationError = "Isi nama barang atau keperluan dulu"
                        return@Button
                    }
                    if (existing != null) {
                        onUpdate(existing.id, selectedBrand.id, finalProviderName, cleanTitle, dueDay, note.trim())
                    } else {
                        if (computedTotal <= 0L || computedMonthly <= 0L) {
                            validationError = "Masukkan nominal cicilan lebih dari 0"
                            return@Button
                        }
                        val todayDate = LocalDate.now()
                        val targetYm = if (startNextMonth) todayDate.plusMonths(1) else todayDate
                        onCreate(
                            selectedBrand.id,
                            finalProviderName,
                            cleanTitle,
                            computedTotal,
                            computedMonthly,
                            safeTenor,
                            dueDay,
                            targetYm.year,
                            targetYm.monthValue,
                            clampedAlreadyPaid,
                            note.trim()
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(
                    text = if (isEdit) "Simpan perubahan" else "Simpan cicilan",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun PayInstallmentDialog(
    plan: InstallmentPlanDto,
    term: InstallmentTermDto?, // null => settle all remaining terms
    wallets: List<WalletDto>,
    onDismiss: () -> Unit,
    onConfirmSingle: (termId: String, amount: Long, affectWallet: Boolean, walletId: String?, note: String, receiptPath: String?) -> Unit,
    onConfirmAll: (installmentId: String, affectWallet: Boolean, walletId: String?, note: String, receiptPath: String?) -> Unit
) {
    val context = LocalContext.current
    val ext = BukasThemeDefaults.colors
    val isAll = term == null
    var amountText by remember { mutableStateOf((term?.amount ?: plan.remainingAmount).toString()) }
    var noteText by remember { mutableStateOf("") }
    var affectWallet by remember { mutableStateOf(true) }
    var walletId by remember { mutableStateOf(wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id) }
    var receiptPath by remember { mutableStateOf<String?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            receiptPath = Formatters.copyUriToInternalStorage(context, uri, "receipts", "cicilan")
            Toast.makeText(context, "Bukti bayar terlampir", Toast.LENGTH_SHORT).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = ext.cardBg,
        title = {
            Text(
                if (isAll) "Lunasi ${plan.remainingCount} sisa cicilan"
                else "Bayar cicilan ke-${term.termNumber}"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${plan.providerName} - ${plan.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
                if (isAll) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.softBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Total pelunasan", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                        RupiahText(
                            amount = plan.remainingAmount,
                            blurred = false,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                        label = { Text("Nominal dibayar (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Potong saldo dompet", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = affectWallet, onCheckedChange = { affectWallet = it })
                }
                if (affectWallet && wallets.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        wallets.forEach { w ->
                            val brand = IndonesianBrands.resolve(w.name, w.walletType)
                            FilterChip(
                                selected = walletId == w.id,
                                onClick = { walletId = w.id },
                                leadingIcon = { BrandIconBadge(brand = brand, size = 20.dp) },
                                label = { Text(w.name) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { photoLauncher.launch("image/*") }) {
                    Icon(AppIcons.Camera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (receiptPath != null) "Bukti terlampir" else "Lampirkan bukti bayar")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isAll) {
                        onConfirmAll(plan.id, affectWallet, walletId, noteText.trim(), receiptPath)
                    } else {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            onConfirmSingle(term.id, amt, affectWallet, walletId, noteText.trim(), receiptPath)
                        }
                    }
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (isAll) "Lunasi" else "Bayar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
