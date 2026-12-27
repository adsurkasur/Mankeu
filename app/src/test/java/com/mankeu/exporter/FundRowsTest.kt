package com.mankeu.exporter

import com.mankeu.data.FinancialEventEntity
import com.mankeu.domain.FinancialEventType
import com.mankeu.domain.MonthlySummary
import com.mankeu.domain.ProfitInputs
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class FundRowsTest {
    private val october = YearMonth.of(2026, 10)
    private fun event(type: FinancialEventType, amount: Long, category: String, month: Int = 10) = FinancialEventEntity(
        id = "$category$amount", businessId = "b", projectId = "p", bookId = "k", type = type.name, amountRupiah = amount,
        dateEpochDay = LocalDate.of(2026, month, 5).toEpochDay(), description = category, category = category,
        cashFlowRole = "OPERATING", createdAtEpochMillis = 0,
    )

    /** The report a lender reads must add up: opening money, plus everything in, minus everything out, is the closing money. */
    @Test fun `the money rows add up to the closing balance and keep the owner's money apart`() {
        val month = MonthlySummary(
            profit = ProfitInputs(emptyList(), listOf(LocalDate.of(2026, 10, 8) to 50_000L), emptyList(), emptyList()).month(october),
            moneyInRupiah = 2_050_000, moneyOutRupiah = 700_000, cashOnHandRupiah = 5_150_000, receivableRupiah = 0, payableRupiah = 0,
            totalCashInRupiah = 3_050_000, totalCashOutRupiah = 1_400_000, capitalInRupiah = 1_000_000, drawingRupiah = 300_000, assetSpendRupiah = 400_000,
        )
        val rows = month.fundRows(listOf(
            event(FinancialEventType.CASH_EXPENSE, 400_000, "Bahan"), event(FinancialEventType.CASH_EXPENSE, 100_000, "Bahan"),
            event(FinancialEventType.CASH_EXPENSE, 150_000, ""), event(FinancialEventType.CASH_EXPENSE, 999, "Bahan", month = 9),
            event(FinancialEventType.CREDIT_PURCHASE, 77_000, "Bahan"), // not paid yet, so no money moved
        ))
        assertEquals(5_150_000L, rows.sumOf { it.second ?: 0 })
        assertEquals(
            listOf("Uang di awal bulan" to 3_500_000L, "Masuk" to null, "Dari penjualan" to 2_000_000L, "Dari pemasukan lain" to 50_000L, "Dari pemilik (tambahan modal)" to 1_000_000L,
                "Keluar" to null, "Bahan" to -500_000L, "Lain-lain" to -150_000L, "Pengeluaran usaha lainnya" to -50_000L, "Beli alat" to -400_000L, "Untuk pemilik (pribadi)" to -300_000L),
            rows,
        )
    }
}
