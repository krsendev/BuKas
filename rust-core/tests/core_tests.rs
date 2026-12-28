use bukas_core::api::dispatch;
use bukas_core::db::BukasDb;
use bukas_core::formatting::{next_payday_epoch_day, ymd_to_epoch_day};
use bukas_core::models::{
    DebtDirection, DebtDto, DebtStatus, GroupDebtInput, PaymentAccountDto, QuickIntent,
    TransactionType, WaItemInput, WaMessageRequest, WaTone, WalletType,
};
use bukas_core::netting::{plan_mutual_offset, simplify_group_debts};
use bukas_core::parser::parse_natural_input;
use bukas_core::whatsapp::{generate_wa_message, normalize_indonesian_phone};

#[test]
fn test_wallet_balance_safe_to_spend_and_debt_aware_cashflow() {
    let mut db = BukasDb::open_in_memory().unwrap();
    let today = ymd_to_epoch_day(2026, 12, 28).unwrap();

    // Update default Tunai initial balance & create BCA
    let wallets = db.list_wallets().unwrap();
    let cash_id = wallets[0].id.clone();
    db.update_wallet(&cash_id, "Tunai", WalletType::Cash, "#0F6B54", 500_000, true)
        .unwrap();
    let bca = db
        .create_wallet("BCA", WalletType::Bank, "#2F5D8C", 1_000_000, false)
        .unwrap();

    // Pure income & expense
    db.create_transaction(
        TransactionType::Income,
        2_000_000,
        Some(&bca.id),
        None,
        "Gaji",
        "Gaji",
        "",
        today,
        None,
    )
    .unwrap();
    db.create_transaction(
        TransactionType::Expense,
        150_000,
        Some(&cash_id),
        None,
        "Makan & Minum",
        "Makan siang",
        "",
        today,
        None,
    )
    .unwrap();

    // Transfer 200k from BCA to Tunai
    db.create_transaction(
        TransactionType::Transfer,
        200_000,
        Some(&bca.id),
        Some(&cash_id),
        "Transfer",
        "Tarik tunai",
        "",
        today,
        None,
    )
    .unwrap();

    // Lend 300k to Dika from BCA + own split 50k
    db.create_debt(
        "Dika",
        "0812345678",
        DebtDirection::OwedToMe,
        300_000,
        "Makan bareng",
        "Makan & Nongkrong",
        "",
        today,
        Some(today + 5),
        None,
        true,
        Some(&bca.id),
        50_000,
    )
    .unwrap();

    // Borrowed/ditalangin 400k from Raka (no cash entered wallet)
    db.create_debt(
        "Raka",
        "0856111222",
        DebtDirection::IOwe,
        400_000,
        "Patungan kos",
        "Tagihan",
        "",
        today,
        Some(today + 3),
        None,
        false,
        None,
        0,
    )
    .unwrap();

    let dash = db.get_dashboard_summary(today, 2026, 12).unwrap();
    // Tunai: 500k - 150k + 200k = 550k
    // BCA: 1000k + 2000k - 200k - 300k - 50k = 2450k
    // Total liquid cash = 3_000_000
    assert_eq!(dash.total_liquid_cash, 3_000_000);
    assert_eq!(dash.total_active_i_owe, 400_000);
    assert_eq!(dash.total_active_owed_to_me, 300_000);
    assert_eq!(dash.safe_to_spend, 2_600_000);
    // Monthly pure income/expense excludes the 300k debt talangan!
    assert_eq!(dash.monthly_income, 2_000_000);
    assert_eq!(dash.monthly_expense, 200_000); // 150k + 50k own split
}

