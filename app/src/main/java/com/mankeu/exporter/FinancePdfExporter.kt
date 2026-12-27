package com.mankeu.exporter

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.mankeu.data.FinancialEventEntity
import com.mankeu.domain.BookMode
import com.mankeu.domain.FinancialEventType
import com.mankeu.domain.MonthlySummary
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Offline, deterministic PDF intended for sharing and human review.
 * The workbook remains the machine-readable exchange format; this document is a report view.
 */
class FinancePdfExporter {
    fun export(bundle: FinanceExportBundle): ByteArray {
        val document = PdfDocument()
        val report = PdfReport(document)
        try {
            report.title(bundle.business.name, "Laporan keuangan - ${bundle.project.name}")
            report.muted("Dibuat ${formatInstant(bundle.generatedAtEpochMillis)} dari catatan di aplikasi Mankeu.")

            bundle.books.firstOrNull { it.book.mode == BookMode.REALIZATION.name }?.let { book -> realization(report, book) }

            bundle.plan?.let { plan ->
                report.section("Rencana Usaha & Titik Impas (BEP)", followingHeight = 190f)
                if (plan.costIncomplete) {
                    report.paragraph("Kelayakan rencana belum dapat dihitung karena modal barang belum lengkap.")
                    return@let
                }
                report.paragraph(
                    "Dihitung dari produk, resep biaya variabel, dan rencana biaya tetap cabang ini, per bulan, " +
                        "untuk periode ${plan.months.first()} s.d. ${plan.months.last()} (${plan.months.size} bulan).",
                )
                report.subsection("Biaya tetap per bulan (FC)")
                plan.fixedCost.recurring.forEach { (name, value) -> report.keyValue(name, money(value)) }
                plan.fixedCost.oneOffSpread.forEach { (name, value) -> report.keyValue("$name (sekali, dibagi rata)", money(value)) }
                plan.fixedCost.depreciation.forEach { (name, value) -> report.keyValue("Penyusutan $name", money(value)) }
                report.keyValue("Total biaya tetap", money(plan.fixedCost.totalRupiah))
                if (plan.breakEvenBaseRupiah != plan.fixedCost.totalRupiah) {
                    report.keyValue("Dasar BEP (+ biaya variabel di luar resep, - pendapatan lain)", money(plan.breakEvenBaseRupiah))
                }
                plan.products.forEach { p ->
                    report.subsection("${p.product.name} (per ${p.product.unit})")
                    report.keyValue("Harga jual (P)", money(p.product.priceRupiah))
                    p.product.components.forEach { report.keyValue("Biaya variabel: ${it.name}", money(PlanAnalysisFormat.money(it.perUnit))) }
                    report.keyValue("Biaya variabel per unit (VC)", money(p.variableCostPerUnit))
                    report.keyValue("Margin kontribusi (CM)", money(p.contributionMargin))
                    p.mixShare?.let { report.keyValue("Porsi penjualan", PlanAnalysisFormat.decimal(PlanAnalysisFormat.percentValue(it)) + "%") }
                    if (p.product.sellFromMonth > 1) report.keyValue("Mulai dijual", "bulan ke-${p.product.sellFromMonth}")
                    report.keyValue(if (plan.seasonal) "BEP per bulan jual" else "BEP", p.breakEvenUnits?.let { "${PlanAnalysisFormat.decimal(it)} ${p.product.unit} / ${p.breakEvenRupiah?.let(::money) ?: "-"}" } ?: if (p.sellsAtALoss) "Harga di bawah biaya variabel" else "-")
                }
                report.subsection("Kelayakan per bulan (pada target penjualan)")
                if (plan.seasonal) report.keyValue("Catatan", "Ada produk musiman: omzet, biaya, dan laba per bulan adalah rata-rata seluruh periode.")
                plan.breakEvenRupiah?.let { report.keyValue("BEP omzet semua produk", money(it)) }
                report.keyValue("Omzet target", money(plan.revenueRupiah))
                report.keyValue("Total biaya", money(plan.totalCostRupiah))
                report.keyValue("Laba", money(plan.profitRupiah))
                report.keyValue("R/C Ratio (layak >= 1,00)", plan.revenueCostRatio?.let(PlanAnalysisFormat::decimal) ?: "-")
                report.keyValue("B/C Ratio (layak >= 0,00)", plan.benefitCostRatio?.let(PlanAnalysisFormat::decimal) ?: "-")
                report.keyValue("Status kelayakan", plan.feasible?.let { if (it) "LAYAK" else "BELUM LAYAK" } ?: "Data belum lengkap")
                report.keyValue("Kebutuhan modal (defisit terdalam sebelum setoran)", money(plan.capitalNeedRupiah))
                report.keyValue("Setoran modal direncanakan", money(plan.plannedCapitalRupiah))
                report.keyValue("Modal yang masih kurang", money(plan.capitalShortfallRupiah))
            }

            report.finish()
            return ByteArrayOutputStream().use { output ->
                document.writeTo(output)
                output.toByteArray()
            }
        } finally {
            document.close()
        }
    }

