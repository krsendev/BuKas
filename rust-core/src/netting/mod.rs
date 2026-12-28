use std::collections::BTreeMap;

use crate::formatting::format_rupiah;
use crate::models::{
    DebtDirection, DebtDto, GroupDebtInput, GroupSimplifyResultDto, GroupTransferDto,
    OffsetAllocationDto,
};

/// Plans a FIFO mutual offset between active I_OWE and OWED_TO_ME debts for a single contact.
/// Returns (offset_amount, allocations, net_after_direction, net_after_amount).
pub fn plan_mutual_offset(debts: &[DebtDto]) -> (i64, Vec<OffsetAllocationDto>, String, i64) {
    let mut i_owe: Vec<&DebtDto> = debts
        .iter()
        .filter(|d| d.direction == DebtDirection::IOwe && d.remaining_amount > 0)
        .collect();
    let mut owed_to_me: Vec<&DebtDto> = debts
        .iter()
        .filter(|d| d.direction == DebtDirection::OwedToMe && d.remaining_amount > 0)
        .collect();

    // Sort FIFO: earliest due date (Some before None), then earliest created_at.
    let cmp_fifo = |a: &&DebtDto, b: &&DebtDto| match (a.due_date_epoch_day, b.due_date_epoch_day) {
        (Some(da), Some(db)) => da.cmp(&db).then(a.created_at.cmp(&b.created_at)),
        (Some(_), None) => std::cmp::Ordering::Less,
        (None, Some(_)) => std::cmp::Ordering::Greater,
        (None, None) => a.created_at.cmp(&b.created_at),
    };
    i_owe.sort_by(cmp_fifo);
    owed_to_me.sort_by(cmp_fifo);

    let total_i_owe: i64 = i_owe.iter().map(|d| d.remaining_amount).sum();
    let total_owed_to_me: i64 = owed_to_me.iter().map(|d| d.remaining_amount).sum();
    let offset_amount = total_i_owe.min(total_owed_to_me);

    let mut allocations = Vec::new();
    if offset_amount > 0 {
        let mut left = offset_amount;
        for d in i_owe {
            if left == 0 {
                break;
            }
            let take = d.remaining_amount.min(left);
            allocations.push(OffsetAllocationDto {
                debt_id: d.id.clone(),
                debt_title: d.title.clone(),
                direction: DebtDirection::IOwe,
                applied_amount: take,
                remaining_after: d.remaining_amount - take,
            });
            left -= take;
        }

        let mut left = offset_amount;
        for d in owed_to_me {
            if left == 0 {
                break;
            }
            let take = d.remaining_amount.min(left);
            allocations.push(OffsetAllocationDto {
                debt_id: d.id.clone(),
                debt_title: d.title.clone(),
                direction: DebtDirection::OwedToMe,
                applied_amount: take,
                remaining_after: d.remaining_amount - take,
            });
            left -= take;
        }
    }

    let net_after = total_owed_to_me - total_i_owe;
    let (direction, amount) = if net_after == 0 {
        ("SETTLED".to_string(), 0)
    } else if net_after > 0 {
        ("OWED_TO_ME".to_string(), net_after)
    } else {
        ("I_OWE".to_string(), -net_after)
    };

    (offset_amount, allocations, direction, amount)
}

/// Simplifies a set of group debts using greedy max-debtor / max-creditor matching
/// to minimize the number of bank transfers needed.
pub fn simplify_group_debts(entries: &[GroupDebtInput]) -> GroupSimplifyResultDto {
    let mut balances: BTreeMap<String, (String, i64)> = BTreeMap::new();
    let mut original_count = 0usize;

    for e in entries {
        let from_trim = e.from.trim();
        let to_trim = e.to.trim();
        if from_trim.is_empty() || to_trim.is_empty() || e.amount <= 0 {
            continue;
        }
        let from_key = from_trim.to_lowercase();
        let to_key = to_trim.to_lowercase();
        if from_key == to_key {
            continue;
        }
        original_count += 1;

        let from_entry = balances
            .entry(from_key)
            .or_insert_with(|| (from_trim.to_string(), 0));
        from_entry.1 -= e.amount;

        let to_entry = balances
            .entry(to_key)
            .or_insert_with(|| (to_trim.to_string(), 0));
        to_entry.1 += e.amount;
    }

    let mut debtors: Vec<(String, i64)> = Vec::new();
    let mut creditors: Vec<(String, i64)> = Vec::new();
    for (_k, (display_name, bal)) in balances {
        if bal < 0 {
            debtors.push((display_name, -bal));
        } else if bal > 0 {
            creditors.push((display_name, bal));
        }
    }

    let mut transfers = Vec::new();
    while !debtors.is_empty() && !creditors.is_empty() {
        debtors.sort_by(|a, b| b.1.cmp(&a.1).then(a.0.cmp(&b.0)));
        creditors.sort_by(|a, b| b.1.cmp(&a.1).then(a.0.cmp(&b.0)));

        let settled = debtors[0].1.min(creditors[0].1);
        transfers.push(GroupTransferDto {
            from: debtors[0].0.clone(),
            to: creditors[0].0.clone(),
            amount: settled,
        });

        debtors[0].1 -= settled;
        creditors[0].1 -= settled;

        if debtors[0].1 == 0 {
            debtors.remove(0);
        }
        if creditors[0].1 == 0 {
            creditors.remove(0);
        }
    }

    let whatsapp_summary = if transfers.is_empty() {
        "Semuanya sudah impas! Tidak ada transfer yang diperlukan (dihitung dengan BuKas).".to_string()
    } else {
        let mut lines = vec![
            "Ringkasan Transfer Paling Ringkas (BuKas):".to_string(),
            format!(
                "Dari {} transaksi disederhanakan jadi {} transfer:",
                original_count,
                transfers.len()
            ),
            String::new(),
        ];
        for (idx, t) in transfers.iter().enumerate() {
            lines.push(format!("{}. {} -> {}: {}", idx + 1, t.from, t.to, format_rupiah(t.amount)));
        }
        lines.join("\n")
    };

    GroupSimplifyResultDto {
        original_transaction_count: original_count,
        simplified_transfer_count: transfers.len(),
        transfers,
        whatsapp_summary,
    }
}
