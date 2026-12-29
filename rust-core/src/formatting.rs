use chrono::{Datelike, Duration, NaiveDate};

pub fn format_rupiah(amount: i64) -> String {
    let negative = amount < 0;
    let abs_str = amount.unsigned_abs().to_string();
    let mut out = String::with_capacity(abs_str.len() + abs_str.len() / 3 + 4);
    if negative {
        out.push('-');
    }
    out.push_str("Rp");
    let bytes = abs_str.as_bytes();
    let len = bytes.len();
    for (i, b) in bytes.iter().enumerate() {
        if i > 0 && (len - i) % 3 == 0 {
            out.push('.');
        }
        out.push(*b as char);
    }
    out
}

pub fn unix_epoch_date() -> NaiveDate {
    NaiveDate::from_ymd_opt(1970, 1, 1).expect("valid epoch")
}

pub fn ymd_to_epoch_day(year: i32, month: u32, day: u32) -> Option<i64> {
    let date = NaiveDate::from_ymd_opt(year, month, day)?;
    Some((date - unix_epoch_date()).num_days())
}

pub fn epoch_day_to_date(epoch_day: i64) -> NaiveDate {
    unix_epoch_date() + Duration::days(epoch_day)
}

pub fn days_in_month(year: i32, month: u32) -> u32 {
    let (next_year, next_month) = if month == 12 {
        (year + 1, 1)
    } else {
        (year, month + 1)
    };
    let first_next = NaiveDate::from_ymd_opt(next_year, next_month, 1).expect("valid date");
    (first_next - Duration::days(1)).day()
}

pub fn month_epoch_day_range(year: i32, month: u32) -> (i64, i64) {
    let start = ymd_to_epoch_day(year, month, 1).unwrap_or(0);
    let end = ymd_to_epoch_day(year, month, days_in_month(year, month)).unwrap_or(start);
    (start, end)
}

pub fn add_months_ym(year: i32, month: u32, offset: i32) -> (i32, u32) {
    let total = year as i64 * 12 + (month.clamp(1, 12) as i64 - 1) + offset as i64;
    let ny = total.div_euclid(12) as i32;
    let nm = (total.rem_euclid(12) + 1) as u32;
    (ny, nm)
}

pub fn due_epoch_day_for_ym(year: i32, month: u32, due_day_of_month: i32) -> i64 {
    let clamped_month = month.clamp(1, 12);
    let max_day = days_in_month(year, clamped_month);
    let day = (due_day_of_month.clamp(1, 31) as u32).min(max_day);
    ymd_to_epoch_day(year, clamped_month, day).unwrap_or(0)
}

pub fn next_payday_epoch_day(today_epoch_day: i64, payday_of_month: i32) -> i64 {
    let clamped_day = payday_of_month.clamp(1, 31) as u32;
    let today = epoch_day_to_date(today_epoch_day);
    let this_max = days_in_month(today.year(), today.month());
    let this_payday = NaiveDate::from_ymd_opt(
        today.year(),
        today.month(),
        clamped_day.min(this_max),
    )
    .expect("valid payday");

    if this_payday >= today {
        (this_payday - unix_epoch_date()).num_days()
    } else {
        let (ny, nm) = if today.month() == 12 {
            (today.year() + 1, 1)
        } else {
            (today.year(), today.month() + 1)
        };
        let next_max = days_in_month(ny, nm);
        let next_payday = NaiveDate::from_ymd_opt(ny, nm, clamped_day.min(next_max))
            .expect("valid next payday");
        (next_payday - unix_epoch_date()).num_days()
    }
}

pub fn is_payday(today_epoch_day: i64, payday_of_month: i32) -> bool {
    let clamped_day = payday_of_month.clamp(1, 31) as u32;
    let today = epoch_day_to_date(today_epoch_day);
    let max_day = days_in_month(today.year(), today.month());
    today.day() == clamped_day.min(max_day)
}

pub fn format_date_id(epoch_day: i64) -> String {
    let d = epoch_day_to_date(epoch_day);
    let month = match d.month() {
        1 => "Jan",
        2 => "Feb",
        3 => "Mar",
        4 => "Apr",
        5 => "Mei",
        6 => "Jun",
        7 => "Jul",
        8 => "Ags",
        9 => "Sep",
        10 => "Okt",
        11 => "Nov",
        _ => "Des",
    };
    format!("{} {} {}", d.day(), month, d.year())
}

pub fn format_due_label(due_epoch_day: i64, today_epoch_day: i64) -> String {
    let diff = due_epoch_day - today_epoch_day;
    match diff {
        0 => "Hari ini".to_string(),
        1 => "Besok".to_string(),
        2 => "Lusa".to_string(),
        d if d > 2 && d <= 7 => format!("{} hari lagi", d),
        d if d < 0 => format!("Telat {} hari", -d),
        _ => format_date_id(due_epoch_day),
    }
}

pub fn normalize_name(raw: &str) -> String {
    raw.split_whitespace()
        .collect::<Vec<_>>()
        .join(" ")
        .to_lowercase()
}

pub fn title_case_name(raw: &str) -> String {
    raw.split_whitespace()
        .map(|part| {
            let mut chars = part.chars();
            match chars.next() {
                None => String::new(),
                Some(first) => first.to_uppercase().collect::<String>() + &chars.as_str().to_lowercase(),
            }
        })
        .collect::<Vec<_>>()
        .join(" ")
}

const AVATAR_PALETTE: &[&str] = &[
    "#0F6B54", "#C84B31", "#C98212", "#2F5D8C", "#6E4A8E", "#2D7D7A", "#9B3D5A", "#4F6D3A",
];

pub fn pick_avatar_color(seed: &str) -> &'static str {
    let hash: usize = seed.bytes().fold(0usize, |acc, b| acc.wrapping_mul(31).wrapping_add(b as usize));
    AVATAR_PALETTE[hash % AVATAR_PALETTE.len()]
}
