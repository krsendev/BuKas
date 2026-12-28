package com.bukas.app.ui.components

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bukas.app.core.*
import com.bukas.app.ui.theme.BukasThemeDefaults
import kotlinx.coroutines.delay
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCaptureSheet(
    initialText: String = "",
    initialIntent: QuickIntent? = null,
    wallets: List<WalletDto>,
    contacts: List<ContactSummaryDto>,
    paydayOfMonth: Int,
    onParse: suspend (String) -> ParsedQuickInputDto?,
    onDismiss: () -> Unit,
    onSave: (
        intent: QuickIntent,
        amount: Long,
        title: String,
        category: String,
        note: String,
        contactName: String,
        contactPhone: String,
        walletId: String?,
        toWalletId: String?,
        dueDateEpochDay: Long?,
        affectWallet: Boolean,
        splitSelfAmount: Long,
        receiptPath: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val ext = BukasThemeDefaults.colors
    val today = LocalDate.now().toEpochDay()

    var rawInput by remember { mutableStateOf(initialText) }
    var intent by remember { mutableStateOf(initialIntent ?: QuickIntent.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var titleText by remember { mutableStateOf("") }
    var categoryText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var selectedWalletId by remember { mutableStateOf(wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id) }
    var dueDateEpochDay by remember { mutableStateOf<Long?>(null) }
    var affectWallet by remember { mutableStateOf(true) }
    var splitSelfText by remember { mutableStateOf("") }
    var receiptPath by remember { mutableStateOf<String?>(null) }
    var userEditedManually by remember { mutableStateOf(false) }
    var parsedPreview by remember { mutableStateOf<ParsedQuickInputDto?>(null) }

    // Live on-device Rust NLP parsing
    LaunchedEffect(rawInput) {
        if (rawInput.isBlank()) {
            parsedPreview = null
            return@LaunchedEffect
        }
        delay(120)
        val parsed = onParse(rawInput)
        parsedPreview = parsed
        if (parsed != null && !userEditedManually) {
            if (initialIntent == null) intent = parsed.intent
            parsed.amount?.let { amountText = it.toString() }
            titleText = parsed.title
            categoryText = parsed.category
            if (!parsed.contactName.isNullOrBlank()) contactName = parsed.contactName
            if (!parsed.walletId.isNullOrBlank()) selectedWalletId = parsed.walletId
            if (parsed.dueDateEpochDay != null) dueDateEpochDay = parsed.dueDateEpochDay
            affectWallet = when (parsed.intent) {
                QuickIntent.EXPENSE, QuickIntent.INCOME -> true
                QuickIntent.OWED_TO_ME -> true
                QuickIntent.I_OWE -> rawInput.lowercase().contains("pinjam") && !rawInput.lowercase().contains("ditalangin")
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                userEditedManually = false
                rawInput = spoken
            }
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val copied = Formatters.copyUriToInternalStorage(context, uri, "receipts", "bukti")
            if (copied != null) {
                receiptPath = copied
                Toast.makeText(context, "Foto bukti dilampirkan!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ext.cardBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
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
                BukasMascotAvatar(size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Catat Cepat BuKas", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Ketik 1 kalimat santai atau isi kolom di bawah",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
            }

            // Natural language capture field + Voice Input button
            OutlinedTextField(
                value = rawInput,
                onValueChange = {
                    userEditedManually = false
                    rawInput = it
                },
                placeholder = {
                    Text("cth: ditalangin Raka 45rb sate bayar gajian")
                },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = {
                        try {
                            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Sebutkan transaksi atau hutang...")
                            }
                            voiceLauncher.launch(i)
                        } catch (_: Exception) {
                            Toast.makeText(context, "Input suara belum tersedia di perangkat ini", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(AppIcons.Mic, contentDescription = "Input suara", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Live NLP preview chips
            parsedPreview?.let { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = p.intent.label,
                        containerColor = when (p.intent) {
                            QuickIntent.INCOME, QuickIntent.OWED_TO_ME -> ext.incomeSoft
                            QuickIntent.EXPENSE, QuickIntent.I_OWE -> ext.expenseSoft
                        },
                        contentColor = when (p.intent) {
                            QuickIntent.INCOME, QuickIntent.OWED_TO_ME -> ext.income
                            QuickIntent.EXPENSE, QuickIntent.I_OWE -> ext.expense
                        }
                    )
                    p.amount?.let {
                        StatusPill(Formatters.rupiah(it), ext.softBg, MaterialTheme.colorScheme.onSurface)
                    }
                    p.contactName?.let {
                        StatusPill(it, ext.infoSoft, ext.info)
                    }
                    p.walletName?.let {
                        StatusPill(it, ext.softBg, MaterialTheme.colorScheme.onSurface)
                    }
                    p.dueDateLabel?.let {
                        StatusPill("Tenggat: $it", ext.warningSoft, ext.warning)
                    }
                }
            }

            // Quick examples row
            if (rawInput.isBlank()) {
                val examples = listOf(
                    "kopi 28rb qris",
                    "gajian 5jt masuk bca",
                    "ditalangin Raka 45rb sate bayar gajian",
                    "pinjemin Dika 150rb"
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    examples.forEach { ex ->
                        SuggestionChip(
                            onClick = {
                                userEditedManually = false
                                rawInput = ex
                            },
                            label = { Text(ex, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            HorizontalDivider(color = ext.border)

            // 4-Intent segmented pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickIntent.entries.forEach { item ->
                    val selected = intent == item
                    FilterChip(
                        selected = selected,
                        onClick = {
                            userEditedManually = true
                            intent = item
                            if (item == QuickIntent.EXPENSE || item == QuickIntent.INCOME) {
                                affectWallet = true
                            }
                        },
                        label = { Text(item.label) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Amount & Title
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        userEditedManually = true
                        amountText = it.filter { ch -> ch.isDigit() }
                    },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = categoryText,
                    onValueChange = {
                        userEditedManually = true
                        categoryText = it
                    },
                    label = { Text("Kategori") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = titleText,
                onValueChange = {
                    userEditedManually = true
                    titleText = it
                },
                label = { Text("Keterangan singkat") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Debt-specific fields
            if (intent == QuickIntent.I_OWE || intent == QuickIntent.OWED_TO_ME) {
                OutlinedTextField(
                    value = contactName,
                    onValueChange = {
                        userEditedManually = true
                        contactName = it
                    },
                    label = { Text("Nama orang / kontak") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (contacts.isNotEmpty() && contactName.isBlank()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        contacts.take(6).forEach { c ->
                            AssistChip(
                                onClick = {
                                    userEditedManually = true
                                    contactName = c.name
                                    contactPhone = c.phoneNumber
                                },
                                label = { Text(c.name) }
                            )
                        }
                    }
                }

                // Due date quick chips
                Text("Jatuh Tempo", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                val paydayEpoch = remember(today, paydayOfMonth) {
                    val d = LocalDate.ofEpochDay(today)
                    val maxThis = d.lengthOfMonth()
                    val candidate = d.withDayOfMonth(paydayOfMonth.coerceIn(1, maxThis))
                    if (!candidate.isBefore(d)) candidate.toEpochDay()
                    else {
                        val next = d.plusMonths(1)
                        next.withDayOfMonth(paydayOfMonth.coerceIn(1, next.lengthOfMonth())).toEpochDay()
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = listOf(
                        "Tanpa" to null,
                        "Besok" to (today + 1),
                        "3 hari" to (today + 3),
                        "7 hari" to (today + 7),
                        "Gajian" to paydayEpoch
                    )
                    options.forEach { (label, epoch) ->
                        FilterChip(
                            selected = dueDateEpochDay == epoch,
                            onClick = {
                                userEditedManually = true
                                dueDateEpochDay = epoch
                            },
                            label = { Text(label) }
                        )
                    }
                }

                if (intent == QuickIntent.OWED_TO_ME) {
                    OutlinedTextField(
                        value = splitSelfText,
                        onValueChange = { splitSelfText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Porsi sendiri opsional (split bill Rp)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sesuaikan saldo dompet", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            if (intent == QuickIntent.OWED_TO_ME) "Kurangi dompet (tidak masuk grafik jajan)"
                            else "Nyalakan jika uang tunai/transfer masuk dompet",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    Switch(checked = affectWallet, onCheckedChange = { affectWallet = it })
                }
            }

            // Wallet selector
            if (affectWallet || intent == QuickIntent.EXPENSE || intent == QuickIntent.INCOME) {
                Text("Dompet", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    wallets.forEach { w ->
                        FilterChip(
                            selected = selectedWalletId == w.id,
                            onClick = { selectedWalletId = w.id },
                            label = { Text(w.name) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Catatan tambahan (opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { photoLauncher.launch("image/*") },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Icon(AppIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (receiptPath != null) "Struk terlampir ✓" else "Foto Struk")
                }

                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (amt <= 0L) {
                            Toast.makeText(context, "Masukkan nominal lebih dari Rp0", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if ((intent == QuickIntent.I_OWE || intent == QuickIntent.OWED_TO_ME) && contactName.isBlank()) {
                            Toast.makeText(context, "Nama orang / kontak wajib diisi", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        onSave(
                            intent,
                            amt,
                            titleText.ifBlank { intent.label },
                            categoryText.ifBlank { if (intent == QuickIntent.INCOME) "Pemasukan" else "Lainnya" },
                            noteText,
                            contactName.trim(),
                            contactPhone.trim(),
                            selectedWalletId,
                            null,
                            dueDateEpochDay,
                            affectWallet,
                            splitSelfText.toLongOrNull() ?: 0L,
                            receiptPath
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Simpan Catatan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
