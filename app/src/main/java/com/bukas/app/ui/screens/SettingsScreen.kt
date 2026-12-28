package com.bukas.app.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.ui.components.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SettingsScreen(
    settings: AppSettingsDto,
    wallets: List<WalletDto>,
    onUpdateSettings: ((AppSettingsDto) -> AppSettingsDto) -> Unit,
    onTestNotification: () -> Unit,
    onAddWallet: () -> Unit,
    onDeleteWallet: (String) -> Unit,
    onAddAccountClick: () -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onLoadSampleData: () -> Unit
) {
    val context = LocalContext.current
    val ext = BukasThemeDefaults.colors
    val scope = rememberCoroutineScope()
    var confirmSample by remember { mutableStateOf(false) }

    val qrisLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val saved = Formatters.copyUriToInternalStorage(context, uri, "qris", "qris")
            if (saved != null) {
                onUpdateSettings { it.copy(qrisImagePath = saved) }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                }.onSuccess {
                    Toast.makeText(context, "Backup JSON berhasil disimpan!", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Gagal menyimpan backup", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { text ->
                if (!text.isNullOrBlank()) onImportJson(text)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BukasMascotAvatar(size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Pengaturan", style = MaterialTheme.typography.headlineMedium)
                    Text("Atur BuKas sesuai kebiasaanmu", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
            }
        }

        // Offline Privacy Shield Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ext.incomeSoft),
                border = BorderStroke(1.dp, ext.income.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppIcons.Shield, contentDescription = null, tint = ext.income, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("100% Offline & Privat", style = MaterialTheme.typography.titleSmall, color = ext.income)
                        Text(
                            "Database lokal Rust rusqlite • Tanpa server, tanpa login, dan TANPA izin INTERNET di AndroidManifest.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Payday & Reminder
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pengingat & Hari Gajian", style = MaterialTheme.typography.titleMedium)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Aktifkan pengingat harian", style = MaterialTheme.typography.bodyMedium)
                            Text("Notifikasi H-1, Hari-H & Hari Gajian", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        Switch(
                            checked = settings.reminderEnabled,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(reminderEnabled = enabled) } }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tanggal gajian: setiap tgl ${settings.paydayOfMonth}", style = MaterialTheme.typography.bodyMedium)
                        Row {
                            IconButton(onClick = { onUpdateSettings { it.copy(paydayOfMonth = (it.paydayOfMonth - 1).coerceAtLeast(1)) } }) {
                                Text("−", style = MaterialTheme.typography.titleLarge)
                            }
                            IconButton(onClick = { onUpdateSettings { it.copy(paydayOfMonth = (it.paydayOfMonth + 1).coerceAtMost(31)) } }) {
                                Text("+", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Jam pengingat: %02d:%02d".format(settings.reminderHour, settings.reminderMinute),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row {
                            IconButton(onClick = { onUpdateSettings { it.copy(reminderHour = (it.reminderHour - 1 + 24) % 24) } }) {
                                Text("−", style = MaterialTheme.typography.titleLarge)
                            }
                            IconButton(onClick = { onUpdateSettings { it.copy(reminderHour = (it.reminderHour + 1) % 24) } }) {
                                Text("+", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onTestNotification,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(AppIcons.Bell, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tes Notifikasi Sekarang")
                    }
                }
            }
        }

        // Payment Accounts & QRIS
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Rekening & QRIS Kartu", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onAddAccountClick) { Text("+ Tambah") }
                    }
                    if (settings.paymentAccounts.isEmpty()) {
                        Text(
                            "Tambahkan rekening/e-wallet agar otomatis muncul di pesan WA Anti-Sungkan & Kartu PNG.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    } else {
                        settings.paymentAccounts.forEach { acc ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Text("${acc.bankName} • ${acc.accountNumber}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    if (acc.accountHolder.isNotBlank()) {
                                        Text("a.n. ${acc.accountHolder}", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                    }
                                }
                                IconButton(onClick = {
                                    onUpdateSettings { s ->
                                        s.copy(paymentAccounts = s.paymentAccounts.filterNot { it.id == acc.id })
                                    }
                                }) {
                                    Icon(AppIcons.Delete, contentDescription = "Hapus rekening", tint = ext.mutedText, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = ext.border)
                    val qrisBmp = remember(settings.qrisImagePath) {
                        settings.qrisImagePath?.let { path ->
                            runCatching { File(path).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath) } }.getOrNull()
                        }
                    }
                    if (qrisBmp != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Image(
                                bitmap = qrisBmp.asImageBitmap(),
                                contentDescription = "QRIS lokal",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, ext.border, RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("QRIS pribadi aktif", style = MaterialTheme.typography.titleSmall)
                                Text("Tampil otomatis di Kartu Tagihan PNG", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            }
                            TextButton(onClick = { onUpdateSettings { it.copy(qrisImagePath = null) } }) {
                                Text("Hapus", color = ext.expense)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { qrisLauncher.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(AppIcons.Camera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (qrisBmp != null) "Ganti Gambar QRIS" else "Upload Gambar QRIS Lokal")
                    }
                }
            }
        }

        // Appearance & Smart Nudge threshold
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tampilan & Batas Pengingat", style = MaterialTheme.typography.titleMedium)
                    Text("Tema Aplikasi", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SYSTEM" to "Sistem", "LIGHT" to "Terang", "DARK" to "Gelap").forEach { (k, label) ->
                            FilterChip(
                                selected = settings.themeMode == k,
                                onClick = { onUpdateSettings { it.copy(themeMode = k) } },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text("Batas Nudge Akumulasi Hutang Kecil", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(50_000L to "50rb", 100_000L to "100rb", 250_000L to "250rb", 500_000L to "500rb").forEach { (amt, label) ->
                            FilterChip(
                                selected = settings.microDebtThreshold == amt,
                                onClick = { onUpdateSettings { it.copy(microDebtThreshold = amt) } },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Wallets quick manage
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Kelola Dompet (${wallets.size})", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onAddWallet) { Text("+ Dompet") }
                    }
                    wallets.forEach { w ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${w.name} (${w.walletType.label})", style = MaterialTheme.typography.bodyMedium)
                            if (wallets.size > 1) {
                                IconButton(onClick = { onDeleteWallet(w.id) }) {
                                    Icon(AppIcons.Delete, contentDescription = "Hapus dompet", tint = ext.mutedText, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Backup & Demo Data
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardBg),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Backup & Data Contoh", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("bukas_backup_${java.time.LocalDate.now()}.json") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Export JSON") }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Import JSON") }
                    }
                    Button(
                        onClick = { confirmSample = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ext.warningSoft, contentColor = ext.warning),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Muat Data Contoh (Demo)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }

    if (confirmSample) {
        AlertDialog(
            onDismissRequest = { confirmSample = false },
            title = { Text("Muat Data Contoh?") },
            text = {
                Text("Ini akan mengganti data saat ini dengan contoh transaksi & hutang Indonesia (Raka, Dika, Bu Siti, Nisa) agar kamu bisa langsung mencoba semua fitur BuKas.")
            },
            confirmButton = {
                Button(onClick = {
                    confirmSample = false
                    onLoadSampleData()
                }) { Text("Muat Contoh") }
            },
            dismissButton = { TextButton(onClick = { confirmSample = false }) { Text("Batal") } }
        )
    }
}
