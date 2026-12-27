# Panduan Lengkap Isian Google Play Console - Mankeu

Dokumen ini berisi seluruh teks, pilihan jawaban kuesioner kebijakan, dan aset visual yang siap di-copy-paste langsung ke Google Play Console saat mendaftarkan aplikasi **Mankeu** (`com.mankeu`).

---

## 1. Data Aplikasi Dasar (Create App)

| Kolom Input | Isian / Jawaban |
| :--- | :--- |
| **App name** (Nama Aplikasi) | `Mankeu` |
| **Default language** (Bahasa default) | `Indonesian (Indonesia) – id` (atau `English – en-US`) |
| **App or game** | **App** |
| **Free or paid** | **Free** |
| **Declarations** (Pernyataan) | Centang kedua kotak persetujuan kebijakan & hukum ekspor AS. |

---

## 2. Kebijakan & Program Aplikasi (App Content)

Buka menu: **Policy and programs** > **App content** (atau ikuti daftar tugas pada *Dashboard > Set up your app*).

### A. Kebijakan Privasi (Privacy Policy)
* **Privacy Policy URL:**
  ```text
  https://adsurkasur.my.id/mankeu/privacy-policy
  ```

### B. Akses Aplikasi (App Access)
* **Pertanyaan:** Apakah sebagian/seluruh fungsi aplikasi memerlukan login/kredensial khusus?
* **Jawaban:** Pilih **"All functionality is available without special access"** *(Semua fungsi tersedia tanpa batasan khusus)*.
* *Alasan:* Seluruh kalkulator finansial, pembukuan kas harian, dan impor/ekspor Excel berjalan 100% offline tanpa registrasi.

### C. Iklan (Ads)
* **Pertanyaan:** Apakah aplikasi Anda memuat iklan?
* **Jawaban:** Pilih **"No, my app does not contain ads"** *(Tidak, aplikasi saya bebas iklan)*.

### D. Rating Konten (IARC Content Rating)
* Masukkan email kontak pengembang: `adsurkasur.dev@gmail.com`
* Kategori aplikasi: **Utility, Productivity, Communication, or Other** *(Utilitas/Produktivitas)*
* Kuesioner:
  * Kekerasan (Violence): **No**
  * Seksualitas: **No**
  * Bahasa kasar: **No**
  * Obat terlarang / Alkohol / Rokok: **No**
  * Fasilitas interaksi sosial dengan pengguna lain: **No**
  * Berbagi lokasi fisik: **No**
  * Pembelian barang digital: **No**
* Hasil yang diharapkan: **Rated for 3+ / Everyone**.

### E. Target Audiens & Konten (Target Audience)
* **Target Age Group:** Pilih **18 and over** *(18 tahun ke atas)*.
* **Apakah menarik bagi anak-anak:** Pilih **No**.

### F. Aplikasi Pemerintah (Government Apps)
* **Jawaban:** Pilih **No** *(Bukan aplikasi resmi pemerintah)*.

### G. Fitur Keuangan (Financial Features Declaration)
* **Jawaban:** Pilih **"Personal/Business accounting and expense tracking"** *(Akuntansi pribadi/bisnis & pencatatan biaya)*.
* *Peringatan:* **JANGAN** memilih opsi pinjaman (lending), perbankan, dompet digital, atau kripto.

