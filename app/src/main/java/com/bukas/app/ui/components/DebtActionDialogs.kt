package com.bukas.app.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.util.UUID

@Composable
fun PartialPaymentDialog(
    debt: DebtDto,
    wallets: List<WalletDto>,
    onDismiss: () -> Unit,
    onConfirm: (amount: Long, note: String, affectWallet: Boolean, walletId: String?, receiptPath: String?) -> Unit
) {
    val context = LocalContext.current
    val ext = BukasThemeDefaults.colors
    var amountText by remember { mutableStateOf(debt.remainingAmount.toString()) }
    var noteText by remember { mutableStateOf("") }
    var affectWallet by remember { mutableStateOf(true) }
    var walletId by remember { mutableStateOf(wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id) }
    var receiptPath by remember { mutableStateOf<String?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            receiptPath = Formatters.copyUriToInternalStorage(context, uri, "receipts", "bayar")
            Toast.makeText(context, "Bukti transfer terlampir!", Toast.LENGTH_SHORT).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (debt.direction == DebtDirection.I_OWE) "Bayar / Cicil Hutang" else "Catat Pelunasan Piutang")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${debt.contactName} • Sisa ${Formatters.rupiah(debt.remainingAmount)}",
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
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                    label = { Text("Nominal dibayar (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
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
                            FilterChip(
                                selected = walletId == w.id,
                                onClick = { walletId = w.id },
                                label = { Text(w.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { photoLauncher.launch("image/*") }) {
                    Icon(AppIcons.Camera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (receiptPath != null) "Bukti terlampir ✓" else "Lampirkan bukti transfer")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toLongOrNull() ?: 0L
                if (amt > 0L) onConfirm(amt, noteText, affectWallet, walletId, receiptPath)
            }) {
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
        title = { Text("Saling Potong dengan ${candidate.contactName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "BuKas akan memotong saldo dua arah secara atomik tanpa mengurangi/menambah saldo dompet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
                Text("Hutangku: ${Formatters.rupiah(candidate.totalIOwe)}", style = MaterialTheme.typography.bodyMedium)
                Text("Piutang: ${Formatters.rupiah(candidate.totalOwedToMe)}", style = MaterialTheme.typography.bodyMedium)
                HorizontalDivider(color = ext.border)
                Text(
                    "Dipotong: ${Formatters.rupiah(candidate.offsetAmount)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = ext.warning,
                    fontWeight = FontWeight.Bold
                )
                val afterText = when (candidate.netAfterDirection) {
                    "SETTLED" -> "Sisa setelah potong: Impas (Rp0)!"
                    "OWED_TO_ME" -> "Sisa: ${candidate.contactName} hutang ${Formatters.rupiah(candidate.netAfterAmount)}"
                    else -> "Sisa: Kamu hutang ${Formatters.rupiah(candidate.netAfterAmount)}"
                }
                Text(afterText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Eksekusi Saling Potong")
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
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.walletType ?: WalletType.BANK) }
    var balanceText by remember { mutableStateOf((existing?.initialBalance ?: 0L).toString()) }
    var isDefault by remember { mutableStateOf(existing?.isDefault ?: false) }

    val colorHex = when (type) {
        WalletType.CASH -> "#0F6B54"
        WalletType.BANK -> "#2F5D8C"
        WalletType.EWALLET -> "#C98212"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Dompet Baru" else "Edit Dompet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama dompet (cth: SeaBank, DANA)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WalletType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it.filter { c -> c.isDigit() || c == '-' } },
                    label = { Text("Saldo awal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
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
            Button(onClick = {
                if (name.isNotBlank()) {
                    onSave(name.trim(), type, colorHex, balanceText.toLongOrNull() ?: 0L, isDefault)
                }
            }) {
                Text("Simpan")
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
    onConfirm: (fromId: String, toId: String, amount: Long, note: String) -> Unit
) {
    var fromId by remember { mutableStateOf(wallets.firstOrNull()?.id ?: "") }
    var toId by remember { mutableStateOf(wallets.getOrNull(1)?.id ?: wallets.firstOrNull()?.id ?: "") }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Transfer Antar Dompet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Dari dompet", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    wallets.forEach { w ->
                        FilterChip(selected = fromId == w.id, onClick = { fromId = w.id }, label = { Text(w.name) })
                    }
                }
                Text("Ke dompet", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    wallets.forEach { w ->
                        FilterChip(selected = toId == w.id, onClick = { toId = w.id }, label = { Text(w.name) })
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toLongOrNull() ?: 0L
                if (amt > 0L && fromId.isNotBlank() && toId.isNotBlank() && fromId != toId) {
                    onConfirm(fromId, toId, amt, noteText)
                }
            }) {
                Text("Simpan Transfer")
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
    var bankName by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var holder by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Rekening / E-Wallet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = { Text("Bank / E-Wallet (cth: BCA, GoPay)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Nomor Rekening / HP") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = holder,
                    onValueChange = { holder = it },
                    label = { Text("Atas Nama (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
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
            }) {
                Text("Tambah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
