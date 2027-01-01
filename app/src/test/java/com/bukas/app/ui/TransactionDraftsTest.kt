package com.bukas.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionDraftsTest {
    private val today = 20_500L

    @Test
    fun quickCaptureDraft_detectsPristineVsPopulated() {
        assertFalse(QuickCaptureDraft().hasContent(today))
        assertFalse(QuickCaptureDraft(occurredEpochDay = today).hasContent(today))
        assertFalse(QuickCaptureDraft(rawInput = "   ", amountText = " ").hasContent(today))

        assertTrue(QuickCaptureDraft(rawInput = "kopi 18rb").hasContent(today))
        assertTrue(QuickCaptureDraft(amountText = "22500").hasContent(today))
        assertTrue(QuickCaptureDraft(titleText = "Nasi Padang").hasContent(today))
        assertTrue(QuickCaptureDraft(categoryText = "Makan").hasContent(today))
        assertTrue(QuickCaptureDraft(noteText = "siang").hasContent(today))
        assertTrue(QuickCaptureDraft(contactName = "Raka").hasContent(today))
        assertTrue(QuickCaptureDraft(contactPhone = "0812").hasContent(today))
        assertTrue(QuickCaptureDraft(splitSelfText = "10000").hasContent(today))
        assertTrue(QuickCaptureDraft(dueDateEpochDay = today + 3).hasContent(today))
        assertTrue(QuickCaptureDraft(receiptPath = "/data/receipt.jpg").hasContent(today))
        assertTrue(QuickCaptureDraft(occurredEpochDay = today - 1).hasContent(today))
    }

    @Test
    fun installmentDraft_detectsPristineVsPopulated() {
        assertFalse(InstallmentDraft().hasContent())
        assertFalse(InstallmentDraft(isOngoingMode = true, customTenorText = "12", alreadyPaidCount = 2).hasContent())

        assertTrue(InstallmentDraft(title = "Monitor").hasContent())
        assertTrue(InstallmentDraft(amountText = "500000").hasContent())
        assertTrue(InstallmentDraft(customProviderName = "BCA Card").hasContent())
        assertTrue(InstallmentDraft(note = "promo 0%").hasContent())
    }

    @Test
    fun recurringBillDraft_detectsPristineVsPopulated() {
        assertFalse(RecurringBillDraft().hasContent())
        assertFalse(RecurringBillDraft(serviceId = "wifi", dueDay = 20).hasContent())

        assertTrue(RecurringBillDraft(title = "WiFi Biznet").hasContent())
        assertTrue(RecurringBillDraft(amountText = "350000").hasContent())
        assertTrue(RecurringBillDraft(note = "auto debit").hasContent())
    }

    @Test
    fun transferDraft_detectsPristineVsPopulated() {
        assertFalse(TransferDraft().hasContent(today))
        assertFalse(TransferDraft(fromId = "w1", toId = "w2", occurredEpochDay = today).hasContent(today))

        assertTrue(TransferDraft(amountText = "100000").hasContent(today))
        assertTrue(TransferDraft(noteText = "top up").hasContent(today))
        assertTrue(TransferDraft(occurredEpochDay = today - 2).hasContent(today))
    }

    @Test
    fun paymentDraft_detectsChangesFromDefaults() {
        val base = PaymentDraft(
            targetKey = "debt:d1",
            amountText = "50000",
            paidEpochDay = today,
            noteText = "",
            affectWallet = true,
            walletId = "w1",
            receiptPath = null
        )
        assertFalse(base.hasChanges(defaultAmount = "50000", defaultWalletId = "w1", todayEpochDay = today))

        assertTrue(base.copy(amountText = "25000").hasChanges("50000", "w1", today))
        assertTrue(base.copy(paidEpochDay = today - 1).hasChanges("50000", "w1", today))
        assertTrue(base.copy(noteText = "transfer").hasChanges("50000", "w1", today))
        assertTrue(base.copy(affectWallet = false).hasChanges("50000", "w1", today))
        assertTrue(base.copy(walletId = "w2").hasChanges("50000", "w1", today))
        assertTrue(base.copy(receiptPath = "/data/bukti.jpg").hasChanges("50000", "w1", today))
    }
}
