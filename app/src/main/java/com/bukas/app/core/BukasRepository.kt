package com.bukas.app.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

class BukasRepository private constructor(private val dbPath: String) {
    private val _revision = MutableStateFlow(0L)
    val revision: StateFlow<Long> = _revision.asStateFlow()

    @Volatile
    private var initialized = false

    private fun ensureInit() {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    val res = BukasNativeBridge.nativeInit(dbPath)
                    val obj = JSONObject(res)
                    if (!obj.optBoolean("ok", false)) {
                        throw IllegalStateException(obj.optString("error", "Gagal membuka database BuKas"))
                    }
                    initialized = true
                }
            }
        }
    }

    private fun notifyChanged() {
        _revision.value = _revision.value + 1L
    }

    private suspend fun callRaw(action: String, payload: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            ensureInit()
            val req = JSONObject().apply {
                put("action", action)
                if (payload != null) put("payload", payload)
            }
            val resp = JSONObject(BukasNativeBridge.nativeCall(req.toString()))
            if (!resp.optBoolean("ok", false)) {
                throw IllegalStateException(resp.optString("error", "Terjadi kesalahan pada core BuKas"))
            }
            resp
        }

    suspend fun getDashboard(
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
        year: Int = LocalDate.now().year,
        month: Int = LocalDate.now().monthValue
    ): DashboardSummaryDto {
        val resp = callRaw(
            "get_dashboard",
            JSONObject()
                .put("todayEpochDay", todayEpochDay)
                .put("year", year)
                .put("month", month)
        )
        return parseDashboard(resp.getJSONObject("data"))
    }

    suspend fun getCashflow(
        year: Int,
        month: Int,
        walletFilter: String? = null,
        typeFilter: String? = null
    ): CashflowSummaryDto {
        val payload = JSONObject()
            .put("year", year)
            .put("month", month)
            .put("walletFilter", walletFilter ?: JSONObject.NULL)
            .put("typeFilter", typeFilter ?: JSONObject.NULL)
        return parseCashflow(callRaw("get_cashflow", payload).getJSONObject("data"))
    }

    suspend fun listWallets(): List<WalletDto> =
        parseWalletList(callRaw("list_wallets").getJSONArray("data"))

    suspend fun createWallet(
        name: String,
        walletType: WalletType,
        colorHex: String,
        initialBalance: Long,
        isDefault: Boolean
    ): WalletDto {
        val obj = callRaw(
            "create_wallet",
            JSONObject()
                .put("name", name)
                .put("walletType", walletType.raw)
                .put("colorHex", colorHex)
                .put("initialBalance", initialBalance)
                .put("isDefault", isDefault)
        ).getJSONObject("data")
        notifyChanged()
        return parseWallet(obj)
    }

    suspend fun updateWallet(
        id: String,
        name: String,
        walletType: WalletType,
        colorHex: String,
        initialBalance: Long,
        isDefault: Boolean
    ): WalletDto {
        val obj = callRaw(
            "update_wallet",
            JSONObject()
                .put("id", id)
                .put("name", name)
                .put("walletType", walletType.raw)
                .put("colorHex", colorHex)
                .put("initialBalance", initialBalance)
                .put("isDefault", isDefault)
        ).getJSONObject("data")
        notifyChanged()
        return parseWallet(obj)
    }

    suspend fun deleteWallet(id: String) {
        callRaw("delete_wallet", JSONObject().put("id", id))
        notifyChanged()
    }

    suspend fun createTransaction(
        txType: TransactionType,
        amount: Long,
        walletId: String?,
        toWalletId: String?,
        category: String,
        title: String,
        note: String,
        occurredEpochDay: Long = LocalDate.now().toEpochDay(),
        receiptImagePath: String? = null
    ): String {
        val obj = callRaw(
            "create_transaction",
            JSONObject()
                .put("txType", txType.raw)
                .put("amount", amount)
                .put("walletId", walletId ?: JSONObject.NULL)
                .put("toWalletId", toWalletId ?: JSONObject.NULL)
                .put("category", category)
                .put("title", title)
                .put("note", note)
                .put("occurredEpochDay", occurredEpochDay)
                .put("receiptImagePath", receiptImagePath ?: JSONObject.NULL)
        ).getJSONObject("data")
        notifyChanged()
        return obj.getString("id")
    }

    suspend fun deleteTransaction(id: String) {
        callRaw("delete_transaction", JSONObject().put("id", id))
        notifyChanged()
    }

    suspend fun updateTransactionDate(id: String, occurredEpochDay: Long) {
        callRaw(
            "update_transaction_date",
            JSONObject()
                .put("id", id)
                .put("occurredEpochDay", occurredEpochDay)
        )
        notifyChanged()
    }

    suspend fun createDebt(
        contactName: String,
        contactPhone: String = "",
        direction: DebtDirection,
        amount: Long,
        title: String,
        category: String = "Talangan",
        note: String = "",
        createdEpochDay: Long = LocalDate.now().toEpochDay(),
        dueDateEpochDay: Long? = null,
        receiptImagePath: String? = null,
        affectWallet: Boolean = false,
        walletId: String? = null,
        splitSelfAmount: Long = 0L
    ): String {
        val obj = callRaw(
            "create_debt",
            JSONObject()
                .put("contactName", contactName)
                .put("contactPhone", contactPhone)
                .put("direction", direction.raw)
                .put("amount", amount)
                .put("title", title)
                .put("category", category)
                .put("note", note)
                .put("createdEpochDay", createdEpochDay)
                .put("dueDateEpochDay", dueDateEpochDay ?: JSONObject.NULL)
                .put("receiptImagePath", receiptImagePath ?: JSONObject.NULL)
                .put("affectWallet", affectWallet)
                .put("walletId", walletId ?: JSONObject.NULL)
                .put("splitSelfAmount", splitSelfAmount)
        ).getJSONObject("data")
        notifyChanged()
        return obj.getString("id")
    }

    suspend fun deleteDebt(id: String) {
        callRaw("delete_debt", JSONObject().put("id", id))
        notifyChanged()
    }

    suspend fun recordPayment(
        debtId: String,
        amount: Long,
        paidEpochDay: Long = LocalDate.now().toEpochDay(),
        note: String = "",
        receiptImagePath: String? = null,
        affectWallet: Boolean = true,
        walletId: String? = null
    ) {
        callRaw(
            "record_payment",
            JSONObject()
                .put("debtId", debtId)
                .put("amount", amount)
                .put("paidEpochDay", paidEpochDay)
                .put("note", note)
                .put("receiptImagePath", receiptImagePath ?: JSONObject.NULL)
                .put("affectWallet", affectWallet)
                .put("walletId", walletId ?: JSONObject.NULL)
        )
        notifyChanged()
    }

    suspend fun listContacts(): List<ContactSummaryDto> =
        parseContactSummaryList(callRaw("list_contacts").getJSONArray("data"))

    suspend fun getContactDetail(contactId: String): ContactDetailDto =
        parseContactDetail(
            callRaw("get_contact_detail", JSONObject().put("contactId", contactId))
                .getJSONObject("data")
        )

    suspend fun updateContact(id: String, name: String, phoneNumber: String, note: String) {
        callRaw(
            "update_contact",
            JSONObject()
                .put("id", id)
                .put("name", name)
                .put("phoneNumber", phoneNumber)
                .put("note", note)
        )
        notifyChanged()
    }

    suspend fun listMutualOffsets(): List<MutualOffsetCandidateDto> {
        val arr = callRaw("list_mutual_offsets").getJSONArray("data")
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    MutualOffsetCandidateDto(
                        contactId = o.getString("contactId"),
                        contactName = o.getString("contactName"),
                        avatarColorHex = o.getString("avatarColorHex"),
                        totalIOwe = o.getLong("totalIOwe"),
                        totalOwedToMe = o.getLong("totalOwedToMe"),
                        offsetAmount = o.getLong("offsetAmount"),
                        netAfterDirection = o.getString("netAfterDirection"),
                        netAfterAmount = o.getLong("netAfterAmount"),
                        allocations = parseAllocations(o.getJSONArray("allocations"))
                    )
                )
            }
        }
    }

    suspend fun executeMutualOffset(
        contactId: String,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): MutualOffsetResultDto {
        val o = callRaw(
            "execute_mutual_offset",
            JSONObject()
                .put("contactId", contactId)
                .put("todayEpochDay", todayEpochDay)
        ).getJSONObject("data")
        notifyChanged()
        return MutualOffsetResultDto(
            offsetGroupId = o.getString("offsetGroupId"),
            contactId = o.getString("contactId"),
            contactName = o.getString("contactName"),
            offsetAmount = o.getLong("offsetAmount"),
            allocations = parseAllocations(o.getJSONArray("allocations")),
            netAfterDirection = o.getString("netAfterDirection"),
            netAfterAmount = o.getLong("netAfterAmount")
        )
    }

    suspend fun simplifyGroup(entries: List<GroupDebtInput>): GroupSimplifyResultDto {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("from", e.from)
                    .put("to", e.to)
                    .put("amount", e.amount)
                    .put("label", e.label)
            )
        }
        val o = callRaw("simplify_group", JSONObject().put("entries", arr)).getJSONObject("data")
        val transfers = o.getJSONArray("transfers").let { ta ->
            buildList {
                for (i in 0 until ta.length()) {
                    val t = ta.getJSONObject(i)
                    add(GroupTransferDto(t.getString("from"), t.getString("to"), t.getLong("amount")))
                }
            }
        }
        return GroupSimplifyResultDto(
            originalTransactionCount = o.getInt("originalTransactionCount"),
            simplifiedTransferCount = o.getInt("simplifiedTransferCount"),
            transfers = transfers,
            whatsappSummary = o.getString("whatsappSummary")
        )
    }

    suspend fun parseQuickInput(
        rawText: String,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): ParsedQuickInputDto {
        val o = callRaw(
            "parse_quick_input",
            JSONObject()
                .put("rawText", rawText)
                .put("todayEpochDay", todayEpochDay)
        ).getJSONObject("data")
        return ParsedQuickInputDto(
            rawText = o.getString("rawText"),
            intent = QuickIntent.from(o.getString("intent")),
            amount = o.optLongOrNull("amount"),
            contactName = o.optStringOrNull("contactName"),
            matchedContactId = o.optStringOrNull("matchedContactId"),
            walletId = o.optStringOrNull("walletId"),
            walletName = o.optStringOrNull("walletName"),
            category = o.getString("category"),
            title = o.getString("title"),
            dueDateEpochDay = o.optLongOrNull("dueDateEpochDay"),
            dueDateLabel = o.optStringOrNull("dueDateLabel"),
            confidence = o.getDouble("confidence").toFloat()
        )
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
        items: List<WaItemInput>,
        paymentAccounts: List<PaymentAccountDto>
    ): WaMessageResponse {
        val itemsArr = JSONArray().apply {
            items.forEach { it ->
                put(
                    JSONObject()
                        .put("title", it.title)
                        .put("remainingAmount", it.remainingAmount)
                        .put("dueDateLabel", it.dueDateLabel ?: JSONObject.NULL)
                )
            }
        }
        val accArr = JSONArray().apply {
            paymentAccounts.forEach { a ->
                put(
                    JSONObject()
                        .put("id", a.id)
                        .put("bankName", a.bankName)
                        .put("accountNumber", a.accountNumber)
                        .put("accountHolder", a.accountHolder)
                )
            }
        }
        val o = callRaw(
            "generate_wa_message",
            JSONObject()
                .put("contactName", contactName)
                .put("contactPhone", contactPhone)
                .put("tone", tone.raw)
                .put("variationIndex", variationIndex)
                .put("netAmount", netAmount)
                .put("direction", direction.raw)
                .put("includeItems", includeItems)
                .put("includeAccounts", includeAccounts)
                .put("items", itemsArr)
                .put("paymentAccounts", accArr)
        ).getJSONObject("data")
        return WaMessageResponse(
            message = o.getString("message"),
            normalizedPhone = o.getString("normalizedPhone"),
            tone = WaTone.entries.find { it.raw == o.getString("tone") } ?: tone,
            variationIndex = o.getInt("variationIndex"),
            variationCount = o.getInt("variationCount")
        )
    }

    suspend fun getSettings(): AppSettingsDto =
        parseSettings(callRaw("get_settings").getJSONObject("data"))

    suspend fun updateSettings(settings: AppSettingsDto): AppSettingsDto {
        val accArr = JSONArray().apply {
            settings.paymentAccounts.forEach { a ->
                put(
                    JSONObject()
                        .put("id", a.id)
                        .put("bankName", a.bankName)
                        .put("accountNumber", a.accountNumber)
                        .put("accountHolder", a.accountHolder)
                )
            }
        }
        val payload = JSONObject()
            .put("paydayOfMonth", settings.paydayOfMonth)
            .put("reminderEnabled", settings.reminderEnabled)
            .put("reminderHour", settings.reminderHour)
            .put("reminderMinute", settings.reminderMinute)
            .put("microDebtThreshold", settings.microDebtThreshold)
            .put("privacyBlurEnabled", settings.privacyBlurEnabled)
            .put("themeMode", settings.themeMode)
            .put("paymentAccounts", accArr)
            .put("qrisImagePath", settings.qrisImagePath ?: JSONObject.NULL)
            .put("onTimeStreak", settings.onTimeStreak)
            .put("biometricLockEnabled", settings.biometricLockEnabled)
        val out = parseSettings(callRaw("update_settings", payload).getJSONObject("data"))
        notifyChanged()
        return out
    }

    suspend fun setPrivacyBlur(enabled: Boolean): AppSettingsDto {
        val out = parseSettings(
            callRaw("set_privacy_blur", JSONObject().put("enabled", enabled))
                .getJSONObject("data")
        )
        notifyChanged()
        return out
    }

    suspend fun getReminderSnapshot(
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): ReminderSnapshotDto {
        val o = callRaw(
            "get_reminder_snapshot",
            JSONObject().put("todayEpochDay", todayEpochDay)
        ).getJSONObject("data")
        return ReminderSnapshotDto(
            todayEpochDay = o.getLong("todayEpochDay"),
            isPayday = o.getBoolean("isPayday"),
            overdueCount = o.getLong("overdueCount"),
            overdueAmount = o.getLong("overdueAmount"),
            dueTodayCount = o.getLong("dueTodayCount"),
            dueTodayAmount = o.getLong("dueTodayAmount"),
            dueTomorrowCount = o.getLong("dueTomorrowCount"),
            dueTomorrowAmount = o.getLong("dueTomorrowAmount"),
            activeIOweCount = o.getLong("activeIOweCount"),
            activeIOweAmount = o.getLong("activeIOweAmount"),
            reminderEnabled = o.getBoolean("reminderEnabled"),
            reminderHour = o.getInt("reminderHour"),
            reminderMinute = o.getInt("reminderMinute"),
            summaryTitle = o.getString("summaryTitle"),
            summaryBody = o.getString("summaryBody")
        )
    }

    suspend fun exportBackupJson(): String =
        callRaw("export_backup_json").getJSONObject("data").getString("json")

    suspend fun importBackupJson(json: String): Map<String, Int> {
        val o = callRaw("import_backup_json", JSONObject().put("json", json)).getJSONObject("data")
        notifyChanged()
        return buildMap {
            o.keys().forEach { k -> put(k, o.getInt(k)) }
        }
    }

    suspend fun loadSampleData(todayEpochDay: Long = LocalDate.now().toEpochDay()) {
        callRaw("load_sample_data", JSONObject().put("todayEpochDay", todayEpochDay))
        notifyChanged()
    }

    // ---- Installments (Cicilan & PayLater) ----

    suspend fun getInstallmentsSummary(
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
        year: Int = LocalDate.now().year,
        month: Int = LocalDate.now().monthValue,
        providerFilter: String? = null
    ): InstallmentsSummaryDto {
        val payload = JSONObject()
            .put("todayEpochDay", todayEpochDay)
            .put("year", year)
            .put("month", month)
            .put("providerFilter", providerFilter ?: JSONObject.NULL)
        return parseInstallmentsSummary(callRaw("get_installments_summary", payload).getJSONObject("data"))
    }

    suspend fun getInstallmentDetail(
        id: String,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): InstallmentPlanDto {
        val payload = JSONObject()
            .put("id", id)
            .put("todayEpochDay", todayEpochDay)
        return parseInstallmentPlan(callRaw("get_installment_detail", payload).getJSONObject("data"))
    }

    suspend fun createInstallment(
        providerId: String,
        providerName: String,
        title: String,
        totalAmount: Long,
        monthlyAmount: Long,
        tenorMonths: Int,
        dueDayOfMonth: Int,
        firstUnpaidYear: Int,
        firstUnpaidMonth: Int,
        alreadyPaidCount: Int = 0,
        note: String = ""
    ): String {
        val obj = callRaw(
            "create_installment",
            JSONObject()
                .put("providerId", providerId)
                .put("providerName", providerName)
                .put("title", title)
                .put("totalAmount", totalAmount)
                .put("monthlyAmount", monthlyAmount)
                .put("tenorMonths", tenorMonths)
                .put("dueDayOfMonth", dueDayOfMonth)
                .put("firstUnpaidYear", firstUnpaidYear)
                .put("firstUnpaidMonth", firstUnpaidMonth)
                .put("alreadyPaidCount", alreadyPaidCount)
                .put("note", note)
        ).getJSONObject("data")
        notifyChanged()
        return obj.getString("id")
    }

    suspend fun updateInstallment(
        id: String,
        providerId: String,
        providerName: String,
        title: String,
        dueDayOfMonth: Int,
        note: String
    ) {
        callRaw(
            "update_installment",
            JSONObject()
                .put("id", id)
                .put("providerId", providerId)
                .put("providerName", providerName)
                .put("title", title)
                .put("dueDayOfMonth", dueDayOfMonth)
                .put("note", note)
        )
        notifyChanged()
    }

    suspend fun payInstallmentTerm(
        termId: String,
        paidAmount: Long,
        paidEpochDay: Long = LocalDate.now().toEpochDay(),
        affectWallet: Boolean = true,
        walletId: String? = null,
        note: String = "",
        receiptImagePath: String? = null
    ) {
        callRaw(
            "pay_installment_term",
            JSONObject()
                .put("termId", termId)
                .put("paidAmount", paidAmount)
                .put("paidEpochDay", paidEpochDay)
                .put("affectWallet", affectWallet)
                .put("walletId", walletId ?: JSONObject.NULL)
                .put("note", note)
                .put("receiptImagePath", receiptImagePath ?: JSONObject.NULL)
        )
        notifyChanged()
    }

    suspend fun payAllInstallmentTerms(
        installmentId: String,
        paidEpochDay: Long = LocalDate.now().toEpochDay(),
        affectWallet: Boolean = true,
        walletId: String? = null,
        note: String = "",
        receiptImagePath: String? = null
    ) {
        callRaw(
            "pay_all_installment_terms",
            JSONObject()
                .put("installmentId", installmentId)
                .put("paidEpochDay", paidEpochDay)
                .put("affectWallet", affectWallet)
                .put("walletId", walletId ?: JSONObject.NULL)
                .put("note", note)
                .put("receiptImagePath", receiptImagePath ?: JSONObject.NULL)
        )
        notifyChanged()
    }

    suspend fun unpayInstallmentTerm(termId: String) {
        callRaw("unpay_installment_term", JSONObject().put("termId", termId))
        notifyChanged()
    }

    suspend fun deleteInstallment(id: String) {
        callRaw("delete_installment", JSONObject().put("id", id))
        notifyChanged()
    }

    // ---- Recurring Bills & Category Budgets ----

    suspend fun getRecurringBills(
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
        year: Int = LocalDate.now().year,
        month: Int = LocalDate.now().monthValue
    ): RecurringBillsSummaryDto {
        val payload = JSONObject()
            .put("todayEpochDay", todayEpochDay)
            .put("year", year)
            .put("month", month)
        return parseRecurringBillsSummary(callRaw("get_recurring_bills", payload).getJSONObject("data"))
    }

    suspend fun createRecurringBill(
        serviceId: String,
        title: String,
        category: String,
        amount: Long,
        dueDayOfMonth: Int,
        walletId: String?,
        note: String = ""
    ): String {
        val obj = callRaw(
            "create_recurring_bill",
            JSONObject()
                .put("serviceId", serviceId)
                .put("title", title)
                .put("category", category)
                .put("amount", amount)
                .put("dueDayOfMonth", dueDayOfMonth)
                .put("walletId", walletId ?: JSONObject.NULL)
                .put("note", note)
        ).getJSONObject("data")
        notifyChanged()
        return obj.getString("id")
    }

    suspend fun updateRecurringBill(
        id: String,
        serviceId: String,
        title: String,
        category: String,
        amount: Long,
        dueDayOfMonth: Int,
        walletId: String?,
        note: String,
        isActive: Boolean
    ) {
        callRaw(
            "update_recurring_bill",
            JSONObject()
                .put("id", id)
                .put("serviceId", serviceId)
                .put("title", title)
                .put("category", category)
                .put("amount", amount)
                .put("dueDayOfMonth", dueDayOfMonth)
                .put("walletId", walletId ?: JSONObject.NULL)
                .put("note", note)
                .put("isActive", isActive)
        )
        notifyChanged()
    }

    suspend fun payRecurringBill(
        billId: String,
        year: Int = LocalDate.now().year,
        month: Int = LocalDate.now().monthValue,
        paidAmount: Long,
        paidEpochDay: Long = LocalDate.now().toEpochDay(),
        affectWallet: Boolean = true,
        walletId: String? = null,
        note: String = ""
    ) {
        callRaw(
            "pay_recurring_bill",
            JSONObject()
                .put("billId", billId)
                .put("year", year)
                .put("month", month)
                .put("paidAmount", paidAmount)
                .put("paidEpochDay", paidEpochDay)
                .put("affectWallet", affectWallet)
                .put("walletId", walletId ?: JSONObject.NULL)
                .put("note", note)
        )
        notifyChanged()
    }

    suspend fun unpayRecurringBill(
        billId: String,
        year: Int = LocalDate.now().year,
        month: Int = LocalDate.now().monthValue
    ) {
        callRaw(
            "unpay_recurring_bill",
            JSONObject()
                .put("billId", billId)
                .put("year", year)
                .put("month", month)
        )
        notifyChanged()
    }

    suspend fun deleteRecurringBill(id: String) {
        callRaw("delete_recurring_bill", JSONObject().put("id", id))
        notifyChanged()
    }

    suspend fun setCategoryBudget(category: String, monthlyLimit: Long) {
        callRaw(
            "set_category_budget",
            JSONObject()
                .put("category", category)
                .put("monthlyLimit", monthlyLimit)
        )
        notifyChanged()
    }

    suspend fun deleteCategoryBudget(category: String) {
        callRaw("delete_category_budget", JSONObject().put("category", category))
        notifyChanged()
    }

    // ---- JSON parsers ----

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (isNull(key)) null else optLong(key)

    private fun parseWallet(o: JSONObject) = WalletDto(
        id = o.getString("id"),
        name = o.getString("name"),
        walletType = WalletType.from(o.getString("walletType")),
        colorHex = o.getString("colorHex"),
        initialBalance = o.getLong("initialBalance"),
        currentBalance = o.getLong("currentBalance"),
        isDefault = o.getBoolean("isDefault"),
        createdAt = o.getLong("createdAt")
    )

    private fun parseWalletList(arr: JSONArray) = buildList {
        for (i in 0 until arr.length()) add(parseWallet(arr.getJSONObject(i)))
    }

    private fun parseTransaction(o: JSONObject) = TransactionDto(
        id = o.getString("id"),
        txType = TransactionType.from(o.getString("txType")),
        amount = o.getLong("amount"),
        walletId = o.getString("walletId"),
        walletName = o.getString("walletName"),
        toWalletId = o.optStringOrNull("toWalletId"),
        toWalletName = o.optStringOrNull("toWalletName"),
        category = o.getString("category"),
        title = o.getString("title"),
        note = o.optString("note", ""),
        occurredAt = o.getLong("occurredAt"),
        occurredEpochDay = o.getLong("occurredEpochDay"),
        isDebtRelated = o.getBoolean("isDebtRelated"),
        linkedDebtId = o.optStringOrNull("linkedDebtId"),
        linkedPaymentId = o.optStringOrNull("linkedPaymentId"),
        receiptImagePath = o.optStringOrNull("receiptImagePath")
    )

    private fun parseTransactionList(arr: JSONArray) = buildList {
        for (i in 0 until arr.length()) add(parseTransaction(arr.getJSONObject(i)))
    }

    private fun parseDebt(o: JSONObject) = DebtDto(
        id = o.getString("id"),
        contactId = o.getString("contactId"),
        contactName = o.getString("contactName"),
        contactPhone = o.optString("contactPhone", ""),
        avatarColorHex = o.getString("avatarColorHex"),
        direction = DebtDirection.from(o.getString("direction")),
        originalAmount = o.getLong("originalAmount"),
        remainingAmount = o.getLong("remainingAmount"),
        title = o.getString("title"),
        category = o.optString("category", "Lainnya"),
        note = o.optString("note", ""),
        createdAt = o.getLong("createdAt"),
        createdEpochDay = o.getLong("createdEpochDay"),
        dueDateEpochDay = o.optLongOrNull("dueDateEpochDay"),
        status = DebtStatus.from(o.getString("status")),
        receiptImagePath = o.optStringOrNull("receiptImagePath"),
        settledAt = o.optLongOrNull("settledAt"),
        settledEpochDay = o.optLongOrNull("settledEpochDay")
    )

    private fun parseDebtList(arr: JSONArray) = buildList {
        for (i in 0 until arr.length()) add(parseDebt(arr.getJSONObject(i)))
    }

    private fun parsePayment(o: JSONObject) = PaymentRecordDto(
        id = o.getString("id"),
        debtId = o.getString("debtId"),
        debtTitle = o.getString("debtTitle"),
        amount = o.getLong("amount"),
        paidAt = o.getLong("paidAt"),
        paidEpochDay = o.getLong("paidEpochDay"),
        method = PaymentMethod.from(o.getString("method")),
        note = o.optString("note", ""),
        receiptImagePath = o.optStringOrNull("receiptImagePath"),
        offsetGroupId = o.optStringOrNull("offsetGroupId"),
        walletId = o.optStringOrNull("walletId"),
        walletName = o.optStringOrNull("walletName")
    )

    private fun parseContactSummary(o: JSONObject) = ContactSummaryDto(
        id = o.getString("id"),
        name = o.getString("name"),
        phoneNumber = o.optString("phoneNumber", ""),
        avatarColorHex = o.getString("avatarColorHex"),
        note = o.optString("note", ""),
        totalIOwe = o.getLong("totalIOwe"),
        totalOwedToMe = o.getLong("totalOwedToMe"),
        netBalance = o.getLong("netBalance"),
        mutualOffsetAmount = o.getLong("mutualOffsetAmount"),
        activeDebtCount = o.getLong("activeDebtCount"),
        settledDebtCount = o.getLong("settledDebtCount"),
        nearestDueEpochDay = o.optLongOrNull("nearestDueEpochDay")
    )

    private fun parseContactSummaryList(arr: JSONArray) = buildList {
        for (i in 0 until arr.length()) add(parseContactSummary(arr.getJSONObject(i)))
    }

    private fun parseContactDetail(o: JSONObject): ContactDetailDto {
        val ti = o.getJSONObject("trustInsight")
        val pays = o.getJSONArray("payments")
        return ContactDetailDto(
            summary = parseContactSummary(o.getJSONObject("summary")),
            trustInsight = TrustInsightDto(
                settledCount = ti.getLong("settledCount"),
                onTimeCount = ti.getLong("onTimeCount"),
                onTimeRatePercent = ti.getLong("onTimeRatePercent"),
                avgDaysToSettle = ti.getDouble("avgDaysToSettle"),
                label = ti.getString("label")
            ),
            activeDebts = parseDebtList(o.getJSONArray("activeDebts")),
            settledDebts = parseDebtList(o.getJSONArray("settledDebts")),
            payments = buildList {
                for (i in 0 until pays.length()) add(parsePayment(pays.getJSONObject(i)))
            }
        )
    }

    private fun parseAllocations(arr: JSONArray) = buildList {
        for (i in 0 until arr.length()) {
            val a = arr.getJSONObject(i)
            add(
                OffsetAllocationDto(
                    debtId = a.getString("debtId"),
                    debtTitle = a.getString("debtTitle"),
                    direction = DebtDirection.from(a.getString("direction")),
                    appliedAmount = a.getLong("appliedAmount"),
                    remainingAfter = a.getLong("remainingAfter")
                )
            )
        }
    }

    private fun parseSettings(o: JSONObject): AppSettingsDto {
        val accs = o.getJSONArray("paymentAccounts")
        return AppSettingsDto(
            paydayOfMonth = o.getInt("paydayOfMonth"),
            reminderEnabled = o.getBoolean("reminderEnabled"),
            reminderHour = o.getInt("reminderHour"),
            reminderMinute = o.getInt("reminderMinute"),
            microDebtThreshold = o.getLong("microDebtThreshold"),
            privacyBlurEnabled = o.getBoolean("privacyBlurEnabled"),
            themeMode = o.getString("themeMode"),
            paymentAccounts = buildList {
                for (i in 0 until accs.length()) {
                    val a = accs.getJSONObject(i)
                    add(
                        PaymentAccountDto(
                            id = a.getString("id"),
                            bankName = a.getString("bankName"),
                            accountNumber = a.getString("accountNumber"),
                            accountHolder = a.optString("accountHolder", "")
                        )
                    )
                }
            },
            qrisImagePath = o.optStringOrNull("qrisImagePath"),
            onTimeStreak = o.getInt("onTimeStreak"),
            biometricLockEnabled = o.optBoolean("biometricLockEnabled", false)
        )
    }

    private fun parseDashboard(o: JSONObject): DashboardSummaryDto {
        val nudgesArr = o.getJSONArray("nudges")
        return DashboardSummaryDto(
            totalLiquidCash = o.getLong("totalLiquidCash"),
            totalActiveIOwe = o.getLong("totalActiveIOwe"),
            totalActiveOwedToMe = o.getLong("totalActiveOwedToMe"),
            safeToSpend = o.getLong("safeToSpend"),
            dueBeforePaydayIOwe = o.getLong("dueBeforePaydayIOwe"),
            nextPaydayEpochDay = o.getLong("nextPaydayEpochDay"),
            monthlyIncome = o.getLong("monthlyIncome"),
            monthlyExpense = o.getLong("monthlyExpense"),
            overdueDebts = parseDebtList(o.getJSONArray("overdueDebts")),
            dueSoonDebts = parseDebtList(o.getJSONArray("dueSoonDebts")),
            activeDebts = parseDebtList(o.getJSONArray("activeDebts")),
            recentSettledDebts = parseDebtList(o.getJSONArray("recentSettledDebts")),
            recentTransactions = parseTransactionList(o.getJSONArray("recentTransactions")),
            mutualOffsetCount = o.getLong("mutualOffsetCount"),
            activeInstallmentCount = o.optLong("activeInstallmentCount", 0L),
            urgentInstallmentCount = o.optLong("urgentInstallmentCount", 0L),
            monthlyInstallmentDue = o.optLong("monthlyInstallmentDue", 0L),
            dueBeforePaydayInstallments = o.optLong("dueBeforePaydayInstallments", 0L),
            totalRemainingInstallments = o.optLong("totalRemainingInstallments", 0L),
            totalOriginalInstallments = o.optLong("totalOriginalInstallments", 0L),
            nextInstallmentDueEpochDay = if (o.has("nextInstallmentDueEpochDay")) o.optLongOrNull("nextInstallmentDueEpochDay") else null,
            activeRecurringCount = o.optLong("activeRecurringCount", 0L),
            urgentRecurringCount = o.optLong("urgentRecurringCount", 0L),
            monthlyRecurringDue = o.optLong("monthlyRecurringDue", 0L),
            dueBeforePaydayRecurring = o.optLong("dueBeforePaydayRecurring", 0L),
            totalMonthlyRecurring = o.optLong("totalMonthlyRecurring", 0L),
            nudges = buildList {
                for (i in 0 until nudgesArr.length()) {
                    val n = nudgesArr.getJSONObject(i)
                    add(
                        SmartNudgeDto(
                            kind = n.getString("kind"),
                            title = n.getString("title"),
                            subtitle = n.getString("subtitle"),
                            contactId = n.optStringOrNull("contactId"),
                            amount = n.getLong("amount")
                        )
                    )
                }
            },
            settings = parseSettings(o.getJSONObject("settings")),
            wallets = parseWalletList(o.getJSONArray("wallets")),
            contacts = parseContactSummaryList(o.getJSONArray("contacts"))
        )
    }

    private fun parseCashflow(o: JSONObject): CashflowSummaryDto {
        val cats = o.getJSONArray("expenseByCategory")
        return CashflowSummaryDto(
            year = o.getInt("year"),
            month = o.getInt("month"),
            totalLiquidCash = o.getLong("totalLiquidCash"),
            monthlyIncome = o.getLong("monthlyIncome"),
            monthlyExpense = o.getLong("monthlyExpense"),
            monthlyNet = o.getLong("monthlyNet"),
            debtInflow = o.getLong("debtInflow"),
            debtOutflow = o.getLong("debtOutflow"),
            wallets = parseWalletList(o.getJSONArray("wallets")),
            expenseByCategory = buildList {
                for (i in 0 until cats.length()) {
                    val c = cats.getJSONObject(i)
                    add(
                        CategoryBreakdownDto(
                            category = c.getString("category"),
                            amount = c.getLong("amount"),
                            percent = c.getDouble("percent"),
                            count = c.getLong("count")
                        )
                    )
                }
            },
            transactions = parseTransactionList(o.getJSONArray("transactions")),
            budgets = o.optJSONArray("budgets")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val b = arr.getJSONObject(i)
                        add(
                            CategoryBudgetStatusDto(
                                category = b.getString("category"),
                                monthlyLimit = b.getLong("monthlyLimit"),
                                spentAmount = b.getLong("spentAmount"),
                                remainingAmount = b.getLong("remainingAmount"),
                                percentUsed = b.getDouble("percentUsed")
                            )
                        )
                    }
                }
            } ?: emptyList()
        )
    }

    private fun parseRecurringBill(o: JSONObject) = RecurringBillDto(
        id = o.getString("id"),
        serviceId = o.getString("serviceId"),
        title = o.getString("title"),
        category = o.getString("category"),
        amount = o.getLong("amount"),
        dueDayOfMonth = o.getInt("dueDayOfMonth"),
        walletId = o.optStringOrNull("walletId"),
        walletName = o.optStringOrNull("walletName"),
        note = o.optString("note", ""),
        isActive = o.optBoolean("isActive", true),
        createdAt = o.getLong("createdAt"),
        dueEpochDayThisMonth = o.getLong("dueEpochDayThisMonth"),
        isPaidThisMonth = o.getBoolean("isPaidThisMonth"),
        paidEpochDayThisMonth = o.optLongOrNull("paidEpochDayThisMonth"),
        paidAmountThisMonth = o.optLongOrNull("paidAmountThisMonth"),
        isOverdue = o.optBoolean("isOverdue", false)
    )

    private fun parseRecurringBillsSummary(o: JSONObject): RecurringBillsSummaryDto {
        val arr = o.getJSONArray("bills")
        return RecurringBillsSummaryDto(
            year = o.getInt("year"),
            month = o.getInt("month"),
            activeCount = o.getLong("activeCount"),
            paidCountThisMonth = o.getLong("paidCountThisMonth"),
            unpaidCountThisMonth = o.getLong("unpaidCountThisMonth"),
            totalMonthlyAmount = o.getLong("totalMonthlyAmount"),
            unpaidThisMonthAmount = o.getLong("unpaidThisMonthAmount"),
            bills = buildList {
                for (i in 0 until arr.length()) add(parseRecurringBill(arr.getJSONObject(i)))
            }
        )
    }

    private fun parseInstallmentTerm(o: JSONObject) = InstallmentTermDto(
        id = o.getString("id"),
        installmentId = o.getString("installmentId"),
        termNumber = o.getInt("termNumber"),
        dueEpochDay = o.getLong("dueEpochDay"),
        amount = o.getLong("amount"),
        status = InstallmentTermStatus.from(o.getString("status")),
        paidAt = o.optLongOrNull("paidAt"),
        paidEpochDay = o.optLongOrNull("paidEpochDay"),
        paidAmount = o.optLongOrNull("paidAmount"),
        walletId = o.optStringOrNull("walletId"),
        walletName = o.optStringOrNull("walletName"),
        linkedTransactionId = o.optStringOrNull("linkedTransactionId"),
        note = o.optString("note", ""),
        receiptImagePath = o.optStringOrNull("receiptImagePath")
    )

    private fun parseInstallmentPlan(o: JSONObject): InstallmentPlanDto {
        val termsArr = o.getJSONArray("terms")
        return InstallmentPlanDto(
            id = o.getString("id"),
            providerId = o.getString("providerId"),
            providerName = o.getString("providerName"),
            title = o.getString("title"),
            totalAmount = o.getLong("totalAmount"),
            monthlyAmount = o.getLong("monthlyAmount"),
            tenorMonths = o.getInt("tenorMonths"),
            dueDayOfMonth = o.getInt("dueDayOfMonth"),
            startYear = o.getInt("startYear"),
            startMonth = o.getInt("startMonth"),
            note = o.optString("note", ""),
            status = InstallmentStatus.from(o.getString("status")),
            createdAt = o.getLong("createdAt"),
            completedAt = o.optLongOrNull("completedAt"),
            paidCount = o.getInt("paidCount"),
            remainingCount = o.getInt("remainingCount"),
            paidAmount = o.getLong("paidAmount"),
            remainingAmount = o.getLong("remainingAmount"),
            nextUnpaidTermId = o.optStringOrNull("nextUnpaidTermId"),
            nextUnpaidTermNumber = if (o.isNull("nextUnpaidTermNumber")) null else o.optInt("nextUnpaidTermNumber"),
            nextDueEpochDay = o.optLongOrNull("nextDueEpochDay"),
            nextDueAmount = o.optLongOrNull("nextDueAmount"),
            overdueCount = o.getInt("overdueCount"),
            terms = buildList {
                for (i in 0 until termsArr.length()) add(parseInstallmentTerm(termsArr.getJSONObject(i)))
            }
        )
    }

    private fun parseInstallmentPlanList(arr: JSONArray) = buildList {
        for (i in 0 until arr.length()) add(parseInstallmentPlan(arr.getJSONObject(i)))
    }

    private fun parseInstallmentsSummary(o: JSONObject): InstallmentsSummaryDto {
        val provArr = o.getJSONArray("providers")
        val schedArr = o.getJSONArray("monthlySchedule")
        return InstallmentsSummaryDto(
            year = o.getInt("year"),
            month = o.getInt("month"),
            totalRemainingAmount = o.getLong("totalRemainingAmount"),
            totalOriginalAmount = o.getLong("totalOriginalAmount"),
            totalPaidAmount = o.getLong("totalPaidAmount"),
            dueThisMonthAmount = o.getLong("dueThisMonthAmount"),
            overdueCount = o.getLong("overdueCount"),
            dueSoonCount = o.getLong("dueSoonCount"),
            activeCount = o.getLong("activeCount"),
            completedCount = o.getLong("completedCount"),
            providers = buildList {
                for (i in 0 until provArr.length()) {
                    val p = provArr.getJSONObject(i)
                    add(
                        InstallmentProviderSummaryDto(
                            providerId = p.getString("providerId"),
                            providerName = p.getString("providerName"),
                            activeCount = p.getLong("activeCount"),
                            dueThisMonthAmount = p.getLong("dueThisMonthAmount"),
                            remainingAmount = p.getLong("remainingAmount"),
                            nextDueEpochDay = p.optLongOrNull("nextDueEpochDay")
                        )
                    )
                }
            },
            activePlans = parseInstallmentPlanList(o.getJSONArray("activePlans")),
            completedPlans = parseInstallmentPlanList(o.getJSONArray("completedPlans")),
            monthlySchedule = buildList {
                for (i in 0 until schedArr.length()) {
                    val m = schedArr.getJSONObject(i)
                    val itemsArr = m.getJSONArray("items")
                    add(
                        InstallmentMonthlyScheduleDto(
                            year = m.getInt("year"),
                            month = m.getInt("month"),
                            totalAmount = m.getLong("totalAmount"),
                            termCount = m.getLong("termCount"),
                            items = buildList {
                                for (j in 0 until itemsArr.length()) {
                                    val it = itemsArr.getJSONObject(j)
                                    add(
                                        InstallmentScheduleItemDto(
                                            termId = it.getString("termId"),
                                            installmentId = it.getString("installmentId"),
                                            providerId = it.getString("providerId"),
                                            providerName = it.getString("providerName"),
                                            title = it.getString("title"),
                                            termNumber = it.getInt("termNumber"),
                                            tenorMonths = it.getInt("tenorMonths"),
                                            dueEpochDay = it.getLong("dueEpochDay"),
                                            amount = it.getLong("amount"),
                                            isOverdue = it.getBoolean("isOverdue")
                                        )
                                    )
                                }
                            }
                        )
                    )
                }
            }
        )
    }

    companion object {
        @Volatile
        private var instance: BukasRepository? = null

        fun getInstance(context: Context): BukasRepository {
            return instance ?: synchronized(this) {
                instance ?: BukasRepository(
                    File(context.filesDir, "bukas.db").absolutePath
                ).also { instance = it }
            }
        }
    }
}
