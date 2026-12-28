package com.bukas.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.ui.components.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.io.File
import java.time.LocalDate

@Composable
fun ContactDetailScreen(
    detail: ContactDetailDto,
    blurred: Boolean,
    onBack: () -> Unit,
    onUpdateContact: (name: String, phone: String, note: String) -> Unit,
    onOpenWaSheet: () -> Unit,
    onPayDebt: (DebtDto) -> Unit,
    onDeleteDebt: (String) -> Unit,
    onExecuteMutualOffset: () -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val c = detail.summary
    val today = LocalDate.now().toEpochDay()
    var showEditContact by remember { mutableStateOf(false) }
    var previewReceiptPath by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(AppIcons.Back, contentDescription = "Kembali")
                }
                ContactAvatar(c.name, c.avatarColorHex, 42.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(c.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        c.phoneNumber.ifBlank { "Belum ada nomor WA" },
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
                TextButton(onClick = { showEditContact = true }) { Text("Edit") }
            }
        }

        // Net balance card
        item {
            val isPositive = c.netBalance > 0
            val isZero = c.netBalance == 0L
            val accent = when {
                isZero -> ext.mutedText
                isPositive -> ext.income
                else -> ext.expense
            }
            val bg = when {
                isZero -> ext.softBg
                isPositive -> ext.incomeSoft
                else -> ext.expenseSoft
            }
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = bg),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = when {
                            isZero -> "Saldo Bersih Impas"
                            isPositive -> "Posisi Bersih: ${c.name} hutang kamu"
                            else -> "Posisi Bersih: Kamu hutang ${c.name}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                    RupiahText(
                        amount = kotlin.math.abs(c.netBalance),
                        blurred = blurred,
                        style = MaterialTheme.typography.displaySmall,
                        color = accent
                    )
                    Text(
                        text = if (blurred) "Ketuk mata di Beranda untuk melihat nominal"
                        else "Hutangku ${Formatters.rupiah(c.totalIOwe)} • Piutang ${Formatters.rupiah(c.totalOwedToMe)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = onOpenWaSheet,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        enabled = !isZero || detail.activeDebts.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(AppIcons.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pesan WA Anti-Sungkan & Kartu PNG", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Mutual offset banner
        if (c.mutualOffsetAmount > 0) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.warningSoft),
                    border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bisa Saling Potong!", style = MaterialTheme.typography.titleSmall, color = ext.warning)
                            Text(
                                if (blurred) "Potong dua arah tanpa transfer"
                                else "Langsung potong ${Formatters.rupiah(c.mutualOffsetAmount)} tanpa keluar uang dompet.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(
                            onClick = onExecuteMutualOffset,
                            colors = ButtonDefaults.buttonColors(containerColor = ext.warning),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Potong")
                        }
                    }
                }
            }
        }

        // Private Trust Insight
        item {
            val ti = detail.trustInsight
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Trust Insight Pribadi", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                        Text(ti.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            if (ti.settledCount > 0) {
                                "${ti.onTimeRatePercent}% tepat waktu • rata-rata ${ti.avgDaysToSettle} hari (${ti.settledCount} lunas)"
                            } else {
                                "Hanya terlihat olehmu di perangkat ini"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    Icon(AppIcons.Shield, contentDescription = null, tint = ext.income)
                }
            }
        }

        // Active Debts
        if (detail.activeDebts.isNotEmpty()) {
            item { SectionHeader(title = "Catatan Aktif (${detail.activeDebts.size})") }
            items(detail.activeDebts, key = { it.id }) { debt ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DebtCardItem(
                        debt = debt,
                        blurred = blurred,
                        todayEpochDay = today,
                        onClick = { if (!debt.receiptImagePath.isNullOrBlank()) previewReceiptPath = debt.receiptImagePath },
                        onPayClick = { onPayDebt(debt) },
                        onWaClick = onOpenWaSheet
                    )
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        if (!debt.receiptImagePath.isNullOrBlank()) {
                            TextButton(onClick = { previewReceiptPath = debt.receiptImagePath }) {
                                Text("Lihat Bukti")
                            }
                        }
                        TextButton(onClick = { onDeleteDebt(debt.id) }) {
                            Text("Hapus", color = ext.expense)
                        }
                    }
                }
            }
        }

        // Payment history
        if (detail.payments.isNotEmpty()) {
            item { SectionHeader(title = "Riwayat Cicilan & Saling Potong") }
            items(detail.payments, key = { it.id }) { p ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                    border = BorderStroke(1.dp, ext.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.debtTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${p.method.label} • ${Formatters.dateId(p.paidEpochDay)}" + (if (!p.walletName.isNullOrBlank()) " • ${p.walletName}" else ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                            if (p.note.isNotBlank()) {
                                Text(p.note, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                        }
                        RupiahText(
                            amount = p.amount,
                            blurred = blurred,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (p.method == PaymentMethod.MUTUAL_OFFSET) ext.warning else ext.income
                        )
                    }
                }
            }
        }

        // Settled Debts
        if (detail.settledDebts.isNotEmpty()) {
            item { SectionHeader(title = "Riwayat Lunas (${detail.settledDebts.size})") }
            items(detail.settledDebts, key = { "st_${it.id}" }) { debt ->
                DebtCardItem(
                    debt = debt,
                    blurred = blurred,
                    todayEpochDay = today,
                    onClick = { if (!debt.receiptImagePath.isNullOrBlank()) previewReceiptPath = debt.receiptImagePath }
                )
            }
        }

        item { Spacer(Modifier.height(36.dp)) }
    }

    if (showEditContact) {
        var name by remember { mutableStateOf(c.name) }
        var phone by remember { mutableStateOf(c.phoneNumber) }
        var note by remember { mutableStateOf(c.note) }
        AlertDialog(
            onDismissRequest = { showEditContact = false },
            title = { Text("Edit Kontak") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Nomor WA (cth: 0812...)") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onUpdateContact(name, phone, note)
                        showEditContact = false
                    }
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showEditContact = false }) { Text("Batal") } }
        )
    }

    previewReceiptPath?.let { path ->
        val bmp = remember(path) {
            runCatching { File(path).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath) } }.getOrNull()
        }
        AlertDialog(
            onDismissRequest = { previewReceiptPath = null },
            title = { Text("Foto Bukti Lokal") },
            text = {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Foto Bukti",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Text("File gambar tidak ditemukan.")
                }
            },
            confirmButton = { TextButton(onClick = { previewReceiptPath = null }) { Text("Tutup") } }
        )
    }
}
