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
import com.bukas.app.ui.InstallmentDraft
import com.bukas.app.ui.PaymentDraft
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditInstallmentSheet(
    existing: InstallmentPlanDto? = null,
    initialOngoingMode: Boolean = false,
    initialTitle: String = "",
    initialMonthlyAmount: Long? = null,
    initialTenorMonths: Int? = null,
    monthlyIncome: Long = 0L,
    existingMonthlyCommit: Long = 0L,
    draft: InstallmentDraft? = null,
    onDraftChange: (InstallmentDraft?) -> Unit = {},
    onResetDraft: () -> Unit = {},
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
    val hasExplicitPrefill = initialTitle.isNotBlank() ||
        (initialMonthlyAmount != null && initialMonthlyAmount > 0L) ||
        initialTenorMonths != null
    val restored = remember {
        if (!isEdit && !hasExplicitPrefill && draft?.hasContent() == true) draft else null
    }
    val initialBrand = existing?.let { InstallmentProviders.resolve(it.providerId, it.providerName) }
        ?: restored?.selectedBrandId?.let { id -> InstallmentProviders.all.firstOrNull { it.id == id } }
        ?: InstallmentProviders.all.first()
    val defaultNextDueDay = YearMonth.now()
        .atDay(InstallmentProviders.all.first().defaultDueDay.coerceIn(1, YearMonth.now().lengthOfMonth()))
        .toEpochDay()

    var category by remember {
        mutableStateOf(
            restored?.categoryName?.let { runCatching { InstallmentProviderCategory.valueOf(it) }.getOrNull() }
                ?: initialBrand.category
        )
    }
    var selectedBrand by remember { mutableStateOf(initialBrand) }
    var customProviderName by remember {
        mutableStateOf(
            when {
                existing != null && (initialBrand.id == "credit_card" || initialBrand.id == "other") -> existing.providerName
                restored != null -> restored.customProviderName
                else -> ""
            }
        )
    }
    var title by remember { mutableStateOf(existing?.title ?: restored?.title ?: initialTitle) }
    var isOngoingMode by remember { mutableStateOf(!isEdit && (restored?.isOngoingMode ?: initialOngoingMode)) }
    var amountMode by remember { mutableStateOf(restored?.amountMode ?: "MONTHLY") } // MONTHLY | TOTAL
    var amountText by remember {
        mutableStateOf(
            when {
                existing != null -> ""
                restored != null -> restored.amountText
                initialMonthlyAmount != null && initialMonthlyAmount > 0L -> initialMonthlyAmount.toString()
                else -> ""
            }
        )
    }
    val defaultTenor = existing?.tenorMonths ?: initialTenorMonths ?: if (!isEdit && initialOngoingMode) 12 else 6
    var customTenorText by remember { mutableStateOf(restored?.customTenorText ?: defaultTenor.toString()) }
    var dueDay by remember { mutableIntStateOf(existing?.dueDayOfMonth ?: initialBrand.defaultDueDay) }
    var nextDueEpochDay by remember {
        mutableLongStateOf(
            restored?.nextDueEpochDay
                ?: YearMonth.now()
                    .atDay(initialBrand.defaultDueDay.coerceIn(1, YearMonth.now().lengthOfMonth()))
                    .toEpochDay()
        )
    }
    var alreadyPaidCount by remember {
        mutableIntStateOf(
            if (isEdit) 0 else (restored?.alreadyPaidCount ?: if (initialOngoingMode) 1 else 0)
        )
    }
    var note by remember { mutableStateOf(existing?.note ?: restored?.note ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val currentDraft = InstallmentDraft(
        categoryName = category.name,
        selectedBrandId = selectedBrand.id,
        customProviderName = customProviderName,
        title = title,
        isOngoingMode = isOngoingMode,
        amountMode = amountMode,
        amountText = amountText,
        customTenorText = customTenorText,
        nextDueEpochDay = nextDueEpochDay,
        alreadyPaidCount = alreadyPaidCount,
        note = note
    )
    LaunchedEffect(isEdit, currentDraft) {
        if (!isEdit) {
            onDraftChange(currentDraft.takeIf { it.hasContent() })
        }
    }

    val parsedTenor = customTenorText.toIntOrNull()
    val safeTenor = if (isEdit) existing!!.tenorMonths else (parsedTenor ?: 1).coerceIn(1, 120)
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
    val clampedAlreadyPaid = if (isOngoingMode) {
        alreadyPaidCount.coerceIn(0, (safeTenor - 1).coerceAtLeast(0))
    } else {
        0
    }
    val remainingCountPreview = (safeTenor - clampedAlreadyPaid).coerceAtLeast(1)
    val remainingAmountPreview = when {
        computedTotal <= 0L -> 0L
        clampedAlreadyPaid == 0 -> computedTotal
        else -> {
            val base = computedTotal / safeTenor
            base * remainingCountPreview
        }
    }
    val nextDueEpochPreview = nextDueEpochDay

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
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when {
                        isEdit -> "Edit cicilan"
                        isOngoingMode -> "Catat cicilan berjalan"
                        else -> "Tambah cicilan"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (!isEdit && currentDraft.hasContent()) {
                    TextButton(
                        onClick = {
                            val firstBrand = InstallmentProviders.all.first()
                            category = firstBrand.category
                            selectedBrand = firstBrand
                            customProviderName = ""
                            title = ""
                            isOngoingMode = initialOngoingMode
                            amountMode = "MONTHLY"
                            amountText = ""
                            customTenorText = (if (initialOngoingMode) 12 else 6).toString()
                            dueDay = firstBrand.defaultDueDay
                            nextDueEpochDay = defaultNextDueDay
                            alreadyPaidCount = if (initialOngoingMode) 1 else 0
                            note = ""
                            validationError = null
                            onResetDraft()
                        }
                    ) {
                        Text("Reset", color = ext.mutedText)
                    }
                }
            }

            if (!isEdit) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ext.softBg)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to "Cicilan baru", true to "Sudah berjalan").forEach { (ongoing, label) ->
                        val selected = isOngoingMode == ongoing
                        Surface(
                            onClick = {
                                isOngoingMode = ongoing
                                if (ongoing) {
                                    alreadyPaidCount = if (safeTenor > 1 && alreadyPaidCount == 0) {
                                        1
                                    } else {
                                        alreadyPaidCount.coerceIn(0, (safeTenor - 1).coerceAtLeast(0))
                                    }
                                } else {
                                    alreadyPaidCount = 0
                                }
                            },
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
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else ext.mutedText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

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
                            if (!isEdit) {
                                dueDay = first.defaultDueDay
                                val ym = YearMonth.from(LocalDate.ofEpochDay(nextDueEpochDay))
                                nextDueEpochDay = ym.atDay(first.defaultDueDay.coerceIn(1, ym.lengthOfMonth())).toEpochDay()
                            }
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
                    if (!isEdit) {
                        dueDay = brand.defaultDueDay
                        val ym = YearMonth.from(LocalDate.ofEpochDay(nextDueEpochDay))
                        nextDueEpochDay = ym.atDay(brand.defaultDueDay.coerceIn(1, ym.lengthOfMonth())).toEpochDay()
                    }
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.softBg)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("MONTHLY" to "Per bulan", "TOTAL" to "Total").forEach { (key, label) ->
                            val selected = amountMode == key
                            Surface(
                                onClick = { amountMode = key },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) ext.cardBg else Color.Transparent,
                                border = if (selected) BorderStroke(1.dp, ext.border) else null,
                                modifier = Modifier.weight(1f).height(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = {
                                amountText = it.filter { c -> c.isDigit() }
                                validationError = null
                            },
                            label = { Text(if (amountMode == "MONTHLY") "Nominal / bln (Rp)" else "Total cicilan (Rp)") },
                            visualTransformation = RupiahVisualTransformation,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1.45f)
                        )
                        OutlinedTextField(
                            value = customTenorText,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() }
                                customTenorText = clean
                                validationError = null
                                clean.toIntOrNull()?.let { v ->
                                    if (v in 1..120) {
                                        alreadyPaidCount = alreadyPaidCount.coerceIn(0, (v - 1).coerceAtLeast(0))
                                    }
                                }
                            },
                            label = { Text("Tenor (bln)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(0.85f)
                        )
                    }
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
                                Text(
                                    text = if (isOngoingMode) "Sisa ${remainingCountPreview}x" else "Total $safeTenor bln",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                                RupiahText(
                                    amount = if (isOngoingMode) remainingAmountPreview else computedTotal,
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

                TransactionDateField(
                    label = if (isOngoingMode) "Tagihan ke-${clampedAlreadyPaid + 1}" else "Tagihan pertama",
                    epochDay = nextDueEpochDay,
                    onEpochDayChange = { nextDueEpochDay = it }
                )

                if (isOngoingMode && safeTenor > 1) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.softBg)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sudah dibayar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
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
                                    modifier = Modifier.width(60.dp)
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
                        if (rawAmount > 0L) {
                            Text(
                                text = "Sisa ${remainingCountPreview}x (${Formatters.rupiah(remainingAmountPreview)})",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = if (clampedAlreadyPaid > 0) {
                                "Cicilan ke-1 s/d ke-$clampedAlreadyPaid ditandai lunas tanpa memotong saldo dompet."
                            } else {
                                "Belum ada cicilan yang lunas, tagihan dimulai dari ke-1."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText
                        )
                    }
                }
            } else {
                DayOfMonthField(
                    label = "Jatuh tempo",
                    day = dueDay,
                    onDayChange = { dueDay = it }
                )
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
                        if (parsedTenor == null || parsedTenor !in 1..120) {
                            validationError = "Isi tenor antara 1 sampai 120 bulan"
                            return@Button
                        }
                        if (computedTotal <= 0L || computedMonthly <= 0L) {
                            validationError = "Masukkan nominal cicilan lebih dari 0"
                            return@Button
                        }
                        val pickedDate = LocalDate.ofEpochDay(nextDueEpochDay)
                        onCreate(
                            selectedBrand.id,
                            finalProviderName,
                            cleanTitle,
                            computedTotal,
                            computedMonthly,
                            parsedTenor,
                            pickedDate.dayOfMonth,
                            pickedDate.year,
                            pickedDate.monthValue,
                            if (isOngoingMode) clampedAlreadyPaid else 0,
                            note.trim()
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(
                    text = when {
                        isEdit -> "Simpan perubahan"
                        isOngoingMode -> "Simpan cicilan berjalan"
                        else -> "Simpan cicilan"
                    },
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
    draft: PaymentDraft? = null,
    onDraftChange: (PaymentDraft?) -> Unit = {},
    onResetDraft: () -> Unit = {},
    onDismiss: () -> Unit,
    onConfirmSingle: (termId: String, amount: Long, paidEpochDay: Long, affectWallet: Boolean, walletId: String?, note: String, receiptPath: String?) -> Unit,
    onConfirmAll: (installmentId: String, paidEpochDay: Long, affectWallet: Boolean, walletId: String?, note: String, receiptPath: String?) -> Unit
) {
    val context = LocalContext.current
    val ext = BukasThemeDefaults.colors
    val isAll = term == null
    val today = remember { LocalDate.now().toEpochDay() }
    val targetKey = "inst:${plan.id}:${term?.id ?: "ALL"}"
    val defaultAmount = (term?.amount ?: plan.remainingAmount).toString()
    val defaultWalletId = wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id
    val restored = remember(targetKey) { draft?.takeIf { it.targetKey == targetKey } }

    var amountText by remember(targetKey) { mutableStateOf(restored?.amountText ?: defaultAmount) }
    var paidEpochDay by remember(targetKey) { mutableLongStateOf(restored?.paidEpochDay ?: today) }
    var noteText by remember(targetKey) { mutableStateOf(restored?.noteText ?: "") }
    var affectWallet by remember(targetKey) { mutableStateOf(restored?.affectWallet ?: true) }
    var walletId by remember(targetKey) {
        mutableStateOf(
            restored?.walletId?.takeIf { id -> wallets.any { it.id == id } } ?: defaultWalletId
        )
    }
    var receiptPath by remember(targetKey) { mutableStateOf(restored?.receiptPath) }

    val currentDraft = PaymentDraft(
        targetKey = targetKey,
        amountText = amountText,
        paidEpochDay = paidEpochDay,
        noteText = noteText,
        affectWallet = affectWallet,
        walletId = walletId,
        receiptPath = receiptPath
    )
    LaunchedEffect(currentDraft) {
        onDraftChange(currentDraft.takeIf { it.hasChanges(defaultAmount, defaultWalletId, today) })
    }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (isAll) "Lunasi ${plan.remainingCount} sisa cicilan"
                    else "Bayar cicilan ke-${term.termNumber}",
                    modifier = Modifier.weight(1f)
                )
                if (currentDraft.hasChanges(defaultAmount, defaultWalletId, today)) {
                    TextButton(
                        onClick = {
                            amountText = defaultAmount
                            paidEpochDay = today
                            noteText = ""
                            affectWallet = true
                            walletId = defaultWalletId
                            receiptPath = null
                            onResetDraft()
                        }
                    ) {
                        Text("Reset", color = ext.mutedText)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                        visualTransformation = RupiahVisualTransformation,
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
                TransactionDateField(
                    label = "Tanggal bayar",
                    epochDay = paidEpochDay,
                    onEpochDayChange = { paidEpochDay = it }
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
                        onConfirmAll(plan.id, paidEpochDay, affectWallet, walletId, noteText.trim(), receiptPath)
                    } else {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            onConfirmSingle(term.id, amt, paidEpochDay, affectWallet, walletId, noteText.trim(), receiptPath)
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
