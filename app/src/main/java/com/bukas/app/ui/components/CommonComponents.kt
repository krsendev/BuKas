package com.bukas.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import com.bukas.app.ui.theme.ChartColors

@Composable
fun GroupedSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = BukasThemeDefaults.colors
    Surface(
        shape = shape,
        color = ext.cardBg,
        border = BorderStroke(1.dp, ext.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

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
    size: Dp = 40.dp,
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
            .border(1.dp, ext.border, CircleShape)
    )
}

@Composable
fun ContactAvatar(
    name: String,
    colorHex: String,
    size: Dp = 40.dp
) {
    val bg = Color(Formatters.parseColorSafe(colorHex))
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg.copy(alpha = 0.14f))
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
            .padding(horizontal = 8.dp, vertical = 3.dp)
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
                Spacer(Modifier.height(2.dp))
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
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = BukasThemeDefaults.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BukasMascotAvatar(size = 76.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                textAlign = TextAlign.Center
            )
        }
        if (action != null) {
            Spacer(Modifier.height(14.dp))
            action()
        }
    }
}

@Composable
fun DebtListRow(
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
    val paid = (debt.originalAmount - debt.remainingAmount).coerceAtLeast(0L)
    val progress = if (debt.originalAmount > 0) (paid.toFloat() / debt.originalAmount.toFloat()).coerceIn(0f, 1f) else 0f
    val isOverdue = debt.dueDateEpochDay != null && debt.dueDateEpochDay < todayEpochDay && debt.remainingAmount > 0
    val isDueSoon = debt.dueDateEpochDay != null && debt.dueDateEpochDay in todayEpochDay..(todayEpochDay + 3) && debt.remainingAmount > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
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
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                RupiahText(
                    amount = if (debt.remainingAmount > 0) debt.remainingAmount else debt.originalAmount,
                    blurred = blurred,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (debt.remainingAmount > 0) accent else ext.mutedText
                )
                Spacer(Modifier.height(3.dp))
                val (badgeLabel, badgeBg, badgeFg) = when {
                    debt.remainingAmount <= 0L -> Triple("Lunas", ext.incomeSoft, ext.income)
                    isOverdue -> Triple(Formatters.dueLabel(debt.dueDateEpochDay, todayEpochDay), ext.expenseSoft, ext.expense)
                    isDueSoon -> Triple(Formatters.dueLabel(debt.dueDateEpochDay, todayEpochDay), ext.warningSoft, ext.warning)
                    else -> Triple(if (isOwedToMe) "Piutang" else "Hutangku", ext.softBg, ext.mutedText)
                }
                StatusPill(badgeLabel, badgeBg, badgeFg)
            }
        }

        if (paid > 0 && debt.remainingAmount > 0) {
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ext.softBg)
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(accent)
                        )
                    }
                }
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = ext.mutedText
                )
            }
        }

        if (debt.remainingAmount > 0 && (onPayClick != null || onWaClick != null)) {
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (onPayClick != null) {
                    OutlinedButton(
                        onClick = onPayClick,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ext.border),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Bayar",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (onWaClick != null) {
                    Button(
                        onClick = onWaClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.softBg,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Chat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "WA",
                            style = MaterialTheme.typography.labelMedium
                        )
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
            text = "Belum ada pengeluaran",
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText,
            modifier = modifier.padding(vertical = 8.dp)
        )
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
            Canvas(modifier = Modifier.size(96.dp)) {
                val stroke = 16.dp.toPx()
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
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.take(5).forEachIndexed { idx, cat ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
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
                    Spacer(Modifier.width(6.dp))
                    RupiahText(
                        amount = cat.amount,
                        blurred = blurred,
                        compact = true,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(6.dp))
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BukasDatePickerDialog(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit
) {
    val pickerColors = DatePickerDefaults.colors(containerColor = BukasThemeDefaults.colors.cardBg)
    val initialUtcMs = remember(initialEpochDay) {
        LocalDate.ofEpochDay(initialEpochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMs)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = pickerColors,
        confirmButton = {
            Button(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val pickedDay = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                            .toEpochDay()
                        onSelect(pickedDay)
                    }
                    onDismiss()
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Pilih", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    ) {
        DatePicker(state = datePickerState, colors = pickerColors)
    }
}

@Composable
fun TransactionDateField(
    label: String,
    epochDay: Long,
    onEpochDayChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = BukasThemeDefaults.colors
    var showPicker by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { showPicker = true }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText
        )
        Surface(
            onClick = { showPicker = true },
            shape = RoundedCornerShape(10.dp),
            color = ext.softBg,
            border = BorderStroke(1.dp, ext.border)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Calendar,
                    contentDescription = "Pilih tanggal",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = Formatters.dateSlashId(epochDay),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    if (showPicker) {
        BukasDatePickerDialog(
            initialEpochDay = epochDay,
            onDismiss = { showPicker = false },
            onSelect = onEpochDayChange
        )
    }
}

@Composable
fun OptionalDateField(
    label: String,
    epochDay: Long?,
    onEpochDayChange: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = BukasThemeDefaults.colors
    var showPicker by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { showPicker = true }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = { showPicker = true },
                shape = RoundedCornerShape(10.dp),
                color = ext.softBg,
                border = BorderStroke(1.dp, ext.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Calendar,
                        contentDescription = "Pilih tanggal",
                        tint = if (epochDay != null) MaterialTheme.colorScheme.primary else ext.mutedText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (epochDay != null) Formatters.dateSlashId(epochDay) else "Tanpa",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (epochDay != null) MaterialTheme.colorScheme.onSurface else ext.mutedText
                    )
                }
            }
            if (epochDay != null) {
                IconButton(
                    onClick = { onEpochDayChange(null) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "Hapus tanggal",
                        tint = ext.mutedText,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }

    if (showPicker) {
        BukasDatePickerDialog(
            initialEpochDay = epochDay ?: LocalDate.now().plusDays(7).toEpochDay(),
            onDismiss = { showPicker = false },
            onSelect = { onEpochDayChange(it) }
        )
    }
}

@Composable
fun DayOfMonthField(
    label: String,
    day: Int,
    onDayChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = BukasThemeDefaults.colors
    var showPicker by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { showPicker = true }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText
        )
        Surface(
            onClick = { showPicker = true },
            shape = RoundedCornerShape(10.dp),
            color = ext.softBg,
            border = BorderStroke(1.dp, ext.border)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Calendar,
                    contentDescription = "Pilih tanggal",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Tgl $day",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = ext.cardBg,
            title = { Text(label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (week in 0 until 5) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            for (col in 1..7) {
                                val d = week * 7 + col
                                if (d <= 31) {
                                    val selected = d == day
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                onDayChange(d)
                                                showPicker = false
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = d.toString(),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.size(36.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeOfDayField(
    label: String,
    hour: Int,
    minute: Int,
    onTimeChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = BukasThemeDefaults.colors
    var showPicker by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { showPicker = true }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText
        )
        Surface(
            onClick = { showPicker = true },
            shape = RoundedCornerShape(10.dp),
            color = ext.softBg,
            border = BorderStroke(1.dp, ext.border)
        ) {
            Text(
                text = "%02d:%02d".format(hour, minute),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }

    if (showPicker) {
        val timeState = rememberTimePickerState(
            initialHour = hour.coerceIn(0, 23),
            initialMinute = minute.coerceIn(0, 59),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = ext.cardBg,
            title = { Text(label) },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onTimeChange(timeState.hour, timeState.minute)
                        showPicker = false
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Pilih", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Batal") }
            }
        )
    }
}
