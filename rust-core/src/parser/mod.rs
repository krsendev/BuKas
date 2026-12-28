use chrono::{Datelike, Weekday};

use crate::formatting::{
    days_in_month, epoch_day_to_date, format_due_label, next_payday_epoch_day, title_case_name,
    ymd_to_epoch_day,
};
use crate::models::{ContactDto, ParsedQuickInputDto, QuickIntent, WalletDto};

pub fn parse_natural_input(
    raw_text: &str,
    existing_contacts: &[ContactDto],
    existing_wallets: &[WalletDto],
    payday_of_month: i32,
    today_epoch_day: i64,
) -> ParsedQuickInputDto {
    let cleaned_raw = raw_text.trim();
    let lower = cleaned_raw.to_lowercase();

    let (amount, amount_span) = extract_amount(&lower);
    let (due_epoch, due_label, due_span) = extract_due_date(&lower, payday_of_month, today_epoch_day);
    let (matched_wallet_id, matched_wallet_name) = match_wallet(&lower, existing_wallets);
    let intent = detect_intent(&lower);

    let (contact_name, matched_contact_id) = match intent {
        QuickIntent::IOwe | QuickIntent::OwedToMe => {
            extract_contact(cleaned_raw, &lower, existing_contacts, amount_span, due_span)
        }
        QuickIntent::Expense | QuickIntent::Income => (None, None),
    };

    let category = detect_category(&lower, &intent);
    let title = build_clean_title(
        cleaned_raw,
        &lower,
        &intent,
        contact_name.as_deref(),
        amount_span,
        due_span,
        matched_wallet_name.as_deref(),
    );

    let mut confidence: f32 = 0.25;
    if amount.is_some() {
        confidence += 0.35;
    }
    if matches!(intent, QuickIntent::IOwe | QuickIntent::OwedToMe) && contact_name.is_some() {
        confidence += 0.25;
    } else if matches!(intent, QuickIntent::Income | QuickIntent::Expense) {
        confidence += 0.2;
    }
    if due_epoch.is_some() || matched_wallet_id.is_some() {
        confidence += 0.15;
    }

    ParsedQuickInputDto {
        raw_text: cleaned_raw.to_string(),
        intent,
        amount,
        contact_name,
        matched_contact_id,
        wallet_id: matched_wallet_id,
        wallet_name: matched_wallet_name,
        category,
        title,
        due_date_epoch_day: due_epoch,
        due_date_label: due_label,
        confidence: confidence.min(1.0),
    }
}

fn detect_intent(lower: &str) -> QuickIntent {
    let owed_to_me_kw = [
        "pinjemin",
        "minjemin",
        "pinjamin",
        "minjamin",
        "dipinjam",
        "dipinjem",
        "talangin",
        "nalangin",
        "piutang",
        "kasbon",
        "bayarin dulu",
    ];
    let i_owe_kw = [
        "ditalangin",
        "dibayarin",
        "ngutang",
        "utang",
        "hutang",
        "pinjem dari",
        "pinjam dari",
        "pinjem ke",
        "pinjam ke",
        "nitip",
        "bon ",
    ];
    let income_kw = [
        "gajian",
        "gaji",
        "terima",
        "dapat",
        "dapet",
        "pemasukan",
        "bonus",
        "thr",
        "cashback",
        "refund",
        "transfer masuk",
        "masuk ",
        "fee",
        "komisi",
        "penjualan",
        "dibayar klien",
        "uang saku",
        "sangu",
    ];

    // Check passive/specific I_OWE before active OWED_TO_ME ("ditalangin" contains "talangin").
    if i_owe_kw.iter().any(|kw| lower.contains(kw)) {
        return QuickIntent::IOwe;
    }
    if owed_to_me_kw.iter().any(|kw| lower.contains(kw)) {
        return QuickIntent::OwedToMe;
    }
    // Check "bayar gajian" edge case: if user wrote "kopi 25rb bayar gajian", it's still expense unless income keyword is primary.
    if income_kw.iter().any(|kw| {
        if *kw == "gajian" && (lower.contains("bayar gajian") || lower.contains("pas gajian")) {
            return false;
        }
        if *kw == "masuk " && lower.contains("masuk angin") {
            return false;
        }
        lower.contains(kw)
    }) {
        return QuickIntent::Income;
    }
    // "bayarin Raka 30rb" without "ditalangin" is usually OWED_TO_ME.
    if lower.starts_with("bayarin ") || lower.contains(" bayarin ") {
        return QuickIntent::OwedToMe;
    }
    QuickIntent::Expense
}

