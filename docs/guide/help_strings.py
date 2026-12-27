"""Source of the in-app guide text (Pusat Bantuan), Indonesian and English.

Edit here, then run `python -I docs/guide/help_strings.py` from the repo root: it rewrites the
generated block between the GUIDE markers in `app/src/main/res/values{,-en}/strings.xml`.
Steps of an article are one per line ("\n").
"""
import os
import re

S = {}


def t(key, id_, en):
    S[key] = (id_, en)


# --- Mechanism -------------------------------------------------------------------------------
t("help_center_title", "Pusat Bantuan", "Help Center")
t("help_search_hint", "Cari bantuan, misalnya stok atau untung", "Search help, e.g. stock or profit")
t("help_search_empty", "Tidak ada topik yang cocok. Coba kata lain.", "No matching topic. Try another word.")
t("help_all_topics", "Semua topik", "All topics")
t("help_screenshot_desc", "Contoh tampilan: %1$s", "Example screen: %1$s")
t("help_show_in_app", "Lihat di aplikasi", "Show me in the app")
t("help_related", "Topik terkait", "Related topics")
t("help_sheet_title", "Bantuan", "Help")
t("help_for_this_page", "Untuk halaman ini", "About this page")
t("help_open_center", "Buka Pusat Bantuan", "Open Help Center")
t("help_learn_how", "Pelajari caranya", "Learn how")
t("help_show_needs_unit", "Tambah usaha dulu, setelah itu halaman ini bisa dibuka.", "Add a business first, then this page can open.")
t("help_group_start", "Mulai", "Getting started")
t("help_group_learn", "Pahami usahamu", "Understand your business")
t("help_group_record", "Mencatat", "Recording")
t("help_group_plan", "Merencanakan", "Planning")
t("help_group_stock", "Stok", "Stock")
t("help_group_report", "Laporan", "Reports")
t("help_group_data", "Data dan cadangan", "Data and backup")
t("help_group_faq", "Kenapa ...?", "Why ...?")

# --- Practice stall (guide/Practice.kt): one step on the real screen, then what it did ------------
t("practice_business", "Warung latihan", "Practice stall")
t("practice_offer", "Coba dulu di warung latihan", "Try it first in a practice stall")
t("practice_offer_hint", "Dipandu langkah demi langkah di layar aslinya. Catatan usahamu tidak berubah.", "Guided step by step on the real screens. Your own records stay as they are.")
t("practice_step_of", "Latihan %1$d dari %2$d", "Practice %1$d of %2$d")
t("practice_close", "Keluar dari latihan", "Leave the practice")
t("practice_back", "Ketuk × di atas untuk keluar dari latihan.", "Tap × at the top to leave the practice.")
t("practice_skip", "Lewati", "Skip")
t("practice_same", "tetap", "no change")
t("practice_finish", "Mulai catat usahaku", "Start my own records")
t("practice_out_of_reach", "Berkas dan pengaturan tidak ada di warung latihan.", "Files and settings are not part of the practice stall.")
t("practice_capital", "Pagi ini ada uang Rp500.000 di laci. Buka Catatan, ketuk Catat, pilih Modal & ambil pribadi, isi jumlahnya, lalu Simpan.", "This morning there is Rp500.000 in the drawer. Open Records, tap Record, choose Capital & personal use, fill in the amount, then Save.")
t("practice_capital_done", "Uang bertambah, untung tidak. Modal itu uangmu sendiri, bukan hasil jualan.", "The money went up, the profit did not. That money is your own, not earned from selling.")
t("practice_product", "Kamu mau menjual air botol. Buka Produk, ketuk Tambah produk, pilih Dibeli untuk dijual, lalu isi nama, satuan botol, dan harga jual Rp5.000.", "You want to sell bottled water. Open Products, tap Add product, choose Bought for resale, then fill in the name, the unit botol and a price of Rp5.000.")
t("practice_product_done", "Barangnya terdaftar, stoknya masih kosong. Belum ada uang yang bergerak.", "The product is listed, its stock is still empty. No money has moved yet.")
t("practice_buy", "Isi stoknya. Buka Beranda, ketuk Belanja, pilih Air Botol, lalu isi jumlah 40 dan total Rp120.000.", "Fill the shelf. Open Home, tap Buy, pick the water, then fill in a quantity of 40 and a total of Rp120.000.")
t("practice_buy_done", "Uang berkurang, untung tetap. Uangnya berubah jadi barang, dan barangnya masih ada di rak.", "The money went down, the profit did not change. The money turned into goods, and they are still on the shelf.")
t("practice_sell", "Ada pembeli! Di Beranda ketuk Jual, isi 20 botol, biarkan Lunas, lalu Simpan.", "A customer! On Home tap Sell, fill in 20 bottles, leave it Paid, then Save.")
t("practice_sell_done", "Untung baru muncul sekarang: uang dari pembeli dikurangi modal barang yang laku. Karena itu uang yang masuk lebih besar daripada untungnya.", "Only now there is profit: what the customer paid minus the cost of what was sold. That is why more money came in than you earned.")
t("practice_owed", "Bu Siti mengambil 10 botol, bayarnya nanti. Ketuk Jual, pilih Belum dibayar, lalu tulis namanya sebagai pelanggan.", "Bu Siti takes 10 bottles and pays later. Tap Sell, choose Not paid, then write her name as the customer.")
t("practice_owed_done", "Untung naik, uang tetap. Uangnya masih di Bu Siti, dan namanya tampil di Beranda sampai lunas.", "The profit went up, the money did not. Bu Siti still has it, and her name stays on Home until it is paid.")
t("practice_cost", "Bayar listrik Rp20.000. Di Catatan ketuk Catat, pilih Uang keluar lain, isi jumlahnya, lalu Simpan.", "Pay Rp20.000 for electricity. In Records tap Record, choose Other money out, fill in the amount, then Save.")
t("practice_cost_done", "Ini biaya, jadi uang dan untung sama-sama berkurang.", "This is a cost, so the money and the profit both went down.")
t("practice_report", "Buka Laporan dan baca dari atas ke bawah.", "Open Reports and read it from top to bottom.")
t("practice_report_done", "Di sini terlihat untung atau rugi, uangnya ke mana, dan harus jualan berapa. Kalau uang di laci tidak sama dengan untung, buka Kenapa beda dengan untung?", "Here you see profit or loss, where the money went, and how much you must sell. When the drawer and the profit differ, open Why does it differ from the profit?")

