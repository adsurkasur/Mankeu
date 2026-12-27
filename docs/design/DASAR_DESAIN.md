---
status: active
last_verified: 2026-12-27
audience: human-and-ai
sensitivity: internal
evidence_basis:
  - permintaan pemilik 2026-12-27 (desain by intent, literatur berorientasi UMKM)
  - sumber pada bagian "Sumber" di bawah
  - logs/DECISION_LOG.md (DEC-059, DEC-060)
---

# Dasar Desain

Aturan utamanya satu: **setiap layar dan setiap kartu menjawab satu pertanyaan yang memang diajukan pemilik
usaha kecil.** Kalau sebuah angka atau grafik tidak menjawab pertanyaan dan tidak menuntun ke tindakan, angka
itu tidak ditampilkan.

## Pertanyaan tiap layar

| Layar | Pertanyaan pemilik | Yang menjawab |
| --- | --- | --- |
| Beranda | Apa kabar usahaku, dan apa yang harus kulakukan sekarang? | Untung bulan ini, uang di tangan, siapa yang belum bayar, stok menipis, tombol catat |
| Catatan | Apa saja yang sudah terjadi, dan mana yang harus dibetulkan? | Daftar per hari; ketuk untuk mengubah atau menghapus |
| Produk | Berapa untung tiap barang, harganya cukup, masih ada stok? | Modal, harga, untung per satuan, stok |
| Laporan | Untung atau rugi? Dari mana? Uangnya ke mana? Harus jualan berapa? Paling banyak keluar untuk apa? | Satu halaman, satu bulan, lima kartu dengan urutan pertanyaan itu |
| Rencana usaha | Kalau aku mulai atau menambah usaha, target penjualannya cukup? | Penjualan minimal, untung kalau target tercapai, modal yang dibutuhkan |
| Pahami usahamu (Bantuan) | Kenapa angkanya begitu? | Empat pelajaran yang bisa dicoba |
| Warung latihan (Beranda kosong, Bantuan) | Bagaimana cara memakainya, dan apa akibatnya pada uang dan untungku? | Tujuh langkah di layar asli; tiap langkah menunjukkan uang dan untung sebelum dan sesudahnya |

## Keputusan dan alasannya

| Keputusan | Alasan | Sumber |
| --- | --- | --- |
| Satu cara menghitung untung untuk semua usaha; pilihan "cara hitung" dihapus | Untung yang disebut pemilik sering berbeda dari penjualan dikurangi belanja, terutama karena waktu belanja dan waktu laku berbeda. Jadi belanja baru menjadi biaya saat barangnya laku | 7 |
| Untung selalu tampil; kalau datanya kurang diberi tanda "perkiraan" beserta sebabnya | Banyak pengeluaran kecil tidak tercatat dan modal per barang jarang diketahui persis. Angka yang disembunyikan tidak membantu siapa pun | 2, 5, 7 |
| Kartu "Uangnya ke mana?" memisahkan uang usaha dari uang pemilik | Pedoman BI/IAI meminta uang untuk pemilik dicatat terpisah dari belanja usaha. Uang yang diambil tanpa dicatat membuat pemilik merasa untung karena uangnya terlihat ada | 1, 2, 4, 8 |
| "Kenapa beda dengan untung?" menjabarkan selisih sampai rupiah terakhir | Uang di laci dan untung adalah dua hal yang paling sering disamakan | 2, 7 |
| "Cocokkan uang" dari Beranda | Menghitung laci dan membandingkannya dengan catatan termasuk aturan sederhana yang terbukti dipraktikkan; pelatihan akuntansi biasa tidak memberi perubahan berarti | 6 |
| Penjualan minimal ditulis sebagai rupiah sebulan, tanpa istilah titik impas | Istilah akuntansi membuat pemilik bingung harus mulai dari mana | 2, 6 |
| Panduan berisi pelajaran yang bisa dicoba, dengan contoh warung | Panduan praktik lokal ditambah dorongan yang mudah dilihat menaikkan praktik usaha dan untung pada pengecer di Indonesia | 3 |
| Latihan dilakukan di layar asli dengan catatan sementara, bukan tur yang menunjuk tombol | Pemilik mengerjakan sendiri dan melihat akibatnya; catatan sungguhan tidak tersentuh | pilihan desain; arah dari pemilik, DEC-061 |
| Batang tipis enam bulan; bulan kosong dibiarkan kosong; ketuk batang untuk pindah bulan | Pertanyaannya adalah "membaik atau tidak", dan itu dibaca dari beberapa bulan berdampingan. Satu batang selebar layar tidak menjawab apa pun | 10, pilihan desain |
| Batang mendatar menggantikan lingkaran komposisi biaya | Panjang dari satu garis awal lebih mudah dibandingkan daripada sudut atau luas | 10 |
| Bulan yang masih berjalan tidak diberi panah naik/turun | Tanggal 3 selalu tampak anjlok dibanding sebulan penuh | pilihan desain |
| Rugi disebut "Rugi Rp310.000", bukan "Untung -Rp310.000" | Kata lebih cepat dipahami daripada tanda minus | pilihan desain |
| Halaman pertama PDF memakai susunan sumber dan penggunaan dana | Itu laporan utama dalam pedoman BI/IAI, yang salah satu tujuannya mendukung pengajuan pinjaman | 1 |

