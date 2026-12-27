package com.mankeu.data

import com.mankeu.domain.ProductMovementType
import com.mankeu.domain.TradeStep
import com.mankeu.domain.TradeStepKind
import com.mankeu.domain.TransactionCalculation
import com.mankeu.domain.tradeSaleCosts
import java.math.BigDecimal

internal fun quantityOf(text: String): BigDecimal = TransactionCalculation.parseQuantity(text) ?: BigDecimal.ZERO

/**
 * Gives every sale of a traded product from [fromDay] on the cost its history now supports
 * (DEC-058). Called after any change to that history, so nothing in it has to be refused, and after
 * another phone's changes arrive (DEC-059): both phones hold the same rows, so both reach the same cost.
 * An imported note keeps the cost its file stated while there is no purchase to price it from.
 * ponytail: replays the product's whole history; start from a stored state if that gets slow.
 */
internal suspend fun FinanceDao.recostTrade(productId: String, fromDay: Long = Long.MIN_VALUE) {
    if (getProduct(productId)?.kind != "TRADED" || getRecipeLines(productId).isNotEmpty()) return
    val movements = getProductMovements(productId)
    if (countTradeConsignmentLines(productId) > 0 || movements.any { it.movementType != ProductMovementType.ADJUSTMENT.name }) {
        forgetTradeCosts(productId, fromDay)
        return
    }
    val sales = getTradeSaleLines(productId)
    val costs = tradeSaleCosts(
        getTradePurchaseHistory(productId).map { TradeStep(it.id, TradeStepKind.BUY, it.dateEpochDay, it.createdAtEpochMillis, it.quantityText.toBigDecimal(), it.amountRupiah) } +
            movements.map { TradeStep(it.id, TradeStepKind.COUNT, it.dateEpochDay, it.createdAtEpochMillis, it.quantityText.toBigDecimal()) } +
            sales.map { TradeStep(it.id, TradeStepKind.SELL, it.dateEpochDay, it.createdAtEpochMillis, quantityOf(it.quantityText) * quantityOf(it.contentText)) },
    )
    sales.filter { it.dateEpochDay >= fromDay }.forEach { line ->
        val cost = costs[line.id]
        if (cost == null && line.imported) return@forEach
        if (line.hppRupiah != (cost ?: 0L) || line.costKnown != (cost != null)) setSaleLineCost(line.id, cost ?: 0L, cost != null)
    }
}