# --- Lessons (guide/Lessons.kt): the owner plays with the numbers -------------------------------
t("learn_next", "Lanjut", "Next")
t("learn_back", "Mundur", "Back")
t("learn_again", "Ulangi", "Start over")
t("learn_step_of", "%1$d dari %2$d", "%1$d of %2$d")
t("learn_remember", "Yang perlu diingat", "Worth remembering")
t("learn_money", "Uang di laci", "Money in the drawer")
t("learn_stock", "Barang di rak", "Goods on the shelf")
t("learn_owed", "Belum dibayar pelanggan", "Not yet paid by customers")
t("learn_gain", "Untung", "Profit")
t("learn_story_0", "Pagi hari. Di laci ada uang Rp100.000.", "Morning. There is Rp100,000 in the drawer.")
t("learn_story_1", "Belanja 20 botol air, Rp3.000 per botol. Uangmu berkurang, tetapi kamu belum rugi: uangnya berubah jadi barang.",
  "You buy 20 bottles of water at Rp3,000 each. Your money goes down, but this is not a loss: the money became goods.")
t("learn_story_2", "Laku 10 botol, Rp5.000 per botol. Dari Rp50.000 itu, Rp30.000 cuma mengganti modal botolnya. Untungnya Rp20.000.",
  "You sell 10 bottles at Rp5,000 each. Of that Rp50,000, Rp30,000 only pays back what the bottles cost. The profit is Rp20,000.")
t("learn_story_3", "Bu Siti ambil 5 botol, bayarnya nanti. Untung naik, laci tidak. Untung itu masih di tangan Bu Siti.",
  "Mrs. Siti takes 5 bottles and will pay later. Profit goes up, the drawer does not. That profit is still in her hands.")
t("learn_story_4", "Bu Siti bayar Rp25.000. Uang naik, untung tetap, karena sudah dihitung waktu botolnya laku.",
  "Mrs. Siti pays Rp25,000. Money goes up, profit stays, because it was counted when the bottles sold.")
t("learn_story_5", "Kamu ambil Rp20.000 untuk makan di rumah. Uang turun, untung tetap: ini bukan biaya usaha.",
  "You take Rp20,000 for food at home. Money goes down, profit stays: this is not a business cost.")
t("learn_story_end", "Malam hari. Uang di laci lebih sedikit daripada pagi, padahal kamu untung Rp30.000. Sisanya jadi 5 botol di rak dan uang yang kamu ambil.",
  "Evening. There is less in the drawer than this morning, yet you made Rp30,000. The rest is 5 bottles on the shelf and the money you took.")
t("learn_price_intro", "Contoh: seporsi nasi goreng habis modal Rp9.000 untuk beras, telur, bumbu, gas, dan bungkusnya. Geser harganya.",
  "Example: one plate of fried rice costs Rp9,000 in rice, egg, spices, gas and wrapping. Move the price.")
t("learn_price", "Harga jual", "Selling price")
t("learn_cost", "Modal", "Cost")
t("learn_price_gain", "Untung tiap porsi %1$s. Supaya dapat Rp60.000 sehari, harus laku %2$d porsi.",
  "Profit per plate is %1$s. To make Rp60,000 a day you must sell %2$d plates.")