"Pilihan desain" berarti tidak ada bukti langsung; alasannya logika pemakaian dan perlu dicek dengan pengguna.

## Istilah

Yang dipakai: untung, rugi, modal barang, penjualan, belanja, uang di tangan, belum dibayar, utang, cabang,
penjualan minimal. Yang tidak dipakai di layar: laba bersih, HPP (kecuali dalam kurung), BEP, omzet, prive,
arus kas, aset, persediaan, piutang, beban. `ScreenLanguageTest` menolak sebagian besar istilah itu.
Lembar Excel masih memakai istilah formal karena dibaca juga oleh pendamping dan pemberi pinjaman.

## Batas bukti

- Tidak ada sumber yang menguji Mankeu. Yang didukung adalah arah desainnya, bukan hasilnya.
- Sumber 2 dan 4 adalah studi kasus kecil (tiga usaha dan satu warung), jadi hanya menunjukkan bahwa masalahnya
  nyata, bukan seberapa umum.
- Sumber 6 dan 7 berasal dari luar Indonesia (Republik Dominika dan Sri Lanka).
- Uji dengan pemilik usaha sungguhan belum dilakukan; rencananya ada di `docs/RESEARCH_AND_VALIDATION.md`.

## Sumber

Usaha mikro dan kecil di Indonesia:

1. Bank Indonesia dan Ikatan Akuntan Indonesia (2015). *Pedoman Teknis Pencatatan Transaksi Keuangan Usaha Mikro
   dan Kecil Perorangan*. [PDF](https://www.bi.go.id/id/umkm/penelitian/Documents/4%20Pedoman%20Teknis%20Perorangan.pdf).
   **Dibaca penuh.** Laporan sumber dan penggunaan dana: hlm. 24 dan 41-42; uang pemilik terpisah: hlm. 35 dan 38.
2. Mohamad, Abas, Kanti, Agone, dan Mohehu (2026). Persepsi pelaku usaha tentang penerapan akuntansi sederhana.
   *JIMB* 8(3), Universitas Negeri Gorontalo.
   [PDF](https://ejurnal.ung.ac.id/index.php/JIMB/article/download/37044/12566). **Dibaca penuh.** Tiga UMKM, wawancara.
3. Dalton, Rüschenpöhler, Uras, dan Zia (2021). Curating Local Knowledge: Experimental Evidence from Small Retailers
   in Indonesia. *Journal of the European Economic Association* 19(5), 2622-2657.
   [Abstrak](https://ideas.repec.org/a/oup/jeurec/v19y2021i5p2622-2657..html). **Hanya abstrak.** Setelah 18 bulan,
   untung naik sampai 35% dan penjualan 16,7% pada kelompok buku panduan dengan pendampingan atau film.
4. Susila dan Nofita W (2026). Pemisahan kas usaha dan pribadi. *IJMST* 4(3), 4977-4989.
   [Abstrak](https://journal.ilmudata.co.id/index.php/ijmst/article/view/13356). **Hanya abstrak.** Satu warung.
5. Studi harga pokok pada Rumah Makan Bungo Lado, Jambi
   ([halaman](https://online-journal.unja.ac.id/mankeu/article/view/54315)). **Hanya ringkasan hasil pencarian;**
   halamannya tidak bisa dibuka. Modal per porsi menurut pemilik Rp8.961, menurut hitungan lengkap Rp10.070.

Usaha mikro dan kecil di negara lain:

6. Drexler, Fischer, dan Schoar (2014). Keeping It Simple: Financial Literacy and Rules of Thumb. *AEJ: Applied
   Economics* 6(2), 1-31. [Halaman](https://www.aeaweb.org/articles?id=10.1257/app.6.2.1),
   [naskah Maret 2013](https://web.mit.edu/aschoar/www/KIS-DFS-March2013.pdf). **Naskah 2013 dibaca penuh.** Uji acak
   1.193 pengusaha mikro; aturan sederhana memperbaiki praktik 6-12 poin persentase, pelatihan akuntansi biasa tidak.
7. de Mel, McKenzie, dan Woodruff (2009). Measuring Microenterprise Profits. *Journal of Development Economics*
   88(1), 19-31. [Naskah Bank Dunia 2007](https://documents1.worldbank.org/curated/en/374121468177529587/pdf/wps4229.pdf).
   **Naskah 2007 dibaca penuh.** Untung yang disebut pemilik hanya berkorelasi 0,2-0,3 dengan penjualan dikurangi
   pengeluaran; penyebab utamanya beda waktu belanja dan laku.
8. ILO (1986). *Improve Your Business: Handbook*. [Teks](https://cd3wdproject.net/CD3WD/MISCELL/H2352E/). **Bagian
   yang relevan dibaca.** Uang usaha dan keluarga dipisah; bandingkan dengan bulan lalu; daftar pelanggan yang berutang.
9. McKenzie dan Woodruff (2017). Business Practices in Small Firms in Developing Countries. *Management Science*
   63(9), 2967-2981. [Abstrak](https://www.nber.org/papers/w21505). **Hanya abstrak.** 26 praktik di tujuh negara
   berkaitan dengan usaha yang bertahan dan tumbuh.
10. Cleveland dan McGill (1984). Graphical Perception. *JASA* 79(387), 531-554. **Hanya ringkasan hasil pencarian.**
