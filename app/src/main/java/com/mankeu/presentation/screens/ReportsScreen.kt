package com.mankeu.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mankeu.R
import com.mankeu.data.CategoryTotalRow
import com.mankeu.domain.MonthlySummary
import com.mankeu.presentation.AppUiState
import com.mankeu.presentation.LocalMankeuSemanticColors
import com.mankeu.presentation.MankeuCard
import com.mankeu.presentation.MankeuType
import com.mankeu.presentation.Space
import com.mankeu.presentation.appLocale
import com.mankeu.presentation.components.EmptyCard
import com.mankeu.presentation.components.MeterRow
import com.mankeu.presentation.components.MonthBars
import com.mankeu.presentation.components.SkeletonHero
import com.mankeu.presentation.components.SkeletonListItem
import com.mankeu.presentation.components.form.ListRowField
import com.mankeu.presentation.estimateNote
import com.mankeu.presentation.guide.HelpArticle
import com.mankeu.presentation.guide.LocalOpenHelp
import com.mankeu.presentation.toRupiah
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * Laporan (DEC-060): one page about one month, each card answering one question an owner asks, in the order they
 * ask it. Untung atau rugi, dan membaik? Dari mana? Uangnya ke mana? Harus jualan berapa? Paling banyak keluar
 * untuk apa? Every figure is a [MonthlySummary]; nothing is entered or stored here. The research behind the
 * choices is in `docs/design/DASAR_DESAIN.md`.
 */
@Composable
fun ReportsScreen(
    state: AppUiState,
    onRecordTransaction: () -> Unit = {},
    onOpenProducts: () -> Unit = {},
    onExport: () -> Unit = {},
) {
    var picked by rememberSaveable(state.selectedProjectId) { mutableStateOf<String?>(null) }
    val months = state.monthlySummaries
    val month = months.firstOrNull { it.month.toString() == picked } ?: state.thisMonth

    LazyColumn(
        contentPadding = PaddingValues(start = Space.Edge, end = Space.Edge, top = Space.Edge, bottom = Space.Section),
        verticalArrangement = Arrangement.spacedBy(Space.Edge),
    ) {
        // The month has not arrived yet: placeholders, never a column of Rp0.
        if (state.isLoading || (state.selectedProjectId != null && month == null)) {
            item(key = "reports_skeleton_hero") { SkeletonHero() }
            items(2, key = { "reports_skeleton_$it" }) { SkeletonListItem() }
            return@LazyColumn
        }
        if (month == null || (state.eventCount == 0 && state.sales.isEmpty())) {
            item(key = "reports_empty") {
                EmptyCard(
                    title = stringResource(R.string.reports_empty_title),
                    body = stringResource(R.string.reports_empty_body),
                    action = stringResource(R.string.reports_empty_action),
                    onAction = onRecordTransaction,
                )
            }
            return@LazyColumn
        }
        item(key = "report_profit") {
            ProfitOfMonth(month, months) { picked = it.toString() }
        }
        item(key = "report_source") { ProfitSource(month) }
        item(key = "report_money") { MoneyOfMonth(month) }
        item(key = "report_minimum") { MinimumSales(month, onOpenProducts) }
        item(key = "report_spending") { Spending(state.categoryTotals.filter { it.month == month.month.toString() }) }
        item(key = "report_export") {
            ListRowField(stringResource(R.string.report_export), "", onExport, supporting = stringResource(R.string.report_export_hint))
        }
    }
}

@Composable
private fun MonthlySummary.name(): String = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", appLocale()))

/** "Rugi Rp566.000", never "Untung -Rp566.000". */
@Composable
internal fun profitWords(profit: Long): String =
    if (profit < 0) stringResource(R.string.report_loss_value, (-profit).toRupiah()) else stringResource(R.string.report_profit_value, profit.toRupiah())

/** Up or down against last month, but only once the month is over: on the 3rd every month looks like a collapse. */
@Composable
internal fun ProfitComparison(month: MonthlySummary, last: MonthlySummary?, now: YearMonth = YearMonth.now()) {
    val semantic = LocalMankeuSemanticColors.current
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val diff = last?.let { month.profitRupiah - it.profitRupiah } ?: return
    val (text, color) = when {
        month.month >= now -> stringResource(R.string.profit_last_month, profitWords(last.profitRupiah)) to quiet
        diff > 0 -> stringResource(R.string.home_vs_last_up, diff.toRupiah()) to semantic.success
        diff < 0 -> stringResource(R.string.home_vs_last_down, (-diff).toRupiah()) to semantic.danger
        else -> stringResource(R.string.home_vs_last_same) to quiet
    }
    Text(text, style = MankeuType.Caption, color = color)
}

