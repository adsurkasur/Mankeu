package com.mankeu.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mankeu.R
import com.mankeu.data.SaleRecord
import com.mankeu.domain.FinancialEventType
import com.mankeu.domain.ItemKind
import com.mankeu.domain.MonthlySummary
import com.mankeu.presentation.AppUiState
import com.mankeu.presentation.Destination
import com.mankeu.presentation.LocalMankeuSemanticColors
import com.mankeu.presentation.MankeuCard
import com.mankeu.presentation.MankeuType
import com.mankeu.presentation.Space
import com.mankeu.presentation.components.EmptyCard
import com.mankeu.presentation.components.NoticeCard
import com.mankeu.presentation.components.SkeletonHero
import com.mankeu.presentation.components.SkeletonListItem
import com.mankeu.presentation.components.form.ListRowField
import com.mankeu.presentation.guide.PracticeOffer
import com.mankeu.presentation.guide.HelpArticle
import com.mankeu.presentation.toRupiah
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Beranda (U4, plan ruling 4): answers "how is the business this month, and what do I do now".
 *
 * One main number (Untung bulan ini, tap for its four lines), the cash on hand, the three quick
 * actions, who has not paid yet by name, supplier debt when there is any, real low-stock warnings
 * and the way into Rencana usaha. Every money figure is this month's [MonthlySummary] (P7); the
 * charts and reconciliation lines live in Laporan.
 */
