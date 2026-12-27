# Decision Log (Architecture Decision Records)

### [DEC-061] Panduan utama ada di dalam aplikasi, sebagai latihan di layar asli
- **Tanggal**: 2026-12-27; **status**: diterapkan. Arahnya dikonfirmasi pemilik ("panduan in app yang interaktif as in how to operate the app and actually understanding it"); bentuknya usulan implementasi.
- **Konteks**: Pelajaran "Pahami usahamu" sudah interaktif, tetapi cara pakainya hanya teks bernomor dan tombol yang membuka halamannya.
- **Keputusan**: "Warung latihan" menjalankan aplikasi yang sama (`PracticeActivity`) di atas database Room yang hanya ada di memori. Pemandu di atas layar meminta satu tindakan, menunggu sampai catatannya benar-benar ada, lalu menunjukkan perubahan uang dan untung beserta sebabnya. Berkas, cadangan, akun dan pengaturan tidak bisa dibuka dari sana. Pintunya di Beranda yang masih kosong dan di Bantuan. Halaman `docs/panduan/index.html` hanya salinan dari teks yang sama untuk dikirim atau dicetak; aplikasi tidak bergantung padanya.
- **Alasan dan alternatif**: Tur sorotan sudah ditolak di DEC-027 dan tidak membuat orang mencoba sendiri. Usaha contoh di database asli bisa ikut tersinkron, tercadangkan dan tertukar dengan catatan sungguhan. Video di dalam aplikasi menambah ukuran dan tidak interaktif.
- **Komponen**: PracticeActivity, guide/Practice, MankeuApp, HomeScreen, HelpUi, AndroidManifest, `docs/guide/help_strings.py`, PracticeTest, GuidesTest.

### [DEC-060] Setiap layar menjawab satu pertanyaan pemilik
- **Tanggal**: 2026-12-27; **status**: diterapkan di kode, belum diuji menyeluruh di perangkat. Arah (desain by intent, grafik ramping, literatur UMKM) dikonfirmasi pemilik; rinciannya usulan implementasi.
- **Konteks**: Laporan memakai istilah akuntansi, bulan lalu tidak bisa dibuka, dan grafik kas satu batang memenuhi layar.
- **Keputusan**: Laporan menjadi satu halaman untuk satu bulan dengan lima pertanyaan. Batang tipis enam bulan (`MonthBars`) menggantikan Vico (mengganti D-066); batang mendatar menggantikan donat; bulan berjalan tanpa panah naik/turun; rugi ditulis "Rugi". Ditambah "Cocokkan uang", pelajaran "Pahami usahamu", dan halaman pertama PDF dengan susunan sumber dan penggunaan dana. Teks bantuan, panduan web dan panduan Markdown dibuat dari satu sumber (`docs/guide`).
- **Alasan dan alternatif**: `docs/design/DASAR_DESAIN.md` memuat pertanyaan tiap layar, sumber dan batas buktinya.
- **Komponen**: ReportsScreen, HomeScreen, MonthBars, Lessons, FinancePdfExporter, strings, docs/guide, docs/panduan.

### [DEC-059] Satu cara menghitung untung untuk semua usaha
- **Tanggal**: 2026-12-27; **status**: diterapkan; lulus test unit dan sebagian test perangkat.
- **Konteks**: Dua metode untung memberi angka berbeda di nota, Beranda dan Laporan, dan untung disembunyikan bila data kurang.
- **Keputusan**: Untung = penjualan - modal barang yang laku + pemasukan lain - biaya lain. Penjualan tanpa modal memakai belanja bahan bulan itu sebagai pengganti, dibatasi nilai penjualannya. Untung selalu tampil dan ditandai "perkiraan" beserta sebabnya. Penjualan minimal dihitung dari angka bulan yang sama. Mengganti K-1/DEC-032, DEC-041 dan DEC-043. Kolom `businesses.profitBasis` tetap ada tetapi tidak dipakai; skema tetap 15. Cabang yang punya catatan disembunyikan dan bisa ditampilkan lagi; produknya tidak dihapus. Excel membawa belanja barang dagangan.
- **Alasan dan alternatif**: Pilihan metode menuntut pemilik memahami akuntansi. Ekspor Excel tetap menolak utang pemasok dan titip jual, yang tidak punya layar.
- **Komponen**: ProfitCalculator, MonthlySummary, TradeCosts, FinanceRepository/Dao, importer, exporter, sync, backup.

### [DEC-058] Semua catatan bisa dikoreksi; modal dagangan dihitung ulang dari riwayat
- **Tanggal**: 2026-12-27; **status**: diterapkan. Arah (semua catatan bisa diubah dan dihapus) dikonfirmasi pemilik; rincian aturan di bawah adalah usulan implementasi.
- **Konteks**: DEC-056/057 menyisakan tanggal mundur, edit dan hapus. Untuk melindungi modal yang sudah tersimpan di nota, aplikasi menolak koreksi di sembilan tempat, sehingga salah ketik kemarin tidak bisa diperbaiki setelah ada penjualan hari ini (audit 2026-12-24, L1-L4 dan L8).
- **Keputusan**: Modal baris nota barang dagangan adalah hasil hitung dari riwayat belanja, penjualan dan hitung stok, bukan angka beku. Setiap perubahan riwayat menghitung ulang nota produk itu sejak tanggal yang berubah, lalu semua penolakan dicabut. Urutan dalam satu hari: belanja, lalu penjualan; hitung stok berlaku sejak saat dicatat. Penjualan melebihi stok tercatat memakai rata-rata terakhir yang diketahui, dan stok boleh minus sampai belanjanya dicatat. Belanja dagangan diubah di lembarnya sendiri. Nota lunas tanpa pelanggan membawa satu pembayarannya mengikuti total dan tanggal baru; pembayaran nota yang punya pelanggan tetap pada jumlah dan tanggalnya. Menghapus pembayaran memerlukan pelanggan pada nota (F2-3).
- **Tetap berlaku**: Modal produk buatan sendiri tetap snapshot saat nota disimpan. Nota impor mempertahankan modal dari berkas selama belum ada belanja untuk menghitungnya. Saat sinkron aktif atau produk pernah dititipkan, modal dagangan tetap tidak diketahui (kebijakan lama, belum diubah).
- **Alasan dan alternatif**: Memperluas pengecualian pada penolakan menambah aturan tanpa menghilangkan jalan buntu. Akibatnya untung bulan lalu dapat berubah bila catatan bulan itu dikoreksi; ini disengaja karena laporan adalah turunan catatan. Mengganti bagian DEC-056 yang menolak penjualan melebihi stok dan bagian DEC-057 yang menolak edit.
- **Komponen**: TradeInventoryCost, SalesMath, FinanceDao/Repository, form uang, lembar belanja dagangan, detail nota, bantuan dan tes. Skema tidak berubah.

### [DEC-057] Catatan pembelian dagangan dalam skema 15
- **Tanggal**: 2026-11-15; **status**: implementasi awal, penilaian rata-rata nota belum terintegrasi.
- **Konteks**: Pembelian barang dagangan harus menambah stok dan mencatat uang tanpa mengira transaksi belanja lama sebagai pembelian produk. DEC-034 mempertahankan skema 14 selama perubahan awal; data baru membutuhkan migrasi yang dapat membedakan relasi secara eksplisit.
- **Keputusan**: Skema 15 menambah trade_purchases yang menautkan transaksi kas dan produk dengan jumlah satuan dasar; jurnal uang tetap dibuat melalui jalur seimbang. Pengeluaran tersebut diklasifikasikan sebagai modal barang untuk ITEM_COST meskipun pengaturan kategori berubah. Cadangan lama dinaikkan dengan tabel kosong dan sinkron menangkap tabel baru. Ekspor Excel ditolak untuk data ini sampai dapat membawa relasinya; PDF tidak diblokir. Editor transaksi lama menolak perubahan catatan khusus.
- **Alasan dan alternatif**: Menebak pembelian dari transaksi produk lama berisiko mengubah stok dan laba. Tabel relasi menjaga makna tanpa mengandalkan teks atau nama kategori.
- **Komponen**: Room/migrasi 14→15, backup, sync, pencatatan belanja, stok, laba, workbook dan layar Produk. Perhitungan rata-rata pada nota, edit khusus, impor/ekspor dan riwayat backdate masih perlu diselesaikan.

### [DEC-056] Dasar perhitungan rata-rata persediaan dagangan
- **Tanggal**: 2026-11-15; **status**: fondasi domain, belum terintegrasi.
- **Konteks**: Pemilik memilih rata-rata harga beli (DEC-053); stok dan harga dapat berubah setelah setiap pembelian.
- **Keputusan**: Gunakan rata-rata tertimbang berjalan berdasarkan jumlah satuan dasar dan total pembelian. Penjualan memakai rata-rata saat itu, pembulatan HALF_UP satu kali per baris; hitung ulang stok mempertahankan rata-rata yang diketahui dan stok tanpa modal tetap unknown. Stok nol mengosongkan basis; penjualan melebihi stok ditolak oleh fungsi domain.
- **Alasan dan alternatif**: Harga beli terakhir dan rata-rata sederhana tidak memperhitungkan kuantitas yang berbeda. Aturan belum dinyatakan lengkap sampai ada alur pembelian, urutan waktu, edit/hapus, nota, migrasi, backup dan sinkron.
- **Komponen**: TradeInventoryCost, PK-1.4 dan tes domain; belum terhubung ke tampilan atau laporan.

### [DEC-055] Lembar nota pada format Excel versi 6
- **Tanggal**: 2026-11-15; **status**: diterapkan sebagian.
- **Konteks**: Nota bebas, pembayaran dan saldo piutang tidak dapat direkonstruksi dari lembar transaksi lama.
- **Keputusan**: Tambahkan lembar Nota Penjualan, Baris Nota dan Pembayaran Nota dengan kode eksplisit, snapshot modal dan rincian kontak; validasi relasi serta total sebelum impor. Kontak baru ditampilkan pada pratinjau. Ekspor titip jual serta utang dan pelunasannya ditolak sampai format mendukungnya; arahkan ke Cadangan. Format lama ditolak sesuai kontrak header ketat DEC-012.
- **Alasan dan alternatif**: Menebak nota dari transaksi atau memasukkan pembayaran dua kali akan menghasilkan angka salah.
- **Komponen**: workbook, importasi, repository, pratinjau dan tes. Jenis, pencatatan stok, modal manual dan susut produk ditambahkan pada checkpoint berikutnya; dasar laba usaha dibandingkan dengan tujuan tanpa mengubah pengaturannya; pembayaran lama, titip jual dan seluruh konflik produk sama nama belum terjamin round-trip; format belum dinyatakan lossless.

### [DEC-054] Nota barang atau jasa tanpa produk terdaftar
- **Tanggal**: 2026-11-15; **status**: diterapkan sebagian, ekspor lossless belum selesai.
- **Konteks**: API telah menerima baris bebas tetapi layar mewajibkan produk dan menolak edit nota yang memuatnya. Biaya bebas belum dapat diisi.
- **Keputusan**: Izinkan menambah dan mengubah nama, jumlah dan harga barang/jasa langsung pada nota, tanpa membuat produk atau mengubah stok. Tanpa modal yang dinyatakan, baris baru berstatus modal tidak diketahui; baris bebas lama juga diperlakukan tidak diketahui pada ringkasan dan detail walau flag lamanya menyatakan diketahui. Pembayaran dan snapshot baris yang tidak berubah dipertahankan saat edit.
- **Alasan dan alternatif**: Harga jual tidak membuktikan modal nol. Perlakuan konservatif mencegah laba ITEM_COST semu; basis SIMPLE tetap mengikuti aturan kas yang berlaku. Kontrak workbook saat ini belum membawa baris bebas dan aplikasi masih memberi pemberitahuan kehilangan detail; PK-4.1 perlu diselesaikan sebelum mengklaim ekspor lossless.
- **Komponen**: editor nota, repository/DAO, ringkasan laba, bantuan, ekspor dan pengujian.


### [DEC-053] Dasar modal barang dagangan
- **Tanggal**: 2026-11-15; **status**: keputusan pemilik, implementasi belum selesai.
- **Konteks**: K-8 menawarkan harga beli terakhir atau rata-rata.
- **Keputusan**: Pemilik memilih rata-rata harga beli untuk modal barang dagangan.
- **Alasan dan alternatif**: Pemilik memilih rata-rata yang lebih stabil dibanding harga terakhir. Perhitungan rinci, perubahan persediaan dan pembulatan belum ditetapkan atau diverifikasi.
- **Komponen**: PK-1.4, biaya produk dagangan, persediaan, laporan, impor/ekspor dan tes.


### [DEC-052] Urutan prioritas menuju MVP
- **Tanggal**: 2026-11-15; **status**: dikonfirmasi pemilik.
- **Konteks**: Pemilik meminta agar pengembangan tidak didominasi pengujian visual dan skala saat fitur inti masih belum lengkap.
- **Keputusan**: Dahulukan fitur MVP dan alur fungsional; setelah itu poles UI/UX, lalu sempurnakan multi-skala. Verifikasi yang diperlukan untuk kebenaran fitur tetap dilakukan.
- **Alasan dan alternatif**: Menyelesaikan perjalanan pengguna lebih dulu membuat pekerjaan visual berikutnya berpijak pada fitur yang benar-benar ada. Tidak menghapus gerbang kualitas atau klaim bukti.
- **Komponen**: Rencana MVP, rencana konsistensi dan WIP.


### [DEC-051] Perpindahan fokus saat memilih tanggal
- **Tanggal**: 2026-11-14; **status**: diterapkan.
- **Konteks**: Membuka DateField dari field yang sedang disunting tidak melepas fokus, sehingga validasi blur tidak berjalan.
- **Keputusan**: Lepaskan fokus input sebelum membuka pemilih tanggal; pemilihan tanggal dan penyimpanan nilai tetap sama.
- **Alasan dan alternatif**: Komponen bersama menangani perpindahan fokus di seluruh pemanggil, sesuai waktu validasi DEC-042.
- **Komponen**: DateField dan form yang memakainya.


### [DEC-050] Validasi kolom pada pengatur jumlah
- **Tanggal**: 2026-11-14; **status**: diterapkan bertahap.
- **Konteks**: QuantityStepper membungkus kolom jumlah dan tombol tambah/kurang; pemilik form memerlukan fokus dan status error pada kolom.
- **Keputusan**: Tambahkan modifier dan status error opsional untuk kolom tanpa mengubah perilaku pemanggil lain; pemilik form menyediakan pesan dan fokus.
- **Alasan dan alternatif**: Fokus pada wadah tidak selalu mencapai field. Pengaturan jumlah dan validasi transaksi tetap terpisah.
- **Komponen**: QuantityStepper dan editor baris nota.


### [DEC-049] Modal manual pada perakitan rencana
- **Tanggal**: 2026-11-14; **status**: diterapkan terbatas.
- **Konteks**: DEC-048 menahan semua produk tanpa resep, termasuk modal manual yang sudah diketahui.
- **Keputusan**: Untuk produk non-dagang tanpa resep, modal manual termasuk nol dipakai per satuan dasar dan dikalikan isi satuan jual. Barang dagangan tetap tidak lengkap sampai harga beli terakhir dapat diakses dalam perakitan. Resep tetap diutamakan.
- **Alasan dan alternatif**: Nol eksplisit berbeda dari nilai tidak diketahui; modal dagangan tidak boleh dipilih sebelum prioritas harga beli terakhir dipastikan.
- **Komponen**: PlanAssembly dan daftar produk Rencana.


### [DEC-048] Menahan hasil rencana ketika modal belum lengkap
- **Tanggal**: 2026-11-14; **status**: diterapkan bertahap.
- **Konteks**: Resep kosong atau sebagian tanpa harga menghasilkan biaya nol/parsial, tetapi kelayakan, perbandingan dan ekspor menampilkannya sebagai angka final. Titik impas aktual juga memakai biaya standar produk terjual.
- **Keputusan**: Bawa status kelengkapan dari perakitan produk ke hasil rencana; tahan hasil turunan dan perbandingan pada layar serta laporan Excel/PDF, dan tahan titik impas aktual bila produk terjual memiliki biaya standar tidak lengkap. Laba aktual yang berdasar transaksi tetap dapat ditampilkan jika lengkap.
- **Alasan dan alternatif**: Peringatan di samping angka parsial masih dapat terbaca sebagai hasil pasti. Angka internal parsial bukan hasil yang boleh ditampilkan; penanganan modal manual dan harga beli barang dagangan perlu integrasi berikutnya, sehingga penilaian saat ini konservatif.
- **Komponen**: PlanAssembly, PlanProduct/PlanAnalysis, ActualBepCalculator, UI Rencana/Laporan dan eksportir.


### [DEC-047] Dropdown satuan pada baris nota
- **Tanggal**: 2026-11-14; **status**: diterapkan.
- **Konteks**: Jumlah satuan jual bisa bertambah dan chip dalam baris nota membentuk deretan yang tidak konsisten.
- **Keputusan**: Gunakan UnitPicker untuk daftar satuan produk dalam nota tanpa aksi satuan kustom; aksi tambah tetap tersedia pada form barang/produk yang mendukungnya.
- **Alasan dan alternatif**: Dropdown menjaga ruang dan menunjukkan pilihan yang sudah tersedia; pemilihan tetap memperbarui harga bawaan seperti sebelumnya.
- **Komponen**: UnitPicker dan editor baris nota.


