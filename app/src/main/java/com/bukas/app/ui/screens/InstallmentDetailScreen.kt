package com.bukas.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.ui.components.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.time.LocalDate

@Composable
fun InstallmentDetailScreen(
    plan: InstallmentPlanDto,
    blurred: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPayTerm: (InstallmentTermDto) -> Unit,
    onPayAll: () -> Unit,
    onUnpayTerm: (InstallmentTermDto) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    val brand = InstallmentProviders.resolve(plan.providerId, plan.providerName)
    val today = LocalDate.now().toEpochDay()
    val ink = brand.contentColor
    val subInk = ink.copy(alpha = if (ink == Color.White) 0.78f else 0.72f)
    val progress = if (plan.tenorMonths > 0) (plan.paidCount.toFloat() / plan.tenorMonths.toFloat()).coerceIn(0f, 1f) else 0f

    var confirmDelete by remember { mutableStateOf(false) }
    var undoTerm by remember { mutableStateOf<InstallmentTermDto?>(null) }

    val nextUnpaid = plan.terms.firstOrNull { it.status == InstallmentTermStatus.UNPAID }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top bar
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(AppIcons.Back, contentDescription = "Kembali")
                }
                Spacer(Modifier.width(4.dp))
                ProviderIconBadge(brand = brand, size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                    Icon(AppIcons.Edit, contentDescription = "Edit cicilan", modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(40.dp)) {
                    Icon(AppIcons.Delete, contentDescription = "Hapus cicilan", tint = ext.expense, modifier = Modifier.size(19.dp))
                }
            }
        }

        // Brand-themed summary card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = brand.cardBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = ink.copy(alpha = if (ink == Color.White) 0.14f else 0.07f),
                            radius = size.height * 0.78f,
                            center = Offset(size.width * 0.94f, size.height * 0.16f)
                        )
                        drawRect(
                            color = brand.cardAccent,
                            topLeft = Offset(0f, size.height - 5.dp.toPx()),
                            size = Size(size.width, 5.dp.toPx())
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ProviderLogoPill(brand = brand, height = 28.dp)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ink.copy(alpha = 0.18f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (plan.remainingCount == 0) "Lunas" else "${plan.paidCount}/${plan.tenorMonths}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = ink
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (plan.remainingCount == 0) "Total terbayar" else "Sisa tagihan",
                                style = MaterialTheme.typography.labelMedium,
                                color = subInk
                            )
                            RupiahText(
                                amount = if (plan.remainingCount == 0) plan.totalAmount else plan.remainingAmount,
                                blurred = blurred,
                                style = MaterialTheme.typography.displaySmall,
                                color = ink
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(ink.copy(alpha = 0.22f))
                        ) {
                            if (progress > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(ink)
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Per bulan", style = MaterialTheme.typography.labelSmall, color = subInk)
                                RupiahText(
                                    amount = plan.monthlyAmount,
                                    blurred = blurred,
                                    compact = true,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ink
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Total", style = MaterialTheme.typography.labelSmall, color = subInk)
                                RupiahText(
                                    amount = plan.totalAmount,
                                    blurred = blurred,
                                    compact = true,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ink
                                )
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text("Jatuh tempo", style = MaterialTheme.typography.labelSmall, color = subInk)
                                Text(
                                    text = "Tgl ${plan.dueDayOfMonth}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ink
                                )
                            }
                        }
                    }
                }
            }
        }

        // Actions when active
        if (nextUnpaid != null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onPayTerm(nextUnpaid) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(AppIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bayar ke-${nextUnpaid.termNumber}", fontWeight = FontWeight.Bold)
                    }
                    if (plan.remainingCount > 1) {
                        OutlinedButton(
                            onClick = onPayAll,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ext.border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ext.cardBg,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("Lunasi semua", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (plan.note.isNotBlank()) {
            item {
                GroupedSurface {
                    Text(
                        text = plan.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Term-by-term schedule
        item {
            Text("Rincian tenor", style = MaterialTheme.typography.titleLarge)
        }
        item {
            GroupedSurface {
                plan.terms.forEachIndexed { idx, term ->
                    val isPaid = term.status == InstallmentTermStatus.PAID
                    val isOverdue = !isPaid && term.dueEpochDay < today
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isPaid) undoTerm = term else onPayTerm(term)
                            }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isPaid -> ext.incomeSoft
                                        isOverdue -> ext.expenseSoft
                                        else -> ext.softBg
                                    }
                                )
                        ) {
                            if (isPaid) {
                                Icon(AppIcons.Check, contentDescription = "Lunas", tint = ext.income, modifier = Modifier.size(15.dp))
                            } else {
                                Text(
                                    text = "${term.termNumber}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isOverdue) ext.expense else ext.mutedText
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cicilan ke-${term.termNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isPaid) ext.mutedText else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = Formatters.dateShortId(if (isPaid && term.paidEpochDay != null) term.paidEpochDay else term.dueEpochDay),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOverdue) ext.expense else ext.mutedText
                                )
                                if (isPaid && !term.walletName.isNullOrBlank()) {
                                    StatusPill(term.walletName, ext.softBg, ext.mutedText)
                                } else if (isOverdue) {
                                    StatusPill(Formatters.dueLabel(term.dueEpochDay, today), ext.expenseSoft, ext.expense)
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            RupiahText(
                                amount = if (isPaid && term.paidAmount != null) term.paidAmount else term.amount,
                                blurred = blurred,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    isPaid -> ext.income
                                    isOverdue -> ext.expense
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (isPaid) {
                                Text("Lunas", style = MaterialTheme.typography.labelSmall, color = ext.income)
                            }
                        }
                    }
                    if (idx < plan.terms.lastIndex) {
                        HorizontalDivider(
                            color = ext.border,
                            modifier = Modifier.padding(start = 56.dp, end = 14.dp)
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = ext.cardBg,
            title = { Text("Hapus cicilan ini?") },
            text = { Text("${plan.providerName} - ${plan.title} akan dihapus beserta seluruh jadwalnya.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.expense)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
            }
        )
    }

    undoTerm?.let { term ->
        AlertDialog(
            onDismissRequest = { undoTerm = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = ext.cardBg,
            title = { Text("Batalkan bayar ke-${term.termNumber}?") },
            text = { Text("Status cicilan kembali belum dibayar dan transaksi dompet terkait akan dihapus.") },
            confirmButton = {
                Button(
                    onClick = {
                        val id = term.id
                        undoTerm = null
                        onUnpayTerm(term.copy(id = id))
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.expense)
                ) { Text("Batalkan bayar") }
            },
            dismissButton = {
                TextButton(onClick = { undoTerm = null }) { Text("Tutup") }
            }
        )
    }
}