t("learn_price_zero", "Harganya sama dengan modal. Laku berapa pun, tidak ada untungnya.", "The price equals the cost. However many you sell, there is no profit.")
t("learn_price_loss", "Tiap porsi rugi %1$s. Makin laku, makin rugi.", "Every plate loses %1$s. The more you sell, the more you lose.")
t("learn_minimum_intro", "Contoh yang sama: harga Rp12.000, modal Rp9.000, jadi tiap porsi menyisakan Rp3.000. Sewa dan listrik Rp600.000 sebulan. Geser jumlah yang laku.",
  "Same example: price Rp12,000, cost Rp9,000, so each plate leaves Rp3,000. Rent and power are Rp600,000 a month. Move the number sold.")
t("learn_sold", "Laku sebulan", "Sold in a month")
t("learn_portions", "%1$d porsi", "%1$d plates")
t("learn_covered", "Biaya yang sudah tertutup", "Costs already covered")
t("learn_minimum_short", "Baru menutup %1$s. Masih rugi %2$s.", "Only %1$s covered. Still a loss of %2$s.")
t("learn_minimum_even", "Pas: 200 porsi, sekitar 7 porsi sehari. Tidak untung, tidak rugi.", "Exactly even: 200 plates, about 7 a day. No profit, no loss.")
t("learn_minimum_gain", "Sewa dan listrik sudah tertutup. Untung %1$s, dan tiap porsi berikutnya menambah Rp3.000.",
  "Rent and power are covered. Profit is %1$s, and every further plate adds Rp3,000.")
t("learn_quiz_ask", "Dicatat sebagai apa?", "What do you record it as?")
t("learn_quiz_cost", "Biaya usaha", "Business cost")
t("learn_quiz_personal", "Ambil untuk pribadi", "Taken for personal use")
t("learn_quiz_capital", "Tambah modal", "Added capital")
t("learn_quiz_right", "Betul.", "Right.")
t("learn_quiz_wrong", "Belum tepat.", "Not quite.")
t("learn_quiz_1", "Ambil Rp50.000 dari laci untuk beli beras di rumah.", "You take Rp50,000 from the drawer to buy rice for home.")
t("learn_quiz_1_why", "Berasnya untuk keluarga, bukan untuk dijual. Uang usaha berkurang, untungnya tidak.",
  "The rice is for the family, not for sale. Business money goes down, profit does not.")
t("learn_quiz_2", "Beli gas Rp25.000 untuk memasak dagangan.", "You buy gas for Rp25,000 to cook what you sell.")
t("learn_quiz_2_why", "Tanpa gas, dagangannya tidak jadi. Ini biaya usaha dan mengurangi untung.",
  "Without gas there is nothing to sell. This is a business cost and lowers the profit.")
t("learn_quiz_3", "Laci kosong, lalu kamu isi Rp200.000 dari tabungan sendiri.", "The drawer is empty, so you put in Rp200,000 of your own savings.")
t("learn_quiz_3_why", "Uang usaha bertambah, tetapi bukan dari jualan. Jadi ini bukan untung.",
  "Business money goes up, but not from selling. So it is not profit.")
t("learn_quiz_4", "Tiap akhir bulan kamu mengambil Rp500.000 sebagai gajimu sendiri.", "At the end of each month you take Rp500,000 as your own pay.")
t("learn_quiz_4_why", "Kebiasaan yang bagus: jumlahnya tetap, jadi laci tidak diambil sedikit-sedikit. Tetap dicatat sebagai ambil untuk pribadi.",
  "A good habit: a fixed amount, so the drawer is not emptied bit by bit. It is still recorded as personal use.")

# --- Articles ---------------------------------------------------------------------------------


def art(key, title, body, steps):
    t(f"help_{key}_title", *title)
    t(f"help_{key}_body", *body)
    t(f"help_{key}_steps", "\n".join(steps[0]), "\n".join(steps[1]))


art("start_scope",
    ("Menambah usaha dan cabang", "Adding a business and a branch"),
    ("Satu usaha langsung punya satu cabang bernama Utama, jadi kamu bisa langsung mencatat. Tambah cabang kalau punya tempat lain yang uangnya mau dipisah. Catatan, stok, dan laporan selalu milik satu cabang.",
     "A business starts with one branch called Main, so you can record right away. Add a branch when another place needs its own money. Records, stock and reports always belong to one branch."),
    (["Ketuk nama usaha di bagian atas layar.",
      "Ketuk Tambah Usaha, tulis namanya, lalu Simpan.",
      "Untuk cabang lain, ketuk Tambah cabang.",
      "Untuk pindah, ketuk Pakai ini.",
      "Cabang yang sudah tutup bisa dihapus dari daftar. Kalau ada catatannya, cabang itu hanya disembunyikan dan bisa ditampilkan lagi."],
     ["Tap the business name at the top of the screen.",
      "Tap Add Business, type its name, then Save.",
      "For another branch, tap Add business branch.",
      "To switch, tap Use this.",
      "A closed branch can be removed from the list. If it has records it is only hidden and can be shown again."]))
