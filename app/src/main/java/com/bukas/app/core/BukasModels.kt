package com.bukas.app.core

enum class WalletType(val raw: String, val label: String) {
    CASH("CASH", "Tunai"),
    BANK("BANK", "Bank"),
    EWALLET("EWALLET", "E-Wallet");

    companion object {
        fun from(raw: String): WalletType = entries.find { it.raw.equals(raw, ignoreCase = true) } ?: CASH
    }
}

enum class TransactionType(val raw: String, val label: String) {
    INCOME("INCOME", "Pemasukan"),
    EXPENSE("EXPENSE", "Pengeluaran"),
    TRANSFER("TRANSFER", "Transfer");

    companion object {
        fun from(raw: String): TransactionType = entries.find { it.raw.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

enum class DebtDirection(val raw: String, val label: String) {
    I_OWE("I_OWE", "Hutangku"),
    OWED_TO_ME("OWED_TO_ME", "Piutang");

    companion object {
        fun from(raw: String): DebtDirection = entries.find { it.raw.equals(raw, ignoreCase = true) } ?: I_OWE
    }
}

enum class DebtStatus(val raw: String) {
    ACTIVE("ACTIVE"),
    SETTLED("SETTLED");

    companion object {
        fun from(raw: String): DebtStatus = entries.find { it.raw.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class PaymentMethod(val raw: String, val label: String) {
    MANUAL("MANUAL", "Manual"),
    MUTUAL_OFFSET("MUTUAL_OFFSET", "Saling Potong");

    companion object {
        fun from(raw: String): PaymentMethod = entries.find { it.raw.equals(raw, ignoreCase = true) } ?: MANUAL
    }
}

enum class InstallmentStatus(val raw: String) {
    ACTIVE("ACTIVE"),
    COMPLETED("COMPLETED");

    companion object {
        fun from(raw: String): InstallmentStatus = entries.find { it.raw.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class InstallmentTermStatus(val raw: String) {
    UNPAID("UNPAID"),
    PAID("PAID");

    companion object {
        fun from(raw: String): InstallmentTermStatus = entries.find { it.raw.equals(raw, ignoreCase = true) } ?: UNPAID
    }
}

enum class QuickIntent(val raw: String, val label: String) {
    EXPENSE("EXPENSE", "Pengeluaran"),
    INCOME("INCOME", "Pemasukan"),
    I_OWE("I_OWE", "Hutangku"),
    OWED_TO_ME("OWED_TO_ME", "Piutang");

    companion object {
        fun from(raw: String): QuickIntent = entries.find { it.raw.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

enum class WaTone(val raw: String, val label: String, val shortHint: String) {
    SANTAI("SANTAI", "Santai", "Akrab & ringan"),
    HALUS("HALUS", "Halus", "Sopan & lembut"),
    BERCANDA("BERCANDA", "Bercanda", "Lucu anti-kaku"),
    TO_THE_POINT("TO_THE_POINT", "Singkat", "Jelas & ringkas"),
    KONFIRMASI_BAYAR("KONFIRMASI_BAYAR", "Mau Bayar", "Minta no. rek")
}

data class WalletDto(
    val id: String,
    val name: String,
    val walletType: WalletType,
    val colorHex: String,
    val initialBalance: Long,
    val currentBalance: Long,
    val isDefault: Boolean,
    val createdAt: Long
)

data class TransactionDto(
    val id: String,
    val txType: TransactionType,
    val amount: Long,
    val walletId: String,
    val walletName: String,
    val toWalletId: String?,
    val toWalletName: String?,
    val category: String,
    val title: String,
    val note: String,
    val occurredAt: Long,
    val occurredEpochDay: Long,
    val isDebtRelated: Boolean,
    val linkedDebtId: String?,
    val linkedPaymentId: String?,
    val receiptImagePath: String?
)

data class DebtDto(
    val id: String,
    val contactId: String,
    val contactName: String,
    val contactPhone: String,
    val avatarColorHex: String,
    val direction: DebtDirection,
    val originalAmount: Long,
    val remainingAmount: Long,
    val title: String,
    val category: String,
    val note: String,
    val createdAt: Long,
    val createdEpochDay: Long,
    val dueDateEpochDay: Long?,
    val status: DebtStatus,
    val receiptImagePath: String?,
    val settledAt: Long?,
    val settledEpochDay: Long?
)

data class PaymentRecordDto(
    val id: String,
    val debtId: String,
    val debtTitle: String,
    val amount: Long,
    val paidAt: Long,
    val paidEpochDay: Long,
    val method: PaymentMethod,
    val note: String,
    val receiptImagePath: String?,
    val offsetGroupId: String?,
    val walletId: String?,
    val walletName: String?
)

data class ContactSummaryDto(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val avatarColorHex: String,
    val note: String,
    val totalIOwe: Long,
    val totalOwedToMe: Long,
    val netBalance: Long,
    val mutualOffsetAmount: Long,
    val activeDebtCount: Long,
    val settledDebtCount: Long,
    val nearestDueEpochDay: Long?
)

data class TrustInsightDto(
    val settledCount: Long,
    val onTimeCount: Long,
    val onTimeRatePercent: Long,
    val avgDaysToSettle: Double,
    val label: String
)

data class ContactDetailDto(
    val summary: ContactSummaryDto,
    val trustInsight: TrustInsightDto,
    val activeDebts: List<DebtDto>,
    val settledDebts: List<DebtDto>,
    val payments: List<PaymentRecordDto>
)

data class PaymentAccountDto(
    val id: String,
    val bankName: String,
    val accountNumber: String,
    val accountHolder: String
)

data class AppSettingsDto(
    val paydayOfMonth: Int = 25,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val microDebtThreshold: Long = 100_000L,
    val privacyBlurEnabled: Boolean = false,
    val themeMode: String = "SYSTEM",
    val paymentAccounts: List<PaymentAccountDto> = emptyList(),
    val qrisImagePath: String? = null,
    val onTimeStreak: Int = 0,
    val biometricLockEnabled: Boolean = false
)

data class SmartNudgeDto(
    val kind: String,
    val title: String,
    val subtitle: String,
    val contactId: String?,
    val amount: Long
)

data class DashboardSummaryDto(
    val totalLiquidCash: Long = 0L,
    val totalActiveIOwe: Long = 0L,
    val totalActiveOwedToMe: Long = 0L,
    val safeToSpend: Long = 0L,
    val dueBeforePaydayIOwe: Long = 0L,
    val nextPaydayEpochDay: Long = 0L,
    val monthlyIncome: Long = 0L,
    val monthlyExpense: Long = 0L,
    val overdueDebts: List<DebtDto> = emptyList(),
    val dueSoonDebts: List<DebtDto> = emptyList(),
    val activeDebts: List<DebtDto> = emptyList(),
    val recentSettledDebts: List<DebtDto> = emptyList(),
    val recentTransactions: List<TransactionDto> = emptyList(),
    val mutualOffsetCount: Long = 0L,
    val activeInstallmentCount: Long = 0L,
    val urgentInstallmentCount: Long = 0L,
    val monthlyInstallmentDue: Long = 0L,
    val dueBeforePaydayInstallments: Long = 0L,
    val totalRemainingInstallments: Long = 0L,
    val totalOriginalInstallments: Long = 0L,
    val nextInstallmentDueEpochDay: Long? = null,
    val activeRecurringCount: Long = 0L,
    val urgentRecurringCount: Long = 0L,
    val monthlyRecurringDue: Long = 0L,
    val dueBeforePaydayRecurring: Long = 0L,
    val totalMonthlyRecurring: Long = 0L,
    val nudges: List<SmartNudgeDto> = emptyList(),
    val settings: AppSettingsDto = AppSettingsDto(),
    val wallets: List<WalletDto> = emptyList(),
    val contacts: List<ContactSummaryDto> = emptyList()
)

data class InstallmentTermDto(
    val id: String,
    val installmentId: String,
    val termNumber: Int,
    val dueEpochDay: Long,
    val amount: Long,
    val status: InstallmentTermStatus,
    val paidAt: Long?,
    val paidEpochDay: Long?,
    val paidAmount: Long?,
    val walletId: String?,
    val walletName: String?,
    val linkedTransactionId: String?,
    val note: String,
    val receiptImagePath: String?
)

data class InstallmentPlanDto(
    val id: String,
    val providerId: String,
    val providerName: String,
    val title: String,
    val totalAmount: Long,
    val monthlyAmount: Long,
    val tenorMonths: Int,
    val dueDayOfMonth: Int,
    val startYear: Int,
    val startMonth: Int,
    val note: String,
    val status: InstallmentStatus,
    val createdAt: Long,
    val completedAt: Long?,
    val paidCount: Int,
    val remainingCount: Int,
    val paidAmount: Long,
    val remainingAmount: Long,
    val nextUnpaidTermId: String?,
    val nextUnpaidTermNumber: Int?,
    val nextDueEpochDay: Long?,
    val nextDueAmount: Long?,
    val overdueCount: Int,
    val terms: List<InstallmentTermDto>
)

data class InstallmentProviderSummaryDto(
    val providerId: String,
    val providerName: String,
    val activeCount: Long,
    val dueThisMonthAmount: Long,
    val remainingAmount: Long,
    val nextDueEpochDay: Long?
)

data class InstallmentScheduleItemDto(
    val termId: String,
    val installmentId: String,
    val providerId: String,
    val providerName: String,
    val title: String,
    val termNumber: Int,
    val tenorMonths: Int,
    val dueEpochDay: Long,
    val amount: Long,
    val isOverdue: Boolean
)

data class InstallmentMonthlyScheduleDto(
    val year: Int,
    val month: Int,
    val totalAmount: Long,
    val termCount: Long,
    val items: List<InstallmentScheduleItemDto>
)

data class InstallmentsSummaryDto(
    val year: Int = 2026,
    val month: Int = 12,
    val totalRemainingAmount: Long = 0L,
    val totalOriginalAmount: Long = 0L,
    val totalPaidAmount: Long = 0L,
    val dueThisMonthAmount: Long = 0L,
    val overdueCount: Long = 0L,
    val dueSoonCount: Long = 0L,
    val activeCount: Long = 0L,
    val completedCount: Long = 0L,
    val providers: List<InstallmentProviderSummaryDto> = emptyList(),
    val activePlans: List<InstallmentPlanDto> = emptyList(),
    val completedPlans: List<InstallmentPlanDto> = emptyList(),
    val monthlySchedule: List<InstallmentMonthlyScheduleDto> = emptyList()
)

data class CategoryBreakdownDto(
    val category: String,
    val amount: Long,
    val percent: Double,
    val count: Long
)

data class CashflowSummaryDto(
    val year: Int = 2026,
    val month: Int = 12,
    val totalLiquidCash: Long = 0L,
    val monthlyIncome: Long = 0L,
    val monthlyExpense: Long = 0L,
    val monthlyNet: Long = 0L,
    val debtInflow: Long = 0L,
    val debtOutflow: Long = 0L,
    val wallets: List<WalletDto> = emptyList(),
    val expenseByCategory: List<CategoryBreakdownDto> = emptyList(),
    val budgets: List<CategoryBudgetStatusDto> = emptyList(),
    val transactions: List<TransactionDto> = emptyList()
)

data class CategoryBudgetStatusDto(
    val category: String,
    val monthlyLimit: Long,
    val spentAmount: Long,
    val remainingAmount: Long,
    val percentUsed: Double
)

data class RecurringBillDto(
    val id: String,
    val serviceId: String,
    val title: String,
    val category: String,
    val amount: Long,
    val dueDayOfMonth: Int,
    val walletId: String?,
    val walletName: String?,
    val note: String,
    val isActive: Boolean,
    val createdAt: Long,
    val dueEpochDayThisMonth: Long,
    val isPaidThisMonth: Boolean,
    val paidEpochDayThisMonth: Long?,
    val paidAmountThisMonth: Long?,
    val isOverdue: Boolean
)

data class RecurringBillsSummaryDto(
    val year: Int = 2026,
    val month: Int = 12,
    val activeCount: Long = 0L,
    val paidCountThisMonth: Long = 0L,
    val unpaidCountThisMonth: Long = 0L,
    val totalMonthlyAmount: Long = 0L,
    val unpaidThisMonthAmount: Long = 0L,
    val bills: List<RecurringBillDto> = emptyList()
)

data class ParsedQuickInputDto(
    val rawText: String,
    val intent: QuickIntent,
    val amount: Long?,
    val contactName: String?,
    val matchedContactId: String?,
    val walletId: String?,
    val walletName: String?,
    val category: String,
    val title: String,
    val dueDateEpochDay: Long?,
    val dueDateLabel: String?,
    val confidence: Float
)

data class OffsetAllocationDto(
    val debtId: String,
    val debtTitle: String,
    val direction: DebtDirection,
    val appliedAmount: Long,
    val remainingAfter: Long
)

data class MutualOffsetCandidateDto(
    val contactId: String,
    val contactName: String,
    val avatarColorHex: String,
    val totalIOwe: Long,
    val totalOwedToMe: Long,
    val offsetAmount: Long,
    val netAfterDirection: String,
    val netAfterAmount: Long,
    val allocations: List<OffsetAllocationDto>
)

data class MutualOffsetResultDto(
    val offsetGroupId: String,
    val contactId: String,
    val contactName: String,
    val offsetAmount: Long,
    val allocations: List<OffsetAllocationDto>,
    val netAfterDirection: String,
    val netAfterAmount: Long
)

data class GroupDebtInput(
    val from: String,
    val to: String,
    val amount: Long,
    val label: String = ""
)

data class GroupTransferDto(
    val from: String,
    val to: String,
    val amount: Long
)

data class GroupSimplifyResultDto(
    val originalTransactionCount: Int,
    val simplifiedTransferCount: Int,
    val transfers: List<GroupTransferDto>,
    val whatsappSummary: String
)

data class WaItemInput(
    val title: String,
    val remainingAmount: Long,
    val dueDateLabel: String?
)

data class WaMessageResponse(
    val message: String,
    val normalizedPhone: String,
    val tone: WaTone,
    val variationIndex: Int,
    val variationCount: Int
)

data class ReminderSnapshotDto(
    val todayEpochDay: Long,
    val isPayday: Boolean,
    val overdueCount: Long,
    val overdueAmount: Long,
    val dueTodayCount: Long,
    val dueTodayAmount: Long,
    val dueTomorrowCount: Long,
    val dueTomorrowAmount: Long,
    val activeIOweCount: Long,
    val activeIOweAmount: Long,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val summaryTitle: String,
    val summaryBody: String
)