fn extract_amount(lower: &str) -> (Option<i64>, Option<(usize, usize)>) {
    let bytes = lower.as_bytes();
    let len = bytes.len();
    let mut i = 0;

    while i < len {
        // Optional "rp" prefix
        let mut span_start = i;
        let mut num_start = i;
        if lower[i..].starts_with("rp") {
            let after_rp = i + 2;
            let prev_ok = i == 0 || !bytes[i - 1].is_ascii_alphanumeric();
            if prev_ok && after_rp < len {
                let mut j = after_rp;
                while j < len && (bytes[j] == b' ' || bytes[j] == b'.') {
                    j += 1;
                }
                if j < len && bytes[j].is_ascii_digit() {
                    span_start = i;
                    num_start = j;
                }
            }
        }

        if bytes[num_start].is_ascii_digit() {
            let prev_ok = num_start == span_start || num_start == 0 || !bytes[num_start - 1].is_ascii_alphabetic();
            if !prev_ok {
                i += 1;
                continue;
            }
            let mut j = num_start;
            while j < len && (bytes[j].is_ascii_digit() || bytes[j] == b'.' || bytes[j] == b',') {
                j += 1;
            }
            let num_str = lower[num_start..j].trim_end_matches(&['.', ','][..]);
            let num_end = num_start + num_str.len();

            // Skip optional spaces before multiplier unit
            let mut u = num_end;
            while u < len && bytes[u] == b' ' {
                u += 1;
            }
            let rest = &lower[u..];
            let (mult, unit_len) = if let Some(m) = match_unit(rest) {
                m
            } else {
                (1.0, 0)
            };

            let span_end = if unit_len > 0 { u + unit_len } else { num_end };

            // Avoid matching pure dates like "tgl 25" or installment counts like "cicil 2x" or "2x"
            let prefix_window = &lower[..span_start];
            let trimmed_prefix = prefix_window.trim_end();
            let is_date_num = unit_len == 0
                && (trimmed_prefix.ends_with("tgl")
                    || trimmed_prefix.ends_with("tanggal")
                    || trimmed_prefix.ends_with("jam"));
            let is_multiplier_x =
                unit_len == 0 && lower[span_end..].starts_with('x') && num_str.len() <= 2;

            if !is_date_num && !is_multiplier_x {
                if let Some(val) = parse_number_token(num_str, mult) {
                    if val >= 100 || (unit_len > 0 && val > 0) {
                        return (Some(val), Some((span_start, span_end)));
                    }
                }
            }
            i = span_end.max(num_start + 1);
            continue;
        }
        i += 1;
    }

    (None, None)
}

fn match_unit(rest: &str) -> Option<(f64, usize)> {
    let units = [
        ("juta", 1_000_000.0),
        ("jt", 1_000_000.0),
        ("ribu", 1_000.0),
        ("rb", 1_000.0),
        ("k", 1_000.0),
        ("ratus", 100.0),
    ];
    for (u, mult) in units {
        if let Some(after) = rest.strip_prefix(u) {
            let next_ok = after.is_empty()
                || !after.chars().next().map(|c| c.is_ascii_alphanumeric()).unwrap_or(false);
            if next_ok {
                return Some((mult, u.len()));
            }
        }
    }
    None
}

fn parse_number_token(token: &str, mult: f64) -> Option<i64> {
    if token.is_empty() {
        return None;
    }
    let val = if mult > 1.0 {
        // With unit (e.g. 1.5jt, 1,5jt, 32.5k): dot/comma is decimal separator.
        let normalized = token.replace(',', ".");
        normalized.parse::<f64>().ok()? * mult
    } else if token.contains('.') && token.split('.').skip(1).all(|p| p.len() == 3) {
        // Indonesian thousands separator e.g. 32.500 or 1.250.000
        let normalized = token.replace('.', "");
        normalized.parse::<f64>().ok()?
    } else {
        let normalized = token.replace(',', "").replace('.', "");
        normalized.parse::<f64>().ok()?
    };
    Some(val.round() as i64)
}

