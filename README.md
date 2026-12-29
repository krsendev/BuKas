<p align="center">
  <img src="docs/assets/bukas_logo.png" width="124" alt="Logo BuKas" />
</p>

<h1 align="center">BuKas</h1>

<p align="center">
  Aplikasi Android offline untuk mencatat arus kas, saldo dompet, cicilan, dan hutang-piutang dalam satu tempat.
</p>

## Tampilan Aplikasi

<p align="center">
  <img src="docs/assets/screen_dashboard.png" width="150" alt="Beranda BuKas" />
  <img src="docs/assets/screen_cashflow.png" width="150" alt="Arus Kas dan Dompet" />
  <img src="docs/assets/screen_installments.png" width="150" alt="Cicilan dan PayLater" />
  <img src="docs/assets/screen_debts.png" width="150" alt="Daftar Hutang dan Piutang" />
  <img src="docs/assets/screen_offset.png" width="150" alt="Saling Potong Dua Arah" />
  <img src="docs/assets/screen_wa_card.png" width="150" alt="Kartu Tagihan dan Pesan WhatsApp" />
</p>

## Fitur Utama

- **Saldo Dompet & Uang Aman (Safe-to-Spend):** Saldo Tunai, Bank, dan E-Wallet dihitung dinamis dari transaksi SQLite. Mutasi hutang dan talangan dipisahkan dari grafik pengeluaran bulanan, sementara cicilan yang jatuh tempo sebelum gajian ikut diperhitungkan di Uang Aman.
- **Cicilan & PayLater Terpisah:** Menu mandiri dengan 19 provider (SPayLater, Kredivo, GoPay Later, Akulaku, Indodana, Atome, TikTok PayLater, Blibli PayLater, Home Credit, Adira Finance, FIFGROUP, BCA Finance, AEON Credit, BFI Finance, BAF, KreditPlus, WOM Finance, Kartu Kredit, dan Lainnya), kartu brand dengan filter, progress bar tenor tersegmentasi, jadwal tagihan bulanan, serta fitur bayar, lunasi semua, dan batal bayar.
- **Kartu Brand Bank & E-Wallet Indonesia:** Pilihan tampilan kartu dan logo resmi BCA, Mandiri, BRI, BNI, BSI, SeaBank, Bank Jago, blu, Jenius, CIMB Niaga, Permata, Neobank, GoPay, DANA, OVO, ShopeePay, LinkAja, dan QRIS.
- **Catat Cepat Bahasa Natural:** Mendukung input teks santai maupun suara seperti `ditalangin Raka 45rb sate bayar gajian`, `kopi 28rb gopay`, atau `gajian 5jt masuk bca`.
- **Saling Potong (Auto-Netting) & Patungan Grup:** Hutang dan piutang dua arah pada kontak yang sama bisa langsung dipotong secara atomik (FIFO) tanpa mengubah saldo dompet. Tersedia juga perhitungan transfer paling sedikit untuk patungan grup.
- **Pesan WhatsApp 5 Nada & Kartu PNG Lokal:** Pilihan gaya bahasa Santai, Halus, Bercanda, Singkat, dan Mau Bayar, lengkap dengan kartu ringkasan PNG resolusi tinggi berisi rincian, nomor rekening, dan gambar QRIS lokal.
- **Pengingat Lokal & Utilitas Harian:** Notifikasi H-1, hari jatuh tempo, dan hari gajian via `AlarmManager`, cicilan parsial dengan foto struk lokal, mode gelap, mode samarkan nominal, streak bayar tepat waktu, serta backup/restore JSON lokal.

## Privasi & Keamanan

- **Tanpa Izin Internet:** `AndroidManifest.xml` tidak mendeklarasikan `android.permission.INTERNET`. Tidak ada server, analitik, atau akun cloud.
- **Tanpa Backup Cloud Otomatis:** `allowBackup="false"` dilengkapi aturan pengecualian di `backup_rules.xml` dan `data_extraction_rules.xml`.
- **Proteksi Layar Saat Privacy Blur Aktif:** Aplikasi mengaktifkan `FLAG_SECURE` otomatis ketika nominal disembunyikan agar tangkapan layar dan thumbnail Recents ikut terlindungi.
- **Validasi Input & File Lokal:** Import backup JSON membatasi ukuran (maksimal 10 MB), versi skema, jumlah baris, dan membuang path file eksternal. Dekode gambar dibatasi hanya dari direktori internal `receipts/` dan `qris/` dengan downsampling aman. Cache kartu PNG yang dibagikan dibersihkan otomatis.
- **Tautan Aman & Notifikasi Privat:** Nomor tujuan `wa.me` disaring hanya digit, `FileProvider` hanya membuka folder `cache/shared_cards/`, dan notifikasi memakai `VISIBILITY_PRIVATE`.

## Teknologi

- **UI Android:** Kotlin, Jetpack Compose, Material 3 (`compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`).
- **Core & Database:** Rust (`rust-core/`) dengan `rusqlite` (`bundled`), dikompilasi ke `libbukas_core.so` untuk `arm64-v8a` dan `x86_64` (alignment ELF 16 KB) melalui JNI.
- **Build & Rilis:** Gradle 9.6.0, AGP 9.5.3, Kotlin 2.2.10, Android NDK 28.2.13676358, R8 minify dan resource shrinking.

## Cara Build & Uji

1. Jalankan unit test Rust:
   ```bash
   PATH="$HOME/.cargo/bin:$PATH" cargo test --manifest-path rust-core/Cargo.toml
   ```

2. Build library native Android (`libbukas_core.so`):
   ```bash
   ./scripts/build_rust_android.sh
   ```

3. Build APK debug dan jalankan unit test Android:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

4. Build APK release (R8 minify & signed). Siapkan konfigurasi keystore di `local.properties` atau environment variable:
   ```properties
   BUKAS_STORE_FILE=/path/ke/bukas-release.jks
   BUKAS_STORE_PASSWORD=password_keystore
   BUKAS_KEY_ALIAS=bukas_release
   BUKAS_KEY_PASSWORD=password_key
   ```
   Lalu jalankan:
   ```bash
   ./gradlew assembleRelease
   ```

5. Verifikasi tidak ada izin internet:
   ```bash
   "$HOME/Android/Sdk/build-tools/36.0.0/aapt2" dump permissions app/build/outputs/apk/release/app-release.apk
   ```