art("start_home",
    ("Membaca Beranda", "Reading the Home screen"),
    ("Beranda menjawab dua hal: usahamu untung atau rugi bulan ini, dan apa yang perlu diurus hari ini.",
     "Home answers two things: is your business making money this month, and what needs your attention today."),
    (["Untung bulan ini: penjualan dikurangi modal barang yang laku dan biaya lain. Ketuk untuk rinciannya.",
      "Uang di tangan: sisa uang menurut catatan. Ketuk untuk mencocokkan dengan uang di laci.",
      "Belum dibayar pelanggan: siapa yang belum bayar dan sudah berapa hari.",
      "Stok menipis: barang yang perlu dibeli atau dibuat lagi."],
     ["Profit this month: sales minus the cost of what sold and other costs. Tap for the details.",
      "Money on hand: what is left according to the records. Tap to compare it with the drawer.",
      "Not yet paid by customers: who still owes and for how many days.",
      "Low stock: goods to buy or make again."]))

art("learn_profit",
    ("Untung itu bukan uang di laci", "Profit is not the money in the drawer"),
    ("Laci penuh belum tentu untung, dan laci kosong belum tentu rugi. Ikuti satu hari di warung ini.",
     "A full drawer is not always profit, and an empty one is not always a loss. Follow one day at this stall."),
    (["Belanja mengubah uang jadi barang. Untung baru dihitung saat barangnya laku.",
      "Penjualan yang belum dibayar sudah jadi untung, tetapi belum jadi uang. Kalau terlalu banyak, kamu bisa kehabisan uang untuk belanja.",
      "Uang yang kamu ambil sendiri bukan biaya, tetapi tetap dicatat supaya uangnya cocok."],
     ["Buying turns money into goods. Profit is counted when the goods sell.",
      "A sale not yet paid is already profit, but not yet money. Too many of them and you may run out of money to buy stock.",
      "Money you take for yourself is not a cost, but record it so the money matches."]))
art("learn_cost",
    ("Modal barang dan harga jual", "Cost of goods and the selling price"),
    ("Modal barang adalah semua yang habis untuk satu barang yang kamu jual. Harga harus di atasnya.",
     "The cost of goods is everything used up for one thing you sell. The price must be above it."),
    (["Hitung juga yang kecil: gas, plastik, sambal, ongkos kirim. Yang sering lupa inilah yang membuat harga terlalu murah.",
      "Potong harga sedikit bisa menuntut jauh lebih banyak penjualan.",
      "Harga bahan naik? Buka Produk dan lihat lagi untung tiap barang."],
     ["Count the small things too: gas, plastic, sauce, delivery. The ones people forget make the price too low.",
      "A small price cut can demand far more sales.",
      "Did ingredients go up? Open Products and check the profit on each item again."]))
art("learn_minimum",
    ("Berapa harus laku supaya tidak rugi", "How much must sell to avoid a loss"),
    ("Sewa, listrik, dan gaji harus dibayar walaupun tidak ada yang laku. Sisa dari tiap penjualan dipakai menutup itu dulu, baru jadi untung.",
     "Rent, power and wages must be paid even when nothing sells. What is left from each sale covers those first, then becomes profit."),
    (["Mankeu menghitung batas ini dari penjualan dan biayamu sendiri bulan ini. Lihat di Laporan.",
      "Batasnya turun kalau biaya bulanan turun, atau kalau untung tiap barang naik.",
      "Catat sewa dan listrik di bulan yang sama, supaya batasnya benar."],
     ["Mankeu works this out from your own sales and costs this month. See it in Reports.",
      "The minimum drops when monthly costs drop, or when each item earns more.",
      "Record rent and power in the same month, so the minimum is right."]))
art("learn_personal",
    ("Uang usaha dan uang pribadi", "Business money and personal money"),
    ("Pisahkan dua laci: satu untuk usaha, satu untuk rumah. Coba empat contoh ini.",
     "Keep two drawers: one for the business, one for home. Try these four examples."),
    (["Simpan uang usaha di tempat sendiri: laci, dompet, atau rekening lain.",
      "Tentukan gaji untuk dirimu, lalu ambil sebesar itu saja.",
      "Setiap kali mengambil atau menambah uang, buka Catatan dan ketuk Catat, lalu Modal & ambil pribadi."],
     ["Keep business money in its own place: a drawer, a wallet or another account.",
      "Decide your own pay, then take only that much.",
      "Each time you take or add money, open Records and tap Record, then Capital & personal use."]))