### [DEC-046] Fokus validasi pada sheet baris
- **Tanggal**: 2026-11-14; **status**: diterapkan bertahap.
- **Konteks**: Form satuan jual dalam LineEditSheet memerlukan fokus pada kolom invalid sesuai DEC-042.
- **Keputusan**: Teruskan callback opsional validasi ke MankeuSheet; pemanggil tanpa callback tetap memakai pesan umum.
- **Alasan dan alternatif**: Form pemilik mengetahui urutan kolom dan dapat menunjukkan pesan yang tepat tanpa mengubah perilaku sheet lain.
- **Komponen**: LineEditSheet dan editor produk.


### [DEC-045] Fokus pada kolom input uang
- **Tanggal**: 2026-11-14; **status**: diterapkan bertahap.
- **Konteks**: MoneyInput membungkus kolom dan chip; fokus harus diarahkan ke kolom aktual untuk memenuhi DEC-042.
- **Keputusan**: Tambahkan modifier opsional khusus kolom, terpisah dari modifier wadah, dan gunakan callback validasi DEC-044 untuk memfokuskan kolom invalid.
- **Alasan dan alternatif**: Modifier wadah tetap mempertahankan perilaku pemanggil lama; modifier kolom memungkinkan fokus dan pengamatan blur tanpa mengubah nilai atau chip. Alasan umum tetap menjadi fallback untuk validasi yang belum dipetakan.
- **Komponen**: MoneyInput, MoneyForms dan pengujian form.


### [DEC-044] Fokus kesalahan spesifik pada form halaman penuh
- **Tanggal**: 2026-11-14 14:58 WIB
- **Status**: Diimplementasikan untuk form produk; perlu diterapkan bertahap pada form lain.
- **Konteks**: DEC-042 meminta kesalahan pada kolom yang ditinggalkan dan fokus ke isian pertama saat Simpan, sedangkan `FullPageForm` hanya menerima satu alasan umum.
- **Keputusan**: Sediakan callback opsional yang mengungkap dan memfokuskan field invalid; callback melaporkan apakah kesalahan sudah ditangani. Jika tidak, alasan umum tetap muncul. Callback simpan hanya dipanggil ketika validasi lolos.
- **Alasan dan alternatif**: Field pemilik form memahami validasi dan fokusnya; penanganan umum tetap tersedia untuk kondisi lintas field atau yang belum dimigrasikan. Tidak mengubah aturan domain atau penyimpanan.
- **Komponen**: FullPageForm, ProductEditorScreen, tes komponen dan editor produk. Validasi field lain tetap belum selesai.


### [DEC-043] Tahan hasil yang bergantung pada kategori belanja lama yang belum jelas
- **Tanggal**: 2026-11-14 14:50 WIB
- **Status**: Diimplementasikan sebagai checkpoint; upgrade dan koreksi UI lengkap belum diverifikasi.
- **Konteks**: Belanja tanpa ID kategori tidak memiliki identitas historis yang dapat dibuktikan dari nama saat ini. Klasifikasi modal barang dan sifat biaya dapat mengubah laba ITEM_COST atau BEP.
- **Keputusan**: Tandai belanja tanpa ID kategori yang bukan pelunasan sebagai tidak pasti. Tahan laba ITEM_COST dan BEP yang bergantung padanya serta jelaskan penyebab; laba SIMPLE tetap memakai semua belanja. Saat mengedit belanja lama, minta pengguna memilih kategori secara eksplisit, termasuk bila transaksi menaut bahan.
- **Alasan dan alternatif**: Menebak dari nama atau memilih kategori otomatis dapat menghasilkan angka yang tampak lengkap tetapi salah. Data asal tetap disimpan; perhitungan dapat dilanjutkan setelah kategori ditetapkan.
- **Komponen**: FinanceDao, FinanceRepository, ProfitCalculator, Beranda, laporan, BEP, ekspor, form uang dan tes. Tidak menambah migrasi atau menghapus data.


### [DEC-042] Konsistensi antarmuka dan validasi saat meninggalkan kolom
- **Tanggal**: 2026-11-13 12:22 WIB
- **Status**: Disetujui pemilik; implementasi dan audit menyeluruh belum selesai.
- **Konteks**: Pemilik menemukan perbedaan jarak, kartu, kontrol pilihan, keterlihatan tombol dan waktu pesan kesalahan; layar Produk, Pengaturan dan Pusat Bantuan dijadikan rujukan awal.
- **Keputusan**: Pertahankan karakter visual dan pilih pola yang paling jelas menurut fungsi. Audit seluruh aplikasi, mulai dari contoh di emulator, lalu lanjutkan tanpa persetujuan tambahan jika sesuai acuan dan tes lulus. Dropdown satuan memiliki tombol tambah terpisah di sebelahnya; gerakan stok memakai kontrol tersambung; kategori memakai Tetap dan Variabel dengan penjelasan modal barang.
- **Validasi**: Tampilkan kesalahan merah setelah kolom invalid ditinggalkan; percobaan Simpan mengungkap dan mengarahkan ke kolom wajib invalid yang belum disentuh. Hilangkan pesan segera saat isian valid. Petunjuk netral boleh tampil sejak awal. Ini menggantikan waktu validasi DEC-034/040; simpan invalid tetap dicegah.
- **Alasan dan alternatif**: Konsistensi dipilih berdasarkan fungsi, bukan penggunaan kartu atau satu kontrol secara seragam. Validasi sejak awal dianggap menekan pengguna; menunggu Simpan untuk kolom yang telah dikunjungi memberi umpan balik terlambat.
- **Komponen**: Tema, komponen form dan pilihan, seluruh layar, tes, panduan dan rencana `docs/superpowers/plans/2026-11-13-konsistensi-antarmuka.md`; satu AVD dipakai untuk variasi ukuran/dpi/font/tema, dan HP fisik diuji bila tersedia.


### [DEC-041] Tahan laba dan BEP ketika modal penjualan belum diketahui
- **Tanggal**: 2026-11-13 11:51 WIB
- **Status**: Diimplementasikan untuk modal baris penjualan yang belum diketahui; kategori historis ambigu masih terbuka.
- **Konteks**: MonthlySummary membawa jumlah modal yang belum diketahui tetapi beberapa layar dan ekspor tetap menyajikan laba parsial sebagai lengkap.
- **Keputusan**: Untuk basis ITEM_COST, jangan tampilkan laba atau hasil BEP yang memerlukan modal yang hilang; tampilkan alasan pada layar dan laporan. Basis SIMPLE tetap mengikuti perhitungan kas usahanya.
- **Alasan dan alternatif**: Angka parsial tanpa penanda melanggar gerbang tanpa selisih yang tidak dijelaskan. Menganggap modal kosong sebagai nol akan menyesatkan; tidak mengubah transaksi atau snapshot historis.
- **Komponen**: ProfitCalculator, Beranda, laporan, kartu BEP, laporan xlsx/PDF, resource dan tes; koreksi modal historis dan kategori-null masih perlu dikerjakan.


### [DEC-040] Validasi setelah percobaan menyimpan dan pilihan yang jelas
- **Tanggal**: 2026-11-13 11:44 WIB
- **Status**: Diterima atas arahan pemilik; menggantikan perilaku tombol nonaktif DEC-034 pada `MankeuSheet` dan `FullPageForm`.
- **Konteks**: Pesan kekurangan langsung muncul pada formulir kosong dan tindakan berbentuk teks/chip kurang jelas.
- **Keputusan**: Izinkan percobaan Simpan; bila belum valid tampilkan alasan berwarna error dan jangan panggil callback. Gunakan dropdown satuan dengan tombol terpisah untuk satuan kustom, tombol terbingkai untuk aksi tambah, serta tiga pilihan stok sama lebar.
- **Alasan dan alternatif**: Pesan muncul pada saat relevan, penyimpanan tidak valid tetap dicegah, dan tindakan terlihat dapat ditekan. Filter dan pilihan lain ditinjau menurut fungsi, tidak diganti secara massal.
- **Komponen**: Komponen form bersama, stok, produk, nota, transaksi, tes dan panduan; aksesibilitas perangkat nyata masih perlu diuji.


### [DEC-039] Bahasa Indonesia sementara pada MVP
- **Tanggal**: 2026-11-13 11:21 WIB
- **Status**: Diterima sementara, sesuai arahan pemilik.
- **Konteks**: Pilihan English yang tersimpan membuat aplikasi terbuka dalam bahasa Inggris; V-4 mempertahankan kapabilitas yang ada.
- **Keputusan**: Terapkan locale Indonesia dan sembunyikan pemilih untuk sementara, tanpa menghapus preferensi tersimpan, terjemahan, atau kode pemilih.
- **Alasan dan alternatif**: Mengganti default saja tidak memengaruhi preferensi lama; menghapus English akan membuang kapabilitas. Perilaku saat pengaktifan ulang belum diputuskan.
- **Komponen**: AppPreferences, pengaturan, resources dan tes bahasa.

### [DEC-038] Presisi resep dipertahankan sampai hasil akhir
- **Date**: 2026-11-13
- **Status**: Implemented untuk PK-3.1; schema dan integrasi MVP lain masih dalam pengerjaan.
- **Context**: Pembulatan per bahan sebelum penjumlahan atau simulasi menghasilkan selisih; dua biaya Rp1,5 menjadi Rp4 alih-alih Rp3.
- **Decision**: Jumlahkan biaya desimal tepat dan hitung HPP/simulasi dari nilai tersebut, lalu bulatkan HALF_UP pada hasil rupiah akhir. Biaya per baris tetap boleh ditampilkan bulat; editor menjelaskan ketika jumlah tampilan berbeda dari total. Dampak harga mencakup perubahan kelengkapan dan tidak menyajikan biaya belum diketahui sebagai pasti.
- **Rationale**: Memenuhi aturan satu pembulatan dan menjelaskan selisih yang terlihat. Konversi satuan identik mempertahankan jumlah, termasuk satuan kustom.
- **Affected components**: ProductCosting, RecipeCalculator, UnitConversion, snapshot nota, migrasi lama, preview dan notifikasi dampak harga; tes domain, Room dan Compose.

### [DEC-037] Checkpoint schema 14 untuk model MVP
- **Date**: 2026-11-12
- **Status**: In progress; PK-1.2 belum selesai atau siap dirilis.
- **Context**: Schema 14 belum dirilis dan perlu kolom jenis, biaya, susut, pembayaran, serta baris nota bebas. Backup lama schema 14 harus tetap dapat dipulihkan.
- **Decision**: Tambahkan kolom pada entity dan migrasi 13→14 tanpa schema 15; normalisasi backup schema 14 lama tanpa menimpa nilai eksplisit. Pertahankan snapshot dan metadata saat edit; repository mendukung nota baris bebas mulai PK-1.3. Editor yang belum memahami baris itu tetap menolak simpan dengan alasan, agar tidak menghapus data.
- **Rationale**: Mencegah kehilangan data dan menjaga migrasi dalam versi yang belum dirilis. Semantik modal unknown, rencana, stok SERVICE/TRADED dan K-8 masih memerlukan integrasi; angka belum boleh dianggap lengkap.
- **Affected components**: entity, migrasi, backup, sync, repository, editor, schema Room dan tes. Bukti 13→14 `install -r` pada AVD sintetis tercatat di laporan PK-1.2: golden kategori baku Rp30.000 tetap; seed kontrol tanpa categoryId berubah dan masih perlu penjelasan. Sinkron dengan APK lama belum diuji.

### [DEC-036] Biaya satuan mengenali susut dan sumber modal
- **Date**: 2026-11-12
- **Status**: Implemented untuk domain PK-1.1; persistensi dan UI mengikuti paket berikutnya.
- **Context**: Barang buatan, dagangan, dan jasa memerlukan aturan modal yang sama dan dapat menandai biaya yang belum diketahui.
- **Decision**: ProductSpec menyimpan jenis, susut, dan modal manual opsional. UnitCost memilih resep, harga beli yang diberikan untuk TRADED, modal manual, lalu unknown. Resep tidak lengkap tetap unknown; nol eksplisit diketahui. Hasil bersih adalah hasil batch dikurangi susut; pembagian per satuan jual dibulatkan HALF_UP sekali di akhir.
- **Rationale**: Urutan mengikuti rencana induk §3.1; menandai biaya tidak lengkap mencegah biaya parsial dianggap lengkap. Resolusi harga beli aktual menunggu K-8 dan paket stok.
- **Affected components**: ProductCosting dan tes domain; tanpa perubahan penyimpanan atau UI.

### [DEC-035] Catatan membaca jendela hari lengkap dalam satu transaksi
- **Date**: 2026-11-12
- **Status**: Implemented; unit, Room, ViewModel, dan Compose terverifikasi pada PK-0.5.
- **Context**: Batas 200 baris memotong hari, pembayaran nota dan event dapat berasal dari emisi Flow berbeda, dan kunci berdasarkan nama bertabrakan untuk entitas berbeda.
- **Decision**: Gunakan LedgerWindow per unit dengan pembacaan transaksi: cutoff berasal dari anggaran sekitar 200 baris gabungan nota/event, lalu muat seluruh tanggal batas. Tambah riwayat secara eksplisit, termasuk saat filter tidak menemukan baris. Nota lengkap tetap tersedia untuk menautkan pembayaran baru ke nota lama; baris yang ditampilkan dibatasi tanggal jendela. Jendela dan permintaan riwayat terkait unit, diperbarui saat data/kontak berubah, serta tidak mematikan Flow bila unit/buku menghilang.
- **Decision**: Jumlah kas memakai CashTotals dari posting akun CASH yang sama dengan MonthlySummary (DEC-033); pembayaran digabung berdasarkan ID event, bukan kemiripan tanggal/nama. Penyerapan hanya mengubah representasi baris. Pencarian mencakup metadata pembayaran yang diwakili. Filter lewat tempo dipertahankan. Belanja tempo yang telah dibayar penuh keluar dari filter belum lunas. Status itu memakai total seluruh pembayaran terkait dalam snapshot transaksi yang sama, terpisah dari batas tanggal kas; tanggal belanja lama yang pernah diubah tidak boleh membuat status bergantung pada halaman.
- **Decision**: PickerPage mewajibkan kunci identitas String; empat pemanggil memakai ID produk, kontak, atau bahan, dengan namespace terpisah dari aksi tambah.
- **Rationale / alternatives**: Batas baris murni merusak total hari; seluruh riwayat sekaligus menambah beban yang tidak diperlukan. Snapshot transaksi mencegah gabungan pembayaran dan event yang berbeda saat ubah/hapus. Identitas domain tetap stabil saat nama berubah atau sama.
- **Affected components**: FinanceDao, FinanceRepository, LedgerWindow, AppViewModel, UnifiedLedger, CashTotals, MonthlySummary, EntryScreen, PickerPage dan pemanggilnya, tes unit/Room/Compose. Tanpa perubahan schema/dependensi; angka operasional dan laba tetap.

### [DEC-034] Tombol utama form memakai alasan penghalang yang eksplisit
- **Date**: 2026-11-12
- **Status**: Implemented, sesuai PK-0.7 dan Lampiran A aturan S3.
- **Context**: Boolean enabled pada form dan sheet dapat menonaktifkan Simpan tanpa menjelaskan cara melengkapinya.
- **Decision**: FullPageForm.saveBlockedReason dan MankeuSheet.confirmBlockedReason menggantikan Boolean lama; null berarti dapat ditekan, teks nonkosong menjelaskan penghalang tepat di atas tombol utama. LineEditSheet meneruskan kontrak yang sama. Alasan kosong ditolak. Sheet informasional tanpa aksi konfirmasi tidak menampilkan alasan konfirmasi.
- **Rationale / alternatives**: Kontrak tunggal mengikat keadaan tombol dengan penjelasannya dan memaksa seluruh pemanggil menyebut isian pertama yang kurang. Parameter Boolean tambahan tidak dipertahankan karena bisa kembali berbeda dengan alasan yang terlihat.
- **Affected components**: FullPageForm, MankeuSheet, LineEditSheet, seluruh pemanggil form/sheet, resource Indonesia/Inggris, dan FormComponentsTest/MankeuSheetTest. Tidak mengubah dialog keluar yang menunggu PK-2.2.

### [DEC-033] Total harian Catatan mencakup seluruh kas; ringkasan operasional tetap terpisah
- **Date**: 2026-11-12
- **Status**: Accepted untuk implementasi PK-0.5; pilihan didelegasikan pemilik kepada agen dengan prinsip kebutuhan pengguna UMKM nyata.
- **Context**: PK-0.3 F2 membuktikan total harian Catatan mencakup modal, ambil pribadi, dan pembelian alat, sedangkan MonthlySummary.moneyInRupiah/moneyOutRupiah hanya operasional. Kedua total tidak dapat diwajibkan sama dengan arti yang sekarang.
- **Decision**: Pertahankan seluruh kas nyata pada judul harian. Tambahkan MonthlySummary.totalCashInRupiah dan totalCashOutRupiah dari posting akun CASH seluruh peran arus kas. Rekonsiliasi seluruh hari dalam bulan memakai dua angka baru ini. moneyInRupiah/moneyOutRupiah, laba, dan klasifikasi modal/prive/aset tidak berubah. Hari yang ditampilkan harus lengkap; subset baris tidak boleh disebut total harian.
- **Rationale / alternatives**: Pemilik usaha dapat mencocokkan Catatan dengan uang yang berpindah, termasuk modal dari kantong sendiri dan pembelian alat. Alternatif total hanya operasional membuat gerakan nyata itu tidak masuk angka harian. Pemisahan label dan sumber mencegah modal tampak sebagai pendapatan atau laba.
- **Affected components**: domain/MonthlySummary.kt, agregasi kas, UnifiedLedger.kt, pemuatan Catatan dan tes rekonsiliasi; kriteria PK-0.3 butir 3 diamandemen. Tidak mengubah keputusan K lain yang masih kosong.

