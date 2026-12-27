package com.mankeu.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class TradeInventoryCostTest {
    private fun q(value: String) = BigDecimal(value)

    @Test fun weightedAverageChangesOnlyWithPurchases() {
        var state = TradeInventoryCost.empty()
        state = state.purchase(q("10"), 100_000)
        state = state.purchase(q("10"), 200_000)
        val sale = state.sell(q("5"))
        assertEquals(75_000L, sale.costRupiah)
        assertTrue(sale.known)
        state = sale.remaining.purchase(q("5"), 100_000)
        assertEquals(16_250L, state.unitCostRupiah())
        assertEquals(32_500L, state.sell(q("2")).costRupiah)
    }

    @Test fun unknownOpeningStockDoesNotPretendToHaveZeroCost() {
        var state = TradeInventoryCost.empty().count(q("3"))
        state = state.purchase(q("2"), 20_000)
        val sale = state.sell(q("1"))
        assertFalse(sale.known)
        assertEquals(null, sale.costRupiah)
    }

    @Test fun zeroCountClearsUnknownCostAndNextPurchaseEstablishesIt() {
        val state = TradeInventoryCost.empty().count(q("3")).count(q("0")).purchase(q("2"), 20_000)
        assertEquals(10_000L, state.unitCostRupiah())
        assertTrue(state.sell(q("1")).known)
    }

    @Test fun fractionalQuantityRoundsOnceForTheWholeSale() {
        val state = TradeInventoryCost.empty().purchase(q("3"), 100)
        assertEquals(67L, state.sell(q("2")).costRupiah)
        assertEquals(33L, state.unitCostRupiah())
    }

    @Test fun repeatingAverageRoundsAnExactHalfUp() {
        val state = TradeInventoryCost.empty().purchase(q("47"), 1)
        assertEquals(1L, state.sell(q("23.5")).costRupiah)
    }

    @Test fun knownZeroCostRemainsKnown() {
        val sale = TradeInventoryCost.empty().purchase(q("2"), 0).sell(q("1"))
        assertTrue(sale.known)
        assertEquals(0L, sale.costRupiah)
    }

    /** DEC-058: one bottle more than was recorded must not lose the cost of the whole line. */
    @Test fun sellingPastTheRecordedStockKeepsTheKnownPrice() {
        val sale = TradeInventoryCost.empty().purchase(q("10"), 50_000).sell(q("11"))
        assertEquals(55_000L, sale.costRupiah)
        val restocked = sale.remaining.purchase(q("24"), 240_000)
        assertEquals(0, q("23").compareTo(restocked.quantity))
        assertEquals(10_000L, restocked.unitCostRupiah())
    }

    private fun buy(id: String, day: Long, at: Long, quantity: String, total: Long) = TradeStep(id, TradeStepKind.BUY, day, at, q(quantity), total)
    private fun sell(id: String, day: Long, at: Long, quantity: String) = TradeStep(id, TradeStepKind.SELL, day, at, q(quantity))
    private fun count(id: String, day: Long, at: Long, quantity: String) = TradeStep(id, TradeStepKind.COUNT, day, at, q(quantity))

    @Test fun costsDoNotDependOnTheOrderRecordsWereTypedIn() {
        val inOrder = listOf(buy("b1", 1, 10, "10", 50_000), sell("s1", 2, 20, "2"), sell("s2", 3, 30, "1"))
        val lateEntry = listOf(sell("s2", 3, 10, "1"), sell("s1", 2, 20, "2"), buy("b1", 1, 30, "10", 50_000))
        assertEquals(mapOf("s1" to 10_000L, "s2" to 5_000L), tradeSaleCosts(inOrder))
        assertEquals(tradeSaleCosts(inOrder), tradeSaleCosts(lateEntry))
    }

    @Test fun aPurchaseRecordedAfterTheSameDaysSaleStillPricesIt() {
        assertEquals(mapOf("s" to 5_000L), tradeSaleCosts(listOf(sell("s", 1, 10, "1"), buy("b", 1, 20, "10", 50_000))))
    }

    @Test fun aSaleBeforeAnyPurchaseHasNoCost() {
        assertEquals(mapOf("s1" to null, "s2" to 5_000L), tradeSaleCosts(listOf(sell("s1", 1, 10, "1"), buy("b", 2, 20, "10", 50_000), sell("s2", 2, 30, "1"))))
    }

    /** The count says what was there at that moment, so a purchase typed after it adds to it. */
    @Test fun aCountHoldsFromTheMomentItWasMade() {
        val steps = listOf(buy("b1", 1, 10, "10", 50_000), count("c", 1, 20, "4"), buy("b2", 1, 30, "4", 40_000), sell("s", 1, 40, "8"))
        assertEquals(mapOf("s" to 60_000L), tradeSaleCosts(steps))
    }
}