#[test]
fn test_partial_payment_streak_and_mutual_offset_atomic() {
    let mut db = BukasDb::open_in_memory().unwrap();
    let today = ymd_to_epoch_day(2026, 12, 28).unwrap();
    let cash_id = db.default_wallet_id().unwrap();
    db.update_wallet(&cash_id, "Tunai", WalletType::Cash, "#0F6B54", 1_000_000, true)
        .unwrap();

    // Raka: I_OWE 80k + 20k = 100k, OWED_TO_ME 60k
    let d1 = db
        .create_debt(
            "Raka",
            "081200001111",
            DebtDirection::IOwe,
            80_000,
            "Sate",
            "Makan & Nongkrong",
            "",
            today - 4,
            Some(today + 1),
            None,
            false,
            None,
            0,
        )
        .unwrap();
    db.create_debt(
        "raka", // case-insensitive same contact
        "",
        DebtDirection::IOwe,
        20_000,
        "Parkir",
        "Transport",
        "",
        today - 2,
        Some(today + 5),
        None,
        false,
        None,
        0,
    )
    .unwrap();
    db.create_debt(
        "Raka",
        "",
        DebtDirection::OwedToMe,
        60_000,
        "Kopi",
        "Makan & Nongkrong",
        "",
        today - 1,
        Some(today + 4),
        None,
        false,
        None,
        0,
    )
    .unwrap();

    let contacts = db.get_contacts_summary().unwrap();
    assert_eq!(contacts.len(), 1);
    let raka = &contacts[0];
    assert_eq!(raka.total_i_owe, 100_000);
    assert_eq!(raka.total_owed_to_me, 60_000);
    assert_eq!(raka.mutual_offset_amount, 60_000);

    let cash_before = db.list_wallets().unwrap()[0].current_balance;
    let res = db.execute_mutual_offset(&raka.id, today).unwrap();
    assert_eq!(res.offset_amount, 60_000);
    assert_eq!(res.net_after_direction, "I_OWE");
    assert_eq!(res.net_after_amount, 40_000);
    // Mutual offset must NOT touch wallet balance!
    let cash_after = db.list_wallets().unwrap()[0].current_balance;
    assert_eq!(cash_before, cash_after);

    // Partial payment then full payment on d1 (remaining 20k after 60k FIFO offset)
    db.record_payment(&d1, 10_000, today, "Cicil dulu", None, true, Some(&cash_id))
        .unwrap();
    db.record_payment(&d1, 10_000, today, "Lunasin", None, true, Some(&cash_id))
        .unwrap();

    let cash_final = db.list_wallets().unwrap()[0].current_balance;
    assert_eq!(cash_final, 980_000);
    let settings = db.get_settings().unwrap();
    assert_eq!(settings.on_time_streak, 1);

    let detail = db.get_contact_detail(&raka.id).unwrap();
    assert_eq!(detail.summary.total_i_owe, 20_000);
    assert_eq!(detail.summary.total_owed_to_me, 0);
    assert_eq!(detail.trust_insight.settled_count, 2); // kopi + sate settled
    assert_eq!(detail.trust_insight.on_time_rate_percent, 100);
}

#[test]
fn test_backup_export_import_roundtrip_and_api_dispatch() {
    let mut db = BukasDb::open_in_memory().unwrap();
    let today = ymd_to_epoch_day(2026, 12, 28).unwrap();
    db.load_sample_data(today).unwrap();

    let backup_json = db.export_backup_json().unwrap();
    let mut db2 = BukasDb::open_in_memory().unwrap();
    let counts = db2.import_backup_json(&backup_json).unwrap();
    assert_eq!(*counts.get("wallets").unwrap(), 3);
    assert_eq!(*counts.get("contacts").unwrap(), 4);
    assert_eq!(*counts.get("debts").unwrap(), 6);

    // Test JSON-RPC dispatch path used by JNI
    let req = serde_json::json!({
        "action": "get_dashboard",
        "payload": {
            "todayEpochDay": today,
            "year": 2026,
            "month": 12
        }
    })
    .to_string();
    let resp = dispatch(&mut db2, &req);
    let parsed: serde_json::Value = serde_json::from_str(&resp).unwrap();
    assert_eq!(parsed["ok"], true);
    assert_eq!(parsed["data"]["mutualOffsetCount"], 1);
}

