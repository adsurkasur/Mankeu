package com.mankeu.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthBarsTest {
    @Test fun `the axis ends on the next round number above the tallest bar`() {
        val cases = mapOf(0L to 0L, -5L to 0L, 1L to 1L, 566_000L to 600_000L, 1_200_000L to 1_500_000L, 1_500_000L to 1_500_000L, 8_100_000L to 10_000_000L, 10_000_001L to 15_000_000L)
        for ((value, expected) in cases) assertEquals(value.toString(), expected, niceCeil(value))
        assertTrue((1L..5_000L).all { niceCeil(it) >= it })
    }

    @Test fun `axis labels are short and Indonesian`() {
        assertEquals(listOf("Rp0", "Rp600 rb", "Rp1,5 jt", "-Rp10 jt", "Rp2 M"), listOf(0L, 600_000L, 1_500_000L, -10_000_000L, 2_000_000_000L).map(::compactRupiah))
    }
}