    /**
     * What a lender or a cooperative asks for first, on the first page: this month's profit, where the money came
     * from and went (the "sumber dan penggunaan dana" report of the BI/IAI guideline for sole owners, the owner's
     * own money apart from the business's), what is still unpaid, and the last months. The records follow.
     */
    private fun realization(report: PdfReport, book: FinanceExportBook) {
        val current = book.month ?: return
        val months = book.months.filter { it.month <= current.month }
        // This month first; last month too, since early in a month that is the one a lender wants to see.
        (listOf(current) + months.dropLast(1).takeLast(1)).forEach { statement(report, it, book.events) }

        if (months.size > 1) {
            report.section("Bulan ke bulan", followingHeight = 60f)
            report.columns(listOf("Bulan", "Penjualan", "Untung / rugi", "Uang di akhir bulan"), heading = true)
            months.takeLast(12).forEach { report.columns(listOf(it.monthLabel(), money(it.salesRupiah), money(it.profitRupiah), money(it.cashOnHandRupiah))) }
        }

        report.section("Catatan uang masuk dan keluar (${book.events.size})", followingHeight = 40f)
        book.events.sortedWith(compareBy<FinancialEventEntity> { it.dateEpochDay }.thenBy { it.createdAtEpochMillis }).forEach { event ->
            val details = "${LocalDate.ofEpochDay(event.dateEpochDay).format(DATE)} - ${eventTypeLabel(event.type)}"
            report.listItem(event.description, details, money(event.amountRupiah))
        }
        if (book.events.isEmpty()) report.muted("Belum ada catatan.")
    }

    private fun statement(report: PdfReport, month: MonthlySummary, events: List<FinancialEventEntity>) {
        report.section("${if (month.profitRupiah < 0) "Rugi" else "Untung"} ${month.monthLabel()}", followingHeight = 120f)
        report.keyValue("Penjualan", money(month.salesRupiah))
        if (month.otherIncomeRupiah != 0L) report.keyValue("Pemasukan lain", money(month.otherIncomeRupiah))
        report.keyValue("Modal barang yang terjual (HPP)", money(-month.hppRupiah))
        report.keyValue("Biaya lain, termasuk penyusutan alat", money(-month.otherCostRupiah))
        report.total(if (month.profitRupiah < 0) "Rugi" else "Untung", money(kotlin.math.abs(month.profitRupiah)))
        month.profit.estimateNote()?.let { report.paragraph(it) }

        report.section("Uang masuk dan keluar ${month.monthLabel()}", followingHeight = 120f)
        month.fundRows(events).forEach { (label, value) ->
            if (value == null) report.subsection(label) else report.keyValue(label, money(value))
        }
        report.total("Uang di akhir bulan", money(month.cashOnHandRupiah))
        if (month.receivableRupiah != 0L) report.keyValue("Belum dibayar pelanggan", money(month.receivableRupiah))
        if (month.payableRupiah != 0L) report.keyValue("Utang ke pemasok", money(month.payableRupiah))
    }

    private class PdfReport(private val document: PdfDocument) {
        private val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CHARCOAL
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val bold = Paint(body).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        private val mutedPaint = Paint(body).apply { color = MUTED }
        private var page: PdfDocument.Page? = null
        private var pageNumber = 0
        private var y = TOP

