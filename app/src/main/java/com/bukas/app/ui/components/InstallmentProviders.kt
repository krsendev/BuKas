package com.bukas.app.ui.components

import androidx.annotation.DrawableRes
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bukas.app.R
import com.bukas.app.core.Formatters
import com.bukas.app.core.InstallmentProviderSummaryDto
import com.bukas.app.ui.theme.BukasThemeDefaults
import java.time.LocalDate

enum class InstallmentProviderCategory(val label: String) {
    PAYLATER("PayLater"),
    LEASING("Leasing"),
    OTHER("Lainnya")
}

data class InstallmentProviderBrand(
    val id: String,
    val displayName: String,
    val category: InstallmentProviderCategory,
    @param:DrawableRes val logoRes: Int?,
    val cardBg: Color,
    val cardAccent: Color,
    val contentColor: Color,
    val defaultDueDay: Int,
    val keywords: List<String>
)

object InstallmentProviders {
    val all: List<InstallmentProviderBrand> = listOf(
        // PayLater
        InstallmentProviderBrand("spaylater", "SPayLater", InstallmentProviderCategory.PAYLATER, R.drawable.logo_spaylater, Color(0xFFEE4D2D), Color(0xFFFF7A59), Color.White, 5, listOf("spaylater", "shopee paylater", "spay")),
        InstallmentProviderBrand("kredivo", "Kredivo", InstallmentProviderCategory.PAYLATER, R.drawable.logo_kredivo, Color(0xFF00AEEF), Color(0xFFF37021), Color.White, 15, listOf("kredivo")),
        InstallmentProviderBrand("gopaylater", "GoPay Later", InstallmentProviderCategory.PAYLATER, R.drawable.logo_gopaylater, Color(0xFF0077A3), Color(0xFF00AED6), Color.White, 1, listOf("gopaylater", "gopay later", "paylater gojek", "findaya")),
        InstallmentProviderBrand("akulaku", "Akulaku", InstallmentProviderCategory.PAYLATER, R.drawable.logo_akulaku, Color(0xFFDF292D), Color(0xFFFF6B57), Color.White, 25, listOf("akulaku")),
        InstallmentProviderBrand("indodana", "Indodana", InstallmentProviderCategory.PAYLATER, R.drawable.logo_indodana, Color(0xFF0E1D2D), Color(0xFF56C33B), Color.White, 2, listOf("indodana")),
        InstallmentProviderBrand("atome", "Atome", InstallmentProviderCategory.PAYLATER, R.drawable.logo_atome, Color(0xFFF4EC4C), Color(0xFF1A1A1A), Color(0xFF111827), 15, listOf("atome")),
        InstallmentProviderBrand("tiktok_paylater", "TikTok PayLater", InstallmentProviderCategory.PAYLATER, R.drawable.logo_tiktok_paylater, Color(0xFF161823), Color(0xFFFE2C55), Color.White, 1, listOf("tiktok", "tokopedia paylater")),
        InstallmentProviderBrand("blibli_paylater", "Blibli PayLater", InstallmentProviderCategory.PAYLATER, R.drawable.logo_blibli_paylater, Color(0xFF0072C6), Color(0xFF0095DA), Color.White, 1, listOf("blibli")),

        // Leasing & Multifinance
        InstallmentProviderBrand("home_credit", "Home Credit", InstallmentProviderCategory.LEASING, R.drawable.logo_home_credit, Color(0xFFD61F26), Color(0xFFFF5C62), Color.White, 10, listOf("home credit", "hci")),
        InstallmentProviderBrand("adira", "Adira Finance", InstallmentProviderCategory.LEASING, R.drawable.logo_adira, Color(0xFF222222), Color(0xFFFEC900), Color.White, 5, listOf("adira")),
        InstallmentProviderBrand("fif", "FIFGROUP", InstallmentProviderCategory.LEASING, R.drawable.logo_fif, Color(0xFF0B3B73), Color(0xFFEA4C23), Color.White, 10, listOf("fif", "fifgroup", "astra")),
        InstallmentProviderBrand("bca_finance", "BCA Finance", InstallmentProviderCategory.LEASING, R.drawable.logo_bca_finance, Color(0xFF00529C), Color(0xFF00A3E0), Color.White, 10, listOf("bca finance")),
        InstallmentProviderBrand("aeon", "AEON Credit", InstallmentProviderCategory.LEASING, R.drawable.logo_aeon, Color(0xFF6B2D83), Color(0xFF9E4FB8), Color.White, 2, listOf("aeon")),
        InstallmentProviderBrand("bfi", "BFI Finance", InstallmentProviderCategory.LEASING, R.drawable.logo_bfi, Color(0xFF0054A6), Color(0xFF3982CA), Color.White, 10, listOf("bfi")),
        InstallmentProviderBrand("baf", "BAF", InstallmentProviderCategory.LEASING, R.drawable.logo_baf, Color(0xFF173660), Color(0xFFF2B705), Color.White, 10, listOf("baf", "bussan")),
        InstallmentProviderBrand("kreditplus", "KreditPlus", InstallmentProviderCategory.LEASING, R.drawable.logo_kreditplus, Color(0xFF0091D5), Color(0xFFE63329), Color.White, 15, listOf("kreditplus", "kredit plus")),
        InstallmentProviderBrand("wom", "WOM Finance", InstallmentProviderCategory.LEASING, R.drawable.logo_wom, Color(0xFF004F9F), Color(0xFFF2C200), Color.White, 10, listOf("wom")),

        // Other
        InstallmentProviderBrand("credit_card", "Kartu Kredit", InstallmentProviderCategory.OTHER, null, Color(0xFF1F2937), Color(0xFF475569), Color.White, 15, listOf("kartu kredit", "cc", "credit card")),
        InstallmentProviderBrand("other", "Lainnya", InstallmentProviderCategory.OTHER, null, Color(0xFF334155), Color(0xFF64748B), Color.White, 10, emptyList())
    )

