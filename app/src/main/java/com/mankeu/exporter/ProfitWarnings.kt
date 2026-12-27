package com.mankeu.exporter

import com.mankeu.domain.MonthProfit
import java.text.NumberFormat
import java.util.Locale

/** The same three reasons as the screens' estimateNote (DEC-059); null when the profit is exact. */
internal fun MonthProfit.estimateNote(): String? {
    fun rupiah(value: Long) = "Rp" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(value)
    return when {
        !estimated -> null
        salesWithoutCostCount == 0 -> "Perkiraan: ada belanja yang kategorinya belum jelas."
        hppGuessRupiah > 0 -> "Perkiraan: modal sebagian barang belum diisi, jadi dipakai belanja bahan bulan ini sebesar ${rupiah(hppGuessRupiah)}."
        else -> "Perkiraan: ada penjualan ${rupiah(salesWithoutCostRupiah)} yang modal barangnya belum diisi, jadi untung sebenarnya bisa lebih kecil."
    }
}
