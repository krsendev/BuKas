package com.bukas.app.ui

import com.bukas.app.core.QuickIntent
import java.time.LocalDate

data class QuickCaptureDraft(
    val rawInput: String = "",
    val intent: QuickIntent = QuickIntent.EXPENSE,
    val amountText: String = "",
    val titleText: String = "",
    val categoryText: String = "",
    val noteText: String = "",
    val contactName: String = "",
    val contactPhone: String = "",
    val selectedWalletId: String? = null,
    val occurredEpochDay: Long? = null,
    val dueDateEpochDay: Long? = null,
    val affectWallet: Boolean = true,
    val splitSelfText: String = "",
    val receiptPath: String? = null,
    val userEditedManually: Boolean = false
) {
    fun hasContent(todayEpochDay: Long = LocalDate.now().toEpochDay()): Boolean =
        rawInput.isNotBlank() ||
            amountText.isNotBlank() ||
            titleText.isNotBlank() ||
            categoryText.isNotBlank() ||
            noteText.isNotBlank() ||
            contactName.isNotBlank() ||
            contactPhone.isNotBlank() ||
            splitSelfText.isNotBlank() ||
            dueDateEpochDay != null ||
            receiptPath != null ||
            (occurredEpochDay != null && occurredEpochDay != todayEpochDay)
}

data class InstallmentDraft(
    val categoryName: String? = null,
    val selectedBrandId: String? = null,
    val customProviderName: String = "",
    val title: String = "",
    val isOngoingMode: Boolean = false,
    val amountMode: String = "MONTHLY",
    val amountText: String = "",
    val customTenorText: String = "6",
    val nextDueEpochDay: Long? = null,
    val alreadyPaidCount: Int = 0,
    val note: String = ""
) {
    fun hasContent(): Boolean =
        title.isNotBlank() ||
            amountText.isNotBlank() ||
            customProviderName.isNotBlank() ||
            note.isNotBlank()
}

data class RecurringBillDraft(
    val serviceId: String = "kos",
    val title: String = "",
    val category: String = "Tagihan",
    val amountText: String = "",
    val dueDay: Int = 1,
    val walletId: String? = null,
    val note: String = ""
) {
    fun hasContent(): Boolean =
        title.isNotBlank() ||
            amountText.isNotBlank() ||
            note.isNotBlank()
}

data class TransferDraft(
    val fromId: String = "",
    val toId: String = "",
    val amountText: String = "",
    val occurredEpochDay: Long? = null,
    val noteText: String = ""
) {
    fun hasContent(todayEpochDay: Long = LocalDate.now().toEpochDay()): Boolean =
        amountText.isNotBlank() ||
            noteText.isNotBlank() ||
            (occurredEpochDay != null && occurredEpochDay != todayEpochDay)
}

data class PaymentDraft(
    val targetKey: String,
    val amountText: String,
    val paidEpochDay: Long,
    val noteText: String = "",
    val affectWallet: Boolean = true,
    val walletId: String? = null,
    val receiptPath: String? = null
) {
    fun hasChanges(
        defaultAmount: String,
        defaultWalletId: String?,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): Boolean =
        amountText != defaultAmount ||
            paidEpochDay != todayEpochDay ||
            noteText.isNotBlank() ||
            !affectWallet ||
            walletId != defaultWalletId ||
            receiptPath != null
}