fn extract_due_date(
    lower: &str,
    payday_of_month: i32,
    today_epoch_day: i64,
) -> (Option<i64>, Option<String>, Option<(usize, usize)>) {
    let today = epoch_day_to_date(today_epoch_day);

    // Check explicit phrases first
    let phrases: &[(&str, Box<dyn Fn() -> i64>)] = &[
        ("hari ini", Box::new(|| today_epoch_day)),
        ("besok", Box::new(|| today_epoch_day + 1)),
        ("lusa", Box::new(|| today_epoch_day + 2)),
        ("minggu depan", Box::new(|| today_epoch_day + 7)),
        ("bulan depan", Box::new(|| {
            let (ny, nm) = if today.month() == 12 {
                (today.year() + 1, 1)
            } else {
                (today.year(), today.month() + 1)
            };
            let d = today.day().min(days_in_month(ny, nm));
            ymd_to_epoch_day(ny, nm, d).unwrap_or(today_epoch_day + 30)
        })),
        ("pas gajian", Box::new(|| next_payday_epoch_day(today_epoch_day, payday_of_month))),
        ("bayar gajian", Box::new(|| next_payday_epoch_day(today_epoch_day, payday_of_month))),
        ("gajian", Box::new(|| next_payday_epoch_day(today_epoch_day, payday_of_month))),
    ];

    for (phrase, calc) in phrases {
        if let Some(pos) = lower.find(phrase) {
            // Do not treat leading "gajian 6.5jt" as a due date; only when paired with debt/date cue.
            if *phrase == "gajian"
                && !lower.contains("bayar")
                && !lower.contains("utang")
                && !lower.contains("hutang")
                && !lower.contains("talang")
                && !lower.contains("pinj")
                && !lower.contains("nitip")
                && !lower.contains("pas ")
            {
                continue;
            }
            let due = calc();
            return (
                Some(due),
                Some(format_due_label(due, today_epoch_day)),
                Some((pos, pos + phrase.len())),
            );
        }
    }

    // "tgl 25" or "tanggal 25"
    for prefix in ["tanggal ", "tgl ", "tgl."] {
        if let Some(pos) = lower.find(prefix) {
            let start_digits = pos + prefix.len();
            let digits: String = lower[start_digits..]
                .chars()
                .take_while(|c| c.is_ascii_digit())
                .collect();
            if let Ok(day_num) = digits.parse::<u32>() {
                if (1..=31).contains(&day_num) {
                    let due = next_day_of_month(today_epoch_day, day_num);
                    return (
                        Some(due),
                        Some(format_due_label(due, today_epoch_day)),
                        Some((pos, start_digits + digits.len())),
                    );
                }
            }
        }
    }

    // Weekday names
    let weekdays = [
        ("senin", Weekday::Mon),
        ("selasa", Weekday::Tue),
        ("rabu", Weekday::Wed),
        ("kamis", Weekday::Thu),
        ("jumat", Weekday::Fri),
        ("jum'at", Weekday::Fri),
        ("sabtu", Weekday::Sat),
        ("minggu", Weekday::Sun),
    ];
    for (wname, target) in weekdays {
        if let Some(pos) = find_whole_word(lower, wname) {
            let current = today.weekday().num_days_from_monday() as i64;
            let wanted = target.num_days_from_monday() as i64;
            let mut delta = wanted - current;
            if delta <= 0 {
                delta += 7;
            }
            let due = today_epoch_day + delta;
            return (
                Some(due),
                Some(format_due_label(due, today_epoch_day)),
                Some((pos, pos + wname.len())),
            );
        }
    }

    (None, None, None)
}

fn next_day_of_month(today_epoch_day: i64, day_num: u32) -> i64 {
    let today = epoch_day_to_date(today_epoch_day);
    let this_max = days_in_month(today.year(), today.month());
    let this_cand = ymd_to_epoch_day(today.year(), today.month(), day_num.min(this_max))
        .unwrap_or(today_epoch_day);
    if this_cand >= today_epoch_day {
        this_cand
    } else {
        let (ny, nm) = if today.month() == 12 {
            (today.year() + 1, 1)
        } else {
            (today.year(), today.month() + 1)
        };
        let next_max = days_in_month(ny, nm);
        ymd_to_epoch_day(ny, nm, day_num.min(next_max)).unwrap_or(today_epoch_day + 30)
    }
}

