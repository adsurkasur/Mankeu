---
status: current
last_verified: 2026-12-27
audience: owner-testers-and-maintainers
sensitivity: internal
---

# Panduan Tes Manual

Panduan ini menguji build debug Mankeu (Room schema 15), bukan rilis Play Store. Gunakan data rekaan; jangan jadikan build debug satu-satunya tempat catatan keuangan asli.

## 1. Jalankan aplikasi

1. Buka folder `mankeu` di Android Studio dan tunggu Gradle sync selesai.
2. Nyalakan emulator dari **Device Manager**, atau sambungkan ponsel dengan USB debugging.
3. Pilih konfigurasi `app`, lalu Run.

Alternatif: pasang `app/build/outputs/apk/debug/app-debug.apk`. Package `com.mankeu` dengan debug signing bukan identitas rilis.

## 2. Satu hari di warung

`scripts/walk_guide.py` menjalankan langkah yang sama secara otomatis di emulator dan memeriksa angkanya.

1. Buat usaha `Warung Bu Ani`.
2. **Catatan → Catat → Modal & ambil pribadi**, pilih **Tambah modal sendiri**, Rp500.000.
3. **Produk → Tambah produk**: `Air Botol`, jenis **Dibeli untuk dijual**, harga jual Rp5.000.
4. **Belanja** Air Botol 40, harga Rp3.000 per buah.
5. **Jual** 20 Air Botol, Lunas.
6. **Jual** 10 Air Botol ke `Bu Siti`, Belum dibayar.
7. **Catatan → Catat → Uang keluar lain** Rp20.000 untuk listrik.

| Yang dilihat | Hasil yang benar | Asalnya |
| --- | ---: | --- |
| Untung bulan ini | Rp40.000 | jual 150.000 − modal barang 90.000 − listrik 20.000 |
| Uang di tangan | Rp460.000 | 500.000 − 120.000 + 100.000 − 20.000 |
| Belum dibayar pelanggan | Rp50.000 | 10 botol Bu Siti |
| Stok Air Botol | 10 | 40 − 30 |

Di **Laporan**, "Kenapa beda dengan untung?" harus menjelaskan selisih antara untung dan perubahan uang tanpa sisa.

## 3. Ubah, hapus, dan cocokkan uang

1. Di **Catatan**, ketuk belanja Air Botol dan ganti harganya menjadi Rp3.500. Untung menjadi Rp25.000 dan uang Rp440.000. Kembalikan ke Rp3.000.
2. Di Beranda, ketuk **Uang di tangan** dan isi Rp440.000. Muncul "Kurang Rp20.000". Pilih **Diambil untuk pribadi** lalu Simpan. Uang menjadi Rp440.000 dan untung tetap Rp40.000.
3. Hapus catatan ambil pribadi itu dari **Catatan**. Uang kembali Rp460.000.

## 4. Persistensi, usaha lain, dan cabang

1. Tutup paksa aplikasi lalu buka lagi. Usaha terakhir terbuka kembali, semua angka sama.
2. Tambah usaha `Usaha Uji Kedua` dan pindah ke sana. Semua angka mulai dari Rp0.
3. Hapus usaha yang punya catatan: usaha itu disembunyikan, dan **Tampilkan lagi** mengembalikannya lengkap dengan produk dan catatannya.

## 5. Rencana usaha

Dari Beranda, buka **Rencana usaha**. Isi target penjualan, satu biaya bulanan, dan modal. Halaman harus menjawab apakah targetnya cukup dan berapa minimal harus laku. Bila harga jual di bawah modal barang, muncul peringatan bahwa setiap penjualan menambah rugi.

## 6. Stok bahan

1. Di **Produk → Bahan**, tambah bahan dengan stok awal 10 dan batas minimum 3.
2. Kurangi 8: stok menjadi 2 dan muncul peringatan menipis di Beranda.
3. Hitung ulang menjadi 0: diterima.

## 7. Impor templat dan Batalkan impor

1. Di **Lainnya → Ambil dari / Simpan ke Excel**, simpan Excel dari `Warung Bu Ani`.
2. Pindah ke `Usaha Uji Kedua` lalu ambil berkas tadi. Pratinjau menampilkan jumlah baris dan kategori baru, lalu Simpan.
3. Impor berkas yang sama sekali lagi: pratinjau memberi peringatan duplikat (impor tetap diizinkan). Batalkan pratinjau.
4. Di **Riwayat pengambilan**, ketuk **Batalkan pengambilan data** pada berkas tadi. Catatan dari berkas itu hilang, dan riwayatnya ditandai dibatalkan.
5. Impor berkas Excel lain yang bukan templat Mankeu: harus ditolak dengan daftar lembar atau kolom yang bermasalah.

## 8. Cadangan dan pemulihan

1. Buat cadangan ke berkas dengan kata sandi minimal 8 karakter.
2. Tambah satu catatan baru, lalu pulihkan cadangan tadi. Pratinjau menampilkan jumlah data; setelah dipulihkan, catatan baru itu hilang dan data cadangan kembali.
3. Coba pulihkan dengan kata sandi salah: harus gagal tanpa mengubah data.

## 9. Tampilan tablet

Di perangkat virtual tablet, pastikan navigasi berpindah dari baris bawah ke rail di sisi kiri (lebar 840dp ke atas), kartu tidak saling menimpa, dan formulir, laporan, serta pratinjau impor tetap dapat dipakai.

## 10. Batas kegagalan

Jangan menyatakan build lolos bila terjadi salah satu hal berikut:

- angka berubah setelah restart;
- catatan usaha atau cabang lain tercampur;
- tambahan modal atau uang yang diambil untuk pribadi mengubah untung;
- Ubah membuat kartu baru alih-alih mengganti kartu yang sama;
- data berubah sebelum pratinjau impor disetujui;
- berkas bukan templat diterima;
- aplikasi crash, membeku, atau kehilangan data.

Catat perangkat/API, langkah, hasil yang diharapkan, hasil sebenarnya, tangkapan layar, dan apakah masalah dapat diulang.
