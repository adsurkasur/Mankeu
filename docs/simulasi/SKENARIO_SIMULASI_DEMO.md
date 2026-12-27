# Skenario Demo Mankeu

Naskah untuk memperagakan Mankeu di depan klien, sekitar 10 menit. Setiap langkah berisi yang diketuk dan
angka yang harus terlihat. Angkanya sama dengan yang diperiksa otomatis oleh `scripts/walk_guide.py`. Semua
data rekaan.

Cerita yang dibawa: **Bu Ani** membuka warung dengan uang Rp500.000. Sore harinya uang di laci berkurang.
Apakah ia rugi?

## Persiapan

1. Pakai HP Android sungguhan, tampilkan ke layar dengan `scrcpy` atau cermin layar.
2. Pasang build terbaru dan mulai dari kosong:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
   ```bash
   adb shell pm clear com.mankeu
   ```
   Perintah kedua **menghapus semua catatan** Mankeu di HP itu. Jangan dipakai di HP yang berisi catatan asli.
3. Nyalakan mode pesawat, untuk menunjukkan bahwa aplikasi tidak butuh internet.

## Bagian 1: satu hari di warung (6 menit)

| Langkah | Yang diketuk | Yang terlihat dan dikatakan |
| --- | --- | --- |
| 1 | **Tambah Usaha**, `Warung Bu Ani`, **Simpan** | Satu isian, langsung siap dipakai |
| 2 | **Catatan → Catat → Modal & ambil pribadi → Tambah modal sendiri**, 500000 | Uang di tangan Rp500.000. Ini modal, bukan untung |
| 3 | **Produk → Tambah produk**, `Air Botol`, **Dibeli untuk dijual**, harga 5000 | Barang siap dijual |
| 4 | **Beranda → Belanja**, 40 botol, 3000 per botol | Uang turun jadi Rp380.000, untung belum berubah: uangnya jadi barang |
| 5 | **Jual**, 20 botol, **Lunas** | Untung Rp40.000: jual Rp100.000, modalnya Rp60.000 |
| 6 | **Jual**, 10 botol, **Belum dibayar**, `Bu Siti` | Untung Rp60.000, uang tetap Rp480.000. Nama Bu Siti muncul di Beranda |
| 7 | **Catatan → Catat → Uang keluar lain**, 20000, Listrik | Untung Rp40.000, uang Rp460.000 |

**Jawaban untuk Bu Ani:** ia untung Rp40.000, walau uangnya berkurang Rp40.000. Rp30.000 masih berupa 10 botol
di rak dan Rp50.000 masih di Bu Siti.

## Bagian 2: dari mana angkanya (2 menit)

1. Buka **Laporan**. Tunjukkan "Uangnya ke mana?" lalu **Kenapa beda dengan untung?**: daftar itu persis
   jawaban di atas.
2. Tunjukkan "Harus jualan berapa supaya tidak rugi?".
3. Kembali ke **Beranda**, ketuk **Uang di tangan**, isi 440000. Muncul "Kurang Rp20.000". Pilih **Diambil untuk
   pribadi**, lalu **Simpan**. Untungnya tetap Rp40.000.

## Bagian 3: kalau pemiliknya belum paham (2 menit)

1. **Lainnya → Bantuan → Coba dulu di warung latihan**. Langkah yang sama, dipandu di layar asli, tanpa
   mengubah catatan.
2. Buka salah satu pelajaran **Pahami usahamu**, lalu geser harganya.

## Pertanyaan yang mungkin muncul

- **Harus online?** Tidak. Internet hanya untuk cadangan Google Drive dan memakai beberapa HP, keduanya opsional.
- **HP hilang?** Pulihkan dari cadangan terkunci kata sandi, dari berkas atau Google Drive.
- **Datanya dikirim ke pengembang?** Tidak. Tidak ada server pengembang, iklan, atau pelacak.
- **Salah catat?** Ketuk catatannya, ubah atau hapus. Stok dan untung ikut dihitung ulang.
- **Utang ke pemasok, titip jual, cicilan?** Belum ada layarnya.
- **Beberapa HP?** Tersedia, tetapi uji dengan dua HP dan akun Google sungguhan belum dilakukan. Jangan
  menjanjikan peragaan langsung.
- **Sudah di Play Store?** Belum rilis produksi; lihat `docs/PLAY_STORE_DEPLOYMENT.md`.
