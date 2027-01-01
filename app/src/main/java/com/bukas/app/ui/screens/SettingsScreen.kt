package com.bukas.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bukas.app.BuildConfig
import com.bukas.app.core.*
import com.bukas.app.ui.components.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import com.bukas.app.update.AppUpdateState
import kotlinx.coroutines.launch

enum class SettingsSection(val title: String) {
    WALLETS("Dompet"),
    ACCOUNTS("Rekening & QRIS"),
    REMINDERS("Pengingat & gajian"),
    APPEARANCE_SECURITY("Tampilan & keamanan"),
    BACKUP_REPORTS("Backup & laporan"),
    APP_UPDATE("Pembaruan aplikasi")
}

@Composable
fun SettingsScreen(
    settings: AppSettingsDto,
    wallets: List<WalletDto>,
    updateState: AppUpdateState = AppUpdateState.Idle,
    onOpenSection: (SettingsSection) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val hasActionableUpdate = updateState is AppUpdateState.Available ||
        updateState is AppUpdateState.ReadyToInstall ||
        updateState is AppUpdateState.NeedsInstallPermission

    val accountsTrailing = when {
        settings.paymentAccounts.isNotEmpty() -> "${settings.paymentAccounts.size}"
        !settings.qrisImagePath.isNullOrBlank() -> "QRIS"
        else -> null
    }
    val reminderTrailing = if (settings.reminderEnabled) {
        "%02d:%02d".format(settings.reminderHour, settings.reminderMinute)
    } else {
        "Nonaktif"
    }
    val themeTrailing = when (settings.themeMode) {
        "LIGHT" -> "Terang"
        "DARK" -> "Gelap"
        else -> "Sistem"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Pengaturan", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            GroupedSurface {
                SettingsMenuRow(
                    icon = AppIcons.Wallet,
                    title = SettingsSection.WALLETS.title,
                    trailingText = "${wallets.size}",
                    onClick = { onOpenSection(SettingsSection.WALLETS) }
                )
                HorizontalDivider(color = ext.border, modifier = Modifier.padding(start = 60.dp, end = 14.dp))
                SettingsMenuRow(
                    icon = AppIcons.CreditCard,
                    title = SettingsSection.ACCOUNTS.title,
                    trailingText = accountsTrailing,
                    onClick = { onOpenSection(SettingsSection.ACCOUNTS) }
                )
                HorizontalDivider(color = ext.border, modifier = Modifier.padding(start = 60.dp, end = 14.dp))
                SettingsMenuRow(
                    icon = AppIcons.Bell,
                    title = SettingsSection.REMINDERS.title,
                    trailingText = reminderTrailing,
                    onClick = { onOpenSection(SettingsSection.REMINDERS) }
                )
            }
        }

        item {
            GroupedSurface {
                SettingsMenuRow(
                    icon = AppIcons.Lock,
                    title = SettingsSection.APPEARANCE_SECURITY.title,
                    trailingText = themeTrailing,
                    onClick = { onOpenSection(SettingsSection.APPEARANCE_SECURITY) }
                )
                HorizontalDivider(color = ext.border, modifier = Modifier.padding(start = 60.dp, end = 14.dp))
                SettingsMenuRow(
                    icon = AppIcons.FileText,
                    title = SettingsSection.BACKUP_REPORTS.title,
                    onClick = { onOpenSection(SettingsSection.BACKUP_REPORTS) }
                )
                HorizontalDivider(color = ext.border, modifier = Modifier.padding(start = 60.dp, end = 14.dp))
                SettingsMenuRow(
                    icon = AppIcons.Download,
                    title = SettingsSection.APP_UPDATE.title,
                    trailingText = if (hasActionableUpdate) null else "v${BuildConfig.VERSION_NAME}",
                    badgeText = if (hasActionableUpdate) "Baru" else null,
                    onClick = { onOpenSection(SettingsSection.APP_UPDATE) }
                )
            }
        }

        item {
            Text(
                text = "Data keuangan tersimpan 100% lokal. Internet hanya untuk cek update.",
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    trailingText: String? = null,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    val ext = BukasThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ext.softBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (badgeText != null) {
            StatusPill(
                text = badgeText,
                containerColor = ext.incomeSoft,
                contentColor = ext.income
            )
        } else if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = ext.mutedText
            )
        }
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = ext.mutedText,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun SettingsDetailScreen(
    section: SettingsSection,
    settings: AppSettingsDto,
    wallets: List<WalletDto>,
    updateState: AppUpdateState,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettingsDto) -> AppSettingsDto) -> Unit,
    onTestNotification: () -> Unit,
    onAddWallet: () -> Unit,
    onDeleteWallet: (String) -> Unit,
    onAddAccountClick: () -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateSheet: () -> Unit,
    onLoadSampleData: (() -> Unit)? = null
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
                    Toast.makeText(context, "Backup JSON berhasil disimpan", Toast.LENGTH_SHORT).show()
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
            val text = Formatters.readUtf8TextBounded(context, uri)
            when {
                text == null -> Toast.makeText(context, "File backup terlalu besar atau gagal dibaca", Toast.LENGTH_SHORT).show()
                text.isNotBlank() -> onImportJson(text)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(AppIcons.Back, contentDescription = "Kembali")
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                when (section) {
                    SettingsSection.WALLETS -> TextButton(onClick = onAddWallet) { Text("+ Tambah") }
                    SettingsSection.ACCOUNTS -> TextButton(onClick = onAddAccountClick) { Text("+ Tambah") }
                    else -> {}
                }
            }
        }

        when (section) {
            SettingsSection.WALLETS -> {
                item {
                    GroupedSurface {
                        wallets.forEachIndexed { idx, w ->
                            val brand = IndonesianBrands.resolve(w.name, w.walletType)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                            ) {
                                BrandIconBadge(brand = brand, size = 34.dp)
                                Spacer(Modifier.width(12.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(w.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    if (w.isDefault) {
                                        StatusPill("Utama", ext.incomeSoft, ext.income)
                                    }
                                }
                                if (wallets.size > 1) {
                                    IconButton(
                                        onClick = { onDeleteWallet(w.id) },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(AppIcons.Delete, contentDescription = "Hapus dompet", tint = ext.mutedText, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            if (idx < wallets.lastIndex) {
                                HorizontalDivider(color = ext.border, modifier = Modifier.padding(start = 60.dp, end = 14.dp))
                            }
                        }
                    }
                }
            }

            SettingsSection.ACCOUNTS -> {
                item {
                    GroupedSurface {
                        if (settings.paymentAccounts.isEmpty()) {
                            Text(
                                "Belum ada rekening",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                                modifier = Modifier.padding(14.dp)
                            )
                        } else {
                            settings.paymentAccounts.forEachIndexed { idx, acc ->
                                val brand = IndonesianBrands.resolve(acc.bankName)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                                ) {
                                    BrandIconBadge(brand = brand, size = 36.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(acc.accountNumber, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        val sub = if (acc.accountHolder.isNotBlank()) "${acc.bankName}, a.n. ${acc.accountHolder}" else acc.bankName
                                        Text(sub, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                    }
                                    IconButton(
                                        onClick = {
                                            onUpdateSettings { s ->
                                                s.copy(paymentAccounts = s.paymentAccounts.filterNot { it.id == acc.id })
                                            }
                                        },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(AppIcons.Delete, contentDescription = "Hapus rekening", tint = ext.mutedText, modifier = Modifier.size(18.dp))
                                    }
                                }
                                HorizontalDivider(color = ext.border, modifier = Modifier.padding(start = 62.dp, end = 14.dp))
                            }
                        }

                        val qrisBmp = remember(settings.qrisImagePath) {
                            Formatters.decodeSafeAppImage(context, settings.qrisImagePath)
                        }
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (qrisBmp != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        bitmap = qrisBmp.asImageBitmap(),
                                        contentDescription = "QRIS lokal",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, ext.border, RoundedCornerShape(10.dp))
                                    )
                                    Text("QRIS aktif", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { onUpdateSettings { it.copy(qrisImagePath = null) } }) {
                                        Text("Hapus", color = ext.expense)
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { qrisLauncher.launch("image/*") },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ext.border),
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                            ) {
                                Icon(AppIcons.Camera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (qrisBmp != null) "Ganti gambar QRIS" else "Upload gambar QRIS")
                            }
                        }
                    }
                }
            }

            SettingsSection.REMINDERS -> {
                item {
                    GroupedSurface {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text("Pengingat harian", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = settings.reminderEnabled,
                                onCheckedChange = { enabled -> onUpdateSettings { it.copy(reminderEnabled = enabled) } }
                            )
                        }
                        HorizontalDivider(color = ext.border)
                        DayOfMonthField(
                            label = "Tanggal gajian",
                            day = settings.paydayOfMonth,
                            onDayChange = { d -> onUpdateSettings { it.copy(paydayOfMonth = d) } },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                        HorizontalDivider(color = ext.border)
                        TimeOfDayField(
                            label = "Jam pengingat",
                            hour = settings.reminderHour,
                            minute = settings.reminderMinute,
                            onTimeChange = { h, m -> onUpdateSettings { it.copy(reminderHour = h, reminderMinute = m) } },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                        HorizontalDivider(color = ext.border)
                        var showThresholdMenu by remember { mutableStateOf(false) }
                        val thresholdOptions = listOf(50_000L to "Rp50rb", 100_000L to "Rp100rb", 250_000L to "Rp250rb", 500_000L to "Rp500rb")
                        val currentThresholdLabel = thresholdOptions.firstOrNull { it.first == settings.microDebtThreshold }?.second
                            ?: Formatters.rupiahCompact(settings.microDebtThreshold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showThresholdMenu = true }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Batas akumulasi", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                            Box {
                                Surface(
                                    onClick = { showThresholdMenu = true },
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
                                            text = currentThresholdLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = AppIcons.ChevronRight,
                                            contentDescription = "Pilih batas akumulasi",
                                            tint = ext.mutedText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showThresholdMenu,
                                    onDismissRequest = { showThresholdMenu = false },
                                    containerColor = ext.cardBg
                                ) {
                                    thresholdOptions.forEach { (amt, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                showThresholdMenu = false
                                                onUpdateSettings { it.copy(microDebtThreshold = amt) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = ext.border)
                        Box(modifier = Modifier.padding(14.dp)) {
                            OutlinedButton(
                                onClick = onTestNotification,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ext.border),
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                            ) {
                                Icon(AppIcons.Bell, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tes notifikasi")
                            }
                        }
                    }
                }
            }

            SettingsSection.APPEARANCE_SECURITY -> {
                item {
                    GroupedSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Tema aplikasi", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ext.softBg)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                listOf("SYSTEM" to "Sistem", "LIGHT" to "Terang", "DARK" to "Gelap").forEach { (k, label) ->
                                    val selected = settings.themeMode == k
                                    Surface(
                                        onClick = { onUpdateSettings { it.copy(themeMode = k) } },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) ext.cardBg else Color.Transparent,
                                        border = if (selected) BorderStroke(1.dp, ext.border) else null,
                                        modifier = Modifier.weight(1f).height(36.dp)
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
                    }
                }
                item {
                    GroupedSurface {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(AppIcons.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Column {
                                    Text("Kunci aplikasi", style = MaterialTheme.typography.bodyLarge)
                                    Text("Sidik jari atau PIN layar", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                }
                            }
                            Switch(
                                checked = settings.biometricLockEnabled,
                                onCheckedChange = onToggleBiometricLock
                            )
                        }
                    }
                }
            }

            SettingsSection.BACKUP_REPORTS -> {
                item {
                    GroupedSurface {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onExportPdf,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) { Text("Export PDF", fontWeight = FontWeight.SemiBold) }
                                OutlinedButton(
                                    onClick = onExportCsv,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ext.border),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) { Text("Export CSV") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { exportLauncher.launch("bukas_backup_${java.time.LocalDate.now()}.json") },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ext.border),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) { Text("Export JSON") }
                                OutlinedButton(
                                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ext.border),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) { Text("Import JSON") }
                            }
                            if (onLoadSampleData != null) {
                                OutlinedButton(
                                    onClick = { confirmSample = true },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ext.border),
                                    modifier = Modifier.fillMaxWidth().height(44.dp)
                                ) {
                                    Text("Muat data contoh", color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }

            SettingsSection.APP_UPDATE -> {
                item {
                    val hasActionableUpdate = updateState is AppUpdateState.Available ||
                        updateState is AppUpdateState.Downloading ||
                        updateState is AppUpdateState.Verifying ||
                        updateState is AppUpdateState.ReadyToInstall ||
                        updateState is AppUpdateState.NeedsInstallPermission

                    GroupedSurface {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BukasMascotAvatar(size = 56.dp)
                            Text("BuKas v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleLarge)
                            val sub = when (updateState) {
                                is AppUpdateState.Available -> "Tersedia ${updateState.release.tagName}"
                                is AppUpdateState.Downloading -> "Mengunduh ${updateState.release.tagName}"
                                is AppUpdateState.Verifying -> "Memverifikasi APK"
                                is AppUpdateState.ReadyToInstall -> "Siap pasang ${updateState.release.tagName}"
                                is AppUpdateState.NeedsInstallPermission -> "Butuh izin pemasangan"
                                is AppUpdateState.Checking -> "Memeriksa GitHub..."
                                is AppUpdateState.UpToDate -> "Sudah versi terbaru"
                                is AppUpdateState.Error -> "Gagal memeriksa update"
                                AppUpdateState.Idle -> "Cek rilis resmi GitHub"
                            }
                            StatusPill(
                                text = sub,
                                containerColor = if (hasActionableUpdate) ext.incomeSoft else ext.softBg,
                                contentColor = if (hasActionableUpdate) ext.income else ext.mutedText
                            )
                            Button(
                                onClick = { if (hasActionableUpdate) onOpenUpdateSheet() else onCheckUpdates() },
                                enabled = updateState !is AppUpdateState.Checking,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Icon(
                                    imageVector = if (hasActionableUpdate) AppIcons.Download else AppIcons.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        updateState is AppUpdateState.Checking -> "Memeriksa..."
                                        hasActionableUpdate -> "Lihat update"
                                        else -> "Cek pembaruan"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Data keuangan tetap 100% lokal. Koneksi internet hanya digunakan untuk memeriksa dan mengunduh pembaruan resmi dari GitHub.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmSample && onLoadSampleData != null) {
        AlertDialog(
            onDismissRequest = { confirmSample = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = ext.cardBg,
            title = { Text("Muat data contoh?") },
            text = {
                Text("Data saat ini akan diganti dengan contoh transaksi dan hutang agar kamu bisa mencoba seluruh fitur BuKas.")
            },
            confirmButton = {
                Button(onClick = {
                    confirmSample = false
                    onLoadSampleData()
                }, shape = RoundedCornerShape(10.dp)) { Text("Muat contoh") }
            },
            dismissButton = { TextButton(onClick = { confirmSample = false }) { Text("Batal") } }
        )
    }
}