fn find_whole_word(haystack: &str, needle: &str) -> Option<usize> {
    let mut start = 0;
    while let Some(rel) = haystack[start..].find(needle) {
        let idx = start + rel;
        let end = idx + needle.len();
        let before_ok = idx == 0 || !haystack[..idx].chars().next_back().map(|c| c.is_alphanumeric()).unwrap_or(false);
        let after_ok = end == haystack.len() || !haystack[end..].chars().next().map(|c| c.is_alphanumeric()).unwrap_or(false);
        if before_ok && after_ok {
            return Some(idx);
        }
        start = end;
    }
    None
}

fn match_wallet(lower: &str, wallets: &[WalletDto]) -> (Option<String>, Option<String>) {
    // Direct wallet name match first
    for w in wallets {
        let wn = w.name.to_lowercase();
        if !wn.is_empty() && find_whole_word(lower, &wn).is_some() {
            return (Some(w.id.clone()), Some(w.name.clone()));
        }
    }
    // Common Indonesian wallet aliases
    let aliases: &[(&[&str], &str)] = &[
        (&["qris", "gopay", "ovo", "dana", "shopeepay", "ewallet", "e-wallet", "linkaja"], "EWALLET"),
        (&["bca", "mandiri", "bni", "bri", "seabank", "jago", "bsi", "bank", "transfer", "tf", "rekening", "atm"], "BANK"),
        (&["tunai", "cash", "dompet", "uang fisik"], "CASH"),
    ];
    for (keys, wtype) in aliases {
        if keys.iter().any(|k| find_whole_word(lower, k).is_some()) {
            if let Some(w) = wallets.iter().find(|w| w.wallet_type.as_str() == *wtype) {
                return (Some(w.id.clone()), Some(w.name.clone()));
            }
        }
    }
    (None, None)
}

