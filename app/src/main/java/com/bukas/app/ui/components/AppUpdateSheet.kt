package com.bukas.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bukas.app.BuildConfig
import com.bukas.app.ui.theme.BukasThemeDefaults
import com.bukas.app.update.AppReleaseInfo
import com.bukas.app.update.AppUpdateState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUpdateSheet(
    state: AppUpdateState,
    onDismiss: () -> Unit,
    onCheckAgain: () -> Unit,
    onDownload: (AppReleaseInfo) -> Unit,
    onInstallNow: () -> Unit,
    onOpenInstallPermission: () -> Unit,
    onLater: (String) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val release = when (state) {
        is AppUpdateState.Available -> state.release
        is AppUpdateState.Downloading -> state.release
        is AppUpdateState.Verifying -> state.release
        is AppUpdateState.ReadyToInstall -> state.release
        is AppUpdateState.NeedsInstallPermission -> state.release
        is AppUpdateState.Error -> state.release
        else -> null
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.incomeSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (release != null) "Pembaruan tersedia" else "Pembaruan aplikasi",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (release != null) {
                            "v${BuildConfig.VERSION_NAME} -> ${release.tagName}"
                        } else {
                            "Versi saat ini v${BuildConfig.VERSION_NAME}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
            }

            if (release != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.softBg)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = release.apkName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (release.apkSizeBytes > 0L) {
                            Text(
                                text = formatSizeMb(release.apkSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                        }
                    }
                    StatusPill(
                        text = if (release.sha256DownloadUrl != null) "SHA-256" else "GitHub",
                        containerColor = ext.incomeSoft,
                        contentColor = ext.income
                    )
                }

                if (release.notes.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.softBg)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Catatan rilis",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = release.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                }
            }

            when (state) {
                is AppUpdateState.Checking -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Memeriksa rilis terbaru di GitHub...", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                is AppUpdateState.UpToDate -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.incomeSoft)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(AppIcons.Check, contentDescription = null, tint = ext.income, modifier = Modifier.size(18.dp))
                        Text(
                            text = "BuKas sudah menggunakan versi terbaru.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.income
                        )
                    }
                    Button(
                        onClick = onCheckAgain,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Cek lagi", fontWeight = FontWeight.Bold)
                    }
                }

                is AppUpdateState.Available -> {
                    Button(
                        onClick = { onDownload(state.release) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Unduh & pasang", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onLater(state.release.tagName) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Text("Nanti saja", color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                is AppUpdateState.Downloading -> {
                    val progress = if (state.totalBytes > 0L) {
                        (state.downloadedBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else -1f
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${formatSizeMb(state.downloadedBytes)} / ${formatSizeMb(state.totalBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                            )
                            Text(
                                text = "Mengunduh ${formatSizeMb(state.downloadedBytes)}...",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                    }
                }

                is AppUpdateState.Verifying -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Memverifikasi integritas SHA-256 dan tanda tangan...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                is AppUpdateState.NeedsInstallPermission -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.warningSoft)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AppIcons.Shield, contentDescription = null, tint = ext.warning, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Izinkan BuKas memasang pembaruan aplikasi di pengaturan Android.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.warning
                        )
                    }
                    Button(
                        onClick = onOpenInstallPermission,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Buka izin pemasangan", fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) { Text("Tutup") }
                }

                is AppUpdateState.ReadyToInstall -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.incomeSoft)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AppIcons.Shield, contentDescription = null, tint = ext.income, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (state.sha256Verified) {
                                "Checksum SHA-256 dan tanda tangan APK terverifikasi."
                            } else {
                                "Paket APK siap dipasang dan sudah diverifikasi."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.income
                        )
                    }
                    Button(
                        onClick = onInstallNow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Pasang sekarang", fontWeight = FontWeight.Bold)
                    }
                }

                is AppUpdateState.Error -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.expenseSoft)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(AppIcons.AlertCircle, contentDescription = null, tint = ext.expense, modifier = Modifier.size(18.dp))
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.expense
                        )
                    }
                    Button(
                        onClick = {
                            if (state.release != null) onDownload(state.release) else onCheckAgain()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Coba lagi", fontWeight = FontWeight.Bold)
                    }
                }

                AppUpdateState.Idle -> {
                    Button(
                        onClick = onCheckAgain,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Cek pembaruan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun formatSizeMb(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format("%.1f MB", mb).replace('.', ',')
    else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}