#[test]
fn test_natural_debt_parser_all_four_intents() {
    let db = BukasDb::open_in_memory().unwrap();
    let wallets = db.list_wallets().unwrap();
    let today = ymd_to_epoch_day(2026, 12, 20).unwrap();

    // 1. I_OWE with payday
    let p1 = parse_natural_input("ditalangin Raka 45rb buat sate, bayar gajian", &[], &wallets, 25, today);
    assert_eq!(p1.intent, QuickIntent::IOwe);
    assert_eq!(p1.amount, Some(45_000));
    assert_eq!(p1.contact_name.as_deref(), Some("Raka"));
    assert_eq!(p1.due_date_epoch_day, Some(next_payday_epoch_day(today, 25)));

    // 2. OWED_TO_ME with multiplier & "cicil 2x" not confused as amount
    let p2 = parse_natural_input("pinjemin Dika 200rb cicil 2x", &[], &wallets, 25, today);
    assert_eq!(p2.intent, QuickIntent::OwedToMe);
    assert_eq!(p2.amount, Some(200_000));
    assert_eq!(p2.contact_name.as_deref(), Some("Dika"));

    // 3. I_OWE with decimal million & explicit date
    let p3 = parse_natural_input("utang Budi 1.5jt tgl 25", &[], &wallets, 25, today);
    assert_eq!(p3.intent, QuickIntent::IOwe);
    assert_eq!(p3.amount, Some(1_500_000));
    assert_eq!(p3.contact_name.as_deref(), Some("Budi"));
    assert_eq!(p3.due_date_epoch_day, Some(ymd_to_epoch_day(2026, 12, 25).unwrap()));

    // 4. EXPENSE with wallet alias
    let p4 = parse_natural_input("kopi kenangan 28rb qris", &[], &wallets, 25, today);
    assert_eq!(p4.intent, QuickIntent::Expense);
    assert_eq!(p4.amount, Some(28_000));
    assert_eq!(p4.category, "Makan & Minum");
    assert_eq!(p4.wallet_name.as_deref(), Some("E-Wallet"));

    // 5. INCOME
    let p5 = parse_natural_input("gajian 6.5jt masuk bca", &[], &wallets, 25, today);
    assert_eq!(p5.intent, QuickIntent::Income);
    assert_eq!(p5.amount, Some(6_500_000));
    assert_eq!(p5.category, "Gaji");
    assert_eq!(p5.wallet_name.as_deref(), Some("Bank"));

    // 6. OWED_TO_ME with decimal k
    let p6 = parse_natural_input("talangin kopi Nisa 32.5k besok", &[], &wallets, 25, today);
    assert_eq!(p6.intent, QuickIntent::OwedToMe);
    assert_eq!(p6.amount, Some(32_500));
    assert_eq!(p6.contact_name.as_deref(), Some("Nisa"));
    assert_eq!(p6.due_date_epoch_day, Some(today + 1));
}

#[test]
fn test_netting_group_simplifier_and_fifo() {
    // Cyclic 3-person debt: A->B 50k, B->C 50k, C->A 30k => net A -20k, B 0, C +20k => 1 transfer!
    let res = simplify_group_debts(&[
        GroupDebtInput { from: "Andi".into(), to: "Budi".into(), amount: 50_000, label: "".into() },
        GroupDebtInput { from: "Budi".into(), to: "Citra".into(), amount: 50_000, label: "".into() },
        GroupDebtInput { from: "Citra".into(), to: "Andi".into(), amount: 30_000, label: "".into() },
    ]);
    assert_eq!(res.original_transaction_count, 3);
    assert_eq!(res.simplified_transfer_count, 1);
    assert_eq!(res.transfers[0].from, "Andi");
    assert_eq!(res.transfers[0].to, "Citra");
    assert_eq!(res.transfers[0].amount, 20_000);
    assert!(res.whatsapp_summary.contains("Rp20.000"));

    // FIFO ordering check
    let mk_debt = |id: &str, dir: DebtDirection, amt: i64, due: Option<i64>| DebtDto {
        id: id.into(),
        contact_id: "c1".into(),
        contact_name: "Raka".into(),
        contact_phone: "".into(),
        avatar_color_hex: "#000000".into(),
        direction: dir,
        original_amount: amt,
        remaining_amount: amt,
        title: id.into(),
        category: "Lainnya".into(),
        note: "".into(),
        created_at: 1,
        created_epoch_day: 1,
        due_date_epoch_day: due,
        status: DebtStatus::Active,
        receipt_image_path: None,
        settled_at: None,
        settled_epoch_day: None,
    };
    let (amt, allocs, dir, net) = plan_mutual_offset(&[
        mk_debt("late", DebtDirection::IOwe, 50_000, Some(20)),
        mk_debt("early", DebtDirection::IOwe, 40_000, Some(10)),
        mk_debt("piutang", DebtDirection::OwedToMe, 45_000, Some(12)),
    ]);
    assert_eq!(amt, 45_000);
    assert_eq!(dir, "I_OWE");
    assert_eq!(net, 45_000);
    assert_eq!(allocs[0].debt_id, "early");
    assert_eq!(allocs[0].remaining_after, 0);
    assert_eq!(allocs[1].debt_id, "late");
    assert_eq!(allocs[1].applied_amount, 5_000);
}

