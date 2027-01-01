package com.bukas.app.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukas.app.BuildConfig
import com.bukas.app.core.*
import com.bukas.app.export.MonthlyReportExporter
import com.bukas.app.ui.components.*
import com.bukas.app.ui.screens.*
import com.bukas.app.ui.theme.BukasTheme
import com.bukas.app.ui.theme.BukasThemeDefaults
import com.bukas.app.update.AppUpdateManager
import com.bukas.app.update.AppUpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun BukasApp(
    viewModel: MainViewModel,
    quickAction: String? = null,
    onConsumeQuickAction: () -> Unit = {},
    onRequestToggleBiometricLock: (Boolean) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var debtInitialSubTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedSettingsSectionName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedSettingsSection = selectedSettingsSectionName?.let { name ->
        runCatching { SettingsSection.valueOf(name) }.getOrNull()
    }

    var showQuickCapture by remember { mutableStateOf(false) }
    var quickCaptureInitialText by remember { mutableStateOf("") }
    var quickCaptureInitialIntent by remember { mutableStateOf<QuickIntent?>(null) }
    var quickCaptureInitialAmount by remember { mutableStateOf<Long?>(null) }
    var quickCaptureInitialTitle by remember { mutableStateOf("") }
    var payingDebt by remember { mutableStateOf<DebtDto?>(null) }
    var offsetCandidate by remember { mutableStateOf<MutualOffsetCandidateDto?>(null) }
    var showWalletDialog by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<WalletDto?>(null) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var showAddAccountDialog by remember { mutableStateOf(false) }

    var showInstallmentSheet by remember { mutableStateOf(false) }
    var editingInstallment by remember { mutableStateOf<InstallmentPlanDto?>(null) }
    var instInitialOngoingMode by remember { mutableStateOf(false) }
    var instPrefillTitle by remember { mutableStateOf("") }
    var instPrefillMonthly by remember { mutableStateOf<Long?>(null) }
    var instPrefillTenor by remember { mutableStateOf<Int?>(null) }
    data class PayInstallmentTarget(val plan: InstallmentPlanDto, val term: InstallmentTermDto?)
    var payInstallmentTarget by remember { mutableStateOf<PayInstallmentTarget?>(null) }

    var showRecurringSheet by remember { mutableStateOf(false) }
    var editingRecurring by remember { mutableStateOf<RecurringBillDto?>(null) }
    var payingRecurring by remember { mutableStateOf<RecurringBillDto?>(null) }

    var showAffordabilitySheet by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showUpdateSheet by remember { mutableStateOf(false) }

    val installPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.recheckInstallPermissionAndInstall()
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        MonthlyReportExporter.exportPdfToUri(
                            context = context,
                            uri = uri,
                            dashboard = state.dashboard,
                            cashflow = state.cashflow,
                            installments = state.installments,
                            recurring = state.recurringBills
                        )
                    }
                }.onSuccess {
                    Toast.makeText(context, "Laporan PDF berhasil disimpan", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, it.message ?: "Gagal menyimpan PDF", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        MonthlyReportExporter.exportCsvToUri(
                            context = context,
                            uri = uri,
                            cashflow = state.cashflow
                        )
                    }
                }.onSuccess {
                    Toast.makeText(context, "Laporan CSV berhasil disimpan", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, it.message ?: "Gagal menyimpan CSV", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(quickAction) {
        when (quickAction) {
            "QUICK_CAPTURE" -> {
                quickCaptureInitialText = ""
                quickCaptureInitialIntent = null
                quickCaptureInitialAmount = null
                quickCaptureInitialTitle = ""
                showQuickCapture = true
                onConsumeQuickAction()
            }
            "ADD_INSTALLMENT" -> {
                activeTab = 2
                editingInstallment = null
                instInitialOngoingMode = false
                instPrefillTitle = ""
                instPrefillMonthly = null
                instPrefillTenor = null
                showInstallmentSheet = true
                onConsumeQuickAction()
            }
            "AFFORDABILITY_CHECK" -> {
                showAffordabilitySheet = true
                onConsumeQuickAction()
            }
        }
    }

    data class WaTarget(
        val contactName: String,
        val contactPhone: String,
        val direction: DebtDirection,
        val netAmount: Long,
        val totalOriginal: Long,
        val items: List<WaItemInput>
    )
    var waTarget by remember { mutableStateOf<WaTarget?>(null) }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    BukasTheme(themeMode = state.dashboard.settings.themeMode) {
        val ext = BukasThemeDefaults.colors
        val today = LocalDate.now().toEpochDay()

        BackHandler(
            enabled = state.selectedContactDetail != null ||
                state.selectedInstallmentDetail != null ||
                selectedSettingsSection != null
        ) {
            when {
                state.selectedContactDetail != null -> viewModel.closeContactDetail()
                state.selectedInstallmentDetail != null -> viewModel.closeInstallmentDetail()
                selectedSettingsSection != null -> selectedSettingsSectionName = null
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (state.selectedContactDetail == null &&
                    state.selectedInstallmentDetail == null &&
                    selectedSettingsSection == null
                ) {
                    Column {
                        HorizontalDivider(color = ext.border, thickness = 1.dp)
                        NavigationBar(
                            containerColor = ext.cardBg,
                            tonalElevation = 0.dp
                        ) {
                            val navItems = listOf(
                                Triple(0, "Beranda", AppIcons.Home),
                                Triple(1, "Arus Kas", AppIcons.Wallet),
                                Triple(2, "Cicilan", AppIcons.Installment),
                                Triple(3, "Hutang", AppIcons.Debt),
                                Triple(4, "Pengaturan", AppIcons.Settings)
                            )
                            navItems.forEach { (index, label, icon) ->
                                val selected = activeTab == index
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        activeTab = index
                                        if (index == 3) debtInitialSubTab = 0
                                    },
                                    icon = {
                                        when {
                                            index == 2 && (state.dashboard.urgentInstallmentCount + state.dashboard.urgentRecurringCount) > 0 -> {
                                                BadgedBox(badge = { Badge { Text("${state.dashboard.urgentInstallmentCount + state.dashboard.urgentRecurringCount}") } }) {
                                                    Icon(icon, contentDescription = label)
                                                }
                                            }
                                            index == 3 && state.dashboard.mutualOffsetCount > 0 -> {
                                                BadgedBox(badge = { Badge { Text("${state.dashboard.mutualOffsetCount}") } }) {
                                                    Icon(icon, contentDescription = label)
                                                }
                                            }
                                            else -> Icon(icon, contentDescription = label)
                                        }
                                    },
                                    label = {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                letterSpacing = (-0.2).sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = ext.incomeSoft,
                                        unselectedIconColor = ext.mutedText,
                                        unselectedTextColor = ext.mutedText
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val detail = state.selectedContactDetail
                val instDetail = state.selectedInstallmentDetail
                if (detail != null) {
                    ContactDetailScreen(
                        detail = detail,
                        blurred = state.dashboard.settings.privacyBlurEnabled,
                        onBack = { viewModel.closeContactDetail() },
                        onUpdateContact = { name, phone, note ->
                            viewModel.updateContact(detail.summary.id, name, phone, note)
                        },
                        onOpenWaSheet = {
                            val dir = if (detail.summary.netBalance >= 0) DebtDirection.OWED_TO_ME else DebtDirection.I_OWE
                            val amt = kotlin.math.abs(detail.summary.netBalance).let {
                                if (it > 0L) it else detail.activeDebts.firstOrNull()?.remainingAmount ?: 0L
                            }
                            val items = detail.activeDebts.map { d ->
                                WaItemInput(
                                    title = d.title,
                                    remainingAmount = d.remainingAmount,
                                    dueDateLabel = d.dueDateEpochDay?.let { Formatters.dueLabel(it, today) }
                                )
                            }
                            val origSum = detail.activeDebts.filter { it.direction == dir }.sumOf { it.originalAmount }
                            waTarget = WaTarget(
                                contactName = detail.summary.name,
                                contactPhone = detail.summary.phoneNumber,
                                direction = dir,
                                netAmount = amt,
                                totalOriginal = origSum.coerceAtLeast(amt),
                                items = items
                            )
                        },
                        onPayDebt = { payingDebt = it },
                        onDeleteDebt = { viewModel.deleteDebt(it) },
                        onExecuteMutualOffset = {
                            state.mutualOffsets.find { it.contactId == detail.summary.id }?.let {
                                offsetCandidate = it
                            }
                        }
                    )
                } else if (instDetail != null) {
                    InstallmentDetailScreen(
                        plan = instDetail,
                        blurred = state.dashboard.settings.privacyBlurEnabled,
                        onBack = { viewModel.closeInstallmentDetail() },
                        onEdit = {
                            editingInstallment = instDetail
                            showInstallmentSheet = true
                        },
                        onDelete = { viewModel.deleteInstallment(instDetail.id) },
                        onPayTerm = { term -> payInstallmentTarget = PayInstallmentTarget(instDetail, term) },
                        onPayAll = { payInstallmentTarget = PayInstallmentTarget(instDetail, null) },
                        onUnpayTerm = { term -> viewModel.unpayInstallmentTerm(term.id) }
                    )
                } else if (selectedSettingsSection != null) {
                    SettingsDetailScreen(
                        section = selectedSettingsSection,
                        settings = state.dashboard.settings,
                        wallets = state.dashboard.wallets,
                        updateState = state.updateState,
                        onBack = { selectedSettingsSectionName = null },
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onTestNotification = { viewModel.testNotification() },
                        onAddWallet = {
                            editingWallet = null
                            showWalletDialog = true
                        },
                        onDeleteWallet = { viewModel.deleteWallet(it) },
                        onAddAccountClick = { showAddAccountDialog = true },
                        onExportJson = { viewModel.exportBackupJson() },
                        onImportJson = { viewModel.importBackupJson(it) },
                        onToggleBiometricLock = onRequestToggleBiometricLock,
                        onExportPdf = {
                            pdfExportLauncher.launch("BuKas_${state.cashflow.year}_${String.format("%02d", state.cashflow.month)}.pdf")
                        },
                        onExportCsv = {
                            csvExportLauncher.launch("BuKas_${state.cashflow.year}_${String.format("%02d", state.cashflow.month)}.csv")
                        },
                        onCheckUpdates = {
                            showUpdateSheet = true
                            viewModel.checkForUpdates(manual = true)
                        },
                        onOpenUpdateSheet = { showUpdateSheet = true },
                        onLoadSampleData = if (BuildConfig.DEBUG) ({ viewModel.loadSampleData() }) else null
                    )
                } else {
                    when (activeTab) {
                        0 -> DashboardScreen(
                            dashboard = state.dashboard,
                            onToggleBlur = { viewModel.togglePrivacyBlur() },
                            onOpenQuickCapture = { text, intent ->
                                quickCaptureInitialText = text
                                quickCaptureInitialIntent = intent
                                quickCaptureInitialAmount = null
                                quickCaptureInitialTitle = ""
                                showQuickCapture = true
                            },
                            onOpenDebtContact = { viewModel.openContactDetail(it) },
                            onPayDebt = { payingDebt = it },
                            onWaDebt = { d ->
                                waTarget = WaTarget(
                                    contactName = d.contactName,
                                    contactPhone = d.contactPhone,
                                    direction = d.direction,
                                    netAmount = d.remainingAmount,
                                    totalOriginal = d.originalAmount,
                                    items = listOf(
                                        WaItemInput(
                                            title = d.title,
                                            remainingAmount = d.remainingAmount,
                                            dueDateLabel = d.dueDateEpochDay?.let { Formatters.dueLabel(it, today) }
                                        )
                                    )
                                )
                            },
                            onOpenNetting = {
                                debtInitialSubTab = 2
                                activeTab = 3
                            },
                            onOpenCashflow = { activeTab = 1 },
                            onOpenInstallments = { activeTab = 2 },
                            activeInstallments = state.installments.activePlans,
                            onOpenInstallmentDetail = { viewModel.openInstallmentDetail(it) },
                            onPayInstallment = { plan ->
                                val next = plan.terms.firstOrNull { it.status == InstallmentTermStatus.UNPAID }
                                if (next != null) payInstallmentTarget = PayInstallmentTarget(plan, next)
                            },
                            recurringBills = state.recurringBills.bills,
                            onPayRecurring = { payingRecurring = it },
                            onOpenAffordabilityCheck = { showAffordabilitySheet = true },
                            hasQuickCaptureDraft = state.quickCaptureDraft?.hasContent() == true,
                            availableUpdate = (state.updateState as? AppUpdateState.Available)
                                ?.release
                                ?.takeIf { it.tagName != state.dismissedUpdateTag },
                            onOpenUpdate = { showUpdateSheet = true },
                            onDismissUpdate = {
                                (state.updateState as? AppUpdateState.Available)?.release?.tagName?.let { tag ->
                                    viewModel.dismissUpdateBanner(tag)
                                }
                            },
                            onLoadSampleData = if (BuildConfig.DEBUG) ({ viewModel.loadSampleData() }) else null
                        )

                        1 -> CashflowScreen(
                            cashflow = state.cashflow,
                            blurred = state.dashboard.settings.privacyBlurEnabled,
                            walletFilter = state.cashflowWalletFilter,
                            typeFilter = state.cashflowTypeFilter,
                            onChangeMonth = { viewModel.changeMonth(it) },
                            onSelectWalletFilter = { viewModel.setCashflowWalletFilter(it) },
                            onSelectTypeFilter = { viewModel.setCashflowTypeFilter(it) },
                            onAddWallet = {
                                editingWallet = null
                                showWalletDialog = true
                            },
                            onEditWallet = {
                                editingWallet = it
                                showWalletDialog = true
                            },
                            onTransfer = { showTransferDialog = true },
                            onQuickAdd = { intent ->
                                quickCaptureInitialText = ""
                                quickCaptureInitialIntent = intent
                                quickCaptureInitialAmount = null
                                quickCaptureInitialTitle = ""
                                showQuickCapture = true
                            },
                            onDeleteTransaction = { viewModel.deleteTransaction(it) },
                            onUpdateTransactionDate = { id, epochDay -> viewModel.updateTransactionDate(id, epochDay) },
                            onManageBudgets = { showBudgetDialog = true },
                            onExportPdf = {
                                pdfExportLauncher.launch("BuKas_${state.cashflow.year}_${String.format("%02d", state.cashflow.month)}.pdf")
                            },
                            onExportCsv = {
                                csvExportLauncher.launch("BuKas_${state.cashflow.year}_${String.format("%02d", state.cashflow.month)}.csv")
                            }
                        )

                        2 -> InstallmentsScreen(
                            summary = state.installments,
                            recurring = state.recurringBills,
                            blurred = state.dashboard.settings.privacyBlurEnabled,
                            providerFilter = state.installmentProviderFilter,
                            onSelectProviderFilter = { viewModel.setInstallmentProviderFilter(it) },
                            onAddInstallment = { ongoing ->
                                editingInstallment = null
                                instInitialOngoingMode = ongoing
                                instPrefillTitle = ""
                                instPrefillMonthly = null
                                instPrefillTenor = null
                                showInstallmentSheet = true
                            },
                            onOpenPlan = { viewModel.openInstallmentDetail(it) },
                            onPayNextTerm = { plan ->
                                val next = plan.terms.firstOrNull { it.status == InstallmentTermStatus.UNPAID }
                                if (next != null) payInstallmentTarget = PayInstallmentTarget(plan, next)
                            },
                            onPayScheduleItem = { sched ->
                                val plan = state.installments.activePlans.firstOrNull { it.id == sched.installmentId }
                                val term = plan?.terms?.firstOrNull { it.id == sched.termId }
                                if (plan != null && term != null) {
                                    payInstallmentTarget = PayInstallmentTarget(plan, term)
                                }
                            },
                            onAddRecurring = {
                                editingRecurring = null
                                showRecurringSheet = true
                            },
                            onEditRecurring = {
                                editingRecurring = it
                                showRecurringSheet = true
                            },
                            onPayRecurring = { payingRecurring = it },
                            onUnpayRecurring = { viewModel.unpayRecurringBill(it.id) },
                            onOpenAffordabilityCheck = { showAffordabilitySheet = true }
                        )

                        3 -> DebtHubScreen(
                            dashboard = state.dashboard,
                            mutualOffsets = state.mutualOffsets,
                            groupResult = state.groupResult,
                            initialSubTab = debtInitialSubTab,
                            onOpenContact = { viewModel.openContactDetail(it) },
                            onPayDebt = { payingDebt = it },
                            onWaDebt = { d ->
                                waTarget = WaTarget(
                                    contactName = d.contactName,
                                    contactPhone = d.contactPhone,
                                    direction = d.direction,
                                    netAmount = d.remainingAmount,
                                    totalOriginal = d.originalAmount,
                                    items = listOf(
                                        WaItemInput(
                                            title = d.title,
                                            remainingAmount = d.remainingAmount,
                                            dueDateLabel = d.dueDateEpochDay?.let { Formatters.dueLabel(it, today) }
                                        )
                                    )
                                )
                            },
                            onRequestMutualOffset = { offsetCandidate = it },
                            onSimplifyGroup = { viewModel.simplifyGroup(it) },
                            onAddDebt = { intent ->
                                quickCaptureInitialText = ""
                                quickCaptureInitialIntent = intent
                                quickCaptureInitialAmount = null
                                quickCaptureInitialTitle = ""
                                showQuickCapture = true
                            }
                        )

                        else -> SettingsScreen(
                            settings = state.dashboard.settings,
                            wallets = state.dashboard.wallets,
                            updateState = state.updateState,
                            onOpenSection = { selectedSettingsSectionName = it.name }
                        )
                    }
                }
            }
        }

        if (showQuickCapture) {
            QuickCaptureSheet(
                initialText = quickCaptureInitialText,
                initialIntent = quickCaptureInitialIntent,
                initialAmount = quickCaptureInitialAmount,
                initialTitle = quickCaptureInitialTitle,
                wallets = state.dashboard.wallets,
                contacts = state.dashboard.contacts,
                paydayOfMonth = state.dashboard.settings.paydayOfMonth,
                draft = state.quickCaptureDraft,
                onDraftChange = { viewModel.updateQuickCaptureDraft(it) },
                onResetDraft = { viewModel.clearQuickCaptureDraft() },
                onParse = { viewModel.parseQuickInput(it) },
                onDismiss = { showQuickCapture = false },
                onSave = { intent, amount, title, category, note, contactName, contactPhone, walletId, toWalletId, dueDay, affectWallet, splitSelf, occurredEpochDay, receiptPath ->
                    viewModel.saveQuickCapture(
                        intent = intent,
                        amount = amount,
                        title = title,
                        category = category,
                        note = note,
                        contactName = contactName,
                        contactPhone = contactPhone,
                        walletId = walletId,
                        toWalletId = toWalletId,
                        dueDateEpochDay = dueDay,
                        affectWallet = affectWallet,
                        splitSelfAmount = splitSelf,
                        occurredEpochDay = occurredEpochDay,
                        receiptPath = receiptPath,
                        onDone = { showQuickCapture = false }
                    )
                }
            )
        }

        waTarget?.let { target ->
            AntiSungkanSheet(
                contactName = target.contactName,
                contactPhone = target.contactPhone,
                direction = target.direction,
                netAmount = target.netAmount,
                totalOriginal = target.totalOriginal,
                items = target.items,
                paymentAccounts = state.dashboard.settings.paymentAccounts,
                qrisImagePath = state.dashboard.settings.qrisImagePath,
                onGenerateMessage = { tone, variation, incItems, incAcc ->
                    viewModel.generateWaMessage(
                        contactName = target.contactName,
                        contactPhone = target.contactPhone,
                        tone = tone,
                        variationIndex = variation,
                        netAmount = target.netAmount,
                        direction = target.direction,
                        includeItems = incItems,
                        includeAccounts = incAcc,
                        items = target.items
                    )
                },
                onDismiss = { waTarget = null }
            )
        }

        payingDebt?.let { debt ->
            PartialPaymentDialog(
                debt = debt,
                wallets = state.dashboard.wallets,
                draft = state.paymentDraft,
                onDraftChange = { viewModel.updatePaymentDraft(it) },
                onResetDraft = { viewModel.clearPaymentDraft() },
                onDismiss = { payingDebt = null },
                onConfirm = { amt, paidEpochDay, note, affect, walletId, receiptPath ->
                    viewModel.recordPayment(
                        debtId = debt.id,
                        amount = amt,
                        paidEpochDay = paidEpochDay,
                        note = note,
                        affectWallet = affect,
                        walletId = walletId,
                        receiptPath = receiptPath,
                        onDone = { payingDebt = null }
                    )
                }
            )
        }

        offsetCandidate?.let { cand ->
            MutualOffsetConfirmDialog(
                candidate = cand,
                onDismiss = { offsetCandidate = null },
                onConfirm = {
                    viewModel.executeMutualOffset(cand.contactId) {
                        offsetCandidate = null
                    }
                }
            )
        }

        if (showWalletDialog) {
            AddEditWalletDialog(
                existing = editingWallet,
                onDismiss = { showWalletDialog = false },
                onSave = { name, type, color, initBal, isDef ->
                    viewModel.saveWallet(editingWallet?.id, name, type, color, initBal, isDef)
                    showWalletDialog = false
                }
            )
        }

        if (showTransferDialog) {
            TransferDialog(
                wallets = state.dashboard.wallets,
                draft = state.transferDraft,
                onDraftChange = { viewModel.updateTransferDraft(it) },
                onResetDraft = { viewModel.clearTransferDraft() },
                onDismiss = { showTransferDialog = false },
                onConfirm = { from, to, amt, occurredEpochDay, note ->
                    viewModel.createTransfer(from, to, amt, occurredEpochDay, note) {
                        showTransferDialog = false
                    }
                }
            )
        }

        if (showAddAccountDialog) {
            AddPaymentAccountDialog(
                onDismiss = { showAddAccountDialog = false },
                onAdd = { acc ->
                    viewModel.updateSettings { it.copy(paymentAccounts = it.paymentAccounts + acc) }
                    showAddAccountDialog = false
                }
            )
        }

        if (showInstallmentSheet) {
            AddEditInstallmentSheet(
                existing = editingInstallment,
                initialOngoingMode = instInitialOngoingMode,
                initialTitle = instPrefillTitle,
                initialMonthlyAmount = instPrefillMonthly,
                initialTenorMonths = instPrefillTenor,
                monthlyIncome = state.dashboard.monthlyIncome,
                existingMonthlyCommit = state.dashboard.dueBeforePaydayInstallments + state.dashboard.totalMonthlyRecurring,
                draft = state.installmentDraft,
                onDraftChange = { viewModel.updateInstallmentDraft(it) },
                onResetDraft = { viewModel.clearInstallmentDraft() },
                onDismiss = { showInstallmentSheet = false },
                onCreate = { pid, pname, title, total, monthly, tenor, dueDay, firstY, firstM, paidCnt, note ->
                    viewModel.createInstallment(
                        providerId = pid,
                        providerName = pname,
                        title = title,
                        totalAmount = total,
                        monthlyAmount = monthly,
                        tenorMonths = tenor,
                        dueDayOfMonth = dueDay,
                        firstUnpaidYear = firstY,
                        firstUnpaidMonth = firstM,
                        alreadyPaidCount = paidCnt,
                        note = note,
                        onDone = { showInstallmentSheet = false }
                    )
                },
                onUpdate = { id, pid, pname, title, dueDay, note ->
                    viewModel.updateInstallment(
                        id = id,
                        providerId = pid,
                        providerName = pname,
                        title = title,
                        dueDayOfMonth = dueDay,
                        note = note,
                        onDone = { showInstallmentSheet = false }
                    )
                }
            )
        }

        payInstallmentTarget?.let { target ->
            PayInstallmentDialog(
                plan = target.plan,
                term = target.term,
                wallets = state.dashboard.wallets,
                draft = state.paymentDraft,
                onDraftChange = { viewModel.updatePaymentDraft(it) },
                onResetDraft = { viewModel.clearPaymentDraft() },
                onDismiss = { payInstallmentTarget = null },
                onConfirmSingle = { termId, amt, paidEpochDay, affect, walletId, note, receipt ->
                    viewModel.payInstallmentTerm(
                        termId = termId,
                        paidAmount = amt,
                        paidEpochDay = paidEpochDay,
                        affectWallet = affect,
                        walletId = walletId,
                        note = note,
                        receiptPath = receipt,
                        onDone = { payInstallmentTarget = null }
                    )
                },
                onConfirmAll = { instId, paidEpochDay, affect, walletId, note, receipt ->
                    viewModel.payAllInstallmentTerms(
                        installmentId = instId,
                        paidEpochDay = paidEpochDay,
                        affectWallet = affect,
                        walletId = walletId,
                        note = note,
                        receiptPath = receipt,
                        onDone = { payInstallmentTarget = null }
                    )
                }
            )
        }

        if (showRecurringSheet) {
            AddEditRecurringBillSheet(
                existing = editingRecurring,
                wallets = state.dashboard.wallets,
                draft = state.recurringBillDraft,
                onDraftChange = { viewModel.updateRecurringBillDraft(it) },
                onResetDraft = { viewModel.clearRecurringBillDraft() },
                onDismiss = { showRecurringSheet = false },
                onSave = { id, sid, title, cat, amt, dueDay, walletId, note ->
                    viewModel.saveRecurringBill(id, sid, title, cat, amt, dueDay, walletId, note) {
                        showRecurringSheet = false
                    }
                },
                onDelete = { id ->
                    viewModel.deleteRecurringBill(id) {
                        showRecurringSheet = false
                    }
                }
            )
        }

        payingRecurring?.let { bill ->
            PayRecurringBillDialog(
                bill = bill,
                wallets = state.dashboard.wallets,
                draft = state.paymentDraft,
                onDraftChange = { viewModel.updatePaymentDraft(it) },
                onResetDraft = { viewModel.clearPaymentDraft() },
                onDismiss = { payingRecurring = null },
                onConfirm = { amt, paidEpochDay, affect, walletId, note ->
                    viewModel.payRecurringBill(bill.id, amt, paidEpochDay, affect, walletId, note) {
                        payingRecurring = null
                    }
                }
            )
        }

        if (showAffordabilitySheet) {
            AffordabilityCheckSheet(
                dashboard = state.dashboard,
                onDismiss = { showAffordabilitySheet = false },
                onProceedCashExpense = { title, amt ->
                    showAffordabilitySheet = false
                    quickCaptureInitialText = ""
                    quickCaptureInitialIntent = QuickIntent.EXPENSE
                    quickCaptureInitialAmount = amt
                    quickCaptureInitialTitle = title
                    showQuickCapture = true
                },
                onProceedInstallment = { title, monthlyAmt, tenor ->
                    showAffordabilitySheet = false
                    editingInstallment = null
                    instInitialOngoingMode = false
                    instPrefillTitle = title
                    instPrefillMonthly = monthlyAmt
                    instPrefillTenor = tenor
                    showInstallmentSheet = true
                }
            )
        }

        if (showBudgetDialog) {
            ManageBudgetsDialog(
                budgets = state.cashflow.budgets,
                onDismiss = { showBudgetDialog = false },
                onSaveBudget = { cat, limit -> viewModel.setCategoryBudget(cat, limit) },
                onDeleteBudget = { cat -> viewModel.deleteCategoryBudget(cat) }
            )
        }

        if (showUpdateSheet) {
            AppUpdateSheet(
                state = state.updateState,
                onDismiss = { showUpdateSheet = false },
                onCheckAgain = { viewModel.checkForUpdates(manual = true) },
                onDownload = { release -> viewModel.downloadUpdate(release) },
                onInstallNow = { viewModel.installReadyUpdate() },
                onOpenInstallPermission = {
                    runCatching {
                        installPermissionLauncher.launch(AppUpdateManager.createInstallPermissionIntent(context))
                    }.onFailure {
                        Toast.makeText(context, "Tidak dapat membuka pengaturan izin", Toast.LENGTH_SHORT).show()
                    }
                },
                onLater = { tag ->
                    viewModel.dismissUpdateBanner(tag)
                    showUpdateSheet = false
                }
            )
        }
    }
}
