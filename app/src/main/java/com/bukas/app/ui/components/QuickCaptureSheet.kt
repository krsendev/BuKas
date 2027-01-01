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
    initialAmount: Long? = null,
    initialTitle: String = "",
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
        occurredEpochDay: Long,
        receiptPath: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val ext = BukasThemeDefaults.colors
    val today = LocalDate.now().toEpochDay()

    var rawInput by remember { mutableStateOf(initialText) }
    var intent by remember { mutableStateOf(initialIntent ?: QuickIntent.EXPENSE) }
    var amountText by remember { mutableStateOf(if (initialAmount != null && initialAmount > 0L) initialAmount.toString() else "") }
    var titleText by remember { mutableStateOf(initialTitle) }
    var categoryText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var selectedWalletId by remember { mutableStateOf(wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id) }
    var occurredEpochDay by remember { mutableLongStateOf(today) }
    var dueDateEpochDay by remember { mutableStateOf<Long?>(null) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var affectWallet by remember { mutableStateOf(true) }
    var splitSelfText by remember { mutableStateOf("") }
    var receiptPath by remember { mutableStateOf<String?>(null) }
    var userEditedManually by remember { mutableStateOf(false) }
    var parsedPreview by remember { mutableStateOf<ParsedQuickInputDto?>(null) }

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
                Toast.makeText(context, "Foto bukti dilampirkan", Toast.LENGTH_SHORT).show()
            }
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
                Text("Catat cepat", style = MaterialTheme.typography.titleLarge)
            }

            OutlinedTextField(
                value = rawInput,
                onValueChange = {
                    userEditedManually = false
                    rawInput = it
                },
                placeholder = { Text("ditalangin Raka 45rb") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = {
                        try {
                            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Sebutkan transaksi atau hutang")
                            }
                            voiceLauncher.launch(i)
                        } catch (_: Exception) {
                            Toast.makeText(context, "Input suara belum tersedia di perangkat ini", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(AppIcons.Mic, contentDescription = "Input suara", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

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
                    p.amount?.let { StatusPill(Formatters.rupiah(it), ext.softBg, MaterialTheme.colorScheme.onSurface) }
                    p.contactName?.let { StatusPill(it, ext.infoSoft, ext.info) }
                    p.walletName?.let { StatusPill(it, ext.softBg, MaterialTheme.colorScheme.onSurface) }
                    p.dueDateLabel?.let { StatusPill("Tenggat $it", ext.warningSoft, ext.warning) }
                }
            }

            if (rawInput.isBlank()) {
                val examples = listOf(
                    "kopi 28rb gopay",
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickIntent.entries.forEach { item ->
                    FilterChip(
                        selected = intent == item,
                        onClick = {
                            userEditedManually = true
                            intent = item
                            if (item == QuickIntent.EXPENSE || item == QuickIntent.INCOME) {
                                affectWallet = true
                            }
                        },
                        label = { Text(item.label) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }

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
                    shape = RoundedCornerShape(10.dp),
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
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = titleText,
                onValueChange = {
                    userEditedManually = true
                    titleText = it
                },
                label = { Text("Keterangan") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (intent == QuickIntent.I_OWE || intent == QuickIntent.OWED_TO_ME) {
                OutlinedTextField(
                    value = contactName,
                    onValueChange = {
                        userEditedManually = true
                        contactName = it
                    },
                    label = { Text("Nama kontak") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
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
                                label = { Text(c.name) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }

                Text("Jatuh tempo", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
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
                    listOf(
                        "Tanpa" to null,
                        "Besok" to (today + 1),
                        "3 hari" to (today + 3),
                        "7 hari" to (today + 7),
                        "Gajian" to paydayEpoch
                    ).forEach { (label, epoch) ->
                        FilterChip(
                            selected = dueDateEpochDay == epoch,
                            onClick = {
                                userEditedManually = true
                                dueDateEpochDay = epoch
                            },
                            label = { Text(label) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                    val presetDueSet = setOf(null, today + 1, today + 3, today + 7, paydayEpoch)
                    val customDue = dueDateEpochDay != null && dueDateEpochDay !in presetDueSet
                    FilterChip(
                        selected = customDue,
                        onClick = { showDueDatePicker = true },
                        leadingIcon = {
                            Icon(AppIcons.Calendar, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        label = { Text(if (customDue) Formatters.dateShortId(dueDateEpochDay!!) else "Pilih") },
                        shape = RoundedCornerShape(50)
                    )
                }
                if (showDueDatePicker) {
                    BukasDatePickerDialog(
                        initialEpochDay = dueDateEpochDay ?: (today + 7),
                        onDismiss = { showDueDatePicker = false },
                        onSelect = {
                            userEditedManually = true
                            dueDateEpochDay = it
                        }
                    )
                }

                if (intent == QuickIntent.OWED_TO_ME) {
                    OutlinedTextField(
                        value = splitSelfText,
                        onValueChange = { splitSelfText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Porsi sendiri (Rp)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (intent == QuickIntent.OWED_TO_ME) "Potong saldo dompet" else "Masuk saldo dompet",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(checked = affectWallet, onCheckedChange = { affectWallet = it })
                }
            }

            if (affectWallet || intent == QuickIntent.EXPENSE || intent == QuickIntent.INCOME) {
                Text("Dompet", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    wallets.forEach { w ->
                        val brand = IndonesianBrands.resolve(w.name, w.walletType)
                        FilterChip(
                            selected = selectedWalletId == w.id,
                            onClick = { selectedWalletId = w.id },
                            leadingIcon = { BrandIconBadge(brand = brand, size = 20.dp) },
                            label = { Text(w.name) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            TransactionDateField(
                label = "Tanggal transaksi",
                epochDay = occurredEpochDay,
                onEpochDayChange = { occurredEpochDay = it }
            )

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Catatan (opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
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
                    border = BorderStroke(1.dp, ext.border),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(AppIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (receiptPath != null) "Bukti siap" else "Foto struk")
                }

                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (amt <= 0L) {
                            Toast.makeText(context, "Masukkan nominal lebih dari Rp0", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if ((intent == QuickIntent.I_OWE || intent == QuickIntent.OWED_TO_ME) && contactName.isBlank()) {
                            Toast.makeText(context, "Nama kontak wajib diisi", Toast.LENGTH_SHORT).show()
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
                            occurredEpochDay,
                            receiptPath
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
