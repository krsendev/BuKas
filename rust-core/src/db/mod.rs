pub mod schema;

use std::collections::BTreeMap;

use chrono::{Datelike, Utc};
use rusqlite::{params, Connection, OptionalExtension};
use uuid::Uuid;

use crate::error::{BukasError, Result};
use crate::formatting::{
    add_months_ym, due_epoch_day_for_ym, epoch_day_to_date, format_rupiah, is_payday,
    month_epoch_day_range, next_payday_epoch_day, normalize_name, pick_avatar_color,
    title_case_name,
};
use crate::models::*;
use crate::netting::plan_mutual_offset;

const MAX_BACKUP_JSON_BYTES: usize = 10 * 1024 * 1024;
const MAX_BACKUP_ROWS_PER_TABLE: usize = 50_000;

pub struct BukasDb {
    conn: Connection,
}

impl BukasDb {
    pub fn open(path: &str) -> Result<Self> {
        if let Some(parent) = std::path::Path::new(path).parent() {
            if !parent.as_os_str().is_empty() {
                let _ = std::fs::create_dir_all(parent);
            }
        }
        let conn = Connection::open(path)?;
        schema::migrate(&conn)?;
        let db = Self { conn };
        db.seed_defaults_if_empty()?;
        Ok(db)
    }

    pub fn open_in_memory() -> Result<Self> {
        let conn = Connection::open_in_memory()?;
        schema::migrate(&conn)?;
        let db = Self { conn };
        db.seed_defaults_if_empty()?;
        Ok(db)
    }

    fn now_ms() -> i64 {
        Utc::now().timestamp_millis()
    }

    fn new_id() -> String {
        Uuid::new_v4().to_string()
    }

    fn seed_defaults_if_empty(&self) -> Result<()> {
        let wallet_count: i64 =
            self.conn
                .query_row("SELECT COUNT(*) FROM wallets", [], |row| row.get(0))?;
        if wallet_count == 0 {
            let now = Self::now_ms();
            let defaults = [
                ("wallet_cash", "Tunai", "CASH", "#0F6B54", 0i64, 1i64),
                ("wallet_bank", "Bank", "BANK", "#2F5D8C", 0i64, 0i64),
                ("wallet_ewallet", "E-Wallet", "EWALLET", "#C98212", 0i64, 0i64),
            ];
            for (id, name, wtype, color, init_bal, is_def) in defaults {
                self.conn.execute(
                    "INSERT INTO wallets (id, name, wallet_type, color_hex, initial_balance, is_default, created_at)
                     VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)",
                    params![id, name, wtype, color, init_bal, is_def, now],
                )?;
            }
        }

