<p align="center">
  <img src="docs/playstore/feature_graphic_1024x500.png" alt="Mankeu — Manajemen Keuangan Usaha dan Pembukuan UMKM" width="100%" />
</p>

<h1 align="center">Mankeu</h1>

<p align="center">
  <strong>Catat jualan, lihat untung, dan pahami usahamu. Offline, privat, dan dibuat untuk pemilik usaha, bukan akuntan.</strong>
</p>

<p align="center">
  <a href="https://github.com/adsurkasur/Mankeu/actions/workflows/android.yml"><img src="https://github.com/adsurkasur/Mankeu/actions/workflows/android.yml/badge.svg" alt="Android CI" /></a>
  <a href="https://github.com/adsurkasur/Mankeu/releases"><img src="https://img.shields.io/badge/versi-0.1.0-2E7D32" alt="Versi 0.1.0" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin dan Jetpack Compose" />
  <a href="./LICENSE"><img src="https://img.shields.io/badge/lisensi-GPLv3-blue" alt="Lisensi GPLv3" /></a>
</p>

---

## Tentang

Mankeu membantu pemilik usaha kecil menjawab pertanyaan sehari-hari: **untung atau rugi, uangnya ke mana,
siapa yang belum bayar, dan harus jualan berapa supaya tidak rugi.** Setiap layar dibuat untuk menjawab satu
pertanyaan itu; alasan dan rujukannya ada di [dasar desain](docs/design/DASAR_DESAIN.md).

- **Tanpa istilah akuntansi.** Yang tampil adalah untung, modal barang, belanja, dan uang di tangan.
- **Offline dan privat.** Semua data tersimpan di HP. Tidak perlu login, tidak ada iklan, tidak ada pelacak,
  dan tidak ada server milik pengembang.
- **Semua bisa diperbaiki.** Catatan lama pun bisa diubah atau dihapus; stok, modal, dan untung dihitung ulang.
- **Uang dihitung tepat.** Semua nominal disimpan sebagai rupiah bulat.

## Tampilan

<table>
  <tr>
    <td align="center"><img src="docs/assets/store/screenshot-01-beranda.png" width="200" alt="Beranda" /><br /><sub><b>Beranda</b><br />Untung, uang di tangan, yang belum bayar</sub></td>
    <td align="center"><img src="docs/assets/store/screenshot-02-laporan.png" width="200" alt="Laporan" /><br /><sub><b>Laporan</b><br />Satu bulan, lima pertanyaan</sub></td>
    <td align="center"><img src="docs/assets/store/screenshot-03-nota.png" width="200" alt="Nota penjualan" /><br /><sub><b>Nota penjualan</b><br />Untung langsung terlihat</sub></td>
    <td align="center"><img src="docs/assets/store/screenshot-04-produk.png" width="200" alt="Produk" /><br /><sub><b>Produk</b><br />Modal, harga, untung, stok</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/assets/store/screenshot-05-pahami-usahamu.png" width="200" alt="Pahami usahamu" /><br /><sub><b>Pahami usahamu</b><br />Pelajaran yang bisa dicoba</sub></td>
    <td align="center"><img src="docs/assets/store/screenshot-06-catatan.png" width="200" alt="Catatan" /><br /><sub><b>Catatan</b><br />Ketuk untuk memperbaiki</sub></td>
    <td align="center"><img src="docs/assets/store/screenshot-07-rencana.png" width="200" alt="Rencana usaha" /><br /><sub><b>Rencana usaha</b><br />Cukupkah targetnya?</sub></td>
    <td align="center"><img src="docs/assets/store/screenshot-08-beberapa-hp.png" width="200" alt="Beberapa HP" /><br /><sub><b>Beberapa HP</b><br />Satu usaha, beberapa HP</sub></td>
  </tr>
</table>

## Fitur

- **Mencatat:** nota penjualan (lunas, sebagian, atau dibayar nanti), belanja, uang masuk dan keluar lain, tambahan
  modal, dan uang yang diambil untuk pribadi.
- **Cocokkan uang:** bandingkan uang di laci dengan catatan, lalu catat selisihnya.
- **Produk:** barang buatan sendiri dengan resep, barang yang dibeli untuk dijual lagi, dan jasa. Modal, untung per
  barang, dan stok dihitung otomatis.
- **Laporan:** satu halaman per bulan dengan grafik enam bulan, bisa disimpan sebagai PDF atau Excel.
- **Rencana usaha:** target, biaya, alat, dan modal; hasilnya penjualan minimal dan modal yang dibutuhkan.
- **Excel:** satu template untuk mengisi banyak catatan sekaligus, dengan pratinjau dan pembatalan. Hasil simpan Excel
  bisa dimasukkan lagi. Utang pemasok dan titip jual belum didukung.
