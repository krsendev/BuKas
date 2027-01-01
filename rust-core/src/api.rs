use serde::{Deserialize, Serialize};

use crate::db::BukasDb;
use crate::error::Result;
use crate::models::*;
use crate::netting::simplify_group_debts;
use crate::parser::parse_natural_input;
use crate::whatsapp::generate_wa_message;

#[derive(Debug, Deserialize)]
#[serde(tag = "action", content = "payload", rename_all = "snake_case")]
pub enum ApiRequest {
    GetDashboard {
        #[serde(rename = "todayEpochDay")]
        today_epoch_day: i64,
        year: i32,
        month: u32,
    },
    GetCashflow {
        year: i32,
        month: u32,
        #[serde(rename = "walletFilter")]
        wallet_filter: Option<String>,
        #[serde(rename = "typeFilter")]
        type_filter: Option<String>,
    },
    ListWallets,
    CreateWallet {
        name: String,
        #[serde(rename = "walletType")]
        wallet_type: WalletType,
        #[serde(rename = "colorHex")]
        color_hex: String,
        #[serde(rename = "initialBalance")]
        initial_balance: i64,
        #[serde(rename = "isDefault")]
        is_default: bool,
    },
    UpdateWallet {
        id: String,
        name: String,
        #[serde(rename = "walletType")]
        wallet_type: WalletType,
        #[serde(rename = "colorHex")]
        color_hex: String,
        #[serde(rename = "initialBalance")]
        initial_balance: i64,
        #[serde(rename = "isDefault")]
        is_default: bool,
    },
    DeleteWallet {
        id: String,
    },
    CreateTransaction {
        #[serde(rename = "txType")]
        tx_type: TransactionType,
        amount: i64,
        #[serde(rename = "walletId")]
        wallet_id: Option<String>,
        #[serde(rename = "toWalletId")]
        to_wallet_id: Option<String>,
        category: String,
        title: String,
        note: String,
        #[serde(rename = "occurredEpochDay")]
        occurred_epoch_day: i64,
        #[serde(rename = "receiptImagePath")]
        receipt_image_path: Option<String>,
    },
    DeleteTransaction {
        id: String,
    },
    UpdateTransactionDate {
        id: String,
        #[serde(rename = "occurredEpochDay")]
        occurred_epoch_day: i64,
    },
    CreateDebt {
        #[serde(rename = "contactName")]
        contact_name: String,
        #[serde(rename = "contactPhone")]
        contact_phone: String,
        direction: DebtDirection,
        amount: i64,
        title: String,
        category: String,
        note: String,
        #[serde(rename = "createdEpochDay")]
        created_epoch_day: i64,
        #[serde(rename = "dueDateEpochDay")]
        due_date_epoch_day: Option<i64>,
        #[serde(rename = "receiptImagePath")]
        receipt_image_path: Option<String>,
        #[serde(rename = "affectWallet")]
        affect_wallet: bool,
        #[serde(rename = "walletId")]
        wallet_id: Option<String>,
        #[serde(rename = "splitSelfAmount", default)]
        split_self_amount: i64,
    },
    DeleteDebt {
        id: String,
    },
    RecordPayment {
        #[serde(rename = "debtId")]
        debt_id: String,
        amount: i64,
        #[serde(rename = "paidEpochDay")]
        paid_epoch_day: i64,
        note: String,
        #[serde(rename = "receiptImagePath")]
        receipt_image_path: Option<String>,
        #[serde(rename = "affectWallet")]
        affect_wallet: bool,
        #[serde(rename = "walletId")]
        wallet_id: Option<String>,
    },
    ListContacts,
    GetContactDetail {
        #[serde(rename = "contactId")]
        contact_id: String,
    },
    UpdateContact {
        id: String,
        name: String,
        #[serde(rename = "phoneNumber")]
        phone_number: String,
        note: String,
    },
    ListMutualOffsets,
    ExecuteMutualOffset {
        #[serde(rename = "contactId")]
        contact_id: String,
        #[serde(rename = "todayEpochDay")]
        today_epoch_day: i64,
    },
    SimplifyGroup {
        entries: Vec<GroupDebtInput>,
    },
    ParseQuickInput {
        #[serde(rename = "rawText")]
        raw_text: String,
        #[serde(rename = "todayEpochDay")]
        today_epoch_day: i64,
    },
    GenerateWaMessage(WaMessageRequest),
    GetSettings,
    UpdateSettings(AppSettingsDto),
    SetPrivacyBlur {
        enabled: bool,
    },
    GetReminderSnapshot {
        #[serde(rename = "todayEpochDay")]
        today_epoch_day: i64,
    },
    ExportBackupJson,
    ImportBackupJson {
        json: String,
    },
    LoadSampleData {
        #[serde(rename = "todayEpochDay")]
        today_epoch_day: i64,
    },
    GetInstallmentsSummary {
        #[serde(rename = "todayEpochDay")]
        today_epoch_day: i64,
        year: i32,
        month: u32,
        #[serde(rename = "providerFilter")]
        provider_filter: Option<String>,
    },
    GetInstallmentDetail {
        id: String,
        #[serde(rename = "todayEpochDay")]
        today_epoch_day: i64,
    },
    CreateInstallment {
        #[serde(rename = "providerId")]
        provider_id: String,
        #[serde(rename = "providerName")]
        provider_name: String,
        title: String,
        #[serde(rename = "totalAmount")]
        total_amount: i64,
        #[serde(rename = "monthlyAmount")]
        monthly_amount: i64,
        #[serde(rename = "tenorMonths")]
        tenor_months: i32,
        #[serde(rename = "dueDayOfMonth")]
        due_day_of_month: i32,
        #[serde(rename = "firstUnpaidYear")]
        first_unpaid_year: i32,
        #[serde(rename = "firstUnpaidMonth")]
        first_unpaid_month: u32,
        #[serde(rename = "alreadyPaidCount", default)]
        already_paid_count: i32,
        #[serde(default)]
        note: String,
    },
    UpdateInstallment {
        id: String,
        #[serde(rename = "providerId")]
        provider_id: String,
        #[serde(rename = "providerName")]
        provider_name: String,
        title: String,
        #[serde(rename = "dueDayOfMonth")]
        due_day_of_month: i32,
        #[serde(default)]
        note: String,
    },
    PayInstallmentTerm {
        #[serde(rename = "termId")]
        term_id: String,
        #[serde(rename = "paidAmount")]
        paid_amount: i64,
        #[serde(rename = "paidEpochDay")]
        paid_epoch_day: i64,
        #[serde(rename = "affectWallet")]
        affect_wallet: bool,
        #[serde(rename = "walletId")]
        wallet_id: Option<String>,
        #[serde(default)]
        note: String,
        #[serde(rename = "receiptImagePath")]
        receipt_image_path: Option<String>,
    },
    PayAllInstallmentTerms {
        #[serde(rename = "installmentId")]
        installment_id: String,
        #[serde(rename = "paidEpochDay")]
        paid_epoch_day: i64,
        #[serde(rename = "affectWallet")]
        affect_wallet: bool,
        #[serde(rename = "walletId")]
        wallet_id: Option<String>,
        #[serde(default)]
        note: String,
        #[serde(rename = "receiptImagePath")]
        receipt_image_path: Option<String>,
    },
    UnpayInstallmentTerm {
        #[serde(rename = "termId")]
        term_id: String,
    },
    DeleteInstallment {
        id: String,
    },
    GetRecurringBills {
        #[serde(rename = "todayEpochDay")]
        today_epoch_day: i64,
        year: i32,
        month: u32,
    },
    CreateRecurringBill {
        #[serde(rename = "serviceId")]
        service_id: String,
        title: String,
        category: String,
        amount: i64,
        #[serde(rename = "dueDayOfMonth")]
        due_day_of_month: i32,
        #[serde(rename = "walletId")]
        wallet_id: Option<String>,
        #[serde(default)]
        note: String,
    },
    UpdateRecurringBill {
        id: String,
        #[serde(rename = "serviceId")]
        service_id: String,
        title: String,
        category: String,
        amount: i64,
        #[serde(rename = "dueDayOfMonth")]
        due_day_of_month: i32,
        #[serde(rename = "walletId")]
        wallet_id: Option<String>,
        #[serde(default)]
        note: String,
        #[serde(rename = "isActive", default = "default_true")]
        is_active: bool,
    },
    PayRecurringBill {
        #[serde(rename = "billId")]
        bill_id: String,
        year: i32,
        month: u32,
        #[serde(rename = "paidAmount")]
        paid_amount: i64,
        #[serde(rename = "paidEpochDay")]
        paid_epoch_day: i64,
        #[serde(rename = "affectWallet")]
        affect_wallet: bool,
        #[serde(rename = "walletId")]
        wallet_id: Option<String>,
        #[serde(default)]
        note: String,
    },
    UnpayRecurringBill {
        #[serde(rename = "billId")]
        bill_id: String,
        year: i32,
        month: u32,
    },
    DeleteRecurringBill {
        id: String,
    },
    SetCategoryBudget {
        category: String,
        #[serde(rename = "monthlyLimit")]
        monthly_limit: i64,
    },
    DeleteCategoryBudget {
        category: String,
    },
}