art("record_income",
    ("Mencatat penjualan", "Recording a sale"),
    ("Penjualan dicatat dengan nota. Stok berkurang dan untungnya langsung dihitung.",
     "Sales are recorded as a note. Stock goes down and the profit is worked out right away."),
    (["Di Beranda ketuk Jual. Dari Catatan: ketuk Catat, lalu Nota penjualan.",
      "Pilih barangnya dan isi jumlahnya. Barang yang belum didaftarkan bisa ditulis lewat Tambah barang atau jasa.",
      "Belum dibayar? Pilih Belum dibayar atau Sebagian, lalu pilih pelanggannya.",
      "Periksa totalnya, lalu ketuk Simpan."],
     ["On Home tap Sell. From Records: tap Record, then Sales note.",
      "Pick the item and fill in the quantity. Something not listed yet can be typed with Add goods or a service.",
      "Not paid yet? Choose Unpaid or Partly paid, then pick the customer.",
      "Check the total, then tap Save."]))
art("record_expense",
    ("Mencatat belanja dan biaya", "Recording purchases and costs"),
    ("Belanja adalah membeli bahan atau barang untuk dijual lagi, jadi stoknya bertambah. Biaya lain seperti sewa dan listrik dicatat sebagai uang keluar lain.",
     "A purchase buys materials or goods to sell again, so stock goes up. Other costs such as rent and power are recorded as other money out."),
    (["Belanja: di Beranda ketuk Belanja. Pilih yang dibeli, isi jumlah dan totalnya.",
      "Biaya lain: di Catatan ketuk Catat, lalu Uang keluar lain. Isi jumlah dan kategorinya.",
      "Alat yang dipakai lama: pilih kategori alat. Harganya dibagi per bulan, jadi untung sebulan tidak langsung jatuh."],
     ["Purchase: on Home tap Buy. Pick what you bought, fill in the quantity and total.",
      "Other costs: in Records tap Record, then Other money out. Fill in the amount and category.",
      "Tools you use for long: choose the tools category. The price is spread per month, so one month's profit does not collapse."]))
art("record_capital",
    ("Menambah modal dan mengambil untuk pribadi", "Adding capital and taking personal money"),
    ("Uang pribadi yang masuk ke usaha, dan uang usaha yang kamu pakai sendiri, mengubah uang di tangan tetapi tidak mengubah untung.",
     "Personal money put into the business, and business money you use yourself, change the money on hand but not the profit."),
    (["Buka Catatan, ketuk Catat, lalu Modal & ambil pribadi.",
      "Pilih Tambah modal sendiri atau Ambil untuk pribadi.",
      "Isi jumlahnya, lalu Simpan."],
     ["Open Records, tap Record, then Capital & personal use.",
      "Choose Add own money or Take out for personal use.",
      "Fill in the amount, then Save."]))
art("record_count",
    ("Mencocokkan uang di laci", "Comparing the money in the drawer"),
    ("Kebiasaan paling berguna: hitung uangmu, lalu bandingkan dengan catatan. Kalau beda, pasti ada yang belum dicatat. Seminggu sekali sudah cukup.",
     "The most useful habit: count your money and compare it with the records. If they differ, something was not recorded. Once a week is enough."),
    (["Di Beranda, ketuk Uang di tangan.",
      "Isi uang yang ada sekarang, di laci dan di rekening.",
      "Kalau kurang atau lebih, pilih sebabnya. Jumlah selisihnya sudah terisi, tinggal simpan."],
     ["On Home, tap Money on hand.",
      "Fill in the money you have now, in the drawer and in the account.",
      "If it is short or over, pick the reason. The difference is already filled in, just save."]))
art("record_fix",
    ("Memperbaiki catatan yang salah", "Fixing a wrong record"),
    ("Semua catatan bisa diubah atau dihapus kapan saja, termasuk yang tanggalnya sudah lewat. Stok, modal, dan untung dihitung ulang sendiri. Catatan yang dihapus tidak bisa dikembalikan.",
     "Every record can be changed or deleted at any time, even past dates. Stock, cost and profit are worked out again by themselves. A deleted record cannot be brought back."),
    (["Buka Catatan, lalu ketuk catatan yang salah.",
      "Uang masuk, uang keluar, dan belanja: perbaiki isinya lalu ketuk Simpan, atau ketuk Hapus.",
      "Nota: ketuk Ubah untuk memperbaiki, atau Hapus nota di bagian bawah. Pembayaran yang salah dihapus lewat ikon tempat sampah di sampingnya.",
      "Produksi dan hitung stok: buka Produk, ketuk Riwayat stok, hapus barisnya, lalu catat ulang."],
     ["Open Records and tap the wrong record.",
      "Money in, money out and purchases: fix the contents and tap Save, or tap Delete.",
      "Notes: tap Edit to fix it, or Delete note at the bottom. A wrong payment is removed with the bin icon next to it.",
      "Production and stock counts: open Products, tap Stock history, delete the line, then record it again."]))

