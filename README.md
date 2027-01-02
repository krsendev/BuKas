<p align="center">
  <img src="docs/assets/bukas_logo.png" width="124" alt="Logo BuKas" />
</p>

<h1 align="center">BuKas</h1>

<p align="center">
  Aplikasi Android offline-first untuk mencatat arus kas, saldo dompet, cicilan, tagihan rutin, dan hutang-piutang dalam satu tempat.
</p>

## Tampilan Aplikasi

<p align="center">
  <img src="docs/assets/screen_dashboard.png" width="150" alt="Beranda BuKas" />
  <img src="docs/assets/screen_cashflow.png" width="150" alt="Arus Kas dan Dompet" />
  <img src="docs/assets/screen_installments.png" width="150" alt="Cicilan dan PayLater" />
  <img src="docs/assets/screen_debts.png" width="150" alt="Daftar Hutang dan Piutang" />
  <img src="docs/assets/screen_quick_capture.png" width="150" alt="Catat Cepat dan Draf" />
  <img src="docs/assets/screen_settings.png" width="150" alt="Menu Pengaturan" />
</p>

## Fitur Utama

- **Saldo Dompet & Uang Aman (Safe-to-Spend):** Saldo Tunai, Bank, dan E-Wallet dihitung dinamis dari transaksi SQLite. Mutasi hutang dan talangan dipisahkan dari grafik pengeluaran bulanan, sementara cicilan dan tagihan rutin yang jatuh tempo sebelum gajian ikut diperhitungkan di Uang Aman.
- **Cicilan & PayLater Terpisah:** Menu mandiri dengan 19 provider (SPayLater, Kredivo, GoPay Later, Akulaku, Indodana, Atome, TikTok PayLater, Blibli PayLater, Home Credit, Adira Finance, FIFGROUP, BCA Finance, AEON Credit, BFI Finance, BAF, KreditPlus, WOM Finance, Kartu Kredit, dan Lainnya), mode **Cicilan Baru** maupun **Cicilan Sudah Berjalan** (tanpa memotong saldo dompet), tenor 1 sampai 120 bulan, progress bar tenor tersegmentasi, jadwal tagihan bulanan, serta fitur bayar, lunasi semua, dan batal bayar.
- **Tagihan Rutin Bulanan & Anggaran Kategori:** Catat tagihan berulang (kos, listrik, internet, langganan) lengkap dengan pengingat jatuh tempo dan pembayaran satu ketuk, serta batas anggaran per kategori dengan indikator progres di Arus Kas.
- **Cek Aman Beli (Tunai & Cicilan):** Simulasi cepat sebelum membeli barang tertentu, baik bayar tunai maupun cicilan, untuk melihat dampaknya terhadap Uang Aman dan beban bulanan terhadap pemasukan.
- **Catat Cepat Bahasa Natural, Format Rupiah Otomatis & Draf Aman:** Mendukung input teks santai maupun suara seperti `ditalangin Raka 45rb sate bayar gajian`, `kopi 28rb gopay`, atau `gajian 5jt masuk bca`. Seluruh input nominal langsung terformat rapi (misalnya `Rp 22.500`), semua transaksi mendukung pemilihan dan pengeditan tanggal via kalender, dan draf yang belum disimpan tetap aman saat kartu pencatatan tidak sengaja tertutup (dengan tombol **Reset** untuk mengosongkan).
- **Kartu Brand Bank & E-Wallet Indonesia:** Pilihan tampilan kartu dan logo BCA, Mandiri, BRI, BNI, BSI, SeaBank, Bank Jago, blu, Jenius, CIMB Niaga, Permata, Neobank, GoPay, DANA, OVO, ShopeePay, LinkAja, dan QRIS.
- **Saling Potong (Auto-Netting) & Patungan Grup:** Hutang dan piutang dua arah pada kontak yang sama bisa langsung dipotong secara atomik (FIFO) tanpa mengubah saldo dompet. Tersedia juga perhitungan transfer paling sedikit untuk patungan grup.
- **Pesan WhatsApp 5 Nada & Kartu PNG Lokal:** Pilihan gaya bahasa Santai, Halus, Bercanda, Singkat, dan Mau Bayar, lengkap dengan kartu ringkasan PNG resolusi tinggi berisi rincian, nomor rekening, dan gambar QRIS lokal.
- **Pengaturan Terkelompok, Laporan PDF/CSV, Widget & Update dalam Aplikasi:** Pengaturan disusun menjadi 6 menu sub-halaman agar rapi tanpa banyak scroll (`Dompet`, `Rekening & QRIS`, `Pengingat & gajian`, `Tampilan & keamanan`, `Backup & laporan`, `Pembaruan aplikasi`). Mendukung ekspor laporan PDF/CSV lokal, Home Widget & App Shortcuts, pengingat harian `AlarmManager`, serta cek dan pasang pembaruan langsung dari GitHub Releases.

## Privasi & Keamanan

- **Data Keuangan 100% Lokal di SQLite:** Seluruh catatan dompet, transaksi, cicilan, tagihan rutin, kontak, hutang, dan lampiran disimpan di perangkat. Tidak ada server backend, analitik, pelacakan, atau akun cloud.
- **Pembaruan Aplikasi Terverifikasi (HTTPS Only):** Izin `INTERNET` dan `REQUEST_INSTALL_PACKAGES` digunakan khusus untuk memeriksa dan mengunduh pembaruan resmi dari GitHub Releases (`krsendev/BuKas`). Koneksi dibatasi oleh `network_security_config.xml` (`cleartextTrafficPermitted="false"`), whitelist domain resmi GitHub, verifikasi checksum SHA-256, kesesuaian package ID, proteksi anti-downgrade, dan kecocokan tanda tangan APK.
- **Kunci Biometrik/PIN & `FLAG_SECURE`:** Mendukung kunci aplikasi memakai biometrik atau kredensial perangkat. `FLAG_SECURE` aktif otomatis ketika kunci aplikasi atau mode samarkan nominal dinyalakan agar tangkapan layar dan pratinjau Recents ikut terlindungi.
- **Tanpa Backup Cloud Otomatis:** `allowBackup="false"` dilengkapi aturan pengecualian di `backup_rules.xml` dan `data_extraction_rules.xml`.
- **Validasi Input & File Lokal:** Import backup JSON membatasi ukuran (maksimal 10 MB), mendukung skema v1/v2/v3, dan membuang path file eksternal. Dekode gambar dibatasi ke direktori internal `receipts/` dan `qris/` dengan downsampling aman. `FileProvider` hanya membuka folder `cache/shared_cards/`, `cache/shared_reports/`, dan `cache/apk_updates/`, dan notifikasi memakai `VISIBILITY_PRIVATE`.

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

5. Verifikasi izin, metadata versi, dan tanda tangan APK release:
   ```bash
   "$HOME/Android/Sdk/build-tools/36.0.0/aapt2" dump permissions app/build/outputs/apk/release/app-release.apk
   "$HOME/Android/Sdk/build-tools/36.0.0/aapt2" dump badging app/build/outputs/apk/release/app-release.apk | head -n 5
   "$HOME/Android/Sdk/build-tools/36.0.0/apksigner" verify --verbose app/build/outputs/apk/release/app-release.apk
   ```
