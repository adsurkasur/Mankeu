# Audit logika, kemudahan pakai, dan fitur Mankeu

Tanggal: 24 Desember 2026. Yang diaudit: branch `fase2-nota-piutang` (`b538728`, 102 commit di depan `main`), karena itu versi terbaru. `main` (`f8a9bee`) dipakai sebagai pembanding. Tidak ada kode aplikasi yang diubah.

## 1. Kesimpulan

Alur pertama Mankeu sudah mudah: buka aplikasi, isi nama usaha, langsung bisa mencatat penjualan. Masalahnya muncul **sesudah** itu, saat pemilik salah ketik atau telat mencatat. Di situ aplikasi sering menolak, dan kadang tidak ada jalan keluarnya sama sekali.

Tiga hal yang paling perlu dibereskan sebelum menambah fitur apa pun:

1. **Salah catat sulit atau tidak bisa dibetulkan** (L1 sampai L4).
2. **Angka untung tidak konsisten**: penjualan yang sama untung Rp30.000 di nota, rugi Rp40.000 di Beranda (L5, L6).
3. **Menghapus cabang bisa ikut menghapus produk, resep, dan produksi secara permanen**, padahal dialognya bilang hanya berlaku kalau belum ada catatan (L7).

Soal overengineering: ya, ada, terutama di belakang layar. Layar utamanya sendiri cukup ringkas. Rinciannya di bagian 5.

## 2. Cara menguji

| Cara | Hasil |
|---|---|
| Baca kode jalur utama (penjualan, belanja, stok, untung, laporan, hapus) | Acuan baris ada di tiap temuan |
| Unit test bawaan proyek | 209 test, 0 gagal |
| Test perangkat bawaan proyek di emulator | 10 gagal, rincian di bagian 9 |
| Test audit baru di emulator ([sumbernya](2026-12-24_AuditReproTest.kt.txt)) | 13 test: 12 gagal, 1 test kontrol lulus |
| Dipakai langsung sebagai pengguna baru di emulator (Android 11, 1080×2400) | Tangkapan layar di bawah |
| Halaman Play Store dan situs aplikasi serupa | Bagian 6 |

Test audit menuliskan apa yang wajar diharapkan pemilik usaha. Jadi test yang **gagal** berarti masalahnya terbukti ada. Test kontrol membuktikan penjualan biasa tetap dihitung benar (modal Rp10.000 untuk 2 botol @Rp5.000).

Label: **[terbukti]** = direproduksi lewat test atau layar. **[kode]** = dibaca dari kode, belum dicoba di layar. **[usulan]** = pendapatku.

## 3. Temuan logika

### Berat

**L1. Penjualan barang dagangan yang telat dicatat ditolak. [terbukti: t01 dan layar]**
Hari ini sudah menjual Aqua, lalu ingat kemarin ada penjualan yang belum dicatat. Aplikasi menolak: "Tanggal nota lebih awal dari penjualan yang modalnya sudah dicatat." Satu-satunya cara adalah memalsukan tanggal. Kode: `FinanceRepository.kt:1335`.

**L2. Nota lama tidak bisa diubah atau dihapus setelah ada penjualan berikutnya. [terbukti: t02]**
"Nota ini memengaruhi modal penjualan berikutnya." Membetulkan harga dengan total yang sama pun ditolak. Kode: `:1240`, `:1333`.

**L3. Belanja barang dagangan yang salah ketik terkunci selamanya. [terbukti: t03 dan layar]**
Di layar, kolom jumlah sudah berisi "1". Mengetik 24 tanpa menghapusnya menghasilkan **124** botol, dan tersimpan. Sesudah itu:
- Mengubah selalu ditolak: "Belanja barang dagangan belum dapat diubah dari transaksi ini." (`:909`)
- Menghapus ditolak begitu ada penjualan: "Belanja ini dipakai untuk modal penjualan berikutnya."

"Hitung stok" bisa membetulkan jumlah stok, tetapi tidak membetulkan uang belanja dan modal per botol.

**L4. Tidak ada tombol hapus untuk uang masuk dan uang keluar biasa. [terbukti: layar dan kode]**
Aku mencatat belanja Rp500.000 yang salah. Halaman ubahnya hanya punya Simpan. Parameter `onDelete` di `EntryScreen.kt:75` tidak pernah dipakai, dan `EventCard` yang punya tombol hapus tidak dipanggil dari mana pun. Padahal Bantuan (`strings.xml:929-930`) bilang setiap kartu punya tombol Hapus. Di `main` tombol itu masih ada, jadi ini **kemunduran** di branch baru.

