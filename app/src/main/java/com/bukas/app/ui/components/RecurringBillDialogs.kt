package com.bukas.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bukas.app.core.Formatters
import com.bukas.app.core.RecurringBillDto
import com.bukas.app.core.WalletDto
import com.bukas.app.ui.PaymentDraft
import com.bukas.app.ui.RecurringBillDraft
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.time.LocalDate

data class RecurringServicePreset(
    val id: String,
    val label: String,
    val code: String,
    val defaultCategory: String,
    val color: Color,
    val defaultDueDay: Int
)

object RecurringServices {
    val all = listOf(
        RecurringServicePreset("kos", "Kos / Sewa", "KS", "Tagihan", Color(0xFF0D7A5F), 1),
        RecurringServicePreset("pln", "Listrik PLN", "PLN", "Tagihan", Color(0xFFD97706), 20),
        RecurringServicePreset("wifi", "WiFi", "WF", "Tagihan", Color(0xFF1D4ED8), 20),
        RecurringServicePreset("pdam", "Air PDAM", "AIR", "Tagihan", Color(0xFF0284C7), 20),
        RecurringServicePreset("bpjs", "BPJS", "BPJ", "Tagihan", Color(0xFF047857), 10),
        RecurringServicePreset("spotify", "Spotify", "SP", "Hiburan", Color(0xFF15803D), 12),
        RecurringServicePreset("netflix", "Netflix", "NF", "Hiburan", Color(0xFFB91C1C), 15),
        RecurringServicePreset("youtube", "YouTube", "YT", "Hiburan", Color(0xFFDC2626), 15),
        RecurringServicePreset("icloud", "Cloud", "CL", "Hiburan", Color(0xFF334155), 5),
        RecurringServicePreset("data", "Paket Data", "DT", "Tagihan", Color(0xFF7C3AED), 25),
        RecurringServicePreset("other", "Lainnya", "RT", "Tagihan", Color(0xFF475569), 10)
    )

    fun resolve(serviceId: String?): RecurringServicePreset =
        all.firstOrNull { it.id == serviceId?.lowercase() } ?: all.last()
}

@Composable
fun RecurringServiceBadge(
    serviceId: String,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    val preset = RecurringServices.resolve(serviceId)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(preset.color.copy(alpha = 0.14f))
    ) {
        Text(
            text = preset.code,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = preset.color,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditRecurringBillSheet(
    existing: RecurringBillDto? = null,
    wallets: List<WalletDto>,
    draft: RecurringBillDraft? = null,
    onDraftChange: (RecurringBillDraft?) -> Unit = {},
    onResetDraft: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        serviceId: String,
        title: String,
        category: String,
        amount: Long,
        dueDay: Int,
        walletId: String?,
        note: String
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val ext = BukasThemeDefaults.colors
    val isEdit = existing != null
    val defaultWalletId = wallets.firstOrNull { it.isDefault }?.id
    val restored = remember {
        if (!isEdit && draft?.hasContent() == true) draft else null
    }
    var selectedPreset by remember {
        mutableStateOf(RecurringServices.resolve(existing?.serviceId ?: restored?.serviceId ?: "kos"))
    }
    var title by remember { mutableStateOf(existing?.title ?: restored?.title ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: restored?.category ?: selectedPreset.defaultCategory) }
    var amountText by remember { mutableStateOf(existing?.amount?.toString() ?: restored?.amountText ?: "") }
    var dueDay by remember { mutableIntStateOf(existing?.dueDayOfMonth ?: restored?.dueDay ?: selectedPreset.defaultDueDay) }
    var walletId by remember {
        mutableStateOf(
            existing?.walletId
                ?: restored?.walletId?.takeIf { id -> wallets.any { it.id == id } }
                ?: defaultWalletId
        )
    }
    var note by remember { mutableStateOf(existing?.note ?: restored?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    val currentDraft = RecurringBillDraft(
        serviceId = selectedPreset.id,
        title = title,
        category = category,
        amountText = amountText,
        dueDay = dueDay,
        walletId = walletId,
        note = note
    )
    LaunchedEffect(isEdit, currentDraft) {
        if (!isEdit) {
            onDraftChange(currentDraft.takeIf { it.hasContent() })
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isEdit) "Edit tagihan rutin" else "Tambah tagihan rutin",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (!isEdit && currentDraft.hasContent()) {
                    TextButton(
                        onClick = {
                            val defaultPreset = RecurringServices.resolve("kos")
                            selectedPreset = defaultPreset
                            title = ""
                            category = defaultPreset.defaultCategory
                            amountText = ""
                            dueDay = defaultPreset.defaultDueDay
                            walletId = defaultWalletId
                            note = ""
                            error = null
                            onResetDraft()
                        }
                    ) {
                        Text("Reset", color = ext.mutedText)
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecurringServices.all.forEach { preset ->
                    val selected = selectedPreset.id == preset.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) preset.color.copy(alpha = 0.12f) else ext.softBg)
                            .border(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) preset.color else ext.border,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                selectedPreset = preset
                                if (!isEdit) {
                                    title = if (preset.id == "other") "" else preset.label
                                    category = preset.defaultCategory
                                    dueDay = preset.defaultDueDay
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 9.dp)
                    ) {
                        RecurringServiceBadge(preset.id, 32.dp)
                        Spacer(Modifier.height(5.dp))
                        Text(
                            preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; error = null },
                label = { Text("Nama tagihan") },
                placeholder = { Text("WiFi Biznet, Kos, Spotify...") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() }; error = null },
                label = { Text("Nominal per bulan (Rp)") },
                visualTransformation = RupiahVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            var showCategoryMenu by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCategoryMenu = true }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Kategori", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                Box {
                    Surface(
                        onClick = { showCategoryMenu = true },
                        shape = RoundedCornerShape(10.dp),
                        color = ext.softBg,
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = "Pilih kategori",
                                tint = ext.mutedText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false },
                        containerColor = ext.cardBg
                    ) {
                        listOf("Tagihan", "Hiburan", "Rumah", "Internet", "Lainnya").forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    showCategoryMenu = false
                                }
                            )
                        }
                    }
                }
            }

            DayOfMonthField(
                label = "Jatuh tempo",
                day = dueDay,
                onDayChange = { dueDay = it }
            )

            if (wallets.isNotEmpty()) {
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
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan (opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = ext.expense)
            }

            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (title.isBlank()) { error = "Nama tagihan wajib diisi"; return@Button }
                    if (amt <= 0L) { error = "Nominal harus lebih dari 0"; return@Button }
                    onSave(existing?.id, selectedPreset.id, title.trim(), category, amt, dueDay, walletId, note.trim())
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(if (isEdit) "Simpan perubahan" else "Simpan tagihan", fontWeight = FontWeight.Bold)
            }

            if (existing != null && onDelete != null) {
                TextButton(
                    onClick = { onDelete(existing.id) },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Hapus tagihan rutin", color = ext.expense)
                }
            }
        }
    }
}

