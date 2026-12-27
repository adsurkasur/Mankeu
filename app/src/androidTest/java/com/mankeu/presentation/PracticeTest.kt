package com.mankeu.presentation

import android.content.Context
import android.os.SystemClock
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mankeu.MankeuApplication
import com.mankeu.PracticeActivity
import com.mankeu.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** DEC-061: the practice stall is the real app on throwaway records, and the coach follows what was really recorded. */
@RunWith(AndroidJUnit4::class)
class PracticeTest {
    @get:Rule
    val compose = createAndroidComposeRule<PracticeActivity>()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun t(id: Int, vararg args: Any) = compose.activity.getString(id, *args)
    private fun ownersBusinesses() = runBlocking { (context.applicationContext as MankeuApplication).repository.businesses.first().map { it.id } }

    @Test
    fun aStepIsDoneOnceTheRecordIsThereAndNothingReachesTheOwnersRecords() {
        val before = ownersBusinesses()
        shown(t(R.string.practice_capital))
        click(t(R.string.nav_entry))
        compose.onAllNodes(hasContentDescription(t(R.string.fab_record)), useUnmergedTree = false).let { it[it.fetchSemanticsNodes().size - 1] }.performSemanticsAction(SemanticsActions.OnClick)
        click(t(R.string.fab_capital))
        compose.onAllNodes(hasSetTextAction() and hasText(t(R.string.entry_amount)))[0].performTextReplacement("500000")
        click(t(R.string.action_save))
        shown(t(R.string.practice_capital_done))
        shown("+ Rp500.000")
        shown(t(R.string.practice_same)) // the profit did not move
        click(t(R.string.learn_next))
        shown(t(R.string.practice_product))
        assertEquals("the practice wrote into the owner's records", before, ownersBusinesses())
    }

    /** Export, backup, restore and erase would act on files and on the owner's Drive. */
    @Test
    fun filesAccountAndSettingsAreOutOfReach() {
        shown(t(R.string.practice_capital))
        assertTrue("the Lainnya menu is shown", compose.onAllNodes(hasText(t(R.string.header_more))).fetchSemanticsNodes().isEmpty())
        assertTrue("the practice offers itself", compose.onAllNodes(hasText(t(R.string.practice_offer))).fetchSemanticsNodes().isEmpty())
        compose.onAllNodes(hasContentDescription(t(R.string.practice_close)))[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(5_000) { compose.activityRule.scenario.state == androidx.lifecycle.Lifecycle.State.DESTROYED || compose.activity.isFinishing }
    }

    private fun shown(text: String) = compose.waitUntil(8_000) { compose.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

    private fun click(text: String) {
        val node = hasText(text) and hasClickAction()
        compose.waitUntil(8_000) { compose.onAllNodes(node).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(node).let { it[it.fetchSemanticsNodes().size - 1] }.performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        SystemClock.sleep(300)
    }
}
