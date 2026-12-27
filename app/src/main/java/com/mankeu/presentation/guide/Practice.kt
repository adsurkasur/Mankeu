package com.mankeu.presentation.guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import com.mankeu.R
import com.mankeu.presentation.AppUiState
import com.mankeu.presentation.MankeuType
import com.mankeu.presentation.toRupiah

/** Starts the practice stall; null inside it, where files, account and settings are out of reach too. */
val LocalOpenPractice = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * One thing to do on the real screen (DEC-061). It counts as done when the record is really there, whatever
 * amount was typed; then [learned] says what it did to the money and to the profit.
 */
internal class PracticeStep(val ask: Int, val learned: Int, val done: (AppUiState) -> Boolean)

internal val PracticeSteps = listOf(
    PracticeStep(R.string.practice_capital, R.string.practice_capital_done) { it.eventCount > 0 },
    PracticeStep(R.string.practice_product, R.string.practice_product_done) { it.products.isNotEmpty() },
    PracticeStep(R.string.practice_buy, R.string.practice_buy_done) { state -> state.products.any { it.purchases.isNotEmpty() } },
    PracticeStep(R.string.practice_sell, R.string.practice_sell_done) { it.sales.isNotEmpty() },
    PracticeStep(R.string.practice_owed, R.string.practice_owed_done) { state -> state.sales.any { it.outstanding > 0 } },
    PracticeStep(R.string.practice_cost, R.string.practice_cost_done) { (it.thisMonth?.otherCostRupiah ?: 0) > 0 },
    // Reading a page leaves no record to wait for.
    PracticeStep(R.string.practice_report, R.string.practice_report_done) { true },
)

/** Survives rotation together with the stall's in-memory records, and is gone with them. */
class PracticeProgress : ViewModel() {
    var at by mutableIntStateOf(0)
    var cashBefore by mutableLongStateOf(0)
    var profitBefore by mutableLongStateOf(0)
}

@Composable
fun PracticeCoach(state: AppUiState, progress: PracticeProgress, onClose: () -> Unit) {
    val step = PracticeSteps[progress.at]
    val last = progress.at == PracticeSteps.lastIndex
    val done = step.done(state)
    val cash = state.thisMonth?.cashOnHandRupiah ?: 0
    val profit = state.thisMonth?.profitRupiah ?: 0
    val next = { progress.at++; progress.cashBefore = cash; progress.profitBefore = profit }
    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.statusBarsPadding().padding(start = 16.dp, end = 4.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.practice_step_of, progress.at + 1, PracticeSteps.size), style = MankeuType.Caption, modifier = Modifier.weight(1f))
                // Up here, not on a row of its own: a panel that grows or shrinks would move the form under the owner's finger.
                if (!done) TextButton(onClick = next) { Text(stringResource(R.string.practice_skip)) }
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.practice_close)) }
            }
            Column(Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!done || last) Text(stringResource(step.ask), style = MankeuType.Body, fontWeight = FontWeight.SemiBold)
                if (done) {
                    if (!last) {
                        Change(R.string.home_cash_on_hand, cash, progress.cashBefore)
                        Change(R.string.learn_gain, profit, progress.profitBefore)
                    }
                    Text(stringResource(step.learned), style = MankeuType.Body, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                if (done) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (last) Button(onClick = onClose) { Text(stringResource(R.string.practice_finish)) }
                    else Button(onClick = next) { Text(stringResource(R.string.learn_next)) }
                }
            }
        }
    }
}

@Composable
private fun Change(label: Int, now: Long, before: Long) {
    val change = now - before
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(label), style = MankeuType.Body, modifier = Modifier.weight(1f))
        Text(
            if (change == 0L) stringResource(R.string.practice_same) else (if (change > 0) "+ " else "− ") + kotlin.math.abs(change).toRupiah(),
            style = MankeuType.Body, fontWeight = FontWeight.Bold,
        )
        Text("= " + now.toRupiah(), style = MankeuType.Body)
    }
}

/** The way in: Bantuan and the empty Beranda. */
@Composable
fun PracticeOffer() {
    val open = LocalOpenPractice.current ?: return
    Card(
        onClick = open, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Default.TouchApp, contentDescription = null)
            Column {
                Text(stringResource(R.string.practice_offer), style = MankeuType.Body, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.practice_offer_hint), style = MankeuType.Caption)
            }
        }
    }
}
