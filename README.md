# BuKas — Buku Kas & Hutang

**BuKas** adalah aplikasi Android **100% offline** (tanpa server, tanpa login, **tanpa izin `INTERNET`**) untuk mencatat arus kas (pemasukan, pengeluaran, transfer dompet) sekaligus hutang-piutang dalam satu buku pintar yang saling terhubung.

## Fitur Utama

- **Safe-to-Spend & Arus Kas Sadar-Hutang** — Saldo dompet (Tunai, Bank, E-Wallet) dihitung dinamis di SQLite, memisahkan *pengeluaran konsumtif* dari *mutasi hutang/talangan*.
- **Quick Capture Bahasa Natural (+ Voice Input)** — Ketik 1 baris santai seperti `"ditalangin Raka 45rb sate bayar gajian"`, `"kopi 28rb qris"`, `"gajian 6.5jt masuk bca"`, atau `"pinjemin Dika 200rb dari dana"`.
- **Generator Pesan WA "Anti-Sungkan" (5 Gaya Bahasa)** — *Santai*, *Halus*, *Bercanda*, *To-the-Point*, dan *Konfirmasi Mau Bayar* lengkap dengan variasi acak, rincian item, info rekening/e-wallet, dan tombol kirim langsung ke WhatsApp.
- **Kartu Tagihan PNG Offline + QRIS Lokal** — Render kartu struk resolusi tinggi (1080px) secara lokal di perangkat dengan maskot BuKas & QRIS pribadi.
- **Auto-Netting ("Saling Potong") & Simplifikasi Grup** — Deteksi otomatis hutang/piutang dua arah dengan eksekusi potong FIFO atomik tanpa memalsukan arus kas, serta kalkulator *Minimum Cash Flow* untuk grup patungan.
- **Anti-Lupa Engine & Privasi** — Pengingat lokal H-1, Hari-H, dan Hari Gajian (`AlarmManager` + `BootReceiver`), *Privacy Blur*, cicilan parsial + foto bukti lokal, *On-Time Streak*, *Private Trust Insight*, dan Backup/Restore JSON lokal.

## Arsitektur

- **UI:** Native Android (Kotlin + Jetpack Compose + Material 3 — *Warm Editorial Fintech*)
- **Core & Database:** Rust crate (`rust-core/`) menggunakan **`rusqlite` (`bundled`)** yang dikompilasi ke `libbukas_core.so` (`arm64-v8a` & `x86_64`) dan dipanggil lewat JNI.
- **Build System:** Gradle 9.6.0, AGP 9.5.3, Kotlin 2.2.10, Android SDK (`compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`), Android NDK 28.2.13676358.

## Membangun & Menjalankan Pengujian

1. **Test Rust Core:**
   ```bash
   PATH="$HOME/.cargo/bin:$PATH" cargo test --manifest-path rust-core/Cargo.toml
   ```
2. **Kompilasi Library Native Android (`libbukas_core.so`):**
   ```bash
   ./scripts/build_rust_android.sh
   ```
3. **Build Debug APK & Unit Test Android:**
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
4. **Verifikasi Tanpa Izin Internet:**
   ```bash
   "$HOME/Android/Sdk/build-tools/36.0.0/aapt2" dump permissions app/build/outputs/apk/debug/app-debug.apk
   ```
