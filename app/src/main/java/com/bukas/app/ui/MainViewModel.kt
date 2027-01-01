package com.bukas.app.ui

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bukas.app.BuildConfig
import com.bukas.app.core.*
import com.bukas.app.reminder.NotificationHelper
import com.bukas.app.reminder.ReminderScheduler
import com.bukas.app.security.BiometricLockHelper
import com.bukas.app.update.AppReleaseInfo
import com.bukas.app.update.AppUpdateManager
import com.bukas.app.update.AppUpdateState
import com.bukas.app.widget.BukasWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

data class BukasUiState(
    val loading: Boolean = true,
    val dashboard: DashboardSummaryDto = DashboardSummaryDto(),
    val cashflow: CashflowSummaryDto = CashflowSummaryDto(),
    val installments: InstallmentsSummaryDto = InstallmentsSummaryDto(),
    val recurringBills: RecurringBillsSummaryDto = RecurringBillsSummaryDto(),
    val installmentProviderFilter: String? = null,
    val mutualOffsets: List<MutualOffsetCandidateDto> = emptyList(),
    val selectedMonth: Int = LocalDate.now().monthValue,
    val selectedYear: Int = LocalDate.now().year,
    val cashflowWalletFilter: String? = null,
    val cashflowTypeFilter: String = "ALL",
    val selectedContactDetail: ContactDetailDto? = null,
    val selectedInstallmentDetail: InstallmentPlanDto? = null,
    val groupResult: GroupSimplifyResultDto? = null,
    val updateState: AppUpdateState = AppUpdateState.Idle,
    val dismissedUpdateTag: String? = null,
    val snackbarMessage: String? = null,
    val quickCaptureDraft: QuickCaptureDraft? = null,
    val installmentDraft: InstallmentDraft? = null,
    val recurringBillDraft: RecurringBillDraft? = null,
    val transferDraft: TransferDraft? = null,
    val paymentDraft: PaymentDraft? = null
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = BukasRepository.getInstance(app)

    private val _state = MutableStateFlow(BukasUiState())
    val state: StateFlow<BukasUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.revision.collect {
                refreshAll()
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            AppUpdateManager.cleanupOldApks(app)
        }
        _state.update { it.copy(dismissedUpdateTag = AppUpdateManager.getDismissedTag(app)) }
        if (AppUpdateManager.shouldAutoCheck(app)) {
            checkForUpdates(manual = false)
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            try {
                val cur = _state.value
                val dash = repo.getDashboard()
                val cf = repo.getCashflow(
                    year = cur.selectedYear,
                    month = cur.selectedMonth,
                    walletFilter = cur.cashflowWalletFilter,
                    typeFilter = cur.cashflowTypeFilter
                )
                val offsets = repo.listMutualOffsets()
                val instSummary = repo.getInstallmentsSummary(
                    providerFilter = cur.installmentProviderFilter
                )
                val recurringSummary = repo.getRecurringBills()
                val refreshedDetail = cur.selectedContactDetail?.let { prev ->
                    runCatching { repo.getContactDetail(prev.summary.id) }.getOrNull()
                }
                val refreshedInstDetail = cur.selectedInstallmentDetail?.let { prev ->
                    runCatching { repo.getInstallmentDetail(prev.id) }.getOrNull()
                }
                _state.update {
                    it.copy(
                        loading = false,
                        dashboard = dash,
                        cashflow = cf,
                        installments = instSummary,
                        recurringBills = recurringSummary,
                        mutualOffsets = offsets,
                        selectedContactDetail = refreshedDetail,
                        selectedInstallmentDetail = refreshedInstDetail
                    )
                }
                BiometricLockHelper.setLockEnabledCached(getApplication(), dash.settings.biometricLockEnabled)
                BukasWidgetProvider.requestUpdate(getApplication())
                ReminderScheduler.scheduleDaily(
                    getApplication(),
                    dash.settings.reminderEnabled,
                    dash.settings.reminderHour,
                    dash.settings.reminderMinute
                )
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, snackbarMessage = e.message ?: "Gagal memuat data") }
            }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _state.update { it.copy(snackbarMessage = msg) }
    }

    fun updateQuickCaptureDraft(draft: QuickCaptureDraft?) {
        _state.update { it.copy(quickCaptureDraft = draft?.takeIf { d -> d.hasContent() }) }
    }

    fun clearQuickCaptureDraft() {
        _state.update { it.copy(quickCaptureDraft = null) }
    }

    fun updateInstallmentDraft(draft: InstallmentDraft?) {
        _state.update { it.copy(installmentDraft = draft?.takeIf { d -> d.hasContent() }) }
    }

    fun clearInstallmentDraft() {
        _state.update { it.copy(installmentDraft = null) }
    }

    fun updateRecurringBillDraft(draft: RecurringBillDraft?) {
        _state.update { it.copy(recurringBillDraft = draft?.takeIf { d -> d.hasContent() }) }
    }

    fun clearRecurringBillDraft() {
        _state.update { it.copy(recurringBillDraft = null) }
    }

    fun updateTransferDraft(draft: TransferDraft?) {
        _state.update { it.copy(transferDraft = draft?.takeIf { d -> d.hasContent() }) }
    }

    fun clearTransferDraft() {
        _state.update { it.copy(transferDraft = null) }
    }

    fun updatePaymentDraft(draft: PaymentDraft?) {
        _state.update { it.copy(paymentDraft = draft) }
    }

    fun clearPaymentDraft() {
        _state.update { it.copy(paymentDraft = null) }
    }

    fun changeMonth(delta: Int) {
        val cur = _state.value
        val next = LocalDate.of(cur.selectedYear, cur.selectedMonth, 1).plusMonths(delta.toLong())
        _state.update { it.copy(selectedYear = next.year, selectedMonth = next.monthValue) }
        refreshAll()
    }

    fun setCashflowWalletFilter(walletId: String?) {
        _state.update { it.copy(cashflowWalletFilter = walletId) }
        refreshAll()
    }

    fun setCashflowTypeFilter(typeFilter: String) {
        _state.update { it.copy(cashflowTypeFilter = typeFilter) }
        refreshAll()
    }

    fun togglePrivacyBlur() {
        viewModelScope.launch {
            runCatching {
                val next = !_state.value.dashboard.settings.privacyBlurEnabled
                repo.setPrivacyBlur(next)
            }.onFailure { showMessage(it.message ?: "Gagal ubah privasi") }
        }
    }

    suspend fun parseQuickInput(raw: String): ParsedQuickInputDto? {
        return runCatching { repo.parseQuickInput(raw) }.getOrNull()
    }

    fun saveQuickCapture(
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
        occurredEpochDay: Long = LocalDate.now().toEpochDay(),
        receiptPath: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                when (intent) {
                    QuickIntent.EXPENSE -> repo.createTransaction(
                        txType = TransactionType.EXPENSE,
                        amount = amount,
                        walletId = walletId,
                        toWalletId = null,
                        category = category,
                        title = title,
                        note = note,
                        occurredEpochDay = occurredEpochDay,
                        receiptImagePath = receiptPath
                    )
                    QuickIntent.INCOME -> repo.createTransaction(
                        txType = TransactionType.INCOME,
                        amount = amount,
                        walletId = walletId,
                        toWalletId = null,
                        category = category,
                        title = title,
                        note = note,
                        occurredEpochDay = occurredEpochDay,
                        receiptImagePath = receiptPath
                    )
                    QuickIntent.I_OWE -> repo.createDebt(
                        contactName = contactName,
                        contactPhone = contactPhone,
                        direction = DebtDirection.I_OWE,
                        amount = amount,
                        title = title,
                        category = category,
                        note = note,
                        createdEpochDay = occurredEpochDay,
                        dueDateEpochDay = dueDateEpochDay,
                        receiptImagePath = receiptPath,
                        affectWallet = affectWallet,
                        walletId = walletId
                    )
                    QuickIntent.OWED_TO_ME -> repo.createDebt(
                        contactName = contactName,
                        contactPhone = contactPhone,
                        direction = DebtDirection.OWED_TO_ME,
                        amount = amount,
                        title = title,
                        category = category,
                        note = note,
                        createdEpochDay = occurredEpochDay,
                        dueDateEpochDay = dueDateEpochDay,
                        receiptImagePath = receiptPath,
                        affectWallet = affectWallet,
                        walletId = walletId,
                        splitSelfAmount = splitSelfAmount
                    )
                }
            }.onSuccess {
                _state.update { it.copy(quickCaptureDraft = null) }
                showMessage("Catatan berhasil disimpan!")
                onDone()
            }.onFailure {
                showMessage(it.message ?: "Gagal menyimpan catatan")
            }
        }
    }

    fun createTransfer(
        fromWalletId: String,
        toWalletId: String,
        amount: Long,
        occurredEpochDay: Long = LocalDate.now().toEpochDay(),
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                repo.createTransaction(
                    txType = TransactionType.TRANSFER,
                    amount = amount,
                    walletId = fromWalletId,
                    toWalletId = toWalletId,
                    category = "Transfer",
                    title = "Transfer Antar Dompet",
                    note = note,
                    occurredEpochDay = occurredEpochDay
                )
            }.onSuccess {
                _state.update { it.copy(transferDraft = null) }
                showMessage("Transfer dicatat!")
                onDone()
            }.onFailure {
                showMessage(it.message ?: "Gagal mencatat transfer")
            }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            runCatching { repo.deleteTransaction(id) }
                .onSuccess { showMessage("Transaksi dihapus") }
                .onFailure { showMessage(it.message ?: "Gagal menghapus") }
        }
    }

    fun updateTransactionDate(id: String, occurredEpochDay: Long) {
        viewModelScope.launch {
            runCatching { repo.updateTransactionDate(id, occurredEpochDay) }
                .onSuccess { showMessage("Tanggal transaksi diperbarui") }
                .onFailure { showMessage(it.message ?: "Gagal memperbarui tanggal") }
        }
    }

    fun deleteDebt(id: String) {
        viewModelScope.launch {
            runCatching { repo.deleteDebt(id) }
                .onSuccess { showMessage("Catatan hutang dihapus") }
                .onFailure { showMessage(it.message ?: "Gagal menghapus") }
        }
    }

    fun recordPayment(
        debtId: String,
        amount: Long,
        paidEpochDay: Long = LocalDate.now().toEpochDay(),
        note: String,
        affectWallet: Boolean,
        walletId: String?,
        receiptPath: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                repo.recordPayment(
                    debtId = debtId,
                    amount = amount,
                    paidEpochDay = paidEpochDay,
                    note = note,
                    receiptImagePath = receiptPath,
                    affectWallet = affectWallet,
                    walletId = walletId
                )
            }.onSuccess {
                _state.update { it.copy(paymentDraft = null) }
                showMessage("Pembayaran tercatat!")
                onDone()
            }.onFailure {
                showMessage(it.message ?: "Gagal mencatat pembayaran")
            }
        }
    }

    fun openContactDetail(contactId: String) {
        viewModelScope.launch {
            runCatching { repo.getContactDetail(contactId) }
                .onSuccess { detail -> _state.update { it.copy(selectedContactDetail = detail) } }
                .onFailure { showMessage(it.message ?: "Gagal membuka kontak") }
        }
    }

    fun closeContactDetail() {
        _state.update { it.copy(selectedContactDetail = null) }
    }

    fun setInstallmentProviderFilter(providerId: String?) {
        _state.update { it.copy(installmentProviderFilter = providerId) }
        refreshAll()
    }

    fun openInstallmentDetail(id: String) {
        viewModelScope.launch {
            runCatching { repo.getInstallmentDetail(id) }
                .onSuccess { detail -> _state.update { it.copy(selectedInstallmentDetail = detail) } }
                .onFailure { showMessage(it.message ?: "Gagal membuka cicilan") }
        }
    }

    fun closeInstallmentDetail() {
        _state.update { it.copy(selectedInstallmentDetail = null) }
    }

    fun createInstallment(
        providerId: String,
        providerName: String,
        title: String,
        totalAmount: Long,
        monthlyAmount: Long,
        tenorMonths: Int,
        dueDayOfMonth: Int,
        firstUnpaidYear: Int,
        firstUnpaidMonth: Int,
        alreadyPaidCount: Int,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                repo.createInstallment(
                    providerId = providerId,
                    providerName = providerName,
                    title = title,
                    totalAmount = totalAmount,
                    monthlyAmount = monthlyAmount,
                    tenorMonths = tenorMonths,
                    dueDayOfMonth = dueDayOfMonth,
                    firstUnpaidYear = firstUnpaidYear,
                    firstUnpaidMonth = firstUnpaidMonth,
                    alreadyPaidCount = alreadyPaidCount,
                    note = note
                )
            }.onSuccess {
                _state.update { it.copy(installmentDraft = null) }
                showMessage("Cicilan disimpan")
                onDone()
            }.onFailure {
                showMessage(it.message ?: "Gagal menyimpan cicilan")
            }
        }
    }

    fun updateInstallment(
        id: String,
        providerId: String,
        providerName: String,
        title: String,
        dueDayOfMonth: Int,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                repo.updateInstallment(id, providerId, providerName, title, dueDayOfMonth, note)
            }.onSuccess {
                showMessage("Cicilan diperbarui")
                onDone()
            }.onFailure {
                showMessage(it.message ?: "Gagal memperbarui cicilan")
            }
        }
    }

    fun payInstallmentTerm(
        termId: String,
        paidAmount: Long,
        paidEpochDay: Long = LocalDate.now().toEpochDay(),
        affectWallet: Boolean,
        walletId: String?,
        note: String,
        receiptPath: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                repo.payInstallmentTerm(
                    termId = termId,
                    paidAmount = paidAmount,
                    paidEpochDay = paidEpochDay,
                    affectWallet = affectWallet,
                    walletId = walletId,
                    note = note,
                    receiptImagePath = receiptPath
                )
            }.onSuccess {
                _state.update { it.copy(paymentDraft = null) }
                showMessage("Pembayaran cicilan tercatat")
                onDone()
            }.onFailure {
                showMessage(it.message ?: "Gagal mencatat pembayaran cicilan")
            }
        }
    }

    fun payAllInstallmentTerms(
        installmentId: String,
        paidEpochDay: Long = LocalDate.now().toEpochDay(),
        affectWallet: Boolean,
        walletId: String?,
        note: String,
        receiptPath: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                repo.payAllInstallmentTerms(
                    installmentId = installmentId,
                    paidEpochDay = paidEpochDay,
                    affectWallet = affectWallet,
                    walletId = walletId,
                    note = note,
                    receiptImagePath = receiptPath
                )
            }.onSuccess {
                _state.update { it.copy(paymentDraft = null) }
                showMessage("Semua sisa cicilan dilunasi")
                onDone()
            }.onFailure {
                showMessage(it.message ?: "Gagal melunasi cicilan")
            }
        }
    }

    fun unpayInstallmentTerm(termId: String) {
        viewModelScope.launch {
            runCatching { repo.unpayInstallmentTerm(termId) }
                .onSuccess { showMessage("Pembayaran cicilan dibatalkan") }
                .onFailure { showMessage(it.message ?: "Gagal membatalkan pembayaran") }
        }
    }

    fun deleteInstallment(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repo.deleteInstallment(id) }
                .onSuccess {
                    _state.update { it.copy(selectedInstallmentDetail = null) }
                    showMessage("Cicilan dihapus")
                    onDone()
                }
                .onFailure { showMessage(it.message ?: "Gagal menghapus cicilan") }
        }
    }

    fun saveRecurringBill(
        existingId: String?,
        serviceId: String,
        title: String,
        category: String,
        amount: Long,
        dueDayOfMonth: Int,
        walletId: String?,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                if (existingId == null) {
                    repo.createRecurringBill(serviceId, title, category, amount, dueDayOfMonth, walletId, note)
                } else {
                    repo.updateRecurringBill(existingId, serviceId, title, category, amount, dueDayOfMonth, walletId, note, true)
                }
            }.onSuccess {
                if (existingId == null) {
                    _state.update { it.copy(recurringBillDraft = null) }
                }
                showMessage("Tagihan rutin disimpan")
                onDone()
            }.onFailure {
                showMessage(it.message ?: "Gagal menyimpan tagihan rutin")
            }
        }
    }

    fun payRecurringBill(
        billId: String,
        paidAmount: Long,
        paidEpochDay: Long = LocalDate.now().toEpochDay(),
        affectWallet: Boolean,
        walletId: String?,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                repo.payRecurringBill(
                    billId = billId,
                    paidAmount = paidAmount,
                    paidEpochDay = paidEpochDay,
                    affectWallet = affectWallet,
                    walletId = walletId,
                    note = note
                )
            }.onSuccess {
                _state.update { it.copy(paymentDraft = null) }
                showMessage("Tagihan rutin dibayar")
                onDone()
            }.onFailure {
                showMessage(it.message ?: "Gagal membayar tagihan rutin")
            }
        }
    }

    fun unpayRecurringBill(billId: String) {
        viewModelScope.launch {
            runCatching { repo.unpayRecurringBill(billId) }
                .onSuccess { showMessage("Pembayaran rutin dibatalkan") }
                .onFailure { showMessage(it.message ?: "Gagal membatalkan pembayaran") }
        }
    }

    fun deleteRecurringBill(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repo.deleteRecurringBill(id) }
                .onSuccess {
                    showMessage("Tagihan rutin dihapus")
                    onDone()
                }
                .onFailure { showMessage(it.message ?: "Gagal menghapus tagihan rutin") }
        }
    }

    fun setCategoryBudget(category: String, monthlyLimit: Long) {
        viewModelScope.launch {
            runCatching { repo.setCategoryBudget(category, monthlyLimit) }
                .onSuccess { showMessage("Anggaran disimpan") }
                .onFailure { showMessage(it.message ?: "Gagal menyimpan anggaran") }
        }
    }

    fun deleteCategoryBudget(category: String) {
        viewModelScope.launch {
            runCatching { repo.deleteCategoryBudget(category) }
                .onSuccess { showMessage("Anggaran dihapus") }
                .onFailure { showMessage(it.message ?: "Gagal menghapus anggaran") }
        }
    }

    fun updateContact(id: String, name: String, phone: String, note: String) {
        viewModelScope.launch {
            runCatching { repo.updateContact(id, name, phone, note) }
                .onSuccess { showMessage("Kontak diperbarui") }
                .onFailure { showMessage(it.message ?: "Gagal update kontak") }
        }
    }

    fun executeMutualOffset(contactId: String, onDone: (MutualOffsetResultDto) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repo.executeMutualOffset(contactId) }
                .onSuccess { res ->
                    showMessage("Saling potong ${Formatters.rupiah(res.offsetAmount)} berhasil!")
                    onDone(res)
                }
                .onFailure { showMessage(it.message ?: "Gagal saling potong") }
        }
    }

    fun simplifyGroup(entries: List<GroupDebtInput>) {
        viewModelScope.launch {
            runCatching { repo.simplifyGroup(entries) }
                .onSuccess { res -> _state.update { it.copy(groupResult = res) } }
                .onFailure { showMessage(it.message ?: "Gagal menyederhanakan grup") }
        }
    }

    suspend fun generateWaMessage(
        contactName: String,
        contactPhone: String,
        tone: WaTone,
        variationIndex: Int,
        netAmount: Long,
        direction: DebtDirection,
        includeItems: Boolean,
        includeAccounts: Boolean,
        items: List<WaItemInput>
    ): WaMessageResponse? {
        return runCatching {
            repo.generateWaMessage(
                contactName = contactName,
                contactPhone = contactPhone,
                tone = tone,
                variationIndex = variationIndex,
                netAmount = netAmount,
                direction = direction,
                includeItems = includeItems,
                includeAccounts = includeAccounts,
                items = items,
                paymentAccounts = _state.value.dashboard.settings.paymentAccounts
            )
        }.getOrNull()
    }

    fun saveWallet(
        existingId: String?,
        name: String,
        type: WalletType,
        colorHex: String,
        initialBalance: Long,
        isDefault: Boolean
    ) {
        viewModelScope.launch {
            runCatching {
                if (existingId == null) {
                    repo.createWallet(name, type, colorHex, initialBalance, isDefault)
                } else {
                    repo.updateWallet(existingId, name, type, colorHex, initialBalance, isDefault)
                }
            }.onSuccess { showMessage("Dompet disimpan") }
                .onFailure { showMessage(it.message ?: "Gagal simpan dompet") }
        }
    }

    fun deleteWallet(id: String) {
        viewModelScope.launch {
            runCatching { repo.deleteWallet(id) }
                .onSuccess { showMessage("Dompet dihapus") }
                .onFailure { showMessage(it.message ?: "Gagal hapus dompet") }
        }
    }

    fun updateSettings(transform: (AppSettingsDto) -> AppSettingsDto) {
        viewModelScope.launch {
            val next = transform(_state.value.dashboard.settings)
            runCatching { repo.updateSettings(next) }
                .onSuccess { showMessage("Pengaturan disimpan") }
                .onFailure { showMessage(it.message ?: "Gagal simpan pengaturan") }
        }
    }

    fun testNotification() {
        viewModelScope.launch {
            val snap = runCatching { repo.getReminderSnapshot() }.getOrNull()
            if (snap != null) {
                NotificationHelper.showReminder(
                    context = getApplication(),
                    title = snap.summaryTitle,
                    body = snap.summaryBody,
                    notificationId = 1099
                )
                Toast.makeText(getApplication(), "Notifikasi uji dikirim!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    suspend fun exportBackupJson(): String = repo.exportBackupJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            runCatching { repo.importBackupJson(json) }
                .onSuccess { counts ->
                    val instCount = counts["installments"] ?: 0
                    val extra = if (instCount > 0) ", $instCount cicilan" else ""
                    showMessage("Restore sukses: ${counts["debts"] ?: 0} hutang, ${counts["transactions"] ?: 0} transaksi$extra")
                }
                .onFailure { showMessage(it.message ?: "File backup tidak valid") }
        }
    }

    fun loadSampleData() {
        if (!BuildConfig.DEBUG) return
        viewModelScope.launch {
            runCatching { repo.loadSampleData() }
                .onSuccess { showMessage("Data contoh BuKas berhasil dimuat!") }
                .onFailure { showMessage(it.message ?: "Gagal memuat data contoh") }
        }
    }

    // ---- In-App GitHub Updater ----

    fun checkForUpdates(manual: Boolean) {
        val current = _state.value.updateState
        if (current is AppUpdateState.Checking || current is AppUpdateState.Downloading || current is AppUpdateState.Verifying) {
            return
        }
        viewModelScope.launch {
            if (manual) {
                _state.update { it.copy(updateState = AppUpdateState.Checking) }
            }
            val result = AppUpdateManager.checkLatestRelease(BuildConfig.VERSION_NAME)
            val app = getApplication<Application>()
            when (result) {
                is AppUpdateManager.CheckResult.UpdateAvailable -> {
                    AppUpdateManager.markCheckedNow(app)
                    _state.update { it.copy(updateState = AppUpdateState.Available(result.release)) }
                }
                is AppUpdateManager.CheckResult.UpToDate -> {
                    AppUpdateManager.markCheckedNow(app)
                    _state.update { it.copy(updateState = AppUpdateState.UpToDate(System.currentTimeMillis())) }
                    if (manual) showMessage("BuKas sudah versi terbaru")
                }
                is AppUpdateManager.CheckResult.Failure -> {
                    if (manual) {
                        _state.update { it.copy(updateState = AppUpdateState.Error(result.message)) }
                    }
                }
            }
        }
    }

    fun downloadUpdate(release: AppReleaseInfo) {
        val current = _state.value.updateState
        if (current is AppUpdateState.Downloading || current is AppUpdateState.Verifying) return
        viewModelScope.launch {
            _state.update { it.copy(updateState = AppUpdateState.Downloading(release, 0L, release.apkSizeBytes)) }
            runCatching {
                AppUpdateManager.downloadAndVerifyApk(getApplication(), release) { done, total ->
                    _state.update {
                        if (it.updateState is AppUpdateState.Downloading) {
                            it.copy(updateState = AppUpdateState.Downloading(release, done, total))
                        } else it
                    }
                }
            }.onSuccess { verified ->
                val app = getApplication<Application>()
                if (AppUpdateManager.canInstallPackages(app)) {
                    _state.update {
                        it.copy(
                            updateState = AppUpdateState.ReadyToInstall(
                                release = release,
                                apkPath = verified.apkFile.absolutePath,
                                sha256Verified = verified.sha256Verified
                            )
                        )
                    }
                    runCatching { AppUpdateManager.launchInstaller(app, verified.apkFile) }
                        .onFailure { showMessage(it.message ?: "Gagal membuka pemasang APK") }
                } else {
                    _state.update {
                        it.copy(
                            updateState = AppUpdateState.NeedsInstallPermission(
                                release = release,
                                apkPath = verified.apkFile.absolutePath,
                                sha256Verified = verified.sha256Verified
                            )
                        )
                    }
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        updateState = AppUpdateState.Error(
                            message = err.message ?: "Gagal mengunduh pembaruan.",
                            release = release
                        )
                    )
                }
            }
        }
    }

    fun installReadyUpdate() {
        val app = getApplication<Application>()
        val (release, apkPath, shaVerified) = when (val s = _state.value.updateState) {
            is AppUpdateState.ReadyToInstall -> Triple(s.release, s.apkPath, s.sha256Verified)
            is AppUpdateState.NeedsInstallPermission -> Triple(s.release, s.apkPath, s.sha256Verified)
            else -> return
        }
        val file = File(apkPath)
        if (!file.isFile) {
            _state.update { it.copy(updateState = AppUpdateState.Available(release)) }
            showMessage("File APK tidak ditemukan, silakan unduh ulang")
            return
        }
        if (!AppUpdateManager.canInstallPackages(app)) {
            _state.update {
                it.copy(updateState = AppUpdateState.NeedsInstallPermission(release, apkPath, shaVerified))
            }
            return
        }
        runCatching { AppUpdateManager.launchInstaller(app, file) }
            .onFailure { showMessage(it.message ?: "Gagal membuka pemasang APK") }
    }

    fun recheckInstallPermissionAndInstall() {
        val app = getApplication<Application>()
        val s = _state.value.updateState
        if (s is AppUpdateState.NeedsInstallPermission && AppUpdateManager.canInstallPackages(app)) {
            _state.update {
                it.copy(updateState = AppUpdateState.ReadyToInstall(s.release, s.apkPath, s.sha256Verified))
            }
            installReadyUpdate()
        }
    }

    fun dismissUpdateBanner(tag: String) {
        AppUpdateManager.setDismissedTag(getApplication(), tag)
        _state.update { it.copy(dismissedUpdateTag = tag) }
    }
}