    fun forCategory(category: InstallmentProviderCategory): List<InstallmentProviderBrand> =
        all.filter { it.category == category }

    fun resolve(providerId: String?, providerName: String? = null): InstallmentProviderBrand {
        val pid = providerId?.trim()?.lowercase().orEmpty()
        all.firstOrNull { it.id == pid }?.let { return it }
        val pname = providerName?.trim()?.lowercase().orEmpty()
        if (pname.isNotEmpty()) {
            all.firstOrNull { b -> b.keywords.any { kw -> pname == kw || pname.contains(kw) } }?.let { return it }
        }
        return all.last()
    }
}

@Composable
fun ProviderLogoPill(
    brand: InstallmentProviderBrand,
    height: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White,
        border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
        modifier = modifier.height(height)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            if (brand.logoRes != null) {
                Image(
                    painter = painterResource(id = brand.logoRes),
                    contentDescription = brand.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(height - 9.dp)
                        .widthIn(min = 20.dp, max = 78.dp)
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (brand.id == "credit_card") AppIcons.CreditCard else AppIcons.Layers,
                        contentDescription = null,
                        tint = brand.cardBg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = brand.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = brand.cardBg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ProviderIconBadge(
    brand: InstallmentProviderBrand,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val ext = BukasThemeDefaults.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(if (brand.logoRes != null) Color.White else brand.cardBg)
            .border(1.dp, ext.border, RoundedCornerShape(10.dp))
            .padding(if (brand.logoRes != null) 4.dp else 7.dp)
    ) {
        if (brand.logoRes != null) {
            Image(
                painter = painterResource(id = brand.logoRes),
                contentDescription = brand.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = if (brand.id == "credit_card") AppIcons.CreditCard else AppIcons.Layers,
                contentDescription = brand.displayName,
                tint = Color.White,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun InstallmentProviderCard(
    summary: InstallmentProviderSummaryDto,
    selected: Boolean,
    blurred: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = InstallmentProviders.resolve(summary.providerId, summary.providerName)
    val ink = brand.contentColor
    val subInk = ink.copy(alpha = if (ink == Color.White) 0.78f else 0.72f)
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.08f)
    val borderWidth = if (selected) 2.5.dp else 1.dp
    val today = LocalDate.now().toEpochDay()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = brand.cardBg,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .width(182.dp)
            .height(114.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = ink.copy(alpha = if (ink == Color.White) 0.14f else 0.07f),
                    radius = size.height * 0.74f,
                    center = Offset(size.width * 0.96f, size.height * 0.14f)
                )
                drawRect(
                    color = brand.cardAccent,
                    topLeft = Offset(0f, size.height - 5.dp.toPx()),
                    size = Size(size.width, 5.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 13.dp, end = 12.dp, top = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ProviderLogoPill(brand = brand, height = 26.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (selected) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(ink.copy(alpha = 0.22f))
                            ) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = "Terpilih",
                                    tint = ink,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ink.copy(alpha = 0.18f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${summary.activeCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ink
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (summary.dueThisMonthAmount > 0L) "Bulan ini" else "Sisa total",
                            style = MaterialTheme.typography.labelSmall,
                            color = subInk
                        )
                        summary.nextDueEpochDay?.let { due ->
                            Text(
                                text = Formatters.dayMonthId(due),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (due < today) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (due < today && ink == Color.White) Color(0xFFFDE68A) else subInk
                            )
                        }
                    }
                    RupiahText(
                        amount = if (summary.dueThisMonthAmount > 0L) summary.dueThisMonthAmount else summary.remainingAmount,
                        blurred = blurred,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ink
                    )
                }
            }
        }
    }
}

@Composable
fun InstallmentProviderPicker(
    providers: List<InstallmentProviderBrand>,
    selectedId: String,
    onSelect: (InstallmentProviderBrand) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        providers.forEach { brand ->
            val selected = selectedId == brand.id
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(86.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) brand.cardBg.copy(alpha = 0.12f) else ext.softBg)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) brand.cardBg else ext.border,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(brand) }
                    .padding(horizontal = 6.dp, vertical = 10.dp)
            ) {
                ProviderIconBadge(brand = brand, size = 38.dp)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = brand.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