### [DEC-032] MVP Master Plan Replaces Package Order A-O; Model Before Screens; Two Profit Bases Proposed
- **Date**: 2026-11-12
- **Status**: Proposed (plan written by the planner; owner answers pending in table 4.16 of `docs/superpowers/plans/2026-11-12-rencana-induk-mvp.md`)
- **Context**:
  - The 2026-11-12 audits found the app fails novice users because it asks for structure (product, recipe, batch) before a single record, and 4 of 10 personas have no reasonable path. The owner set the direction in spec V-1..V-6 (UMKM focus, novice-measured, record first, two-door MVP, strict Excel).
  - Schema 14 and template v5 are unreleased, so model changes are cheapest now.
  - While planning, one logic gap surfaced: under F2-8 purchases in HPP-flagged categories do not reduce profit (HPP of what was sold stands for them). A "record first" user with no item cost would see profit equal to all sales.
- **Decision**:
  1. Work order is now six stages (0 safeguards, 1 model, 2 door A daily records, 3 door B calculators, 4 Excel and data safety, 5 test and release), in about 45 small packages `PK-x.y`. The A-O order of the 2026-11-09 plan is superseded; its environment section, register R1-R22 and the detail of packages F, J, K, L, M remain references.
  2. Model changes land in schema 14 in place (no schema 15): item kind and stock tracking on products, a one-number manual cost, free sale lines (nullable product), a business kind used for vocabulary only.
  3. Proposed, pending owner decision K-1: a per-business profit basis, `SIMPLE` (sales minus all spend, default for new businesses) or `ITEM_COST` (F2-8 as today, kept for existing businesses), read in one place so `MonthlySummary` stays the single source.
  4. No architectural or product decision in the plan is final until the owner fills table 4.16; packages marked "Butuh K-n" must not start before that.
- **Rationale / alternatives**: Keeping the A-O order would have shipped template v5 and schema 14 before the model the novice flow needs, forcing schema 15 later. Building screens before the model would have built them twice. A single always-`ITEM_COST` basis with a warning was considered and is offered to the owner as option B of K-1.
- **Affected components**: none yet (documents only). Planned: `data/Entities.kt`, `data/Migration13To14.kt`, `backup/BackupUpgrade.kt`, `domain/ProductCosting.kt`, `domain/ProfitCalculator.kt`, `domain/MonthlySummary.kt`, `data/FinanceRepository.kt`, `importer/ImportModels.kt`, new screens under `presentation/screens/`.

### [DEC-031] Unified Catatan Timeline Ledger, Filter Chips, Single FAB Action Sheet, and Non-Cash Production Isolation (U6)
- **Date**: 2026-11-09
- **Status**: Accepted (Paket B in `docs/superpowers/plans/2026-11-09-rencana-lanjutan-lengkap.md`, decision U-4)
- **Context**:
  - The Catatan tab previously had two competing sections: `saleNoteItems` displayed above `visibleEvents`, each with its own filters and empty state logic.
  - Same-day note payments risked double counting daily cash if both the sales note and its cash-in event were summed naively.
  - Having only sales notes displayed the "Belum ada catatan" empty state (audit L14).
  - The 5-item expanding speed dial FAB caused layout jumping and touch target crowding.
  - Evaluated whether non-cash production batches should appear in Catatan.
- **Decision**:
  1. **Unified Ledger (`UnifiedLedger.kt`)**: Combines `sales` and `financial_events` into a single date-descending timeline with daily headers (`dateWords`) and clean daily net cash totals (`+Rp...`, `−Rp...`).
  2. **Zero Double Counting via Same-Day Payment Absorption**: Note payments on the same date as note issuance are absorbed into `UnifiedLedgerItem.Sale` (`paidOnDateRupiah`), suppressing duplicate payment rows. Installments and subsequent payments appear as distinct `UnifiedLedgerItem.SalePayment` rows on their payment dates.
  3. **Integrated Filter Chips**: `Semua` (`ALL`, default), `Belum lunas` (`UNPAID`), `Uang masuk` (`INCOME`), `Uang keluar` (`EXPENSE`).
  4. **Single FAB `+` with Bottom Sheet**: Replaces the 5-item speed dial with a single FAB that opens `RecordChoiceSheet` (Jual/Nota penjualan, Belanja, Uang masuk lain, Uang keluar lain, Modal & ambil pribadi).
  5. **Audit L14 Resolution**: `UnifiedLedger.hasAnyEntries` prevents false empty states when notes exist.
  6. **Production Isolation**: Physical inventory batch creation and material consumption involve 0 cash flow and remain strictly in Products & Stock modules, keeping Catatan as a pure financial ledger.
- **Affected components**:
  `presentation/UnifiedLedger.kt` (new), `presentation/screens/EntryScreen.kt`, `presentation/components/RecordFab.kt`, `presentation/MankeuApp.kt`, `res/values/strings.xml`, `res/values-en/strings.xml`, `UnifiedLedgerTest.kt`, `CatatanUnifiedLedgerTest.kt`.