#[test]
fn test_anti_sungkan_wa_generator_and_phone_normalization() {
    assert_eq!(normalize_indonesian_phone("0812-3456-7890"), "6281234567890");
    assert_eq!(normalize_indonesian_phone("+62 856 1234"), "628561234");
    assert_eq!(normalize_indonesian_phone("877112233"), "62877112233");

    let tones = [
        WaTone::Santai,
        WaTone::Halus,
        WaTone::Bercanda,
        WaTone::ToThePoint,
        WaTone::KonfirmasiBayar,
    ];
    for tone in tones {
        let m0 = generate_wa_message(&WaMessageRequest {
            contact_name: "Raka".into(),
            contact_phone: "081234567890".into(),
            tone: tone.clone(),
            variation_index: 0,
            net_amount: 75_000,
            direction: if tone == WaTone::KonfirmasiBayar {
                DebtDirection::IOwe
            } else {
                DebtDirection::OwedToMe
            },
            include_items: true,
            include_accounts: true,
            items: vec![WaItemInput {
                title: "Sate malam Minggu".into(),
                remaining_amount: 75_000,
                due_date_label: Some("Besok".into()),
            }],
            payment_accounts: vec![PaymentAccountDto {
                id: "1".into(),
                bank_name: "BCA".into(),
                account_number: "1234567890".into(),
                account_holder: "Aku".into(),
            }],
        });
        let m1 = generate_wa_message(&WaMessageRequest {
            contact_name: "Raka".into(),
            contact_phone: "081234567890".into(),
            tone: tone.clone(),
            variation_index: 1,
            net_amount: 75_000,
            direction: DebtDirection::OwedToMe,
            include_items: false,
            include_accounts: false,
            items: vec![],
            payment_accounts: vec![],
        });
        assert_ne!(m0.message, m1.message);
        assert!(m0.message.contains("Raka"));
        assert!(m0.message.contains("Rp75.000"));
        assert!(m0.message.contains("Sate malam Minggu"));
        assert_eq!(m0.normalized_phone, "6281234567890");
    }
}

#[test]
fn test_import_backup_security_strips_paths_and_rejects_oversized() {
    let mut db = BukasDb::open_in_memory().unwrap();
    let today = ymd_to_epoch_day(2026, 12, 28).unwrap();
    db.load_sample_data(today).unwrap();

    let raw = db.export_backup_json().unwrap();
    let mut val: serde_json::Value = serde_json::from_str(&raw).unwrap();
    val["settings"]["qrisImagePath"] = serde_json::json!("/etc/passwd");
    val["debts"][0]["receiptImagePath"] = serde_json::json!("../../secret.png");
    val["transactions"][0]["receiptImagePath"] = serde_json::json!("/data/local/tmp/x.jpg");

    let mut target = BukasDb::open_in_memory().unwrap();
    target
        .import_backup_json(&serde_json::to_string(&val).unwrap())
        .unwrap();
    assert_eq!(target.get_settings().unwrap().qris_image_path, None);
    let debts = target.list_active_debts().unwrap();
    assert!(debts.iter().all(|d| d.receipt_image_path.is_none()));
    let txs = target
        .list_transactions_in_range(None, None, None, None, 50)
        .unwrap();
    assert!(txs.iter().all(|t| t.receipt_image_path.is_none()));

    // Future schema version rejected
    val["schemaVersion"] = serde_json::json!(999);
    assert!(target
        .import_backup_json(&serde_json::to_string(&val).unwrap())
        .is_err());

    // Oversized JSON (> 10 MB) rejected
    let huge = " ".repeat(10 * 1024 * 1024 + 64);
    assert!(target.import_backup_json(&huge).is_err());
}
