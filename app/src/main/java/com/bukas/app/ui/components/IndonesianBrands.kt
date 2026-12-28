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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bukas.app.R
import com.bukas.app.core.WalletDto
import com.bukas.app.core.WalletType
import com.bukas.app.ui.theme.BukasThemeDefaults

data class FinancialBrand(
    val id: String,
    val displayName: String,
    val walletType: WalletType,
    @param:DrawableRes val logoRes: Int?,
    val cardBg: Color,
    val cardAccent: Color,
    val contentColor: Color,
    val hexColor: String,
    val keywords: List<String>
)

object IndonesianBrands {
    val banks: List<FinancialBrand> = listOf(
        FinancialBrand("bca", "BCA", WalletType.BANK, R.drawable.logo_bca, Color(0xFF00529C), Color(0xFF0D74C7), Color.White, "#00529C", listOf("bca", "klikbca", "mybca")),
        FinancialBrand("mandiri", "Mandiri", WalletType.BANK, R.drawable.logo_mandiri, Color(0xFF003D79), Color(0xFFFDB813), Color.White, "#003D79", listOf("mandiri", "livin")),
        FinancialBrand("bri", "BRI", WalletType.BANK, R.drawable.logo_bri, Color(0xFF00529B), Color(0xFFF37021), Color.White, "#00529B", listOf("bri", "brimo")),
        FinancialBrand("bni", "BNI", WalletType.BANK, R.drawable.logo_bni, Color(0xFF006677), Color(0xFFF15A22), Color.White, "#006677", listOf("bni", "wondr")),
        FinancialBrand("bsi", "BSI", WalletType.BANK, R.drawable.logo_bsi, Color(0xFF009A93), Color(0xFFF8AD3C), Color.White, "#009A93", listOf("bsi", "syariah", "byond")),
        FinancialBrand("seabank", "SeaBank", WalletType.BANK, R.drawable.logo_seabank, Color(0xFFEE4D2D), Color(0xFFFF8A3D), Color.White, "#EE4D2D", listOf("seabank", "sea bank")),
        FinancialBrand("jago", "Bank Jago", WalletType.BANK, R.drawable.logo_jago, Color(0xFFFBB03B), Color(0xFF5B2C83), Color(0xFF18181B), "#FBB03B", listOf("jago")),
        FinancialBrand("blu", "blu", WalletType.BANK, R.drawable.logo_blu, Color(0xFF00A8C6), Color(0xFF5CE1E6), Color.White, "#00A8C6", listOf("blu")),
        FinancialBrand("jenius", "Jenius", WalletType.BANK, R.drawable.logo_jenius, Color(0xFF009FE3), Color(0xFF006BA6), Color.White, "#009FE3", listOf("jenius", "btpn")),
        FinancialBrand("cimb", "CIMB Niaga", WalletType.BANK, R.drawable.logo_cimb, Color(0xFF8C0A11), Color(0xFFC8102E), Color.White, "#8C0A11", listOf("cimb", "octo")),
        FinancialBrand("permata", "Permata", WalletType.BANK, R.drawable.logo_permata, Color(0xFF4F7D0F), Color(0xFF84BD00), Color.White, "#4F7D0F", listOf("permata")),
        FinancialBrand("neobank", "Neobank", WalletType.BANK, R.drawable.logo_neobank, Color(0xFFF5B400), Color(0xFF1F2937), Color(0xFF18181B), "#F5B400", listOf("neobank", "bnc", "neo commerce"))
    )

    val ewallets: List<FinancialBrand> = listOf(
        FinancialBrand("gopay", "GoPay", WalletType.EWALLET, R.drawable.logo_gopay, Color(0xFF00AED6), Color(0xFF0086B3), Color.White, "#00AED6", listOf("gopay", "go-pay", "gojek")),
        FinancialBrand("dana", "DANA", WalletType.EWALLET, R.drawable.logo_dana, Color(0xFF108EE9), Color(0xFF49B5FF), Color.White, "#108EE9", listOf("dana")),
        FinancialBrand("ovo", "OVO", WalletType.EWALLET, R.drawable.logo_ovo, Color(0xFF4C3494), Color(0xFF7B5DC7), Color.White, "#4C3494", listOf("ovo")),
        FinancialBrand("shopeepay", "ShopeePay", WalletType.EWALLET, R.drawable.logo_shopeepay, Color(0xFFEE4D2D), Color(0xFFFF7A59), Color.White, "#EE4D2D", listOf("shopeepay", "shopee", "spay")),
        FinancialBrand("linkaja", "LinkAja", WalletType.EWALLET, R.drawable.logo_linkaja, Color(0xFFD92027), Color(0xFFFF5A5F), Color.White, "#D92027", listOf("linkaja", "link aja"))
    )

