use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum WalletType {
    Cash,
    Bank,
    Ewallet,
}

impl WalletType {
    pub fn as_str(&self) -> &'static str {
        match self {
            WalletType::Cash => "CASH",
            WalletType::Bank => "BANK",
            WalletType::Ewallet => "EWALLET",
        }
    }

    pub fn from_str(s: &str) -> Self {
        match s.trim().to_uppercase().as_str() {
            "BANK" => WalletType::Bank,
            "EWALLET" | "E_WALLET" | "E-WALLET" => WalletType::Ewallet,
            _ => WalletType::Cash,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum TransactionType {
    Income,
    Expense,
    Transfer,
}

impl TransactionType {
    pub fn as_str(&self) -> &'static str {
        match self {
            TransactionType::Income => "INCOME",
            TransactionType::Expense => "EXPENSE",
            TransactionType::Transfer => "TRANSFER",
        }
    }

    pub fn from_str(s: &str) -> Self {
        match s.trim().to_uppercase().as_str() {
            "INCOME" => TransactionType::Income,
            "TRANSFER" => TransactionType::Transfer,
            _ => TransactionType::Expense,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum DebtDirection {
    IOwe,
    OwedToMe,
}

impl DebtDirection {
    pub fn as_str(&self) -> &'static str {
        match self {
            DebtDirection::IOwe => "I_OWE",
            DebtDirection::OwedToMe => "OWED_TO_ME",
        }
    }

    pub fn from_str(s: &str) -> Self {
        match s.trim().to_uppercase().as_str() {
            "OWED_TO_ME" => DebtDirection::OwedToMe,
            _ => DebtDirection::IOwe,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum DebtStatus {
    Active,
    Settled,
}

impl DebtStatus {
    pub fn as_str(&self) -> &'static str {
        match self {
            DebtStatus::Active => "ACTIVE",
            DebtStatus::Settled => "SETTLED",
        }
    }

    pub fn from_str(s: &str) -> Self {
        match s.trim().to_uppercase().as_str() {
            "SETTLED" => DebtStatus::Settled,
            _ => DebtStatus::Active,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum PaymentMethod {
    Manual,
    MutualOffset,
}

impl PaymentMethod {
    pub fn as_str(&self) -> &'static str {
        match self {
            PaymentMethod::Manual => "MANUAL",
            PaymentMethod::MutualOffset => "MUTUAL_OFFSET",
        }
    }

    pub fn from_str(s: &str) -> Self {
        match s.trim().to_uppercase().as_str() {
            "MUTUAL_OFFSET" => PaymentMethod::MutualOffset,
            _ => PaymentMethod::Manual,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum InstallmentStatus {
    Active,
    Completed,
}

impl InstallmentStatus {
    pub fn as_str(&self) -> &'static str {
        match self {
            InstallmentStatus::Active => "ACTIVE",
            InstallmentStatus::Completed => "COMPLETED",
        }
    }

    pub fn from_str(s: &str) -> Self {
        match s.trim().to_uppercase().as_str() {
            "COMPLETED" => InstallmentStatus::Completed,
            _ => InstallmentStatus::Active,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum InstallmentTermStatus {
    Unpaid,
    Paid,
}

impl InstallmentTermStatus {
    pub fn as_str(&self) -> &'static str {
        match self {
            InstallmentTermStatus::Unpaid => "UNPAID",
            InstallmentTermStatus::Paid => "PAID",
        }
    }

    pub fn from_str(s: &str) -> Self {
        match s.trim().to_uppercase().as_str() {
            "PAID" => InstallmentTermStatus::Paid,
            _ => InstallmentTermStatus::Unpaid,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum QuickIntent {
    Expense,
    Income,
    IOwe,
    OwedToMe,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum WaTone {
    Santai,
    Halus,
    Bercanda,
    ToThePoint,
    KonfirmasiBayar,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct WalletDto {
    pub id: String,
    pub name: String,
    pub wallet_type: WalletType,
    pub color_hex: String,
    pub initial_balance: i64,
    pub current_balance: i64,
    pub is_default: bool,
    pub created_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct TransactionDto {
    pub id: String,
    pub tx_type: TransactionType,
    pub amount: i64,
    pub wallet_id: String,
    pub wallet_name: String,
    pub to_wallet_id: Option<String>,
    pub to_wallet_name: Option<String>,
    pub category: String,
    pub title: String,
    pub note: String,
    pub occurred_at: i64,
    pub occurred_epoch_day: i64,
    pub is_debt_related: bool,
    pub linked_debt_id: Option<String>,
    pub linked_payment_id: Option<String>,
    pub receipt_image_path: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ContactDto {
    pub id: String,
    pub name: String,
    pub phone_number: String,
    pub avatar_color_hex: String,
    pub note: String,
    pub created_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct DebtDto {
    pub id: String,
    pub contact_id: String,
    pub contact_name: String,
    pub contact_phone: String,
    pub avatar_color_hex: String,
    pub direction: DebtDirection,
    pub original_amount: i64,
    pub remaining_amount: i64,
    pub title: String,
    pub category: String,
    pub note: String,
    pub created_at: i64,
    pub created_epoch_day: i64,
    pub due_date_epoch_day: Option<i64>,
    pub status: DebtStatus,
    pub receipt_image_path: Option<String>,
    pub settled_at: Option<i64>,
    pub settled_epoch_day: Option<i64>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PaymentRecordDto {
    pub id: String,
    pub debt_id: String,
    pub debt_title: String,
    pub amount: i64,
    pub paid_at: i64,
    pub paid_epoch_day: i64,
    pub method: PaymentMethod,
    pub note: String,
    pub receipt_image_path: Option<String>,
    pub offset_group_id: Option<String>,
    pub wallet_id: Option<String>,
    pub wallet_name: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ContactSummaryDto {
    pub id: String,
    pub name: String,
    pub phone_number: String,
    pub avatar_color_hex: String,
    pub note: String,
    pub total_i_owe: i64,
    pub total_owed_to_me: i64,
    pub net_balance: i64, // positive => contact owes user, negative => user owes contact
    pub mutual_offset_amount: i64,
    pub active_debt_count: i64,
    pub settled_debt_count: i64,
    pub nearest_due_epoch_day: Option<i64>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct TrustInsightDto {
    pub settled_count: i64,
    pub on_time_count: i64,
    pub on_time_rate_percent: i64,
    pub avg_days_to_settle: f64,
    pub label: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ContactDetailDto {
    pub summary: ContactSummaryDto,
    pub trust_insight: TrustInsightDto,
    pub active_debts: Vec<DebtDto>,
    pub settled_debts: Vec<DebtDto>,
    pub payments: Vec<PaymentRecordDto>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PaymentAccountDto {
    pub id: String,
    pub bank_name: String,
    pub account_number: String,
    pub account_holder: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct AppSettingsDto {
    pub payday_of_month: i32,
    pub reminder_enabled: bool,
    pub reminder_hour: i32,
    pub reminder_minute: i32,
    pub micro_debt_threshold: i64,
    pub privacy_blur_enabled: bool,
    pub theme_mode: String, // SYSTEM | LIGHT | DARK
    pub payment_accounts: Vec<PaymentAccountDto>,
    pub qris_image_path: Option<String>,
    pub on_time_streak: i32,
    #[serde(default)]
    pub biometric_lock_enabled: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct SmartNudgeDto {
    pub kind: String, // MUTUAL_OFFSET | MICRO_DEBT | PAYDAY
    pub title: String,
    pub subtitle: String,
    pub contact_id: Option<String>,
    pub amount: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct DashboardSummaryDto {
    pub total_liquid_cash: i64,
    pub total_active_i_owe: i64,
    pub total_active_owed_to_me: i64,
    pub safe_to_spend: i64,
    pub due_before_payday_i_owe: i64,
    pub next_payday_epoch_day: i64,
    pub monthly_income: i64,
    pub monthly_expense: i64,
    pub overdue_debts: Vec<DebtDto>,
    pub due_soon_debts: Vec<DebtDto>,
    pub active_debts: Vec<DebtDto>,
    pub recent_settled_debts: Vec<DebtDto>,
    pub recent_transactions: Vec<TransactionDto>,
    pub mutual_offset_count: i64,
    pub active_installment_count: i64,
    pub urgent_installment_count: i64,
    pub monthly_installment_due: i64,
    pub due_before_payday_installments: i64,
    pub total_remaining_installments: i64,
    pub total_original_installments: i64,
    pub next_installment_due_epoch_day: Option<i64>,
    pub active_recurring_count: i64,
    pub urgent_recurring_count: i64,
    pub monthly_recurring_due: i64,
    pub due_before_payday_recurring: i64,
    pub total_monthly_recurring: i64,
    pub nudges: Vec<SmartNudgeDto>,
    pub settings: AppSettingsDto,
    pub wallets: Vec<WalletDto>,
    pub contacts: Vec<ContactSummaryDto>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct InstallmentTermDto {
    pub id: String,
    pub installment_id: String,
    pub term_number: i32,
    pub due_epoch_day: i64,
    pub amount: i64,
    pub status: InstallmentTermStatus,
    pub paid_at: Option<i64>,
    pub paid_epoch_day: Option<i64>,
    pub paid_amount: Option<i64>,
    pub wallet_id: Option<String>,
    pub wallet_name: Option<String>,
    pub linked_transaction_id: Option<String>,
    pub note: String,
    pub receipt_image_path: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct InstallmentPlanDto {
    pub id: String,
    pub provider_id: String,
    pub provider_name: String,
    pub title: String,
    pub total_amount: i64,
    pub monthly_amount: i64,
    pub tenor_months: i32,
    pub due_day_of_month: i32,
    pub start_year: i32,
    pub start_month: u32,
    pub note: String,
    pub status: InstallmentStatus,
    pub created_at: i64,
    pub completed_at: Option<i64>,
    pub paid_count: i32,
    pub remaining_count: i32,
    pub paid_amount: i64,
    pub remaining_amount: i64,
    pub next_unpaid_term_id: Option<String>,
    pub next_unpaid_term_number: Option<i32>,
    pub next_due_epoch_day: Option<i64>,
    pub next_due_amount: Option<i64>,
    pub overdue_count: i32,
    pub terms: Vec<InstallmentTermDto>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct InstallmentProviderSummaryDto {
    pub provider_id: String,
    pub provider_name: String,
    pub active_count: i64,
    pub due_this_month_amount: i64,
    pub remaining_amount: i64,
    pub next_due_epoch_day: Option<i64>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct InstallmentScheduleItemDto {
    pub term_id: String,
    pub installment_id: String,
    pub provider_id: String,
    pub provider_name: String,
    pub title: String,
    pub term_number: i32,
    pub tenor_months: i32,
    pub due_epoch_day: i64,
    pub amount: i64,
    pub is_overdue: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct InstallmentMonthlyScheduleDto {
    pub year: i32,
    pub month: u32,
    pub total_amount: i64,
    pub term_count: i64,
    pub items: Vec<InstallmentScheduleItemDto>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct InstallmentsSummaryDto {
    pub year: i32,
    pub month: u32,
    pub total_remaining_amount: i64,
    pub total_original_amount: i64,
    pub total_paid_amount: i64,
    pub due_this_month_amount: i64,
    pub overdue_count: i64,
    pub due_soon_count: i64,
    pub active_count: i64,
    pub completed_count: i64,
    pub providers: Vec<InstallmentProviderSummaryDto>,
    pub active_plans: Vec<InstallmentPlanDto>,
    pub completed_plans: Vec<InstallmentPlanDto>,
    pub monthly_schedule: Vec<InstallmentMonthlyScheduleDto>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CategoryBreakdownDto {
    pub category: String,
    pub amount: i64,
    pub percent: f64,
    pub count: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CashflowSummaryDto {
    pub year: i32,
    pub month: u32,
    pub total_liquid_cash: i64,
    pub monthly_income: i64,
    pub monthly_expense: i64,
    pub monthly_net: i64,
    pub debt_inflow: i64,
    pub debt_outflow: i64,
    pub wallets: Vec<WalletDto>,
    pub expense_by_category: Vec<CategoryBreakdownDto>,
    pub budgets: Vec<CategoryBudgetStatusDto>,
    pub transactions: Vec<TransactionDto>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CategoryBudgetStatusDto {
    pub category: String,
    pub monthly_limit: i64,
    pub spent_amount: i64,
    pub remaining_amount: i64,
    pub percent_used: f64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct RecurringBillDto {
    pub id: String,
    pub service_id: String,
    pub title: String,
    pub category: String,
    pub amount: i64,
    pub due_day_of_month: i32,
    pub wallet_id: Option<String>,
    pub wallet_name: Option<String>,
    pub note: String,
    pub is_active: bool,
    pub created_at: i64,
    pub due_epoch_day_this_month: i64,
    pub is_paid_this_month: bool,
    pub paid_epoch_day_this_month: Option<i64>,
    pub paid_amount_this_month: Option<i64>,
    pub is_overdue: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct RecurringBillsSummaryDto {
    pub year: i32,
    pub month: u32,
    pub active_count: i64,
    pub paid_count_this_month: i64,
    pub unpaid_count_this_month: i64,
    pub total_monthly_amount: i64,
    pub unpaid_this_month_amount: i64,
    pub bills: Vec<RecurringBillDto>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ParsedQuickInputDto {
    pub raw_text: String,
    pub intent: QuickIntent,
    pub amount: Option<i64>,
    pub contact_name: Option<String>,
    pub matched_contact_id: Option<String>,
    pub wallet_id: Option<String>,
    pub wallet_name: Option<String>,
    pub category: String,
    pub title: String,
    pub due_date_epoch_day: Option<i64>,
    pub due_date_label: Option<String>,
    pub confidence: f32,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct OffsetAllocationDto {
    pub debt_id: String,
    pub debt_title: String,
    pub direction: DebtDirection,
    pub applied_amount: i64,
    pub remaining_after: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct MutualOffsetCandidateDto {
    pub contact_id: String,
    pub contact_name: String,
    pub avatar_color_hex: String,
    pub total_i_owe: i64,
    pub total_owed_to_me: i64,
    pub offset_amount: i64,
    pub net_after_direction: String, // SETTLED | I_OWE | OWED_TO_ME
    pub net_after_amount: i64,
    pub allocations: Vec<OffsetAllocationDto>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct MutualOffsetResultDto {
    pub offset_group_id: String,
    pub contact_id: String,
    pub contact_name: String,
    pub offset_amount: i64,
    pub allocations: Vec<OffsetAllocationDto>,
    pub net_after_direction: String,
    pub net_after_amount: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct GroupDebtInput {
    pub from: String,
    pub to: String,
    pub amount: i64,
    #[serde(default)]
    pub label: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct GroupTransferDto {
    pub from: String,
    pub to: String,
    pub amount: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct GroupSimplifyResultDto {
    pub original_transaction_count: usize,
    pub simplified_transfer_count: usize,
    pub transfers: Vec<GroupTransferDto>,
    pub whatsapp_summary: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct WaItemInput {
    pub title: String,
    pub remaining_amount: i64,
    pub due_date_label: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct WaMessageRequest {
    pub contact_name: String,
    pub contact_phone: String,
    pub tone: WaTone,
    pub variation_index: usize,
    pub net_amount: i64,
    pub direction: DebtDirection,
    pub include_items: bool,
    pub include_accounts: bool,
    pub items: Vec<WaItemInput>,
    pub payment_accounts: Vec<PaymentAccountDto>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct WaMessageResponse {
    pub message: String,
    pub normalized_phone: String,
    pub tone: WaTone,
    pub variation_index: usize,
    pub variation_count: usize,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ReminderSnapshotDto {
    pub today_epoch_day: i64,
    pub is_payday: bool,
    pub overdue_count: i64,
    pub overdue_amount: i64,
    pub due_today_count: i64,
    pub due_today_amount: i64,
    pub due_tomorrow_count: i64,
    pub due_tomorrow_amount: i64,
    pub active_i_owe_count: i64,
    pub active_i_owe_amount: i64,
    pub reminder_enabled: bool,
    pub reminder_hour: i32,
    pub reminder_minute: i32,
    pub summary_title: String,
    pub summary_body: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupWalletRow {
    pub id: String,
    pub name: String,
    pub wallet_type: String,
    pub color_hex: String,
    pub initial_balance: i64,
    pub is_default: bool,
    pub created_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupContactRow {
    pub id: String,
    pub name: String,
    pub name_normalized: String,
    pub phone_number: String,
    pub avatar_color_hex: String,
    pub note: String,
    pub created_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupDebtRow {
    pub id: String,
    pub contact_id: String,
    pub direction: String,
    pub original_amount: i64,
    pub remaining_amount: i64,
    pub title: String,
    pub category: String,
    pub note: String,
    pub created_at: i64,
    pub created_epoch_day: i64,
    pub due_date_epoch_day: Option<i64>,
    pub status: String,
    pub receipt_image_path: Option<String>,
    pub settled_at: Option<i64>,
    pub settled_epoch_day: Option<i64>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupPaymentRow {
    pub id: String,
    pub debt_id: String,
    pub amount: i64,
    pub paid_at: i64,
    pub paid_epoch_day: i64,
    pub method: String,
    pub note: String,
    pub receipt_image_path: Option<String>,
    pub offset_group_id: Option<String>,
    pub wallet_id: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupTransactionRow {
    pub id: String,
    pub tx_type: String,
    pub amount: i64,
    pub wallet_id: String,
    pub to_wallet_id: Option<String>,
    pub category: String,
    pub title: String,
    pub note: String,
    pub occurred_at: i64,
    pub occurred_epoch_day: i64,
    pub is_debt_related: bool,
    pub linked_debt_id: Option<String>,
    pub linked_payment_id: Option<String>,
    pub receipt_image_path: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupInstallmentRow {
    pub id: String,
    pub provider_id: String,
    pub provider_name: String,
    pub title: String,
    pub total_amount: i64,
    pub monthly_amount: i64,
    pub tenor_months: i32,
    pub due_day_of_month: i32,
    pub start_year: i32,
    pub start_month: u32,
    pub note: String,
    pub status: String,
    pub created_at: i64,
    pub completed_at: Option<i64>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupInstallmentTermRow {
    pub id: String,
    pub installment_id: String,
    pub term_number: i32,
    pub due_epoch_day: i64,
    pub amount: i64,
    pub status: String,
    pub paid_at: Option<i64>,
    pub paid_epoch_day: Option<i64>,
    pub paid_amount: Option<i64>,
    pub wallet_id: Option<String>,
    pub linked_transaction_id: Option<String>,
    pub note: String,
    pub receipt_image_path: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupRecurringBillRow {
    pub id: String,
    pub service_id: String,
    pub title: String,
    pub category: String,
    pub amount: i64,
    pub due_day_of_month: i32,
    pub wallet_id: Option<String>,
    pub note: String,
    pub is_active: bool,
    pub created_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupRecurringBillPaymentRow {
    pub id: String,
    pub bill_id: String,
    pub year: i32,
    pub month: u32,
    pub paid_amount: i64,
    pub paid_at: i64,
    pub paid_epoch_day: i64,
    pub wallet_id: Option<String>,
    pub linked_transaction_id: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupCategoryBudgetRow {
    pub category: String,
    pub monthly_limit: i64,
    pub updated_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct BackupPayload {
    pub app: String,
    pub schema_version: i32,
    pub exported_at: i64,
    pub settings: AppSettingsDto,
    pub wallets: Vec<BackupWalletRow>,
    pub contacts: Vec<BackupContactRow>,
    pub debts: Vec<BackupDebtRow>,
    pub payments: Vec<BackupPaymentRow>,
    pub transactions: Vec<BackupTransactionRow>,
    #[serde(default)]
    pub installments: Vec<BackupInstallmentRow>,
    #[serde(default)]
    pub installment_terms: Vec<BackupInstallmentTermRow>,
    #[serde(default)]
    pub recurring_bills: Vec<BackupRecurringBillRow>,
    #[serde(default)]
    pub recurring_bill_payments: Vec<BackupRecurringBillPaymentRow>,
    #[serde(default)]
    pub category_budgets: Vec<BackupCategoryBudgetRow>,
}