@Composable
fun PayRecurringBillDialog(
    bill: RecurringBillDto,
    wallets: List<WalletDto>,
    draft: PaymentDraft? = null,
    onDraftChange: (PaymentDraft?) -> Unit = {},
    onResetDraft: () -> Unit = {},
    onDismiss: () -> Unit,
    onConfirm: (amount: Long, paidEpochDay: Long, affectWallet: Boolean, walletId: String?, note: String) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val today = remember { LocalDate.now().toEpochDay() }
    val targetKey = "rec:${bill.id}"
    val defaultAmount = bill.amount.toString()
    val defaultWalletId = bill.walletId ?: wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id
    val restored = remember(targetKey) { draft?.takeIf { it.targetKey == targetKey } }

    var amountText by remember(targetKey) { mutableStateOf(restored?.amountText ?: defaultAmount) }
    var paidEpochDay by remember(targetKey) { mutableLongStateOf(restored?.paidEpochDay ?: today) }
    var affectWallet by remember(targetKey) { mutableStateOf(restored?.affectWallet ?: true) }
    var walletId by remember(targetKey) {
        mutableStateOf(
            restored?.walletId?.takeIf { id -> wallets.any { it.id == id } } ?: defaultWalletId
        )
    }
    var note by remember(targetKey) { mutableStateOf(restored?.noteText ?: "") }

    val currentDraft = PaymentDraft(
        targetKey = targetKey,
        amountText = amountText,
        paidEpochDay = paidEpochDay,
        noteText = note,
        affectWallet = affectWallet,
        walletId = walletId,
        receiptPath = null
    )
    LaunchedEffect(currentDraft) {
        onDraftChange(currentDraft.takeIf { it.hasChanges(defaultAmount, defaultWalletId, today) })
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
                Text("Bayar ${bill.title}", modifier = Modifier.weight(1f))
                if (currentDraft.hasChanges(defaultAmount, defaultWalletId, today)) {
                    TextButton(
                        onClick = {
                            amountText = defaultAmount
                            paidEpochDay = today
                            affectWallet = true
                            walletId = defaultWalletId
                            note = ""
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
                    "Tagihan rutin ${Formatters.rupiah(bill.amount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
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
                    value = note,
                    onValueChange = { note = it },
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (amt > 0L) onConfirm(amt, paidEpochDay, affectWallet, walletId, note.trim())
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Bayar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
