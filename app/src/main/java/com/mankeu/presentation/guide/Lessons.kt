package com.mankeu.presentation.guide

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mankeu.R
import com.mankeu.presentation.LocalMankeuSemanticColors
import com.mankeu.presentation.LocalMotion
import com.mankeu.presentation.MankeuCard
import com.mankeu.presentation.MankeuType
import com.mankeu.presentation.toRupiah

/**
 * "Pahami usahamu" (DEC-060): the part of an article the owner plays with. Each lesson carries one idea that
 * small owners are known to mix up, on round numbers from a food stall. Nothing here touches real records.
 */
@Composable
internal fun Lesson(article: HelpArticle) {
    when (article) {
        HelpArticle.LEARN_PROFIT -> MoneyStory()
        HelpArticle.LEARN_COST -> PriceLesson()
        HelpArticle.LEARN_MINIMUM -> MinimumLesson()
        HelpArticle.LEARN_PERSONAL -> PersonalQuiz()
        else -> Unit
    }
}

/** One moment of the stall's day. Money, goods and debts always equal the start plus profit minus what was [taken]. */
internal data class StoryStep(val text: Int, val money: Long, val stock: Long = 0, val owed: Long = 0, val profit: Long = 0, val taken: Long = 0)

internal val Story = listOf(
    StoryStep(R.string.learn_story_0, money = 100_000),
    StoryStep(R.string.learn_story_1, money = 40_000, stock = 60_000),
    StoryStep(R.string.learn_story_2, money = 90_000, stock = 30_000, profit = 20_000),
    StoryStep(R.string.learn_story_3, money = 90_000, stock = 15_000, owed = 25_000, profit = 30_000),
    StoryStep(R.string.learn_story_4, money = 115_000, stock = 15_000, profit = 30_000),
    StoryStep(R.string.learn_story_5, money = 95_000, stock = 15_000, profit = 30_000, taken = 20_000),
    StoryStep(R.string.learn_story_end, money = 95_000, stock = 15_000, profit = 30_000, taken = 20_000),
)

@Composable
private fun MoneyStory() {
    var at by rememberSaveable { mutableIntStateOf(0) }
    val step = Story[at]
    val before = Story[maxOf(at - 1, 0)]
    val colors = LocalMankeuSemanticColors.current
    MankeuCard {
        Text(stringResource(R.string.learn_step_of, at + 1, Story.size), style = MankeuType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // Room for the longest step, so the buttons stay under the thumb.
        Text(stringResource(step.text), style = MankeuType.Body, minLines = 4, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        StoryBar(R.string.learn_money, step.money, before.money, MaterialTheme.colorScheme.primary)
        StoryBar(R.string.learn_stock, step.stock, before.stock, MaterialTheme.colorScheme.tertiary)
        StoryBar(R.string.learn_owed, step.owed, before.owed, colors.warning)
        HorizontalDivider()
        StoryBar(R.string.learn_gain, step.profit, before.profit, colors.success)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { at-- }, enabled = at > 0, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.learn_back)) }
            val last = at == Story.lastIndex
            Button(onClick = { at = if (last) 0 else at + 1 }, modifier = Modifier.weight(1f)) { Text(stringResource(if (last) R.string.learn_again else R.string.learn_next)) }
        }
    }
}

/** A bar on one scale for the whole story, with what this step added or took next to the amount. */
@Composable
private fun StoryBar(label: Int, value: Long, before: Long, color: Color, full: Long = 120_000) {
    val change = value - before
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(label), style = MankeuType.Body, modifier = Modifier.weight(1f))
            if (change != 0L) Text((if (change > 0) "+ " else "− ") + kotlin.math.abs(change).toRupiah(), style = MankeuType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value.toRupiah(), style = MankeuType.Body, fontWeight = FontWeight.Bold)
        }
        Meter(value.toFloat() / full, color)
    }
}

@Composable
private fun Meter(share: Float, color: Color) {
    val shown by animateFloatAsState(share.coerceIn(0f, 1f), tween(maxOf(LocalMotion.current.mediumMillis, 1)), label = "lesson")
    Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest).clearAndSetSemantics {}) {
        Box(Modifier.fillMaxWidth(shown).fillMaxHeight().background(color, CircleShape))
    }
}

private const val PLATE_COST = 9_000L
private const val PLATE_PRICE = 12_000L
private const val DAY_GOAL = 60_000L
private const val MONTHLY_COST = 600_000L

/** Plates needed for [DAY_GOAL] at [price]; only asked when a plate earns something. */
internal fun platesFor(price: Long): Long = (DAY_GOAL + (price - PLATE_COST) - 1) / (price - PLATE_COST)

@Composable
private fun LabeledSlider(label: Int, shown: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, onChange: (Float) -> Unit) {
    val name = stringResource(label)
    Row {
        Text(name, style = MankeuType.Body, modifier = Modifier.weight(1f))
        Text(shown, style = MankeuType.Body, fontWeight = FontWeight.Bold)
    }
    Slider(value, onChange, valueRange = range, steps = steps, modifier = Modifier.semantics { contentDescription = "$name: $shown" })
}

