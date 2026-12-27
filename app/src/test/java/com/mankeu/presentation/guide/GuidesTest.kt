package com.mankeu.presentation.guide

import com.mankeu.presentation.Destination
import com.mankeu.presentation.Overlay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The guide's invariants: help that can always show its place. */
class GuidesTest {
    @Test
    fun `the page help lists the articles of that page and the plan page is not the ledger`() {
        val plan = articlesFor(Destination.ENTRY, Overlay.PLAN)
        assertTrue(plan.isNotEmpty() && HelpArticle.PLAN_CREATE in plan && HelpArticle.RECORD_FIX !in plan)
        val ledger = articlesFor(Destination.ENTRY, Overlay.NONE)
        assertTrue(HelpArticle.RECORD_FIX in ledger && HelpArticle.PLAN_CREATE !in ledger)
        assertTrue(HelpArticle.DATA_IMPORT in articlesFor(Destination.HOME, Overlay.DATA))
        assertTrue(articlesFor(Destination.HOME, Overlay.HELP).isEmpty())
    }

    /**
     * "Tunjukkan di aplikasi" needs a screenshot of every place it shows. A new article or target
     * without one means `scripts/capture_help_screenshots.ps1` was not run.
     */
    @Test
    fun `every help article has its screenshot in the app`() {
        val images = File("src/main/res/drawable-nodpi").listFiles().orEmpty().map { it.nameWithoutExtension }.toSet()
        val missing = HelpArticle.entries.map { it.show.imageName }.filterNot { it in images }.distinct()
        assertTrue("Missing screenshots: $missing", missing.isEmpty())
    }

    /**
     * HelpUi splits steps on the `\n` escape; a raw newline in the XML collapses to a space, so all
     * steps would render as one (U2 review I-1). Edit help in docs/guide/help_strings.py, never by hand.
     */
    @Test
    fun `every help steps string has escaped line breaks and no raw newline`() {
        val step = Regex("""<string name="(help_\w+_steps)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
        listOf("values", "values-en").forEach { dir ->
            val found = step.findAll(File("src/main/res/$dir/strings.xml").readText()).toList()
            assertTrue("$dir: no steps strings", found.size > 10)
            found.forEach { m ->
                val (name, text) = m.destructured
                assertTrue("$dir/$name has a raw newline", '\n' !in text && '\r' !in text)
                assertTrue("$dir/$name has fewer than 2 steps", text.split("\\n").size > 1)
            }
        }
    }

    @Test
    fun `plan articles open the plan page and overlay articles keep the page`() {
        HelpArticle.entries.forEach { article ->
            val spec = article.show
            // Plan articles open the Rencana usaha page (U4), never the Catatan ledger.
            if (article.group == HelpGroup.PLAN) assertEquals(article.name, Overlay.PLAN, spec.overlay)
            if (spec.overlay != Overlay.NONE) assertEquals(article.name, Destination.HOME, spec.destination)
        }
        assertTrue(HelpGroup.entries.all { group -> HelpArticle.entries.any { it.group == group } })
    }

    /** The coach names real buttons, so a renamed button must rename itself in the practice too (DEC-061). */
    @Test
    fun `every button named in the practice exists on the screen`() {
        val buttons = mapOf(
            "practice_capital" to listOf("nav_entry", "fab_record", "fab_capital", "action_save"),
            "practice_product" to listOf("nav_products", "products_add", "editor_kind_traded"),
            "practice_buy" to listOf("nav_home", "home_quick_buy"),
            "practice_sell" to listOf("nav_home", "home_quick_sell", "sale_paid_full", "action_save"),
            "practice_owed" to listOf("home_quick_sell", "sale_paid_none"),
            "practice_cost" to listOf("nav_entry", "fab_record", "fab_other_out", "action_save"),
            "practice_report" to listOf("nav_reports"),
            "practice_report_done" to listOf("report_why_differs"),
        )
        for (dir in listOf("values", "values-en")) {
            val texts = Regex("""<string name="(\w+)"[^>]*>(.*?)</string>""").findAll(File("src/main/res/$dir/strings.xml").readText()).associate { it.groupValues[1] to it.groupValues[2] }
            for ((step, names) in buttons) for (name in names) {
                assertTrue("$dir/$step does not name ${texts[name]}", texts.getValue(name) in texts.getValue(step))
            }
        }
    }

    /** The lesson must not teach a sum that does not add up: money + goods + debts = start + profit − taken. */
    @Test
    fun `every step of the money story adds up`() {
        for (step in Story) assertEquals(100_000L + step.profit - step.taken, step.money + step.stock + step.owed)
        assertEquals(listOf(20L, 30L, 60L), listOf(platesFor(12_000), platesFor(11_000), platesFor(10_000)))
    }
}
