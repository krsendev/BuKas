use crate::formatting::format_rupiah;
use crate::models::{DebtDirection, PaymentAccountDto, WaMessageRequest, WaMessageResponse, WaTone};

pub fn normalize_indonesian_phone(raw: &str) -> String {
    let digits: String = raw.chars().filter(|c| c.is_ascii_digit()).collect();
    if digits.is_empty() {
        return String::new();
    }
    if let Some(rest) = digits.strip_prefix("0") {
        format!("62{}", rest)
    } else if digits.starts_with("62") {
        digits
    } else if digits.starts_with("8") {
        format!("62{}", digits)
    } else {
        digits
    }
}

fn format_items_block(req: &WaMessageRequest) -> String {
    if !req.include_items || req.items.is_empty() {
        return String::new();
    }
    let mut lines = vec!["\nRincian:".to_string()];
    for item in &req.items {
        if let Some(due) = &item.due_date_label {
            if !due.trim().is_empty() {
                lines.push(format!(
                    "- {} ({}): {}",
                    item.title,
                    due,
                    format_rupiah(item.remaining_amount)
                ));
                continue;
            }
        }
        lines.push(format!("- {}: {}", item.title, format_rupiah(item.remaining_amount)));
    }
    lines.join("\n")
}

fn format_accounts_block(accounts: &[PaymentAccountDto], include: bool) -> String {
    if !include || accounts.is_empty() {
        return String::new();
    }
    let mut lines = vec!["\nBisa transfer ke:".to_string()];
    for acc in accounts {
        let holder = if acc.account_holder.trim().is_empty() {
            String::new()
        } else {
            format!(" a.n. {}", acc.account_holder.trim())
        };
        lines.push(format!(
            "- {} {}{}",
            acc.bank_name.trim(),
            acc.account_number.trim(),
            holder
        ));
    }
    lines.join("\n")
}

pub fn generate_wa_message(req: &WaMessageRequest) -> WaMessageResponse {
    let name = if req.contact_name.trim().is_empty() {
        "ya"
    } else {
        req.contact_name.trim()
    };
    let amount = format_rupiah(req.net_amount.abs());
    let items_block = format_items_block(req);
    let accounts_block = format_accounts_block(&req.payment_accounts, req.include_accounts);
    let variation_count = 3usize;
    let idx = req.variation_index % variation_count;

    let effective_tone = if req.direction == DebtDirection::IOwe && req.tone != WaTone::KonfirmasiBayar {
        &req.tone
    } else {
        &req.tone
    };

    let body = match effective_tone {
        WaTone::Santai => match idx {
            0 => format!(
                "Halo {}! Izin colek santai nih buat catatan yang kemarin totalnya {}. Kalau udah senggang boleh diinfo ya, nggak buru-buru kok 😊{}{}",
                name, amount, items_block, accounts_block
            ),
            1 => format!(
                "Hai {}, lagi rapiin buku kas di BuKas nih dan kelihatan masih ada saldo {}. Kapan-kapan kalau sempat boleh banget dibantu beresin ya. Makasih banyak!{}{}",
                name, amount, items_block, accounts_block
            ),
            _ => format!(
                "Yo {}! Sekadar ngingetin santai soal talangan kemarin sebesar {} biar kita berdua sama-sama nggak lupa. Thank you ya!{}{}",
                name, amount, items_block, accounts_block
            ),
        },
        WaTone::Halus => match idx {
            0 => format!(
                "Halo {}, semoga sehat dan lancar selalu ya. Mohon maaf sebelumnya mengganggu, izin mengingatkan terkait catatan transaksi sebesar {}. Jika sudah berkenan atau ada waktu luang, boleh dibantu konfirmasi ya. Terima kasih banyak atas pengertiannya 🙏{}{}",
                name, amount, items_block, accounts_block
            ),
            1 => format!(
                "Assalamualaikum / Halo {}, apa kabar? Maaf izin menyampaikan pengingat kecil agar tidak terlewat: masih terdapat sisa transaksi sebesar {}. Tidak perlu tergesa, kabari saja ya jika sudah siap. Terima kasih banyak 🙏{}{}",
                name, amount, items_block, accounts_block
            ),
            _ => format!(
                "Halo {}, semoga harimu menyenangkan. Sekadar menindaklanjuti catatan yang belum selesai senilai {}. Apabila sudah memungkinkan, bisa langsung dikabari atau ditransfer ya. Terima kasih sebelumnya 🙏{}{}",
                name, amount, items_block, accounts_block
            ),
        },
        WaTone::Bercanda => match idx {
            0 => format!(
                "Halo {}! Dompetku barusan bisik-bisik katanya kangen sama {} yang kemarin 😂 Kalau sudah sempet boleh diajak reuni ya, santai aja!{}{}",
                name, amount, items_block, accounts_block
            ),
            1 => format!(
                "Permisi {}, BuKas absen bentar nih~ Ada catatan {} yang lagi nunggu di-acc biar statusnya bisa jadi lunas & tenang ✨ Makasih lho sebelumnya!{}{}",
                name, amount, items_block, accounts_block
            ),
            _ => format!(
                "Hai {}, ini pesan pengingat edisi anti-sungkan: biar ingatan kita tetap awet muda, yuk beresin catatan {} kapan-kapan pas kamu udah longgar 😄{}{}",
                name, amount, items_block, accounts_block
            ),
        },
        WaTone::ToThePoint => match idx {
            0 => format!(
                "Halo {}, izin mengingatkan sisa tagihan sebesar {}. Mohon konfirmasinya jika sudah transfer ya. Terima kasih.{}{}",
                name, amount, items_block, accounts_block
            ),
            1 => format!(
                "Reminder catatan transaksi {}: total sisa {}. Terima kasih sebelumnya.{}{}",
                name, amount, items_block, accounts_block
            ),
            _ => format!(
                "Hai {}, sesuai catatan BuKas masih ada saldo sebesar {}. Silakan kabari setelah diselesaikan ya, terima kasih.{}{}",
                name, amount, items_block, accounts_block
            ),
        },
        WaTone::KonfirmasiBayar => match idx {
            0 => format!(
                "Halo {}! Aku mau beresin catatanku ke kamu sebesar {} nih. Boleh kirim nomor rekening atau QRIS-nya ya? Makasih banyak sudah bantu kemarin!{}",
                name, amount, items_block
            ),
            1 => format!(
                "Hai {}, biar nggak lupa dan makin tenang, aku izin lunasi/cicil yang kemarin total {}. Transfer ke mana nih enaknya? Thanks ya!{}",
                name, amount, items_block
            ),
            _ => format!(
                "Halo {}, aku sudah siap selesaikan kewajiban sebesar {}. Mohon info rekening/e-wallet tujuan ya, nanti langsung aku kirim buktinya. Terima kasih 🙏{}",
                name, amount, items_block
            ),
        },
    };

    WaMessageResponse {
        message: body.trim().to_string(),
        normalized_phone: normalize_indonesian_phone(&req.contact_phone),
        tone: req.tone.clone(),
        variation_index: idx,
        variation_count,
    }
}