fn default_true() -> bool {
    true
}

#[derive(Serialize)]
struct ApiResponse<T: Serialize> {
    ok: bool,
    #[serde(skip_serializing_if = "Option::is_none")]
    data: Option<T>,
    #[serde(skip_serializing_if = "Option::is_none")]
    error: Option<String>,
}

fn ok_json<T: Serialize>(data: T) -> String {
    serde_json::to_string(&ApiResponse {
        ok: true,
        data: Some(data),
        error: None,
    })
    .unwrap_or_else(|e| err_json(&e.to_string()))
}

fn err_json(msg: &str) -> String {
    serde_json::to_string(&ApiResponse::<()> {
        ok: false,
        data: None,
        error: Some(msg.to_string()),
    })
    .unwrap_or_else(|_| r#"{"ok":false,"error":"Serialization failure"}"#.to_string())
}

pub fn dispatch(db: &mut BukasDb, req_json: &str) -> String {
    match dispatch_inner(db, req_json) {
        Ok(s) => s,
        Err(e) => err_json(&e.to_string()),
    }
}

fn dispatch_inner(db: &mut BukasDb, req_json: &str) -> Result<String> {
    let req: ApiRequest = serde_json::from_str(req_json)?;
    let out = match req {
        ApiRequest::GetDashboard { today_epoch_day, year, month } => {
            ok_json(db.get_dashboard_summary(today_epoch_day, year, month)?)
        }
        ApiRequest::GetCashflow { year, month, wallet_filter, type_filter } => ok_json(
            db.get_cashflow_summary(
                year,
                month,
                wallet_filter.as_deref(),
                type_filter.as_deref(),
            )?,
        ),
        ApiRequest::ListWallets => ok_json(db.list_wallets()?),
        ApiRequest::CreateWallet { name, wallet_type, color_hex, initial_balance, is_default } => {
            ok_json(db.create_wallet(&name, wallet_type, &color_hex, initial_balance, is_default)?)
        }
        ApiRequest::UpdateWallet { id, name, wallet_type, color_hex, initial_balance, is_default } => {
            ok_json(db.update_wallet(&id, &name, wallet_type, &color_hex, initial_balance, is_default)?)
        }
        ApiRequest::DeleteWallet { id } => {
            db.delete_wallet(&id)?;
            ok_json(serde_json::json!({ "deleted": true }))
        }
        ApiRequest::CreateTransaction {
            tx_type,
            amount,
            wallet_id,
            to_wallet_id,
            category,
            title,
            note,
            occurred_epoch_day,
            receipt_image_path,
        } => {
            let id = db.create_transaction(
                tx_type,
                amount,
                wallet_id.as_deref(),
                to_wallet_id.as_deref(),
                &category,
                &title,
                &note,
                occurred_epoch_day,
                receipt_image_path.as_deref(),
            )?;
            ok_json(serde_json::json!({ "id": id }))
        }
        ApiRequest::DeleteTransaction { id } => {
            db.delete_transaction(&id)?;
            ok_json(serde_json::json!({ "deleted": true }))
        }
        ApiRequest::UpdateTransactionDate { id, occurred_epoch_day } => {
            db.update_transaction_date(&id, occurred_epoch_day)?;
            ok_json(serde_json::json!({ "updated": true }))
        }
        ApiRequest::CreateDebt {
            contact_name,
            contact_phone,
            direction,
            amount,
            title,
            category,
            note,
            created_epoch_day,
            due_date_epoch_day,
            receipt_image_path,
            affect_wallet,
            wallet_id,
            split_self_amount,
        } => {
            let id = db.create_debt(
                &contact_name,
                &contact_phone,
                direction,
                amount,
                &title,
                &category,
                &note,
                created_epoch_day,
                due_date_epoch_day,
                receipt_image_path.as_deref(),
                affect_wallet,
                wallet_id.as_deref(),
                split_self_amount,
            )?;
            ok_json(serde_json::json!({ "id": id }))
        }
        ApiRequest::DeleteDebt { id } => {
            db.delete_debt(&id)?;
            ok_json(serde_json::json!({ "deleted": true }))
        }
        ApiRequest::RecordPayment {
            debt_id,
            amount,
            paid_epoch_day,
            note,
            receipt_image_path,
            affect_wallet,
            wallet_id,
        } => {
            db.record_payment(
                &debt_id,
                amount,
                paid_epoch_day,
                &note,
                receipt_image_path.as_deref(),
                affect_wallet,
                wallet_id.as_deref(),
            )?;
            ok_json(serde_json::json!({ "recorded": true }))
        }
        ApiRequest::ListContacts => ok_json(db.get_contacts_summary()?),
        ApiRequest::GetContactDetail { contact_id } => ok_json(db.get_contact_detail(&contact_id)?),
        ApiRequest::UpdateContact { id, name, phone_number, note } => {
            db.update_contact(&id, &name, &phone_number, &note)?;
            ok_json(serde_json::json!({ "updated": true }))
        }
        ApiRequest::ListMutualOffsets => ok_json(db.list_mutual_offset_candidates()?),
        ApiRequest::ExecuteMutualOffset { contact_id, today_epoch_day } => {
            ok_json(db.execute_mutual_offset(&contact_id, today_epoch_day)?)
        }
        ApiRequest::SimplifyGroup { entries } => ok_json(simplify_group_debts(&entries)),
        ApiRequest::ParseQuickInput { raw_text, today_epoch_day } => {
            let contacts = db.list_contacts()?;
            let wallets = db.list_wallets()?;
            let settings = db.get_settings()?;
            ok_json(parse_natural_input(
                &raw_text,
                &contacts,
                &wallets,
                settings.payday_of_month,
                today_epoch_day,
            ))
        }
        ApiRequest::GenerateWaMessage(req) => ok_json(generate_wa_message(&req)),
        ApiRequest::GetSettings => ok_json(db.get_settings()?),
        ApiRequest::UpdateSettings(settings) => ok_json(db.update_settings(&settings)?),
        ApiRequest::SetPrivacyBlur { enabled } => ok_json(db.set_privacy_blur(enabled)?),
        ApiRequest::GetReminderSnapshot { today_epoch_day } => {
            ok_json(db.get_reminder_snapshot(today_epoch_day)?)
        }
        ApiRequest::ExportBackupJson => {
            let json = db.export_backup_json()?;
            ok_json(serde_json::json!({ "json": json }))
        }
        ApiRequest::ImportBackupJson { json } => {
            let counts = db.import_backup_json(&json)?;
            ok_json(counts)
        }
        ApiRequest::LoadSampleData { today_epoch_day } => {
            db.load_sample_data(today_epoch_day)?;
            ok_json(serde_json::json!({ "loaded": true }))
        }
        ApiRequest::GetInstallmentsSummary { today_epoch_day, year, month, provider_filter } => {
            ok_json(db.get_installments_summary(
                today_epoch_day,
                year,
                month,
                provider_filter.as_deref(),
            )?)
        }
        ApiRequest::GetInstallmentDetail { id, today_epoch_day } => {
            ok_json(db.get_installment_detail(&id, today_epoch_day)?)
        }
        ApiRequest::CreateInstallment {
            provider_id,
            provider_name,
            title,
            total_amount,
            monthly_amount,
            tenor_months,
            due_day_of_month,
            first_unpaid_year,
            first_unpaid_month,
            already_paid_count,
            note,
        } => {
            let id = db.create_installment(
                &provider_id,
                &provider_name,
                &title,
                total_amount,
                monthly_amount,
                tenor_months,
                due_day_of_month,
                first_unpaid_year,
                first_unpaid_month,
                already_paid_count,
                &note,
            )?;
            ok_json(serde_json::json!({ "id": id }))
        }
        ApiRequest::UpdateInstallment { id, provider_id, provider_name, title, due_day_of_month, note } => {
            db.update_installment(&id, &provider_id, &provider_name, &title, due_day_of_month, &note)?;
            ok_json(serde_json::json!({ "updated": true }))
        }
        ApiRequest::PayInstallmentTerm {
            term_id,
            paid_amount,
            paid_epoch_day,
            affect_wallet,
            wallet_id,
            note,
            receipt_image_path,
        } => {
            db.pay_installment_term(
                &term_id,
                paid_amount,
                paid_epoch_day,
                affect_wallet,
                wallet_id.as_deref(),
                &note,
                receipt_image_path.as_deref(),
            )?;
            ok_json(serde_json::json!({ "paid": true }))
        }
        ApiRequest::PayAllInstallmentTerms {
            installment_id,
            paid_epoch_day,
            affect_wallet,
            wallet_id,
            note,
            receipt_image_path,
        } => {
            db.pay_all_installment_terms(
                &installment_id,
                paid_epoch_day,
                affect_wallet,
                wallet_id.as_deref(),
                &note,
                receipt_image_path.as_deref(),
            )?;
            ok_json(serde_json::json!({ "paidAll": true }))
        }
        ApiRequest::UnpayInstallmentTerm { term_id } => {
            db.unpay_installment_term(&term_id)?;
            ok_json(serde_json::json!({ "reverted": true }))
        }
        ApiRequest::DeleteInstallment { id } => {
            db.delete_installment(&id)?;
            ok_json(serde_json::json!({ "deleted": true }))
        }
        ApiRequest::GetRecurringBills { today_epoch_day, year, month } => {
            ok_json(db.list_recurring_bills(today_epoch_day, year, month)?)
        }
        ApiRequest::CreateRecurringBill { service_id, title, category, amount, due_day_of_month, wallet_id, note } => {
            let id = db.create_recurring_bill(
                &service_id,
                &title,
                &category,
                amount,
                due_day_of_month,
                wallet_id.as_deref(),
                &note,
            )?;
            ok_json(serde_json::json!({ "id": id }))
        }
        ApiRequest::UpdateRecurringBill { id, service_id, title, category, amount, due_day_of_month, wallet_id, note, is_active } => {
            db.update_recurring_bill(
                &id,
                &service_id,
                &title,
                &category,
                amount,
                due_day_of_month,
                wallet_id.as_deref(),
                &note,
                is_active,
            )?;
            ok_json(serde_json::json!({ "updated": true }))
        }
        ApiRequest::PayRecurringBill { bill_id, year, month, paid_amount, paid_epoch_day, affect_wallet, wallet_id, note } => {
            db.pay_recurring_bill(
                &bill_id,
                year,
                month,
                paid_amount,
                paid_epoch_day,
                affect_wallet,
                wallet_id.as_deref(),
                &note,
            )?;
            ok_json(serde_json::json!({ "paid": true }))
        }
        ApiRequest::UnpayRecurringBill { bill_id, year, month } => {
            db.unpay_recurring_bill(&bill_id, year, month)?;
            ok_json(serde_json::json!({ "reverted": true }))
        }
        ApiRequest::DeleteRecurringBill { id } => {
            db.delete_recurring_bill(&id)?;
            ok_json(serde_json::json!({ "deleted": true }))
        }
        ApiRequest::SetCategoryBudget { category, monthly_limit } => {
            db.set_category_budget(&category, monthly_limit)?;
            ok_json(serde_json::json!({ "saved": true }))
        }
        ApiRequest::DeleteCategoryBudget { category } => {
            db.delete_category_budget(&category)?;
            ok_json(serde_json::json!({ "deleted": true }))
        }
    };
    Ok(out)
}