fn extract_contact(
    raw: &str,
    lower: &str,
    existing_contacts: &[ContactDto],
    amount_span: Option<(usize, usize)>,
    due_span: Option<(usize, usize)>,
) -> (Option<String>, Option<String>) {
    // 1. Check longest existing contact match first.
    let mut sorted_contacts: Vec<&ContactDto> = existing_contacts.iter().collect();
    sorted_contacts.sort_by(|a, b| b.name.len().cmp(&a.name.len()));
    for c in sorted_contacts {
        let cn = c.name.to_lowercase();
        if !cn.is_empty() && find_whole_word(lower, &cn).is_some() {
            return (Some(c.name.clone()), Some(c.id.clone()));
        }
    }

    // 2. Fallback: extract token(s) after trigger keywords.
    let stop_words = [
        "buat", "untuk", "yg", "yang", "bayar", "cicil", "tgl", "tanggal", "besok", "lusa",
        "gajian", "pas", "hari", "minggu", "bulan", "dari", "ke", "via", "pakai", "pake", "di",
        "kopi", "makan", "sate", "bakso", "bensin", "nasi", "roti", "belanja", "rokok", "jajan",
        "grab", "gojek", "ojol", "parkir", "token", "pulsa", "listrik", "air", "sewa", "kos",
        "qris", "bca", "mandiri", "bni", "bri", "dana", "ovo", "gopay", "cash", "tunai", "seabank",
        "sebesar", "senilai", "rp",
    ];
    let triggers = [
        "ditalangin",
        "dibayarin",
        "pinjemin",
        "minjemin",
        "pinjamin",
        "minjamin",
        "talangin",
        "nalangin",
        "bayarin",
        "dipinjam",
        "ngutang",
        "hutang",
        "utang",
        "piutang",
        "nitip",
        "kasbon",
        "dari",
        "ke",
        "sama",
    ];

    let tokens: Vec<(usize, &str)> = raw
        .split_whitespace()
        .scan(0usize, |cursor, tok| {
            let rel = raw[*cursor..].find(tok).unwrap_or(0);
            let start = *cursor + rel;
            *cursor = start + tok.len();
            Some((start, tok))
        })
        .collect();

    for (idx, (_pos, tok)) in tokens.iter().enumerate() {
        let tok_clean = tok.trim_matches(|c: char| !c.is_alphanumeric()).to_lowercase();
        if triggers.contains(&tok_clean.as_str()) {
            let mut name_parts: Vec<String> = Vec::new();
            for (next_pos, next_tok) in tokens.iter().skip(idx + 1) {
                let next_end = next_pos + next_tok.len();
                let overlaps_amount = amount_span.map(|(s, e)| *next_pos < e && next_end > s).unwrap_or(false);
                let overlaps_due = due_span.map(|(s, e)| *next_pos < e && next_end > s).unwrap_or(false);
                let stripped = next_tok.trim_matches(|c: char| !c.is_alphanumeric() && c != '\'');
                let stripped_low = stripped.to_lowercase();
                if overlaps_amount
                    || overlaps_due
                    || stripped.is_empty()
                    || stripped.chars().all(|c| c.is_ascii_digit())
                    || stop_words.contains(&stripped_low.as_str())
                {
                    if !name_parts.is_empty() {
                        break;
                    }
                    continue;
                }
                // Allow titles like "Bu Siti", "Pak Budi", "Bang Raka", "Kak Nisa" + one name
                if name_parts.is_empty() {
                    name_parts.push(stripped.to_string());
                    if !["bu", "pak", "mas", "mbak", "mba", "kak", "bang", "om", "tante", "ko", "ci"]
                        .contains(&stripped_low.as_str())
                    {
                        // Stop after 1 word unless next word starts uppercase
                        if let Some((_, peek)) = tokens.get(idx + 2) {
                            let peek_clean = peek.trim_matches(|c: char| !c.is_alphanumeric());
                            let peek_low = peek_clean.to_lowercase();
                            if !peek_clean.chars().next().map(|c| c.is_uppercase()).unwrap_or(false)
                                || stop_words.contains(&peek_low.as_str())
                            {
                                break;
                            }
                        } else {
                            break;
                        }
                    }
                } else {
                    name_parts.push(stripped.to_string());
                    break;
                }
            }
            if !name_parts.is_empty() {
                return (Some(title_case_name(&name_parts.join(" "))), None);
            }
        }
    }

    // 3. Last resort: any capitalized word that isn't first word or stop word.
    for (pos, tok) in tokens.iter() {
        let stripped = tok.trim_matches(|c: char| !c.is_alphanumeric());
        let low = stripped.to_lowercase();
        let next_end = pos + tok.len();
        let overlaps_amount = amount_span.map(|(s, e)| *pos < e && next_end > s).unwrap_or(false);
        let overlaps_due = due_span.map(|(s, e)| *pos < e && next_end > s).unwrap_or(false);
        if *pos > 0
            && !overlaps_amount
            && !overlaps_due
            && stripped.chars().next().map(|c| c.is_uppercase()).unwrap_or(false)
            && !stop_words.contains(&low.as_str())
        {
            return (Some(title_case_name(stripped)), None);
        }
    }

    (None, None)
}