- **Cadangan dan beberapa HP:** cadangan terenkripsi (AES-256-GCM, kunci PBKDF2-HMAC-SHA256 310.000 iterasi) ke berkas
  atau Google Drive pribadi, dan sinkronisasi antar-HP yang terenkripsi ujung ke ujung.
- **Belajar di dalam aplikasi:** "warung latihan" memandu langkah demi langkah di layar aslinya tanpa menyentuh catatan
  usaha, pelajaran interaktif "Pahami usahamu", dan bantuan pendek di tiap halaman. Isi yang sama tersedia sebagai
  [panduan interaktif](docs/panduan/index.html) dan [panduan untuk dibaca](docs/panduan/PANDUAN_PENGGUNAAN_MANKEU.md).

## Teknologi

| Bagian | Pilihan |
| :--- | :--- |
| Bahasa | Kotlin, coroutines dan `StateFlow` |
| Antarmuka | Jetpack Compose, Material 3 (tema terang dan gelap) |
| Data lokal | Room (SQLite), skema 15 |
| Uang | Rupiah bulat (`Long`) di seluruh perhitungan dan penyimpanan |
| Excel | Pembaca dan penulis OOXML sendiri, tanpa Apache POI |
| Kriptografi | `javax.crypto` bawaan platform: PBKDF2-HMAC-SHA256, AES-256-GCM, Android Keystore |
| Cloud (opsional) | Google Drive REST API v3 (`appDataFolder`), Google Sign-In |
| Build | Gradle, R8 untuk rilis, GitHub Actions |
## Membangun dari kode sumber

**Prasyarat:** JDK 17, Android SDK Platform 36.

```bash
./gradlew testDebugUnitTest      # unit test JVM
./gradlew lintDebug              # lint
./gradlew connectedDebugAndroidTest   # instrumented test (emulator/perangkat menyala)
./gradlew assembleDebug          # APK debug: app/build/outputs/apk/debug/
./gradlew bundleRelease          # AAB rilis (penandatanganan lewat variabel KEYSTORE_*)
```

Penandatanganan dan alur rilis Play Console dijelaskan di
[`docs/PLAY_STORE_DEPLOYMENT.md`](docs/PLAY_STORE_DEPLOYMENT.md).

## Kualitas

- **Test unit dan instrumented** untuk keseimbangan jurnal, rencana usaha dan BEP, stok, migrasi
  skema, cadangan terenkripsi, round-trip templat Excel, sinkronisasi dua HP, dan alur di ViewModel.
- **Simulasi skala UMKM**: setahun data usaha mikro, kecil, dan menengah diimpor lewat jalur Excel
  yang asli, dan setiap angka dicocokkan dengan hitungan independen
  ([bukti](docs/evidence/2026-10-22_simulasi_skala_umkm/)).
- **Audit pra-rilis** beserta uji sebagai pengguna awam dan mahir:
  [`docs/audit/2026-10-22_AUDIT_PRA_RILIS.md`](docs/audit/2026-10-22_AUDIT_PRA_RILIS.md).

Standar lengkapnya ada di [`docs/QUALITY_GATES.md`](docs/QUALITY_GATES.md).

## Dokumentasi

| Dokumen | Isi |
| :--- | :--- |
| [Panduan](docs/panduan/PANDUAN_PENGGUNAAN_MANKEU.md) | Memahami usaha dan memakai Mankeu, langkah demi langkah |
| [Dasar desain](docs/design/DASAR_DESAIN.md) | Tujuan tiap layar dan literatur UMKM yang melandasinya |
| [Peta dokumentasi](docs/README.md) | Semua dokumen produk dan teknis |
| [Log keputusan](logs/DECISION_LOG.md) | Keputusan produk dan teknis (DEC-xxx) |
| [Changelog](logs/CHANGELOG.md) | Perubahan per versi |
| [Kebijakan privasi](docs/privacy-policy/id.md) | Data apa yang ada dan di mana disimpan |

## Status

Versi **0.1.0** disiapkan untuk rilis produksi pertama di Google Play. Versi sebelumnya (0.0.4–0.0.6)
beredar di jalur pengujian internal.

## Lisensi

Dirilis di bawah [GNU General Public License v3.0](./LICENSE).
Hak cipta © 2026 adsurkasur &lt;adsurkasur.dev@gmail.com&gt;.