        fun title(product: String, title: String) {
            ensurePage(120f)
            val canvas = requireNotNull(page).canvas
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 112f, Paint().apply { color = BLUE })
            canvas.drawText(product, LEFT, 49f, Paint(bold).apply { color = Color.WHITE; textSize = 20f })
            canvas.drawText(title, LEFT, 78f, Paint(body).apply { color = PALE; textSize = 13f })
            y = 140f
        }

        fun section(text: String, followingHeight: Float = 0f) {
            ensurePage(50f + followingHeight)
            y += 10f
            requireNotNull(page).canvas.drawText(text, LEFT, y, Paint(bold).apply { color = BLUE; textSize = 17f })
            y += 18f
            requireNotNull(page).canvas.drawRect(LEFT, y, PAGE_WIDTH - RIGHT, y + 1.5f, Paint().apply { color = PALE_BLUE })
            y += 17f
        }

        fun subsection(text: String) {
            ensurePage(34f)
            y += 5f
            requireNotNull(page).canvas.drawText(text, LEFT, y, Paint(bold).apply { textSize = 12f })
            y += 17f
        }

        fun keyValue(label: String, value: String) {
            ensurePage(20f)
            val canvas = requireNotNull(page).canvas
            canvas.drawText(label, LEFT, y, body)
            val valuePaint = Paint(bold).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(value, PAGE_WIDTH - RIGHT, y, valuePaint)
            y += 17f
        }

        fun total(label: String, value: String) {
            ensurePage(26f)
            requireNotNull(page).canvas.drawRect(LEFT, y - 11f, PAGE_WIDTH - RIGHT, y - 10.4f, Paint().apply { color = MUTED })
            y += 4f
            requireNotNull(page).canvas.drawText(label, LEFT, y, bold)
            requireNotNull(page).canvas.drawText(value, PAGE_WIDTH - RIGHT, y, Paint(bold).apply { textAlign = Paint.Align.RIGHT })
            y += 19f
        }

        /** A table row: the first cell on the left, the others right-aligned in equal columns. */
        fun columns(cells: List<String>, heading: Boolean = false) {
            ensurePage(18f)
            val paint = if (heading) Paint(bold).apply { color = MUTED } else body
            val right = Paint(paint).apply { textAlign = Paint.Align.RIGHT }
            requireNotNull(page).canvas.drawText(cells.first(), LEFT, y, paint)
            cells.drop(1).forEachIndexed { i, cell -> requireNotNull(page).canvas.drawText(cell, LEFT + CONTENT_WIDTH * (i + 2) / cells.size, y, right) }
            y += 16f
        }

        fun listItem(primary: String, details: String?, amount: String) {
            val primaryLines = wrap(primary, bold, CONTENT_WIDTH - 110f)
            val detailsLines = details?.let { wrap(it, mutedPaint, CONTENT_WIDTH - 110f) }.orEmpty()
            val height = 11f + primaryLines.size * 13f + detailsLines.size * 12f
            ensurePage(height)
            val canvas = requireNotNull(page).canvas
            primaryLines.forEach { line -> canvas.drawText(line, LEFT, y, bold); y += 13f }
            detailsLines.forEach { line -> canvas.drawText(line, LEFT, y, mutedPaint); y += 12f }
            val amountPaint = Paint(bold).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(amount, PAGE_WIDTH - RIGHT, y - detailsLines.size * 12f - 2f, amountPaint)
            canvas.drawRect(LEFT, y + 2f, PAGE_WIDTH - RIGHT, y + 2.6f, Paint().apply { color = DIVIDER })
            y += 11f
        }

        fun paragraph(text: String) {
            val lines = wrap(text, body, CONTENT_WIDTH)
            ensurePage(lines.size * 14f + 13f)
            y += 5f
            lines.forEach { line -> requireNotNull(page).canvas.drawText(line, LEFT, y, body); y += 14f }
            y += 8f
        }

        fun muted(text: String) {
            ensurePage(20f)
            requireNotNull(page).canvas.drawText(text, LEFT, y, mutedPaint)
            y += 18f
        }

        fun finish() {
            finishPage()
        }

        private fun ensurePage(requiredHeight: Float) {
            if (page == null || y + requiredHeight > PAGE_HEIGHT - BOTTOM) {
                finishPage()
                pageNumber += 1
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                y = TOP
                val canvas = requireNotNull(page).canvas
                canvas.drawText("Mankeu", LEFT, 26f, Paint(bold).apply { color = BLUE; textSize = 9f })
            }
        }