    val cashBrand = FinancialBrand(
        id = "cash",
        displayName = "Tunai",
        walletType = WalletType.CASH,
        logoRes = null,
        cardBg = Color(0xFF0B5442),
        cardAccent = Color(0xFF178A6C),
        contentColor = Color.White,
        hexColor = "#0B5442",
        keywords = listOf("tunai", "cash", "dompet", "uang")
    )

    private val fallbackBank = FinancialBrand(
        id = "bank_other",
        displayName = "Bank",
        walletType = WalletType.BANK,
        logoRes = null,
        cardBg = Color(0xFF1E3A5F),
        cardAccent = Color(0xFF335C8E),
        contentColor = Color.White,
        hexColor = "#1E3A5F",
        keywords = emptyList()
    )

    private val fallbackEwallet = FinancialBrand(
        id = "ewallet_other",
        displayName = "E-Wallet",
        walletType = WalletType.EWALLET,
        logoRes = null,
        cardBg = Color(0xFF334155),
        cardAccent = Color(0xFF475569),
        contentColor = Color.White,
        hexColor = "#334155",
        keywords = emptyList()
    )

    val allTransferBrands: List<FinancialBrand> = banks + ewallets

    fun forWalletType(type: WalletType): List<FinancialBrand> = when (type) {
        WalletType.BANK -> banks
        WalletType.EWALLET -> ewallets
        WalletType.CASH -> listOf(cashBrand)
    }

    fun resolve(name: String, walletType: WalletType? = null): FinancialBrand {
        val low = name.trim().lowercase()
        val matched = (banks + ewallets + cashBrand).firstOrNull { brand ->
            brand.keywords.any { kw -> low == kw || low.contains(kw) }
        }
        if (matched != null) return matched
        return when (walletType) {
            WalletType.BANK -> fallbackBank
            WalletType.EWALLET -> fallbackEwallet
            WalletType.CASH -> cashBrand
            null -> fallbackBank
        }
    }
}

@Composable
fun BrandLogoPill(
    brand: FinancialBrand,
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
                        .widthIn(min = 20.dp, max = 68.dp)
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (brand.walletType == WalletType.CASH) AppIcons.Banknote else AppIcons.Wallet,
                        contentDescription = null,
                        tint = brand.cardBg,
                        modifier = Modifier.size(15.dp)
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
fun BrandIconBadge(
    brand: FinancialBrand,
    size: Dp = 32.dp,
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
            .padding(if (brand.logoRes != null) 4.dp else 6.dp)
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
                imageVector = if (brand.walletType == WalletType.CASH) AppIcons.Banknote else AppIcons.Wallet,
                contentDescription = brand.displayName,
                tint = Color.White,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun BrandedWalletCard(
    wallet: WalletDto,
    selected: Boolean,
    blurred: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = IndonesianBrands.resolve(wallet.name, wallet.walletType)
    val ink = brand.contentColor
    val subInk = ink.copy(alpha = if (ink == Color.White) 0.78f else 0.72f)
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.08f)
    val borderWidth = if (selected) 2.5.dp else 1.dp

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = brand.cardBg,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .width(188.dp)
            .height(120.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle flat geometric brand stripe/arc (no glow or blur slop)
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = brand.cardAccent.copy(alpha = 0.36f),
                    radius = size.height * 0.72f,
                    center = Offset(size.width * 0.96f, size.height * 0.14f)
                )
                drawRect(
                    color = brand.cardAccent,
                    topLeft = Offset(0f, size.height - 5.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(size.width, 5.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BrandLogoPill(brand = brand, height = 28.dp)
                        if (wallet.isDefault) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(ink.copy(alpha = 0.9f))
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selected) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(ink.copy(alpha = 0.22f))
                            ) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = "Terpilih",
                                    tint = ink,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onEdit)
                        ) {
                            Icon(
                                imageVector = AppIcons.Edit,
                                contentDescription = "Edit ${wallet.name}",
                                tint = ink.copy(alpha = 0.88f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.padding(end = 8.dp)) {
                    if (!wallet.name.equals(brand.displayName, ignoreCase = true)) {
                        Text(
                            text = wallet.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = subInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                    RupiahText(
                        amount = wallet.currentBalance,
                        blurred = blurred,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = ink
                    )
                }
            }
        }
    }
}

@Composable
fun BrandPickerSection(
    brands: List<FinancialBrand>,
    selectedBrandId: String?,
    onSelect: (FinancialBrand) -> Unit
) {
    val ext = BukasThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        brands.forEach { brand ->
            val selected = selectedBrandId == brand.id
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(82.dp)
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
                BrandIconBadge(brand = brand, size = 38.dp)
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