### H. Keamanan Data (Data Safety Form)
* **Apakah aplikasi mengumpulkan data:** **Yes** *(Hanya untuk metadata login opsional jika mencadangkan ke Google Drive pribadi)*.
* **Apakah data dienkripsi in-transit:** **Yes** (HTTPS).
* **Apakah pengguna dapat meminta penghapusan data:** **Yes**. Di aplikasi: Pengaturan → **Hapus semua data** (data di HP, dan bila masuk Google juga berkas Mankeu di Drive dan izin Drive; DEC-020). Di luar aplikasi: bagian 7 kebijakan privasi.
* **URL penghapusan akun** (hanya bila Play Console masih memintanya; sejak Firebase Auth dibuang (spec #8) Mankeu tidak membuat akun di sisi pengembang; isinya keputusan pemilik): `https://adsurkasur.my.id/mankeu/privacy-policy`, bagian 7.
* **Rincian Data yang Dikumpulkan:**
  * **Personal Info > Name & Email:**
    * Dikumpulkan? **Yes** (Opsional, hanya jika pengguna memilih *Sign in with Google*).
    * Dibagikan ke pihak ketiga? **No**.
    * Tujuan: *Account management* & *App functionality*.
  * **Financial Info (Data Keuangan):** **No** (Semua catatan transaksi bisnis dan uang kas disimpan secara lokal di HP pengguna).
  * **Files and Docs:** **No** (File Excel diproses di memori HP, file backup cloud langsung dikirim ke Drive pribadi pengguna).
  * **Device or Other IDs:** **No**.

---

## 3. Detail Halaman Toko (Main Store Listing)

Buka menu: **Grow** > **Store presence** > **Main store listing**.

### A. Pengaturan Toko & Kontak
* **App category:** **Business** (atau **Finance** / **Productivity**)
* **Tags (Label):** Bisnis, Finansial, Pembukuan Kas, Usaha Kecil
* **Email kontak pengembang:** `adsurkasur.dev@gmail.com`
* **Website:** `https://adsurkasur.my.id`

### B. Teks Listing Toko

#### 1. Nama Aplikasi (Maks 30 Karakter)
```text
Mankeu
```

#### 2. Deskripsi Singkat (Maks 80 Karakter)
```text
Catat jualan, lihat untung, stok, dan yang belum bayar. Tanpa internet.
```

#### 3. Deskripsi Lengkap (Maks 4000 Karakter)
```text
Mankeu adalah buku usaha untuk pemilik warung, toko, kuliner, jasa, dan usaha kecil lain. Catat yang terjadi hari ini, lalu lihat untungnya, uangnya, dan siapa yang belum bayar. Tidak perlu paham akuntansi, dan tidak perlu internet.

UNTUNG YANG BENAR
• Untung dihitung dari penjualan dikurangi modal barang yang laku dan biaya lain, bukan dari sisa uang di laci.
• Kalau datanya kurang, angkanya ditandai "perkiraan" beserta sebabnya.
• Laporan satu halaman: untung atau rugi, uangnya ke mana, harus jualan berapa supaya tidak rugi, dan paling banyak keluar untuk apa.

CATAT CEPAT
• Nota penjualan, belanja, uang keluar lain, dan uang yang kamu ambil untuk pribadi.
• Pelanggan bayar nanti? Pilih namanya. Mankeu mengingat sisa tagihannya.
• Salah isi? Semua catatan bisa diubah atau dihapus; stok dan untung ikut dihitung ulang.
• Cocokkan uang di laci dengan catatan, lalu catat selisihnya.

BARANG DAN MODAL
• Barang yang kamu buat sendiri: isi resepnya, modal per barang dihitung otomatis.
• Barang yang dibeli untuk dijual lagi: modalnya mengikuti harga belanja.
• Stok berkurang saat laku dan bertambah saat belanja, dengan peringatan kalau menipis.

RENCANA USAHA
• Cek apakah target penjualan cukup, berapa minimal harus laku, dan berapa modal yang dibutuhkan.

PAHAMI USAHAMU
• Warung latihan: coba semua langkah di layar aslinya, tanpa mengubah catatanmu.
• Pelajaran singkat yang bisa dicoba: beda untung dan uang, menentukan harga, batas supaya tidak rugi, dan memisahkan uang pribadi.

EXCEL DAN PDF
• PDF untuk dicetak atau diberikan ke koperasi dan bank. Excel yang bisa dimasukkan lagi ke Mankeu.

DATAMU MILIKMU
• Semua data tersimpan di HP. Tanpa iklan, tanpa pelacak, tanpa wajib login.
• Cadangan dikunci kata sandi, disimpan sebagai berkas atau di Google Drive milikmu (opsional).
• Bisa dipakai di beberapa HP untuk usaha yang sama lewat Google Drive milikmu (opsional).
```

---

## 4. Berkas Aset Gambar Siap Upload

Aset visual resmi dengan resolusi presisi telah dibuat dan siap di-drag-and-drop dari folder komputer Anda:

| Aset | Ukuran / Format | Lokasi di repo |
| :--- | :--- | :--- |
| **App Icon** | 512 × 512 px (PNG) | `docs/playstore/app_icon_512x512.png` |
| **Feature Graphic** | 1024 × 500 px (PNG) | `docs/playstore/feature_graphic_1024x500.png` |
| **Screenshot 1** | Beranda: untung bulan ini, uang di tangan, yang belum bayar (720 × 1440, 1:2) | `docs/assets/store/screenshot-01-beranda.png` |
| **Screenshot 2** | Laporan: untung atau rugi enam bulan, dan dari mana angkanya (720 × 1440, 1:2) | `docs/assets/store/screenshot-02-laporan.png` |
| **Screenshot 3** | Nota penjualan (720 × 1440, 1:2) | `docs/assets/store/screenshot-03-nota.png` |
| **Screenshot 4** | Produk: modal, harga, untung per barang, stok (720 × 1440, 1:2) | `docs/assets/store/screenshot-04-produk.png` |
| **Screenshot 5** | Pahami usahamu: pelajaran yang bisa dicoba (720 × 1440, 1:2) | `docs/assets/store/screenshot-05-pahami-usahamu.png` |
| **Screenshot 6** | Catatan per hari; ketuk untuk mengubah atau menghapus (720 × 1440, 1:2) | `docs/assets/store/screenshot-06-catatan.png` |
| **Screenshot 7** | Rencana usaha: cukupkah target penjualannya (720 × 1440, 1:2) | `docs/assets/store/screenshot-07-rencana.png` |
| **Screenshot 8** | Memakai Mankeu di beberapa HP (720 × 1440, 1:2) | `docs/assets/store/screenshot-08-beberapa-hp.png` |

---

## 5. Menghubungkan Google Cloud Service Account via "Users and Permissions"

Jika ingin CI/CD GitHub Actions mengupload rilis secara otomatis:

1. **Di Google Cloud Console (`console.cloud.google.com`):**
   - Buat project baru: `Mankeu Cloud`.
   - Buka menu **APIs & Services > Library** -> Cari `Google Play Android Developer API` -> Klik **Enable**.
   - Buka menu **IAM & Admin > Service Accounts** -> Klik **Create Service Account**.
   - Beri nama: `github-actions-deployer` -> Klik **Done**.
   - Klik Service Account tersebut -> Tab **Keys** -> **Add Key > Create new key > JSON** -> Simpan file JSON yang terdownload.
   - Salin alamat email Service Account tersebut (misal `github-actions-deployer@mankeu-cloud.iam.gserviceaccount.com`).

2. **Di Google Play Console (`play.google.com/console`):**
   - Di menu navigasi samping, klik **Users and permissions** (Pengguna dan izin).
   - Klik tombol **Invite new users** (Undang pengguna baru).
   - Masukkan email Service Account Google Cloud di atas ke kolom **Email address**.
   - Pada bagian **App permissions**: Klik **Add app**, centang **Mankeu** (`com.mankeu`), lalu klik **Apply**.
   - Pada bagian **Permissions**: Centang **Manage track releases** dan **Upload release assets**.
   - Klik **Invite user** di pojok kanan bawah.

3. **Di GitHub Repository:**
   - Masukkan seluruh isi teks file JSON tersebut ke Secret:
     `PLAY_STORE_SERVICE_ACCOUNT_JSON` di `https://github.com/adsurkasur/Mankeu/settings/secrets/actions`.