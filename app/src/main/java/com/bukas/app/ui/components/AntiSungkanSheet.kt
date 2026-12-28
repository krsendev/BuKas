package com.bukas.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bukas.app.card.DebtCardRenderer
import com.bukas.app.core.*
import com.bukas.app.share.WhatsAppShareHelper
import com.bukas.app.ui.theme.BukasThemeDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AntiSungkanSheet(
    contactName: String,
    contactPhone: String,
    direction: DebtDirection,
    netAmount: Long,
    totalOriginal: Long,
    items: List<WaItemInput>,
    paymentAccounts: List<PaymentAccountDto>,
    qrisImagePath: String?,
    onGenerateMessage: suspend (
        tone: WaTone,
        variationIndex: Int,
        includeItems: Boolean,
        includeAccounts: Boolean
    ) -> WaMessageResponse?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ext = BukasThemeDefaults.colors

    var tone by remember {
        mutableStateOf(if (direction == DebtDirection.I_OWE) WaTone.KONFIRMASI_BAYAR else WaTone.SANTAI)
    }
    var variationIndex by remember { mutableIntStateOf(0) }
    var includeItems by remember { mutableStateOf(true) }
    var includeAccounts by remember { mutableStateOf(direction == DebtDirection.OWED_TO_ME && paymentAccounts.isNotEmpty()) }
    var messageText by remember { mutableStateOf("") }
    var normalizedPhone by remember { mutableStateOf("") }
    var cardBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(tone, variationIndex, includeItems, includeAccounts) {
        val resp = onGenerateMessage(tone, variationIndex, includeItems, includeAccounts)
        if (resp != null) {
            messageText = resp.message
            normalizedPhone = resp.normalizedPhone
        }
        cardBitmap = withContext(Dispatchers.Default) {
            DebtCardRenderer.renderCardBitmap(
                context = context,
                contactName = contactName,
                direction = direction,
                netAmount = netAmount,
                totalOriginal = totalOriginal,
                items = items,
                accounts = paymentAccounts,
                includeItems = includeItems,
                includeAccounts = includeAccounts,
                qrisImagePath = qrisImagePath
            )
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ext.cardBg,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                BukasMascotAvatar(size = 34.dp)
                Spacer(Modifier.width(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(contactName, style = MaterialTheme.typography.titleLarge)
                    StatusPill(
                        text = Formatters.rupiahCompact(netAmount),
                        containerColor = if (direction == DebtDirection.OWED_TO_ME) ext.incomeSoft else ext.expenseSoft,
                        contentColor = if (direction == DebtDirection.OWED_TO_ME) ext.income else ext.expense
                    )
                }
                StatusPill(
                    text = "${variationIndex + 1}/3",
                    containerColor = ext.softBg,
                    contentColor = ext.mutedText
                )
                IconButton(onClick = { variationIndex = (variationIndex + 1) % 3 }, modifier = Modifier.size(40.dp)) {
                    Icon(AppIcons.Shuffle, contentDescription = "Acak variasi", tint = MaterialTheme.colorScheme.primary)
                }
            }

            val toneScroll = rememberScrollState()
            var autoScrolledTone by remember { mutableStateOf(false) }
            LaunchedEffect(toneScroll.maxValue) {
                if (!autoScrolledTone && tone == WaTone.KONFIRMASI_BAYAR && toneScroll.maxValue > 0) {
                    toneScroll.scrollTo(toneScroll.maxValue)
                    autoScrolledTone = true
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(toneScroll),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WaTone.entries.forEach { t ->
                    FilterChip(
                        selected = tone == t,
                        onClick = {
                            tone = t
                            variationIndex = 0
                        },
                        label = { Text(t.label) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = includeItems,
                    onClick = { includeItems = !includeItems },
                    label = { Text("Rincian item") },
                    shape = RoundedCornerShape(50)
                )
                FilterChip(
                    selected = includeAccounts,
                    onClick = { includeAccounts = !includeAccounts },
                    label = { Text("Rekening / QRIS") },
                    enabled = paymentAccounts.isNotEmpty() || !qrisImagePath.isNullOrBlank(),
                    shape = RoundedCornerShape(50)
                )
            }

            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                label = { Text("Pesan WA") },
                minLines = 4,
                maxLines = 7,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            cardBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Preview Kartu BuKas",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF5F6F8))
                        .border(1.dp, ext.border, RoundedCornerShape(14.dp))
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { WhatsAppShareHelper.copyText(context, "Pesan BuKas", messageText) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ext.border),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(AppIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Salin")
                }
                Button(
                    onClick = { WhatsAppShareHelper.sendTextToWhatsApp(context, normalizedPhone, messageText) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(46.dp)
                ) {
                    Icon(AppIcons.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kirim WA", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = {
                    val uri = DebtCardRenderer.renderAndSaveShareUri(
                        context = context,
                        contactName = contactName,
                        direction = direction,
                        netAmount = netAmount,
                        totalOriginal = totalOriginal,
                        items = items,
                        accounts = paymentAccounts,
                        includeItems = includeItems,
                        includeAccounts = includeAccounts,
                        qrisImagePath = qrisImagePath
                    )
                    WhatsAppShareHelper.shareImageWithCaption(context, uri, messageText)
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Icon(AppIcons.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Bagikan kartu + pesan")
            }
        }
    }
}