Pembayaran nota juga tidak bisa dihapus. Akibatnya:
- Menurunkan total nota lunas ditolak dengan saran "Hapus pembayarannya dulu", padahal tombolnya tidak ada. [terbukti: t11]
- Menaikkan total nota lunas atas nama "Umum" ditolak: "Pilih pelanggan untuk nota yang belum lunas." [terbukti: t11 dan layar]

Jalan keluarnya hapus nota lalu buat ulang, dan untuk barang dagangan itu pun bisa terhalang L2.

![Empat jalan buntu saat membetulkan catatan](img/2026-12-24-koreksi-buntu.png)

*Kiri ke kanan: belanja tanpa tombol hapus; stok jadi 124; nota kemarin ditolak; nota lunas tidak bisa dibetulkan.*

**L5. Dua angka untung untuk penjualan yang sama. [terbukti: t05]**
Nota menampilkan untung Rp30.000, Beranda menampilkan rugi Rp40.000. Penyebabnya: nota menghitung modal barang yang terjual, sedangkan Beranda mengurangi seluruh belanja bulan itu (`ProfitCalculator.kt:42`). Pemilik yang baru kulakan untuk sebulan akan melihat usahanya "rugi". Tidak ada penjelasan di layar.

**L6. Kartu Laba Rugi bertentangan dengan dirinya sendiri. [terbukti: layar]**
- "Modal barang terjual" tertulis Rp0, tetapi baris di bawahnya menghitung selisih dengan modal Rp774 (596.000 − 595.226).
- Keterangannya bilang biaya dihitung dari "HPP barang terjual", padahal cara hitung untuk usaha baru tidak memakainya.
- Kartu penjualan minimum memberi cap merah "Tidak Layak" sekaligus menulis "Titik impas belum dapat dihitung".

![Laporan](img/2026-12-24-laporan.png)

**L7. Menghapus cabang menghapus produk, resep, dan produksi secara permanen. [terbukti: t04]**
Pemeriksaan "kosong" (`:752`) tidak melihat produk dan produksi. Dialognya bilang "Kalau belum ada catatan, cabang dihapus permanen", jadi pemilik yang sudah mengisi resep tidak diperingatkan. `main` juga kena.

### Sedang

| No | Temuan | Bukti |
|---|---|---|
| L8 | Menjual 11 padahal tercatat beli 10: modal seluruh nota jadi "belum diketahui", dan tetap begitu untuk penjualan berikutnya walau sudah beli 24 lagi | t10 |
| L9 | Menyalakan sinkronisasi membuat modal semua barang dagangan jadi "belum diketahui". Pengaturan memang menyebutnya, tetapi fitur sync jadi mematikan fitur untung | t07, `:1280` |
| L10 | Usaha lama (hasil migrasi): satu baris bebas Rp2.000 menyembunyikan untung sebulan (tadinya Rp300.000), tanpa cara mengganti metode hitung | t06 |
| L11 | Kategori baru "Bumbu" otomatis dianggap biaya tetap, sehingga penjualan minimum meleset. `main` juga kena | t08, `:783` |
| L12 | Usaha yang dihapus sebenarnya diarsipkan, tetapi tidak ada cara membukanya lagi | t09 |
| L13 | "1.500" di kolom jumlah dibaca 1,5 dan tampil "1,500". Kolom uang membaca titik sebagai ribuan, kolom jumlah sebagai koma. `main` juga kena | layar, `FormFields.kt:80` |
| L14 | Satu kali belanja barang dagangan membuat ekspor Excel ditolak | t12, `:367` |
| L15 | Berkas Excel dari usaha lama (hasil migrasi) ditolak saat diimpor ke usaha baru: "Samakan pengaturan usaha sebelum impor", padahal pengaturannya tidak ada di layar | 3 test bawaan gagal dengan pesan ini, `:2060` |

**Akar L1, L2, L3, dan L8 sama.** Modal per barang dibekukan di tiap nota, lalu dijaga dengan larangan di sembilan tempat (`countKnownTradeSalesFrom`). Kalau modal dihitung ulang dari tanggal yang berubah, sebagian besar larangan itu tidak perlu ada. [usulan]

## 4. Kemudahan pakai

**Yang sudah bagus**
- Dari pertama buka sampai usaha jadi sekitar 3 ketukan, tanpa akun dan tanpa internet.
- Penjualan pertama bisa dicatat tanpa membuat produk, sekitar 6 ketukan.
- Beranda menjawab dua pertanyaan utama: untung bulan ini dan uang di tangan. Tombol Jual, Belanja, Produksi jelas.
- Alasan penolakan biasanya ditulis dengan kalimat biasa, dan isian tidak hilang tanpa konfirmasi.

