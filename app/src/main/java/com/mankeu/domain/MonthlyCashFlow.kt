package com.mankeu.domain

import java.time.YearMonth

data class MonthlyCashFlow(
    val month: YearMonth,
    val operatingRupiah: Long,
    val investingRupiah: Long,
    val financingRupiah: Long,
    val netRupiah: Long,
    val cumulativeRupiah: Long,
)