art("stock_owner",
    ("Bahan milik cabang dan bahan bersama", "Branch materials and shared materials"),
    ("Bahan bisa milik satu cabang saja, atau dipakai semua cabang, misalnya isi gudang pusat.",
     "Materials belong to one branch, or are shared by all branches, like a central store."),
    (["Buka Produk, lalu di bagian Bahan ketuk Tambah bahan.",
      "Isi nama, satuan, dan harga belinya.",
      "Di Bahan ini dipakai, pilih cabang ini atau Semua cabang.",
      "Ketuk Simpan."],
     ["Open Products, then under Materials tap Add material.",
      "Fill in the name, unit and purchase price.",
      "Under This material is used by, choose this branch or All branches.",
      "Tap Save."]))
art("stock_move",
    ("Menghitung ulang stok", "Recounting stock"),
    ("Stok naik saat belanja atau produksi, dan turun saat dijual atau dipakai. Hitung ulang dipakai kalau jumlah di rak berbeda, misalnya karena rusak atau hilang.",
     "Stock goes up with purchases or production, and down when sold or used. Recount when the shelf differs, for example after breakage or loss."),
    (["Barang jualan: buka Produk, lalu ketuk Hitung stok.",
      "Bahan: ketuk bahannya, lalu pilih Hitung ulang.",
      "Isi jumlah yang benar-benar ada, lalu simpan."],
     ["Goods for sale: open Products, then tap Count stock.",
      "Materials: tap the material, then choose Recount.",
      "Fill in what is really there, then save."]))

art("report_profit",
    ("Membaca Laporan", "Reading the Reports"),
    ("Laporan menjawab lima pertanyaan tentang satu bulan. Tidak ada yang perlu diisi di sini; semuanya dari catatanmu.",
     "Reports answer five questions about one month. There is nothing to fill in here; it all comes from your records."),
    (["Untung atau rugi? Ketuk batang bulan lain untuk melihat bulan itu.",
      "Dari mana angkanya? Penjualan, dikurangi modal barang yang laku dan biaya lain.",
      "Uangnya ke mana? Uang di awal bulan sampai sekarang, dan alasan kenapa berbeda dengan untung.",
      "Harus jualan berapa supaya tidak rugi? Dibandingkan dengan penjualanmu bulan itu.",
      "Paling banyak keluar untuk apa? Urut dari yang terbesar."],
     ["Profit or loss? Tap another month's bar to see that month.",
      "Where does it come from? Sales, minus the cost of what sold and other costs.",
      "Where did the money go? From the start of the month until now, and why it differs from the profit.",
      "How much must you sell to avoid a loss? Compared with your sales that month.",
      "What took the most money? Largest first."]))
art("report_export",
    ("Menyimpan laporan ke Excel atau PDF", "Saving a report as Excel or PDF"),
    ("PDF untuk dibaca, dicetak, atau diberikan ke koperasi dan bank. Excel berisi semua catatan cabang ini dan bisa dimasukkan lagi ke Mankeu.",
     "PDF is for reading, printing, or giving to a cooperative or bank. Excel holds all records of this branch and can be loaded back into Mankeu."),
    (["Di Laporan, ketuk Simpan atau kirim laporan.",
      "Pilih PDF atau Excel.",
      "Pilih tempat menyimpan berkasnya."],
     ["In Reports, tap Save or send the report.",
      "Choose PDF or Excel.",
      "Choose where to save the file."]))

art("plan_create",
    ("Membuat rencana usaha", "Building a business plan"),
    ("Rencana membantu sebelum mulai atau sebelum menambah usaha: berapa harus laku, berapa untungnya, dan berapa modal yang dibutuhkan. Tidak wajib untuk mencatat harian.",
     "A plan helps before starting or growing: how much must sell, how much it earns, and how much capital it needs. It is not required for daily records."),
    (["Di Beranda, ketuk Rencana usaha.",
      "Pilih bulan mulai dan bulan selesai.",
      "Isi target terjual per bulan untuk tiap produk.",
      "Tambahkan biaya bulanan, alat, dan modal yang akan dimasukkan.",
      "Hasilnya ada di kartu paling atas."],
     ["On Home, tap Business plan.",
      "Choose the first and last month.",
      "Fill in the monthly sales target of each product.",
      "Add monthly costs, tools and the capital you will put in.",
      "The result is in the top card."]))
art("plan_products",
    ("Produk dan resepnya", "Products and their recipes"),
    ("Resep dipakai untuk barang yang kamu buat sendiri. Isi bahan dan biaya untuk sekali buat, lalu Mankeu membaginya jadi modal per barang.",
     "A recipe is for things you make yourself. Fill in the materials and costs of one production, and Mankeu divides them into the cost of each item."),
    (["Buka Produk, lalu ketuk Tambah produk.",
      "Pilih jenisnya: Dibuat sendiri, Dibeli untuk dijual, atau Jasa.",
      "Isi nama dan harga jualnya.",
      "Dibuat sendiri: isi resepnya, atau modal kira-kira per barang kalau belum tahu rinciannya."],
     ["Open Products, then tap Add product.",
      "Choose its kind: Made yourself, Bought to sell, or Service.",
      "Fill in its name and price.",
      "Made yourself: fill in the recipe, or a rough cost per item if you do not know the details."]))