fn detect_category(lower: &str, intent: &QuickIntent) -> String {
    match intent {
        QuickIntent::Income => {
            if lower.contains("gaji") {
                "Gaji".to_string()
            } else if lower.contains("bonus") || lower.contains("thr") || lower.contains("komisi") {
                "Bonus".to_string()
            } else if lower.contains("cashback") || lower.contains("refund") {
                "Refund".to_string()
            } else if lower.contains("jual") || lower.contains("fee") {
                "Usaha".to_string()
            } else {
                "Pemasukan".to_string()
            }
        }
        QuickIntent::IOwe | QuickIntent::OwedToMe => {
            if contains_any(lower, &["kopi", "makan", "sate", "bakso", "nasi", "mie", "dinner", "lunch", "sarapan", "jajan"]) {
                "Makan & Nongkrong".to_string()
            } else if contains_any(lower, &["bensin", "grab", "gojek", "ojol", "parkir", "tol", "tiket"]) {
                "Transport".to_string()
            } else if contains_any(lower, &["kos", "sewa", "listrik", "token", "wifi", "air", "tagihan"]) {
                "Tagihan".to_string()
            } else {
                "Talangan".to_string()
            }
        }
        QuickIntent::Expense => {
            if contains_any(lower, &["kopi", "makan", "sate", "bakso", "nasi", "mie", "minum", "sarapan", "jajan", "roti", "snack", "cafe", "resto"]) {
                "Makan & Minum".to_string()
            } else if contains_any(lower, &["bensin", "pertamax", "pertalite", "grab", "gojek", "ojol", "parkir", "tol", "kereta", "bus"]) {
                "Transport".to_string()
            } else if contains_any(lower, &["listrik", "token", "pulsa", "paket data", "kuota", "wifi", "internet", "air", "pdam", "kos", "sewa", "cicilan"]) {
                "Tagihan".to_string()
            } else if contains_any(lower, &["indomaret", "alfamart", "belanja", "pasar", "sayur", "sabun", "baju", "sepatu", "shopee", "tokped"]) {
                "Belanja".to_string()
            } else if contains_any(lower, &["obat", "dokter", "apotek", "klinik", "vitamin", "rumah sakit"]) {
                "Kesehatan".to_string()
            } else if contains_any(lower, &["nonton", "bioskop", "game", "netflix", "spotify", "liburan"]) {
                "Hiburan".to_string()
            } else {
                "Lainnya".to_string()
            }
        }
    }
}

fn contains_any(text: &str, keywords: &[&str]) -> bool {
    keywords.iter().any(|k| text.contains(k))
}

fn build_clean_title(
    raw: &str,
    _lower: &str,
    intent: &QuickIntent,
    contact_name: Option<&str>,
    amount_span: Option<(usize, usize)>,
    due_span: Option<(usize, usize)>,
    wallet_name: Option<&str>,
) -> String {
    let mut masked = raw.to_string();
    let mut spans: Vec<(usize, usize)> = Vec::new();
    if let Some(s) = amount_span {
        spans.push(s);
    }
    if let Some(s) = due_span {
        spans.push(s);
    }
    spans.sort_by(|a, b| b.0.cmp(&a.0));
    for (s, e) in spans {
        if s <= e && e <= masked.len() && masked.is_char_boundary(s) && masked.is_char_boundary(e) {
            masked.replace_range(s..e, " ");
        }
    }

    let noise = [
        "ditalangin", "dibayarin", "pinjemin", "minjemin", "pinjamin", "minjamin",
        "talangin", "nalangin", "bayarin", "ngutang", "hutang", "utang", "piutang",
        "buat", "untuk", "dari", "ke", "sama", "via", "pakai", "pake", "masuk", "pas",
        "bayar", "qris", "rp", "sebesar", "senilai", "di", "ke", "tgl", "tanggal",
    ];
    let contact_words: Vec<String> = contact_name
        .unwrap_or("")
        .to_lowercase()
        .split_whitespace()
        .map(|s| s.to_string())
        .collect();
    let wallet_words: Vec<String> = wallet_name
        .unwrap_or("")
        .to_lowercase()
        .split_whitespace()
        .map(|s| s.to_string())
        .collect();

    let kept: Vec<String> = masked
        .split([',', ';', ' '])
        .map(|w| w.trim_matches(|c: char| !c.is_alphanumeric() && c != '-'))
        .filter(|w| !w.is_empty())
        .filter(|w| {
            let low = w.to_lowercase();
            !noise.contains(&low.as_str())
                && !contact_words.contains(&low)
                && !wallet_words.contains(&low)
                && low != "bca"
                && low != "mandiri"
                && low != "dana"
                && low != "gopay"
                && low != "ovo"
                && low != "tunai"
                && low != "cash"
        })
        .map(|w| w.to_string())
        .collect();

    if !kept.is_empty() {
        let joined = kept.join(" ");
        let mut chars = joined.chars();
        return match chars.next() {
            Some(c) => c.to_uppercase().collect::<String>() + chars.as_str(),
            None => joined,
        };
    }

    match intent {
        QuickIntent::Income => "Pemasukan".to_string(),
        QuickIntent::Expense => "Pengeluaran".to_string(),
        QuickIntent::IOwe => format!("Hutang ke {}", contact_name.unwrap_or("Teman")),
        QuickIntent::OwedToMe => format!("Piutang {}", contact_name.unwrap_or("Teman")),
    }
}