        let default_settings = [
            ("payday_of_month", "25"),
            ("reminder_enabled", "true"),
            ("reminder_hour", "8"),
            ("reminder_minute", "0"),
            ("micro_debt_threshold", "100000"),
            ("privacy_blur_enabled", "false"),
            ("theme_mode", "SYSTEM"),
            ("payment_accounts_json", "[]"),
            ("qris_image_path", ""),
            ("on_time_streak", "0"),
            ("biometric_lock_enabled", "false"),
        ];
        for (k, v) in default_settings {
            self.conn.execute(
                "INSERT OR IGNORE INTO app_settings (key, value) VALUES (?1, ?2)",
                params![k, v],
            )?;
        }
        Ok(())
    }

    fn get_setting(&self, key: &str, default_val: &str) -> Result<String> {
        let val: Option<String> = self
            .conn
            .query_row("SELECT value FROM app_settings WHERE key = ?1", params![key], |row| {
                row.get(0)
            })
            .optional()?;
        Ok(val.unwrap_or_else(|| default_val.to_string()))
    }

    fn set_setting(&self, key: &str, value: &str) -> Result<()> {
        self.conn.execute(
            "INSERT INTO app_settings (key, value) VALUES (?1, ?2)
             ON CONFLICT(key) DO UPDATE SET value = excluded.value",
            params![key, value],
        )?;
        Ok(())
    }

    pub fn get_settings(&self) -> Result<AppSettingsDto> {
        let accounts_json = self.get_setting("payment_accounts_json", "[]")?;
        let payment_accounts: Vec<PaymentAccountDto> =
            serde_json::from_str(&accounts_json).unwrap_or_default();
        let qris_raw = self.get_setting("qris_image_path", "")?;
        let qris_image_path = if qris_raw.trim().is_empty() {
            None
        } else {
            Some(qris_raw)
        };
        Ok(AppSettingsDto {
            payday_of_month: self.get_setting("payday_of_month", "25")?.parse().unwrap_or(25),
            reminder_enabled: self.get_setting("reminder_enabled", "true")? == "true",
            reminder_hour: self.get_setting("reminder_hour", "8")?.parse().unwrap_or(8),
            reminder_minute: self.get_setting("reminder_minute", "0")?.parse().unwrap_or(0),
            micro_debt_threshold: self
                .get_setting("micro_debt_threshold", "100000")?
                .parse()
                .unwrap_or(100_000),
            privacy_blur_enabled: self.get_setting("privacy_blur_enabled", "false")? == "true",
            theme_mode: self.get_setting("theme_mode", "SYSTEM")?,
            payment_accounts,
            qris_image_path,
            on_time_streak: self.get_setting("on_time_streak", "0")?.parse().unwrap_or(0),
            biometric_lock_enabled: self.get_setting("biometric_lock_enabled", "false")? == "true",
        })
    }

    pub fn update_settings(&self, s: &AppSettingsDto) -> Result<AppSettingsDto> {
        let payday = s.payday_of_month.clamp(1, 31);
        let hour = s.reminder_hour.clamp(0, 23);
        let minute = s.reminder_minute.clamp(0, 59);
        let threshold = s.micro_debt_threshold.max(10_000);
        let theme = match s.theme_mode.as_str() {
            "LIGHT" | "DARK" | "SYSTEM" => s.theme_mode.as_str(),
            _ => "SYSTEM",
        };
        let accounts_json = serde_json::to_string(&s.payment_accounts)?;
        self.set_setting("payday_of_month", &payday.to_string())?;
        self.set_setting("reminder_enabled", if s.reminder_enabled { "true" } else { "false" })?;
        self.set_setting("reminder_hour", &hour.to_string())?;
        self.set_setting("reminder_minute", &minute.to_string())?;
        self.set_setting("micro_debt_threshold", &threshold.to_string())?;
        self.set_setting(
            "privacy_blur_enabled",
            if s.privacy_blur_enabled { "true" } else { "false" },
        )?;
        self.set_setting("theme_mode", theme)?;
        self.set_setting("payment_accounts_json", &accounts_json)?;
        self.set_setting(
            "qris_image_path",
            s.qris_image_path.as_deref().unwrap_or(""),
        )?;
        self.set_setting("on_time_streak", &s.on_time_streak.max(0).to_string())?;
        self.set_setting(
            "biometric_lock_enabled",
            if s.biometric_lock_enabled { "true" } else { "false" },
        )?;
        self.get_settings()
    }

    pub fn set_privacy_blur(&self, enabled: bool) -> Result<AppSettingsDto> {
        self.set_setting("privacy_blur_enabled", if enabled { "true" } else { "false" })?;
        self.get_settings()
    }

    pub fn list_wallets(&self) -> Result<Vec<WalletDto>> {
        let mut stmt = self.conn.prepare(
            "SELECT w.id, w.name, w.wallet_type, w.color_hex, w.initial_balance, w.is_default, w.created_at,
                    w.initial_balance
                    + COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.wallet_id = w.id AND t.tx_type = 'INCOME'), 0)
                    - COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.wallet_id = w.id AND t.tx_type = 'EXPENSE'), 0)
                    - COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.wallet_id = w.id AND t.tx_type = 'TRANSFER'), 0)
                    + COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.to_wallet_id = w.id AND t.tx_type = 'TRANSFER'), 0)
                    AS current_balance
             FROM wallets w
             ORDER BY w.is_default DESC, w.created_at ASC",
        )?;

        let rows = stmt.query_map([], |row| {
            let wtype: String = row.get(2)?;
            let is_def: i64 = row.get(5)?;
            Ok(WalletDto {
                id: row.get(0)?,
                name: row.get(1)?,
                wallet_type: WalletType::from_str(&wtype),
                color_hex: row.get(3)?,
                initial_balance: row.get(4)?,
                is_default: is_def != 0,
                created_at: row.get(6)?,
                current_balance: row.get(7)?,
            })
        })?;

        let mut list = Vec::new();
        for r in rows {
            list.push(r?);
        }
        Ok(list)
    }

    pub fn create_wallet(
        &mut self,
        name: &str,
        wallet_type: WalletType,
        color_hex: &str,
        initial_balance: i64,
        is_default: bool,
    ) -> Result<WalletDto> {
        let trimmed = name.trim();
        if trimmed.is_empty() {
            return Err(BukasError::Validation("Nama dompet wajib diisi".to_string()));
        }
        let id = Self::new_id();
        let now = Self::now_ms();
        let color = if color_hex.trim().is_empty() {
            pick_avatar_color(trimmed).to_string()
        } else {
            color_hex.trim().to_string()
        };

        let tx = self.conn.transaction()?;
        if is_default {
            tx.execute("UPDATE wallets SET is_default = 0", [])?;
        }
        tx.execute(
            "INSERT INTO wallets (id, name, wallet_type, color_hex, initial_balance, is_default, created_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)",
            params![id, trimmed, wallet_type.as_str(), color, initial_balance, if is_default { 1 } else { 0 }, now],
        )?;
        tx.commit()?;

        self.list_wallets()?
            .into_iter()
            .find(|w| w.id == id)
            .ok_or_else(|| BukasError::NotFound(id))
    }

    pub fn update_wallet(
        &mut self,
        id: &str,
        name: &str,
        wallet_type: WalletType,
        color_hex: &str,
        initial_balance: i64,
        is_default: bool,
    ) -> Result<WalletDto> {
        let trimmed = name.trim();
        if trimmed.is_empty() {
            return Err(BukasError::Validation("Nama dompet wajib diisi".to_string()));
        }
        let tx = self.conn.transaction()?;
        if is_default {
            tx.execute("UPDATE wallets SET is_default = 0", [])?;
        }
        let changed = tx.execute(
            "UPDATE wallets SET name = ?1, wallet_type = ?2, color_hex = ?3, initial_balance = ?4, is_default = ?5
             WHERE id = ?6",
            params![trimmed, wallet_type.as_str(), color_hex.trim(), initial_balance, if is_default { 1 } else { 0 }, id],
        )?;
        if changed == 0 {
            return Err(BukasError::NotFound("Dompet tidak ditemukan".to_string()));
        }
        tx.commit()?;

        self.list_wallets()?
            .into_iter()
            .find(|w| w.id == id)
            .ok_or_else(|| BukasError::NotFound(id.to_string()))
    }

    pub fn delete_wallet(&self, id: &str) -> Result<()> {
        let count: i64 =
            self.conn
                .query_row("SELECT COUNT(*) FROM wallets", [], |row| row.get(0))?;
        if count <= 1 {
            return Err(BukasError::Validation(
                "Minimal harus ada 1 dompet aktif".to_string(),
            ));
        }
        self.conn.execute("DELETE FROM wallets WHERE id = ?1", params![id])?;
        Ok(())
    }

    pub fn default_wallet_id(&self) -> Result<String> {
        let id: Option<String> = self
            .conn
            .query_row(
                "SELECT id FROM wallets ORDER BY is_default DESC, created_at ASC LIMIT 1",
                [],
                |row| row.get(0),
            )
            .optional()?;
        id.ok_or_else(|| BukasError::NotFound("Belum ada dompet".to_string()))
    }

    pub fn list_contacts(&self) -> Result<Vec<ContactDto>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, name, phone_number, avatar_color_hex, note, created_at
             FROM contacts ORDER BY name ASC",
        )?;
        let rows = stmt.query_map([], |row| {
            Ok(ContactDto {
                id: row.get(0)?,
                name: row.get(1)?,
                phone_number: row.get(2)?,
                avatar_color_hex: row.get(3)?,
                note: row.get(4)?,
                created_at: row.get(5)?,
            })
        })?;
        let mut list = Vec::new();
        for r in rows {
            list.push(r?);
        }
        Ok(list)
    }

    pub fn update_contact(
        &self,
        id: &str,
        name: &str,
        phone_number: &str,
        note: &str,
    ) -> Result<()> {
        let clean = name.trim();
        if clean.is_empty() {
            return Err(BukasError::Validation("Nama kontak wajib diisi".to_string()));
        }
        let norm = normalize_name(clean);
        let changed = self.conn.execute(
            "UPDATE contacts SET name = ?1, name_normalized = ?2, phone_number = ?3, note = ?4 WHERE id = ?5",
            params![clean, norm, phone_number.trim(), note.trim(), id],
        )?;
        if changed == 0 {
            return Err(BukasError::NotFound("Kontak tidak ditemukan".to_string()));
        }
        Ok(())
    }

    fn find_or_create_contact_tx(
        tx: &rusqlite::Transaction<'_>,
        name: &str,
        phone: &str,
    ) -> Result<String> {
        let display = title_case_name(name);
        let norm = normalize_name(&display);
        if norm.is_empty() {
            return Err(BukasError::Validation("Nama kontak wajib diisi".to_string()));
        }
        let existing: Option<(String, String)> = tx
            .query_row(
                "SELECT id, phone_number FROM contacts WHERE name_normalized = ?1",
                params![norm],
                |row| Ok((row.get(0)?, row.get(1)?)),
            )
            .optional()?;
        if let Some((cid, existing_phone)) = existing {
            if existing_phone.trim().is_empty() && !phone.trim().is_empty() {
                tx.execute(
                    "UPDATE contacts SET phone_number = ?1 WHERE id = ?2",
                    params![phone.trim(), cid],
                )?;
            }
            return Ok(cid);
        }
        let id = Self::new_id();
        let color = pick_avatar_color(&norm);
        tx.execute(
            "INSERT INTO contacts (id, name, name_normalized, phone_number, avatar_color_hex, note, created_at)
             VALUES (?1, ?2, ?3, ?4, ?5, '', ?6)",
            params![id, display, norm, phone.trim(), color, Self::now_ms()],
        )?;
        Ok(id)
    }

    #[allow(clippy::too_many_arguments)]
    pub fn create_transaction(
        &self,
        tx_type: TransactionType,
        amount: i64,
        wallet_id: Option<&str>,
        to_wallet_id: Option<&str>,
        category: &str,
        title: &str,
        note: &str,
        occurred_epoch_day: i64,
        receipt_image_path: Option<&str>,
    ) -> Result<String> {
        if amount <= 0 {
            return Err(BukasError::Validation("Nominal harus lebih dari 0".to_string()));
        }
        let src_wallet = match wallet_id {
            Some(w) if !w.trim().is_empty() => w.to_string(),
            _ => self.default_wallet_id()?,
        };
        let dest_wallet = if tx_type == TransactionType::Transfer {
            let to = to_wallet_id
                .filter(|s| !s.trim().is_empty())
                .ok_or_else(|| BukasError::Validation("Pilih dompet tujuan transfer".to_string()))?;
            if to == src_wallet {
                return Err(BukasError::Validation("Dompet asal dan tujuan tidak boleh sama".to_string()));
            }
            Some(to.to_string())
        } else {
            None
        };
        let id = Self::new_id();
        let clean_title = if title.trim().is_empty() {
            match tx_type {
                TransactionType::Income => "Pemasukan".to_string(),
                TransactionType::Expense => "Pengeluaran".to_string(),
                TransactionType::Transfer => "Transfer Antar Dompet".to_string(),
            }
        } else {
            title.trim().to_string()
        };
        let clean_cat = if category.trim().is_empty() {
            match tx_type {
                TransactionType::Income => "Pemasukan".to_string(),
                TransactionType::Expense => "Lainnya".to_string(),
                TransactionType::Transfer => "Transfer".to_string(),
            }
        } else {
            category.trim().to_string()
        };

        self.conn.execute(
            "INSERT INTO transactions (
                id, tx_type, amount, wallet_id, to_wallet_id, category, title, note,
                occurred_at, occurred_epoch_day, is_debt_related, linked_debt_id, linked_payment_id, receipt_image_path
             ) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, 0, NULL, NULL, ?11)",
            params![
                id,
                tx_type.as_str(),
                amount,
                src_wallet,
                dest_wallet,
                clean_cat,
                clean_title,
                note.trim(),
                Self::now_ms(),
                occurred_epoch_day,
                receipt_image_path.filter(|s| !s.trim().is_empty())
            ],
        )?;
        Ok(id)
    }

    pub fn delete_transaction(&self, id: &str) -> Result<()> {
        self.conn.execute("DELETE FROM transactions WHERE id = ?1", params![id])?;
        Ok(())
    }

    pub fn update_transaction_date(&mut self, id: &str, occurred_epoch_day: i64) -> Result<()> {
        let tx = self.conn.transaction()?;
        let row: Option<Option<String>> = tx
            .query_row(
                "SELECT linked_payment_id FROM transactions WHERE id = ?1",
                params![id],
                |r| r.get(0),
            )
            .optional()?;
        let linked_payment_id =
            row.ok_or_else(|| BukasError::NotFound("Transaksi tidak ditemukan".to_string()))?;

        tx.execute(
            "UPDATE transactions SET occurred_epoch_day = ?1 WHERE id = ?2",
            params![occurred_epoch_day, id],
        )?;
        if let Some(pid) = linked_payment_id {
            tx.execute(
                "UPDATE payment_records SET paid_epoch_day = ?1 WHERE id = ?2",
                params![occurred_epoch_day, pid],
            )?;
        }
        tx.execute(
            "UPDATE installment_terms SET paid_epoch_day = ?1 WHERE linked_transaction_id = ?2",
            params![occurred_epoch_day, id],
        )?;
        tx.execute(
            "UPDATE recurring_bill_payments SET paid_epoch_day = ?1 WHERE linked_transaction_id = ?2",
            params![occurred_epoch_day, id],
        )?;
        tx.commit()?;
        Ok(())
    }

    #[allow(clippy::too_many_arguments)]
    pub fn create_debt(
        &mut self,
        contact_name: &str,
        contact_phone: &str,
        direction: DebtDirection,
        amount: i64,
        title: &str,
        category: &str,
        note: &str,
        created_epoch_day: i64,
        due_date_epoch_day: Option<i64>,
        receipt_image_path: Option<&str>,
        affect_wallet: bool,
        wallet_id: Option<&str>,
        split_self_amount: i64,
    ) -> Result<String> {
        if amount <= 0 {
            return Err(BukasError::Validation("Nominal hutang/piutang harus > 0".to_string()));
        }
        let default_wallet = if affect_wallet {
            Some(match wallet_id {
                Some(w) if !w.trim().is_empty() => w.to_string(),
                _ => self.default_wallet_id()?,
            })
        } else {
            None
        };

        let tx = self.conn.transaction()?;
        let contact_id = Self::find_or_create_contact_tx(&tx, contact_name, contact_phone)?;
        let debt_id = Self::new_id();
        let now = Self::now_ms();
        let clean_title = if title.trim().is_empty() {
            match direction {
                DebtDirection::IOwe => format!("Hutang ke {}", title_case_name(contact_name)),
                DebtDirection::OwedToMe => format!("Piutang {}", title_case_name(contact_name)),
            }
        } else {
            title.trim().to_string()
        };
        let clean_cat = if category.trim().is_empty() {
            "Talangan".to_string()
        } else {
            category.trim().to_string()
        };
        let receipt = receipt_image_path.filter(|s| !s.trim().is_empty());

        tx.execute(
            "INSERT INTO debts (
                id, contact_id, direction, original_amount, remaining_amount, title, category, note,
                created_at, created_epoch_day, due_date_epoch_day, status, receipt_image_path, settled_at, settled_epoch_day
             ) VALUES (?1, ?2, ?3, ?4, ?4, ?5, ?6, ?7, ?8, ?9, ?10, 'ACTIVE', ?11, NULL, NULL)",
            params![
                debt_id,
                contact_id,
                direction.as_str(),
                amount,
                clean_title,
                clean_cat,
                note.trim(),
                now,
                created_epoch_day,
                due_date_epoch_day,
                receipt
            ],
        )?;

        if let Some(wid) = default_wallet {
            match direction {
                DebtDirection::OwedToMe => {
                    tx.execute(
                        "INSERT INTO transactions (
                            id, tx_type, amount, wallet_id, to_wallet_id, category, title, note,
                            occurred_at, occurred_epoch_day, is_debt_related, linked_debt_id, linked_payment_id, receipt_image_path
                         ) VALUES (?1, 'EXPENSE', ?2, ?3, NULL, 'Piutang / Talangan', ?4, ?5, ?6, ?7, 1, ?8, NULL, ?9)",
                        params![
                            Self::new_id(),
                            amount,
                            wid,
                            format!("Talangin {}: {}", title_case_name(contact_name), clean_title),
                            note.trim(),
                            now,
                            created_epoch_day,
                            debt_id,
                            receipt
                        ],
                    )?;
                    if split_self_amount > 0 {
                        tx.execute(
                            "INSERT INTO transactions (
                                id, tx_type, amount, wallet_id, to_wallet_id, category, title, note,
                                occurred_at, occurred_epoch_day, is_debt_related, linked_debt_id, linked_payment_id, receipt_image_path
                             ) VALUES (?1, 'EXPENSE', ?2, ?3, NULL, ?4, ?5, ?6, ?7, ?8, 0, ?9, NULL, ?10)",
                            params![
                                Self::new_id(),
                                split_self_amount,
                                wid,
                                clean_cat,
                                format!("Porsi sendiri: {}", clean_title),
                                "Split bill otomatis dari BuKas",
                                now,
                                created_epoch_day,
                                debt_id,
                                receipt
                            ],
                        )?;
                    }
                }
                DebtDirection::IOwe => {
                    tx.execute(
                        "INSERT INTO transactions (
                            id, tx_type, amount, wallet_id, to_wallet_id, category, title, note,
                            occurred_at, occurred_epoch_day, is_debt_related, linked_debt_id, linked_payment_id, receipt_image_path
                         ) VALUES (?1, 'INCOME', ?2, ?3, NULL, 'Pinjaman Masuk', ?4, ?5, ?6, ?7, 1, ?8, NULL, ?9)",
                        params![
                            Self::new_id(),
                            amount,
                            wid,
                            format!("Pinjam dari {}: {}", title_case_name(contact_name), clean_title),
                            note.trim(),
                            now,
                            created_epoch_day,
                            debt_id,
                            receipt
                        ],
                    )?;
                }
            }
        }

        tx.commit()?;
        Ok(debt_id)
    }

    pub fn delete_debt(&self, id: &str) -> Result<()> {
        self.conn.execute("DELETE FROM debts WHERE id = ?1", params![id])?;
        Ok(())
    }

    #[allow(clippy::too_many_arguments)]
    pub fn record_payment(
        &mut self,
        debt_id: &str,
        amount: i64,
        paid_epoch_day: i64,
        note: &str,
        receipt_image_path: Option<&str>,
        affect_wallet: bool,
        wallet_id: Option<&str>,
    ) -> Result<()> {
        if amount <= 0 {
            return Err(BukasError::Validation("Nominal pembayaran harus > 0".to_string()));
        }
        let chosen_wallet = if affect_wallet {
            Some(match wallet_id {
                Some(w) if !w.trim().is_empty() => w.to_string(),
                _ => self.default_wallet_id()?,
            })
        } else {
            None
        };

        let tx = self.conn.transaction()?;
        let row: Option<(String, String, i64, String, Option<i64>, String)> = tx
            .query_row(
                "SELECT d.direction, d.title, d.remaining_amount, c.name, d.due_date_epoch_day, d.status
                 FROM debts d JOIN contacts c ON c.id = d.contact_id
                 WHERE d.id = ?1",
                params![debt_id],
                |r| Ok((r.get(0)?, r.get(1)?, r.get(2)?, r.get(3)?, r.get(4)?, r.get(5)?)),
            )
            .optional()?;
        let (dir_str, title, remaining, contact_name, due_opt, status_str) =
            row.ok_or_else(|| BukasError::NotFound("Catatan hutang tidak ditemukan".to_string()))?;

        if status_str == "SETTLED" || remaining <= 0 {
            return Err(BukasError::Validation("Catatan ini sudah lunas".to_string()));
        }
        let applied = amount.min(remaining);
        let new_remaining = remaining - applied;
        let now = Self::now_ms();
        let payment_id = Self::new_id();
        let receipt = receipt_image_path.filter(|s| !s.trim().is_empty());

        tx.execute(
            "INSERT INTO payment_records (
                id, debt_id, amount, paid_at, paid_epoch_day, method, note, receipt_image_path, offset_group_id, wallet_id
             ) VALUES (?1, ?2, ?3, ?4, ?5, 'MANUAL', ?6, ?7, NULL, ?8)",
            params![
                payment_id,
                debt_id,
                applied,
                now,
                paid_epoch_day,
                note.trim(),
                receipt,
                chosen_wallet
            ],
        )?;

        if new_remaining == 0 {
            tx.execute(
                "UPDATE debts SET remaining_amount = 0, status = 'SETTLED', settled_at = ?1, settled_epoch_day = ?2 WHERE id = ?3",
                params![now, paid_epoch_day, debt_id],
            )?;
            if dir_str == "I_OWE" {
                let current_streak: i32 = tx
                    .query_row(
                        "SELECT value FROM app_settings WHERE key = 'on_time_streak'",
                        [],
                        |r| r.get::<_, String>(0),
                    )
                    .optional()?
                    .and_then(|v| v.parse().ok())
                    .unwrap_or(0);
                let on_time = due_opt.map(|due| paid_epoch_day <= due).unwrap_or(true);
                let next_streak = if on_time { current_streak + 1 } else { 0 };
                tx.execute(
                    "INSERT INTO app_settings (key, value) VALUES ('on_time_streak', ?1)
                     ON CONFLICT(key) DO UPDATE SET value = excluded.value",
                    params![next_streak.to_string()],
                )?;
            }
        } else {
            tx.execute(
                "UPDATE debts SET remaining_amount = ?1 WHERE id = ?2",
                params![new_remaining, debt_id],
            )?;
        }

        if let Some(wid) = chosen_wallet {
            let (tx_type, cat, tx_title) = if dir_str == "I_OWE" {
                ("EXPENSE", "Bayar Hutang", format!("Bayar hutang ke {}: {}", contact_name, title))
            } else {
                ("INCOME", "Terima Piutang", format!("Pelunasan dari {}: {}", contact_name, title))
            };
            tx.execute(
                "INSERT INTO transactions (
                    id, tx_type, amount, wallet_id, to_wallet_id, category, title, note,
                    occurred_at, occurred_epoch_day, is_debt_related, linked_debt_id, linked_payment_id, receipt_image_path
                 ) VALUES (?1, ?2, ?3, ?4, NULL, ?5, ?6, ?7, ?8, ?9, 1, ?10, ?11, ?12)",
                params![
                    Self::new_id(),
                    tx_type,
                    applied,
                    wid,
                    cat,
                    tx_title,
                    note.trim(),
                    now,
                    paid_epoch_day,
                    debt_id,
                    payment_id,
                    receipt
                ],
            )?;
        }

        tx.commit()?;
        Ok(())
    }

    fn fetch_debts_where(&self, where_clause: &str, status_param: Option<&str>) -> Result<Vec<DebtDto>> {
        let sql = format!(
            "SELECT d.id, d.contact_id, c.name, c.phone_number, c.avatar_color_hex,
                    d.direction, d.original_amount, d.remaining_amount, d.title, d.category, d.note,
                    d.created_at, d.created_epoch_day, d.due_date_epoch_day, d.status,
                    d.receipt_image_path, d.settled_at, d.settled_epoch_day
             FROM debts d
             JOIN contacts c ON c.id = d.contact_id
             {}
             ORDER BY
                CASE WHEN d.status = 'ACTIVE' THEN 0 ELSE 1 END,
                CASE WHEN d.due_date_epoch_day IS NULL THEN 1 ELSE 0 END,
                d.due_date_epoch_day ASC,
                d.created_at DESC",
            where_clause
        );
        let mut stmt = self.conn.prepare(&sql)?;
        let mapper = |row: &rusqlite::Row<'_>| -> rusqlite::Result<DebtDto> {
            let dir: String = row.get(5)?;
            let status: String = row.get(14)?;
            Ok(DebtDto {
                id: row.get(0)?,
                contact_id: row.get(1)?,
                contact_name: row.get(2)?,
                contact_phone: row.get(3)?,
                avatar_color_hex: row.get(4)?,
                direction: DebtDirection::from_str(&dir),
                original_amount: row.get(6)?,
                remaining_amount: row.get(7)?,
                title: row.get(8)?,
                category: row.get(9)?,
                note: row.get(10)?,
                created_at: row.get(11)?,
                created_epoch_day: row.get(12)?,
                due_date_epoch_day: row.get(13)?,
                status: DebtStatus::from_str(&status),
                receipt_image_path: row.get(15)?,
                settled_at: row.get(16)?,
                settled_epoch_day: row.get(17)?,
            })
        };

        let mut list = Vec::new();
        if let Some(p) = status_param {
            for r in stmt.query_map(params![p], mapper)? {
                list.push(r?);
            }
        } else {
            for r in stmt.query_map([], mapper)? {
                list.push(r?);
            }
        }
        Ok(list)
    }

    pub fn list_active_debts(&self) -> Result<Vec<DebtDto>> {
        self.fetch_debts_where("WHERE d.status = ?1", Some("ACTIVE"))
    }

    pub fn list_settled_debts(&self, limit: usize) -> Result<Vec<DebtDto>> {
        let mut all = self.fetch_debts_where("WHERE d.status = ?1", Some("SETTLED"))?;
        all.sort_by(|a, b| b.settled_at.unwrap_or(0).cmp(&a.settled_at.unwrap_or(0)));
        all.truncate(limit);
        Ok(all)
    }

    pub fn list_transactions_in_range(
        &self,
        start_day: Option<i64>,
        end_day: Option<i64>,
        wallet_filter: Option<&str>,
        type_filter: Option<&str>,
        limit: usize,
    ) -> Result<Vec<TransactionDto>> {
        let mut sql = String::from(
            "SELECT t.id, t.tx_type, t.amount, t.wallet_id, w1.name,
                    t.to_wallet_id, w2.name, t.category, t.title, t.note,
                    t.occurred_at, t.occurred_epoch_day, t.is_debt_related,
                    t.linked_debt_id, t.linked_payment_id, t.receipt_image_path
             FROM transactions t
             JOIN wallets w1 ON w1.id = t.wallet_id
             LEFT JOIN wallets w2 ON w2.id = t.to_wallet_id
             WHERE 1=1",
        );
        let mut bind: Vec<rusqlite::types::Value> = Vec::new();
        if let (Some(s), Some(e)) = (start_day, end_day) {
            sql.push_str(" AND t.occurred_epoch_day BETWEEN ? AND ?");
            bind.push(rusqlite::types::Value::Integer(s));
            bind.push(rusqlite::types::Value::Integer(e));
        }
        if let Some(wf) = wallet_filter.filter(|s| !s.trim().is_empty()) {
            sql.push_str(" AND (t.wallet_id = ? OR t.to_wallet_id = ?)");
            bind.push(rusqlite::types::Value::Text(wf.to_string()));
            bind.push(rusqlite::types::Value::Text(wf.to_string()));
        }
        if let Some(tf) = type_filter.filter(|s| !s.trim().is_empty() && *s != "ALL") {
            if tf == "DEBT" {
                sql.push_str(" AND t.is_debt_related = 1");
            } else {
                sql.push_str(" AND t.tx_type = ?");
                bind.push(rusqlite::types::Value::Text(tf.to_string()));
            }
        }
        sql.push_str(" ORDER BY t.occurred_epoch_day DESC, t.occurred_at DESC LIMIT ?");
        bind.push(rusqlite::types::Value::Integer(limit as i64));

        let mut stmt = self.conn.prepare(&sql)?;
        let rows = stmt.query_map(rusqlite::params_from_iter(bind), |row| {
            let ttype: String = row.get(1)?;
            let is_debt: i64 = row.get(12)?;
            Ok(TransactionDto {
                id: row.get(0)?,
                tx_type: TransactionType::from_str(&ttype),
                amount: row.get(2)?,
                wallet_id: row.get(3)?,
                wallet_name: row.get(4)?,
                to_wallet_id: row.get(5)?,
                to_wallet_name: row.get(6)?,
                category: row.get(7)?,
                title: row.get(8)?,
                note: row.get(9)?,
                occurred_at: row.get(10)?,
                occurred_epoch_day: row.get(11)?,
                is_debt_related: is_debt != 0,
                linked_debt_id: row.get(13)?,
                linked_payment_id: row.get(14)?,
                receipt_image_path: row.get(15)?,
            })
        })?;

        let mut list = Vec::new();
        for r in rows {
            list.push(r?);
        }
        Ok(list)
    }

    pub fn get_contacts_summary(&self) -> Result<Vec<ContactSummaryDto>> {
        let contacts = self.list_contacts()?;
        let all_debts = self.fetch_debts_where("", None)?;

        let mut summaries = Vec::new();
        for c in contacts {
            let mut total_i_owe = 0i64;
            let mut total_owed_to_me = 0i64;
            let mut active_count = 0i64;
            let mut settled_count = 0i64;
            let mut nearest_due: Option<i64> = None;

            for d in all_debts.iter().filter(|d| d.contact_id == c.id) {
                match d.status {
                    DebtStatus::Active => {
                        active_count += 1;
                        match d.direction {
                            DebtDirection::IOwe => total_i_owe += d.remaining_amount,
                            DebtDirection::OwedToMe => total_owed_to_me += d.remaining_amount,
                        }
                        if let Some(due) = d.due_date_epoch_day {
                            nearest_due = Some(match nearest_due {
                                None => due,
                                Some(cur) => cur.min(due),
                            });
                        }
                    }
                    DebtStatus::Settled => {
                        settled_count += 1;
                    }
                }
            }

            summaries.push(ContactSummaryDto {
                id: c.id,
                name: c.name,
                phone_number: c.phone_number,
                avatar_color_hex: c.avatar_color_hex,
                note: c.note,
                total_i_owe,
                total_owed_to_me,
                net_balance: total_owed_to_me - total_i_owe,
                mutual_offset_amount: total_i_owe.min(total_owed_to_me),
                active_debt_count: active_count,
                settled_debt_count: settled_count,
                nearest_due_epoch_day: nearest_due,
            });
        }

        summaries.sort_by(|a, b| {
            let a_active = a.active_debt_count > 0;
            let b_active = b.active_debt_count > 0;
            b_active
                .cmp(&a_active)
                .then(b.mutual_offset_amount.cmp(&a.mutual_offset_amount))
                .then(b.net_balance.abs().cmp(&a.net_balance.abs()))
                .then(a.name.cmp(&b.name))
        });

        Ok(summaries)
    }

    pub fn get_contact_detail(&self, contact_id: &str) -> Result<ContactDetailDto> {
        let summary = self
            .get_contacts_summary()?
            .into_iter()
            .find(|c| c.id == contact_id)
            .ok_or_else(|| BukasError::NotFound("Kontak tidak ditemukan".to_string()))?;

        let debts = self.fetch_debts_where("WHERE d.contact_id = ?1", Some(contact_id))?;
        let mut active_debts = Vec::new();
        let mut settled_debts = Vec::new();
        let mut on_time_count = 0i64;
        let mut total_days = 0i64;

        for d in debts {
            if d.status == DebtStatus::Active {
                active_debts.push(d);
            } else {
                let settled_day = d.settled_epoch_day.unwrap_or(d.created_epoch_day);
                total_days += (settled_day - d.created_epoch_day).max(0);
                if d.due_date_epoch_day.map(|due| settled_day <= due).unwrap_or(true) {
                    on_time_count += 1;
                }
                settled_debts.push(d);
            }
        }
        settled_debts.sort_by(|a, b| b.settled_at.unwrap_or(0).cmp(&a.settled_at.unwrap_or(0)));

        let settled_count = settled_debts.len() as i64;
        let on_time_rate = if settled_count > 0 {
            (on_time_count * 100) / settled_count
        } else {
            100
        };
        let avg_days = if settled_count > 0 {
            (total_days as f64 / settled_count as f64 * 10.0).round() / 10.0
        } else {
            0.0
        };
        let label = if settled_count == 0 {
            "Belum ada riwayat lunas".to_string()
        } else if on_time_rate >= 90 {
            "Sangat tepercaya".to_string()
        } else if on_time_rate >= 70 {
            "Cukup disiplin".to_string()
        } else {
            "Perlu diingatkan lebih awal".to_string()
        };

        let mut stmt = self.conn.prepare(
            "SELECT p.id, p.debt_id, d.title, p.amount, p.paid_at, p.paid_epoch_day,
                    p.method, p.note, p.receipt_image_path, p.offset_group_id, p.wallet_id, w.name
             FROM payment_records p
             JOIN debts d ON d.id = p.debt_id
             LEFT JOIN wallets w ON w.id = p.wallet_id
             WHERE d.contact_id = ?1
             ORDER BY p.paid_at DESC",
        )?;
        let rows = stmt.query_map(params![contact_id], |r| {
            let method_str: String = r.get(6)?;
            Ok(PaymentRecordDto {
                id: r.get(0)?,
                debt_id: r.get(1)?,
                debt_title: r.get(2)?,
                amount: r.get(3)?,
                paid_at: r.get(4)?,
                paid_epoch_day: r.get(5)?,
                method: PaymentMethod::from_str(&method_str),
                note: r.get(7)?,
                receipt_image_path: r.get(8)?,
                offset_group_id: r.get(9)?,
                wallet_id: r.get(10)?,
                wallet_name: r.get(11)?,
            })
        })?;
        let mut payments = Vec::new();
        for r in rows {
            payments.push(r?);
        }

        Ok(ContactDetailDto {
            summary,
            trust_insight: TrustInsightDto {
                settled_count,
                on_time_count,
                on_time_rate_percent: on_time_rate,
                avg_days_to_settle: avg_days,
                label,
            },
            active_debts,
            settled_debts,
            payments,
        })
    }

    pub fn list_mutual_offset_candidates(&self) -> Result<Vec<MutualOffsetCandidateDto>> {
        let summaries = self.get_contacts_summary()?;
        let active_debts = self.list_active_debts()?;
        let mut out = Vec::new();

        for s in summaries {
            if s.mutual_offset_amount <= 0 {
                continue;
            }
            let c_debts: Vec<DebtDto> = active_debts
                .iter()
                .filter(|d| d.contact_id == s.id)
                .cloned()
                .collect();
            let (offset_amount, allocations, net_after_dir, net_after_amt) =
                plan_mutual_offset(&c_debts);
            if offset_amount > 0 {
                out.push(MutualOffsetCandidateDto {
                    contact_id: s.id,
                    contact_name: s.name,
                    avatar_color_hex: s.avatar_color_hex,
                    total_i_owe: s.total_i_owe,
                    total_owed_to_me: s.total_owed_to_me,
                    offset_amount,
                    net_after_direction: net_after_dir,
                    net_after_amount: net_after_amt,
                    allocations,
                });
            }
        }
        Ok(out)
    }

    pub fn execute_mutual_offset(
        &mut self,
        contact_id: &str,
        today_epoch_day: i64,
    ) -> Result<MutualOffsetResultDto> {
        let contact_name: String = self
            .conn
            .query_row(
                "SELECT name FROM contacts WHERE id = ?1",
                params![contact_id],
                |r| r.get(0),
            )
            .optional()?
            .ok_or_else(|| BukasError::NotFound("Kontak tidak ditemukan".to_string()))?;

        let debts = self.fetch_debts_where(
            "WHERE d.contact_id = ?1 AND d.status = 'ACTIVE'",
            Some(contact_id),
        )?;
        let (offset_amount, allocations, net_after_direction, net_after_amount) =
            plan_mutual_offset(&debts);
        if offset_amount <= 0 {
            return Err(BukasError::Validation(
                "Tidak ada saldo dua arah yang bisa saling dipotong".to_string(),
            ));
        }

        let offset_group_id = Self::new_id();
        let now = Self::now_ms();
        let tx = self.conn.transaction()?;
        let note_text = format!("Saling potong otomatis dengan {}", contact_name);

        let mut i_owe_settled_on_time = 0i32;
        for alloc in &allocations {
            tx.execute(
                "INSERT INTO payment_records (
                    id, debt_id, amount, paid_at, paid_epoch_day, method, note, receipt_image_path, offset_group_id, wallet_id
                 ) VALUES (?1, ?2, ?3, ?4, ?5, 'MUTUAL_OFFSET', ?6, NULL, ?7, NULL)",
                params![
                    Self::new_id(),
                    alloc.debt_id,
                    alloc.applied_amount,
                    now,
                    today_epoch_day,
                    note_text,
                    offset_group_id
                ],
            )?;

            if alloc.remaining_after == 0 {
                tx.execute(
                    "UPDATE debts SET remaining_amount = 0, status = 'SETTLED', settled_at = ?1, settled_epoch_day = ?2 WHERE id = ?3",
                    params![now, today_epoch_day, alloc.debt_id],
                )?;
                if alloc.direction == DebtDirection::IOwe {
                    let due_opt: Option<i64> = tx
                        .query_row(
                            "SELECT due_date_epoch_day FROM debts WHERE id = ?1",
                            params![alloc.debt_id],
                            |r| r.get(0),
                        )
                        .optional()?
                        .flatten();
                    if due_opt.map(|due| today_epoch_day <= due).unwrap_or(true) {
                        i_owe_settled_on_time += 1;
                    }
                }
            } else {
                tx.execute(
                    "UPDATE debts SET remaining_amount = ?1 WHERE id = ?2",
                    params![alloc.remaining_after, alloc.debt_id],
                )?;
            }
        }

        if i_owe_settled_on_time > 0 {
            let current_streak: i32 = tx
                .query_row(
                    "SELECT value FROM app_settings WHERE key = 'on_time_streak'",
                    [],
                    |r| r.get::<_, String>(0),
                )
                .optional()?
                .and_then(|v| v.parse().ok())
                .unwrap_or(0);
            tx.execute(
                "INSERT INTO app_settings (key, value) VALUES ('on_time_streak', ?1)
                 ON CONFLICT(key) DO UPDATE SET value = excluded.value",
                params![(current_streak + i_owe_settled_on_time).to_string()],
            )?;
        }

        // Note: intentionally NO rows inserted into `transactions` so wallet balances stay untouched.
        tx.commit()?;

        Ok(MutualOffsetResultDto {
            offset_group_id,
            contact_id: contact_id.to_string(),
            contact_name,
            offset_amount,
            allocations,
            net_after_direction,
            net_after_amount,
        })
    }

    pub fn get_dashboard_summary(
        &self,
        today_epoch_day: i64,
        year: i32,
        month: u32,
    ) -> Result<DashboardSummaryDto> {
        let settings = self.get_settings()?;
        let wallets = self.list_wallets()?;
        let total_liquid_cash: i64 = wallets
            .iter()
            .fold(0i64, |acc, w| acc.saturating_add(w.current_balance));

        let all_active = self.list_active_debts()?;
        let mut total_active_i_owe = 0i64;
        let mut total_active_owed_to_me = 0i64;
        let next_payday = next_payday_epoch_day(today_epoch_day, settings.payday_of_month);
        let mut due_before_payday_i_owe = 0i64;

        let mut overdue_debts = Vec::new();
        let mut due_soon_debts = Vec::new();
        let mut active_debts = Vec::new();

        for d in all_active {
            match d.direction {
                DebtDirection::IOwe => {
                    total_active_i_owe = total_active_i_owe.saturating_add(d.remaining_amount);
                    if let Some(due) = d.due_date_epoch_day {
                        if due <= next_payday {
                            due_before_payday_i_owe =
                                due_before_payday_i_owe.saturating_add(d.remaining_amount);
                        }
                    }
                }
                DebtDirection::OwedToMe => {
                    total_active_owed_to_me =
                        total_active_owed_to_me.saturating_add(d.remaining_amount);
                }
            }
            if let Some(due) = d.due_date_epoch_day {
                if due < today_epoch_day {
                    overdue_debts.push(d);
                } else if due <= today_epoch_day + 3 {
                    due_soon_debts.push(d);
                } else {
                    active_debts.push(d);
                }
            } else {
                active_debts.push(d);
            }
        }

        let (m_start, m_end) = month_epoch_day_range(year, month);
        let monthly_income: i64 = self.conn.query_row(
            "SELECT COALESCE(SUM(amount), 0) FROM transactions
             WHERE tx_type = 'INCOME' AND is_debt_related = 0 AND occurred_epoch_day BETWEEN ?1 AND ?2",
            params![m_start, m_end],
            |r| r.get(0),
        )?;
        let monthly_expense: i64 = self.conn.query_row(
            "SELECT COALESCE(SUM(amount), 0) FROM transactions
             WHERE tx_type = 'EXPENSE' AND is_debt_related = 0 AND occurred_epoch_day BETWEEN ?1 AND ?2",
            params![m_start, m_end],
            |r| r.get(0),
        )?;

        let contacts = self.get_contacts_summary()?;
        let mutual_offset_count = contacts.iter().filter(|c| c.mutual_offset_amount > 0).count() as i64;

        let mut nudges = Vec::new();
        for c in &contacts {
            if c.mutual_offset_amount > 0 {
                nudges.push(SmartNudgeDto {
                    kind: "MUTUAL_OFFSET".to_string(),
                    title: format!("Bisa saling potong dengan {}", c.name),
                    subtitle: format!(
                        "Hemat mutasi! Potong {} langsung tanpa transfer.",
                        format_rupiah(c.mutual_offset_amount)
                    ),
                    contact_id: Some(c.id.clone()),
                    amount: c.mutual_offset_amount,
                });
            }
        }
        for c in &contacts {
            if c.mutual_offset_amount == 0 && c.active_debt_count >= 2 {
                let max_side = c.total_i_owe.max(c.total_owed_to_me);
                if max_side >= settings.micro_debt_threshold {
                    let msg = if c.total_owed_to_me >= c.total_i_owe {
                        format!(
                            "Akumulasi {} talangan ke {} sudah {}. Enaknya dirapikan bareng!",
                            c.active_debt_count,
                            c.name,
                            format_rupiah(c.total_owed_to_me)
                        )
                    } else {
                        format!(
                            "Total {} catatan hutang ke {} sudah {}. Siapkan pelunasan yuk!",
                            c.active_debt_count,
                            c.name,
                            format_rupiah(c.total_i_owe)
                        )
                    };
                    nudges.push(SmartNudgeDto {
                        kind: "MICRO_DEBT".to_string(),
                        title: format!("Akumulasi {} tembus batas", c.name),
                        subtitle: msg,
                        contact_id: Some(c.id.clone()),
                        amount: max_side,
                    });
                }
            }
        }
        if is_payday(today_epoch_day, settings.payday_of_month) && total_active_i_owe > 0 {
            nudges.push(SmartNudgeDto {
                kind: "PAYDAY".to_string(),
                title: "Hari gajian tiba! Beresin kewajiban yuk".to_string(),
                subtitle: format!(
                    "Total hutang aktifmu {}. Sisihkan dulu sebelum jajan ya, pesan BuKas!",
                    format_rupiah(total_active_i_owe)
                ),
                contact_id: None,
                amount: total_active_i_owe,
            });
        }

        let recent_settled_debts = self.list_settled_debts(8)?;
        let recent_transactions = self.list_transactions_in_range(None, None, None, None, 6)?;

        let install_summary = self.get_installments_summary(today_epoch_day, year, month, None)?;
        let mut due_before_payday_installments = 0i64;
        let mut next_installment_due_epoch_day: Option<i64> = None;
        for plan in &install_summary.active_plans {
            for t in &plan.terms {
                if t.status == InstallmentTermStatus::Unpaid {
                    if t.due_epoch_day <= next_payday {
                        due_before_payday_installments =
                            due_before_payday_installments.saturating_add(t.amount);
                    }
                    next_installment_due_epoch_day = Some(match next_installment_due_epoch_day {
                        None => t.due_epoch_day,
                        Some(cur) => cur.min(t.due_epoch_day),
                    });
                }
            }
        }

        let recurring_summary = self.list_recurring_bills(today_epoch_day, year, month)?;
        let mut urgent_recurring_count = 0i64;
        let mut due_before_payday_recurring = 0i64;
        for b in &recurring_summary.bills {
            if b.is_active && !b.is_paid_this_month {
                if b.due_epoch_day_this_month < today_epoch_day || b.due_epoch_day_this_month <= today_epoch_day + 3 {
                    urgent_recurring_count += 1;
                }
                if b.due_epoch_day_this_month <= next_payday {
                    due_before_payday_recurring = due_before_payday_recurring.saturating_add(b.amount);
                }
            }
        }
        // Check next month's recurring bills falling before next_payday (e.g. Jan 10 when today is Dec 29 and payday is Jan 25)
        let (ny, nm) = add_months_ym(year, month, 1);
        let next_month_recurring = self.list_recurring_bills(today_epoch_day, ny, nm)?;
        for b in &next_month_recurring.bills {
            if b.is_active && !b.is_paid_this_month && b.due_epoch_day_this_month <= next_payday {
                due_before_payday_recurring = due_before_payday_recurring.saturating_add(b.amount);
            }
        }

        Ok(DashboardSummaryDto {
            total_liquid_cash,
            total_active_i_owe,
            total_active_owed_to_me,
            safe_to_spend: total_liquid_cash
                .saturating_sub(total_active_i_owe)
                .saturating_sub(due_before_payday_installments)
                .saturating_sub(due_before_payday_recurring),
            due_before_payday_i_owe,
            next_payday_epoch_day: next_payday,
            monthly_income,
            monthly_expense,
            overdue_debts,
            due_soon_debts,
            active_debts,
            recent_settled_debts,
            recent_transactions,
            mutual_offset_count,
            active_installment_count: install_summary.active_count,
            urgent_installment_count: install_summary
                .overdue_count
                .saturating_add(install_summary.due_soon_count),
            monthly_installment_due: install_summary.due_this_month_amount,
            due_before_payday_installments,
            total_remaining_installments: install_summary.total_remaining_amount,
            total_original_installments: install_summary.total_original_amount,
            next_installment_due_epoch_day,
            active_recurring_count: recurring_summary.active_count,
            urgent_recurring_count,
            monthly_recurring_due: recurring_summary.unpaid_this_month_amount,
            due_before_payday_recurring,
            total_monthly_recurring: recurring_summary.total_monthly_amount,
            nudges,
            settings,
            wallets,
            contacts,
        })
    }

    pub fn get_cashflow_summary(
        &self,
        year: i32,
        month: u32,
        wallet_filter: Option<&str>,
        type_filter: Option<&str>,
    ) -> Result<CashflowSummaryDto> {
        let wallets = self.list_wallets()?;
        let total_liquid_cash: i64 = wallets
            .iter()
            .fold(0i64, |acc, w| acc.saturating_add(w.current_balance));
        let (m_start, m_end) = month_epoch_day_range(year, month);

        let monthly_income: i64 = self.conn.query_row(
            "SELECT COALESCE(SUM(amount), 0) FROM transactions
             WHERE tx_type = 'INCOME' AND is_debt_related = 0 AND occurred_epoch_day BETWEEN ?1 AND ?2",
            params![m_start, m_end],
            |r| r.get(0),
        )?;
        let monthly_expense: i64 = self.conn.query_row(
            "SELECT COALESCE(SUM(amount), 0) FROM transactions
             WHERE tx_type = 'EXPENSE' AND is_debt_related = 0 AND occurred_epoch_day BETWEEN ?1 AND ?2",
            params![m_start, m_end],
            |r| r.get(0),
        )?;
        let debt_inflow: i64 = self.conn.query_row(
            "SELECT COALESCE(SUM(amount), 0) FROM transactions
             WHERE tx_type = 'INCOME' AND is_debt_related = 1 AND occurred_epoch_day BETWEEN ?1 AND ?2",
            params![m_start, m_end],
            |r| r.get(0),
        )?;
        let debt_outflow: i64 = self.conn.query_row(
            "SELECT COALESCE(SUM(amount), 0) FROM transactions
             WHERE tx_type = 'EXPENSE' AND is_debt_related = 1 AND occurred_epoch_day BETWEEN ?1 AND ?2",
            params![m_start, m_end],
            |r| r.get(0),
        )?;

        let mut stmt = self.conn.prepare(
            "SELECT category, SUM(amount), COUNT(*)
             FROM transactions
             WHERE tx_type = 'EXPENSE' AND is_debt_related = 0 AND occurred_epoch_day BETWEEN ?1 AND ?2
             GROUP BY category
             ORDER BY SUM(amount) DESC",
        )?;
        let rows = stmt.query_map(params![m_start, m_end], |r| {
            Ok((r.get::<_, String>(0)?, r.get::<_, i64>(1)?, r.get::<_, i64>(2)?))
        })?;
        let mut expense_by_category = Vec::new();
        for r in rows {
            let (cat, amt, cnt) = r?;
            let percent = if monthly_expense > 0 {
                (amt as f64 / monthly_expense as f64 * 1000.0).round() / 10.0
            } else {
                0.0
            };
            expense_by_category.push(CategoryBreakdownDto {
                category: cat,
                amount: amt,
                percent,
                count: cnt,
            });
        }

        let budgets = self.list_category_budgets_for_month(year, month)?;
        let transactions = self.list_transactions_in_range(
            Some(m_start),
            Some(m_end),
            wallet_filter,
            type_filter,
            200,
        )?;

        Ok(CashflowSummaryDto {
            year,
            month,
            total_liquid_cash,
            monthly_income,
            monthly_expense,
            monthly_net: monthly_income.saturating_sub(monthly_expense),
            debt_inflow,
            debt_outflow,
            wallets,
            expense_by_category,
            budgets,
            transactions,
        })
    }

    pub fn get_reminder_snapshot(&self, today_epoch_day: i64) -> Result<ReminderSnapshotDto> {
        let settings = self.get_settings()?;
        let active = self.list_active_debts()?;
        let payday_now = is_payday(today_epoch_day, settings.payday_of_month);

        let mut overdue_count = 0i64;
        let mut overdue_amount = 0i64;
        let mut due_today_count = 0i64;
        let mut due_today_amount = 0i64;
        let mut due_tomorrow_count = 0i64;
        let mut due_tomorrow_amount = 0i64;
        let mut active_i_owe_count = 0i64;
        let mut active_i_owe_amount = 0i64;

        for d in active {
            if d.direction == DebtDirection::IOwe {
                active_i_owe_count += 1;
                active_i_owe_amount += d.remaining_amount;
            }
            if let Some(due) = d.due_date_epoch_day {
                if due < today_epoch_day {
                    overdue_count += 1;
                    overdue_amount += d.remaining_amount;
                } else if due == today_epoch_day {
                    due_today_count += 1;
                    due_today_amount += d.remaining_amount;
                } else if due == today_epoch_day + 1 {
                    due_tomorrow_count += 1;
                    due_tomorrow_amount += d.remaining_amount;
                }
            }
        }

        // Include unpaid installment terms in reminders so PayLater/leasing bills also notify
        let mut inst_stmt = self.conn.prepare(
            "SELECT due_epoch_day, amount FROM installment_terms WHERE status = 'UNPAID'",
        )?;
        let inst_rows = inst_stmt.query_map([], |r| Ok((r.get::<_, i64>(0)?, r.get::<_, i64>(1)?)))?;
        for r in inst_rows {
            let (due, amt) = r?;
            if due < today_epoch_day {
                overdue_count = overdue_count.saturating_add(1);
                overdue_amount = overdue_amount.saturating_add(amt);
            } else if due == today_epoch_day {
                due_today_count = due_today_count.saturating_add(1);
                due_today_amount = due_today_amount.saturating_add(amt);
            } else if due == today_epoch_day + 1 {
                due_tomorrow_count = due_tomorrow_count.saturating_add(1);
                due_tomorrow_amount = due_tomorrow_amount.saturating_add(amt);
            }
        }

        // Include unpaid active recurring bills in reminders
        let tdate = epoch_day_to_date(today_epoch_day);
        if let Ok(rec) = self.list_recurring_bills(today_epoch_day, tdate.year(), tdate.month()) {
            for b in rec.bills {
                if b.is_active && !b.is_paid_this_month {
                    let due = b.due_epoch_day_this_month;
                    if due < today_epoch_day {
                        overdue_count = overdue_count.saturating_add(1);
                        overdue_amount = overdue_amount.saturating_add(b.amount);
                    } else if due == today_epoch_day {
                        due_today_count = due_today_count.saturating_add(1);
                        due_today_amount = due_today_amount.saturating_add(b.amount);
                    } else if due == today_epoch_day + 1 {
                        due_tomorrow_count = due_tomorrow_count.saturating_add(1);
                        due_tomorrow_amount = due_tomorrow_amount.saturating_add(b.amount);
                    }
                }
            }
        }

        let (summary_title, summary_body) = if payday_now && active_i_owe_count > 0 {
            (
                "BuKas: Hari Gajian Tiba!".to_string(),
                format!(
                    "Ada {} hutang aktif total {}. Yuk sisihkan dulu sebelum belanja!",
                    active_i_owe_count,
                    format_rupiah(active_i_owe_amount)
                ),
            )
        } else if overdue_count > 0 {
            (
                format!("BuKas: {} catatan lewat jatuh tempo", overdue_count),
                format!(
                    "Total {} perlu segera dicek biar tetap tenang & aman.",
                    format_rupiah(overdue_amount)
                ),
            )
        } else if due_today_count > 0 {
            (
                format!("BuKas: {} catatan jatuh tempo hari ini", due_today_count),
                format!(
                    "Jangan sampai lupa ya, total hari ini {}.",
                    format_rupiah(due_today_amount)
                ),
            )
        } else if due_tomorrow_count > 0 {
            (
                format!("BuKas: {} catatan jatuh tempo besok", due_tomorrow_count),
                format!(
                    "Persiapan besok: total {}. Klik untuk lihat rincian.",
                    format_rupiah(due_tomorrow_amount)
                ),
            )
        } else {
            (
                "BuKas: Semua catatan aman terkendali".to_string(),
                "Nggak ada tagihan mendesak hari ini. Tetap rajin catat ya!".to_string(),
            )
        };

        Ok(ReminderSnapshotDto {
            today_epoch_day,
            is_payday: payday_now,
            overdue_count,
            overdue_amount,
            due_today_count,
            due_today_amount,
            due_tomorrow_count,
            due_tomorrow_amount,
            active_i_owe_count,
            active_i_owe_amount,
            reminder_enabled: settings.reminder_enabled,
            reminder_hour: settings.reminder_hour,
            reminder_minute: settings.reminder_minute,
            summary_title,
            summary_body,
        })
    }

    pub fn export_backup_json(&self) -> Result<String> {
        let settings = self.get_settings()?;

        let mut wallets = Vec::new();
        {
            let mut stmt = self.conn.prepare(
                "SELECT id, name, wallet_type, color_hex, initial_balance, is_default, created_at FROM wallets",
            )?;
            for r in stmt.query_map([], |row| {
                Ok(BackupWalletRow {
                    id: row.get(0)?,
                    name: row.get(1)?,
                    wallet_type: row.get(2)?,
                    color_hex: row.get(3)?,
                    initial_balance: row.get(4)?,
                    is_default: row.get::<_, i64>(5)? != 0,
                    created_at: row.get(6)?,
                })
            })? {
                wallets.push(r?);
            }
        }

        let mut contacts = Vec::new();
        {
            let mut stmt = self.conn.prepare(
                "SELECT id, name, name_normalized, phone_number, avatar_color_hex, note, created_at FROM contacts",
            )?;
            for r in stmt.query_map([], |row| {
                Ok(BackupContactRow {
                    id: row.get(0)?,
                    name: row.get(1)?,
                    name_normalized: row.get(2)?,
                    phone_number: row.get(3)?,
                    avatar_color_hex: row.get(4)?,
                    note: row.get(5)?,
                    created_at: row.get(6)?,
                })
            })? {
                contacts.push(r?);
            }
        }

        let mut debts = Vec::new();
        {
            let mut stmt = self.conn.prepare(
                "SELECT id, contact_id, direction, original_amount, remaining_amount, title, category, note,
                        created_at, created_epoch_day, due_date_epoch_day, status, receipt_image_path,
                        settled_at, settled_epoch_day FROM debts",
            )?;
            for r in stmt.query_map([], |row| {
                Ok(BackupDebtRow {
                    id: row.get(0)?,
                    contact_id: row.get(1)?,
                    direction: row.get(2)?,
                    original_amount: row.get(3)?,
                    remaining_amount: row.get(4)?,
                    title: row.get(5)?,
                    category: row.get(6)?,
                    note: row.get(7)?,
                    created_at: row.get(8)?,
                    created_epoch_day: row.get(9)?,
                    due_date_epoch_day: row.get(10)?,
                    status: row.get(11)?,
                    receipt_image_path: row.get(12)?,
                    settled_at: row.get(13)?,
                    settled_epoch_day: row.get(14)?,
                })
            })? {
                debts.push(r?);
            }
        }

        let mut payments = Vec::new();
        {
            let mut stmt = self.conn.prepare(
                "SELECT id, debt_id, amount, paid_at, paid_epoch_day, method, note,
                        receipt_image_path, offset_group_id, wallet_id FROM payment_records",
            )?;
            for r in stmt.query_map([], |row| {
                Ok(BackupPaymentRow {
                    id: row.get(0)?,
                    debt_id: row.get(1)?,
                    amount: row.get(2)?,
                    paid_at: row.get(3)?,
                    paid_epoch_day: row.get(4)?,
                    method: row.get(5)?,
                    note: row.get(6)?,
                    receipt_image_path: row.get(7)?,
                    offset_group_id: row.get(8)?,
                    wallet_id: row.get(9)?,
                })
            })? {
                payments.push(r?);
            }
        }

        let mut transactions = Vec::new();
        {
            let mut stmt = self.conn.prepare(
                "SELECT id, tx_type, amount, wallet_id, to_wallet_id, category, title, note,
                        occurred_at, occurred_epoch_day, is_debt_related, linked_debt_id,
                        linked_payment_id, receipt_image_path FROM transactions",
            )?;
            for r in stmt.query_map([], |row| {
                Ok(BackupTransactionRow {
                    id: row.get(0)?,
                    tx_type: row.get(1)?,
                    amount: row.get(2)?,
                    wallet_id: row.get(3)?,
                    to_wallet_id: row.get(4)?,
                    category: row.get(5)?,
                    title: row.get(6)?,
                    note: row.get(7)?,
                    occurred_at: row.get(8)?,
                    occurred_epoch_day: row.get(9)?,
                    is_debt_related: row.get::<_, i64>(10)? != 0,
                    linked_debt_id: row.get(11)?,
                    linked_payment_id: row.get(12)?,
                    receipt_image_path: row.get(13)?,
                })
            })? {
                transactions.push(r?);
            }
        }

        let mut installments = Vec::new();
        {
            let mut stmt = self.conn.prepare(
                "SELECT id, provider_id, provider_name, title, total_amount, monthly_amount,
                        tenor_months, due_day_of_month, start_year, start_month, note, status,
                        created_at, completed_at
                 FROM installments",
            )?;
            for r in stmt.query_map([], |row| {
                Ok(BackupInstallmentRow {
                    id: row.get(0)?,
                    provider_id: row.get(1)?,
                    provider_name: row.get(2)?,
                    title: row.get(3)?,
                    total_amount: row.get(4)?,
                    monthly_amount: row.get(5)?,
                    tenor_months: row.get(6)?,
                    due_day_of_month: row.get(7)?,
                    start_year: row.get(8)?,
                    start_month: row.get(9)?,
                    note: row.get(10)?,
                    status: row.get(11)?,
                    created_at: row.get(12)?,
                    completed_at: row.get(13)?,
                })
            })? {
                installments.push(r?);
            }
        }

        let mut installment_terms = Vec::new();
        {
            let mut stmt = self.conn.prepare(
                "SELECT id, installment_id, term_number, due_epoch_day, amount, status,
                        paid_at, paid_epoch_day, paid_amount, wallet_id, linked_transaction_id,
                        note, receipt_image_path
                 FROM installment_terms",
            )?;
            for r in stmt.query_map([], |row| {
                Ok(BackupInstallmentTermRow {
                    id: row.get(0)?,
                    installment_id: row.get(1)?,
                    term_number: row.get(2)?,
                    due_epoch_day: row.get(3)?,
                    amount: row.get(4)?,
                    status: row.get(5)?,
                    paid_at: row.get(6)?,
                    paid_epoch_day: row.get(7)?,
                    paid_amount: row.get(8)?,
                    wallet_id: row.get(9)?,
                    linked_transaction_id: row.get(10)?,
                    note: row.get(11)?,
                    receipt_image_path: row.get(12)?,
                })
            })? {
                installment_terms.push(r?);
            }
        }

        let mut recurring_bills = Vec::new();
        {
            let mut stmt = self.conn.prepare(
                "SELECT id, service_id, title, category, amount, due_day_of_month, wallet_id, note, is_active, created_at
                 FROM recurring_bills",
            )?;
            for r in stmt.query_map([], |row| {
                Ok(BackupRecurringBillRow {
                    id: row.get(0)?,
                    service_id: row.get(1)?,
                    title: row.get(2)?,
                    category: row.get(3)?,
                    amount: row.get(4)?,
                    due_day_of_month: row.get(5)?,
                    wallet_id: row.get(6)?,
                    note: row.get(7)?,
                    is_active: row.get::<_, i64>(8)? != 0,
                    created_at: row.get(9)?,
                })
            })? {
                recurring_bills.push(r?);
            }
        }

        let mut recurring_bill_payments = Vec::new();
        {
            let mut stmt = self.conn.prepare(
                "SELECT id, bill_id, year, month, paid_amount, paid_at, paid_epoch_day, wallet_id, linked_transaction_id
                 FROM recurring_bill_payments",
            )?;
            for r in stmt.query_map([], |row| {
                Ok(BackupRecurringBillPaymentRow {
                    id: row.get(0)?,
                    bill_id: row.get(1)?,
                    year: row.get(2)?,
                    month: row.get(3)?,
                    paid_amount: row.get(4)?,
                    paid_at: row.get(5)?,
                    paid_epoch_day: row.get(6)?,
                    wallet_id: row.get(7)?,
                    linked_transaction_id: row.get(8)?,
                })
            })? {
                recurring_bill_payments.push(r?);
            }
        }

        let mut category_budgets = Vec::new();
        {
            let mut stmt = self.conn.prepare(
                "SELECT category, monthly_limit, updated_at FROM category_budgets",
            )?;
            for r in stmt.query_map([], |row| {
                Ok(BackupCategoryBudgetRow {
                    category: row.get(0)?,
                    monthly_limit: row.get(1)?,
                    updated_at: row.get(2)?,
                })
            })? {
                category_budgets.push(r?);
            }
        }

        let payload = BackupPayload {
            app: "BuKas".to_string(),
            schema_version: schema::CURRENT_SCHEMA_VERSION,
            exported_at: Self::now_ms(),
            settings,
            wallets,
            contacts,
            debts,
            payments,
            transactions,
            installments,
            installment_terms,
            recurring_bills,
            recurring_bill_payments,
            category_budgets,
        };
        Ok(serde_json::to_string_pretty(&payload)?)
    }

    pub fn import_backup_json(&mut self, json: &str) -> Result<BTreeMap<String, usize>> {
        if json.len() > MAX_BACKUP_JSON_BYTES {
            return Err(BukasError::Validation(
                "Ukuran file backup melebihi batas 10 MB".to_string(),
            ));
        }
        let payload: BackupPayload = serde_json::from_str(json)?;
        if payload.app != "BuKas" {
            return Err(BukasError::Validation(
                "File JSON ini bukan backup resmi BuKas".to_string(),
            ));
        }
        if payload.schema_version <= 0 || payload.schema_version > schema::CURRENT_SCHEMA_VERSION {
            return Err(BukasError::Validation(
                "Versi skema backup tidak didukung".to_string(),
            ));
        }
        if payload.wallets.is_empty() {
            return Err(BukasError::Validation(
                "Backup tidak valid: minimal harus ada 1 dompet".to_string(),
            ));
        }
        if payload.wallets.len() > MAX_BACKUP_ROWS_PER_TABLE
            || payload.contacts.len() > MAX_BACKUP_ROWS_PER_TABLE
            || payload.debts.len() > MAX_BACKUP_ROWS_PER_TABLE
            || payload.payments.len() > MAX_BACKUP_ROWS_PER_TABLE
            || payload.transactions.len() > MAX_BACKUP_ROWS_PER_TABLE
            || payload.installments.len() > MAX_BACKUP_ROWS_PER_TABLE
            || payload.installment_terms.len() > MAX_BACKUP_ROWS_PER_TABLE
            || payload.recurring_bills.len() > MAX_BACKUP_ROWS_PER_TABLE
            || payload.recurring_bill_payments.len() > MAX_BACKUP_ROWS_PER_TABLE
            || payload.category_budgets.len() > MAX_BACKUP_ROWS_PER_TABLE
        {
            return Err(BukasError::Validation(
                "Jumlah baris pada file backup melebihi batas aman".to_string(),
            ));
        }

        let tx = self.conn.transaction()?;
        tx.execute("DELETE FROM recurring_bill_payments", [])?;
        tx.execute("DELETE FROM recurring_bills", [])?;
        tx.execute("DELETE FROM category_budgets", [])?;
        tx.execute("DELETE FROM installment_terms", [])?;
        tx.execute("DELETE FROM installments", [])?;
        tx.execute("DELETE FROM transactions", [])?;
        tx.execute("DELETE FROM payment_records", [])?;
        tx.execute("DELETE FROM debts", [])?;
        tx.execute("DELETE FROM contacts", [])?;
        tx.execute("DELETE FROM wallets", [])?;

        for w in &payload.wallets {
            tx.execute(
                "INSERT INTO wallets (id, name, wallet_type, color_hex, initial_balance, is_default, created_at)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)",
                params![w.id, w.name, w.wallet_type, w.color_hex, w.initial_balance, if w.is_default { 1 } else { 0 }, w.created_at],
            )?;
        }
        for c in &payload.contacts {
            tx.execute(
                "INSERT INTO contacts (id, name, name_normalized, phone_number, avatar_color_hex, note, created_at)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)",
                params![c.id, c.name, c.name_normalized, c.phone_number, c.avatar_color_hex, c.note, c.created_at],
            )?;
        }
        // Strip untrusted filesystem paths on import (paths are device-local and non-portable)
        for d in &payload.debts {
            tx.execute(
                "INSERT INTO debts (id, contact_id, direction, original_amount, remaining_amount, title, category, note,
                 created_at, created_epoch_day, due_date_epoch_day, status, receipt_image_path, settled_at, settled_epoch_day)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14, ?15)",
                params![
                    d.id, d.contact_id, d.direction, d.original_amount, d.remaining_amount,
                    d.title, d.category, d.note, d.created_at, d.created_epoch_day,
                    d.due_date_epoch_day, d.status, Option::<String>::None, d.settled_at, d.settled_epoch_day
                ],
            )?;
        }
        for p in &payload.payments {
            tx.execute(
                "INSERT INTO payment_records (id, debt_id, amount, paid_at, paid_epoch_day, method, note, receipt_image_path, offset_group_id, wallet_id)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10)",
                params![
                    p.id, p.debt_id, p.amount, p.paid_at, p.paid_epoch_day, p.method, p.note,
                    Option::<String>::None, p.offset_group_id, p.wallet_id
                ],
            )?;
        }
        for t in &payload.transactions {
            tx.execute(
                "INSERT INTO transactions (id, tx_type, amount, wallet_id, to_wallet_id, category, title, note,
                 occurred_at, occurred_epoch_day, is_debt_related, linked_debt_id, linked_payment_id, receipt_image_path)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14)",
                params![
                    t.id, t.tx_type, t.amount, t.wallet_id, t.to_wallet_id, t.category, t.title, t.note,
                    t.occurred_at, t.occurred_epoch_day, if t.is_debt_related { 1 } else { 0 },
                    t.linked_debt_id, t.linked_payment_id, Option::<String>::None
                ],
            )?;
        }
        for inst in &payload.installments {
            tx.execute(
                "INSERT INTO installments (
                    id, provider_id, provider_name, title, total_amount, monthly_amount,
                    tenor_months, due_day_of_month, start_year, start_month, note, status,
                    created_at, completed_at
                 ) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14)",
                params![
                    inst.id, inst.provider_id, inst.provider_name, inst.title,
                    inst.total_amount, inst.monthly_amount, inst.tenor_months,
                    inst.due_day_of_month, inst.start_year, inst.start_month,
                    inst.note, inst.status, inst.created_at, inst.completed_at
                ],
            )?;
        }
        // Strip untrusted receipt_image_path on imported installment terms
        for term in &payload.installment_terms {
            tx.execute(
                "INSERT INTO installment_terms (
                    id, installment_id, term_number, due_epoch_day, amount, status,
                    paid_at, paid_epoch_day, paid_amount, wallet_id, linked_transaction_id,
                    note, receipt_image_path
                 ) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13)",
                params![
                    term.id, term.installment_id, term.term_number, term.due_epoch_day,
                    term.amount, term.status, term.paid_at, term.paid_epoch_day,
                    term.paid_amount, term.wallet_id, term.linked_transaction_id,
                    term.note, Option::<String>::None
                ],
            )?;
        }
        for rb in &payload.recurring_bills {
            tx.execute(
                "INSERT INTO recurring_bills (
                    id, service_id, title, category, amount, due_day_of_month, wallet_id, note, is_active, created_at
                 ) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10)",
                params![
                    rb.id, rb.service_id, rb.title, rb.category, rb.amount,
                    rb.due_day_of_month, rb.wallet_id, rb.note, if rb.is_active { 1 } else { 0 }, rb.created_at
                ],
            )?;
        }
        for rbp in &payload.recurring_bill_payments {
            tx.execute(
                "INSERT INTO recurring_bill_payments (
                    id, bill_id, year, month, paid_amount, paid_at, paid_epoch_day, wallet_id, linked_transaction_id
                 ) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9)",
                params![
                    rbp.id, rbp.bill_id, rbp.year, rbp.month, rbp.paid_amount,
                    rbp.paid_at, rbp.paid_epoch_day, rbp.wallet_id, rbp.linked_transaction_id
                ],
            )?;
        }
        for cb in &payload.category_budgets {
            tx.execute(
                "INSERT INTO category_budgets (category, monthly_limit, updated_at) VALUES (?1, ?2, ?3)",
                params![cb.category, cb.monthly_limit, cb.updated_at],
            )?;
        }
        tx.commit()?;
        let mut sanitized_settings = payload.settings.clone();
        sanitized_settings.qris_image_path = None;
        self.update_settings(&sanitized_settings)?;

        let mut counts = BTreeMap::new();
        counts.insert("wallets".to_string(), payload.wallets.len());
        counts.insert("contacts".to_string(), payload.contacts.len());
        counts.insert("debts".to_string(), payload.debts.len());
        counts.insert("payments".to_string(), payload.payments.len());
        counts.insert("transactions".to_string(), payload.transactions.len());
        counts.insert("installments".to_string(), payload.installments.len());
        counts.insert("installmentTerms".to_string(), payload.installment_terms.len());
        counts.insert("recurringBills".to_string(), payload.recurring_bills.len());
        counts.insert("categoryBudgets".to_string(), payload.category_budgets.len());
        Ok(counts)
    }

    pub fn load_sample_data(&mut self, today_epoch_day: i64) -> Result<()> {
        let now = Self::now_ms();
        let tx = self.conn.transaction()?;
        tx.execute("DELETE FROM recurring_bill_payments", [])?;
        tx.execute("DELETE FROM recurring_bills", [])?;
        tx.execute("DELETE FROM category_budgets", [])?;
        tx.execute("DELETE FROM installment_terms", [])?;
        tx.execute("DELETE FROM installments", [])?;
        tx.execute("DELETE FROM transactions", [])?;
        tx.execute("DELETE FROM payment_records", [])?;
        tx.execute("DELETE FROM debts", [])?;
        tx.execute("DELETE FROM contacts", [])?;
        tx.execute("DELETE FROM wallets", [])?;

        // Wallets with realistic Indonesian balances
        tx.execute(
            "INSERT INTO wallets VALUES ('w_cash', 'Tunai', 'CASH', '#0F6B54', 350000, 1, ?1)",
            params![now],
        )?;
        tx.execute(
            "INSERT INTO wallets VALUES ('w_bca', 'BCA', 'BANK', '#2F5D8C', 1450000, 0, ?1)",
            params![now],
        )?;
        tx.execute(
            "INSERT INTO wallets VALUES ('w_gopay', 'GoPay', 'EWALLET', '#C98212', 420000, 0, ?1)",
            params![now],
        )?;

        // Contacts
        tx.execute(
            "INSERT INTO contacts VALUES ('c_raka', 'Raka', 'raka', '081234567890', '#0F6B54', 'Teman kantor', ?1)",
            params![now],
        )?;
        tx.execute(
            "INSERT INTO contacts VALUES ('c_dika', 'Dika', 'dika', '085612349876', '#2F5D8C', 'Anak kos', ?1)",
            params![now],
        )?;
        tx.execute(
            "INSERT INTO contacts VALUES ('c_siti', 'Bu Siti', 'bu siti', '081398765432', '#C84B31', 'Warung makan depan gang', ?1)",
            params![now],
        )?;
        tx.execute(
            "INSERT INTO contacts VALUES ('c_nisa', 'Nisa', 'nisa', '087711223344', '#6E4A8E', 'Partner proyek', ?1)",
            params![now],
        )?;

        // Debts showcasing mutual offset (Raka), overdue (Bu Siti), due soon (Dika), and settled history (Nisa)
        tx.execute(
            "INSERT INTO debts VALUES ('d_raka_1', 'c_raka', 'I_OWE', 85000, 85000, 'Patungan sate malam Minggu', 'Makan & Nongkrong', 'Ditalangin pas HP lowbat', ?1, ?2, ?3, 'ACTIVE', NULL, NULL, NULL)",
            params![now - 86_400_000 * 4, today_epoch_day - 4, today_epoch_day + 2],
        )?;
        tx.execute(
            "INSERT INTO debts VALUES ('d_raka_2', 'c_raka', 'OWED_TO_ME', 50000, 50000, 'Bensin & kopi meeting', 'Transport', 'Bisa langsung saling potong', ?1, ?2, ?3, 'ACTIVE', NULL, NULL, NULL)",
            params![now - 86_400_000 * 2, today_epoch_day - 2, today_epoch_day + 5],
        )?;
        tx.execute(
            "INSERT INTO debts VALUES ('d_dika_1', 'c_dika', 'OWED_TO_ME', 300000, 200000, 'Talangan tiket kereta', 'Transport', 'Cicil 2x, sisa Rp200rb', ?1, ?2, ?3, 'ACTIVE', NULL, NULL, NULL)",
            params![now - 86_400_000 * 6, today_epoch_day - 6, today_epoch_day + 1],
        )?;
        tx.execute(
            "INSERT INTO payment_records VALUES ('p_dika_1', 'd_dika_1', 100000, ?1, ?2, 'MANUAL', 'Cicilan pertama lewat GoPay', NULL, NULL, 'w_gopay')",
            params![now - 86_400_000 * 3, today_epoch_day - 3],
        )?;
        tx.execute(
            "INSERT INTO debts VALUES ('d_siti_1', 'c_siti', 'I_OWE', 45000, 45000, 'Bon makan siang 2 hari', 'Makan & Nongkrong', 'Lupa bawa cash kemarin', ?1, ?2, ?3, 'ACTIVE', NULL, NULL, NULL)",
            params![now - 86_400_000 * 5, today_epoch_day - 5, today_epoch_day - 1],
        )?;
        tx.execute(
            "INSERT INTO debts VALUES ('d_nisa_1', 'c_nisa', 'OWED_TO_ME', 120000, 0, 'Beli domain bareng', 'Tagihan', 'Sudah lunas tepat waktu', ?1, ?2, ?3, 'SETTLED', NULL, ?4, ?5)",
            params![now - 86_400_000 * 10, today_epoch_day - 10, today_epoch_day - 3, now - 86_400_000 * 5, today_epoch_day - 5],
        )?;
        tx.execute(
            "INSERT INTO debts VALUES ('d_nisa_2', 'c_nisa', 'OWED_TO_ME', 65000, 0, 'Snack workshop', 'Makan & Nongkrong', 'Langsung transfer', ?1, ?2, ?3, 'SETTLED', NULL, ?4, ?5)",
            params![now - 86_400_000 * 15, today_epoch_day - 15, today_epoch_day - 12, now - 86_400_000 * 13, today_epoch_day - 13],
        )?;

        // Cashflow transactions (same month as today_epoch_day)
        let today = crate::formatting::epoch_day_to_date(today_epoch_day);
        let d1 = today_epoch_day.saturating_sub(if today.day() > 3 { 3 } else { 0 });
        let d2 = today_epoch_day.saturating_sub(if today.day() > 2 { 2 } else { 0 });
        let d3 = today_epoch_day.saturating_sub(if today.day() > 1 { 1 } else { 0 });

        tx.execute(
            "INSERT INTO transactions VALUES ('t_1', 'INCOME', 5500000, 'w_bca', NULL, 'Gaji', 'Gaji bulanan', 'Masuk tepat waktu', ?1, ?2, 0, NULL, NULL, NULL)",
            params![now - 86_400_000 * 3, d1],
        )?;
        tx.execute(
            "INSERT INTO transactions VALUES ('t_2', 'EXPENSE', 1500000, 'w_bca', NULL, 'Tagihan', 'Bayar kos & WiFi', '', ?1, ?2, 0, NULL, NULL, NULL)",
            params![now - 86_400_000 * 2, d2],
        )?;
        tx.execute(
            "INSERT INTO transactions VALUES ('t_3', 'EXPENSE', 28000, 'w_gopay', NULL, 'Makan & Minum', 'Kopi gula aren', 'QRIS pagi', ?1, ?2, 0, NULL, NULL, NULL)",
            params![now - 86_400_000, d3],
        )?;
        tx.execute(
            "INSERT INTO transactions VALUES ('t_4', 'EXPENSE', 185000, 'w_cash', NULL, 'Belanja', 'Belanja mingguan dapur', 'Pasar pagi', ?1, ?2, 0, NULL, NULL, NULL)",
            params![now - 43_200_000, today_epoch_day],
        )?;
        tx.execute(
            "INSERT INTO transactions VALUES ('t_5', 'EXPENSE', 45000, 'w_gopay', NULL, 'Transport', 'Bensin Pertamax', '', ?1, ?2, 0, NULL, NULL, NULL)",
            params![now - 21_600_000, today_epoch_day],
        )?;
        tx.execute(
            "INSERT INTO transactions VALUES ('t_6', 'INCOME', 100000, 'w_gopay', NULL, 'Terima Piutang', 'Cicilan pertama Dika', '', ?1, ?2, 1, 'd_dika_1', 'p_dika_1', NULL)",
            params![now - 86_400_000 * 3, d1],
        )?;

        let sample_accounts = serde_json::to_string(&vec![
            PaymentAccountDto {
                id: "acc_bca".to_string(),
                bank_name: "BCA".to_string(),
                account_number: "1234567890".to_string(),
                account_holder: "Aku".to_string(),
            },
            PaymentAccountDto {
                id: "acc_gopay".to_string(),
                bank_name: "GoPay".to_string(),
                account_number: "081234567890".to_string(),
                account_holder: "Aku".to_string(),
            },
        ])?;
        tx.execute(
            "INSERT INTO app_settings (key, value) VALUES ('payment_accounts_json', ?1)
             ON CONFLICT(key) DO UPDATE SET value = excluded.value",
            params![sample_accounts],
        )?;
        tx.execute(
            "INSERT INTO app_settings (key, value) VALUES ('on_time_streak', '4')
             ON CONFLICT(key) DO UPDATE SET value = excluded.value",
            [],
        )?;

        // Seed 3 realistic Indonesian installments (SPayLater, Kredivo, GoPay Later)
        let sample_installments: [(&str, &str, &str, &str, i64, i64, i32, i32, i64); 3] = [
            ("inst_spay", "spaylater", "SPayLater", "Headphone Sony WH-CH720N", 1_200_000, 200_000, 6, 2, today_epoch_day + 2),
            ("inst_kredivo", "kredivo", "Kredivo", "Monitor LG 24 inch", 2_400_000, 200_000, 12, 5, today_epoch_day - 1),
            ("inst_gpl", "gopaylater", "GoPay Later", "Tiket Kereta Pulang", 900_000, 300_000, 3, 1, today_epoch_day + 10),
        ];
        for (inst_id, pid, pname, title, total, monthly, tenor, paid_cnt, first_unpaid_due) in sample_installments {
            let first_date = epoch_day_to_date(first_unpaid_due);
            let due_day = first_date.day() as i32;
            let (start_y, start_m) = add_months_ym(first_date.year(), first_date.month(), -paid_cnt);
            tx.execute(
                "INSERT INTO installments (
                    id, provider_id, provider_name, title, total_amount, monthly_amount,
                    tenor_months, due_day_of_month, start_year, start_month, note, status,
                    created_at, completed_at
                 ) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, '', 'ACTIVE', ?11, NULL)",
                params![inst_id, pid, pname, title, total, monthly, tenor, due_day, start_y, start_m, now - 86_400_000 * 30],
            )?;
            let base = total / tenor as i64;
            let remainder = total - base * tenor as i64;
            for n in 1..=tenor {
                let offset_from_unpaid = n - (paid_cnt + 1);
                let (ty, tm) = add_months_ym(first_date.year(), first_date.month(), offset_from_unpaid);
                let due = if n == paid_cnt + 1 {
                    first_unpaid_due
                } else {
                    due_epoch_day_for_ym(ty, tm, due_day)
                };
                let amt = if n == 1 { base + remainder } else { base };
                let is_paid = n <= paid_cnt;
                let term_id = format!("{}_t{}", inst_id, n);
                if is_paid {
                    tx.execute(
                        "INSERT INTO installment_terms (
                            id, installment_id, term_number, due_epoch_day, amount, status,
                            paid_at, paid_epoch_day, paid_amount, wallet_id, linked_transaction_id, note, receipt_image_path
                         ) VALUES (?1, ?2, ?3, ?4, ?5, 'PAID', ?6, ?7, ?5, 'w_bca', NULL, '', NULL)",
                        params![term_id, inst_id, n, due, amt, now - 86_400_000 * (30 * (paid_cnt - n + 1) as i64), due],
                    )?;
                } else {
                    tx.execute(
                        "INSERT INTO installment_terms (
                            id, installment_id, term_number, due_epoch_day, amount, status,
                            paid_at, paid_epoch_day, paid_amount, wallet_id, linked_transaction_id, note, receipt_image_path
                         ) VALUES (?1, ?2, ?3, ?4, ?5, 'UNPAID', NULL, NULL, NULL, NULL, NULL, '', NULL)",
                        params![term_id, inst_id, n, due, amt],
                    )?;
                }
            }
        }

        // Seed 3 recurring bills (Biznet WiFi, Listrik PLN due soon, Spotify Family)
        let pln_due = epoch_day_to_date(today_epoch_day + 2).day() as i32;
        tx.execute(
            "INSERT INTO recurring_bills VALUES ('rec_wifi', 'wifi', 'WiFi Biznet', 'Tagihan', 325000, 20, 'w_bca', '', 1, ?1)",
            params![now],
        )?;
        tx.execute(
            "INSERT INTO recurring_bills VALUES ('rec_pln', 'pln', 'Listrik PLN', 'Tagihan', 250000, ?1, 'w_bca', '', 1, ?2)",
            params![pln_due, now],
        )?;
        tx.execute(
            "INSERT INTO recurring_bills VALUES ('rec_spotify', 'spotify', 'Spotify Family', 'Hiburan', 86000, 12, 'w_gopay', '', 1, ?1)",
            params![now],
        )?;
        // Mark WiFi already paid this month so both paid & unpaid states appear
        tx.execute(
            "INSERT INTO recurring_bill_payments VALUES ('rbp_wifi', 'rec_wifi', ?1, ?2, 325000, ?3, ?4, 'w_bca', NULL)",
            params![today.year(), today.month(), now - 86_400_000 * 2, today_epoch_day - 2],
        )?;

        // Seed 3 category budgets
        tx.execute(
            "INSERT INTO category_budgets VALUES ('Makan & Minum', 800000, ?1)",
            params![now],
        )?;
        tx.execute(
            "INSERT INTO category_budgets VALUES ('Belanja', 200000, ?1)",
            params![now],
        )?;
        tx.execute(
            "INSERT INTO category_budgets VALUES ('Transport', 300000, ?1)",
            params![now],
        )?;

        tx.commit()?;
        Ok(())
    }

    // ---- Installments (Cicilan & PayLater) ----

    #[allow(clippy::too_many_arguments)]
    pub fn create_installment(
        &mut self,
        provider_id: &str,
        provider_name: &str,
        title: &str,
        total_amount: i64,
        monthly_amount: i64,
        tenor_months: i32,
        due_day_of_month: i32,
        first_unpaid_year: i32,
        first_unpaid_month: u32,
        already_paid_count: i32,
        note: &str,
    ) -> Result<String> {
        let clean_title = title.trim();
        if clean_title.is_empty() {
            return Err(BukasError::Validation("Nama barang atau cicilan wajib diisi".to_string()));
        }
        let clean_provider = provider_name.trim();
        if clean_provider.is_empty() {
            return Err(BukasError::Validation("Provider cicilan wajib diisi".to_string()));
        }
        let clean_provider_id = if provider_id.trim().is_empty() {
            "other".to_string()
        } else {
            provider_id.trim().to_lowercase()
        };
        if !(1..=120).contains(&tenor_months) {
            return Err(BukasError::Validation("Tenor harus antara 1 sampai 120 bulan".to_string()));
        }
        if !(1..=31).contains(&due_day_of_month) {
            return Err(BukasError::Validation("Tanggal jatuh tempo harus antara 1 sampai 31".to_string()));
        }
        if !(1..=12).contains(&first_unpaid_month) {
            return Err(BukasError::Validation("Bulan tagihan tidak valid".to_string()));
        }
        if already_paid_count < 0 || already_paid_count >= tenor_months {
            return Err(BukasError::Validation(
                "Jumlah cicilan yang sudah dibayar harus kurang dari tenor".to_string(),
            ));
        }
        if total_amount <= 0 || monthly_amount <= 0 {
            return Err(BukasError::Validation("Nominal cicilan harus lebih dari 0".to_string()));
        }

        let (start_year, start_month) =
            add_months_ym(first_unpaid_year, first_unpaid_month, -already_paid_count);
        let id = Self::new_id();
        let now = Self::now_ms();
        let base = total_amount / tenor_months as i64;
        let remainder = total_amount - base * tenor_months as i64;

        let tx = self.conn.transaction()?;
        tx.execute(
            "INSERT INTO installments (
                id, provider_id, provider_name, title, total_amount, monthly_amount,
                tenor_months, due_day_of_month, start_year, start_month, note, status,
                created_at, completed_at
             ) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, 'ACTIVE', ?12, NULL)",
            params![
                id,
                clean_provider_id,
                clean_provider,
                clean_title,
                total_amount,
                monthly_amount,
                tenor_months,
                due_day_of_month,
                start_year,
                start_month,
                note.trim(),
                now
            ],
        )?;

        for n in 1..=tenor_months {
            let (ty, tm) = add_months_ym(start_year, start_month, n - 1);
            let due = due_epoch_day_for_ym(ty, tm, due_day_of_month);
            let amt = if n == 1 { base + remainder } else { base };
            let is_paid = n <= already_paid_count;
            if is_paid {
                tx.execute(
                    "INSERT INTO installment_terms (
                        id, installment_id, term_number, due_epoch_day, amount, status,
                        paid_at, paid_epoch_day, paid_amount, wallet_id, linked_transaction_id, note, receipt_image_path
                     ) VALUES (?1, ?2, ?3, ?4, ?5, 'PAID', ?6, ?7, ?5, NULL, NULL, 'Riwayat sebelumnya', NULL)",
                    params![Self::new_id(), id, n, due, amt, now, due],
                )?;
            } else {
                tx.execute(
                    "INSERT INTO installment_terms (
                        id, installment_id, term_number, due_epoch_day, amount, status,
                        paid_at, paid_epoch_day, paid_amount, wallet_id, linked_transaction_id, note, receipt_image_path
                     ) VALUES (?1, ?2, ?3, ?4, ?5, 'UNPAID', NULL, NULL, NULL, NULL, NULL, '', NULL)",
                    params![Self::new_id(), id, n, due, amt],
                )?;
            }
        }

        tx.commit()?;
        Ok(id)
    }

    pub fn update_installment(
        &mut self,
        id: &str,
        provider_id: &str,
        provider_name: &str,
        title: &str,
        due_day_of_month: i32,
        note: &str,
    ) -> Result<()> {
        let clean_title = title.trim();
        if clean_title.is_empty() {
            return Err(BukasError::Validation("Nama barang atau cicilan wajib diisi".to_string()));
        }
        let clean_provider = provider_name.trim();
        if clean_provider.is_empty() {
            return Err(BukasError::Validation("Provider cicilan wajib diisi".to_string()));
        }
        if !(1..=31).contains(&due_day_of_month) {
            return Err(BukasError::Validation("Tanggal jatuh tempo harus antara 1 sampai 31".to_string()));
        }
        let clean_provider_id = if provider_id.trim().is_empty() {
            "other".to_string()
        } else {
            provider_id.trim().to_lowercase()
        };

        let tx = self.conn.transaction()?;
        let row: Option<(i32, u32)> = tx
            .query_row(
                "SELECT start_year, start_month FROM installments WHERE id = ?1",
                params![id],
                |r| Ok((r.get(0)?, r.get(1)?)),
            )
            .optional()?;
        let (start_year, start_month) =
            row.ok_or_else(|| BukasError::NotFound("Cicilan tidak ditemukan".to_string()))?;

        tx.execute(
            "UPDATE installments
             SET provider_id = ?1, provider_name = ?2, title = ?3, due_day_of_month = ?4, note = ?5
             WHERE id = ?6",
            params![clean_provider_id, clean_provider, clean_title, due_day_of_month, note.trim(), id],
        )?;

        let mut unpaid_terms = Vec::new();
        {
            let mut stmt = tx.prepare(
                "SELECT id, term_number FROM installment_terms
                 WHERE installment_id = ?1 AND status = 'UNPAID'",
            )?;
            for r in stmt.query_map(params![id], |r| Ok((r.get::<_, String>(0)?, r.get::<_, i32>(1)?)))? {
                unpaid_terms.push(r?);
            }
        }
        for (term_id, term_num) in unpaid_terms {
            let (ty, tm) = add_months_ym(start_year, start_month, term_num - 1);
            let new_due = due_epoch_day_for_ym(ty, tm, due_day_of_month);
            tx.execute(
                "UPDATE installment_terms SET due_epoch_day = ?1 WHERE id = ?2",
                params![new_due, term_id],
            )?;
        }

        tx.commit()?;
        Ok(())
    }

    #[allow(clippy::too_many_arguments)]
    pub fn pay_installment_term(
        &mut self,
        term_id: &str,
        paid_amount: i64,
        paid_epoch_day: i64,
        affect_wallet: bool,
        wallet_id: Option<&str>,
        note: &str,
        receipt_image_path: Option<&str>,
    ) -> Result<()> {
        if paid_amount <= 0 {
            return Err(BukasError::Validation("Nominal pembayaran harus lebih dari 0".to_string()));
        }
        let chosen_wallet = if affect_wallet {
            Some(match wallet_id {
                Some(w) if !w.trim().is_empty() => w.to_string(),
                _ => self.default_wallet_id()?,
            })
        } else {
            None
        };
        let receipt = receipt_image_path.filter(|s| !s.trim().is_empty());
        let now = Self::now_ms();

        let tx = self.conn.transaction()?;
        let row: Option<(String, i32, i64, String, String, String, i32)> = tx
            .query_row(
                "SELECT t.installment_id, t.term_number, t.due_epoch_day, t.status,
                        i.provider_name, i.title, i.tenor_months
                 FROM installment_terms t
                 JOIN installments i ON i.id = t.installment_id
                 WHERE t.id = ?1",
                params![term_id],
                |r| {
                    Ok((
                        r.get(0)?,
                        r.get(1)?,
                        r.get(2)?,
                        r.get(3)?,
                        r.get(4)?,
                        r.get(5)?,
                        r.get(6)?,
                    ))
                },
            )
            .optional()?;
        let (inst_id, term_num, due_day, status_str, provider_name, title, tenor_months) =
            row.ok_or_else(|| BukasError::NotFound("Tagihan cicilan tidak ditemukan".to_string()))?;

        if status_str == "PAID" {
            return Err(BukasError::Validation("Cicilan ini sudah dibayar".to_string()));
        }

        let linked_tx_id = if let Some(ref wid) = chosen_wallet {
            let tx_id = Self::new_id();
            let tx_title = format!("Cicilan {} - {} ({}/{})", provider_name, title, term_num, tenor_months);
            tx.execute(
                "INSERT INTO transactions (
                    id, tx_type, amount, wallet_id, to_wallet_id, category, title, note,
                    occurred_at, occurred_epoch_day, is_debt_related, linked_debt_id, linked_payment_id, receipt_image_path
                 ) VALUES (?1, 'EXPENSE', ?2, ?3, NULL, 'Cicilan', ?4, ?5, ?6, ?7, 0, NULL, NULL, ?8)",
                params![tx_id, paid_amount, wid, tx_title, note.trim(), now, paid_epoch_day, receipt],
            )?;
            Some(tx_id)
        } else {
            None
        };

        tx.execute(
            "UPDATE installment_terms
             SET status = 'PAID', paid_at = ?1, paid_epoch_day = ?2, paid_amount = ?3,
                 wallet_id = ?4, linked_transaction_id = ?5, note = ?6, receipt_image_path = ?7
             WHERE id = ?8",
            params![now, paid_epoch_day, paid_amount, chosen_wallet, linked_tx_id, note.trim(), receipt, term_id],
        )?;

        let unpaid_left: i64 = tx.query_row(
            "SELECT COUNT(*) FROM installment_terms WHERE installment_id = ?1 AND status = 'UNPAID'",
            params![inst_id],
            |r| r.get(0),
        )?;
        if unpaid_left == 0 {
            tx.execute(
                "UPDATE installments SET status = 'COMPLETED', completed_at = ?1 WHERE id = ?2",
                params![now, inst_id],
            )?;
        }

        if paid_epoch_day <= due_day {
            let current_streak: i32 = tx
                .query_row(
                    "SELECT value FROM app_settings WHERE key = 'on_time_streak'",
                    [],
                    |r| r.get::<_, String>(0),
                )
                .optional()?
                .and_then(|v| v.parse().ok())
                .unwrap_or(0);
            tx.execute(
                "INSERT INTO app_settings (key, value) VALUES ('on_time_streak', ?1)
                 ON CONFLICT(key) DO UPDATE SET value = excluded.value",
                params![(current_streak + 1).to_string()],
            )?;
        }

        tx.commit()?;
        Ok(())
    }

    pub fn pay_all_installment_terms(
        &mut self,
        installment_id: &str,
        paid_epoch_day: i64,
        affect_wallet: bool,
        wallet_id: Option<&str>,
        note: &str,
        receipt_image_path: Option<&str>,
    ) -> Result<()> {
        let chosen_wallet = if affect_wallet {
            Some(match wallet_id {
                Some(w) if !w.trim().is_empty() => w.to_string(),
                _ => self.default_wallet_id()?,
            })
        } else {
            None
        };
        let receipt = receipt_image_path.filter(|s| !s.trim().is_empty());
        let now = Self::now_ms();

        let tx = self.conn.transaction()?;
        let plan_row: Option<(String, String)> = tx
            .query_row(
                "SELECT provider_name, title FROM installments WHERE id = ?1",
                params![installment_id],
                |r| Ok((r.get(0)?, r.get(1)?)),
            )
            .optional()?;
        let (provider_name, title) =
            plan_row.ok_or_else(|| BukasError::NotFound("Cicilan tidak ditemukan".to_string()))?;

        let mut unpaid: Vec<(String, i64)> = Vec::new();
        {
            let mut stmt = tx.prepare(
                "SELECT id, amount FROM installment_terms
                 WHERE installment_id = ?1 AND status = 'UNPAID'
                 ORDER BY term_number ASC",
            )?;
            for r in stmt.query_map(params![installment_id], |r| Ok((r.get(0)?, r.get(1)?)))? {
                unpaid.push(r?);
            }
        }
        if unpaid.is_empty() {
            return Err(BukasError::Validation("Semua cicilan sudah lunas".to_string()));
        }

        let total_unpaid: i64 = unpaid.iter().fold(0i64, |acc, (_, a)| acc.saturating_add(*a));
        let linked_tx_id = if let Some(ref wid) = chosen_wallet {
            let tx_id = Self::new_id();
            let tx_title = format!("Pelunasan {} - {}", provider_name, title);
            tx.execute(
                "INSERT INTO transactions (
                    id, tx_type, amount, wallet_id, to_wallet_id, category, title, note,
                    occurred_at, occurred_epoch_day, is_debt_related, linked_debt_id, linked_payment_id, receipt_image_path
                 ) VALUES (?1, 'EXPENSE', ?2, ?3, NULL, 'Cicilan', ?4, ?5, ?6, ?7, 0, NULL, NULL, ?8)",
                params![tx_id, total_unpaid, wid, tx_title, note.trim(), now, paid_epoch_day, receipt],
            )?;
            Some(tx_id)
        } else {
            None
        };

        for (idx, (term_id, amt)) in unpaid.iter().enumerate() {
            let term_tx = if idx == 0 { linked_tx_id.as_deref() } else { None };
            tx.execute(
                "UPDATE installment_terms
                 SET status = 'PAID', paid_at = ?1, paid_epoch_day = ?2, paid_amount = ?3,
                     wallet_id = ?4, linked_transaction_id = ?5, note = ?6, receipt_image_path = ?7
                 WHERE id = ?8",
                params![now, paid_epoch_day, amt, chosen_wallet, term_tx, note.trim(), receipt, term_id],
            )?;
        }

        tx.execute(
            "UPDATE installments SET status = 'COMPLETED', completed_at = ?1 WHERE id = ?2",
            params![now, installment_id],
        )?;

        tx.commit()?;
        Ok(())
    }

    pub fn unpay_installment_term(&mut self, term_id: &str) -> Result<()> {
        let tx = self.conn.transaction()?;
        let row: Option<(String, String, Option<String>)> = tx
            .query_row(
                "SELECT installment_id, status, linked_transaction_id FROM installment_terms WHERE id = ?1",
                params![term_id],
                |r| Ok((r.get(0)?, r.get(1)?, r.get(2)?)),
            )
            .optional()?;
        let (inst_id, status_str, linked_tx_id) =
            row.ok_or_else(|| BukasError::NotFound("Tagihan cicilan tidak ditemukan".to_string()))?;

        if status_str != "PAID" {
            return Err(BukasError::Validation("Cicilan ini belum dibayar".to_string()));
        }

        tx.execute(
            "UPDATE installment_terms
             SET status = 'UNPAID', paid_at = NULL, paid_epoch_day = NULL, paid_amount = NULL,
                 wallet_id = NULL, linked_transaction_id = NULL, note = '', receipt_image_path = NULL
             WHERE id = ?1",
            params![term_id],
        )?;

        if let Some(tx_id) = linked_tx_id {
            tx.execute("DELETE FROM transactions WHERE id = ?1", params![tx_id])?;
        }

        tx.execute(
            "UPDATE installments SET status = 'ACTIVE', completed_at = NULL WHERE id = ?1",
            params![inst_id],
        )?;

        tx.commit()?;
        Ok(())
    }

    pub fn delete_installment(&self, id: &str) -> Result<()> {
        let changed = self.conn.execute("DELETE FROM installments WHERE id = ?1", params![id])?;
        if changed == 0 {
            return Err(BukasError::NotFound("Cicilan tidak ditemukan".to_string()));
        }
        Ok(())
    }

    fn fetch_installment_plans(&self, today_epoch_day: i64, filter_id: Option<&str>) -> Result<Vec<InstallmentPlanDto>> {
        let sql = if filter_id.is_some() {
            "SELECT id, provider_id, provider_name, title, total_amount, monthly_amount,
                    tenor_months, due_day_of_month, start_year, start_month, note, status,
                    created_at, completed_at
             FROM installments WHERE id = ?1"
        } else {
            "SELECT id, provider_id, provider_name, title, total_amount, monthly_amount,
                    tenor_months, due_day_of_month, start_year, start_month, note, status,
                    created_at, completed_at
             FROM installments ORDER BY created_at DESC"
        };

        let mut stmt = self.conn.prepare(sql)?;
        let raw_plans: Vec<(String, String, String, String, i64, i64, i32, i32, i32, u32, String, String, i64, Option<i64>)> =
            if let Some(id) = filter_id {
                stmt.query_map(params![id], |r| {
                    Ok((
                        r.get(0)?, r.get(1)?, r.get(2)?, r.get(3)?, r.get(4)?, r.get(5)?,
                        r.get(6)?, r.get(7)?, r.get(8)?, r.get(9)?, r.get(10)?, r.get(11)?,
                        r.get(12)?, r.get(13)?,
                    ))
                })?.collect::<std::result::Result<Vec<_>, _>>()?
            } else {
                stmt.query_map([], |r| {
                    Ok((
                        r.get(0)?, r.get(1)?, r.get(2)?, r.get(3)?, r.get(4)?, r.get(5)?,
                        r.get(6)?, r.get(7)?, r.get(8)?, r.get(9)?, r.get(10)?, r.get(11)?,
                        r.get(12)?, r.get(13)?,
                    ))
                })?.collect::<std::result::Result<Vec<_>, _>>()?
            };

        let mut term_stmt = self.conn.prepare(
            "SELECT t.id, t.installment_id, t.term_number, t.due_epoch_day, t.amount, t.status,
                    t.paid_at, t.paid_epoch_day, t.paid_amount, t.wallet_id, w.name,
                    t.linked_transaction_id, t.note, t.receipt_image_path
             FROM installment_terms t
             LEFT JOIN wallets w ON w.id = t.wallet_id
             WHERE t.installment_id = ?1
             ORDER BY t.term_number ASC",
        )?;

        let mut out = Vec::with_capacity(raw_plans.len());
        for (id, provider_id, provider_name, title, total_amount, monthly_amount, tenor_months, due_day, start_y, start_m, note, status_str, created_at, completed_at) in raw_plans {
            let terms: Vec<InstallmentTermDto> = term_stmt
                .query_map(params![id], |r| {
                    let st: String = r.get(5)?;
                    Ok(InstallmentTermDto {
                        id: r.get(0)?,
                        installment_id: r.get(1)?,
                        term_number: r.get(2)?,
                        due_epoch_day: r.get(3)?,
                        amount: r.get(4)?,
                        status: InstallmentTermStatus::from_str(&st),
                        paid_at: r.get(6)?,
                        paid_epoch_day: r.get(7)?,
                        paid_amount: r.get(8)?,
                        wallet_id: r.get(9)?,
                        wallet_name: r.get(10)?,
                        linked_transaction_id: r.get(11)?,
                        note: r.get(12)?,
                        receipt_image_path: r.get(13)?,
                    })
                })?
                .collect::<std::result::Result<Vec<_>, _>>()?;

            let mut paid_count = 0i32;
            let mut remaining_count = 0i32;
            let mut paid_amount = 0i64;
            let mut remaining_amount = 0i64;
            let mut next_unpaid_term_id = None;
            let mut next_unpaid_term_number = None;
            let mut next_due_epoch_day = None;
            let mut next_due_amount = None;
            let mut overdue_count = 0i32;

            for t in &terms {
                if t.status == InstallmentTermStatus::Paid {
                    paid_count += 1;
                    paid_amount = paid_amount.saturating_add(t.amount);
                } else {
                    remaining_count += 1;
                    remaining_amount = remaining_amount.saturating_add(t.amount);
                    if t.due_epoch_day < today_epoch_day {
                        overdue_count += 1;
                    }
                    if next_unpaid_term_id.is_none() {
                        next_unpaid_term_id = Some(t.id.clone());
                        next_unpaid_term_number = Some(t.term_number);
                        next_due_epoch_day = Some(t.due_epoch_day);
                        next_due_amount = Some(t.amount);
                    }
                }
            }

            let status = if remaining_count == 0 {
                InstallmentStatus::Completed
            } else {
                InstallmentStatus::from_str(&status_str)
            };

            out.push(InstallmentPlanDto {
                id,
                provider_id,
                provider_name,
                title,
                total_amount,
                monthly_amount,
                tenor_months,
                due_day_of_month: due_day,
                start_year: start_y,
                start_month: start_m,
                note,
                status,
                created_at,
                completed_at,
                paid_count,
                remaining_count,
                paid_amount,
                remaining_amount,
                next_unpaid_term_id,
                next_unpaid_term_number,
                next_due_epoch_day,
                next_due_amount,
                overdue_count,
                terms,
            });
        }
        Ok(out)
    }

    pub fn get_installment_detail(&self, id: &str, today_epoch_day: i64) -> Result<InstallmentPlanDto> {
        self.fetch_installment_plans(today_epoch_day, Some(id))?
            .into_iter()
            .next()
            .ok_or_else(|| BukasError::NotFound("Cicilan tidak ditemukan".to_string()))
    }

    pub fn get_installments_summary(
        &self,
        today_epoch_day: i64,
        year: i32,
        month: u32,
        provider_filter: Option<&str>,
    ) -> Result<InstallmentsSummaryDto> {
        let all_plans = self.fetch_installment_plans(today_epoch_day, None)?;
        let (_m_start, m_end) = month_epoch_day_range(year, month);
        let filter_clean = provider_filter
            .map(|s| s.trim().to_lowercase())
            .filter(|s| !s.is_empty());

        let mut total_remaining_amount = 0i64;
        let mut total_original_amount = 0i64;
        let mut total_paid_amount = 0i64;
        let mut due_this_month_amount = 0i64;
        let mut overdue_count = 0i64;
        let mut due_soon_count = 0i64;

        let mut provider_map: BTreeMap<String, InstallmentProviderSummaryDto> = BTreeMap::new();
        let mut active_all = Vec::new();
        let mut completed_all = Vec::new();
        let mut schedule_map: BTreeMap<(i32, u32), Vec<InstallmentScheduleItemDto>> = BTreeMap::new();

        for plan in all_plans {
            if plan.status == InstallmentStatus::Active {
                total_remaining_amount = total_remaining_amount.saturating_add(plan.remaining_amount);
                total_original_amount = total_original_amount.saturating_add(plan.total_amount);
                total_paid_amount = total_paid_amount.saturating_add(plan.paid_amount);

                let entry = provider_map
                    .entry(plan.provider_id.clone())
                    .or_insert_with(|| InstallmentProviderSummaryDto {
                        provider_id: plan.provider_id.clone(),
                        provider_name: plan.provider_name.clone(),
                        active_count: 0,
                        due_this_month_amount: 0,
                        remaining_amount: 0,
                        next_due_epoch_day: None,
                    });
                entry.active_count += 1;
                entry.remaining_amount = entry.remaining_amount.saturating_add(plan.remaining_amount);

                for t in &plan.terms {
                    if t.status == InstallmentTermStatus::Unpaid {
                        if t.due_epoch_day <= m_end {
                            due_this_month_amount = due_this_month_amount.saturating_add(t.amount);
                            entry.due_this_month_amount =
                                entry.due_this_month_amount.saturating_add(t.amount);
                        }
                        if t.due_epoch_day < today_epoch_day {
                            overdue_count += 1;
                        } else if t.due_epoch_day <= today_epoch_day + 3 {
                            due_soon_count += 1;
                        }
                        entry.next_due_epoch_day = Some(match entry.next_due_epoch_day {
                            None => t.due_epoch_day,
                            Some(cur) => cur.min(t.due_epoch_day),
                        });

                        let include_in_schedule = filter_clean
                            .as_deref()
                            .map(|pf| plan.provider_id == pf)
                            .unwrap_or(true);
                        if include_in_schedule {
                            let d = epoch_day_to_date(t.due_epoch_day);
                            schedule_map
                                .entry((d.year(), d.month()))
                                .or_default()
                                .push(InstallmentScheduleItemDto {
                                    term_id: t.id.clone(),
                                    installment_id: plan.id.clone(),
                                    provider_id: plan.provider_id.clone(),
                                    provider_name: plan.provider_name.clone(),
                                    title: plan.title.clone(),
                                    term_number: t.term_number,
                                    tenor_months: plan.tenor_months,
                                    due_epoch_day: t.due_epoch_day,
                                    amount: t.amount,
                                    is_overdue: t.due_epoch_day < today_epoch_day,
                                });
                        }
                    }
                }
                active_all.push(plan);
            } else {
                completed_all.push(plan);
            }
        }

        let active_count = active_all.len() as i64;
        let completed_count = completed_all.len() as i64;

        let mut providers: Vec<InstallmentProviderSummaryDto> = provider_map.into_values().collect();
        providers.sort_by(|a, b| {
            b.due_this_month_amount
                .cmp(&a.due_this_month_amount)
                .then(b.remaining_amount.cmp(&a.remaining_amount))
                .then(a.provider_name.cmp(&b.provider_name))
        });

        let mut active_plans: Vec<InstallmentPlanDto> = active_all
            .into_iter()
            .filter(|p| filter_clean.as_deref().map(|pf| p.provider_id == pf).unwrap_or(true))
            .collect();
        active_plans.sort_by(|a, b| {
            a.next_due_epoch_day
                .unwrap_or(i64::MAX)
                .cmp(&b.next_due_epoch_day.unwrap_or(i64::MAX))
                .then(b.remaining_amount.cmp(&a.remaining_amount))
        });

        let mut completed_plans: Vec<InstallmentPlanDto> = completed_all
            .into_iter()
            .filter(|p| filter_clean.as_deref().map(|pf| p.provider_id == pf).unwrap_or(true))
            .collect();
        completed_plans.sort_by(|a, b| b.completed_at.unwrap_or(0).cmp(&a.completed_at.unwrap_or(0)));

        let monthly_schedule: Vec<InstallmentMonthlyScheduleDto> = schedule_map
            .into_iter()
            .map(|((y, m), mut items)| {
                items.sort_by(|a, b| {
                    a.due_epoch_day
                        .cmp(&b.due_epoch_day)
                        .then(a.provider_name.cmp(&b.provider_name))
                });
                let total_amount = items.iter().fold(0i64, |acc, i| acc.saturating_add(i.amount));
                let term_count = items.len() as i64;
                InstallmentMonthlyScheduleDto {
                    year: y,
                    month: m,
                    total_amount,
                    term_count,
                    items,
                }
            })
            .collect();

        Ok(InstallmentsSummaryDto {
            year,
            month,
            total_remaining_amount,
            total_original_amount,
            total_paid_amount,
            due_this_month_amount,
            overdue_count,
            due_soon_count,
            active_count,
            completed_count,
            providers,
            active_plans,
            completed_plans,
            monthly_schedule,
        })
    }

    // ---- Recurring Bills & Subscriptions ----

    pub fn list_recurring_bills(
        &self,
        today_epoch_day: i64,
        year: i32,
        month: u32,
    ) -> Result<RecurringBillsSummaryDto> {
        let mut stmt = self.conn.prepare(
            "SELECT b.id, b.service_id, b.title, b.category, b.amount, b.due_day_of_month,
                    b.wallet_id, w.name, b.note, b.is_active, b.created_at,
                    p.paid_epoch_day, p.paid_amount
             FROM recurring_bills b
             LEFT JOIN wallets w ON w.id = b.wallet_id
             LEFT JOIN recurring_bill_payments p
               ON p.bill_id = b.id AND p.year = ?1 AND p.month = ?2
             ORDER BY b.is_active DESC, b.due_day_of_month ASC, b.title ASC",
        )?;

        let rows = stmt.query_map(params![year, month], |r| {
            let is_active: i64 = r.get(9)?;
            let due_day: i32 = r.get(5)?;
            let paid_day: Option<i64> = r.get(11)?;
            let paid_amt: Option<i64> = r.get(12)?;
            let due_epoch = due_epoch_day_for_ym(year, month, due_day);
            let is_paid = paid_day.is_some();
            Ok(RecurringBillDto {
                id: r.get(0)?,
                service_id: r.get(1)?,
                title: r.get(2)?,
                category: r.get(3)?,
                amount: r.get(4)?,
                due_day_of_month: due_day,
                wallet_id: r.get(6)?,
                wallet_name: r.get(7)?,
                note: r.get(8)?,
                is_active: is_active != 0,
                created_at: r.get(10)?,
                due_epoch_day_this_month: due_epoch,
                is_paid_this_month: is_paid,
                paid_epoch_day_this_month: paid_day,
                paid_amount_this_month: paid_amt,
                is_overdue: is_active != 0 && !is_paid && due_epoch < today_epoch_day,
            })
        })?;

        let mut bills = Vec::new();
        let mut active_count = 0i64;
        let mut paid_count_this_month = 0i64;
        let mut unpaid_count_this_month = 0i64;
        let mut total_monthly_amount = 0i64;
        let mut unpaid_this_month_amount = 0i64;

        for r in rows {
            let b = r?;
            if b.is_active {
                active_count += 1;
                total_monthly_amount = total_monthly_amount.saturating_add(b.amount);
                if b.is_paid_this_month {
                    paid_count_this_month += 1;
                } else {
                    unpaid_count_this_month += 1;
                    unpaid_this_month_amount = unpaid_this_month_amount.saturating_add(b.amount);
                }
            }
            bills.push(b);
        }

        bills.sort_by(|a, b| {
            b.is_active
                .cmp(&a.is_active)
                .then(a.is_paid_this_month.cmp(&b.is_paid_this_month))
                .then(a.due_epoch_day_this_month.cmp(&b.due_epoch_day_this_month))
        });

        Ok(RecurringBillsSummaryDto {
            year,
            month,
            active_count,
            paid_count_this_month,
            unpaid_count_this_month,
            total_monthly_amount,
            unpaid_this_month_amount,
            bills,
        })
    }

    #[allow(clippy::too_many_arguments)]
    pub fn create_recurring_bill(
        &mut self,
        service_id: &str,
        title: &str,
        category: &str,
        amount: i64,
        due_day_of_month: i32,
        wallet_id: Option<&str>,
        note: &str,
    ) -> Result<String> {
        let clean_title = title.trim();
        if clean_title.is_empty() {
            return Err(BukasError::Validation("Nama tagihan wajib diisi".to_string()));
        }
        if amount <= 0 {
            return Err(BukasError::Validation("Nominal tagihan harus lebih dari 0".to_string()));
        }
        if !(1..=31).contains(&due_day_of_month) {
            return Err(BukasError::Validation("Tanggal jatuh tempo harus 1 sampai 31".to_string()));
        }
        let sid = if service_id.trim().is_empty() { "other" } else { service_id.trim() };
        let cat = if category.trim().is_empty() { "Tagihan" } else { category.trim() };
        let wid = wallet_id.filter(|s| !s.trim().is_empty());
        let id = Self::new_id();
        self.conn.execute(
            "INSERT INTO recurring_bills (
                id, service_id, title, category, amount, due_day_of_month, wallet_id, note, is_active, created_at
             ) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, 1, ?9)",
            params![id, sid, clean_title, cat, amount, due_day_of_month, wid, note.trim(), Self::now_ms()],
        )?;
        Ok(id)
    }

    #[allow(clippy::too_many_arguments)]
    pub fn update_recurring_bill(
        &mut self,
        id: &str,
        service_id: &str,
        title: &str,
        category: &str,
        amount: i64,
        due_day_of_month: i32,
        wallet_id: Option<&str>,
        note: &str,
        is_active: bool,
    ) -> Result<()> {
        let clean_title = title.trim();
        if clean_title.is_empty() {
            return Err(BukasError::Validation("Nama tagihan wajib diisi".to_string()));
        }
        if amount <= 0 {
            return Err(BukasError::Validation("Nominal tagihan harus lebih dari 0".to_string()));
        }
        if !(1..=31).contains(&due_day_of_month) {
            return Err(BukasError::Validation("Tanggal jatuh tempo harus 1 sampai 31".to_string()));
        }
        let sid = if service_id.trim().is_empty() { "other" } else { service_id.trim() };
        let cat = if category.trim().is_empty() { "Tagihan" } else { category.trim() };
        let wid = wallet_id.filter(|s| !s.trim().is_empty());
        let changed = self.conn.execute(
            "UPDATE recurring_bills
             SET service_id = ?1, title = ?2, category = ?3, amount = ?4,
                 due_day_of_month = ?5, wallet_id = ?6, note = ?7, is_active = ?8
             WHERE id = ?9",
            params![sid, clean_title, cat, amount, due_day_of_month, wid, note.trim(), if is_active { 1 } else { 0 }, id],
        )?;
        if changed == 0 {
            return Err(BukasError::NotFound("Tagihan rutin tidak ditemukan".to_string()));
        }
        Ok(())
    }

    #[allow(clippy::too_many_arguments)]
    pub fn pay_recurring_bill(
        &mut self,
        bill_id: &str,
        year: i32,
        month: u32,
        paid_amount: i64,
        paid_epoch_day: i64,
        affect_wallet: bool,
        wallet_id: Option<&str>,
        note: &str,
    ) -> Result<()> {
        if paid_amount <= 0 {
            return Err(BukasError::Validation("Nominal pembayaran harus lebih dari 0".to_string()));
        }
        let chosen_wallet = if affect_wallet {
            Some(match wallet_id {
                Some(w) if !w.trim().is_empty() => w.to_string(),
                _ => self.default_wallet_id()?,
            })
        } else {
            None
        };
        let now = Self::now_ms();
        let tx = self.conn.transaction()?;
        let row: Option<(String, String)> = tx
            .query_row(
                "SELECT title, category FROM recurring_bills WHERE id = ?1",
                params![bill_id],
                |r| Ok((r.get(0)?, r.get(1)?)),
            )
            .optional()?;
        let (title, category) =
            row.ok_or_else(|| BukasError::NotFound("Tagihan rutin tidak ditemukan".to_string()))?;

        let already: Option<String> = tx
            .query_row(
                "SELECT id FROM recurring_bill_payments WHERE bill_id = ?1 AND year = ?2 AND month = ?3",
                params![bill_id, year, month],
                |r| r.get(0),
            )
            .optional()?;
        if already.is_some() {
            return Err(BukasError::Validation("Tagihan bulan ini sudah dibayar".to_string()));
        }

        let linked_tx_id = if let Some(ref wid) = chosen_wallet {
            let tx_id = Self::new_id();
            tx.execute(
                "INSERT INTO transactions (
                    id, tx_type, amount, wallet_id, to_wallet_id, category, title, note,
                    occurred_at, occurred_epoch_day, is_debt_related, linked_debt_id, linked_payment_id, receipt_image_path
                 ) VALUES (?1, 'EXPENSE', ?2, ?3, NULL, ?4, ?5, ?6, ?7, ?8, 0, NULL, NULL, NULL)",
                params![tx_id, paid_amount, wid, category, format!("Tagihan {}", title), note.trim(), now, paid_epoch_day],
            )?;
            Some(tx_id)
        } else {
            None
        };

        tx.execute(
            "INSERT INTO recurring_bill_payments (
                id, bill_id, year, month, paid_amount, paid_at, paid_epoch_day, wallet_id, linked_transaction_id
             ) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9)",
            params![Self::new_id(), bill_id, year, month, paid_amount, now, paid_epoch_day, chosen_wallet, linked_tx_id],
        )?;
        tx.commit()?;
        Ok(())
    }

    pub fn unpay_recurring_bill(&mut self, bill_id: &str, year: i32, month: u32) -> Result<()> {
        let tx = self.conn.transaction()?;
        let row: Option<(String, Option<String>)> = tx
            .query_row(
                "SELECT id, linked_transaction_id FROM recurring_bill_payments WHERE bill_id = ?1 AND year = ?2 AND month = ?3",
                params![bill_id, year, month],
                |r| Ok((r.get(0)?, r.get(1)?)),
            )
            .optional()?;
        let (pay_id, linked_tx_id) =
            row.ok_or_else(|| BukasError::NotFound("Pembayaran bulan ini tidak ditemukan".to_string()))?;

        tx.execute("DELETE FROM recurring_bill_payments WHERE id = ?1", params![pay_id])?;
        if let Some(tx_id) = linked_tx_id {
            tx.execute("DELETE FROM transactions WHERE id = ?1", params![tx_id])?;
        }
        tx.commit()?;
        Ok(())
    }

    pub fn delete_recurring_bill(&self, id: &str) -> Result<()> {
        let changed = self.conn.execute("DELETE FROM recurring_bills WHERE id = ?1", params![id])?;
        if changed == 0 {
            return Err(BukasError::NotFound("Tagihan rutin tidak ditemukan".to_string()));
        }
        Ok(())
    }

    // ---- Category Budgets ----

    pub fn list_category_budgets_for_month(
        &self,
        year: i32,
        month: u32,
    ) -> Result<Vec<CategoryBudgetStatusDto>> {
        let (m_start, m_end) = month_epoch_day_range(year, month);
        let mut stmt = self.conn.prepare(
            "SELECT b.category, b.monthly_limit,
                    COALESCE((
                        SELECT SUM(t.amount) FROM transactions t
                        WHERE t.tx_type = 'EXPENSE' AND t.is_debt_related = 0
                          AND t.occurred_epoch_day BETWEEN ?1 AND ?2
                          AND LOWER(TRIM(t.category)) = LOWER(TRIM(b.category))
                    ), 0) AS spent
             FROM category_budgets b",
        )?;
        let rows = stmt.query_map(params![m_start, m_end], |r| {
            let category: String = r.get(0)?;
            let monthly_limit: i64 = r.get(1)?;
            let spent: i64 = r.get(2)?;
            let percent = if monthly_limit > 0 {
                (spent as f64 / monthly_limit as f64 * 1000.0).round() / 10.0
            } else {
                0.0
            };
            Ok(CategoryBudgetStatusDto {
                category,
                monthly_limit,
                spent_amount: spent,
                remaining_amount: monthly_limit.saturating_sub(spent),
                percent_used: percent,
            })
        })?;
        let mut list = Vec::new();
        for r in rows {
            list.push(r?);
        }
        list.sort_by(|a, b| {
            b.percent_used
                .partial_cmp(&a.percent_used)
                .unwrap_or(std::cmp::Ordering::Equal)
                .then(a.category.cmp(&b.category))
        });
        Ok(list)
    }

    pub fn set_category_budget(&self, category: &str, monthly_limit: i64) -> Result<()> {
        let clean = category.trim();
        if clean.is_empty() {
            return Err(BukasError::Validation("Kategori wajib diisi".to_string()));
        }
        if monthly_limit <= 0 {
            return Err(BukasError::Validation("Batas anggaran harus lebih dari 0".to_string()));
        }
        self.conn.execute(
            "INSERT INTO category_budgets (category, monthly_limit, updated_at)
             VALUES (?1, ?2, ?3)
             ON CONFLICT(category) DO UPDATE SET monthly_limit = excluded.monthly_limit, updated_at = excluded.updated_at",
            params![clean, monthly_limit, Self::now_ms()],
        )?;
        Ok(())
    }

    pub fn delete_category_budget(&self, category: &str) -> Result<()> {
        self.conn.execute("DELETE FROM category_budgets WHERE category = ?1", params![category.trim()])?;
        Ok(())
    }
}
