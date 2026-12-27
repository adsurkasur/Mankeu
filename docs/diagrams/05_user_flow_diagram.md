# User Flow Diagram - Mankeu

Alur navigasi sesuai `MankeuApp` pada Room **schema 15**: empat destinasi di `NavigationBar` (atau `AppRail` pada layar lebar), tiga overlay yang dibuka dari bar atas, dan satu bottom sheet lingkup.

```mermaid
flowchart TD
    launch(["Buka aplikasi"]) --> workspace{"currentWorkspace menemukan usaha dan unit?"}
    workspace -->|"belum ada"| addBusiness["Tambah usaha<br/>kategori dasar ikut dibuat"]
    addBusiness --> addProject["Unit Utama dibuat otomatis<br/>buku Rencana dan Realisasi ikut dibuat"]
    addProject --> home
    workspace -->|"ada, pilihan terakhir diingat"| home["Beranda<br/>untung, uang di tangan, yang belum bayar, stok"]

    home --> scopeHeader["Nama usaha di atas layar"]
    scopeHeader -->|"ketuk"| scopeSheet["Usaha dan cabang<br/>ganti, tambah, ubah, hapus, tampilkan lagi"]

    home --> navBar{"Menu bawah"}
    navBar -->|"Catatan"| entry["Catatan<br/>semua kejadian per hari"]
    home -->|"Rencana usaha"| planPage["Rencana usaha<br/>target, biaya, alat, modal"]
    home -->|"Jual, Belanja, Produksi"| entry
    home -->|"Uang di tangan"| count["Cocokkan uang<br/>selisih menjadi catatan"]
    entry --> entryForm["Formulir<br/>jumlah, keterangan, tanggal, kategori"]
    entryForm --> validate{"Valid?"}
    validate -->|"tidak"| fieldError["Pesan galat di kolom"]
    fieldError --> entryForm
    validate -->|"ya"| saving["Simpan<br/>tombol nonaktif dan indikator berputar"]
    saving --> saved["Snackbar Tersimpan atau Diperbarui<br/>formulir dikosongkan"]

    entry --> recordList["Daftar catatan<br/>cari dan saring Semua, Masuk, Keluar"]
    recordList --> eventAction{"Ketuk catatan"}
    eventAction -->|"Ubah"| editForm["Formulir terisi data catatan<br/>label Mengubah catatan"]
    editForm --> entryForm
    eventAction -->|"Hapus"| confirmDelete{"Sheet konfirmasi Hapus"}
    confirmDelete -->|"batal"| recordList
    confirmDelete -->|"Hapus"| deleted["Catatan terhapus<br/>jurnal ikut terhapus"]

    navBar -->|"Produk"| stock["Produk<br/>barang jualan, bahan, stok"]
    stock --> stockSheet["Catat stok, produksi, hitung ulang"]

    navBar -->|"Laporan"| reports["Laporan satu bulan<br/>lima pertanyaan"]
    reports -->|"ketuk batang bulan"| reports
    reports -->|"Simpan atau kirim laporan"| dataOverlay

    home -->|"ikon Data"| dataOverlay["Data<br/>impor, ekspor, cadangan, kategori"]
    dataOverlay --> importFlow["Pilih berkas templat, pratinjau, simpan"]
    importFlow --> batchCard["Kartu riwayat impor"]
    batchCard -->|"Batalkan impor"| undoImport["Catatan batch dihapus<br/>riwayat impor tetap, ditandai dibatalkan"]
    dataOverlay --> backupFlow["Cadangan terenkripsi<br/>berkas lokal atau Google Drive"]
    home -->|"ikon Pengaturan"| settingsOverlay["Pengaturan<br/>tema, getar, bahasa, akun, panduan"]
    home -->|"tombol tanda tanya"| helpOverlay["Pusat Bantuan<br/>artikel dan Tunjukkan di aplikasi"]

    classDef screen fill:#E3F2FD,stroke:#1565C0,stroke-width:2px
    classDef blocked fill:#FFEBEE,stroke:#C62828,stroke-width:2px
    classDef success fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px
    class home,entry,planPage,stock,reports,dataOverlay,settingsOverlay,helpOverlay screen
    class fieldError blocked
    class saved,deleted,undoImport success
```

## Catatan kegunaan

1. **Ubah di tempat (DEC-019).** Catatan yang salah dibetulkan di formulir yang sama dengan saat mencatat, tanpa baris tambahan atau tanda khusus pada kartu.
2. **Hapus selalu dikonfirmasi.** Sheet konfirmasi menampilkan keterangan dan jumlah catatan dengan warna galat sebelum penghapusan.
3. **Rencana punya halaman sendiri**, jadi catatan nyata tidak tertukar dengan target.
