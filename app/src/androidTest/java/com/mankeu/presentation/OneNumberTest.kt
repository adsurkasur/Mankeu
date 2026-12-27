package com.mankeu.presentation

import android.content.Context
import android.content.res.Configuration
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mankeu.auth.GoogleIdentity
import com.mankeu.backup.EncryptedBackupManager
import com.mankeu.backup.cloud.GoogleDriveBackupClient
import com.mankeu.data.AppDatabase
import com.mankeu.data.FinanceRepository
import com.mankeu.data.GoldenData
import com.mankeu.data.WorkspaceSelection
import com.mankeu.domain.BookMode
import com.mankeu.domain.MonthlySummary
import com.mankeu.exporter.FinanceWorkbookExporter
import com.mankeu.importer.FinanceWorkbookImporter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.File
import java.time.YearMonth
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * U2, audit P7 "satu angka": for one month, Beranda, Laporan and the export show the
 * numbers of one [MonthlySummary]; no screen names a different number "untung" or "selisih".
 * The repository is pinned to October 2026, the month of the data.
 */
@RunWith(AndroidJUnit4::class)
class OneNumberTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val october = YearMonth.of(2026, 10)
    private lateinit var database: AppDatabase
    private lateinit var repository: FinanceRepository
    private lateinit var savedPrefs: Map<String, *>
    private val savedLocale: Locale = Locale.getDefault()

    @Before
    fun setUp() {
        val prefs = context.getSharedPreferences("mankeu_ui_prefs", Context.MODE_PRIVATE)
        savedPrefs = prefs.all.toMap()
        prefs.edit().clear().putString("theme_mode", ThemeMode.LIGHT.name).putString("motion_mode", MotionMode.OFF.name).commit()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        repository = FinanceRepository(database, currentMonth = { october })
    }

    @After
    fun tearDown() {
        Locale.setDefault(savedLocale)
        compose.runOnUiThread {
            val config = Configuration(compose.activity.resources.configuration).apply { setLocale(savedLocale) }
            @Suppress("DEPRECATION")
            compose.activity.resources.updateConfiguration(config, compose.activity.resources.displayMetrics)
        }
        database.close()
        context.getSharedPreferences("mankeu_ui_prefs", Context.MODE_PRIVATE).edit().clear().apply {
            savedPrefs.forEach { (key, value) ->
                when (value) {
                    is Boolean -> putBoolean(key, value)
                    is String -> putString(key, value)
                    is Int -> putInt(key, value)
                    is Long -> putLong(key, value)
                }
            }
        }.commit()
    }

    @Test
    fun goldenOctoberReadsOneSummaryOnEveryScreenAndInTheExport() {
        val ids = runBlocking { GoldenData.keripikOctober(repository, database) }
        val month = runBlocking { repository.monthlySummary(ids.bookId).first() }
        assertEquals(listOf(-310_000L, 4_440_000L, 5_200_000L, 760_000L), listOf(month.profitRupiah, month.hppRupiah, month.productionSpendRupiah, month.productionVarianceRupiah))
        assertEquals(listOf(2_050_000L, 6_200_000L, 2_250_000L, 3_380_000L, 200_000L), listOf(month.moneyInRupiah, month.moneyOutRupiah, month.cashOnHandRupiah, month.receivableRupiah, month.payableRupiah))

        // Export: the bundle carries the same summary and the xlsx prints its profit.
        val bundle = runBlocking { repository.buildProjectExportBundle(ids.projectId) }
        assertEquals(month, bundle.books.single { it.book.mode == BookMode.REALIZATION.name }.month)
        // This month holds a supplier debt, which the file format can not carry: the owner's export refuses it, the sheet itself is checked here.
        assertTrue(runCatching { runBlocking { repository.exportProjectWorkbook(ids.projectId) } }.isFailure)
        val sheet = laporanSheet(FinanceWorkbookExporter().export(bundle))
        assertEquals(-310_000L, numberAfter(sheet, "Untung / rugi bulan ini"))
        assertEquals(760_000L, numberAfter(sheet, "Belanja yang belum terjual"))
        // "Pendapatan" is the same sum as on Beranda and Laporan (review I-2); its parts are labelled apart.
        assertEquals(month.incomeRupiah, numberAfter(sheet, ">Pendapatan<"))
        assertEquals(month.salesRupiah, numberAfter(sheet, ">Penjualan (nota)<"))
        assertTrue("no all-months Realisasi profit in the export", sheet.split("<row").none { "Realisasi" in it && "Laba atau rugi" in it })

        val viewModel = start(ids)
        assertEquals(month.profitRupiah, viewModel.uiState.value.thisMonth?.profitRupiah)
        checkScreens(month)
    }

    /** DEC-059: missing information makes the figure an estimate with a reason; it never makes it disappear. */
    @Test
    fun anUnclearCategoryStillShowsProfitAndSaysWhyItIsAnEstimate() {
        val ids = runBlocking { GoldenData.buSri(repository, database) }
        database.openHelper.writableDatabase.execSQL("UPDATE financial_events SET categoryId = NULL WHERE type = 'CASH_EXPENSE'")
        assertEstimateEverywhere(ids, "kategorinya belum jelas")
    }

    @Test
    fun anUnknownSaleCostStillShowsProfitAndSaysWhyItIsAnEstimate() {
        val ids = runBlocking { GoldenData.buSri(repository, database) }
        database.openHelper.writableDatabase.execSQL("UPDATE sale_lines SET costKnown = 0, hppRupiah = 0")
        val month = runBlocking { repository.monthlySummary(ids.bookId).first() }
        // The minyak bought this month stands in for the unknown cost: 600.000 + 50.000 − 260.000.
        assertEquals(390_000L, month.profitRupiah)
        assertEstimateEverywhere(ids, "modal sebagian barang belum diisi")
    }

    private fun assertEstimateEverywhere(ids: GoldenData.Ids, reason: String) {
        val month = runBlocking { repository.monthlySummary(ids.bookId).first() }
        assertTrue(month.profit.estimated)
        start(ids)
        assertBeside("Untung bulan ini", month.profitRupiah.toRupiah())
        exists("Masih perkiraan")
        click("Laporan")
        assertBeside("Untung Oktober 2026", month.profitRupiah.toRupiah())
        exists(reason)
        assertTrue(runBlocking { repository.exportProjectPdf(ids.projectId) }.decodeToString(0, 4) == "%PDF")
        val sheet = laporanSheet(runBlocking { repository.exportProjectWorkbook(ids.projectId) })
        assertEquals(month.profitRupiah, numberAfter(sheet, "Untung / rugi bulan ini (perkiraan)"))
        assertTrue(reason in sheet)
    }

    @Test
    fun keripikBuSriHasOneProfitAndOneGap() {
        val ids = runBlocking { GoldenData.buSri(repository, database) }
        val month = runBlocking { repository.monthlySummary(ids.bookId).first() }
        assertEquals(170_000L, month.profitRupiah) // 600.000 + 50.000 − HPP 480.000; the minyak is in HPP
        assertEquals(-220_000L, month.productionVarianceRupiah) // 260.000 − 480.000, at the note's HPP
        assertEquals(listOf(350_000L, 260_000L, 590_000L, 300_000L), listOf(month.moneyInRupiah, month.moneyOutRupiah, month.cashOnHandRupiah, month.receivableRupiah))

        start(ids)
        checkScreens(month)
        // Today's recipe cost (Rp6.050 a bungkus) must not give a second gap.
        assertTrue(compose.onAllNodesWithText("224.000", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    /** Every figure on Beranda and Laporan is [month]'s, and a loss is called a loss instead of a minus. */
    private fun checkScreens(month: MonthlySummary) {
        val profit = kotlin.math.abs(month.profitRupiah).toRupiah()
        val word = if (month.profitRupiah < 0) "Rugi" else "Untung"

        assertBeside("$word bulan ini", profit)
        assertBeside("Penjualan", month.salesRupiah.toRupiah())
        assertBeside("Modal barang dan biaya", (month.hppRupiah + month.otherCostRupiah).toRupiah())
        assertBeside("Uang di tangan", month.cashOnHandRupiah.toRupiah())
        listOf("Pendapatan bulan ini", "semua bulan", "Selisih", "Status BEP").forEach(::absent)

        click("$word bulan ini")
        assertBeside("$word Oktober 2026", profit)
        assertBeside("Penjualan", month.salesRupiah.toRupiah())
        assertBeside("Pemasukan lain", month.otherIncomeRupiah.toRupiah())
        assertBeside("Modal barang yang terjual", month.hppRupiah.toRupiah())
        assertBeside("Biaya lain (sewa, listrik, gaji, …)", month.otherCostRupiah.toRupiah())
        assertBeside(word, profit)
        assertBeside("Uang di awal bulan", (month.cashOnHandRupiah - month.cashChangeRupiah).toRupiah())
        assertBeside("Uang di akhir bulan", month.cashOnHandRupiah.toRupiah())
        press("Kenapa beda dengan untung?")
        assertBeside(if (month.cashChangeRupiah < 0) "Uang berkurang" else "Uang bertambah", kotlin.math.abs(month.cashChangeRupiah).toRupiah())
        val stock = month.productionVarianceRupiah
        assertBeside(if (stock > 0) "Belanja yang belum laku (masih jadi stok)" else "Laku dari stok lama (tidak perlu belanja lagi)", kotlin.math.abs(stock).toRupiah())
        when (val minimum = month.profit.breakEvenSalesRupiah) {
            0L -> exists("Belum ada biaya lain yang harus ditutup")
            else -> assertBeside("Minimal sebulan", minimum!!.toRupiah())
        }
        absent("semua bulan")
    }

    private fun press(text: String) {
        scrollTo(text)
        compose.onAllNodes(hasText(text) and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)
        settle()
    }

    private fun assertBeside(label: String, expected: String) {
        scrollTo(label)
        val values = valuesBeside(label)
        assertTrue("\"$label\" not shown", values.isNotEmpty())
        assertEquals("\"$label\"", values.map { expected }, values)
    }

    private fun laporanSheet(xlsx: ByteArray): String {
        ZipInputStream(ByteArrayInputStream(xlsx)).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                if (entry.name.startsWith("xl/worksheets/")) {
                    val xml = zip.readBytes().decodeToString()
                    if ("Untung / rugi bulan ini" in xml) return xml
                }
            }
        }
        error("No Laporan sheet with the month's lines")
    }

    /** The first number cell after the cell holding [label], within the Realisasi month's rows. */
    private fun numberAfter(xml: String, label: String): Long {
        val at = xml.indexOf(label, xml.indexOf("Realisasi Oktober 2026"))
        assertTrue("no $label in the Realisasi rows", at >= 0)
        return Regex("<v>(-?\\d+)</v>").find(xml, at)!!.groupValues[1].toLong()
    }

    private fun text(node: SemanticsNode) = node.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }.orEmpty()

    /**
     * The amount shown with each composed [label]: on its row to the right (ReportRow) or just under it
     * (metric tile).
     */
    private fun valuesBeside(label: String): List<String> {
        settle()
        val amounts = compose.onAllNodes(hasText("Rp", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
            .filter { text(it).matches(Regex("^([+−] )?-?Rp.?[\\d.]+$")) }
        return compose.onAllNodesWithText(label, useUnmergedTree = true).fetchSemanticsNodes().map { l ->
            val b = l.boundsInRoot
            val beside = amounts.filter { it.boundsInRoot.top < b.bottom && it.boundsInRoot.bottom > b.top && it.boundsInRoot.left >= b.right - 1 }
            val below = amounts.filter { it.boundsInRoot.top >= b.bottom - 1 && it.boundsInRoot.left < b.right && it.boundsInRoot.right > b.left }
            text(beside.minByOrNull { it.boundsInRoot.left } ?: below.minBy { it.boundsInRoot.top }).removePrefix("+ ").removePrefix("− ")
        }
    }

    private fun start(ids: GoldenData.Ids): AppViewModel {
        val vm = AppViewModel(
            repository, FinanceWorkbookImporter(), EncryptedBackupManager(database, File(context.cacheDir, "one-number.aabk")),
            GoogleIdentity(context), GoogleDriveBackupClient(), rememberedSelection = WorkspaceSelection(ids.businessId, ids.projectId),
        )
        val indonesian = Locale.forLanguageTag("id")
        Locale.setDefault(indonesian)
        compose.runOnUiThread {
            val config = Configuration(compose.activity.resources.configuration).apply { setLocale(indonesian) }
            @Suppress("DEPRECATION")
            compose.activity.resources.updateConfiguration(config, compose.activity.resources.displayMetrics)
        }
        compose.setContent { MankeuApp(vm) }
        settle()
        exists("bulan ini") // untung or rugi: golden October is a loss
        return vm
    }

    private fun settle() {
        compose.waitForIdle()
        SystemClock.sleep(300)
        compose.waitForIdle()
    }

    private fun exists(text: String) {
        scrollTo(text)
        compose.waitUntil(5_000) { compose.onAllNodesWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun absent(text: String) =
        assertTrue("\"$text\" is shown", compose.onAllNodesWithText(text, substring = true, ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())

    private fun click(text: String) {
        settle()
        val clickable = compose.onAllNodes(hasText(text) and hasClickAction())
        clickable[clickable.fetchSemanticsNodes().size - 1].performSemanticsAction(SemanticsActions.OnClick)
        settle()
        // Each screen starts at its top.
        compose.onAllNodes(hasScrollToIndexAction()).fetchSemanticsNodes().indices.forEach {
            runCatching { compose.onAllNodes(hasScrollToIndexAction())[it].performScrollToIndex(0) }
        }
        settle()
    }

    private fun scrollTo(text: String) {
        val lists = compose.onAllNodes(hasScrollToIndexAction())
        val count = lists.fetchSemanticsNodes().size
        if (count > 0) runCatching { lists[count - 1].performScrollToNode(hasText(text, substring = true)) }
        settle()
    }
}