**Yang membingungkan**

| No | Temuan | Status |
|---|---|---|
| U1 | Laporan Laba Rugi hanya untuk bulan ini. Tidak ada pilihan bulan, jadi rincian bulan lalu tidak bisa dibuka (`ReportsScreen.kt:239`) | terbukti |
| U2 | Laporan penuh istilah akuntansi: Arus Kas Investasi, R/C Ratio, Defisit Puncak, Pembiayaan Terpakai. Arus kas diulang di dua tab | terbukti |
| U3 | Barang dagangan ditandai merah "Resep belum diisi", padahal barang kulakan memang tidak punya resep | terbukti |
| U4 | Potong rambut mendapat keterangan "Modal barang belum diketahui". Jasa tidak bisa dipilih sebagai jenis produk | terbukti |
| U5 | Nota baru sudah terisi 1 barang terakhir. Kalau pemilik menambah barang lain tanpa sadar, barang itu ikut terjual | isian terbukti, dampaknya dugaan |
| U6 | Kulakan barang dagangan ada di tab Produk, bukan di tombol "Belanja" di Beranda | terbukti |
| U7 | Langkah 1 di "Mulai dari sini" adalah membuat produk dan resep, padahal jual dulu pun bisa | terbukti |
| U8 | Tab Produk punya "Tambah produk" dan "Tambah Barang" yang mirip | terbukti |
| U9 | Satu hal punya banyak nama: cabang, unit, tempat usaha, proyek | terbukti |
| U10 | Pencarian hanya mencakup catatan yang sudah dimuat (sekitar 200), dan pesan "tidak ketemu" tidak menyebutkannya | kode |

## 5. Apakah overengineered?

Ya, di beberapa bagian. Kode utamanya 23.909 baris Kotlin, ditambah 122 dokumen (sekitar 266 ribu kata) di `docs/` dan `logs/`.

| Bagian | Kenapa berlebihan | Saran [usulan] |
|---|---|---|
| Utang ke pemasok dan titip jual | Fungsinya ada di repository, tetapi tidak ada layar yang memakainya | Hapus sampai benar-benar dibutuhkan |
| Dua cara hitung untung | Tidak ada layar untuk menggantinya, dan jadi sumber L5, L6, L10, L15 | Pilih satu |
| Penjagaan modal barang di sembilan tempat | Rumit dan hasilnya justru penolakan | Ganti dengan hitung ulang |
| Usaha → Unit → Buku | Warung kecil hanya butuh satu tingkat | Sembunyikan unit sampai cabang kedua dibuat |
| Tiga jalur salinan data: berkas, Drive, sync | Sync paling rumit dan merusak hitungan untung (L9) | Pertahankan cadangan, tunda sync |
| Rencana usaha dan kelayakan | Sekitar 1.300 baris untuk kebutuhan yang jarang | Pertahankan di Lainnya, keluarkan dari Laporan harian |

Yang **jangan** dipangkas: uang sebagai bilangan bulat, cadangan terenkripsi, dan penyimpanan yang atomik.

## 6. Dibandingkan aplikasi serupa

Data Play Store dibaca 24 Desember 2026.