@Composable
fun HomeScreen(
    state: AppUiState,
    onNavigate: (Destination) -> Unit,
    onManageScope: () -> Unit,
    onOpenPlan: () -> Unit = {},
    /** Opens the entry form for a kind; OWNER_CAPITAL presets money in with the capital category. */
    onQuickRecord: (MoneyFormMode) -> Unit = {},
    /** Opens the Catatan note list on a filter. */
    onOpenBills: (NoteFilter) -> Unit = {},
    onNewSale: () -> Unit = {},
    /** Product picker, then the production sheet. */
    onProduce: () -> Unit = {},
    onNewProduct: () -> Unit = {},
    /** Kontak, searched on this name ("" = the whole list). U5 replaces it with the customer page. */
    onOpenContact: (String) -> Unit = {},
    /** A named Tagihan row opens that customer's page (U5). */
    onOpenCustomer: (String) -> Unit = {},
    /** Opens the existing local backup chooser from a fresh-install state. */
    onOpenBackup: () -> Unit = {},
    /** Records the gap "Cocokkan uang" found: the form for it, opened with the amount (negative = money out). */
    onRecordGap: (MoneyFormMode, Long) -> Unit = { _, _ -> },
    expanded: Boolean = false,
) {
    val month = state.thisMonth
    // A shop that only resells or serves has nothing to produce.
    val produce = onProduce.takeIf { state.products.isEmpty() || state.products.any { it.product.kind == ItemKind.MADE.name || it.recipe.isNotEmpty() } }
    var counting by rememberSaveable { mutableStateOf(false) }
    if (counting && month != null) {
        CashCountSheet(month.cashOnHandRupiah, onDismiss = { counting = false }, onSale = { counting = false; onNewSale() }) { mode, gap -> counting = false; onRecordGap(mode, gap) }
    }
    LazyColumn(
        contentPadding = PaddingValues(
            start = if (expanded) Space.Section else Space.Edge,
            end = if (expanded) Space.Section else Space.Edge,
            top = Space.Edge,
            bottom = Space.Section,
        ),
        verticalArrangement = Arrangement.spacedBy(Space.Edge),
    ) {
        // Loading, or the month has not arrived yet (U2 re-review N-1): placeholders, never zeros.
        if (state.isLoading || (state.projects.isNotEmpty() && month == null)) {
            item(key = "skeleton_hero") { SkeletonHero() }
            items(3, key = { "skeleton_$it" }) { SkeletonListItem() }
            return@LazyColumn
        }
        if (state.businesses.isEmpty()) {
            item(key = "empty_business") {
                EmptyCard(
                    stringResource(R.string.setup_business_title),
                    stringResource(R.string.setup_business_body),
                    stringResource(R.string.scope_add_business),
                    onManageScope,
                    learn = HelpArticle.START_SCOPE,
                )
            }
            item(key = "practice_new") { PracticeOffer() }
            item(key = "restore_existing_data") {
                TextButton(onClick = onOpenBackup, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.setup_restore_backup))
                }
            }
            return@LazyColumn
        }
        if (state.projects.isEmpty() || month == null) {
            item(key = "empty_project") {
                EmptyCard(
                    stringResource(R.string.setup_project_title),
                    stringResource(R.string.setup_project_body),
                    stringResource(R.string.scope_add_project),
                    onManageScope,
                    learn = HelpArticle.START_SCOPE,
                )
            }
            return@LazyColumn
        }
        // Nothing recorded yet: the first three steps instead of a column of Rp0.
        val noData = state.sales.isEmpty() && state.eventCount == 0 &&
            month.cashOnHandRupiah == 0L && month.moneyInRupiah == 0L && month.moneyOutRupiah == 0L
        if (noData) {
            item(key = "first_steps") {
                FirstSteps(
                    hasProduct = state.products.isNotEmpty(),
                    onNewProduct = onNewProduct,
                    onNewSale = onNewSale,
                    onSeeProfit = { onNavigate(Destination.REPORTS) },
                )
            }
            // Goods are bought before they are sold, so buying must be in reach as soon as there is a product.
            if (state.products.isNotEmpty()) item(key = "quick_actions_first") { QuickActions(onSell = onNewSale, onBuy = { onQuickRecord(MoneyFormMode.PURCHASE) }, onProduce = produce) }
            item(key = "practice") { PracticeOffer() }
            item(key = "plan_row_empty") { ListRowField(stringResource(R.string.home_plan_row), "", onOpenPlan) }
            return@LazyColumn
        }

        item(key = "profit_card") {
            val last = state.monthlySummaries.firstOrNull { it.month == month.month.minusMonths(1) }
            ProfitCard(month, last) { onNavigate(Destination.REPORTS) }
        }
        item(key = "cash_on_hand") {
            ListRowField(stringResource(R.string.home_cash_on_hand), month.cashOnHandRupiah.toRupiah(), { counting = true }, supporting = stringResource(R.string.home_cash_count_hint))
        }
        // A first-time owner who records sales but not the money already in the drawer sees a negative
        // balance and reads it as a loss (audit 2026-10-22): say why and offer the entry that fixes it.
        if (month.cashOnHandRupiah < 0 && state.monthlySummaries.all { it.capitalInRupiah == 0L }) {
            item(key = "negative_cash") {
                EmptyCard(
                    stringResource(R.string.home_negative_cash_title),
                    stringResource(R.string.home_negative_cash_body),
                    stringResource(R.string.home_negative_cash_action),
                    { onQuickRecord(MoneyFormMode.CAPITAL) },
                    learn = HelpArticle.FAQ_CASH_NEGATIVE,
                )
            }
        }
        item(key = "quick_actions") {
            QuickActions(
                onSell = onNewSale,
                onBuy = { onQuickRecord(MoneyFormMode.PURCHASE) },
                onProduce = produce,
            )
        }
        // "Who owes me now" (U4 review I-1, controller ruling): rows and total from one source, the open
        // notes dated up to today; Laporan keeps MonthlySummary's month-end receivable.
        val bills = customerBills(state.sales, LocalDate.now())
        if (bills.isNotEmpty()) {
            item(key = "bills_card") {
                BillsCard(
                    totalRupiah = bills.sumOf { it.outstandingRupiah },
                    bills = bills,
                    onOpenCustomer = onOpenCustomer,
                    onReceive = { onOpenBills(NoteFilter.OPEN) },
                )
            }
        }
        if (month.payableRupiah != 0L) {
            item(key = "payable_card") {
                // Neutral: the warning colour is kept for what customers owe, so two brown figures do not compete.
                MankeuCard(onClick = { onOpenContact("") }) {
                    Column {
                        Text(stringResource(R.string.home_payable_title), style = MankeuType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(month.payableRupiah.toRupiah(), style = MankeuType.Figure)
                    }
                }
            }
        }
        val low = state.stockItems.filter { it.isLowStock }
        items(low, key = { "low-" + it.id }) { item ->
            WarningRow(stringResource(R.string.home_low_stock, item.name, item.currentStock.toQuantityText(), item.unit)) {
                onNavigate(Destination.PRODUCTS)
            }
        }
        item(key = "plan_row") { ListRowField(stringResource(R.string.home_plan_row), "", onOpenPlan) }
        items(state.notices.take(3), key = { it.id }) { notice ->
            NoticeCard(notice.title, notice.explanation, Icons.Default.Info)
        }
    }
}

