package com.bukas.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bukas.app.R
import com.bukas.app.core.CategoryBreakdownDto
import com.bukas.app.core.DebtDirection
import com.bukas.app.core.DebtDto
import com.bukas.app.core.Formatters
import com.bukas.app.ui.theme.BukasThemeDefaults
import com.bukas.app.ui.theme.ChartColors
import java.time.LocalDate

@Composable
fun RupiahText(
    amount: Long,
    blurred: Boolean,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    compact: Boolean = false,
    prefix: String = ""
) {
    val text = if (blurred) {
        "Rp ••••••"
    } else {
        prefix + if (compact) Formatters.rupiahCompact(amount) else Formatters.rupiah(amount)
    }
    Text(
        text = text,
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun BukasMascotAvatar(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val ext = BukasThemeDefaults.colors
    Image(
        painter = painterResource(id = R.drawable.mascot_bukas),
        contentDescription = "Maskot BuKas",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, ext.border, CircleShape)
    )
}

@Composable
fun ContactAvatar(
    name: String,
    colorHex: String,
    size: Dp = 42.dp
) {
    val bg = Color(Formatters.parseColorSafe(colorHex))
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg.copy(alpha = 0.16f))
            .border(1.dp, bg.copy(alpha = 0.35f), CircleShape)
    ) {
        Text(
            text = Formatters.initials(name),
            style = MaterialTheme.typography.labelLarge,
            color = bg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BukasThemeDefaults.colors.mutedText
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun EmptyMascotState(
    title: String,
    subtitle: String,
    action: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = BukasThemeDefaults.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BukasMascotAvatar(size = 86.dp)
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText,
            textAlign = TextAlign.Center
        )
        if (action != null) {
            Spacer(Modifier.height(14.dp))
            action()
        }
    }
}

@Composable
fun DebtCardItem(
    debt: DebtDto,
    blurred: Boolean,
    todayEpochDay: Long = LocalDate.now().toEpochDay(),
    onClick: () -> Unit,
    onPayClick: (() -> Unit)? = null,
    onWaClick: (() -> Unit)? = null
) {
    val ext = BukasThemeDefaults.colors
    val isOwedToMe = debt.direction == DebtDirection.OWED_TO_ME
    val accent = if (isOwedToMe) ext.income else ext.expense
    val accentSoft = if (isOwedToMe) ext.incomeSoft else ext.expenseSoft
    val paid = (debt.originalAmount - debt.remainingAmount).coerceAtLeast(0L)
    val progress = if (debt.originalAmount > 0) (paid.toFloat() / debt.originalAmount.toFloat()).coerceIn(0f, 1f) else 0f
    val isOverdue = debt.dueDateEpochDay != null && debt.dueDateEpochDay < todayEpochDay && debt.remainingAmount > 0
    val isDueSoon = debt.dueDateEpochDay != null && debt.dueDateEpochDay in todayEpochDay..(todayEpochDay + 3) && debt.remainingAmount > 0

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardBg),
        border = BorderStroke(1.dp, if (isOverdue) ext.expense.copy(alpha = 0.45f) else ext.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ContactAvatar(name = debt.contactName, colorHex = debt.avatarColorHex, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = debt.contactName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = debt.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    RupiahText(
                        amount = if (debt.remainingAmount > 0) debt.remainingAmount else debt.originalAmount,
                        blurred = blurred,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (debt.remainingAmount > 0) accent else ext.mutedText
                    )
                    StatusPill(
                        text = when {
                            debt.remainingAmount <= 0L -> "Lunas"
                            isOverdue -> Formatters.dueLabel(debt.dueDateEpochDay, todayEpochDay)
                            isDueSoon -> Formatters.dueLabel(debt.dueDateEpochDay, todayEpochDay)
                            else -> if (isOwedToMe) "Piutang" else "Hutangku"
                        },
                        containerColor = when {
                            debt.remainingAmount <= 0L -> ext.incomeSoft
                            isOverdue -> ext.expenseSoft
                            isDueSoon -> ext.warningSoft
                            else -> accentSoft
                        },
                        contentColor = when {
                            debt.remainingAmount <= 0L -> ext.income
                            isOverdue -> ext.expense
                            isDueSoon -> ext.warning
                            else -> accent
                        }
                    )
                }
            }

            if (paid > 0 && debt.remainingAmount > 0) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = ext.softBg
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (blurred) "Sudah dicicil sebagian" else "Terbayar ${Formatters.rupiahCompact(paid)} dari ${Formatters.rupiahCompact(debt.originalAmount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText
                )
            }

            if (debt.remainingAmount > 0 && (onPayClick != null || onWaClick != null)) {
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (onPayClick != null) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = onPayClick,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ext.border),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Text(
                                text = if (isOwedToMe) "Catat Bayar" else "Bayar / Cicil",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (onWaClick != null) {
                        androidx.compose.material3.Button(
                            onClick = onWaClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = accentSoft,
                                contentColor = accent
                            ),
                            elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Text(
                                text = if (isOwedToMe) "WA Anti-Sungkan" else "Info Bayar WA",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    categories: List<CategoryBreakdownDto>,
    totalExpense: Long,
    blurred: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = BukasThemeDefaults.colors
    if (categories.isEmpty() || totalExpense <= 0L) {
        Text(
            text = "Belum ada pengeluaran murni di bulan ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(116.dp)) {
            Canvas(modifier = Modifier.size(106.dp)) {
                val stroke = 20.dp.toPx()
                var startAngle = -90f
                categories.take(6).forEachIndexed { idx, cat ->
                    val sweep = (cat.amount.toFloat() / totalExpense.toFloat()) * 360f
                    drawArc(
                        color = ChartColors[idx % ChartColors.size],
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Keluar", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                RupiahText(
                    amount = totalExpense,
                    blurred = blurred,
                    compact = true,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.take(5).forEachIndexed { idx, cat ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(ChartColors[idx % ChartColors.size])
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = cat.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${cat.percent.toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText
                    )
                }
            }
        }
    }
}