art("plan_seasonal",
    ("Barang musiman", "Seasonal goods"),
    ("Hasil panen baru dijual beberapa bulan setelah tanam. Rencana ikut menghitung uang yang dibutuhkan selama menunggu.",
     "A harvest sells only months after planting. The plan includes the money needed while you wait."),
    (["Buka produknya, lalu buka bagian Untuk rencana usaha.",
      "Isi Mulai dijual bulan ke-, misalnya 4 kalau panen di bulan keempat.",
      "Ketuk Simpan."],
     ["Open the product, then its Business plan section.",
      "Fill in Sells from month, for example 4 if you harvest in the fourth month.",
      "Tap Save."]))
art("plan_costs",
    ("Biaya, alat, dan modal di rencana", "Costs, tools and capital in a plan"),
    ("Pisahkan yang dibayar tiap bulan, yang sekali saja, dan alat yang dipakai lama.",
     "Keep apart what is paid monthly, what is paid once, and tools that last."),
    (["Biaya tiap bulan: sewa, gaji, listrik.",
      "Biaya atau pendapatan lain: yang terjadi sekali, beserta bulannya.",
      "Alat: harga beli dan berapa bulan dipakai.",
      "Setoran modal: uang yang akan kamu masukkan."],
     ["Monthly costs: rent, wages, power.",
      "Other costs or income: what happens once, and its month.",
      "Tools: purchase price and how many months they last.",
      "Capital: money you will put in."]))
art("plan_feasibility",
    ("Membaca hasil rencana", "Reading the plan result"),
    ("Kartu paling atas menjawab: dengan target ini, apakah biayanya tertutup dan modalnya cukup?",
     "The top card answers: with these targets, are the costs covered and is the capital enough?"),
    (["Batas penjualan sebulan: kalau target di atasnya, rencananya untung.",
      "Kebutuhan modal: kekurangan uang terbesar sebelum ada setoran.",
      "Masih kurang? Tambah setoran modal, kurangi biaya, atau naikkan target.",
      "Setelah berjalan, rencana dibandingkan dengan catatanmu di halaman yang sama."],
     ["Monthly minimum sales: if the target is above it, the plan makes money.",
      "Capital needed: the largest shortfall before any capital.",
      "Still short? Add capital, cut costs, or raise the target.",
      "Once running, the plan is compared with your records on the same page."]))

art("data_import",
    ("Memasukkan data dari Excel", "Loading data from Excel"),
    ("Mankeu hanya membaca template-nya sendiri. Isinya ditambahkan ke cabang yang sedang dipilih setelah kamu memeriksanya.",
     "Mankeu only reads its own template. The contents are added to the selected branch after you check them."),
    (["Buka Lainnya, lalu Ambil dari / Simpan ke Excel.",
      "Unduh template Mankeu, lalu isi di Excel.",
      "Pilih file itu dan periksa isinya: jumlah baris, uang masuk dan keluar, dan peringatannya.",
      "Setujui. Kalau salah file, pengambilannya bisa dibatalkan."],
     ["Open More, then Load from / Save to Excel.",
      "Download the Mankeu template and fill it in Excel.",
      "Pick that file and check it: rows, money in and out, and warnings.",
      "Approve. If it was the wrong file, it can be undone."]))
art("data_undo",
    ("Membatalkan data dari Excel", "Undoing data from Excel"),
    ("Setiap pengambilan dari Excel tercatat di riwayat. Membatalkannya menghapus catatan, produk, dan stok yang ditambahkan file itu.",
     "Every load from Excel is listed in the history. Undoing it removes the records, products and stock that file added."),
    (["Buka Berkas dan Data, bagian Riwayat pengambilan.",
      "Ketuk Batalkan pada file yang salah, lalu konfirmasi."],
     ["Open Files and Data, the loading history.",
      "Tap Undo on the wrong file, then confirm."]))
art("data_backup",
    ("Membuat cadangan", "Making a backup"),
    ("Cadangan menyimpan semua data di HP ini dalam satu file yang dikunci kata sandimu. Tanpa cadangan, data ikut hilang kalau HP rusak atau hilang.",
     "A backup keeps all data on this phone in one file locked with your password. Without it, the data is gone if the phone breaks or is lost."),
    (["Buka Lainnya, lalu Cadangan.",
      "Buat kata sandi minimal 8 karakter dan catat di tempat aman. Mankeu tidak menyimpannya.",
      "Simpan filenya di luar HP, misalnya di Google Drive."],
     ["Open More, then Backup.",
      "Choose a password of at least 8 characters and write it down somewhere safe. Mankeu does not keep it.",
      "Store the file outside the phone, for example in Google Drive."]))
