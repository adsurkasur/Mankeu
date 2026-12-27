package com.mankeu.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

/** [tradedHppRupiah] is the part of [hppRupiah] that belongs to goods bought to sell again. */
data class ProfitSale(
    val date: LocalDate,
    val revenueRupiah: Long,
    val hppRupiah: Long,
    val hppEstimated: Boolean,
    val unknownCostCount: Int = 0,
    val unknownCostRupiah: Long = 0,
    val tradedHppRupiah: Long = 0,
)
/**
 * A cash or credit purchase. [includedInHpp]: it buys goods or materials that are sold later (F2-8), so
 * it becomes a cost when they are sold, not when they are bought. [variable] (effective cost nature) only
 * splits the other expenses; both kinds reduce profit. [tradedGoods]: bought for one traded product.
 */
data class ProfitExpense(
    val date: LocalDate,
    val amountRupiah: Long,
    val includedInHpp: Boolean,
    val variable: Boolean = false,
    val uncertainCategoryCount: Int = 0,
    val tradedGoods: Boolean = false,
)
data class ProfitAsset(val date: LocalDate, val amountRupiah: Long, val usefulLifeMonths: Int)

/** One month's profit, the same rule for every business (DEC-059): what was sold minus what those goods cost, minus the other costs. */
data class MonthProfit(
    val month: YearMonth,
    val salesRupiah: Long,
    val otherIncomeRupiah: Long,
    /** Cost of what was sold, [hppGuessRupiah] included. */
    val hppRupiah: Long,
    /** Stand-in for sold goods whose cost nobody filled in; see [ProfitCalculator.guessedCost]. */
    val hppGuessRupiah: Long,
    /** Expenses not counted in HPP whose cost nature is not variable. */
    val fixedCostRupiah: Long,
    /** Expenses not counted in HPP but variable (transport, a service's materials): a cost all the same (F2-8). */
    val variableCostRupiah: Long,
    val depreciationRupiah: Long,
    val productionSpendRupiah: Long,
    val hppEstimatedIncluded: Boolean,
    val salesWithoutCostCount: Int = 0,
    val salesWithoutCostRupiah: Long = 0,
    val uncertainExpenseCategoryCount: Int = 0,
) {
    /** The figure stands on something the owner has not filled in; every screen says which. */
    val estimated get() = salesWithoutCostCount > 0 || uncertainExpenseCategoryCount > 0
    val otherCostRupiah get() = fixedCostRupiah + variableCostRupiah + depreciationRupiah
    val grossProfitRupiah get() = salesRupiah - hppRupiah
    val profitRupiah get() = grossProfitRupiah + otherIncomeRupiah - otherCostRupiah
    /** Positive: goods or materials bought this month that are not sold yet. Negative: older stock was sold. */
    val productionVarianceRupiah get() = productionSpendRupiah - hppRupiah

    /**
     * Sales at which this month's profit is exactly zero, at this month's own margin: 0 when other income
     * already covers the costs, null while nothing is sold or goods sell at or below their cost.
     */
    val breakEvenSalesRupiah: Long? get() {
        if (salesRupiah <= 0 || grossProfitRupiah <= 0) return null
        val toCover = (otherCostRupiah - otherIncomeRupiah).coerceAtLeast(0)
        return BigDecimal.valueOf(toCover).multiply(BigDecimal.valueOf(salesRupiah))
            .divide(BigDecimal.valueOf(grossProfitRupiah), 0, RoundingMode.CEILING).longValueExact()
    }
}

/** Everything profit is computed from, for one Realisasi book. Rows may be pre-summed per month. */
data class ProfitInputs(
    val sales: List<ProfitSale>,
    val otherIncome: List<Pair<LocalDate, Long>>,
    val expenses: List<ProfitExpense>,
    val assets: List<ProfitAsset>,
) {
    /**
     * Every month from the first dated row to the later of the last dated row and [through] (normally
     * today's month), in order: an asset keeps wearing after the last record (F2-8 fix round). No rows, no months.
     */
    fun months(through: YearMonth = YearMonth.now()): List<MonthProfit> {
        val dated = sales.map { it.date } + otherIncome.map { it.first } + expenses.map { it.date } + assets.map { it.date }
        if (dated.isEmpty()) return emptyList()
        val first = YearMonth.from(dated.min())
        val last = maxOf(YearMonth.from(dated.max()), through)
        return generateSequence(first) { it.plusMonths(1).takeIf { next -> !next.isAfter(last) } }
            .map(::month).toList()
    }

    fun month(month: YearMonth): MonthProfit = ProfitCalculator.month(month, sales, otherIncome, expenses, assets)
}

/** Profit from data, not postings (Fase 2, F2-1 as corrected by F2-8). Payments of notes and debts are neither revenue nor cost. */
object ProfitCalculator {
    /** The one depreciation rule: amount / life (integer division) from the purchase month for [lifeMonths] months. */
    fun depreciation(month: YearMonth, bought: YearMonth, amountRupiah: Long, lifeMonths: Int): Long =
        if (!month.isBefore(bought) && month.isBefore(bought.plusMonths(lifeMonths.toLong()))) amountRupiah / lifeMonths else 0L

    /**
     * What sold goods without a cost are taken to have cost (DEC-059): this month's spending on goods and
     * materials that no known cost already covers, never more than those goods sold for. So an owner who
     * only writes down sales and shopping still gets a sensible profit, and one unpriced line in a
     * priced business moves it by no more than that line.
     */
    fun guessedCost(unknownSalesRupiah: Long, materialSpendRupiah: Long, knownMaterialHppRupiah: Long): Long =
        minOf(unknownSalesRupiah, (materialSpendRupiah - knownMaterialHppRupiah).coerceAtLeast(0))

    fun month(
        month: YearMonth,
        sales: List<ProfitSale>,
        otherIncome: List<Pair<LocalDate, Long>>,
        expenses: List<ProfitExpense>,
        assets: List<ProfitAsset>,
    ): MonthProfit {
        val s = sales.filter { YearMonth.from(it.date) == month }
        val e = expenses.filter { YearMonth.from(it.date) == month }
        val known = s.sumOf { it.hppRupiah }
        val unknown = s.sumOf { it.unknownCostRupiah }
        // A traded product's own purchases never stand in for something else: they wait for its own sales.
        val guess = guessedCost(unknown, e.filter { it.includedInHpp && !it.tradedGoods }.sumOf { it.amountRupiah }, known - s.sumOf { it.tradedHppRupiah })
        return MonthProfit(
            month = month,
            salesRupiah = s.sumOf { it.revenueRupiah },
            otherIncomeRupiah = otherIncome.filter { YearMonth.from(it.first) == month }.sumOf { it.second },
            hppRupiah = known + guess,
            hppGuessRupiah = guess,
            fixedCostRupiah = e.filter { !it.includedInHpp && !it.variable }.sumOf { it.amountRupiah },
            variableCostRupiah = e.filter { !it.includedInHpp && it.variable }.sumOf { it.amountRupiah },
            depreciationRupiah = assets.sumOf { depreciation(month, YearMonth.from(it.date), it.amountRupiah, it.usefulLifeMonths) },
            productionSpendRupiah = e.filter { it.includedInHpp }.sumOf { it.amountRupiah },
            hppEstimatedIncluded = s.any { it.hppEstimated },
            salesWithoutCostCount = s.sumOf { it.unknownCostCount },
            salesWithoutCostRupiah = unknown,
            uncertainExpenseCategoryCount = e.sumOf { it.uncertainCategoryCount },
        )
    }
}
