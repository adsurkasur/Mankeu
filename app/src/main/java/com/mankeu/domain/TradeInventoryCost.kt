package com.mankeu.domain

import java.math.BigDecimal
import java.math.BigInteger

/** Exact rational arithmetic prevents a repeating average from changing half-up rupiah rounding. */
private data class ExactRatio private constructor(val numerator: BigInteger, val denominator: BigInteger) {
    companion object {
        fun of(numerator: BigInteger, denominator: BigInteger = BigInteger.ONE): ExactRatio {
            require(numerator.signum() >= 0 && denominator.signum() > 0)
            val gcd = numerator.gcd(denominator)
            return ExactRatio(numerator / gcd, denominator / gcd)
        }
        fun of(value: Long) = of(BigInteger.valueOf(value))
        fun of(value: BigDecimal): ExactRatio {
            require(value.signum() >= 0)
            val decimal = value.stripTrailingZeros()
            return if (decimal.scale() >= 0) of(decimal.unscaledValue(), BigInteger.TEN.pow(decimal.scale()))
            else of(decimal.unscaledValue() * BigInteger.TEN.pow(-decimal.scale()))
        }
    }
    operator fun plus(other: ExactRatio) = of(numerator * other.denominator + other.numerator * denominator, denominator * other.denominator)
    operator fun times(other: ExactRatio) = of(numerator * other.numerator, denominator * other.denominator)
    operator fun div(other: ExactRatio): ExactRatio {
        require(other.numerator.signum() > 0)
        return of(numerator * other.denominator, denominator * other.numerator)
    }
    fun roundRupiah(): Long {
        val (whole, remainder) = numerator.divideAndRemainder(denominator)
        val rounded = if (remainder * BigInteger.valueOf(2L) >= denominator) whole + BigInteger.ONE else whole
        require(rounded <= BigInteger.valueOf(Long.MAX_VALUE)) { "Modal barang terlalu besar." }
        return rounded.toLong()
    }
}

/**
 * Moving weighted average for physical traded inventory, in base units and integer rupiah.
 * [quantity] may go below zero: goods sold before their purchase was recorded (DEC-058).
 */
class TradeInventoryCost private constructor(
    val quantity: BigDecimal,
    private val average: ExactRatio?,
) {
    companion object {
        fun empty() = TradeInventoryCost(BigDecimal.ZERO, null)
    }

    /** A purchase adds its total cost, keeping unknown opening inventory unknown. */
    fun purchase(amount: BigDecimal, totalRupiah: Long): TradeInventoryCost {
        require(amount.signum() > 0 && totalRupiah >= 0)
        val nextQuantity = quantity.add(amount)
        val nextAverage = if (quantity.signum() <= 0) {
            ExactRatio.of(totalRupiah) / ExactRatio.of(amount)
        } else average?.let { (it * ExactRatio.of(quantity) + ExactRatio.of(totalRupiah)) / ExactRatio.of(nextQuantity) }
        return TradeInventoryCost(nextQuantity, nextAverage)
    }

    /** A count preserves the known average; a positive count with no cost remains unknown. */
    fun count(amount: BigDecimal): TradeInventoryCost {
        require(amount.signum() >= 0)
        return TradeInventoryCost(amount, average)
    }

    fun unitCostRupiah(): Long? = average?.roundRupiah()

    /**
     * Cost is rounded once for the entire line, and null when the price is unknown. Selling past the
     * recorded stock keeps the last known average instead of losing the cost of the whole line.
     */
    fun sell(amount: BigDecimal): TradeSaleCost {
        require(amount.signum() > 0)
        val cost = average?.let { (it * ExactRatio.of(amount)).roundRupiah() }
        return TradeSaleCost(cost, TradeInventoryCost(quantity.subtract(amount), average))
    }
}

data class TradeSaleCost(val costRupiah: Long?, val remaining: TradeInventoryCost) {
    val known: Boolean get() = costRupiah != null
}

/** Declared in the order they count within one day; see [tradeSaleCosts]. */
enum class TradeStepKind { BUY, SELL, COUNT }

/** One purchase, note line or stock count of a traded product, in base units. */
data class TradeStep(val id: String, val kind: TradeStepKind, val day: Long, val recordedAt: Long, val quantity: BigDecimal, val amountRupiah: Long = 0)

/**
 * The cost of every [TradeStepKind.SELL] step by its id, null where the price is unknown (DEC-058).
 * It depends only on what the records say, not on the order they were typed in: a day's purchases
 * come before its sales, except across a stock count, which holds from the moment it was made.
 */
fun tradeSaleCosts(steps: List<TradeStep>): Map<String, Long?> {
    val counts = steps.filter { it.kind == TradeStepKind.COUNT }.groupBy { it.day }
    val ordered = steps.sortedWith(
        compareBy({ it.day }, { step -> counts[step.day].orEmpty().count { it.recordedAt < step.recordedAt } }, { it.kind }, { it.recordedAt }, { it.id }),
    )
    var state = TradeInventoryCost.empty()
    return buildMap {
        ordered.forEach { step ->
            state = when (step.kind) {
                TradeStepKind.BUY -> state.purchase(step.quantity, step.amountRupiah)
                TradeStepKind.COUNT -> state.count(step.quantity)
                TradeStepKind.SELL -> state.sell(step.quantity).also { put(step.id, it.costRupiah) }.remaining
            }
        }
    }
}
