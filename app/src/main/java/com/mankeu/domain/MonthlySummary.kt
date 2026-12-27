package com.mankeu.domain

import java.time.YearMonth

/** A posting total and the month of its event; see [MonthlySummary.of]. */
data class MonthPosting(val month: YearMonth, val record: PostedRecord)

/**
 * The one summary of a month (U2, audit P7 "satu angka"). Beranda, Laporan, the BEP card, Komparasi and the
 * PDF/xlsx show these numbers and compute none of their own.
 *
 * Profit lines are [ProfitCalculator.month] ([profit]). Money in/out is this month's operating cash
 * (capital and assets stay outside those operating fields). totalCashIn/Out includes every CASH role
 * for reconciliation with complete Catatan days. Cash, receivable and payable are month-end balances.
 */
data class MonthlySummary(
    val profit: MonthProfit,
    val moneyInRupiah: Long,
    val moneyOutRupiah: Long,
    val cashOnHandRupiah: Long,
    /** What customers still owe on notes at month end. */
    val receivableRupiah: Long,
    /** What is still owed to suppliers at month end. */
    val payableRupiah: Long,
    /** All actual cash movement, including owner capital/drawing and assets (DEC-033). */
    val totalCashInRupiah: Long,
    val totalCashOutRupiah: Long,
    /** Money that moves without being sales or cost: owner capital, owner withdrawals, tools bought. */
    val capitalInRupiah: Long = 0,
    val drawingRupiah: Long = 0,
    val assetSpendRupiah: Long = 0,
) {
    val month: YearMonth get() = profit.month
    /** Note revenue after discount. */
    val salesRupiah get() = profit.salesRupiah
    val otherIncomeRupiah get() = profit.otherIncomeRupiah
    /** "Pendapatan": sales plus other income, the one sum every screen and export calls income. */
    val incomeRupiah get() = salesRupiah + otherIncomeRupiah
    val hppRupiah get() = profit.hppRupiah
    /** Every cost besides HPP: spend outside HPP categories (fixed or variable) and depreciation. */
    val otherCostRupiah get() = profit.otherCostRupiah
    val profitRupiah get() = profit.profitRupiah
    val productionSpendRupiah get() = profit.productionSpendRupiah
    val productionVarianceRupiah get() = profit.productionVarianceRupiah
    val salesWithoutCostCount get() = profit.salesWithoutCostCount
    val salesWithoutCostRupiah get() = profit.salesWithoutCostRupiah

    /**
     * Why cash did not move by the profit (DEC-059): [cashChangeRupiah] = profit + depreciation
     * - [productionVarianceRupiah] - [unpaidSalesRupiah] + [unpaidPurchasesRupiah]
     * - [assetSpendRupiah] + [capitalInRupiah] - [drawingRupiah], to the rupiah.
     */
    val cashChangeRupiah get() = totalCashInRupiah - totalCashOutRupiah
    /** Sold this month but not paid yet; negative when customers paid older notes. */
    val unpaidSalesRupiah get() = salesRupiah - (moneyInRupiah - otherIncomeRupiah)
    /** Bought this month but not paid yet; negative when older purchases were paid. */
    val unpaidPurchasesRupiah get() = profit.productionSpendRupiah + profit.fixedCostRupiah + profit.variableCostRupiah - moneyOutRupiah

    companion object {
        fun of(month: YearMonth, inputs: ProfitInputs, postings: List<MonthPosting>): MonthlySummary {
            val upToEnd = PostingReportCalculator.calculate(postings.filter { !it.month.isAfter(month) }.map { it.record })
            val inMonth = PostingReportCalculator.calculate(postings.filter { it.month == month }.map { it.record })
            val notesToDate = inputs.sales.filter { !YearMonth.from(it.date).isAfter(month) }.sumOf { it.revenueRupiah }
            val cash = CashTotals.fromPostings(postings.filter { it.month == month }
                .map { Posting(it.record.account, it.record.side, it.record.amountRupiah) })
            fun moved(role: CashFlowRole, side: PostingSide) = postings
                .filter { it.month == month && it.record.account == LedgerAccount.CASH && it.record.cashFlowRole == role && it.record.side == side }
                .sumOf { it.record.amountRupiah }
            return MonthlySummary(
                profit = inputs.month(month),
                moneyInRupiah = inMonth.operatingCashInRupiah,
                moneyOutRupiah = inMonth.operatingCashOutRupiah,
                cashOnHandRupiah = upToEnd.cashBalanceRupiah,
                // The postings hold minus what was paid on notes; the notes themselves post nothing (DEC-029 §2).
                receivableRupiah = notesToDate + upToEnd.receivableRupiah,
                payableRupiah = upToEnd.payableRupiah,
                totalCashInRupiah = cash.incomingRupiah,
                totalCashOutRupiah = cash.outgoingRupiah,
                capitalInRupiah = moved(CashFlowRole.FINANCING, PostingSide.DEBIT),
                drawingRupiah = moved(CashFlowRole.FINANCING, PostingSide.CREDIT),
                assetSpendRupiah = -inMonth.investingCashFlowRupiah,
            )
        }

        /** Every month from the first record (profit row or posting) through the later of the last one and [through]. */
        fun all(inputs: ProfitInputs, postings: List<MonthPosting>, through: YearMonth): List<MonthlySummary> {
            val months = inputs.months(through).map { it.month } + postings.map { it.month }
            if (months.isEmpty()) return emptyList()
            val last = maxOf(months.max(), through)
            // ponytail: O(months x rows); pre-sum per month if a book ever gets years of monthly rows.
            return generateSequence(months.min()) { it.plusMonths(1).takeIf { next -> !next.isAfter(last) } }
                .map { of(it, inputs, postings) }.toList()
        }
    }
}
