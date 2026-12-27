# Google Play Store Listing, Policy Declarations, and Compliance Guide

This guide provides the complete, authoritative compliance declarations, store listing copy (Indonesian and English), privacy policy hosting instructions, and visual asset inventory for **Mankeu** (`com.mankeu`).

---

## 1. Privacy Policy Hosting (GitHub Pages)

### Live URL
- **Public Privacy Policy URL:** `https://adsurkasur.my.id/mankeu/privacy-policy`
*(Content source: `docs/privacy-policy/id.md` and `en.md` in this repository; the page reads them from GitHub and refreshes within about 15 minutes of a push to `main`.)*

---

## 2. Google Play Console Compliance & Policy Declarations

Follow these exact steps and answers in Google Play Console under **Policy and programs** > **App content**:

### A. Privacy Policy
* **Privacy Policy URL:** `https://adsurkasur.my.id/mankeu/privacy-policy`

---

### B. App Access (Akses Aplikasi)
* **Question:** Is all or part of your app restricted based on login credentials, memberships, or other authentication?
* **Answer:** Select **"All functionality is available without special access"** (*Semua fungsi tersedia tanpa batasan khusus*).
* **Rationale:** The entire core financial functionality (budgeting, actual expense recording, business plan and break-even, stock, Excel template import, PDF export) operates 100% locally on device without registration or login. Google Sign-In is strictly optional for Drive backup.

---

### C. Ads (Iklan)
* **Question:** Does your app contain ads?
* **Answer:** Select **"No, my app does not contain ads"** (*Tidak, aplikasi saya tidak berisi iklan*).
* **Rationale:** The application is 100% ad-free, with zero third-party advertising SDKs or banner frameworks per project invariants (`O-011`).

---

### D. Content Rating (Kuesioner Rating Konten IARC)
Fill in the IARC Content Rating questionnaire as follows:
* **Category:** **Utility, Productivity, Communication, or Other** (*Utilitas, Produktivitas, atau Lainnya*).
* **Violence:** No
* **Sexuality / Adult Material:** No
* **Offensive Language:** No
* **Controlled Substance (Drugs/Alcohol):** No
* **User Interaction / Social Features:** No (Users do not exchange text or media with unknown third parties).
* **Physical Location Sharing:** No
* **Digital Goods / Purchases:** No
* **Expected Result:** **Rated for 3+ / Everyone** (PEGI 3, USK 0, ESRB Everyone).

---

### E. Target Audience and Content (Audiens Target dan Konten)
* **Target Age Group:** Select **"18 and over"** (*18 tahun ke atas*).
* **Could your store listing appeal to children?** Select **"No"** (*Tidak*).
* **Rationale:** The application is designed for adult MSME owners, small business managers, entrepreneurs, and operators managing business finances.

---

### F. Government Apps (Aplikasi Pemerintah)
* **Question:** Is this app developed by or on behalf of a government entity?
* **Answer:** Select **"No"** (*Bukan*).

---

### G. Financial Features Declaration (Fitur Keuangan)
* **Question:** What financial features does your app provide?
* **Answer:** Select **"Personal/Business accounting and expense tracking"** (*Akuntansi pribadi/bisnis dan pelacakan pengeluaran*).
* **Important Guardrails:**
  * **DO NOT** select: Banking, P2P Lending, Crypto, Digital Wallet, Money Transfer, or Investment Brokerage.
  * **Declaration Note:** Mankeu is an on-device MSME cost bookkeeping tool, business plan calculator, and stock tracker. It has no lending, credit, or payment features; an unpaid sale is only a reminder of who still has to pay the owner. It does not process financial transactions, loan applications, banking, or money transfers.

---

### H. Health & Medical Apps (Aplikasi Kesehatan)
* **Question:** Does your app provide human health, medical diagnosis, or clinical features?
* **Answer:** Select **"No"** (*Bukan*).

---

### I. Data Safety Form (Keamanan Data)

Fill in the Google Play Data Safety form with the following answers:

#### 1. Data Collection & Sharing Overview:
* **Does your app collect or share any user data?**
  * Select **"Yes"** (Only for optional Google account metadata during Drive backup).
* **Is all of the user data collected by your app encrypted in transit?**
  * Select **"Yes"** (HTTPS / OAuth 2.0).