/** What one customer still owes on open notes, and how long the oldest of them has been open. [name] null = "Umum". */
internal data class CustomerBill(val name: String?, val outstandingRupiah: Long, val ageDays: Int, val contactId: String? = null)

/**
 * Open notes dated up to [today], grouped by customer, largest debt first. Notes without a customer are one
 * group ("Umum"); notes dated in the future are not owed yet. The Tagihan card's total is the sum of these.
 */
internal fun customerBills(sales: List<SaleRecord>, today: LocalDate): List<CustomerBill> =
    sales.filter { it.outstanding > 0 && it.sale.dateEpochDay <= today.toEpochDay() }
        .groupBy { it.contact?.id }
        .map { (_, notes) ->
            val oldest = LocalDate.ofEpochDay(notes.minOf { it.sale.dateEpochDay })
            CustomerBill(notes.first().contact?.name, notes.sumOf { it.outstanding }, ChronoUnit.DAYS.between(oldest, today).toInt().coerceAtLeast(0), notes.first().contact?.id)
        }
        .sortedByDescending { it.outstandingRupiah }

/** The one number an owner opens the app for. The sum behind it lives in Laporan, one tap away. */
@Composable
private fun ProfitCard(month: MonthlySummary, lastMonth: MonthlySummary?, onOpen: () -> Unit) {
    val semantic = LocalMankeuSemanticColors.current
    val profit = month.profitRupiah
    MankeuCard(onClick = onOpen) {
        // Label, figure and comparison read as one block; the card's 12 dp gap separates blocks.
        Column {
            Text(stringResource(if (profit < 0) R.string.home_loss else R.string.home_profit), style = MankeuType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                kotlin.math.abs(profit).toRupiah(),
                style = MankeuType.Figure,
                color = when {
                    profit > 0 -> semantic.success
                    profit < 0 -> semantic.danger
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
            ProfitComparison(month, lastMonth)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AmountLine(stringResource(R.string.home_breakdown_sales), month.salesRupiah)
            AmountLine(stringResource(R.string.home_all_costs), month.hppRupiah + month.otherCostRupiah)
        }
        if (month.profit.estimated) Text(stringResource(R.string.home_profit_estimate), style = MankeuType.Caption, color = semantic.warning)
    }
}

/**
 * "Cocokkan uang": count the drawer, compare with the records, and record what is missing. The one bookkeeping
 * habit that measurably helped small owners (Drexler, Fischer & Schoar 2014), so it is two taps, not a report.
 */
@Composable
internal fun CashCountSheet(recorded: Long, onDismiss: () -> Unit, onSale: () -> Unit, onRecord: (MoneyFormMode, Long) -> Unit) {
    var counted by rememberSaveable { mutableStateOf<Long?>(null) }
    val gap = counted?.minus(recorded)
    com.mankeu.presentation.components.MankeuSheet(
        title = stringResource(R.string.cash_count_title), onDismiss = onDismiss, onConfirm = onDismiss,
        confirmLabel = stringResource(R.string.action_done),
    ) {
        AmountLine(stringResource(R.string.cash_count_recorded), recorded)
        com.mankeu.presentation.components.form.MoneyInput(label = stringResource(R.string.cash_count_field), value = counted, onValueChange = { counted = it })
        if (gap != null) {
            val semantic = LocalMankeuSemanticColors.current
            Text(
                when {
                    gap == 0L -> stringResource(R.string.cash_count_match)
                    gap < 0 -> stringResource(R.string.cash_count_less, (-gap).toRupiah())
                    else -> stringResource(R.string.cash_count_more, gap.toRupiah())
                },
                style = MankeuType.Body, fontWeight = FontWeight.SemiBold, color = if (gap == 0L) semantic.success else semantic.warning,
            )
            @Composable
            fun choice(label: Int, onClick: () -> Unit) = androidx.compose.material3.OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
            if (gap < 0) {
                choice(R.string.cash_count_spent) { onRecord(MoneyFormMode.OTHER_OUT, gap) }
                choice(R.string.cash_count_personal) { onRecord(MoneyFormMode.CAPITAL, gap) }
            }
            if (gap > 0) {
                choice(R.string.cash_count_sale, onSale)
                choice(R.string.cash_count_income) { onRecord(MoneyFormMode.OTHER_IN, gap) }
                choice(R.string.cash_count_capital) { onRecord(MoneyFormMode.CAPITAL, gap) }
            }
        }
    }
}

@Composable
private fun AmountLine(label: String, amount: Long, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MankeuType.Body, modifier = Modifier.weight(1f))
        Text(amount.toRupiah(), style = MankeuType.Body, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun QuickActions(onSell: () -> Unit, onBuy: () -> Unit, onProduce: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.Small)) {
        QuickAction(stringResource(R.string.home_quick_sell), Icons.Default.PointOfSale, onSell, Modifier.weight(1f))
        QuickAction(stringResource(R.string.home_quick_buy), Icons.Default.ShoppingCart, onBuy, Modifier.weight(1f))
        if (onProduce != null) QuickAction(stringResource(R.string.home_quick_produce), Icons.Default.Factory, onProduce, Modifier.weight(1f))
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = Space.RowTwoLine),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(Space.Small),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null)
            Text(label, style = MankeuType.Body, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun BillsCard(totalRupiah: Long, bills: List<CustomerBill>, onOpenCustomer: (String) -> Unit, onReceive: () -> Unit) {
    val semantic = LocalMankeuSemanticColors.current
    val noName = stringResource(R.string.home_bill_no_name)
    MankeuCard {
        Column {
            Text(stringResource(R.string.home_receivable_title), style = MankeuType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(totalRupiah.toRupiah(), style = MankeuType.Figure, color = semantic.warning)
        }
        Column {
            bills.take(3).forEachIndexed { index, bill ->
                if (index > 0) HorizontalDivider()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Space.Row)
                        .clickable(role = Role.Button) { if (bill.contactId != null) onOpenCustomer(bill.contactId) else onReceive() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.Field),
                ) {
                    Text(bill.name ?: noName, style = MankeuType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(
                        when (bill.ageDays) {
                            0 -> stringResource(R.string.home_bill_today, bill.outstandingRupiah.toRupiah())
                            1 -> stringResource(R.string.home_bill_yesterday, bill.outstandingRupiah.toRupiah())
                            else -> stringResource(R.string.home_bill_age, bill.outstandingRupiah.toRupiah(), bill.ageDays)
                        },
                        style = MankeuType.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (bills.size > 3) {
                Text(
                    stringResource(R.string.home_bills_more, bills.size - 3),
                    style = MankeuType.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onReceive, contentPadding = PaddingValues(horizontal = 0.dp)) {
            Text(stringResource(R.string.home_bills_receive), style = MankeuType.Body, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun WarningRow(text: String, onClick: () -> Unit) {
    val semantic = LocalMankeuSemanticColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = Space.Row).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.Field),
    ) {
        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = semantic.warning)
        Text(text, style = MankeuType.Body, color = semantic.warning, modifier = Modifier.weight(1f))
    }
}

/** No records yet: three steps, each a button, ticked once done (plan ruling 4). */
@Composable
private fun FirstSteps(hasProduct: Boolean, onNewProduct: () -> Unit, onNewSale: () -> Unit, onSeeProfit: () -> Unit) {
    MankeuCard {
        Text(stringResource(R.string.home_steps_title), style = MankeuType.Title)
        Column {
            StepRow(1, stringResource(R.string.home_step_product), done = hasProduct, onClick = onNewProduct)
            HorizontalDivider()
            StepRow(2, stringResource(R.string.home_step_sale), done = false, onClick = onNewSale)
            HorizontalDivider()
            StepRow(3, stringResource(R.string.home_step_profit), done = false, onClick = onSeeProfit)
        }
    }
}

@Composable
private fun StepRow(number: Int, text: String, done: Boolean, onClick: (() -> Unit)?) {
    val semantic = LocalMankeuSemanticColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Space.Row)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.Field),
    ) {
        Box(
            Modifier.size(32.dp).background(if (done) semantic.success else MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(Icons.Default.Check, contentDescription = stringResource(R.string.home_step_done), tint = MaterialTheme.colorScheme.surface, modifier = Modifier.size(18.dp))
            } else {
                Text(number.toString(), style = MankeuType.Body, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
        Text(
            text,
            style = MankeuType.Body,
            color = if (onClick != null && !done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (onClick != null && !done) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
    }
}
