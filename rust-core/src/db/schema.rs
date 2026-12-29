use rusqlite::Connection;

use crate::error::Result;

pub const CURRENT_SCHEMA_VERSION: i32 = 3;

pub fn migrate(conn: &Connection) -> Result<()> {
    conn.execute_batch(
        "PRAGMA journal_mode = WAL;
         PRAGMA foreign_keys = ON;
         PRAGMA busy_timeout = 5000;",
    )?;

    let user_version: i32 = conn.query_row("PRAGMA user_version", [], |row| row.get(0))?;
    if user_version < 1 {
        conn.execute_batch(
            "
            CREATE TABLE IF NOT EXISTS wallets (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                wallet_type TEXT NOT NULL CHECK(wallet_type IN ('CASH', 'BANK', 'EWALLET')),
                color_hex TEXT NOT NULL,
                initial_balance INTEGER NOT NULL DEFAULT 0,
                is_default INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            );

            CREATE TABLE IF NOT EXISTS contacts (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                name_normalized TEXT NOT NULL UNIQUE,
                phone_number TEXT NOT NULL DEFAULT '',
                avatar_color_hex TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            );

            CREATE TABLE IF NOT EXISTS debts (
                id TEXT PRIMARY KEY NOT NULL,
                contact_id TEXT NOT NULL,
                direction TEXT NOT NULL CHECK(direction IN ('I_OWE', 'OWED_TO_ME')),
                original_amount INTEGER NOT NULL CHECK(original_amount > 0),
                remaining_amount INTEGER NOT NULL CHECK(remaining_amount >= 0),
                title TEXT NOT NULL,
                category TEXT NOT NULL DEFAULT 'Lainnya',
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                created_epoch_day INTEGER NOT NULL,
                due_date_epoch_day INTEGER,
                status TEXT NOT NULL CHECK(status IN ('ACTIVE', 'SETTLED')) DEFAULT 'ACTIVE',
                receipt_image_path TEXT,
                settled_at INTEGER,
                settled_epoch_day INTEGER,
                FOREIGN KEY(contact_id) REFERENCES contacts(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS payment_records (
                id TEXT PRIMARY KEY NOT NULL,
                debt_id TEXT NOT NULL,
                amount INTEGER NOT NULL CHECK(amount > 0),
                paid_at INTEGER NOT NULL,
                paid_epoch_day INTEGER NOT NULL,
                method TEXT NOT NULL CHECK(method IN ('MANUAL', 'MUTUAL_OFFSET')),
                note TEXT NOT NULL DEFAULT '',
                receipt_image_path TEXT,
                offset_group_id TEXT,
                wallet_id TEXT,
                FOREIGN KEY(debt_id) REFERENCES debts(id) ON DELETE CASCADE,
                FOREIGN KEY(wallet_id) REFERENCES wallets(id) ON DELETE SET NULL
            );

            CREATE TABLE IF NOT EXISTS transactions (
                id TEXT PRIMARY KEY NOT NULL,
                tx_type TEXT NOT NULL CHECK(tx_type IN ('INCOME', 'EXPENSE', 'TRANSFER')),
                amount INTEGER NOT NULL CHECK(amount > 0),
                wallet_id TEXT NOT NULL,
                to_wallet_id TEXT,
                category TEXT NOT NULL,
                title TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                occurred_at INTEGER NOT NULL,
                occurred_epoch_day INTEGER NOT NULL,
                is_debt_related INTEGER NOT NULL DEFAULT 0,
                linked_debt_id TEXT,
                linked_payment_id TEXT,
                receipt_image_path TEXT,
                FOREIGN KEY(wallet_id) REFERENCES wallets(id) ON DELETE CASCADE,
                FOREIGN KEY(to_wallet_id) REFERENCES wallets(id) ON DELETE SET NULL,
                FOREIGN KEY(linked_debt_id) REFERENCES debts(id) ON DELETE SET NULL,
                FOREIGN KEY(linked_payment_id) REFERENCES payment_records(id) ON DELETE SET NULL
            );

            CREATE TABLE IF NOT EXISTS app_settings (
                key TEXT PRIMARY KEY NOT NULL,
                value TEXT NOT NULL
            );

            CREATE INDEX IF NOT EXISTS idx_debts_contact_status ON debts(contact_id, status);
            CREATE INDEX IF NOT EXISTS idx_debts_due ON debts(status, due_date_epoch_day);
            CREATE INDEX IF NOT EXISTS idx_payments_debt ON payment_records(debt_id);
            CREATE INDEX IF NOT EXISTS idx_tx_occurred ON transactions(occurred_epoch_day DESC, occurred_at DESC);
            CREATE INDEX IF NOT EXISTS idx_tx_wallet ON transactions(wallet_id);

            PRAGMA user_version = 1;
            ",
        )?;
    }

    if user_version < 2 {
        conn.execute_batch(
            "
            CREATE TABLE IF NOT EXISTS installments (
                id TEXT PRIMARY KEY NOT NULL,
                provider_id TEXT NOT NULL,
                provider_name TEXT NOT NULL,
                title TEXT NOT NULL,
                total_amount INTEGER NOT NULL CHECK(total_amount > 0),
                monthly_amount INTEGER NOT NULL CHECK(monthly_amount > 0),
                tenor_months INTEGER NOT NULL CHECK(tenor_months BETWEEN 1 AND 120),
                due_day_of_month INTEGER NOT NULL CHECK(due_day_of_month BETWEEN 1 AND 31),
                start_year INTEGER NOT NULL,
                start_month INTEGER NOT NULL CHECK(start_month BETWEEN 1 AND 12),
                note TEXT NOT NULL DEFAULT '',
                status TEXT NOT NULL CHECK(status IN ('ACTIVE', 'COMPLETED')) DEFAULT 'ACTIVE',
                created_at INTEGER NOT NULL,
                completed_at INTEGER
            );

            CREATE TABLE IF NOT EXISTS installment_terms (
                id TEXT PRIMARY KEY NOT NULL,
                installment_id TEXT NOT NULL,
                term_number INTEGER NOT NULL CHECK(term_number >= 1),
                due_epoch_day INTEGER NOT NULL,
                amount INTEGER NOT NULL CHECK(amount > 0),
                status TEXT NOT NULL CHECK(status IN ('UNPAID', 'PAID')) DEFAULT 'UNPAID',
                paid_at INTEGER,
                paid_epoch_day INTEGER,
                paid_amount INTEGER,
                wallet_id TEXT,
                linked_transaction_id TEXT,
                note TEXT NOT NULL DEFAULT '',
                receipt_image_path TEXT,
                UNIQUE(installment_id, term_number),
                FOREIGN KEY(installment_id) REFERENCES installments(id) ON DELETE CASCADE,
                FOREIGN KEY(wallet_id) REFERENCES wallets(id) ON DELETE SET NULL,
                FOREIGN KEY(linked_transaction_id) REFERENCES transactions(id) ON DELETE SET NULL
            );

            CREATE INDEX IF NOT EXISTS idx_installments_status ON installments(status);
            CREATE INDEX IF NOT EXISTS idx_installment_terms_plan ON installment_terms(installment_id, term_number);
            CREATE INDEX IF NOT EXISTS idx_installment_terms_due ON installment_terms(status, due_epoch_day);

            PRAGMA user_version = 2;
            ",
        )?;
    }

    if user_version < 3 {
        conn.execute_batch(
            "
            CREATE TABLE IF NOT EXISTS recurring_bills (
                id TEXT PRIMARY KEY NOT NULL,
                service_id TEXT NOT NULL,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                amount INTEGER NOT NULL CHECK(amount > 0),
                due_day_of_month INTEGER NOT NULL CHECK(due_day_of_month BETWEEN 1 AND 31),
                wallet_id TEXT,
                note TEXT NOT NULL DEFAULT '',
                is_active INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(wallet_id) REFERENCES wallets(id) ON DELETE SET NULL
            );

            CREATE TABLE IF NOT EXISTS recurring_bill_payments (
                id TEXT PRIMARY KEY NOT NULL,
                bill_id TEXT NOT NULL,
                year INTEGER NOT NULL,
                month INTEGER NOT NULL CHECK(month BETWEEN 1 AND 12),
                paid_amount INTEGER NOT NULL CHECK(paid_amount > 0),
                paid_at INTEGER NOT NULL,
                paid_epoch_day INTEGER NOT NULL,
                wallet_id TEXT,
                linked_transaction_id TEXT,
                UNIQUE(bill_id, year, month),
                FOREIGN KEY(bill_id) REFERENCES recurring_bills(id) ON DELETE CASCADE,
                FOREIGN KEY(wallet_id) REFERENCES wallets(id) ON DELETE SET NULL,
                FOREIGN KEY(linked_transaction_id) REFERENCES transactions(id) ON DELETE SET NULL
            );

            CREATE TABLE IF NOT EXISTS category_budgets (
                category TEXT PRIMARY KEY NOT NULL,
                monthly_limit INTEGER NOT NULL CHECK(monthly_limit > 0),
                updated_at INTEGER NOT NULL
            );

            CREATE INDEX IF NOT EXISTS idx_recurring_payments_ym ON recurring_bill_payments(year, month);

            PRAGMA user_version = 3;
            ",
        )?;
    }

    let _ = CURRENT_SCHEMA_VERSION;
    Ok(())
}
