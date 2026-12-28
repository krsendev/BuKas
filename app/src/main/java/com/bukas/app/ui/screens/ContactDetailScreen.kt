package com.bukas.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
                    if (c.phoneNumber.isNotBlank()) {
                        Text(c.phoneNumber, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    } else {
                        Text(
                            "+ Nomor WA",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { showEditContact = true }
                        )
                    }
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
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        when {
                            isZero -> Text("Impas", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                            isPositive -> {
                                Icon(AppIcons.ArrowDownLeft, contentDescription = null, tint = ext.income, modifier = Modifier.size(14.dp))
                                Text("Piutang", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                            }
                            else -> {
                                Icon(AppIcons.ArrowUpRight, contentDescription = null, tint = ext.expense, modifier = Modifier.size(14.dp))
                                Text("Hutang", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                            }
                        }
                    }
                    RupiahText(
                        amount = kotlin.math.abs(c.netBalance),
                        blurred = blurred,
                        style = MaterialTheme.typography.displaySmall,
                        color = accent
                    )
                    if (c.totalIOwe > 0L || c.totalOwedToMe > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(AppIcons.ArrowUpRight, contentDescription = "Hutang", tint = ext.expense, modifier = Modifier.size(13.dp))
                                RupiahText(
                                    amount = c.totalIOwe,
                                    blurred = blurred,
                                    compact = true,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = ext.mutedText
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(AppIcons.ArrowDownLeft, contentDescription = "Piutang", tint = ext.income, modifier = Modifier.size(13.dp))
                                RupiahText(
                                    amount = c.totalOwedToMe,
                                    blurred = blurred,
                                    compact = true,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = ext.mutedText
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onOpenWaSheet,
                        shape = RoundedCornerShape(14.dp),
                        enabled = !isZero || detail.activeDebts.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(AppIcons.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Kirim WA & kartu", fontWeight = FontWeight.Bold)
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
                                .height(28.dp)
                                .clip(RoundedCornerShape(50))
                                .background(ext.warning)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("Saling potong", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ext.warningSoft)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(AppIcons.Transfer, contentDescription = null, tint = ext.warning, modifier = Modifier.size(12.dp))
                            Text(
                                text = if (blurred) "Rp •••" else Formatters.rupiahCompact(c.mutualOffsetAmount),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                                color = ext.warning
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onExecuteMutualOffset,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ext.warning, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp)
                        ) { Text("Potong") }
                    }
                }
            }
        }

        item {
            val ti = detail.trustInsight
            GroupedSurface {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.Shield, contentDescription = null, tint = ext.income, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(ti.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (ti.settledCount > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ext.incomeSoft)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(AppIcons.Check, contentDescription = null, tint = ext.income, modifier = Modifier.size(12.dp))
                                Text(
                                    "${ti.onTimeRatePercent}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                                    color = ext.income
                                )
                            }
                            StatusPill(
                                "${String.format("%.1f", ti.avgDaysToSettle).replace('.', ',')} hr",
                                ext.softBg,
                                MaterialTheme.colorScheme.onSurface
                            )
                            StatusPill(
                                "${ti.settledCount} lunas",
                                ext.softBg,
                                ext.mutedText
                            )
                        } else {
                            StatusPill("0 lunas", ext.softBg, ext.mutedText)
                        }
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(p.method.label, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                        if (!p.walletName.isNullOrBlank()) {
                                            StatusPill(p.walletName, ext.softBg, ext.mutedText)
                                        }
                                    }
                                    if (p.note.isNotBlank()) {
                                        Text(p.note, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    RupiahText(
                                        amount = p.amount,
                                        blurred = blurred,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (p.method == PaymentMethod.MUTUAL_OFFSET) ext.warning else ext.income
                                    )
                                    Text(
                                        Formatters.dateShortId(p.paidEpochDay),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.mutedText
                                    )
                                }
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
