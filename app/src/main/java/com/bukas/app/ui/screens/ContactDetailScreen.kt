package com.bukas.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(AppIcons.Back, contentDescription = "Kembali")
                }
                Spacer(Modifier.width(4.dp))
                ContactAvatar(c.name, c.avatarColorHex, 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(c.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        c.phoneNumber.ifBlank { "Nomor WhatsApp belum diisi" },
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
                TextButton(onClick = { showEditContact = true }) { Text("Edit") }
            }
        }

        // Solid clean balance card
        item {
            val isPositive = c.netBalance > 0
            val isZero = c.netBalance == 0L
            val accent = when {
                isZero -> MaterialTheme.colorScheme.onSurface
                isPositive -> ext.income
                else -> ext.expense
            }
            GroupedSurface(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = when {
                            isZero -> "Saldo bersih impas"
                            isPositive -> "${c.name} hutang kamu"
                            else -> "Kamu hutang ${c.name}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText
                    )
                    RupiahText(
                        amount = kotlin.math.abs(c.netBalance),
                        blurred = blurred,
                        style = MaterialTheme.typography.displaySmall,
                        color = accent
                    )
                    Text(
                        text = if (blurred) "Nominal sedang disembunyikan"
                        else "Hutangku ${Formatters.rupiah(c.totalIOwe)}, piutang ${Formatters.rupiah(c.totalOwedToMe)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onOpenWaSheet,
                        shape = RoundedCornerShape(14.dp),
                        enabled = !isZero || detail.activeDebts.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(AppIcons.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Kirim pesan WA & kartu PNG", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (c.mutualOffsetAmount > 0) {
            item {
                GroupedSurface {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(ext.warning)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bisa saling potong", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (blurred) "Potong dua arah tanpa transfer"
                                else "Langsung potong ${Formatters.rupiah(c.mutualOffsetAmount)} tanpa keluar saldo dompet",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onExecuteMutualOffset,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ext.warning, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.height(38.dp)
                        ) { Text("Potong") }
                    }
                }
            }
        }

        item {
            val ti = detail.trustInsight
            GroupedSurface {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(AppIcons.Shield, contentDescription = null, tint = ext.income, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ti.label, style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (ti.settledCount > 0) {
                                "${ti.onTimeRatePercent}% tepat waktu, rata-rata ${ti.avgDaysToSettle} hari (${ti.settledCount} lunas)"
                            } else {
                                "Riwayat ketepatan hanya terlihat olehmu"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                }
            }
        }

        if (detail.activeDebts.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Catatan aktif (${detail.activeDebts.size})", style = MaterialTheme.typography.titleMedium)
                    GroupedSurface {
                        detail.activeDebts.forEachIndexed { idx, debt ->
                            Column {
                                DebtListRow(
                                    debt = debt,
                                    blurred = blurred,
                                    todayEpochDay = today,
                                    onClick = { if (!debt.receiptImagePath.isNullOrBlank()) previewReceiptPath = debt.receiptImagePath },
                                    onPayClick = { onPayDebt(debt) },
                                    onWaClick = onOpenWaSheet
                                )
                                Row(
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                                ) {
                                    if (!debt.receiptImagePath.isNullOrBlank()) {
                                        TextButton(onClick = { previewReceiptPath = debt.receiptImagePath }) { Text("Lihat bukti") }
                                    }
                                    TextButton(onClick = { onDeleteDebt(debt.id) }) { Text("Hapus", color = ext.expense) }
                                }
                            }
                            if (idx < detail.activeDebts.lastIndex) {
                                HorizontalDivider(color = ext.border)
                            }
                        }
                    }
                }
            }
        }

        if (detail.payments.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Riwayat pembayaran", style = MaterialTheme.typography.titleMedium)
                    GroupedSurface {
                        detail.payments.forEachIndexed { idx, p ->
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.debtTitle, style = MaterialTheme.typography.titleSmall)
                                    val sub = buildString {
                                        append(p.method.label)
                                        append(", ")
                                        append(Formatters.dateId(p.paidEpochDay))
                                        if (!p.walletName.isNullOrBlank()) {
                                            append(", ")
                                            append(p.walletName)
                                        }
                                    }
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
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
                            if (idx < detail.payments.lastIndex) {
                                HorizontalDivider(color = ext.border, modifier = Modifier.padding(horizontal = 14.dp))
                            }
                        }
                    }
                }
            }
        }

        if (detail.settledDebts.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Riwayat lunas (${detail.settledDebts.size})", style = MaterialTheme.typography.titleMedium)
                    GroupedSurface {
                        detail.settledDebts.forEachIndexed { idx, debt ->
                            DebtListRow(
                                debt = debt,
                                blurred = blurred,
                                todayEpochDay = today,
                                onClick = { if (!debt.receiptImagePath.isNullOrBlank()) previewReceiptPath = debt.receiptImagePath }
                            )
                            if (idx < detail.settledDebts.lastIndex) {
                                HorizontalDivider(color = ext.border, modifier = Modifier.padding(horizontal = 14.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showEditContact) {
        var name by remember { mutableStateOf(c.name) }
        var phone by remember { mutableStateOf(c.phoneNumber) }
        var note by remember { mutableStateOf(c.note) }
        AlertDialog(
            onDismissRequest = { showEditContact = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = ext.cardBg,
            title = { Text("Edit kontak") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama") }, singleLine = true, shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Nomor WhatsApp") }, singleLine = true, shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan") }, singleLine = true, shape = RoundedCornerShape(10.dp))
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onUpdateContact(name, phone, note)
                        showEditContact = false
                    }
                }, shape = RoundedCornerShape(10.dp)) { Text("Simpan") }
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
            shape = RoundedCornerShape(20.dp),
            containerColor = ext.cardBg,
            title = { Text("Foto bukti") },
            text = {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Foto bukti",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Text("File gambar tidak ditemukan.")
                }
            },
            confirmButton = { TextButton(onClick = { previewReceiptPath = null }) { Text("Tutup") } }
        )
    }
}