| Aplikasi | Rating | Yang menonjol | Keluhan di ulasan |
|---|---|---|---|
| [BukuWarung](https://play.google.com/store/apps/details?id=com.bukuwarung) | 3,2 (94,8 rb) | Kini terutama agen pembayaran | Terlalu ramai, gagal login OTP |
| [TemanBisnis](https://play.google.com/store/apps/details?id=com.temanbisnisapp.temanbisnis) | 4,1 (1,62 rb) | Stok, utang dengan pengingat, struk | Stok terlalu rumit |
| [Catatan Keuangan Usaha](https://play.google.com/store/apps/details?id=com.mboisdev.catatankeuanganusaha) | 4,5 (1,98 rb) | Sederhana | Data bulan hilang, tidak ada pencarian |
| [HPPku](https://play.google.com/store/apps/details?id=com.sarilabs.hppku) | 4,8 (1,12 rb) | HPP resep dan saran harga jual dari margin | Versi gratis dipangkas |
| [Catat-in](https://play.google.com/store/apps/details?id=com.umkm.app) | 4,9 (869) | Ketik atau ucapkan "kopi 25rb" | – |
| [Qasir](https://play.google.com/store/apps/details?id=com.innovecto.etalastic) | 4,0 (32 rb) | Kasir lengkap, kasbon | Stok tidak cocok |
| [Khatabook](https://play.google.com/store/apps/details?id=com.vaibhavkalpe.android.khatabook) | 4,1 (594 rb) | Utang pelanggan, pengingat WhatsApp | Telepon penawaran pinjaman |
| [Money Manager](https://play.google.com/store/apps/details?id=com.realbyteapps.moneymanagerfree) | 4,9 (472 rb) | Statistik per bulan, catatan favorit, kata sandi | Iklan |

**Pelajarannya**
- Keluhan yang berulang adalah "rumit", "ramai", dan "data hilang". L1 sampai L4 dan L7 persis di wilayah itu.
- Peluang Mankeu: gabungan tanpa login, tanpa internet, HPP resep, dan nota/piutang. Aku tidak menemukan satu halaman aplikasi pun yang menyebut keempatnya sekaligus, tetapi aku tidak memeriksa semua aplikasi.
- Yang ada di pesaing dan belum ada di Mankeu: pilih bulan, saran harga jual dari margin, catatan favorit atau berulang, dan kunci aplikasi.

## 7. Urutan perbaikan [usulan]

1. **Semua catatan bisa diubah dan dihapus.** Pasang lagi tombol hapus, izinkan hapus pembayaran, dan hitung ulang modal barang setelah perubahan (L1 sampai L4, L8).
2. **Cegah kehilangan data.** Perbaiki pemeriksaan cabang kosong dan sediakan cara membuka arsip (L7, L12).
3. **Satu angka untung.** Pilih satu metode, pakai di nota, Beranda, dan Laporan (L5, L6, L10, L15).
4. **Perbaikan kecil yang murah.** Kosongkan jumlah bawaan, tolak titik yang ambigu, hilangkan "Resep belum diisi" untuk barang dagangan, betulkan teks Bantuan (L3, L13, U3, U4).
5. **Laporan sederhana.** Pilihan bulan, lalu masuk, keluar, dan untung. Sisanya pindah ke Rencana usaha (U1, U2).
6. **Pangkas** kode yang tidak punya layar (bagian 5).
7. Baru tambah fitur. Yang paling cocok: saran harga jual dari margin, karena data resepnya sudah ada.

Keputusan yang perlu dari pemilik: metode untung mana yang dipakai. Saranku **modal barang yang terjual**, karena kulakan besar tidak lagi terlihat sebagai kerugian. Belanja tetap terlihat di "Uang di tangan".

## 8. Yang belum diperiksa

- HP sungguhan, login Google, cadangan Drive, dan sync antar-HP.
- Pembaca layar, ukuran huruf besar, dan kinerja dengan data sangat banyak.
- Uji dengan pemilik usaha sungguhan. Penilaian kemudahan di sini berasal dari penelusuranku sendiri.

## 9. Hasil test perangkat bawaan

Semua kelas test di emulator sudah dijalankan pada `b538728`, dalam beberapa bagian. **10 test gagal**, sisanya lulus atau memang dilewati. Artinya branch ini belum siap digabung ke `main` sebelum kesepuluhnya dijelaskan atau dibetulkan.

| Test | Gagal | Penyebab |
|---|---|---|
| `ImportCommitTest` | 3 | Metode untung berkas dan usaha tujuan berbeda (L15) |
| `OneNumberTest` | 2 | Ekspor Excel menolak data titip jual (sejenis L14) |
| `ScaleSimulationTest`, `ViewModelFlowsTest` | 2 | Keduanya memakai contoh `M1_warung_Warung_Bu_Ani.xlsx` dengan format template lama, yang kini ditolak. Pada `ViewModelFlowsTest` sebab ini dugaan |
| `HomeScreenTest` | 1 | Test mencari teks "Buat produk dulu" yang sudah tidak ada di aplikasi |
| `LedgerWindowTest` | 1 | Test mengharapkan perubahan nota ditolak, aplikasi tidak menolaknya |
| `SaleNoteFlowTest` | 1 | Tanda salah pada pembayaran sebagian yang melebihi total tidak terdeteksi. Penyebab belum diketahui |

Kegagalan `ImportCommitTest`, `ScaleSimulationTest`, `ViewModelFlowsTest`, `HomeScreenTest`, `LedgerWindowTest`, dan `SaleNoteFlowTest` muncul lagi saat diulang. `OneNumberTest` hanya dijalankan sekali.