art("data_restore",
    ("Pindah HP atau mengembalikan data", "Moving phones or restoring data"),
    ("Mengembalikan cadangan mengganti semua data di HP ini. Sebelum itu, data yang sekarang disalin dulu secara otomatis.",
     "Restoring a backup replaces all data on this phone. The current data is copied automatically first."),
    (["Di HP lama, buat cadangan dan simpan filenya.",
      "Di HP baru, buka Lainnya, Cadangan, lalu Pulihkan dari berkas.",
      "Pilih filenya, isi kata sandi, periksa isinya, lalu konfirmasi."],
     ["On the old phone, make a backup and keep the file.",
      "On the new phone, open More, Backup, then Restore from a file.",
      "Pick the file, enter the password, check the contents, then confirm."]))
art("data_sync",
    ("Memakai Mankeu di beberapa HP", "Using Mankeu on several phones"),
    ("HP pemilik dan HP kasir bisa memakai catatan yang sama. Data dikunci dengan kata sandi sebelum dikirim ke Google Drive usahamu.",
     "The owner's and the cashier's phones can share the same records. Data is locked with a password before it goes to your business Google Drive."),
    (["Buka Pengaturan, lalu masuk dengan akun Google usaha, bukan akun pribadi kasir.",
      "Di Sinkronisasi antar-HP, ketuk Nyalakan sync dan buat kata sandinya.",
      "Di HP lain, masuk dengan akun Google yang sama dan ketik kata sandi yang sama."],
     ["Open Settings and sign in with the business Google account, not the cashier's own.",
      "In Sync between phones, tap Turn on sync and choose its password.",
      "On the other phone, sign in with the same Google account and type the same password."]))

art("faq_cash",
    ("Kenapa uangnya minus?", "Why is my money negative?"),
    ("Biasanya karena uang yang sudah ada sebelum mulai mencatat belum dimasukkan. Mankeu hanya tahu uang yang kamu catat.",
     "Usually the money you had before you started recording was never entered. Mankeu only knows the money you record."),
    (["Buka Catatan, ketuk Catat, lalu Modal & ambil pribadi.",
      "Pilih Tambah modal sendiri dan isi uang yang ada saat mulai.",
      "Pakai tanggal sebelum catatan pertama. Untungmu tidak berubah."],
     ["Open Records, tap Record, then Capital & personal use.",
      "Choose Add own money and fill in the money you started with.",
      "Use a date before the first record. Your profit does not change."]))
art("faq_import",
    ("Kenapa file Excel ditolak?", "Why was my Excel file rejected?"),
    ("Mankeu hanya membaca template Mankeu dengan nama lembar dan judul kolom yang sama persis, supaya angkanya tidak salah tempat.",
     "Mankeu only reads its own template with exactly the same sheet names and column headers, so figures never land in the wrong place."),
    (["Baca daftar masalahnya, misalnya Transaksi!A3 tanggal salah.",
      "Perbaiki sel itu di Excel. Tanggal ditulis TAHUN-BULAN-HARI, misalnya 2026-12-31.",
      "Jangan ganti nama lembar atau judul kolom. Kalau ragu, unduh template baru dan salin isinya."],
     ["Read the list of problems, for example Transaksi!A3 wrong date.",
      "Fix that cell in Excel. Dates are written YEAR-MONTH-DAY, for example 2026-12-31.",
      "Do not rename sheets or headers. If unsure, download a new template and copy your data in."]))
art("faq_stock",
    ("Kenapa bahan tidak tampil di cabang lain?", "Why doesn't a material show in another branch?"),
    ("Bahan milik satu cabang hanya tampil di cabang itu, supaya stoknya tidak tercampur.",
     "A material that belongs to one branch only shows there, so stock stays apart."),
    (["Buka cabang tempat bahan itu dibuat.",
      "Untuk bahan yang dipakai bersama, tambahkan sebagai Semua cabang."],
     ["Open the branch where it was added.",
      "For shared materials, add them as All branches."]))


def xml_escape(text):
    text = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    text = text.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    return text


def write(path, lang):
    s = open(path, encoding="utf-8").read()
    start, end = "    <!-- GUIDE:BEGIN generated by docs/guide/help_strings.py -->\n", "    <!-- GUIDE:END -->\n"
    s = re.sub(re.escape(start) + ".*?" + re.escape(end), "", s, flags=re.S)
    body = "".join(f'    <string name="{k}">{xml_escape(v[lang])}</string>\n' for k, v in S.items())
    s = s.replace("</resources>", start + body + end + "</resources>")
    open(path, "w", encoding="utf-8", newline="").write(s)


if __name__ == "__main__":
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "res")
    write(os.path.join(root, "values", "strings.xml"), 0)
    write(os.path.join(root, "values-en", "strings.xml"), 1)
    print(len(S), "strings")