@Composable
private fun PriceLesson() {
    var price by rememberSaveable { mutableStateOf(PLATE_PRICE) }
    val gain = price - PLATE_COST
    val colors = LocalMankeuSemanticColors.current
    MankeuCard {
        Text(stringResource(R.string.learn_price_intro), style = MankeuType.Body)
        LabeledSlider(R.string.learn_price, price.toRupiah(), price / 1_000f, 6f..18f, 11) { price = Math.round(it) * 1_000L }
        Row(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).clearAndSetSemantics {}) {
            // The price as one bar on a fixed scale: first the cost, then what is left (or missing).
            Box(Modifier.weight(minOf(price, PLATE_COST).toFloat()).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
            if (gain != 0L) Box(Modifier.weight(kotlin.math.abs(gain).toFloat()).fillMaxHeight().background(if (gain > 0) colors.success else colors.danger))
            val rest = 18_000L - maxOf(price, PLATE_COST)
            if (rest > 0) Box(Modifier.weight(rest.toFloat()).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerHighest))
        }
        Text(
            when {
                gain > 0 -> stringResource(R.string.learn_price_gain, gain.toRupiah(), platesFor(price))
                gain == 0L -> stringResource(R.string.learn_price_zero)
                else -> stringResource(R.string.learn_price_loss, (-gain).toRupiah())
            },
            style = MankeuType.Body, fontWeight = FontWeight.SemiBold, minLines = 3,
            color = if (gain > 0) MaterialTheme.colorScheme.onSurface else colors.danger,
        )
    }
}

@Composable
private fun MinimumLesson() {
    var sold by rememberSaveable { mutableIntStateOf(100) }
    val left = sold * (PLATE_PRICE - PLATE_COST)
    val result = left - MONTHLY_COST
    val colors = LocalMankeuSemanticColors.current
    MankeuCard {
        Text(stringResource(R.string.learn_minimum_intro), style = MankeuType.Body)
        LabeledSlider(R.string.learn_sold, stringResource(R.string.learn_portions, sold), sold / 20f, 0f..20f, 19) { sold = Math.round(it) * 20 }
        StoryBar(R.string.learn_covered, minOf(left, MONTHLY_COST), minOf(left, MONTHLY_COST), MaterialTheme.colorScheme.primary, MONTHLY_COST)
        StoryBar(R.string.learn_gain, maxOf(result, 0), maxOf(result, 0), colors.success, MONTHLY_COST)
        Text(
            when {
                result < 0 -> stringResource(R.string.learn_minimum_short, left.toRupiah(), (-result).toRupiah())
                result == 0L -> stringResource(R.string.learn_minimum_even)
                else -> stringResource(R.string.learn_minimum_gain, result.toRupiah())
            },
            style = MankeuType.Body, fontWeight = FontWeight.SemiBold, minLines = 3,
        )
    }
}

private class Question(val text: Int, val why: Int, val answer: Int)

private val Answers = listOf(R.string.learn_quiz_cost, R.string.learn_quiz_personal, R.string.learn_quiz_capital)
private val Questions = listOf(
    Question(R.string.learn_quiz_1, R.string.learn_quiz_1_why, R.string.learn_quiz_personal),
    Question(R.string.learn_quiz_2, R.string.learn_quiz_2_why, R.string.learn_quiz_cost),
    Question(R.string.learn_quiz_3, R.string.learn_quiz_3_why, R.string.learn_quiz_capital),
    Question(R.string.learn_quiz_4, R.string.learn_quiz_4_why, R.string.learn_quiz_personal),
)

@Composable
private fun PersonalQuiz() {
    var at by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableStateOf<Int?>(null) }
    val question = Questions[at]
    val colors = LocalMankeuSemanticColors.current
    MankeuCard {
        Text(stringResource(R.string.learn_step_of, at + 1, Questions.size), style = MankeuType.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(question.text), style = MaterialTheme.typography.titleMedium, minLines = 2)
        Text(stringResource(R.string.learn_quiz_ask), style = MankeuType.Body)
        Answers.forEachIndexed { index, answer ->
            val chosen = picked == index
            val content: @Composable () -> Unit = { Text(stringResource(answer)) }
            if (chosen) Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { content() }
            else OutlinedButton(onClick = { picked = index }, modifier = Modifier.fillMaxWidth()) { content() }
        }
        picked?.let { index ->
            val right = Answers[index] == question.answer
            Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                Text(stringResource(if (right) R.string.learn_quiz_right else R.string.learn_quiz_wrong), style = MankeuType.Body, fontWeight = FontWeight.Bold, color = if (right) colors.success else colors.warning)
                if (right) Text(stringResource(question.why), style = MankeuType.Body)
            }
            if (right) {
                val last = at == Questions.lastIndex
                TextButton(onClick = { at = if (last) 0 else at + 1; picked = null }) { Text(stringResource(if (last) R.string.learn_again else R.string.learn_next)) }
            }
        }
    }
}
