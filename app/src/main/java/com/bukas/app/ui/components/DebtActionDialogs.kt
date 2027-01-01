package com.bukas.app.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.time.LocalDate
import java.util.UUID

@Composable
fun PartialPaymentDialog(
    debt: DebtDto,
    wallets: List<WalletDto>,
    onDismiss: () -> Unit,
    onConfirm: (amount: Long, paidEpochDay: Long, note: String, affectWallet: Boolean, walletId: String?, receiptPath: String?) -> Unit
) {
    val context = LocalContext.current
    val ext = BukasThemeDefaults.colors
    var amountText by remember { mutableStateOf(debt.remainingAmount.toString()) }
    var paidEpochDay by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var noteText by remember { mutableStateOf("") }
    var affectWallet by remember { mutableStateOf(true) }
    var walletId by remember { mutableStateOf(wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id) }
    var receiptPath by remember { mutableStateOf<String?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            receiptPath = Formatters.copyUriToInternalStorage(context, uri, "receipts", "bayar")
            Toast.makeText(context, "Bukti transfer terlampir", Toast.LENGTH_SHORT).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = ext.cardBg,
        title = {
            Text(if (debt.direction == DebtDirection.I_OWE) "Bayar atau cicil hutang" else "Catat pelunasan piutang")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "${debt.contactName}, sisa ${Formatters.rupiah(debt.remainingAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "25%" to (debt.remainingAmount / 4L).coerceAtLeast(1000L),
                        "50%" to (debt.remainingAmount / 2L).coerceAtLeast(1000L),
                        "Lunas" to debt.remainingAmount
                    ).forEach { (label, valAmt) ->
                        FilterChip(
                            selected = amountText == valAmt.toString(),
                            onClick = { amountText = valAmt.toString() },
                            label = { Text(label) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                    label = { Text("Nominal dibayar (Rp)") },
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
                    Text("Catat ke saldo dompet", style = MaterialTheme.typography.bodySmall)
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
                    Text(if (receiptPath != null) "Bukti terlampir" else "Lampirkan bukti transfer")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (amt > 0L) onConfirm(amt, paidEpochDay, noteText, affectWallet, walletId, receiptPath)
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun MutualOffsetConfirmDialog(
    candidate: MutualOffsetCandidateDto,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val ext = BukasThemeDefaults.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = ext.cardBg,
        title = { Text("Saling potong") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ext.softBg)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(AppIcons.ArrowUpRight, contentDescription = "Hutang", tint = ext.expense, modifier = Modifier.size(14.dp))
                        RupiahText(
                            amount = candidate.totalIOwe,
                            blurred = false,
                            compact = true,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ext.expense
                        )
                    }
                    Icon(AppIcons.Transfer, contentDescription = null, tint = ext.warning, modifier = Modifier.size(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(AppIcons.ArrowDownLeft, contentDescription = "Piutang", tint = ext.income, modifier = Modifier.size(14.dp))
                        RupiahText(
                            amount = candidate.totalOwedToMe,
                            blurred = false,
                            compact = true,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ext.income
                        )
                    }
                }
                HorizontalDivider(color = ext.border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dipotong", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    RupiahText(
                        amount = candidate.offsetAmount,
                        blurred = false,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ext.warning
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sisa", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    when (candidate.netAfterDirection) {
                        "SETTLED" -> StatusPill("Impas", ext.incomeSoft, ext.income)
                        "OWED_TO_ME" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(AppIcons.ArrowDownLeft, contentDescription = "Piutang", tint = ext.income, modifier = Modifier.size(13.dp))
                            RupiahText(candidate.netAfterAmount, false, MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), ext.income)
                        }
                        else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(AppIcons.ArrowUpRight, contentDescription = "Hutang", tint = ext.expense, modifier = Modifier.size(13.dp))
                            RupiahText(candidate.netAfterAmount, false, MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), ext.expense)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, shape = RoundedCornerShape(10.dp)) {
                Text("Potong")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun AddEditWalletDialog(
    existing: WalletDto? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, type: WalletType, colorHex: String, initialBalance: Long, isDefault: Boolean) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    var type by remember { mutableStateOf(existing?.walletType ?: WalletType.BANK) }
    var selectedBrand by remember {
        mutableStateOf(
            existing?.let { IndonesianBrands.resolve(it.name, it.walletType) }
                ?: IndonesianBrands.banks.first()
        )
    }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var balanceText by remember { mutableStateOf((existing?.initialBalance ?: 0L).toString()) }
    var isDefault by remember { mutableStateOf(existing?.isDefault ?: false) }

    val availableBrands = IndonesianBrands.forWalletType(type)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = ext.cardBg,
        title = { Text(if (existing == null) "Tambah dompet baru" else "Edit dompet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(WalletType.BANK, WalletType.EWALLET, WalletType.CASH).forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                val first = IndonesianBrands.forWalletType(t).first()
                                selectedBrand = first
                                if (existing == null && (name.isBlank() || IndonesianBrands.allTransferBrands.any { it.displayName == name } || name == "Tunai")) {
                                    name = first.displayName
                                }
                            },
                            label = { Text(t.label) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }

                if (type != WalletType.CASH) {
                    BrandPickerSection(
                        brands = availableBrands,
                        selectedBrandId = selectedBrand.id,
                        onSelect = { brand ->
                            selectedBrand = brand
                            name = brand.displayName
                        }
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama dompet") },
                    placeholder = { Text("Contoh: BCA Gaji, GoPay") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it.filter { c -> c.isDigit() || c == '-' } },
                    label = { Text("Saldo awal (Rp)") },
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
                    Text("Jadikan dompet utama", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isDefault, onCheckedChange = { isDefault = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalName = name.trim().ifBlank { selectedBrand.displayName }
                    val brandColor = IndonesianBrands.resolve(finalName, type).hexColor
                    onSave(finalName, type, brandColor, balanceText.toLongOrNull() ?: 0L, isDefault)
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun TransferDialog(
    wallets: List<WalletDto>,
    onDismiss: () -> Unit,
    onConfirm: (fromId: String, toId: String, amount: Long, occurredEpochDay: Long, note: String) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    var fromId by remember { mutableStateOf(wallets.firstOrNull()?.id ?: "") }
    var toId by remember { mutableStateOf(wallets.getOrNull(1)?.id ?: wallets.firstOrNull()?.id ?: "") }
    var amountText by remember { mutableStateOf("") }
    var occurredEpochDay by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var noteText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = ext.cardBg,
        title = { Text("Transfer antar dompet") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Dari dompet", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    wallets.forEach { w ->
                        val brand = IndonesianBrands.resolve(w.name, w.walletType)
                        FilterChip(
                            selected = fromId == w.id,
                            onClick = { fromId = w.id },
                            leadingIcon = { BrandIconBadge(brand = brand, size = 20.dp) },
                            label = { Text(w.name) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
                Text("Ke dompet", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    wallets.forEach { w ->
                        val brand = IndonesianBrands.resolve(w.name, w.walletType)
                        FilterChip(
                            selected = toId == w.id,
                            onClick = { toId = w.id },
                            leadingIcon = { BrandIconBadge(brand = brand, size = 20.dp) },
                            label = { Text(w.name) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                TransactionDateField(
                    label = "Tanggal transfer",
                    epochDay = occurredEpochDay,
                    onEpochDayChange = { occurredEpochDay = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (amt > 0L && fromId.isNotBlank() && toId.isNotBlank() && fromId != toId) {
                        onConfirm(fromId, toId, amt, occurredEpochDay, noteText)
                    }
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Simpan transfer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun AddPaymentAccountDialog(
    onDismiss: () -> Unit,
    onAdd: (PaymentAccountDto) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    var selectedBrand by remember { mutableStateOf(IndonesianBrands.banks.first()) }
    var bankName by remember { mutableStateOf("BCA") }
    var number by remember { mutableStateOf("") }
    var holder by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = ext.cardBg,
        title = { Text("Tambah rekening atau e-wallet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BrandPickerSection(
                    brands = IndonesianBrands.allTransferBrands,
                    selectedBrandId = selectedBrand.id,
                    onSelect = { brand ->
                        selectedBrand = brand
                        bankName = brand.displayName
                    }
                )
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = { Text("Nama bank / e-wallet") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Nomor rekening / HP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = holder,
                    onValueChange = { holder = it },
                    label = { Text("Atas nama (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (bankName.isNotBlank() && number.isNotBlank()) {
                        onAdd(
                            PaymentAccountDto(
                                id = UUID.randomUUID().toString(),
                                bankName = bankName.trim(),
                                accountNumber = number.trim(),
                                accountHolder = holder.trim()
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Tambah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