* **Do you provide a way for users to request that their data be deleted?**
  * Select **"Yes"**. In the app: Pengaturan → **Hapus semua data** deletes all local data and, when signed in, every Mankeu file in the Drive app folder and the Drive grant (DEC-020). Outside the app: section 7 of the privacy policy (clear app storage, Drive "Delete hidden app data", or an email request).
  * **Delete account URL** (only if Play Console still asks: since Firebase Auth was removed (spec #8) Mankeu creates no developer-side account; the owner decides what to enter): `https://adsurkasur.my.id/mankeu/privacy-policy` (section 7, "Penghapusan Data").

#### 2. Data Types & Purposes:
* **Personal Info > Name & Email Address:**
  * **Collected?** Yes (Optional, collected only if the user explicitly signs in with Google).
  * **Shared?** No (Never shared with third parties or developer servers).
  * **Ephemeral?** No (Held only on the device by Google Sign-In; never sent to developer servers).
  * **Required or Optional?** **Optional** (Users can use 100% of calculation/import features offline without signing in).
  * **Purpose:** **Account Management** & **App Functionality** (Drive backup sync identity).
* **Financial Info (User payment info, Purchase history, Credit score):**
  * **Collected?** **No** (Cash records, plans, and stock are stored exclusively on device in the local SQLite Room database).
* **Files and Docs:**
  * **Collected?** **No** (Excel workbooks and backups are processed on-device; cloud backups and sync change sets (DEC-024) go directly to the user's own Google Drive app folder, end-to-end encrypted with a password or sync passphrase only the user knows; the developer never receives them).
* **Device or Other IDs:**
  * **Collected?** **No** (No advertising IDs, no device trackers).

---

## 3. Store Listing Copy (Teks Listing Toko)

### Bahasa Indonesia (Utama / Default)

#### Nama Aplikasi (Maks 30 Karakter)
```text
Mankeu
```

#### Deskripsi Singkat (Maks 80 Karakter)
```text
Catat jualan, lihat untung, stok, dan yang belum bayar. Tanpa internet.
```

#### Deskripsi Lengkap (Maks 4000 Karakter)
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

### English (United States)

#### App Name (Max 30 Characters)
```text
Mankeu
```

#### Short Description (Max 80 Characters)
```text
Record sales, see profit, stock and who still has to pay. Works offline.
```

#### Full Description (Max 4000 Characters)
```text
Mankeu is a business book for owners of stalls, shops, food businesses, services and other small businesses. Record what happened today, then see your profit, your money and who still has to pay. No accounting knowledge and no internet needed.

PROFIT YOU CAN TRUST
• Profit is sales minus the cost of what was sold and other costs, not what is left in the drawer.
• When information is missing, the figure is marked as an estimate, with the reason.
• A one-page report: profit or loss, where the money went, how much you must sell to avoid a loss, and what you spent most on.

QUICK TO RECORD
• Sale notes, purchases, other expenses, and money you take for yourself.
• Customer pays later? Pick their name. Mankeu remembers what is left.
• Made a mistake? Every record can be changed or deleted; stock and profit follow.
• Compare the money in the drawer with your records, then record the difference.

GOODS AND COST
• Things you make: fill in the recipe and the cost per item is worked out for you.
• Things you buy to resell: the cost follows what you paid.
• Stock goes down with sales and up with purchases, with a warning when it runs low.

BUSINESS PLAN
• Check whether your sales target is enough, the least you must sell, and the money you need to start.

UNDERSTAND YOUR BUSINESS
• A practice stall: try every step on the real screens without touching your own records.
• Short lessons you can try: profit versus cash, setting a price, the least you must sell, and keeping personal money apart.

EXCEL AND PDF
• A PDF to print or hand to a cooperative or bank. An Excel file that loads back into Mankeu.

YOUR DATA IS YOURS
• All data stays on your phone. No ads, no trackers, no required login.
• Backups are locked with your password, kept as a file or in your own Google Drive (optional).
• Use it on several phones for the same business through your own Google Drive (optional).
```

---

## 4. Visual Store Assets Inventory (`docs/assets/store/`)

The following visual assets are prepared and cataloged in `docs/assets/store/`:

| Asset Name | Resolution / Format | Purpose | File Location |
| :--- | :--- | :--- | :--- |
| **App Icon** | 512 x 512 px PNG (32-bit) | Launcher & Google Play Store Icon | `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png` |
| **Feature Graphic** | 1024 x 500 px PNG | Google Play Store Banner Header | `docs/playstore/feature_graphic_1024x500.png` |
| **Screenshot 01** | 720 x 1440 px PNG Phone (1:2) | Beranda: untung bulan ini, uang di tangan, yang belum bayar | `docs/assets/store/screenshot-01-beranda.png` |
| **Screenshot 02** | 720 x 1440 px PNG Phone (1:2) | Laporan: untung atau rugi enam bulan, dan dari mana angkanya | `docs/assets/store/screenshot-02-laporan.png` |
| **Screenshot 03** | 720 x 1440 px PNG Phone (1:2) | Nota penjualan | `docs/assets/store/screenshot-03-nota.png` |
| **Screenshot 04** | 720 x 1440 px PNG Phone (1:2) | Produk: modal, harga, untung per barang, stok | `docs/assets/store/screenshot-04-produk.png` |
| **Screenshot 05** | 720 x 1440 px PNG Phone (1:2) | Pahami usahamu: pelajaran yang bisa dicoba | `docs/assets/store/screenshot-05-pahami-usahamu.png` |
| **Screenshot 06** | 720 x 1440 px PNG Phone (1:2) | Catatan per hari; ketuk untuk mengubah atau menghapus | `docs/assets/store/screenshot-06-catatan.png` |
| **Screenshot 07** | 720 x 1440 px PNG Phone (1:2) | Rencana usaha: cukupkah target penjualannya | `docs/assets/store/screenshot-07-rencana.png` |
| **Screenshot 08** | 720 x 1440 px PNG Phone (1:2) | Memakai Mankeu di beberapa HP | `docs/assets/store/screenshot-08-beberapa-hp.png` |

Screenshots come from the running app: `scripts/capture_help_screenshots.ps1` and `scripts/walk_guide.py`, then `py -I scripts/make_store_screenshots.py`, so they always show the current app. Play rejects a long side over twice the short side; the old 1080 x 2400 shots (2.22) and the pre-DEC-014 tablet shots were removed on 2026-10-22.

---

## 5. Contact & Support Information

* **Developer Name:** Mankeu
* **Support Email:** `adsurkasur.dev@gmail.com`
* **Website / Privacy Policy:** `https://adsurkasur.my.id/mankeu/privacy-policy`
* **Target Category:** Productivity / Business / Tools
* **Primary Tags:** Agriculture, Farm Finance, Calculator, Bookkeeping, Agribusiness, Feasibility