@Composable
private fun ProfitOfMonth(month: MonthlySummary, months: List<MonthlySummary>, onSelect: (YearMonth) -> Unit) {
    val semantic = LocalMankeuSemanticColors.current
    val profit = month.profitRupiah
    MankeuCard {
        Column {
            Text(
                stringResource(if (profit < 0) R.string.report_loss_of else R.string.report_profit_of, month.name()),
                style = MankeuType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                kotlin.math.abs(profit).toRupiah(), style = MankeuType.Figure,
                color = if (profit > 0) semantic.success else if (profit < 0) semantic.danger else MaterialTheme.colorScheme.onSurface,
            )
            ProfitComparison(month, months.firstOrNull { it.month == month.month.minusMonths(1) })
        }
        MonthBars(months.associate { it.month to it.profitRupiah }, month.month, onSelect)
        month.profit.estimateNote()?.let { Text(it, style = MankeuType.Caption, color = semantic.warning) }
    }
}

@Composable
private fun CardTitle(text: String) = Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

/** [sign] is what the row does to the total under it: "+" adds, "−" takes away. */
@Composable
internal fun SumRow(label: String, amount: Long, sign: String = "", total: Boolean = false, dot: Color? = null) {
    val weight = if (total) FontWeight.Bold else FontWeight.Normal
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.Small), verticalAlignment = Alignment.CenterVertically) {
        if (dot != null) Box(Modifier.size(10.dp).background(dot, CircleShape))
        Text(label, style = MankeuType.Body, fontWeight = weight, modifier = Modifier.weight(1f))
        Text((if (sign.isEmpty()) "" else "$sign ") + amount.toRupiah(), style = MankeuType.Body, fontWeight = weight, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun Learn(article: HelpArticle, label: Int) {
    val open = LocalOpenHelp.current
    TextButton(onClick = { open(article) }, contentPadding = PaddingValues(0.dp)) { Text(stringResource(label)) }
}

/** Where the profit comes from: what each Rp10.000 of sales turned into, then the sum itself. */
@Composable
private fun ProfitSource(month: MonthlySummary) {
    val semantic = LocalMankeuSemanticColors.current
    val goods = MaterialTheme.colorScheme.primary
    val costs = semantic.warning
    MankeuCard {
        CardTitle(stringResource(R.string.report_source_title))
        val profit = month.profitRupiah
        if (month.salesRupiah > 0 && profit > 0 && month.otherIncomeRupiah == 0L) {
            val whole = (month.hppRupiah + month.otherCostRupiah + profit).toFloat()
            Row(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(month.hppRupiah to goods, month.otherCostRupiah to costs, profit to semantic.success).filter { it.first > 0 }
                    .forEach { (value, color) -> Box(Modifier.weight(value / whole).fillMaxHeight().background(color)) }
            }
            Text(stringResource(R.string.report_per_ten_thousand, (profit * 10_000 / month.salesRupiah).toRupiah()), style = MankeuType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Space.Small)) {
            SumRow(stringResource(R.string.home_breakdown_sales), month.salesRupiah)
            if (month.otherIncomeRupiah != 0L) SumRow(stringResource(R.string.home_breakdown_other_income), month.otherIncomeRupiah, "+")
            SumRow(stringResource(R.string.report_goods_cost), month.hppRupiah, "−", dot = goods)
            SumRow(stringResource(R.string.report_other_cost), month.otherCostRupiah, "−", dot = costs)
            HorizontalDivider()
            SumRow(stringResource(if (profit < 0) R.string.report_loss else R.string.home_breakdown_profit), kotlin.math.abs(profit), total = true, dot = if (profit < 0) semantic.danger else semantic.success)
        }
        Learn(HelpArticle.LEARN_COST, R.string.report_learn_cost)
    }
}

/** The drawer from the first to the last day, and on demand every reason it did not move by the profit. */
@Composable
private fun MoneyOfMonth(month: MonthlySummary) {
    var why by rememberSaveable { mutableStateOf(false) }
    MankeuCard {
        CardTitle(stringResource(R.string.report_money_title))
        Column(verticalArrangement = Arrangement.spacedBy(Space.Small)) {
            SumRow(stringResource(R.string.report_money_start), month.cashOnHandRupiah - month.cashChangeRupiah)
            // The business's money and the owner's apart, as the BI/IAI guideline for sole owners asks.
            SumRow(stringResource(R.string.report_money_in_business), month.totalCashInRupiah - month.capitalInRupiah, "+")
            if (month.capitalInRupiah != 0L) SumRow(stringResource(R.string.report_bridge_capital), month.capitalInRupiah, "+")
            SumRow(stringResource(R.string.report_money_out_business), month.totalCashOutRupiah - month.drawingRupiah, "−")
            if (month.drawingRupiah != 0L) SumRow(stringResource(R.string.report_bridge_personal), month.drawingRupiah, "−")
            HorizontalDivider()
            SumRow(stringResource(if (month.month >= YearMonth.now()) R.string.report_money_now else R.string.report_money_end), month.cashOnHandRupiah, total = true)
        }
        if (month.cashChangeRupiah != month.profitRupiah) {
            TextButton(onClick = { why = !why }, contentPadding = PaddingValues(0.dp)) { Text(stringResource(R.string.report_why_differs)) }
            if (why) ProfitToMoney(month)
        }
    }
}

/** Profit turned into the change in money, one line per reason; the lines always add up (MonthlySummaryTest). */
@Composable
private fun ColumnScope.ProfitToMoney(month: MonthlySummary) {
    @Composable
    fun line(amount: Long, more: Int, less: Int) {
        if (amount > 0) SumRow(stringResource(more), amount, "+")
        if (amount < 0) SumRow(stringResource(less), -amount, "−")
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.Small)) {
        SumRow(stringResource(if (month.profitRupiah < 0) R.string.report_loss else R.string.home_breakdown_profit), kotlin.math.abs(month.profitRupiah), if (month.profitRupiah < 0) "−" else "")
        line(-month.productionVarianceRupiah, R.string.report_bridge_old_stock, R.string.report_bridge_new_stock)
        line(-month.unpaidSalesRupiah, R.string.report_bridge_old_bills, R.string.report_bridge_unpaid_sales)
        line(month.unpaidPurchasesRupiah, R.string.report_bridge_unpaid_purchases, R.string.report_bridge_old_debts)
        line(month.profit.depreciationRupiah, R.string.report_bridge_wear, R.string.report_bridge_wear)
        line(-month.assetSpendRupiah, R.string.report_bridge_tools, R.string.report_bridge_tools)
        line(month.capitalInRupiah, R.string.report_bridge_capital, R.string.report_bridge_capital)
        line(-month.drawingRupiah, R.string.report_bridge_personal, R.string.report_bridge_personal)
        HorizontalDivider()
        val change = month.cashChangeRupiah
        SumRow(stringResource(if (change < 0) R.string.report_money_down else R.string.report_money_up), kotlin.math.abs(change), total = true)
    }
    Learn(HelpArticle.LEARN_PROFIT, R.string.report_learn_profit)
}

@Composable
private fun MinimumSales(month: MonthlySummary, onOpenProducts: () -> Unit) {
    val semantic = LocalMankeuSemanticColors.current
    val minimum = month.profit.breakEvenSalesRupiah
    MankeuCard {
        CardTitle(stringResource(R.string.report_minimum_title))
        when {
            month.salesRupiah <= 0 -> Text(stringResource(R.string.report_minimum_no_sales), style = MankeuType.Body)
            minimum == null -> {
                Text(stringResource(R.string.report_minimum_no_margin), style = MankeuType.Body, color = semantic.danger)
                TextButton(onClick = onOpenProducts, contentPadding = PaddingValues(0.dp)) { Text(stringResource(R.string.report_minimum_check_price)) }
            }
            minimum == 0L -> Text(stringResource(R.string.report_minimum_no_costs), style = MankeuType.Body)
            else -> {
                val left = minimum - month.salesRupiah
                MeterRow(
                    label = stringResource(R.string.report_minimum_label),
                    value = minimum.toRupiah(),
                    progress = month.salesRupiah.toFloat() / minimum,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    barColor = if (left <= 0) semantic.success else MaterialTheme.colorScheme.primary,
                    supporting = if (left <= 0) stringResource(R.string.report_minimum_passed, month.salesRupiah.toRupiah(), (-left).toRupiah())
                    else stringResource(R.string.report_minimum_short, month.salesRupiah.toRupiah(), left.toRupiah()),
                )
                Learn(HelpArticle.LEARN_MINIMUM, R.string.report_learn_minimum)
            }
        }
    }
}

/** The biggest spending first, as bars from one common edge: lengths compare at a glance, slices of a ring do not. */
@Composable
private fun Spending(rows: List<CategoryTotalRow>) {
    val other = stringResource(R.string.category_other)
    val shown = remember(rows, other) {
        val sorted = rows.groupBy { it.category.ifBlank { other } }.map { (name, r) -> name to r.sumOf { it.totalRupiah } }.filter { it.second > 0 }.sortedByDescending { it.second }
        if (sorted.size <= 6) sorted else sorted.take(5) + (other to sorted.drop(5).sumOf { it.second })
    }
    if (shown.isEmpty()) return
    val most = shown.maxOf { it.second }
    MankeuCard {
        CardTitle(stringResource(R.string.report_spending_title))
        shown.forEach { (name, amount) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SumRow(name, amount)
                Box(Modifier.fillMaxWidth(amount.toFloat() / most).height(6.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
            }
        }
    }
}