        private fun finishPage() {
            val current = page ?: return
            val footer = Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT; textSize = 8f }
            current.canvas.drawText("Halaman $pageNumber", PAGE_WIDTH - RIGHT, PAGE_HEIGHT - 20f, footer)
            document.finishPage(current)
            page = null
        }

        private fun wrap(text: String, paint: Paint, width: Float): List<String> {
            if (text.isBlank()) return listOf("")
            val lines = mutableListOf<String>()
            var current = ""
            text.split(Regex("\\s+")).forEach { word ->
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= width || current.isEmpty()) current = candidate
                else {
                    lines += current
                    current = word
                }
            }
            if (current.isNotEmpty()) lines += current
            return lines
        }
    }

    companion object {
        private const val PAGE_WIDTH = 595
        private const val PAGE_HEIGHT = 842
        private const val LEFT = 38f
        private const val RIGHT = 38f
        private const val TOP = 42f
        private const val BOTTOM = 42f
        private const val CONTENT_WIDTH = PAGE_WIDTH - LEFT - RIGHT
        private const val BLUE = 0xFF0061A4.toInt()
        private const val PALE_BLUE = 0xFFD1E4FF.toInt()
        private const val PALE = 0xFFF8F9FF.toInt()
        private const val CHARCOAL = 0xFF2C2A29.toInt()
        private const val MUTED = 0xFF686462.toInt()
        private const val DIVIDER = 0xFFE6E2DC.toInt()
        private val INDONESIAN = Locale.forLanguageTag("id-ID")
        private val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM uuuu", INDONESIAN)

        private fun money(value: Long): String =
            (if (value < 0) "-" else "") + "Rp${NumberFormat.getIntegerInstance(INDONESIAN).format(kotlin.math.abs(value))}"

        private fun formatInstant(epochMillis: Long): String = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd MMMM uuuu HH:mm", INDONESIAN))

        private fun eventTypeLabel(raw: String): String = runCatching { FinancialEventType.valueOf(raw) }.getOrNull()?.let { type ->
            when (type) {
                FinancialEventType.CASH_INCOME -> "Uang masuk"
                FinancialEventType.CASH_EXPENSE -> "Uang keluar"
                FinancialEventType.OWNER_CAPITAL -> "Modal pemilik"
                FinancialEventType.OWNER_DRAWING -> "Diambil untuk pribadi"
                FinancialEventType.ASSET_PURCHASE_CASH -> "Beli alat"
                FinancialEventType.CREDIT_PURCHASE -> "Belanja belum dibayar"
            }
        } ?: raw.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase)
    }
}

/**
 * One month's money by where it came from and what it was for; a null amount is a heading. The amounts, with the
 * opening balance, add up to the closing balance (FundRowsTest).
 */
internal fun MonthlySummary.fundRows(events: List<FinancialEventEntity>): List<Pair<String, Long?>> = buildList {
    add("Uang di awal bulan" to cashOnHandRupiah - cashChangeRupiah)
    add("Masuk" to null)
    add("Dari penjualan" to moneyInRupiah - otherIncomeRupiah)
    if (otherIncomeRupiah != 0L) add("Dari pemasukan lain" to otherIncomeRupiah)
    if (capitalInRupiah != 0L) add("Dari pemilik (tambahan modal)" to capitalInRupiah)
    add("Keluar" to null)
    val spent = events.filter { it.type == FinancialEventType.CASH_EXPENSE.name && java.time.YearMonth.from(LocalDate.ofEpochDay(it.dateEpochDay)) == month }
        .groupBy { it.category.ifBlank { "Lain-lain" } }.map { (category, rows) -> category to rows.sumOf { it.amountRupiah } }.sortedByDescending { it.second }
    spent.forEach { (category, amount) -> add(category to -amount) }
    // Whatever the business paid that is not one of those records keeps the sum whole.
    (moneyOutRupiah - spent.sumOf { it.second }).takeIf { it != 0L }?.let { add("Pengeluaran usaha lainnya" to -it) }
    if (assetSpendRupiah != 0L) add("Beli alat" to -assetSpendRupiah)
    if (drawingRupiah != 0L) add("Untuk pemilik (pribadi)" to -drawingRupiah)
}
