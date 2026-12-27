package com.mankeu.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mankeu.R
import com.mankeu.domain.MonthProfit

/** Why this month's profit is an estimate and what makes it exact; null when it is exact (DEC-059). */
@Composable
internal fun MonthProfit.estimateNote(): String? = when {
    !estimated -> null
    salesWithoutCostCount == 0 -> stringResource(R.string.profit_estimate_category)
    hppGuessRupiah > 0 -> stringResource(R.string.profit_estimate_guess, hppGuessRupiah.toRupiah())
    else -> stringResource(R.string.profit_estimate_no_cost, salesWithoutCostRupiah.toRupiah())
}