### [DEC-030] Fase UX: Shared Form Components, One Monthly Summary, Material Stock, New Beranda and Navigation
- **Date**: 2026-10-30
- **Status**: Accepted (plan `docs/superpowers/plans/2026-10-30-fase-ux.md`, "Keputusan rencana"). Ruling 1 implemented in Task U1; rulings 2 to 9 follow in U2 to U8.
- **Context**: The UI/UX audit (`docs/audit/2026-10-30_AUDIT_UI_UX.md`) found the app ugly and slow mainly because every form is a column of identical outlined text fields (P1), five different "profit" figures (P7), material stock that never moves, and a Rencana/Realisasi switch nobody understands. Owner decisions U-1..U-4 (redesign spec): redesign first, real material stock, sharing notes and reminders, one Catatan list.
- **Decision** (planner rulings; each: decision, cost if wrong):
  1. **Shared form components in `presentation/components/form/`**, used by every form instead of per-screen fields: `ListRowField`, `PickerPage` (search + "Tambah '…'"), `Stepper`, `MoneyInput` (thousand dots, context chips), `LineRow` + `LineEditSheet`, `ResultBar`, `FullPageForm` (top bar, Simpan, Back with discard confirmation). Tokens: `Space`, `MankeuType` (4 sizes), `MankeuCard` (one tonal card), colour role `warning` beside `success`/`danger`. Audit P2 form rules and P3 spacing/type/colour bind every form touched. Cost if wrong: one component folder to tidy.
  2. **One monthly summary, `MonthlySummary`** (pure domain): sales, HPP, other costs, profit, money in, money out, cash on hand, customer bills and supplier debt for one month, built from `ProfitCalculator`. Beranda, Laporan, Komparasi (real columns) and PDF/xlsx read it. "Untung semua bulan" leaves the screens; Komparasi stays cash-based, titled "Uang masuk/keluar vs rencana". Cost if wrong: Komparasi replaced again in F4.
  3. **Material stock (U-2)** is derived from movements: opening + in (manual + linked purchases) − out (manual + production use), a count as a set point, like product stock. The `currentStockText` cache column stays but is not read (schema 14 is unreleased). Production writes use per recipe line with a material (`quantity × batch`), deleted with the production; a linked purchase adds its quantity; a manual stock-in offers "Catat juga uangnya?". Supersedes the material part of spec #9 / DEC-028 §3. Cost if wrong: old material stock figures change after the update (release note).
  4. **New Beranda:** main card "Untung bulan ini" (one figure, arrow against last month, tap → 4-line breakdown), "Uang di tangan" row, named Tagihan card (top 3 with name, rest, age, "Terima bayar"), Utang card when any, quick Jual / Belanja / Produksi, real low-stock warnings, three first steps on empty data. Gradient, coloured icon cards, donut and "Rincian untung" move to Laporan. Cost if wrong: Beranda laid out again in F4.
  5. **Navigation:** the Rencana/Realisasi switch goes. Tabs Beranda · Catatan · Produk · Laporan; Rencana usaha is its own page (from Beranda and Lainnya); header = business name + one labelled "Lainnya" (Kontak, Kategori, Bantuan, Cadangan, Excel, Pengaturan); branch/unit hidden until there are two. Cost if wrong: menu places move again.
  6. **Rencana usaha without periods (#14):** "Sebulan normal" (sales per product, fixed costs) and "Modal awal" (tools, set-up costs); results: profit per month, break-even sales per month, capital needed, payback months. "Layak" only when fixed costs are filled; R/C and B/C under "Rincian analisis". Period columns stay unused, no migration. Cost if wrong: monthly plan formula retuned.
  7. **One Catatan list (U-4):** notes (with status), note payments (naming the note), purchases and other money in, by date; filters Semua / Belum lunas / Uang masuk / Uang keluar; one + with Jual / Belanja / Uang masuk lain / Uang keluar lain / Modal & ambil pribadi. Cost if wrong: order or filters retuned.
  8. **Sending (U-3):** plain-text `ACTION_SEND` of a note or a per-customer reminder of unpaid notes; no phone number required; with a phone number also `wa.me` via `ACTION_VIEW`, plain share as fallback. Cost if wrong: nothing leaves without a user action.
  9. **Help:** the three articles now wrong (L25) are rewritten for the note flow, Beranda and material stock; the full rewrite stays in F7.
- **Implementation choices (U1):**
  - `MoneyField` itself now shows thousand dots through a `VisualTransformation`; its value stays bare digits, so every existing caller is unchanged. `MoneyInput` wraps it with a `Long?` value (blank or a lone "0" = `null`) and chips.
  - Rows (`ListRowField`, `LineRow`) carry no side padding; `FullPageForm` pads its content by `Space.Edge`. `ListRowField` is one clickable with role Button (the Task 5 TalkBack note).
  - `FullPageForm` and `PickerPage` own a `BackHandler`; composed after the shell's handler, it runs first. `MankeuSheet` gained a `startAction` slot (Hapus in `LineEditSheet`).
  - Fix round 1: `LineEditSheet` Hapus asks "Hapus baris ini?" before `onDelete` and uses the `danger` role; `Stepper` uses tokens (`Space.NumberField`, `MankeuType.Body`), names its field and buttons after its label, and can be cleared and retyped (blank becomes `min` on blur). Open for U5: pasting "1.250.000,50" keeps the cents as digits (old `sanitizeRupiah` behaviour).
  - `MankeuType` and `Space` are separate tokens; Material typography is not overridden, so untouched screens keep their look until U4–U7 rebuild them.
  - **System Back (L04/L10): most likely the emulator's voice-only input method swallowing Back; unconfirmed on L04/L10, which stay open.** On emulator-5554 Gboard is disabled (`enabled=3`) and the only input method is Google voice typing. Evidence: logcat `#switchToLastInputMethod … Showing picker as fallback` at each injected Back, also in the system Settings app; a controlled probe (fix round 1) in a fresh process, with no text field ever focused, showed the voice IME bound to the window (`mBoundToMethod=true`, `mInputShown=false`) and Back swallowed both with a `FullPageForm` and with no handler at all (activity not finishing). Not explained: in the first run after the reboot (RED stubs) Back did reach the activity (`NoActivityResumedException`), possibly before the voice IME was first bound. No positive control yet (Back on L04/L10 with a working keyboard), since changing the emulator's keyboard awaits the owner. No app change; the component test drives Back through the Activity's `OnBackPressedDispatcher`, which proves the `FullPageForm` logic only, not key delivery. Evidence in `.superpowers/sdd/2026-10-30-fase-ux/task-U1-report.md`.
- **Implementation choices (U2, ruling 2):**
  - `MonthlySummary(profit: MonthProfit, moneyIn, moneyOut, cashOnHand, receivable, payable)`; sales, HPP, other cost (fixed + variable outside HPP + depreciation), profit and the spend-vs-HPP gap are read from `profit`, so there is no second profit formula. `MonthlySummary.of(month, ProfitInputs, postings)` and `.all(...)` (first record through the later of the last record and the current month, capital-only months included).
  - **Money in/out = this month's operating cash** (note payments, other income; cash spend, supplier payments). Capital, drawings and assets are not "uang masuk/keluar"; they reach "uang di tangan" (cash balance at month end). Receivable = notes through month end minus what postings show paid; payable = month-end balance. Postings come from one grouped query per month (`FinanceDao.getMonthlyPostingTotals`).
  - Repository: `monthlySummary(bookId, month = current)` and `monthlySummaries(bookId)`, same invalidation tables as the summary. The ViewModel exposes `thisMonth` and `monthlySummaries`; the BEP card is `actualMonth(thisMonth.profit, products)`, and its spend-vs-recipe sentence is replaced by the month's spend-vs-HPP gap (note HPP snapshots), the figure every other screen shows (audit L27: Rp224.000 vs Rp220.000).
  - Realisasi Beranda: tiles "Untung bulan ini", "Pendapatan bulan ini" (`incomeRupiah` = sales + other income, the same "Pendapatan" as Laporan and the export, fix round 1), "Uang masuk/keluar bulan ini"; hero cash, Tagihan and "Rincian untung" read the month. Laporan's income statement is the current month, titled "Laporan Laba Rugi · Oktober 2026" (selector in F4). "Untung semua bulan" is gone; Proyeksi labels its plan profit "Untung rencana".
  - Komparasi sums `moneyIn`/`moneyOut` of all months over the recorded-month count (same figures as before), retitled "Uang masuk/keluar vs rencana", tab "Uang vs rencana", rows Uang masuk / Uang keluar / Sisa uang.
  - PDF "Ringkasan" and the xlsx "Laporan" sheet print the current month's lines for Realisasi (`FinanceExportBook.month`, labelled "Realisasi Oktober 2026"); the all-months income/expense/profit lines are dropped for Realisasi, cash-flow lines stay. The sheet is a derived report and is not read by import (DEC-012 unaffected).
  - Fix round 1: there is no all-months profit any more. `ProfitCalculator.summary` is removed; Realisasi `accountingSummary` carries cash flow, cash, receivable and payable with income/expense/profit 0, and `FinancialSummary` no longer has HPP/production/depreciation fields. Totals over a period are sums of `monthlySummaries`. The monthly flows re-emit when the calendar month changes (one-minute clock poll). Help strings are edited only in `docs/guide/help_strings.py` (GuidesTest guards the step breaks).
- **Implementation choices (U3, ruling 3; owner decision U-2 supersedes the material part of spec #9 and DEC-028 §3 "buying a material does not add material stock"):**
  - Material stock is derived on read (`StockCalculation.history`): opening stock (`initialStockText`), then, oldest first by date then time recorded, linked purchases (+, `StockMovementType.PURCHASE`, read from Realisasi `CASH_EXPENSE`/`CREDIT_PURCHASE` with a material and quantity; a Proyeksi line did not happen), manual Tambah (+) / Pakai (−), production use (−, `CONSUME`), and Hitung ulang as a set point. It may go below zero instead of being clamped; Pakai above the recorded stock is allowed with a warning (owners record after the fact); a minus material says "catat belanja atau hitung ulang stok". The purchase quantity is in the material's unit (the form fixes the unit).
  - Production use is stored as `stock_movements` rows `CONSUME` with `referenceEventId` = the production row, one per recipe line with a material (`quantity × batches`, notes = product name). No schema change: the column existed and was never set. Every path that deletes production calls `StockDao.deleteOrphanConsumption()` after (Riwayat stok delete, import undo, a removed unit or business whose products cascade); an FK was not added because it would mean recreating the table in `Migration13To14` and ordering constraints for sync and restore. Sync, backup and erase need nothing new: the table was already in `DATA_TABLES`, `stockItemId` is already rewritten through aliases, production ids are never aliased.
  - `currentStockText` is neither read nor written any more (kept so schema 14 stays as is). `RecordStockMovementUseCase` only stores the movement and refuses `CONSUME`/`PURCHASE`. "Menipis" needs a minimum above zero (audit L05: a new material at 0 is not a warning) and reads the derived stock, on Produk and Beranda.
  - "Catat juga uangnya?": a Tambah asks first; Ya opens Belanja (Realisasi) filled with the material, quantity, unit, price and the category the material was last bought under, and records nothing until that purchase is saved, so the stock is never added twice; Tidak records the manual Tambah. The material sheet shows the last 5 history lines (belanja, dipakai produksi, tambah/pakai, hitung ulang); the Produksi sheet names the materials it will use. Chips are Tambah / Pakai / Hitung ulang (P4).
  - Template v5 (unreleased) extended, DEC-012 lossless: `Stok Barang` "Jumlah Stok" becomes "Stok Awal" (opening stock); `Produksi & Stok` gains column "Bahan" and the kinds "Pemakaian bahan" (Produk + Bahan, joins the nearest Produksi of that product above it), "Bahan masuk", "Bahan keluar", "Hitung ulang bahan" (Produk blank, only for a material in the file's Stok Barang). The export writes all rows in date-then-time order and the import times them by sheet row, so one day keeps its order. Ceiling: imported Transaksi rows come before that day's sheet rows, so a Hitung ulang recorded before a same-day purchase re-imports after it; stated in the Petunjuk sheet. Imported material rows carry the batch id prefix and go with undo. A shared material's purchases and use by other units are not in a one-unit export (as before for prices).
  - Cost if wrong: material stock figures of existing data change after the update (purchases now add, production now uses); release note in CHANGELOG.
  - Fix round 1 (review): quantities are read with `parseQuantity` (a typed "2,5" counts); use by an archived product's production is exported as "Bahan keluar" so the round trip keeps it; production use counts only while its production exists, so the orphan sweep is cleanup, not correctness. Controller ruling on existing data: no backfill; a one-time dismissible notice in the Bahan section asks the owner to check once with Hitung ulang (remembered in preferences).
- **Implementation choices (U4, rulings 4 and 5):**
  - The book mode is gone from the ViewModel and the UI: `selectedBookId` is the Realisasi book; the Proyeksi book is read only by the plan (`planItems`, `projectionSummary`). Help `ShowSpec` loses `bookMode`; plan articles open `Overlay.PLAN` (same screenshot names).
  - Rencana usaha is a temporary overlay page showing the existing `PlanScreen` until U7; the product editor and Kontak return to the page they were opened from.
  - Beranda's loading rule: placeholders while `isLoading` or while a unit exists and `thisMonth` is still null (U2 N-1); the same on Laporan. "No records" = no notes, no Realisasi events and a zero month (cash, money in/out), so a placeholder count never shows the first steps for a business with data.
  - Tagihan rows group open notes per customer (`customerBills`: sum of outstanding, age of the oldest open note, largest first); the card's figure stays `MonthlySummary.receivableRupiah`. A name opens Kontak searched on it until U5 builds the customer page; "Terima bayar" opens Catatan on Belum lunas.
  - Breakdown lines are the summary's own fields; "Pemasukan lain" shows only when non-zero, so the lines always add up to the profit. Colour roles: profit green/red, receivable warning, supplier debt neutral (one warning figure per screen).
  - Speed dial on Catatan only; Beranda has Jual / Belanja / Produksi. Kategori and Cadangan from Lainnya open Berkas dan Data with that dialog open (`DataFocus`) until the data page is rebuilt.
  - Cost if wrong: Beranda layout and the menu entries move again in F4.
- **Implementation choices (U5, forms):**
  - `DateField` itself became the `ListRowField` date row (role Button), so every date in the app is TalkBack-activatable through one change; `sanitizeRupiah` drops a trailing ",dd"/".d" (sen) instead of gluing it on (one shared function, U1 M5).
  - The old bottom-sheet entry form is deleted; four full pages (`MoneyFormScreen`: Belanja, Uang masuk lain, Uang keluar lain, Modal & ambil pribadi) replace it, and Ubah on a record opens the matching page. Fields a page does not show (reference, plan link, cost nature, product, asset life) are carried over unchanged on correction and take their defaults on new records (asset life 48 months); cost nature is no longer asked (P4, audit L17).
  - Belanja's category follows the material (last category used for it, else the usual expense); a purchase without a note is described as "<material> <qty> <unit>".
  - Customer "Terima bayar" pays one amount over that customer's open notes, oldest first (`SalesMath.allocate`, `FinanceRepository.recordCustomerPayment` in one transaction); notes dated after the payment are left out; one payment row per note, as single-note payments already are.
  - Kirim is plain text through `ACTION_SEND`; with a usable phone number (08… → 628…) the owner may pick WhatsApp (`wa.me` via `ACTION_VIEW`, falling back to the chooser). Only `MankeuApp` builds Intents; screens get `onSend(text, link)`.
  - A new note starts on the product and unit last sold; until the line is touched, picking a customer restarts it on that customer's last purchase.
  - The product editor shows target and sell-from month only when opened from Rencana usaha (U7 moves them into the plan); elsewhere they are kept as stored.
  - Cost if wrong: defaults (last unit, last material, oldest-first allocation) are re-tuned; no stored data changes shape.
- **Affected components**: `presentation/components/form/*` (new), `presentation/DesignTokens.kt` (new), `Theme.kt`, `components/FormFields.kt`, `components/MankeuSheet.kt`, strings ID/EN; U3: `domain/StockManagement.kt`, `data/{FinanceDao,FinanceRepository}`, `importer/*`, `exporter/FinanceWorkbookExporter`, `presentation/{MankeuApp,screens/StockSection,screens/ProductsScreen,screens/EntryScreen}`; U2: `domain/MonthlySummary.kt` (new), `ProfitCalculator`, `BusinessPlan.PlanComparison`, `data/{FinanceDao,FinanceRepository,PlanAssembly}`, `exporter/*`, `AppViewModel`, `HomeScreen`, `ReportsScreen`, `PlanCards`.; U4: `AppViewModel`, `MankeuApp` (header, Lainnya, overlays PLAN/PICK_PRODUCT), `guide/Guides`, `HomeScreen`, `ReportsScreen`, `PlanScreen`, `ProductsScreen` (ProductionSheet + ResultBar), `ContactsScreen`, `MoreScreen` (DataFocus), `form/Rows`.

### [DEC-029] Fase 2: Sale Notes, Receivables, Supplier Credit, Consignment (Schema 14)
- **Date**: 2026-10-29
- **Status**: Accepted; schema, journals, migration and backup upgrade (Task 2) and the repository layer (Task 3) implemented on branch `fase2-nota-piutang`. Profit and screens follow in Tasks 4 to 8.
- **Context**: Owner decisions F2-1..F2-7 (redesign spec): notes with several products, unpaid and partly paid notes, consignment, credit from suppliers, profit when goods are sold. Schema 13 records a product sale only as a cash income event.
- **Decision** (planner rulings; each: decision, reason, cost if wrong):
  1. **One cash account.** No cash/transfer split or bank accounts; phase 2 is about bills, not wallets. Cost if wrong: an account column on events later.
  2. **A note payment is a `CASH_INCOME` event with `saleId`.** Journal Kas / Piutang, not revenue; the note recognises the revenue. A paid note = note + one payment on the same date, created automatically. Cost if wrong: a new event type if payments must be split off.
  3. **A credit purchase is the new event type `CREDIT_PURCHASE`** (no cash; Beban / Utang) with `contactId` and `dueDateEpochDay`. It is paid by a `CASH_EXPENSE` with `settlesEventId`, journal Utang / Kas. A credit purchase may link a material and set its price (#20) like a cash purchase. Cost if wrong: one more event type mapped in reports.
  4. **Profit comes from `ProfitCalculator` over the data, not from postings.** Revenue = note totals after discount (note date) + non-product income without a note; HPP = sum of line HPP snapshots; cost = spending (cash or credit, purchase date) whose effective cost nature is not `VARIABLE`; variable spending shows as "Belanja produksi (lewat HPP)" plus a variance line (F2-1); depreciation as in `PlanAssembly.actualMonth`. Note and supplier payments are neither revenue nor cost. Cost if wrong: one calculator replaced in F4.
  5. **A note discount is shared over its lines by value** (half up, remainder to the last line), only for per-product reports. Cost if wrong: per-product profit moves by Rp1.
  6. **Note status is derived:** paid (paid >= total), partial, unpaid; overdue = unpaid/partial and due date before today. Consignment is not a status but its own document that produces a note when sold (F2-6). Cost if wrong: none, always recomputed.
  7. **A note stores unit, content, price and HPP per line (snapshot).** Editing a product does not change old notes; editing a note recomputes its line HPP at edit time, with a notice. Cost if wrong: an edited old note takes today's HPP.
  8. **Product stock:** a note takes quantity × content; consignment takes stock "in the warehouse" and adds "consigned" per store; a sell-through note (with `consignmentId`) does **not** take stock again; a return (`CONSIGN_RETURN` movement) puts it back. Shown stock = warehouse; "consigned N" shown apart. Cost if wrong: stock figures need review.
  9. **Contacts per business** (not per unit), synced by natural key (`businessId`, `normalizedName`); archived, not deleted, once used. Cost if wrong: a unit column later.
  10. **Old data (F2-4).** Every Realisasi `CASH_INCOME` naming a product becomes a paid one-line note (`hppEstimated = 1`) and the event becomes its payment (`saleId` set, same id, journal rebuilt as Kas / Piutang). Line HPP is the recipe cost at migration time. Note id `<eventId>-s`, line `<eventId>-l`, timestamps from the event, so two phones migrating on their own produce the same rows. Old purchases stay cash purchases. Cost if wrong: old HPP is an estimate, and it is flagged.
  11. **The money-in form no longer offers products;** product sales always go through a note. Cost if wrong: users used to it must move to the Nota button.
  12. **Navigation until F3:** the record FAB gets "Nota penjualan"; Catatan lists notes above transactions with a "Belum lunas" filter; Beranda gets a "Tagihan" card; Kontak opens from the Data menu. Cost if wrong: F3 moves them.
- **Implementation choices (Task 2):**
  - `CREDIT_PURCHASE` always debits `OPERATING_EXPENSE` (the brief allowed limiting it to expense): an asset bought on credit is not offered; Task 3 must refuse a non-EXPENSE category. Its stored `cashFlowRole` is `OPERATING`, which never reaches a cash figure because it posts no cash; `MonthlyCashFlow` counts it as 0.
  - **`product_movements.consignmentId`** (nullable, no foreign key) was added beyond the brief: a `CONSIGN_RETURN` must say which consignment (so which store) the goods came back from, or per-store balances cannot drop. Deleting a consignment must delete its returns explicitly (Task 3).
  - Migrated line: unit = event unit, else the main sale unit, else the base unit; content from `ProductRecord.contentOf` (same rule as Fase 1 stock); quantity = event quantity, else 1; unit price = event unit price, else amount ÷ quantity half up; total = event amount; HPP = `ProductCosting.hpp(batch cost, batch yield, content × quantity)` with material prices derived exactly as `FinanceRepository` does (latest linked purchase with a price above zero by date, time, rowid; else the item's price; the business's own items only). A sale whose product no longer exists gets content 1 and HPP 0 (still flagged estimated).
  - The conversion runs with change capture off (`SyncSchema.quietly`); `SyncSchema.createTriggers` then covers the five new tables. A schema-13 phone refuses schema-14 change sets (existing `schemaVersion <= own` rule).
  - `updateEvent` (old Ubah form) keeps `saleId`, `contactId`, `dueDateEpochDay` and `settlesEventId` of the edited event, so a note payment edited there stays Kas / Piutang.
  - A migrated note keeps the sale event's `importBatchId`, and `undoImportBatch` deletes the notes of the batch (lines cascade), so undoing an import made before schema 14 leaves no note behind (DEC-012; review I-1).
  - When the event's unit name no longer exists (renamed or removed since), the line takes the main unit's name, the unit whose content it counted (Fase 1 `contentOf` rule), instead of a name that contradicts its content (review M2). Without the product, the event's unit name stays.
  - **Sync refuses change sets older than schema 14** (`SyncEngine.MIN_SYNC_SCHEMA`, review I-2): a schema-13 phone records product sales without notes and would overwrite migrated Kas / Piutang journals with Kas / Pendapatan, so the phones' books would differ for good. The error reads "Perbarui aplikasi di semua HP, lalu sinkronkan lagi." Release note: **sync every phone, then update every phone before syncing again.** Such a change set is skipped, not a wall (controller ruling, fix round 2): `SyncCoordinator` moves the cursor past it, counts it in `Report.skippedOutdated`, and the owner gets one notice and message ("Perubahan dari HP yang belum diperbarui dilewati; data lengkapnya akan datang setelah HP itu diperbarui."). Change sets newer than the phone's schema still block. `Migration13To14` sets `requires_full_snapshot` (harmless with sync off: switching on sets it too), so each upgraded phone republishes everything in converted form and recovers what was skipped; deletions inside skipped change sets are not replayed.
  - Backups are captured `ORDER BY rowid`, so the 13 → 14 upgrade breaks purchase-date ties exactly as the migration does (review M5).
  - Sync references: `contactId` -> contacts and `saleId` -> sales are rewritten through aliases; `DATA_TABLES` puts contacts after businesses and consignments, consignment lines, sales, sale lines after product movements, before `financial_events`.
- **Addendum (Task 3, repository; controller rulings M3, M4 and the stock-history ruling, plus implementation choices):**
  - **M4 (no product sale bypasses notes).** Until Task 5 removes the product picker, `recordEvent` with a product and no note, in a Realisasi book, writes a paid one-line note `<eventId>-s` / line `<eventId>-l` through `LegacySaleShape` with today's HPP (`hppEstimated = 0`), and the event becomes its payment (`saleId`, Kas / Piutang). The payment keeps its product, quantity and unit so the old form can show and edit it. Template imports take the same path, so an imported product sale is a note in the batch and undo removes it. Proyeksi rows stay plain (they never counted as stock).
  - **Which payment is "the M4 payment":** note id = `<eventId>-s`, note not `hppEstimated`, event still names a product. Old-form **Ubah** of it deletes and re-creates the note from the form (same id, the event's creation time); if the form no longer names a product or is no longer uang masuk, the note goes and the event is a plain transaction. Old-form **Hapus** deletes the note with all its payments (`deleteSale`), so it fully undoes the sale.
  - **M3 (every other note payment, including migrated `hppEstimated` notes):** an old-form edit must stay uang masuk, may not change product, quantity or unit ("Ini pembayaran nota. Ubah produk dan jumlahnya lewat notanya."), and its amount may not exceed the note total minus the other payments. Hapus deletes only the payment; the note becomes unpaid or partly paid (for migrated notes this is the Task 2 ruling).
  - **Editing a note** (`saveSale` with an id) replaces its lines, recomputes HPP at today's cost, sets `hppEstimated = 0`, keeps the payments (the total may not drop below them) and clears product, quantity, unit and unit price on its payments, so an M4 note edited in the note form stops following its payment. `paidNowRupiah` only applies when creating.
  - **Note payments** are `CASH_INCOME` in the unit's Realisasi book, category text "Penjualan" with no category row (payments are not revenue), description "Bayar nota <customer or Umum>", the note's contact.
  - **Stock (§8):** `ProductRecord` reads note lines with their content snapshot; lines of a note with `consignmentId` are skipped. Consignment lines are `CONSIGN_OUT` on the consignment date, `CONSIGN_RETURN` movements are stored with `consignmentId`. `ProductRecord.consigned` = sent − sold through notes − returned. Riwayat stok lists sales from note lines (sell-through lines excluded) plus sends and returns; only production and counts can be deleted there, enforced in the DAO.
  - **Sale-unit rename/remove guard** still reads events only (M4 payments carry the unit). Note lines keep their own unit name and content, so renaming or removing a sale unit neither changes nor blocks them. Cost if wrong: editing an old note whose unit was removed needs a current unit.
  - **Consignment:** one line per product per consignment (a sell-through note line is matched to its consignment by product); what is left is per consignment and product in base units; sold quantities are given in the consignment line's unit at its price, with today's HPP; a consignment note keeps its store, and an edit stays within what is left. Setor = `recordSalePayment`. Deleting a consignment or a return is not offered yet.
  - **Credit purchase:** Realisasi only, supplier required, a category row (when given) must be EXPENSE, due date not before the purchase date; a due date on any other type is refused. A credit purchase may link a material and then prices it like a cash purchase (§3, #20). A credit purchase with payments cannot be deleted, change type, or drop below what was paid. A supplier payment (`recordSupplierPayment`) copies the purchase's category text, category and contact, sets `settlesEventId`, and an edit keeps it uang keluar within what is owed.
  - **Contacts:** the name key is the category normalisation (lowercase, non-letters to spaces); saving a new contact with an archived contact's name brings that contact back. `contacts()` lists active contacts; notes and payables still show archived ones.
  - A unit with notes or consignments is archived, not deleted (`projectIsEmpty`).
  - **Review fixes (Task 3 review m1–m4):** (m1) a template import writes all rows first, then the notes with one cost basis for the whole file (material prices read once, product records once per product), so an imported note's HPP no longer depends on row order. (m2) an old-form edit of a note payment or a supplier payment keeps its book and unit ("Ini pembayaran nota/utang; buku dan unitnya tetap."). (m3) undoing an import also deletes payments recorded later on the batch's notes. (m4, controller ruling) a payment may not be dated before its note or purchase ("Tanggal bayar tidak boleh sebelum tanggal nota." / "... tanggal belanja."), in `recordSalePayment`, `recordSupplierPayment` and old-form edits. Not covered: editing a note's date to after an existing payment.
- **Addendum (Task 4, profit when sold everywhere):**
  - `accountingSummary(bookId)` (all months, as before) for a Realisasi book: income = notes after discount + income without a note; expense = HPP + non-variable spend (cash or on credit, at purchase date) + depreciation; profit = income − expense, all through `ProfitCalculator.summary` over `ProfitInputs.months()`. Cash flow, cash balance and payable stay from postings; receivable = note totals − what the postings show paid on notes (notes post no revenue). Proyeksi is unchanged. New `FinancialSummary` fields (default 0): `hppRupiah`, `productionSpendRupiah`, `productionVarianceRupiah`, `depreciationRupiah`, `receivableRupiah`, `payableRupiah`.
  - **Depreciation in the all-months summary runs from the first to the last recorded month** (not to today), so figures do not move with the clock. Consequence for the golden: the asset bought in September adds one month (Rp100.000), so the whole book shows −410.000 while October shows −310.000 (the "Status BEP bulan ini" card on Beranda and Laporan, and `profitInputs(...).months()`). Cost if wrong: extend the span to the current month in `ProfitInputs.months`.
  - Inputs are summed in SQL (`FinanceDao.getSaleMonths` per month, `getProfitEventRows` per month/type/variable, assets one by one so integer depreciation stays per asset). Summary and profit inputs are read in one transaction and refreshed by Room's invalidation tracker on the tables involved; the export bundle (PDF, xlsx "Laporan") calls the same `summaryOf`.
  - `PlanAssembly.actualMonth(month, ProfitInputs, products)`: revenue and HPP from notes, units sold from note lines in each product's main sale unit (sell-through included), other income as unattributed revenue, spend by effective cost nature (supplier payments excluded, credit purchases included). `ActualBepCalculator` total cost = fixed + depreciation + **HPP** (was variable spend), so its profit is profit when sold; the recipe variance line is unchanged. `CostRow`/`observeCostRows` removed. Komparasi divides by the months in that span.
  - The cost composition chart (`observeCategoryTotals`) counts cash and credit purchases, not supplier payments.
  - `saveSale` refuses moving a note's date after its first payment ("Tanggal bayar tidak boleh sebelum tanggal nota. Ubah atau hapus pembayarannya dulu.").
- **Addendum (Task 4 fix round, owner decision F2-8, 2026-10-30):**
  - What HPP replaces is spend in expense categories flagged **"Biaya produksi (sudah dihitung di HPP)"** (`categories.includedInHpp`, schema 14, unreleased so added in `Migration13To14` and `14.json`), not every `VARIABLE` expense. Every other expense, fixed or variable (transport, a service business's materials), reduces profit. Supersedes the "non-variable spend" wording of the Task 4 addendum.
  - Default: on only for the materials category, matched by role EXPENSE and normalised name `bahan baku stok` (`DefaultMasterData.MATERIALS_KEY`, `includedInHppByDefault`): new businesses, categories created by hand or by an import with that name, `Migration13To14` (inside the quiet block, so no outbox rows; the full snapshot republishes it) and `BackupUpgrade` 13 → 14. Sync carries the column with the row. The owner toggles it per expense category in Kategori Pembukuan (checkbox, one hint line for the list); income, capital and asset categories are refused.
  - `ProfitExpense(date, amount, includedInHpp, variable)`; `MonthProfit` splits non-HPP spend into `fixedCostRupiah` and `variableCostRupiah`, both costs. `ActualMonthInputs.otherVariableCostRupiah` (non-HPP variable spend) is in total cost but not in the BEP fixed cost.
  - **All-months depreciation now runs through the current month** when that is later than the last record (`ProfitInputs.months(through = YearMonth.now())`), replacing the "last recorded month" choice above. Golden whole book: −410.000 in October 2026, minus Rp100.000 for each later month.
  - Komparasi divides by the months that have any record again (its figures: see fix round 2 below) (the pre-Task-4 definition, distinct months of the Realisasi book's events), now also counting months with notes, which are not events since Task 3 (`FinanceDao.observeRecordedMonthCount`). The Task 4 span definition is reverted: it counted empty months between records.
  - Beranda names the periods: the grid tile is "Untung semua bulan", the BEP card row "Untung bulan ini (setelah penyusutan)"; Laporan's row is "Untung / Rugi semua bulan".
  - **Review fix round 2 (controller ruling I-1):** Komparasi compares like with like on the plan's cash basis before depreciation: its Realisasi column is operating money in and out from cash postings (`FinancialSummary.operatingCashInRupiah` / `operatingCashOutRupiah`, `PlanComparison.perMonth`), divided by the months with records; the note says so. Profit when sold stays on the Beranda and Laporan summaries. F3/F4 redesign the comparison.
  - **I-2:** the actual break-even base is fixed cost + depreciation + variable spend outside HPP categories, as the plan's base (`plan_bep_base_note`), so "impas" means the profit row is zero.
  - **m-4:** `FinanceRepository(database, currentMonth)` supplies the month that depreciation runs through; tests pin it.
  - **m-7:** an event-level cost-nature override (old form) changes only fixed/variable for break-even; it never changes whether the spend is counted in HPP, which is the category's flag. A FIXED override on a line in a flagged category is still production spend. Cost if wrong: F4 adds a per-line HPP override.
  - Not covered (Task 7): the Kategori sheet of the template is reference only, so a flag set by hand on a category other than Bahan Baku & Stok does not survive export → re-import (DEC-012); the same already holds for a category's cost nature, which travels only per row.
- **Addendum (Task 5, screens):**
  - Beranda's Tagihan card shows the Realisasi summary's `receivableRupiah`/`payableRupiah` (the same figures as Laporan) and the number of overdue notes; a tap opens Catatan on "Lewat jatuh tempo" when there are any, else "Belum lunas" (the default filter). Beranda's profit detail card no longer repeats the two amounts; Laporan keeps them.
  - Contacts are per business, and so are the amounts on the Kontak page (review I-3, controller ruling): `salesOfBusiness(businessId)` and credit purchases of every unit. Beranda's Tagihan and the Catatan list stay per selected unit.
  - "Semua" in the Catatan note list shows every note (review m-8; the first version capped it at 5). "Belum lunas" stays the default. Saving an edited note says that HPP was recomputed at today's prices (§7). Sheets check their own bounds (pay 1..sisa, date not before the note, duplicate contact name) and show a repository refusal inside the sheet. The note detail is a full page (overlay); Bayar is a short sheet (#13); Hapus confirms with the number of payments deleted with the note.
  - The income form keeps `productId` of an old record it corrects (M3/M4 paths unchanged); only the picker is gone.
- **Known interim state (until Task 7):** the Excel export writes a note made in the note form only as its payments (plain income rows).
- **Affected components**: `data/{Entities,AppDatabase,Migration13To14,LegacySaleShape,FinanceRepository}.kt`, `backup/BackupUpgrade.kt`, `sync/SyncEngine.kt`, `domain/{FinanceModels,LedgerPolicy,ProductCosting,MonthlyCashFlow}.kt`, schema `14.json`, `docs/DATABASE_MIGRATIONS.md`.

### [DEC-028] Fase 1 Product Model: Sale Units, Per-Batch Recipe, Product Stock (Schema 13)
- **Date**: 2026-10-29
- **Status**: Implemented (Tasks 1 to 7 on branch `fase1-produk-hpp`, emulator walk in `docs/audit/2026-10-29_UJI_FASE1.md`); the nine rulings still await owner review.
- **Context**: Redesign spec #5 (base unit plus sale units), #6 (HPP from a per-batch recipe), #9 (automatic product stock with Produksi) and #20 (material price from the last purchase, warning when HPP changes). Schema 12 stores one unit at one price and recipe components "Rp X covers N units", which cannot express any of these.
- **Decision** (each: decision, reason, cost if wrong):
  1. **`stock_items` is reused as the material list.** It already holds name, unit and purchase price, so no new table. Cost if wrong: non-material trade goods share the list (labelled "Bahan & barang").
  2. **Material price is derived, not stored.** Price = `unitPriceRupiah` of the latest expense (date, then time recorded) linked to the material through `financial_events.stockItemId`; without one, the price entered when the material was created. Deleting a purchase restores the previous price by itself. Cost if wrong: one extra query when reading materials. (Task 2 still uses `basePriceRupiah`; Task 3 derives it.)
  3. **Buying a material does not add material stock.** Material stock stays manual (Masuk/Keluar/Opname), because #9 says production does not consume materials; if purchases added and production never subtracted, the number would only grow. Cost if wrong: owners who expect automatic material stock must record Masuk themselves.
  4. **Product stock is derived from sales.** No "out" row is written on a sale. Stock = production, counts and sales (product + quantity × unit content) in date order, so editing or deleting a sale is right at once. Sales from before the update count too, so stock can be negative until the owner records production or a count; the screen says so. Cost if wrong: testers see negative stock after the update.
  5. **The per-sale HPP snapshot (#6) moves to Fase 2.** The sale record changes completely there (multi-product notes, #17), and profit at sale (#3) is computed there too. Cost if wrong: none, Fase 1 reports do not use HPP.
  6. **The old product shape (schema 12 / template v4) is converted by one adapter, `LegacyProductShape`.** Each product becomes a batch of 1 base unit; its old unit becomes the first sale unit (content 1, id `<product>-u0`); each component "Rp X for N units" becomes a free line of `round(X ÷ N)`, half up. Rounding is at most Rp0,5 per component per unit. Ids come from the data, so two phones migrating on their own produce the same rows. Cost if wrong: an old product's HPP may move by Rp1.
  7. **Sync between versions.** The existing rule is `incoming schemaVersion <= own`: a schema-12 phone refuses change sets from a schema-13 phone, and a schema-13 phone accepts a schema-12 phone's changes. Product changes a schema-12 phone sends to a schema-13 phone lose their sale units and recipe (the old table is ignored; a product created there arrives without a sale unit and stays out of the plan until edited). Release note: "update every phone". Cost if wrong: products edited on an old phone during the transition must be filled in again. *(The plan wrote the first sentence the other way round, "schema 13 refuses schema 12"; the code does the reverse, recorded here as it behaves.)*
  8. **The first sale unit is the main unit.** The business plan (target per month, BEP) and the sale form's default use it until Fase 3 reworks the plan; the plan prices a product by that unit with its HPP as the one variable cost. Cost if wrong: unit order has to be rearranged in the editor.
  9. **The Excel template goes to v5 for the product sheets only** (plus Satuan, Bahan and Harga Satuan columns on Transaksi), so DEC-012 "an export re-imports without loss" holds in every release. v4 files are rejected (their Produk header does not match) with a clear list of problems. The full template and friendly rejection stay in Fase 5. Cost if wrong: the product sheets are rewritten again in F5.
     *Amended 2026-10-29 (final review I-1, controller ruling):* v5 also has a required sheet **Produksi & Stok** (Tanggal, Produk, Jenis = "Produksi" / "Hitung stok", Jumlah (satuan dasar), Batch, Catatan) holding a product's full production and count history, not a single stock level. Rows are imported only for products in the same file's Produk sheet that the import adds; a row naming a product not in that sheet is rejected, and the rows of a product skipped because the unit already has one of that name are skipped with it (the notice says so). So undo removes them with the product (FK cascade) and needs no `importBatchId` on `product_movements`. The file has no time of day, so one order rule applies: on one date, Produksi & Stok rows count after that day's sales, in file order. A count taken before same-day sales of that product therefore re-imports as if taken after them (the end-of-day count is the common case). Cost if wrong: such a count must be moved to the previous day in the file, or a time column added in F5.
- **Addendum (phase-1 cleanup, `docs/superpowers/plans/2026-10-29-fase1-perapihan.md`)**:
  - P2: Stok Barang gains a sixth column **Diarsipkan** ("Ya" or blank; anything else is rejected per cell). The export writes "Ya" for an archived item it lists because a recipe or purchase still names it; the import keeps the item archived and the links resolve to it. Template stays v5 (unreleased).
  - P10: a shared material's price is the latest purchase in the whole business (accepted as correct). The export now writes that current price as Stok Barang "Harga Beli" (it wrote the price entered at creation). After import, §2 applies in the destination: when the exported unit has no purchase of the material, the copy carries the current price; when the unit bought it itself, that purchase travels in Transaksi and the copy's own latest purchase sets the price (review I-1, controller ruling; `ImportCommitTest.aSharedMaterialTheUnitBoughtItselfTakesTheUnitsOwnLatestPurchaseAfterImport`: Rp20.000 own purchase, Rp27.500 by another unit, copy priced Rp20.000). Cost: the entered fallback price does not travel, and a copy's HPP can differ from the source business's when another unit bought the material more recently.
  - Known limits of the multi-device and undo paths (review M-1 to M-4, left as is): (M-1) in a merged twin product, a second recipe line with the same name as another is aliased to the first and never inserted on the other phone, so that phone's HPP is too low and sync does not repair it; (M-2) merged child rows keep each phone's own values when both phones edit the same merged product in one sync window, so the HPPs can differ without a warning (non-concurrent edits converge); (M-3) undo's "used later" check sees only the local phone: an imported product another phone used but has not synced yet is still deleted, and that phone's production rows cascade away while its sales keep a dangling `productId`; (M-4) for batches imported before P3, the kept product also keeps the file's own production rows and the undo message says later records use it, which may not be true (dev data only, v5 never shipped).
  - P3 (refines §9 "undo removes them with the product"): undo keeps an imported product that a sale or a production/count outside the batch uses, and an imported material that a purchase outside the batch, a recipe line of a product outside (or released from) the batch, or a stock movement uses; they are released (`importBatchId = null`) and named in the undo message. Imported Produksi & Stok rows get the id prefix `<batchId>:` so undo deletes exactly them without a schema change; production recorded later is kept. Batches imported before this change have plain ids, so their products count as used if they have any production row and are kept rather than deleted (safe direction). Cost if wrong: an undo can leave products the owner expected gone; they can be archived by hand.
  - P4 (sync, extends DEC-013 twin merge): `product_units` and `product_recipe_lines` get natural keys (`productId`, `name`), used **only** when the alias-resolved product is a local product that absorbed a twin; elsewhere a name match would merge two lines that merely share a name. Deletes of these two child tables are applied before upserts, because the editor replaces recipe lines (new ids) and a replacement would otherwise merge into the row it replaces and then be deleted with it (shown by the test: the line was lost). Nothing references these rows, so deleting first is safe. Ceiling: two recipe lines with the same name in one twin product still merge.
  - P8: open item (d) closed for the generator behind the androidTest assets: `docs/evidence/2026-10-22_simulasi_skala_umkm/make_sims.py` writes v5 natively and its output is cell-for-cell identical to the assets, which are now copied from it. The two 2026-10-21 generators stay v3/v4 as historical evidence (their purpose was old-template runs; converting them would change their expected BEP figures) and say so in their docstrings.
  - P6: no code change. On a healthy emulator the system Back already closes `MankeuSheet` and `ManageScopeSheet` (Material 3 1.4 handles it in the sheet window, gestures off or not). The failure seen in the walk and early in this cleanup came from an emulator state that delivered no key events to the app (cleared by a reboot). A first fix (`SheetBackHandler`, commit `24f64db`) was reverted once a baseline run proved it unnecessary. `SheetBackTest` was removed too: it sends a real key event, and in the full connected suite the emulator's window focus is not reliable (`RootViewWithoutFocusException`), so it failed for reasons unrelated to the app. P6 rests on the manual emulator check.
- **Not verified / open after implementation**: (a) real Gboard and a physical phone (the emulator showed Google voice input, not Gboard); (b) sync between two phones across schema 12 and 13; (c) *(closed by cleanup P7, `EntryFormFallbackTest`)* no automated test for two entry-form fallbacks, a product without a sale unit keeping the base unit with an empty price (M-4) and a chosen material being cleared when the form switches to Uang masuk, both checked by hand in the walk (the second passed); (d) *(closed by cleanup P8 for the generator behind the test assets; the two 2026-10-21 generators stay v3/v4 as historical evidence)* `docs/evidence/make_sims.py` generators still write template v4; (e) closed by the §9 amendment: production and counts travel in the Produksi & Stok sheet (database round trip test `ImportCommitTest.productionAndStockCountsSurviveExportAndImportIntoANewUnit`); (f) Rencana Usaha crashed for a product with two or more sale units until Task 7 fixed `PlanScreen` (`hppLines(...).single()` evaluated eagerly), which no earlier test rendered.
- **Rationale/alternatives**: per ruling above; the main alternatives were a separate materials table (1), a stored material price updated on purchase (2, rejected: deleting a purchase would leave a wrong price), writing a stock row per sale (4, rejected: edits and deletes of sales would need mirrored writes), and keeping "Rp X for N units" components next to the new recipe (6, rejected: two cost models in one product).
- **Affected components**: `Entities.kt`, `AppDatabase` (schema 13), `Migration12To13`, `LegacyProductShape`, `ProductRecord`, `BackupUpgrade`, `EncryptedBackupManager`, `FinanceDao`, `FinanceRepository`, `PlanAssembly`, `FinanceWorkbookExporter`, `AppViewModel`, `PlanScreen`, `EntryScreen`, and in Tasks 3 to 6 stock, template v5, the Produk tab and the entry form.

### [DEC-027] Phase 0 Redesign: Schema 12 Minimum, No Firebase Auth, No Spotlight Tours
- **Date**: 2026-10-29
- **Status**: Accepted and implemented on branch `fase0-pembersihan` (not yet merged when written).
- **Context**: DEC-026 starts the redesign with a cleanup phase so later phases build on less legacy code.
- **Decision**: (1) Schema 12 is the oldest supported: migrations 3 to 11, `StrictCashCleanup`, `ReversalCleanup` and `LegacyPlanConversion` are removed, `fallbackToDestructiveMigrationFrom(1..11)`, `OLDEST_RESTORABLE_SCHEMA = 12`, older backups refused. (2) Firebase Auth is removed; `GoogleIdentity` reads Google Sign-In directly, and erase-with-cloud signs the Google account out. (3) Spotlight tours are removed; the help center and per-page help sheet stay (`TourTarget` renamed `ShowPlace`). (4) Bottom sheets can no longer be drag-dismissed, and the drag handle and `animateContentSize` race with `imePadding` are gone.
- **Rationale/alternatives**: no real user data exists before 0.1.0, so keeping old-schema paths only costs tests and risk. Keeping Firebase Auth gave no function the Drive token did not already give.
- **Supersedes**: migration parts of DEC-006, DEC-011, DEC-017, DEC-019; tour part of DEC-018; Firebase account part of DEC-020.
- **Not verified**: real Google sign-in and the Drive token (emulator has no account); the keyboard bounce and dropdown position on a real keyboard (Gboard); the `ModuleScreenshotTest` "Lampiran A" failure, which predates this phase (reproduced on the baseline) and remains open.
- **Consequences (review fixes)**: signing out in Settings now really signs out of Google, so scheduled sync rounds fail until the owner signs in again (the sync passphrase and the outbox are kept). A user whose Google session survived a pre-update Firebase sign-out will appear signed in after the update. Erase-with-cloud now revokes the Google grant (`GoogleIdentity.revokeAndSignOut`) before clearing account state; this could not be verified on a real device (no Google account on the emulator). `SyncSchema.callback` also handles the destructive fallback from schema 1-11, which does not call `onCreate` and would otherwise leave the `sync_*` triggers missing (Room calls `onDestructiveMigration` before the tables are recreated, so the callback flags it and sets up in the following `onOpen`) (`DestructiveFallbackTest`).
- **Open stale docs (not rewritten in phase 0)**: `docs/diagrams/02_architecture_diagram.md` (Firebase, FirebaseAuthManager, SpotlightTour), `docs/diagrams/03_use_case_diagram.md`, `docs/panduan/PANDUAN_PENGGUNAAN_MANKEU.md` around lines 627-629 (tour screenshots 41/42 were removed).
- **Open for the owner**: the privacy policy, store listing, Data Safety form and `CLOUD_SYNC_AND_AUTH` doc still describe a Firebase account and need an owner decision before the next Play upload.
- **Affected components**: `AppDatabase`, `EncryptedBackupManager`, auth/sync, `MankeuSheet` and raw sheets, help/guide UI, build and CI config.

### [DEC-026] Redesign Around Products and Orders (20 Owner Decisions)
- **Date**: 2026-10-29
- **Status**: Accepted (owner, grill 2026-10-29). Planned in phases; phase 0 has a detailed plan, nothing implemented yet.
- **Context**: The flow test (`docs/audit/2026-10-29_UJI_ALUR_PENGUSAHA.md`) showed the app is built around accounting books while owners think in products, batches, wholesale orders, credit and consignment. A whole-repo over-engineering audit found legacy code that collides with the redesign.
- **Decision**: The 20 decisions in `docs/superpowers/specs/2026-10-29-redesign-spec.md`, in short: start clean from schema 12; receivables, consignment and supplier payables (no loans or interest), superseding DEC-011 K-1; profit recognised at sale minus HPP, cash flow separate; navigation Beranda / Catat / Produk / Laporan without the global Rencana/Realisasi switch; base unit plus sale units; HPP from a per-batch recipe of materials at their last purchase price, with a warning when it changes, and an HPP snapshot per sale; automatic product stock with a Produksi action; multi-product sales notes; a plan without a period (a normal month plus start-up capital); Firebase Auth removed; two data-copy paths; new Excel template only (old one rejected); optional app lock; due-date card plus notification via AlarmManager; full-screen long forms; units hidden until needed; spotlight tours removed; everyday language on screen, formal terms only in PDF.
- **Alternatives considered**: per question in the grill; notably keeping the plan period (rejected: owners plan a normal month), HPP from production records or weighted average (deferred: too much input), cash-basis profit (rejected: overstates profit without HPP), keeping the mode switch with new labels (rejected: the confusion is structural).
- **Supersedes**: DEC-011 K-1 (strict cash) once phase 2 lands; DEC-017 plan period once phase 3 lands; DEC-018 tours and DEC-020 Firebase account parts in phase 0.
- **Affected components**: whole app; roadmap `docs/superpowers/plans/2026-10-29-redesign-roadmap.md`.

### [DEC-025] Owner Sets Product Direction; Usefulness to Owners Over Inherited Rules
- **Date**: 2026-10-29
- **Status**: Accepted (owner, 2026-10-29). Strategy only; no code changed yet.
- **Context**: At a demo to an entrepreneur on 2026-10-28 the owner found Mankeu confusing and unable to answer how entrepreneurs actually work: HPP per production batch and per wholesale order, sales on credit and consignment, and data privacy. Several of these gaps come from earlier lecturer directives, notably DEC-011 (strict cash, which removed debt, receivables and consignment). A flow test as a new entrepreneur (`docs/audit/2026-10-29_UJI_ALUR_PENGUSAHA.md`) confirmed the gaps.
- **Decision**:
  1. The owner decides product direction from now on. The measure is real usefulness to small-business owners who already know Excel. The app is not competing with any other tool.
  2. Earlier directives that make the app worse for owners may be reversed. Each reversal gets its own DEC entry naming what it supersedes (the first expected: a receivables and consignment ledger superseding DEC-011 K-1).
  3. Work follows the priority list in section CP7 of the flow-test report, starting with the bottom-sheet bugs and a product-centred HPP model.
- **Alternatives considered**: keeping every inherited directive and only polishing the UI (rejected by owner: it keeps the gaps the entrepreneur named); feature parity with the lecturer's Apps Script (rejected: not the goal).
- **Affected components**: product strategy; future DECs; `AGENTS.md` import rule on credit columns will change when DEC-011 is superseded.

### [DEC-024] Sync Between Phones Is a Release Feature (Schema 12)
- **Date**: 2026-10-22
- **Status**: Accepted (owner, pre-release grill: "Jadikan fitur rilis", then account, passphrase, trigger and conflict choices). Implemented. Engine, controller and ViewModel triggers are tested with two phones over an in-memory store (`SyncEngineTest`, `SyncControllerTest`, `ViewModelFlowsTest`); the settings card was checked on the emulator. **Not yet tested against Google Drive with a real account on two phones.** Corrected after the review of 2026-10-22, which also fixed: a debounce that cancelled a running round (push numbers are now reserved before upload, upload + acknowledge are non-cancellable), a download error reported as a wrong passphrase, and a first-round network failure that switched sync off.
- **Context**: DEC-013 built an end-to-end encrypted sync framework but nothing used it, while its triggers filled `sync_outbox` on every phone (about four rows per transaction, never read). The owner chose to ship sync rather than remove it.
- **Decision**:
  1. One Google account for all phones of a business; sync lives in that account's `drive.appdata` folder.
  2. Sync passphrase typed once per phone (at least 8 characters, same on every phone), kept encrypted by a non-exportable Android Keystore key (`SyncPassphraseStore`). Switching on verifies it against another phone's change set before anything is written.
  3. Runs on app start, 5 seconds after the last local change, and from "Sinkronkan sekarang"; automatic rounds fail quietly into the Pengaturan card (`SyncController`, `SyncCard`).
  4. Conflicts are automatic: last writer wins per row; a category, stock item or product with the same natural key on two phones is merged through an id alias kept in `sync_meta`, references rewritten; merges and skipped edits become a SYSTEM notice on that phone.
  5. Schema 12: change capture only while `sync_meta.sync_enabled` is set; the old outbox is emptied. Switching on asks for a full snapshot; switching off clears the outbox.
  6. `DriveTokenProvider` is the one place that obtains the Drive token (backup, "Hapus semua data" and sync used three copies).
- **Alternatives considered**: deleting the framework (smallest code, but the owner wants multi-phone use); a shared Drive folder across accounts (needs the wider `drive.file` scope and sharing flows); WorkManager background sync (more battery and permissions for little gain); asking the owner on every conflict (confusing for novices).
- **Still open**: compaction of old change sets (needs published cursors); a real two-phone test with the owner's account.
- **Affected components**: `sync/` (SyncSchema, SyncEngine, SyncCoordinator, SyncController, SyncPassphraseStore), `auth/DriveTokenProvider`, `data/AppDatabase` (`MIGRATION_11_12`), `MankeuApplication`, `MainActivity`, `presentation/` (AppViewModel, MankeuApp, screens/SyncCard, screens/AccountSettingsScreen, guide), strings, help article `data_sync`, privacy policy ID/EN, Data Safety notes, SYNC_ARCHITECTURE and related docs, tests.

### [DEC-023] First Production Release Is 0.1.0, Minified With R8
- **Date**: 2026-10-22
- **Status**: Accepted (owner chose the version in the pre-release grill; R8 is the agent's call). Release build verified on the emulator.
- **Context**: The owner asked for a full pre-release audit ahead of a public production release on Play (until now only the internal testing track, v0.0.4 to v0.0.6). The release build had `isMinifyEnabled = false`; the debug APK is 27 MB.
- **Decision**: `versionName` 0.1.0, `versionCode` 7. Release builds use R8 with `isShrinkResources = true` (unsigned release APK 4.2 MB). The existing keep rules stay; the `androidx.navigation` rule went with the unused dependency.
- **Alternatives considered**: 1.0.0 (owner preferred 0.1.0 while the product is still young); keeping R8 off (rejected: six times larger download for the same app).
- **Verification**: the minified build, signed with the debug key, was installed on the emulator from a clean state: create a business, record without a description, open the three report tabs, Stok and Pusat Bantuan; no crash in the crash buffer.
- **Affected components**: `app/build.gradle.kts`, `app/proguard-rules.pro`, `gradle/libs.versions.toml`, README, PROJECT_GUIDE.

### [DEC-022] What a First-Time Owner Meets: One Form, One Welcome, Plain Words
- **Date**: 2026-10-22
- **Status**: Accepted (owner, pre-release grill after the agent walked the app as a first-time warung owner and as a trained admin). Implemented; walked again on the release build.
- **Context**: From a clean install the walk found: "Tambah Usaha" opened Berkas dan Data (Excel import) instead of the business form; a single-location owner had to create a business and then a "unit"; five "Lihat panduan?" cards appeared before the first record, one covering the + button (a tap started a tour) and the "tersimpan" message; "Catat Pemasukan" preselected "Pendapatan Lain" (alphabetical), so every sale became other income and break-even was wrong; a required description on every repeated record; Proyeksi/Realisasi shown before any business existed; a red negative balance after the first sale and restock because the money already in the drawer had never been recorded; "Laba Bersih" in Laporan for what Beranda calls "Untung / Rugi kas"; the search hint still offered "nama orang" from the removed credit features; import "Batal" buttons that did not cancel.
- **Decision**:
  1. Every empty state that asks for a business or unit opens the Usaha dan Unit sheet; with no business yet the sheet opens straight on the form. A new business starts with unit "Utama" (EN "Main"), selected, and the first business closes the sheet.
  2. One welcome card on Beranda at first launch ("Selamat datang! … Kapan pun butuh bantuan, ketuk tombol ?"), Lihat / Tutup; no offers on other pages or sheets; every tour stays behind ?. Supersedes DEC-018 point 2 (per-page offers, "Nanti", "Jangan tawarkan lagi"). `Tour.HOME` raised to 3.
  3. The entry form preselects the category last used for that direction, else the starting list's order (Penjualan & Jasa, Bahan Baku & Stok).
  4. The description is optional; a blank one becomes the category name (in `EventDraft.toEvent`, so every write path gets it).
  5. The book switch is hidden until a unit exists, and "Proyeksi" is called "Rencana" everywhere (EN "Plan").
  6. Beranda in Realisasi: when cash is negative and no capital is recorded, a card explains and "Catat uang awal" opens money-in with Setoran Modal Pemilik preselected; when cash profit is negative, one line says stock counts as a cost on the day it is paid.
  7. Import: reading can be cancelled for real; saving shows "Menyimpan N baris…" without a cancel (it is one transaction); the preview names the target ("Masuk ke: usaha · unit").
  8. Kept on purpose: the app says "kamu", the user guide says "Anda".
- **Alternatives considered**: two fields on one form (business + unit name); keeping per-page offers but moving the card (the owner judged it intrusive after the walk); keeping the description required.
- **Affected components**: `presentation/` (MankeuApp, AppViewModel, HomeScreen, EntryScreen, ManageScopeScreen, MoreScreen, PlanScreen, StockSection, guide/TourHost, guide/HelpUi, guide/Guides), `data/FinanceRepository`, strings ID/EN, `docs/guide/help_strings.py`, screenshot tests, user guide, docs.

### [DEC-021] The Privacy Policy Has One Source: Markdown in This Repository, Rendered by adsurkasur.my.id
- **Date**: 2026-10-22
- **Status**: Accepted (owner: "biar dari adsurkasur-aura itu bisa langsung diperbarui kalau kita update di mankeu").
- **Context**: The public policy at adsurkasur.my.id/mankeu/privacy-policy was hand-written JSX in the private `adsurkasur-aura` site, separate from `docs/privacy-policy.html` here. The two had drifted (old email, no account deletion, "reset" that did not exist, a dead GitHub Pages "mirror" link). Play Console points at the public page, so it must be the accurate one.
- **Decision**:
  1. `docs/privacy-policy/id.md` and `en.md` are the only source. `docs/privacy-policy.html` is removed.
  2. The aura page fetches both files from `raw.githubusercontent.com/adsurkasur/Mankeu/main/...` (this repository is public) with Next.js ISR (`revalidate` 600 s; first set to 3600 s, shortened the same day after the owner weighed on-demand revalidation), renders them with `marked` (raw HTML escaped) inside the existing frame and ID/EN toggle. A push to `main` is live within an hour without redeploying the site; if GitHub is unreachable the last good copy keeps being served.
  3. The policy text was brought up to date while moving it: cash book and business plan instead of "data keuangan tani" and HPP/margins, no semantic matching, deletion paths per DEC-020, support address adsurkasur.dev@gmail.com (owner, 2026-10-22: not under the Arina name for now), repository link `github.com/adsurkasur/Mankeu`, effective date 22 October 2026.
- **Consequences**: any push to `main` touching these files is public within about 15 minutes, with no review step on the site. `docs/privacy-policy/README.md` states this and how to edit.
- **Alternatives considered**: on-demand revalidation from a GitHub Action with a shared secret (measured with the owner: ~2 minutes instead of ~15, but one secret in two places, an extra endpoint and workflow, a GitHub API call, and a failure that leaves the page stale forever instead of healing on the next cycle; rejected for a page that changes a few times a year); GitHub Pages from this repository (rejected: not the owner's domain, Play Console URL would change); copying the text into aura on every change (rejected: the drift this decision removes); a build-time fetch only (rejected: changes would need a redeploy).
- **Affected components**: `docs/privacy-policy/`, `docs/README.md`, `docs/STORE_LISTING_AND_POLICIES.md`; in `adsurkasur-aura`: `src/app/mankeu/privacy-policy/` (`page.tsx`, `PrivacyPolicyView.tsx`, new `policySource.ts`), `tailwind.config.ts` (typography plugin), `package.json` (`marked`).

### [DEC-020] "Hapus semua data" in Pengaturan, Including Google Drive and the Sign-In Account
- **Date**: 2026-10-22
- **Status**: Accepted (owner asked whether the app can comply with "delete all data"); implemented and tested.
- **Context**: The Play data-safety form and the privacy policy said users can delete all their data in Settings, but no such action existed: records could only be deleted one by one, Drive backups only through Google Drive's own settings, and signing in with Google creates a Firebase Authentication user that nothing could remove.
- **Decision**:
  1. Pengaturan gets a **Hapus semua data** card. A sheet names what goes and the owner types `HAPUS` (`DELETE` in English), exactly and in capitals, before **Hapus semua** is enabled.
  2. On the phone (`FinanceRepository.eraseAllData`): every table in `AppDatabase.DATA_TABLES` emptied in one transaction with change capture off, then `sync_outbox` and `sync_meta` cleared and a new sync device id created, so nothing of the old data can be pushed later. The encrypted recovery copy is deleted and the local display name cleared. Theme, language and tour preferences stay (device settings, not user data).
  3. When signed in, a checkbox (on by default) also deletes **every** file in the app's Drive `appDataFolder` (backups and sync change sets, `GoogleDriveBackupClient.deleteAllAppData`), deletes the Firebase user (`FirebaseAuthManager.deleteAccount`), signs out, and revokes the app's Google grant. The `drive.appdata` scope cannot reach any other file.
  4. Order: Drive first. If it fails, nothing on the phone has been deleted and the owner can retry. If Firebase refuses to delete the user ("requires recent login"), the data is still deleted, the user is signed out, and the message says to sign in again and repeat.
  5. The privacy policy (section 7) describes the in-app path, the out-of-app paths (clear app storage, Drive "Delete hidden app data") and an email request, and serves as the account-deletion URL in Play Console.
- **Alternatives considered**: separate buttons for local and Drive deletion (rejected: one place to answer "delete everything" is what the policy promises; the checkbox keeps the choice); a second "Ya" confirmation instead of typing (rejected: a thumb taps through it); also resetting theme and tours (rejected: not personal data).
- **Affected components**: `data/FinanceRepository`, `backup/EncryptedBackupManager`, `backup/cloud/GoogleDriveBackupClient`, `auth/FirebaseAuthManager`, `presentation/AppViewModel`, `MankeuApp`, `screens/AccountSettingsScreen`, strings ID/EN, `docs/privacy-policy.html`, store listing and Play Console guides, user guide 9.6, tests (`EraseAllDataTest`, `GoogleDriveBackupClientTest`).

### [DEC-019] Ubah and Hapus Replace "Balik Transaksi"; Reversal Removed Entirely (Schema 11)
- **Date**: 2026-10-22
- **Status**: Accepted (owner: "hapus aja keseluruhan pembalikan itu karena memang belum perlu fiturnya"). Implemented; unit, instrumented and screenshot runs green.
- **Context**: A wrong record could only be reversed (an inverse journal kept beside the original, shown struck through with a DIBALIK badge) and then entered again, or hard-deleted. For small-business owners this was accounting ceremony: two extra rows per typo, a badge to explain, and no way to simply fix an amount. Nobody relies on an unchanged history yet (owner); the reversal design came from D-042/D-077, when credit, obligations and settlements still existed (removed by DEC-011).
- **Decision**:
  1. Every record card has **Ubah** (pencil) and **Hapus** (bin). Ubah opens the entry form filled in; saving replaces the record in one transaction: same id, import batch and creation time, journal and postings rebuilt by `LedgerPolicy.journalFor` (`FinanceRepository.updateEvent`, validated like recording).
  2. Reversal is removed entirely: `FinancialEventType.REVERSAL`, `RecordStatus`, `LedgerPolicy.reversalFor`, `reverseEvent`, the DIBALIK badge/strike-through, their strings, and the reversal filters in queries and exports.
  3. Schema 11: `ReversalCleanup` deletes every reversal row and the original it undid, with journals, postings and provenance, and leaves a SYSTEM notice ("N catatan yang dibalik dihapus"). Each pair nets to zero, so cash and every report are unchanged. Then `financial_events` drops `status/reversesEventId/reversedByEventId` and `journal_entries` drops `reversalOfJournalId`; sync triggers are recreated. A backup older than schema 11 gets the same cleanup on restore (pair ids found in the snapshot, since the columns are gone).
  4. Undoing an import (**Batalkan impor**) deletes the batch's events, edited ones included, instead of reversing them; plan lines are still archived, products/stock removed, the period cleared if unchanged. The batch row stays as history; its stored state keeps the spelling `REVERSED` and is shown as "dibatalkan".
- **Alternatives considered**: keeping reversal only for import undo (rejected by owner: no need yet, and it kept every reversal code path alive); keeping old pairs with a badge (rejected: a concept the app no longer has); edit as delete + insert under a new id (rejected: breaks the import-batch link and the sync row identity).
- **Supersedes**: the reversal half of D-042, D-077's reversal rules, D-086's reversal colours. D-076 (re-import after undo) still holds.
- **Affected components**: `domain/` (FinanceModels, LedgerPolicy, MonthlyCashFlow), `data/` (Entities, FinanceDao, FinanceRepository, AppDatabase `MIGRATION_10_11`, new `ReversalCleanup`, StrictCashCleanup), `backup/EncryptedBackupManager`, exporters, `presentation/` (EventCard, EntryScreen, MoreScreen, HomeScreen, AppViewModel, BusinessWords, guide), strings ID/EN, help text (`docs/guide/help_strings.py`; tours Catatan and Berkas & Data raised to version 3), tests, user guide 6.7/9.3/11/12/13.

### [DEC-018] Offered, Versioned Page Tours and an In-App Help Center with "Show Me"
- **Date**: 2026-10-21
- **Status**: Accepted (owner, grill Q1–Q17); implemented and tested on the emulator.
- **Context**: The tours described removed mechanics (Riwayat tab, "Belum Lunas" credit filter, "Ubah Asumsi" calculator), Stok and Rencana Usaha had none, and there was no help beyond replaying a tour. Owners range widely in tech literacy; help must be thorough without getting in the way.
- **Decision**:
  1. Page tours stay per page (Beranda, Catatan, form catat, Rencana Usaha, Stok, Laporan, Berkas & Data, Usaha/Unit, Pengaturan), with one or two everyday sentences per step and "Pelajari lebih lanjut" to the matching article.
  2. A tour is **offered**, never started on its own: a small card "Lihat panduan (N langkah)" with Lihat / Nanti (until next launch) / Jangan tawarkan lagi; Pengaturan has the switch and "Ulangi semua panduan".
  3. Each tour has a version (`Tour.version`); the seen version is stored per tour, old boolean flags count as version 1. Raising a version re-offers only that tour.
  4. The ? button opens a sheet: replay this page's tour, articles about this page, open Pusat Bantuan (`Overlay.HELP`): task-first articles grouped Mulai / Mencatat / Merencanakan / Stok / Laporan / Data / Kenapa…?, local search, numbered steps, a screenshot, and "Tunjukkan di aplikasi" which opens the right page, book mode or overlay and highlights the element with the tour spotlight. Without an usaha/unit it opens Usaha dan Unit and says why. Empty states link "Pelajari caranya".
  5. Text ID+EN from one source (`docs/guide/help_strings.py` → GUIDE block in strings.xml). Screenshots: Indonesian, light theme, fictional data, generated by `HelpScreenshotTest` through the same "Tunjukkan" path (`scripts/capture_help_screenshots.ps1`), 540 px WebP in `res/drawable-nodpi` (kept from shrinking by `res/raw/keep.xml`). `GuidesTest` fails when an article's screenshot is missing.
  6. Spotlight targets in lazy lists: the page registers its `LazyListState`; a step whose target is not composed scrolls the page until it is. Target bounds are dropped when the target leaves composition. A target on a non-default tab is not used (the BEP status article points at the same card on Beranda).
- **Alternatives considered**: auto-starting tours with Skip (rejected by owner as intrusive); live component previews instead of screenshots (more code, kept for later); per-article bespoke navigation code (rejected: one `ShowSpec` per article covers every case).
- **Affected components**: `presentation/guide/` (new), `components/SpotlightTour.kt`, `AppPreferences`, `MankeuApp`, screens (targets, list state, empty states), `AccountSettingsScreen`, strings ID/EN, `res/drawable-nodpi/help_*.webp`, tests.

### [DEC-017] Seasonal Products, Per-Unit Stock and Reversible Plan Period (Schema 10)
- **Date**: 2026-10-21
- **Status**: Accepted (agent; the owner delegated technical decisions and asked for real-flow tests). Implemented and verified on the emulator (`docs/audit/2026-10-21_UJI_SCHEMA10.md`).
- **Context**: Open items 1–5 of the cross-business test (`docs/audit/2026-10-21_UJI_ALUR_LINTAS_USAHA.md`). A chilli harvested in month 3 was planned as selling from month 1, so capital need was understated; reversing an import left the plan period it had filled in; stock belonged to the business, so one branch's stock appeared and was exported in every unit; the selection was forgotten on restart; import counts included skipped rows.
- **Decision**:
  1. `products.sellFromMonth` (1 = first plan month). A product sells in s = n − start + 1 of the n plan months. The cash schedule uses the real months, so capital need sees the waiting months. "Per month" revenue, cost, profit and BEP rupiah are averages over the period (weight target × s), so profit/month × n = period profit. Unit BEP per product is per **selling** month: FC × target × n ÷ Σ(target × s × CM). With every product selling from month 1 the formulas are exactly the previous ones. A product starting after the period sells nothing and has no BEP. Screens, PDF and Excel say so when a plan is seasonal.
  2. Template v4 adds the optional column "Mulai Dijual (bulan ke-)" on Produk. Optional columns (`MankeuTemplate.OPTIONAL`) may be absent (v3 files still import) but, when present, must carry the exact header. This is the only relaxation of DEC-012's exact-header rule.
  3. An import batch records the period it filled in (`appliedStart/EndEpochDay`); reversal clears the unit's period only if it is still exactly that one.
  4. `stock_items.projectId`: a unit sees its own items plus shared ones (NULL). New items default to the selected unit; "Semua unit" makes them shared. Names are unique within what one unit can see. Import adds stock to the selected unit (DEC-012 bulk entry). Existing stock stays shared on upgrade. A unit holding its own stock is archived, never deleted, so the stock cannot be orphaned. Partly supersedes DEC-010 ("stock belongs to the business").
  5. `import_batches.incomingRupiah` so the batch shows money in and out separately; batch count, result message and preview button all count only rows actually added.
  6. The selected business and unit are kept in SharedPreferences (device UI state, not accounting data) and validated on start.
- **Alternatives considered**: per-product monthly target table (rejected: more input than a start month; seasons with gaps can be modelled as one-off lines until asked for); guessing the branch of existing stock from import batches (rejected: wrong for hand-entered items); requiring the new template column (rejected: breaks every v3 file the owner already has).
- **Affected components**: `domain/BusinessPlan.kt`, `domain/StockManagement.kt`, `data/` (entities, DAO, `AppDatabase.MIGRATION_9_10`, `FinanceRepository`), importer/exporters (template v4, PDF), `presentation/` (PlanScreen, StockSection, PlanCards, MoreScreen, AppViewModel, AppPreferences, MankeuApp), `MainActivity`.

### [DEC-016] Break-Even Base, Capital Need and Plan-vs-Actual Basis
- **Date**: 2026-10-21
- **Status**: Accepted (implementation, found by cross-business simulations).
- **Context**: Simulations of a farm, laundry, shop and tractor rental showed three definitional gaps: variable costs outside recipes were in profit but not in break-even (profit was negative at "BEP"); capital need was netted against planned capital, so planning capital hid the need; and Realisasi vs Target compared a 12-month plan total with one month of actuals.
- **Decision**: (1) Break-even base = fixed cost + variable costs not in any recipe − other income; profit is exactly zero there. (2) Capital need = deepest cumulative deficit of operations and investment before capital; planned capital and the remaining shortfall are shown next to it. (3) Plan-vs-actual compares averages per month (plan months vs recorded actual months), on a cash basis; the RAB total row is removed. (4) Mix BEP uses one exact division, FC × target × P ÷ Σ(target × CM). (5) The plan period travels in the template (`Petunjuk` row "Periode rencana") and fills a unit that has none.
- **Alternatives considered**: allocating non-recipe variable costs to units (rejected: needs an allocation key the owner never gave); comparing totals over the overlapping months only (rejected: plans are not split by calendar month yet).
- **Affected components**: `domain/BusinessPlan.kt`, `PlanCards.kt`, `ReportsScreen.kt`, exporters, importer, `FinanceRepository.commitImport`, template v3 guide sheet.

### [DEC-015] Sync Triggers Cover Only Tables That Exist at Migration Time
- **Date**: 2026-10-21
- **Status**: Accepted (implementation rule, found by `MigrationTest`).
- **Context**: `MIGRATION_7_8` calls `SyncSchema.createTriggers`, which walked today's `AppDatabase.DATA_TABLES`. Schema 9 added `products`, so a device upgrading 7→9 in one go crashed in the 7→8 step creating a trigger on a table that did not exist yet.
- **Decision**: `createTriggers` creates triggers only for `DATA_TABLES` present in `sqlite_master`. Every migration that adds or rebuilds a data table calls it again; `MIGRATION_8_9` calls it before converting legacy rows so they reach `sync_outbox`.
- **Alternatives considered**: freezing a per-schema table list inside each old migration (rejected: one more list to keep in step, and the filter fixes every caller at once).
- **Affected components**: `sync/SyncSchema.kt`, `AppDatabase.MIGRATION_8_9`, `docs/SYNC_ARCHITECTURE.md`, `docs/DATABASE_MIGRATIONS.md`.

### [DEC-014] Business Plan with Products, Recipes and Itemised Fixed/Variable Costs Drives BEP
- **Date**: 2026-10-20
- **Status**: Accepted (owner, brainstorm); design in `docs/design/2026-10-20_RENCANA_USAHA_DAN_BEP.md`. Implemented 2026-10-21 (R-1…R-5; R-6 except a hands-on PDF check), schema 9.
- **Context**: The BEP calculator took four typed numbers that were disconnected from the RAB and transactions, so diverse businesses (several products, many cost items) could not be modelled. "Saldo kas awal" and "Modal sendiri" duplicated recordable owner-capital transactions. The lecturer's own benchmark is itemised.
- **Decision** (owner answers B-1…B-10): cost nature is FIXED/VARIABLE per category with a per-line override; multi-product with sales mix; product cards with per-unit variable-cost recipes (with yield); fixed costs entered monthly and recurring; assets enter BEP as straight-line depreciation; opening cash and owner capital leave the calculator (recorded or planned as Setoran Modal; capital need is computed from the deepest cumulative deficit); realisation BEP uses recipe VC plus a variance against actual variable spend; product and quantity are optional on sales entries; recipes do not consume stock yet; all plan inputs live on one "Rencana Usaha" page in Catatan (Proyeksi mode), while Laporan only shows results with a lecturer-format breakdown.
- **Alternatives considered**: per-category-only or per-line-only cost nature; single reference product; per-unit RAB lines tagged with a product; actual-spend VC for realisation BEP; mandatory product on sales; excluding assets (benchmark style). Rejected by the owner.
- **Consequences**: schema 9 (products, product_cost_components, cost-nature/recurrence/useful-life/productId columns, scenario_assumptions removed with data conversion); template sheets change (Produk, Resep Produk replace Parameter BEP); supersedes fix-plan F-06 and F-11.

### [DEC-013] Multi-Device Sync Framework over Google Drive (End-to-End Encrypted)
- **Date**: 2026-10-20
- **Status**: Accepted (owner); framework implemented and tested, not wired to UI or scheduler.
- **Context**: The owner asked for sync infrastructure that is "framework-ready" without shipping the feature. The earlier design (`CLOUD_SYNC_AND_AUTH.md`) deliberately limited Drive to snapshot backups. The owner chose multi-device sync, with data on Drive encrypted by the user's passphrase.
- **Decision**:
  1. Change capture by SQLite triggers on every data table into `sync_outbox`, silenced by a `sync_meta.applying_remote` flag while applying remote changes or restoring. Created in `MIGRATION_7_8` and in a Room `onCreate` callback.
  2. A change set is a `PortableBackup` (existing codec) with `_op`/`_changedAt` columns and a `_sync` header, encrypted with the existing `PasswordBackupCipher`. No new format, no new crypto.
  3. Row-level last-writer-wins on `changedAt`; UPDATE-then-INSERT on apply (never `INSERT OR REPLACE`, which would cascade-delete journals); parents first for upserts, children first for deletes; constraint-rejected rows are counted, not fatal.
  4. Transport is an interface with a Drive `appDataFolder` implementation (`appProperties.kind=sync`). Backup listing and retention ignore sync files.
  5. Restores and the schema-8 migration set `requires_full_snapshot`; the next push sends every row.
- **Alternatives considered**: Per-row `updatedAt`/tombstone columns on every table (rejected: touches every entity and every write path; triggers capture all paths for free). A bespoke JSON change format (rejected: the backup codec already handles every column type and is fuzz-hardened). Server-side merge (rejected: local-first, no app-owned server).
- **Open (owner)**: passphrase storage, sync trigger, rejected-row merging, compaction, clock skew. Listed in `docs/SYNC_ARCHITECTURE.md`.
- **Affected components**: `sync/` (new), `AppDatabase` (schema 8, `DATA_TABLES`), `EncryptedBackupManager.restore`, `GoogleDriveBackupClient`, `CLOUD_SYNC_AND_AUTH.md` (superseded section).

### [DEC-012] Single Mankeu-Owned Excel Template for Import and Export
- **Date**: 2026-10-20
- **Status**: Accepted (owner) — implementation planned as F-01 in `docs/audit/2026-10-20_RENCANA_PERBAIKAN.md`.
- **Context**: The importer supports three shapes: Mankeu export, a five-view reference workbook with deterministic enrichment, and generic sheets via fuzzy semantic matching. The blank template (`MsmeTemplateExporter`) differs from the export file. This is the main source of non-cash rows (A-02), wrong business identity (A-09) and roughly 1,200 lines of guessing logic.
- **Decision** (owner answers K-6…K-13):
  1. Mankeu provides the template; blank template = export format (one format, lossless round trip).
  2. Non-template files are rejected with the exact missing/changed sheets or columns and a download-template action; no guessing.
  3. Support for the legacy reference workbook and automatic enrichment is removed; the verification workbook is regenerated in template format.
  4. Import is bulk entry into the selected business unit; backups (.aabk) remain the way to move data.
  5. Sheets: Transaksi (cash-book columns Tanggal · Keterangan · Kategori · Pemasukan · Pengeluaran), Rencana Anggaran, Parameter BEP, Stok Barang (+ Petunjuk, Kategori reference).
  6. Unknown categories are created as custom categories and listed in the preview.
  7. Identical files may be re-imported, with a duplicate warning (replaces the current hard refusal).
- **Supersedes**: the import/enrichment invariants previously in `AGENTS.md`; `docs/REFERENCE_WORKBOOK_CONTRACT.md`, `docs/IMPORT_RECONCILIATION_AND_NOTIFICATIONS.md` and `docs/SEMANTIC_MATCHING.md` (marked superseded).
- **Alternatives considered**: two formats (simple template + full export); best-effort reading of arbitrary workbooks; keeping the reference workbook as a one-shot converter; using import for full data migration. All rejected by the owner.
- **Affected components**: `FinanceWorkbookImporter`, `ImportModels`, `SemanticMatcher`, `CategoryClassifier`, `FinanceWorkbookExporter`, `MsmeTemplateExporter`, `FinanceRepository.commitImport`, `AppViewModel.commitImport`, import UI, importer tests, verification workbook script.

### [DEC-011] Post-Audit Product Decisions: Strict Cash, Category-Driven Types, Stock-Cash Link, RAB Editor, Basic Categories
- **Date**: 2026-10-20
- **Status**: Accepted (owner) — implementation planned in `docs/audit/2026-10-20_RENCANA_PERBAIKAN.md`, not yet started.
- **Context**: The business UI/UX + system audit (`docs/audit/2026-10-20_AUDIT_UIUX_BISNIS_DAN_SISTEM.md`) found that (a) the importer and ledger still carry credit/loan/interest types and live data contains them, (b) owner capital, drawings and asset purchases have no input path, (c) stock and cash are recorded twice, (d) the RAB has no editor so Proyeksi is import-only, (e) defaults plus imports produce 23 overlapping categories.
- **Decision** (owner answers, 2026-10-20):
  1. **K-1 Strict cash**: remove every loan, debt/receivable, instalment and interest concept from code, schema, UI and importer. Non-cash workbook rows are ignored, with a persistent notice. If a user deliberately records something like a loan as a plain "Uang masuk" under a custom category, the app leaves it alone.
  2. **K-2 Category-driven types**: the form keeps two buttons; the category role (Pemasukan, Pengeluaran, Setoran modal, Ambil pribadi, Beli aset) decides `CASH_INCOME`, `CASH_EXPENSE`, `OWNER_CAPITAL`, `OWNER_DRAWING`, `ASSET_PURCHASE_CASH`.
  3. **K-3 Optional stock–cash link**: stock-in can also post the cash expense, and expense/income entries can also move stock, in one transaction. Partly supersedes DEC-010 item 4.
  4. **K-4 RAB editor** in Proyeksi mode, reusing the existing repository functions.
  5. **K-5 Basic categories only** (11 defaults); anything specific goes through the existing custom-category feature. Imports match existing categories before creating new ones.
- **Alternatives considered**: converting credit/loan rows to cash equivalents, or restoring a minimal debt ledger (both rejected by the owner in favour of strict cash). Explicit "Jenis lain" chooser in the form (rejected for category-driven mapping). Keeping stock separate, or Proyeksi as BEP parameters only (rejected).
- **Affected components**: importer, `FinanceModels`, `LedgerPolicy`, report calculators, Room schema 8 migration, `EntryScreen`, category template/manager, `StockSection`, new RAB editor, exporters, PDF.

### [DEC-010] Stok Tab (4th Destination) & Pre-Stock Backup Compatibility
- **Date**: 2026-10-20
- **Status**: Accepted & Implemented
- **Context**:
  1. `StockManagement.kt` (entities, DAO, use cases) shipped in schema 6 with no UI, so the lecturer-required minimal inventory (item master, current stock, low-stock alert, stock in/out/opname) was unreachable.
  2. Backup validation required every table in `TABLES`, including `stock_items`/`stock_movements`, so every backup from v0.0.4–v0.0.6 (schemas 3–5) was refused despite `OLDEST_RESTORABLE_SCHEMA = 3`.
  3. Obligation stubs (`ObligationView`, `obligations()`, `settleObligation`, `onSettle`) survived the pure-cash migration as dead code.
- **Decision**:
  1. Stock is per business (not per book). `FinanceRepository.stockItems(businessId)` is a live Flow; `AppUiState.stockItems` replaces the dead `obligations` slot. The summary is derived in memory with `StockCalculation.summarize` rather than a one-shot query, so the card updates on every movement.
  2. Stock gets its own bottom-nav destination `Destination.STOCK` ("Stok"), so the bar is now Beranda · Catatan · Stok · Laporan. This **supersedes the "exactly 3 tabs" rule of DEC-008** at the owner's request (2026-10-20: stock management needs its own page). `StockScreen` shows the summary card, "Tambah Barang", and item cards; tapping an item opens a `MankeuSheet` with Masuk / Keluar / Opname. Beranda keeps a compact `StockCard` whose "Kelola Stok" button navigates to the tab. The record speed dial shows only on Beranda and Catatan. No spotlight tour for Stok yet.
  3. `createStockItem` and `recordStockMovement` run inside one Room transaction each (movement insert + level update can no longer half-apply). Opname may record a count of zero; in/out movements must be positive.
  4. Stock movements are inventory-only: they do not post journal entries. Cash for purchases/sales is still recorded as a cash transaction, keeping the pure-cash ledger the single source of money.
  5. Backups older than schema 6 may omit the stock tables (they restore empty); from schema 6 they are required.
  6. Assumption-entity → `AnalysisAssumptions` mapping extracted to `ScenarioAssumptionEntity?.toAnalysisAssumptions()` (was copied in 3 places, now 4 callers including the PDF).
- **Alternatives considered**: Auto-posting a cash event per stock movement (rejected: double-entry of money for UMKM users, and a stock count is not a cash flow). Sheets launched only from a Beranda card (first implementation; replaced by the tab because the owner wanted stock as a page of its own).
- **Affected components**: `StockManagement.kt`, `FinanceRepository.kt`, `AppViewModel.kt`, `HomeScreen.kt`, new `StockSection.kt` (`StockScreen`), `MankeuApp.kt` (`Destination.STOCK`), `EncryptedBackupManager.kt`, `Entities.kt`, exporters, `strings.xml` (id/en).

### [DEC-009] Dual BEP Metrics (Unit & Rupiah) & Interactive BEP Calculator Architecture
- **Date**: 2026-10-19
- **Status**: Accepted & Implemented
- **Context**: 
  1. `HomeScreen` retained recent transaction cards which duplicated the newly consolidated transaction ledger in `EntryScreen` (Catatan). Users felt having transaction cards in both Beranda and Catatan created visual clutter and redundancy.
  2. In `FeasibilityCard.kt` and `ReportsScreen.kt`, break-even analysis was previously hidden unless a user entered an explicit `targetQuantity > 0`. If a business owner provided unit price, unit variable cost, and fixed cost, but omitted the sales volume target, the BEP calculation failed to render and showed an error prompt (`feasibility_bep_missing`).
  3. BEP nominal revenue (omzet titik impas dalam rupiah) was never displayed on `FeasibilityCard`, showing only volume units or leaving users guessing how much sales revenue is required to cover costs.
  4. The assumptions dialog was titled generically ("Asumsi & Parameter Analisis") without live feedback, forcing users to guess how their price/cost changes impacted their break-even point until after saving.
- **Decision**:
  1. **Purge Recent Records from Beranda**: Remove `home_recent` block from `HomeScreen.kt`. Beranda is now dedicated entirely to the high-level cash pulse, net cash flow status, and category cost distribution.
  2. **Decouple BEP Display from Sales Target**: Render break-even metrics as long as $P > VC$ and $FC > 0$ (`breakEvenQuantity != null && breakEvenQuantity > 0`), independent of whether `targetQuantity` is specified.
  3. **Present Explicit Dual BEP (Unit & Rupiah)**: Display **BEP Volume (Unit)** (e.g. `1.363 unit`) alongside **BEP Nilai (Uang / Nominal Rupiah)** (e.g. `Rp136.306.815`) in dedicated side-by-side metric tiles. When a sales target is present, show a visual progress bar comparing target volume against BEP volume.
  4. **Dedicated Interactive BEP Calculator Dialog**:
     - Renamed Tab 2 in `ReportsScreen.kt` to **"Kelayakan & BEP"**.
     - Renamed action button to `[ 🧮 Kalkulator & Parameter BEP ]`.
     - Embedded a **Live Calculation Preview Card** at the top of the dialog recalculating and displaying BEP Unit, BEP Rupiah, and Contribution Margin % in real time as values change.
     - Separated fields into `1. Parameter Utama BEP (Titik Impas)` and `2. Kas & Modal Usaha (Opsional)`.
- **Consequences**:
  - Complete elimination of record duplication between Beranda and Catatan.
  - Zero ambiguity for business owners seeking break-even points: both unit volume and rupiah turnover are immediately visible.
  - Real-time simulation in the dialog provides instant feedback during business planning.
  - 100% test coverage for BEP edge cases (zero/negative margin, missing target volume, fallback fixed costs).

### [DEC-008] UI/UX Redundancy Elimination & 3-Tab Consolidation
- **Date**: 2026-10-19
- **Status**: Accepted & Implemented
- **Context**: Comprehensive user testing revealed serious navigational and visual redundancies:
  1. `HomeScreen` and `ReportsScreen` rendered identical 4 summary metric cards (Operating Cash Flow, Net Profit, Operating Income, Operating Expense), causing `ReportsScreen` to feel like an uninspired duplicate of `HomeScreen`.
  2. `EntryScreen` and `LedgerScreen` competed directly: `EntryScreen` had huge static entry buttons alongside a small 5-item recent list, while `LedgerScreen` was a separate tab for the full list with search/filter, and `RecordSpeedDial` (FAB +) was ALSO floating on every screen.
  3. `EntryScreen` bottom nav icon was `+` (Icons.Default.Add), colliding visually and conceptually with the persistent FAB `+`.
  4. `EntryScreen` contained an expandable "Jenis lain" dropdown (capital, drawings, asset) which contradicted the pure cash-only mental model ("uang masuk ya uang masuk, uang keluar ya uang keluar").
  5. The huge buttons for "Uang Masuk" and "Uang Keluar" took up 50% of the screen on `EntryScreen`, making the entry tab redundant with the FAB (+).
- **Decision**:
  1. **Consolidate Navigation to 3 Clean Tabs**: Drop `Destination.LEDGER` entirely. Bottom navigation now consists of:
     - `Destination.HOME` (Beranda - Cash pulse & operational overview)
     - `Destination.ENTRY` (Catatan - Icon: `Icons.AutoMirrored.Filled.ReceiptLong`, complete searchable & filterable ledger with empty state and undo/delete actions)
     - `Destination.REPORTS` (Laporan - Formal financial statements: Income Statement, Cash Flow, Monthly Trend, Feasibility & Variance analysis)
  2. **Eradicate Redundant Cards on Laporan**: Remove `SimpleMetricGrid` from `FinancialsSection` in `ReportsScreen.kt`. Laporan immediately presents structured, formal financial statements without re-rendering the 4 cards from Beranda.
  3. **Streamline Catatan & Purge Static Entry Buttons**: Remove the giant buttons and "Jenis lain" dropdown from `EntryScreen.kt`. The page is now a dedicated, responsive transaction history (with search, direction chips, and empty card CTA).
  4. **Unify Entry via FAB (+) & Bottom Sheet**: All new transactions are initiated via `RecordSpeedDial` (FAB +) or the `[Catat Sekarang]` CTA on empty state. The `ModalBottomSheet` includes a `SingleChoiceSegmentedButtonRow` between `Uang Masuk` and `Uang Keluar` at the top of the form for effortless direction switching.
- **Consequences**: Navigational clutter eliminated; screen space maximized; user flows for both recording (via FAB) and browsing (via Catatan) are clear and non-duplicative; all unit tests pass 100%.

### [DEC-007] Intuitive UX Alignment & Dual Simulation Feasibility Calibration
- **Date**: 2026-10-18
- **Status**: Accepted & Implemented
- **Context**: User testing by academic advisor surfaced key intuitive design flaws:
  1. Top hero cash balance card on `HomeScreen` was tapped by users expecting detailed cash flow breakdown, but was non-interactive.
  2. `EntryScreen` lacked recent transaction history directly beneath entry buttons, leaving users uncertain if transactions had successfully posted.
  3. Cost composition chart in `HomeScreen` was constrained to rigid presets rather than representing actual customized operational cost categories.
  4. Feasibility analysis in `FeasibilityCard.kt` evaluated B/C Ratio using an R/C threshold ($> 1.0$), erroneously marking profitable micro-businesses (e.g. Simulation 1 CVP benchmark with B/C 0.273) as "TIDAK LAYAK", while also ignoring projection transactions when volume/price assumptions were absent.
  5. `LedgerScreen` retained a dead "UNPAID" filter from the retired obligations schema, and `SharedComponents.kt` used a `Redo` icon for reversing transactions instead of `Undo`.
- **Decision**:
  1. Make `HeroCard` clickable, directly navigating to `Destination.REPORTS` with `"Rincian Arus Kas →"` visual affordance.
  2. Embed recent transactions directly inside `EntryScreen`'s `LazyColumn` below kind buttons, rendering the last 5 transactions with full reversal/deletion actions and a shortcut to full history (`Destination.LEDGER`).
  3. Introduce inline on-the-fly custom category creation directly in `EntryScreen` via `ChoiceMenu` (`"+ Tambah Kategori Baru..."`) and `viewModel.createCategory`, dynamically enriching the `ExpenseDistributionCard` donut chart with exact user-defined cost slices.
  4. Decouple R/C Ratio ($TR / TC$, threshold $\ge 1.00$) from B/C Ratio ($Net Profit / TC$, threshold $\ge 0.00$) in `FeasibilityCard.kt`, and implement automatic fallback in `BusinessAnalysis.kt` to calculate feasibility from recorded projection transactions (`summary.operatingIncomeRupiah`) when volume and price are omitted.
  5. Purge the dead "UNPAID" filter from `LedgerScreen.kt`, and switch reversal icon to `Icons.AutoMirrored.Filled.Undo` in `SharedComponents.kt`.
  6. Calibrate and verify against both real simulations:
     - **Simulation 1 (CVP Micro MSME Benchmark)**: Kedai Kopi Berkah ($P=10.000$, $VC=5.000$, $FC=2.000.000$, $Q=700 \to BEP=400$ units, $R/C=1.273 \ge 1.0$, $B/C=0.273 \ge 0.0 \to$ LAYAK).
     - **Simulation 2 (Sambal Producer Verification Workbook)**: 45 RAB budget lines, 56 transactions, Plan $R/C=1.308$, Actual $R/C=1.117 \to$ LAYAK.
- **Consequences**: User experience is seamless and intuitive; financial feasibility analysis correctly passes both CVP and workbook-based business models; all 65+ unit tests pass.

### [DEC-006] Pure Cash-Only Architecture (Retirement of Obligations & Settlements)
- **Date**: 2026-10-18
- **Status**: Accepted & Implemented
- **Context**: User confirmed explicit requirement to completely eradicate all debt, loan, interest, installment, and credit/obligation concepts ("aku mau hapus utang bunga dan sebagainya sama sekali"). In the micro-MSME target domain, managing accounts receivable/payable, credit terms, due dates, and partial settlements created extreme overengineering and confusion for simple cash-based business operators.
- **Decision**: 
  1. Drop Room database tables `obligations` and `settlements` entirely via non-destructive `MIGRATION_6_7`. Bump database version to 7.
  2. Remove `ObligationEntity`, `SettlementEntity`, and all DAO methods querying obligations and settlements.
  3. Simplify `EntryScreen.kt` to only 5 pure cash transaction types: `CASH_INCOME`, `CASH_EXPENSE`, `OWNER_CAPITAL`, `OWNER_DRAWING`, and `ASSET_PURCHASE_CASH`.
  4. Realise `HomeScreen.kt` and `ReportsScreen.kt` strictly around 4 pure cash metrics: Operating Cash Flow, Net Profit, Cash Income, Cash Expense. Remove due date reminder cards and debt settlement dialogs.
  5. Remove obligations export from PDF and XLSX workbooks, updating `EncryptedBackupManager` table lists.
- **Consequences**: Radically reduced codebase complexity, zero debt overhead, zero risk of foreign key lock contention from cascading settlements, and a 100% intuitive pure-cash accounting system tailored for grassroots MSMEs. All unit test suites pass 100%.

### [DEC-005] Room Database Schema 6 and Migration 5->6 for Stock & CVP Assumptions
- **Date**: 2026-10-18
- **Status**: Accepted & Implemented
- **Context**: Removal of loan/interest columns and introduction of inventory management required a database schema update with zero data loss on existing user devices.
- **Decision**: Bump Room database version to 6. Implement non-destructive `MIGRATION_5_6`: rebuild `scenario_assumptions` preserving all existing values while replacing debt fields with `fixedCostRupiah` and `variableCostPerUnitRupiah`, and create `stock_items` and `stock_movements` tables with foreign keys and cascade delete. Expose `StockDao` in `AppDatabase` and `FinanceRepository`.
- **Consequences**: Safe forward migration for existing app installs with full relational integrity and compile-time schema verification.

### [DEC-004] Architectural Design for Minimal Stock Management
- **Date**: 2026-10-18
- **Status**: Accepted & Implemented
- **Context**: Academic supervisor and UMKM users require lightweight stock tracking without enterprise ERP complexity. Room DB v5 had zero inventory tables.
- **Decision**: Define `StockItemEntity` (master barang with base price in exact integer rupiah, current stock, low stock alert threshold) and `StockMovementEntity` (immutable mutation ledger: IN, OUT, and ADJUSTMENT for stock opname). Encapsulate operations in lightweight domain use cases (`RecordStockMovementUseCase`, `GetStockSummaryUseCase`).
- **Consequences**: Lightweight inventory tracking with O(1) balance reads, atomic mutation history, and zero external dependencies.

### [DEC-003] Realignment of CVP (Break-Even Point) and Ratio Metrics
- **Date**: 2026-10-18
- **Status**: Accepted
- **Context**: The existing calculation used an oversimplified formula `BEP = totalCost / price` and misnamed Revenue-to-Cost ratio ($TR / TC$) as `benefitCostRatio`. In formal managerial accounting, BEP requires separation into Fixed Cost ($FC$) and Variable Cost per Unit ($VC$).
- **Decision**: Implement standard CVP formulas: Unit Contribution Margin ($CM = P - VC$), Contribution Margin Ratio ($CMR = CM / P$), $BEP_{unit} = FC / CM$, $BEP_{rupiah} = FC / CMR$. Distinguish $R/C\ Ratio$ ($TR / TC$, benchmark $> 1.0$) from $B/C\ Ratio$ ($NetProfit / TC$, benchmark $> 0.0$).
- **Consequences**: Formula verified against real micro-business benchmark (Kedai Kopi Berkah: P=10.000, VC=5.000, FC=2.000.000 yielding exact BEP 400 units). Full backward compatibility preserved for legacy workbook imports.

### [DEC-002] Deprecation and Removal of Loan and Interest Calculations in Micro-MSME Domain
- **Date**: 2026-10-18
- **Status**: Accepted & Implemented
- **Context**: `AnalysisAssumptions` and `scenario_assumptions` contained `loanAmountRupiah` and `interestRateBasisPoints`, artificially adding interest expense to production total cost. This contradicts micro-MSME cash-flow realities and adds unneeded complexity.
- **Decision**: Deprecate loan and interest properties in `AnalysisAssumptions` and domain calculators. Establish a clean deprecation and migration roadmap (Room Migration 5 to 6) to remove loan plan fields from data, export/import, and presentation layers.
- **Consequences**: Cleaner domain model focused on operational viability and self-sustaining working capital.

### [DEC-001] Adoption of Modular Logging Protocol
- **Date**: 2026-09-16
- **Status**: Accepted
- **Context**: Standardizing change tracking, observability, and auditability across all managed projects for AI agents and human contributors.
- **Decision**: Mandate `logs/ACTIVITY_LOG.md`, `logs/DECISION_LOG.md`, and `logs/CHANGELOG.md` updates across all repositories.
- **Consequences**: Consistent history, reduced context loss during multi-agent handoffs.
