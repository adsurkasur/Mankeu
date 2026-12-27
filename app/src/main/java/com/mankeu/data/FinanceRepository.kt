package com.mankeu.data

import com.mankeu.domain.CostNature
import com.mankeu.domain.PlanAnalysis
import com.mankeu.domain.PlanCalculator
import com.mankeu.domain.Recurrence
import com.mankeu.exporter.TemplateCategory
import com.mankeu.exporter.FinanceExportNote
import com.mankeu.importer.ImportProduct
import com.mankeu.importer.ImportStockItem
import androidx.room.withTransaction
import com.mankeu.domain.BookMode
import com.mankeu.domain.DefaultMasterData
import com.mankeu.domain.CashFlowRecord
import com.mankeu.domain.CashFlowRole
import com.mankeu.domain.CategoryRole
import com.mankeu.domain.FinancialEventType
import com.mankeu.domain.FinancialSummary
import com.mankeu.domain.ProfitAsset
import com.mankeu.domain.ProfitExpense
import com.mankeu.domain.ProfitInputs
import com.mankeu.domain.ProfitSale
import com.mankeu.domain.ProfitBasis
import com.mankeu.domain.JournalEntry
import com.mankeu.domain.LedgerAccount
import com.mankeu.domain.LedgerPolicy
import com.mankeu.domain.MoneyEvent
import com.mankeu.domain.MonthPosting
import com.mankeu.domain.MonthlySummary
import com.mankeu.domain.Posting
import com.mankeu.domain.PostedRecord
import com.mankeu.domain.PostingSide
import com.mankeu.domain.PostingReportCalculator
import com.mankeu.domain.ProductMovementType
import com.mankeu.domain.ProductCosting
import com.mankeu.domain.RecordStockMovementUseCase
import com.mankeu.domain.SaleLineInput
import com.mankeu.domain.SalesMath
import com.mankeu.domain.StockItem
import com.mankeu.domain.StockItemEntity
import com.mankeu.domain.StockMovement
import com.mankeu.domain.StockMovementEntity
import com.mankeu.domain.StockMovementType
import com.mankeu.domain.TradeStep
import com.mankeu.domain.TradeStepKind
import com.mankeu.domain.TransactionCalculation
import com.mankeu.domain.toDomain
import com.mankeu.domain.tradeSaleCosts
import com.mankeu.exporter.FinanceExportBook
import com.mankeu.exporter.FinanceExportBundle
import com.mankeu.exporter.FinancePdfExporter
import com.mankeu.exporter.FinanceWorkbookExporter
import com.mankeu.importer.MankeuTemplate
import com.mankeu.importer.WorkbookImportPreview
import com.mankeu.sync.SyncSchema
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.UUID

data class EventDraft(
    val businessId: String,
    val projectId: String,
    val bookId: String,
    val type: FinancialEventType,
    val amountRupiah: Long,
    val date: LocalDate,
    val description: String,
    val category: String,
    val categoryId: String? = null,
    val reference: String? = null,
    val quantityText: String? = null,
    val unit: String? = null,
    val unitPriceRupiah: Long? = null,
    val budgetItemId: String? = null,
    val importBatchId: String? = null,
    /** Overrides the category's cost nature (DEC-014 B-1). */
    val costNature: CostNature? = null,
    /** The product a sale was for, with units in [quantityText] (DEC-014 B-7). */
    val productId: String? = null,
    /** Asset purchases only (DEC-014 B-4). */
    val usefulLifeMonths: Int? = null,
    /** The material an expense bought (spec #20). */
    val stockItemId: String? = null,
    /** Supplier of a CREDIT_PURCHASE (required there, F2-5), or the contact of any event. */
    val contactId: String? = null,
    /** CREDIT_PURCHASE only: when the supplier expects payment. */
    val dueDate: LocalDate? = null,
)

data class BudgetItemDraft(
    val bookId: String,
    val categoryId: String,
    val name: String,
    val quantityText: String? = null,
    val unit: String? = null,
    val unitPriceRupiah: Long? = null,
    val plannedTotalRupiah: Long? = null,
    val plannedDate: LocalDate? = null,
    val aliases: List<String> = emptyList(),
    val recurrence: Recurrence = Recurrence.ONCE,
    val costNature: CostNature? = null,
    val usefulLifeMonths: Int? = null,
)

/** One sale unit as the product editor edits it; [id] keeps an existing unit's id. */
data class SaleUnitDraft(val id: String? = null, val name: String, val contentText: String, val priceRupiah: Long)

/** One recipe line: a material and its quantity per batch, or a free cost per batch. */
data class RecipeLineDraft(val name: String, val stockItemId: String? = null, val quantityText: String? = null, val amountRupiah: Long? = null)

data class ProductDraft(
    val name: String,
    val baseUnit: String,
    val batchYieldText: String,
    val units: List<SaleUnitDraft>,
    val recipe: List<RecipeLineDraft>,
    val targetPerMonthText: String? = null,
    val sellFromMonth: Int = 1,
    val kind: com.mankeu.domain.ItemKind = com.mankeu.domain.ItemKind.MADE,
)

/** See [FinanceRepository.reviewImport]. */
data class ImportReview(
    val newCategories: List<Pair<String, CategoryRole>>,
    val conflicts: List<String>,
    val existingStockNames: List<String>,
    val previouslyImported: Boolean,
    val existingProductNames: List<String> = emptyList(),
    val newContactNames: List<String> = emptyList(),
    /** Rows the commit will actually add: the file's rows minus stock and products skipped by name. */
    val addedRowCount: Int = 0,
)

/** What [FinanceRepository.removeProject]/[FinanceRepository.removeBusiness] actually did. */
enum class ScopeRemoval { DELETED, ARCHIVED }

/** Which business/project the shell should select on launch. Nulls mean "nothing exists yet". */
data class WorkspaceSelection(val businessId: String?, val projectId: String?)

class FinanceRepository(
    private val database: AppDatabase,
    /** The current month for depreciation through today (F2-8); tests pin it. */
    private val currentMonth: () -> YearMonth = { YearMonth.now() },
) {
    private val dao = database.financeDao()
    val stockDao = database.stockDao()

    val businesses: Flow<List<BusinessEntity>> = dao.observeBusinesses()
    val notices: Flow<List<ImportNoticeEntity>> = dao.observeNotices()

    fun projects(businessId: String): Flow<List<ProjectEntity>> = dao.observeProjects(businessId)
    fun books(projectId: String): Flow<List<BookEntity>> = dao.observeBooks(projectId)
    fun categories(businessId: String): Flow<List<CategoryEntity>> = dao.observeCategories(businessId)
    fun budgetItems(bookId: String): Flow<List<BudgetItemEntity>> = dao.observeBudgetItems(bookId)

    /** Products of a business unit with sale units, recipe and stock movements (spec #5 #6 #9). */
    fun products(projectId: String): Flow<List<ProductRecord>> = combine(
        combine(dao.observeProducts(projectId), dao.observeProductUnits(projectId), dao.observeRecipeLines(projectId), ::Triple),
        combine(dao.observeProductMovements(projectId), dao.observeTradePurchases(projectId)) { movements, purchases -> movements to purchases },
        // Sales come from note lines (DEC-029 §8), consignment sends from consignment lines.
        dao.observeProductSaleLines(projectId),
        dao.observeConsignmentSends(projectId),
    ) { (products, units, recipe), (movements, purchases), sales, sends ->
        val unitsOf = units.groupBy { it.productId }
        val recipeOf = recipe.groupBy { it.productId }
        val movementsOf = movements.groupBy { it.productId }
        val salesOf = sales.groupBy { it.productId }
        val sendsOf = sends.groupBy { it.productId }
        val purchasesOf = purchases.groupBy { it.productId }
        products.map { ProductRecord(it, unitsOf[it.id].orEmpty(), recipeOf[it.id].orEmpty(), movementsOf[it.id].orEmpty(), salesOf[it.id].orEmpty(), sendsOf[it.id].orEmpty(), purchasesOf[it.id].orEmpty()) }
    }
    fun importBatches(projectId: String): Flow<List<ImportBatchEntity>> = dao.observeImportBatches(projectId)

    /** Runs [block] as one database transaction, for a caller composing several repository writes. */
    suspend fun <T> inTransaction(block: suspend () -> T): T = database.withTransaction(block)

    /**
     * The newest [RECENT_EVENT_LIMIT] rows, extended to finish the boundary date, for recent lists.
     * Catatan's pageable transaction-coherent input is [ledgerWindow].
     * Aggregates never read this — see [cashFlowRecords] and [categoryTotals].
     */
    fun eventsForBook(bookId: String): Flow<List<MoneyEvent>> =
        dao.observeEventsForBook(bookId, RECENT_EVENT_LIMIT).map { entities -> entities.map { it.toDomain() } }

    /** Initial budget is rows, extended to finish its boundary date, including note-only days. */
    fun ledgerWindow(projectId: String, rowLimit: Int = RECENT_EVENT_LIMIT): Flow<LedgerWindow> {
        require(rowLimit > 0)
        return onDataChange().map {
            database.withTransaction {
                val book = dao.getBooks(projectId).firstOrNull { it.mode == BookMode.REALIZATION.name }
                    ?: return@withTransaction LedgerWindow(projectId, "", null, emptyList(), emptyList(), false)
                val cutoff = dao.getLedgerCutoff(book.id, rowLimit)
                val events = cutoff?.let { dao.getLedgerEvents(book.id, it).map { row -> row.toDomain() } }.orEmpty()
                val lines = dao.getSaleLinesOfProject(projectId).groupBy { it.saleId }
                val payments = dao.getSalePaymentsOfProject(projectId).map { it.toDomain() }.groupBy { it.saleId }
                val contacts = dao.getAllContactsOfProject(projectId).associateBy { it.id }
                val sales = dao.getSalesOfProject(projectId).map { sale ->
                    SaleRecord(sale, lines[sale.id].orEmpty(), payments[sale.id].orEmpty(), contacts[sale.contactId])
                }
                LedgerWindow(projectId, book.id, cutoff?.let(LocalDate::ofEpochDay), events, sales,
                    cutoff?.let { dao.hasEarlierLedgerRows(book.id, it) } ?: false,
                    dao.getSupplierPaymentTotals(book.id).associate { it.purchaseId to it.totalRupiah })
            }
        }
    }

    fun eventCount(bookId: String): Flow<Int> = dao.observeEventCount(bookId)

    fun recordedMonthCount(bookId: String): Flow<Int> = dao.observeRecordedMonthCount(bookId)

    fun cashFlowRecords(bookId: String): Flow<List<CashFlowRecord>> =
        dao.observeCashFlowRows(bookId).map { rows ->
            rows.map { row ->
                CashFlowRecord(
                    id = row.id,
                    date = LocalDate.ofEpochDay(row.dateEpochDay),
                    type = FinancialEventType.valueOf(row.type),
                    cashFlowRole = CashFlowRole.valueOf(row.cashFlowRole),
                    amountRupiah = row.amountRupiah,
                )
            }
        }

    fun categoryTotals(bookId: String): Flow<List<CategoryTotalRow>> = dao.observeCategoryTotals(bookId)

    /**
     * The book's all-time summary from postings: cash flow, cash balance, receivable and payable. For
     * Realisasi the income/expense/profit lines are 0: profit exists only per month, in [monthlySummary]
     * (U2, P7), so there is no second profit path. Proyeksi keeps its posted lines.
     */
    fun accountingSummary(bookId: String): Flow<FinancialSummary> = onDataChange().map { summaryOf(bookId) }

    /** What profit is computed from, for the Realisasi book [bookId]; empty for Proyeksi. */
    fun profitInputs(bookId: String): Flow<ProfitInputs> = onDataChange().map { database.withTransaction { profitInputsOf(bookId) } }

    /**
     * The one summary of [month] (default: the current month) for the Realisasi book [bookId] (U2, P7):
     * everything a screen or export says about that month's profit, money, receivable and payable.
     */
    fun monthlySummary(bookId: String, month: YearMonth? = null): Flow<MonthlySummary> =
        onDataOrMonthChange().map { now -> database.withTransaction { MonthlySummary.of(month ?: now, profitInputsOf(bookId), monthPostingsOf(bookId)) } }

    /** Every month of the Realisasi book [bookId] through the current month; see [MonthlySummary.all]. */
    fun monthlySummaries(bookId: String): Flow<List<MonthlySummary>> =
        onDataOrMonthChange().map { now -> database.withTransaction { MonthlySummary.all(profitInputsOf(bookId), monthPostingsOf(bookId), now) } }

    /**
     * The current month, again on every data change and when the month turns over, so "bulan ini" follows
     * the calendar on a screen left open (U2 review M-4).
     */
    private fun onDataOrMonthChange(): Flow<YearMonth> {
        // ponytail: polls the clock once a minute; a date-change broadcast if this ever matters for battery.
        val months = flow { while (true) { emit(currentMonth()); delay(60_000) } }.distinctUntilChanged()
        return combine(onDataChange(), months) { _, month -> month }
    }

    private suspend fun monthPostingsOf(bookId: String): List<MonthPosting> =
        if (dao.getBookById(bookId)?.mode != BookMode.REALIZATION.name) emptyList()
        else dao.getMonthlyPostingTotals(bookId).map {
            MonthPosting(YearMonth.parse(it.month), PostedRecord("", CashFlowRole.valueOf(it.cashFlowRole), LedgerAccount.valueOf(it.account), PostingSide.valueOf(it.side), it.amountRupiah))
        }

    private fun onDataChange() = database.invalidationTracker.createFlow("financial_events", "postings", "journal_entries", "sales", "sale_lines", "categories", "books", "contacts", "businesses")

    private suspend fun summaryOf(bookId: String): FinancialSummary = database.withTransaction {
        val posted = dao.getPostingTotals(bookId).summary()
        if (dao.getBookById(bookId)?.mode != BookMode.REALIZATION.name) posted
        // Notes post no revenue (DEC-029 §2): the posted receivable is minus what was paid on them.
        else posted.copy(
            operatingIncomeRupiah = 0, operatingExpenseRupiah = 0, profitRupiah = 0,
            receivableRupiah = profitInputsOf(bookId).sales.sumOf { it.revenueRupiah } + posted.receivableRupiah,
        )
    }

    private suspend fun profitInputsOf(bookId: String): ProfitInputs {
        val book = dao.getBookById(bookId)
        if (book?.mode != BookMode.REALIZATION.name) return ProfitInputs(emptyList(), emptyList(), emptyList(), emptyList())
        val project = dao.getProject(book.projectId)
        val business = project?.let { dao.getBusiness(it.businessId) }
        val basis = runCatching { ProfitBasis.valueOf(business?.profitBasis ?: ProfitBasis.ITEM_COST.name) }.getOrDefault(ProfitBasis.ITEM_COST)
        val saleMonths = dao.getSaleMonths(book.projectId)
        val rows = dao.getProfitEventRows(bookId)
        fun date(row: ProfitEventRow) = LocalDate.ofEpochDay(row.dateEpochDay)
        return ProfitInputs(
            sales = saleMonths.map { ProfitSale(LocalDate.ofEpochDay(it.dateEpochDay), it.revenueRupiah, it.hppRupiah, it.hppEstimated, it.unknownCostCount, it.unknownCostRupiah) },
            otherIncome = rows.filter { it.type == FinancialEventType.CASH_INCOME.name }.map { date(it) to it.amountRupiah },
            expenses = rows.filter { it.type == FinancialEventType.CASH_EXPENSE.name || it.type == FinancialEventType.CREDIT_PURCHASE.name }
                .map { ProfitExpense(date(it), it.amountRupiah, it.includedInHpp, it.variable, it.uncertainCategoryCount) },
            assets = rows.filter { it.type == FinancialEventType.ASSET_PURCHASE_CASH.name }
                .map { ProfitAsset(date(it), it.amountRupiah, it.usefulLifeMonths ?: PlanAssembly.DEFAULT_ASSET_LIFE_MONTHS) },
            basis = basis,
        )
    }

    private fun List<PostingTotalRow>.summary() = PostingReportCalculator.calculate(
        map {
            PostedRecord(
                eventId = "",
                cashFlowRole = CashFlowRole.valueOf(it.cashFlowRole),
                account = LedgerAccount.valueOf(it.account),
                side = PostingSide.valueOf(it.side),
                amountRupiah = it.amountRupiah,
            )
        },
    )

    suspend fun buildProjectExportBundle(projectId: String): FinanceExportBundle = database.withTransaction {
            val project = dao.getProject(projectId) ?: error("Proyek tidak ditemukan.")
            val business = dao.getBusiness(project.businessId) ?: error("Usaha tidak ditemukan.")
            val categories = dao.getCategories(business.id)
            val plan = planAnalysis(project, categories)
            val products = productsOf(project.id)
            val exportBooks = ensureBookPair(project.id).values.map { book ->
                // Proyeksi reports from the business plan when there is one, as on every screen.
                val summary = plan?.summary?.takeIf { book.mode == BookMode.PROJECTION.name } ?: summaryOf(book.id)
                FinanceExportBook(
                    book = book,
                    budgets = dao.getBudgetItems(book.id),
                    events = dao.getEventsForBook(book.id),
                    summary = summary,
                    month = if (book.mode == BookMode.REALIZATION.name) MonthlySummary.of(currentMonth(), profitInputsOf(book.id), monthPostingsOf(book.id)) else null,
                )
            }
            val notes = dao.getSalesForProject(project.id).filter { it.consignmentId == null }.map { sale ->
                FinanceExportNote(sale, dao.getSaleLines(sale.id), dao.getSalePayments(sale.id), sale.contactId?.let { dao.getContact(it) })
            }
            FinanceExportBundle(
                business = business,
                project = project,
                categories = categories,
                books = exportBooks,
                importBatches = dao.getImportBatches(project.id),
                notices = dao.getImportNotices(project.id),
                provenance = dao.getProvenance(project.id),
                stockItems = exportedStock(business.id, project.id, products, exportBooks),
                stockMovements = stockDao.getManualMovements(business.id) + stockDao.getConsumptionOfProject(project.id),
                products = products,
                notes = notes,
                plan = plan,
                omittedFreeSaleLineCount = dao.countFreeSaleLines(project.id) - notes.sumOf { note -> note.lines.count { it.productId == null } },
            )
        }

    /**
     * What the unit sees, plus archived items a recipe line or a transaction still names, so a re-import can resolve them.
     * Each carries its current price (DEC-028 §2), which for a shared material may come from another unit's purchase
     * the export does not hold, so the copy costs the same after import (cleanup P10).
     */
    private suspend fun exportedStock(businessId: String, projectId: String, products: List<ProductRecord>, books: List<FinanceExportBook>): List<StockItemEntity> {
        val visible = stockDao.getStockItems(businessId, projectId)
        val used = stockDao.getConsumptionOfProject(projectId).map { it.stockItemId }
        val referenced = (products.flatMap { p -> p.recipe.mapNotNull { it.stockItemId } } + books.flatMap { b -> b.events.mapNotNull { it.stockItemId } } + used).toSet()
        val missing = (referenced - visible.map { it.id }.toSet()).mapNotNull { stockDao.getStockItem(it) }.filter { it.businessId == businessId }
        return (visible + missing).map { it.copy(basePriceRupiah = dao.latestPurchasePrice(it.id) ?: it.basePriceRupiah) }
    }

    data class WorkbookExport(val bytes: ByteArray, val omittedFreeSaleLineCount: Int)

    suspend fun exportProjectWorkbookWithNotice(projectId: String): WorkbookExport = database.withTransaction {
        val bundle = buildProjectExportBundle(projectId)
        require(dao.countTradePurchases(projectId) == 0) { "Ekspor Excel belum mendukung belanja barang dagangan. Gunakan Cadangan untuk menyimpan seluruh data." }
        require(dao.countConsignmentsForProject(projectId) == 0) { "Ekspor Excel belum mendukung titip jual. Gunakan Cadangan untuk menyimpan seluruh data." }
        require(bundle.books.flatMap { it.events }.none { it.type == FinancialEventType.CREDIT_PURCHASE.name || it.settlesEventId != null }) { "Ekspor Excel belum mendukung utang dan pelunasannya. Gunakan Cadangan untuk menyimpan seluruh data." }
        WorkbookExport(FinanceWorkbookExporter().export(bundle), bundle.omittedFreeSaleLineCount)
    }

    suspend fun exportProjectWorkbook(projectId: String): ByteArray = exportProjectWorkbookWithNotice(projectId).bytes

    /** The blank template, listing this business's active categories (or the defaults). */
    suspend fun exportTemplate(businessId: String?): ByteArray {
        val categories = businessId?.let { dao.getCategories(it).filter(CategoryEntity::active) }.orEmpty()
            .map { TemplateCategory(it.name, CategoryRole.parse(it.role), PlanAssembly.nature(it.costNature)) }
            .ifEmpty { DefaultMasterData.categories.map { TemplateCategory(it.name, it.role, it.costNature) } }
        return FinanceWorkbookExporter().template(categories)
    }

    private suspend fun productsOf(projectId: String): List<ProductRecord> =
        dao.getProducts(projectId).map { ProductRecord(it, dao.getProductUnits(it.id), dao.getRecipeLines(it.id), dao.getProductMovements(it.id)) }

    /** Material prices for HPP: the newest purchase's unit price, else the price entered with the item (DEC-028 §2). */
    private suspend fun materialPrices(businessId: String): Map<String, Long> =
        stockDao.getAllStockItems(businessId).associate { it.id to (dao.latestPurchasePrice(it.id) ?: it.basePriceRupiah) }

    /** The business plan of a unit, from the same rows the screens read (DEC-014). */
    /** Null when the unit has no plan yet, exactly as the screens decide (a legacy posted Proyeksi stays). */
    private suspend fun planAnalysis(project: ProjectEntity, categories: List<CategoryEntity>): PlanAnalysis? {
        val plan = ensureBookPair(project.id).getValue(BookMode.PROJECTION)
        val products = productsOf(project.id)
        val lines = dao.getBudgetItems(plan.id).filterNot { it.archived }
        if (products.isEmpty() && lines.isEmpty()) return null
        return PlanCalculator.analyse(PlanAssembly.planInputs(project, products, lines, categories, LocalDate.now(), materialPrices(project.businessId)))
    }

    /**
     * Creates or replaces a product with its sale units and per-batch recipe in one transaction
     * (spec #5 #6 #20). Every sale unit needs a positive content and price; the base unit, when sold
     * as such, holds exactly 1. Material lines must name a material of this business.
     */
    suspend fun saveProduct(projectId: String, id: String?, draft: ProductDraft): String = database.withTransaction {
        val name = draft.name.trim().also { require(it.isNotBlank()) { "Nama produk wajib diisi." } }
        val baseUnit = draft.baseUnit.trim().also { require(it.isNotBlank()) { "Satuan dasar wajib diisi." } }
        val batchYield = requireNotNull(TransactionCalculation.parseQuantity(draft.batchYieldText)) { "Hasil satu batch harus angka lebih dari nol." }
        require(draft.sellFromMonth >= 1) { "Bulan mulai dijual minimal bulan ke-1." }
        val target = draft.targetPerMonthText?.trim()?.ifBlank { null }
        require(target == null || TransactionCalculation.parseQuantity(target) != null) { "Target per bulan harus angka lebih dari nol." }
        val units = draft.units.filter { it.name.isNotBlank() }
        require(units.isNotEmpty()) { "Isi minimal satu satuan jual." }
        require(units.map { it.name.trim().lowercase() }.distinct().size == units.size) { "Nama satuan jual tidak boleh kembar." }
        units.forEach { u ->
            val content = requireNotNull(TransactionCalculation.parseQuantity(u.contentText)) { "Isi satuan \"${u.name.trim()}\" harus angka lebih dari nol." }
            require(u.priceRupiah > 0) { "Harga jual per ${u.name.trim()} harus lebih dari nol." }
            require(!u.name.trim().equals(baseUnit, ignoreCase = true) || content.compareTo(BigDecimal.ONE) == 0) {
                "\"$baseUnit\" adalah satuan dasar, isinya harus 1."
            }
        }
        val project = dao.getProject(projectId) ?: error("Unit usaha tidak ditemukan.")
        // Only a line with nothing in it is dropped; a cost with an amount but no name is refused, so the
        // saved HPP is the one the preview showed (final review I-3).
        val recipe = draft.recipe.filter { it.stockItemId != null || it.name.isNotBlank() || (it.amountRupiah ?: 0) > 0 }.map { line ->
            if (line.stockItemId != null) {
                val material = stockDao.getStockItem(line.stockItemId)
                require(material != null && material.businessId == project.businessId) { "Bahan tidak ditemukan di usaha ini." }
                require(TransactionCalculation.parseQuantity(line.quantityText) != null) { "Jumlah ${material.name} per batch harus angka lebih dari nol." }
                // The material's name is kept on the line, so a removed material still shows what was used.
                line.copy(name = material.name, amountRupiah = null)
            } else {
                require(line.name.isNotBlank()) { "Isi nama biaya Rp${java.text.NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(line.amountRupiah)}." }
                require((line.amountRupiah ?: 0) > 0) { "Biaya \"${line.name.trim()}\" harus lebih dari nol." }
                line.copy(name = line.name.trim(), quantityText = null)
            }
        }
        val now = System.currentTimeMillis()
        val existing = id?.let { dao.getProduct(it) }
        require(existing == null || batchYield > existing.batchLossText.replace(',', '.').toBigDecimal()) {
            "Hasil sekali buat harus lebih besar daripada susut yang tersimpan."
        }
        val productId = existing?.id ?: UUID.randomUUID().toString()
        val yieldText = batchYield.stripTrailingZeros().toPlainString()
        if (existing == null) {
            dao.insertProduct(
                ProductEntity(
                    id = productId,
                    projectId = projectId,
                    name = name,
                    unit = baseUnit,
                    batchYieldText = yieldText,
                    targetPerMonthText = target,
                    sortOrder = dao.getProducts(projectId).size,
                    createdAtEpochMillis = now,
                    sellFromMonth = draft.sellFromMonth,
                    kind = draft.kind.name,
                    tracksStock = draft.kind != com.mankeu.domain.ItemKind.SERVICE,
                ),
            )
        } else {
            require(existing.projectId == projectId) { "Produk berasal dari unit usaha lain." }
            dao.updateProduct(existing.copy(name = name, unit = baseUnit, batchYieldText = yieldText, targetPerMonthText = target, sellFromMonth = draft.sellFromMonth, updatedAtEpochMillis = now))
        }
        if (existing != null) carrySaleUnitsToPastSales(productId, units)
        dao.deleteProductUnits(productId)
        dao.insertProductUnits(
            units.mapIndexed { index, u ->
                ProductUnitEntity(
                    id = u.id ?: UUID.randomUUID().toString(),
                    productId = productId,
                    name = u.name.trim(),
                    contentText = requireNotNull(TransactionCalculation.parseQuantity(u.contentText)).stripTrailingZeros().toPlainString(),
                    priceRupiah = u.priceRupiah,
                    sortOrder = index,
                )
            },
        )
        dao.deleteRecipeLines(productId)
        dao.insertRecipeLines(
            recipe.mapIndexed { index, l ->
                ProductRecipeLineEntity(
                    id = UUID.randomUUID().toString(),
                    productId = productId,
                    name = l.name,
                    stockItemId = l.stockItemId,
                    quantityText = l.quantityText?.let { TransactionCalculation.parseQuantity(it)!!.stripTrailingZeros().toPlainString() },
                    amountRupiah = l.amountRupiah,
                    sortOrder = index,
                )
            },
        )
        productId
    }

    /**
     * Sales name their unit, not its id (final review I-2). A unit renamed in the editor (same
     * [SaleUnitDraft.id]) renames it on the product's past sales; removing a unit that sales still
     * name is refused, since those sales would silently count as the main unit.
     */
    private suspend fun carrySaleUnitsToPastSales(productId: String, units: List<SaleUnitDraft>) {
        val kept = units.filter { it.id != null }.associateBy { it.id }
        val old = dao.getProductUnits(productId)
        old.filter { it.id !in kept }.forEach { removed ->
            val used = dao.countSalesWithUnit(productId, removed.name)
            require(used == 0) { "Satuan \"${removed.name}\" masih dipakai di $used penjualan. Ubah penjualan itu dulu, atau ganti nama satuannya saja." }
        }
        val renamed = old.mapNotNull { unit -> kept[unit.id]?.name?.trim()?.takeIf { it != unit.name }?.let { unit to it } }
        // Through a placeholder, so two units swapping names do not merge their sales.
        renamed.forEach { (unit, _) -> dao.renameSaleUnit(productId, unit.name, "${unit.id}#") }
        renamed.forEach { (unit, name) -> dao.renameSaleUnit(productId, "${unit.id}#", name) }
    }

    /**
     * Produksi (spec #9): [batches] batches add batches × yield base units to stock, and use batches × quantity of
     * every recipe material (U-2, DEC-030 §3), stored per line so deleting the production gives them back.
     */
    suspend fun recordProduction(productId: String, batches: BigDecimal, date: LocalDate, notes: String) = database.withTransaction {
        require(batches.signum() > 0) { "Jumlah batch harus lebih dari nol." }
        val product = dao.getProduct(productId) ?: error("Produk tidak ditemukan.")
        require(product.kind == "MADE") { "Produksi hanya untuk barang yang dibuat sendiri." }
        val yield = (TransactionCalculation.parseQuantity(product.batchYieldText) ?: BigDecimal.ONE) - product.batchLossText.replace(',', '.').toBigDecimal()
        require(yield > BigDecimal.ZERO) { "Hasil produksi harus lebih besar daripada susut." }
        val now = System.currentTimeMillis()
        val productionId = UUID.randomUUID().toString()
        dao.insertProductMovement(
            ProductMovementEntity(
                id = productionId,
                productId = productId,
                movementType = ProductMovementType.PRODUCTION.name,
                quantityText = (batches * yield).stripTrailingZeros().toPlainString(),
                batchesText = batches.stripTrailingZeros().toPlainString(),
                dateEpochDay = date.toEpochDay(),
                notes = notes.trim(),
                createdAtEpochMillis = now,
            ),
        )
        stockDao.insertStockMovements(
            dao.getRecipeLines(productId).mapNotNull { line ->
                val perBatch = TransactionCalculation.parseQuantity(line.quantityText) ?: return@mapNotNull null
                // A recipe line may still name a material that was deleted; there is nothing to take it from.
                line.stockItemId?.takeIf { stockDao.getStockItem(it) != null }?.let { material ->
                    consumption(UUID.randomUUID().toString(), material, perBatch * batches, date, product.name, productionId, now)
                }
            },
        )
    }

    private fun consumption(id: String, stockItemId: String, quantity: BigDecimal, date: LocalDate, productName: String, productionId: String, createdAt: Long) =
        StockMovementEntity(
            id = id,
            stockItemId = stockItemId,
            movementType = StockMovementType.CONSUME.name,
            quantityText = quantity.stripTrailingZeros().toPlainString(),
            dateEpochDay = date.toEpochDay(),
            notes = productName,
            referenceEventId = productionId,
            createdAtEpochMillis = createdAt,
        )

    /** Hitung stok: the counted base units become the stock from [date] on; zero ("habis") is allowed. */
    suspend fun countProductStock(productId: String, counted: BigDecimal, date: LocalDate, notes: String) = database.withTransaction {
        require(counted.signum() >= 0) { "Jumlah stok tidak boleh negatif." }
        requireNotNull(dao.getProduct(productId)) { "Produk tidak ditemukan." }
        dao.insertProductMovement(
            ProductMovementEntity(
                id = UUID.randomUUID().toString(),
                productId = productId,
                movementType = ProductMovementType.ADJUSTMENT.name,
                quantityText = counted.stripTrailingZeros().toPlainString(),
                dateEpochDay = date.toEpochDay(),
                notes = notes.trim(),
                createdAtEpochMillis = System.currentTimeMillis(),
            ),
        )
        recostTrade(productId, date.toEpochDay())
    }

    /**
     * Deletes one production or stock count from a product's Riwayat stok (cleanup P1); the stock is
     * derived, so it follows at once. Correcting one is delete, then record again. Sales are changed in Catatan,
     * consignment sends and returns in the consignment (they also move what is at the store).
     */
    suspend fun deleteProductMovement(id: String) = database.withTransaction {
        val movement = dao.getProductMovement(id)
        require(dao.deleteProductionOrCount(id) == 1) { "Catatan produksi atau hitung stok tidak ditemukan." }
        stockDao.deleteOrphanConsumption()
        movement?.let { recostTrade(it.productId, it.dateEpochDay) }
    }

    suspend fun archiveProduct(id: String) = database.withTransaction { dao.archiveProduct(id, System.currentTimeMillis()) }

    /** Sets an expense category's default cost nature (DEC-014 B-1). */
    suspend fun setCategoryCostNature(id: String, nature: CostNature?) = database.withTransaction {
        val category = dao.getCategory(id) ?: error("Kategori tidak ditemukan.")
        require(nature == null || CategoryRole.parse(category.role) == CategoryRole.EXPENSE) { "Sifat biaya hanya untuk kategori pengeluaran." }
        dao.setCategoryCostNature(id, nature?.name)
    }

    /** "Biaya produksi (sudah dihitung di HPP)" on an expense category (F2-8). */
    suspend fun setCategoryIncludedInHpp(id: String, included: Boolean) = database.withTransaction {
        val category = dao.getCategory(id) ?: error("Kategori tidak ditemukan.")
        require(!included || CategoryRole.parse(category.role) == CategoryRole.EXPENSE) { "Hanya kategori pengeluaran yang bisa dihitung di HPP." }
        dao.setCategoryIncludedInHpp(id, included)
    }

    suspend fun exportProjectPdf(projectId: String): ByteArray =
        FinancePdfExporter().export(buildProjectExportBundle(projectId))

    /**
     * The workspace the app should open into, or nulls when the database is genuinely empty.
     *
     * Replaces `ensureStarterWorkspace()`, which used to *write* a business named "Usaha Saya" and
     * a project named "Umum" during startup so the shell always had something selected. That made
     * a first run look like an account someone else had already set up, and left the owner
     * renaming placeholders instead of naming their own farm. Deciding what exists is the owner's
     * call; this function only reads.
     *
     * The two `ensure...` calls below are deliberately kept: default categories and the
     * Proyeksi/Realisasi book pair are structural rows the domain requires for a business or
     * project that the owner *did* create, not named entities that appear in the scope selectors.
     */
    /** The [remembered] selection when it still exists, otherwise the first business and unit. */
    suspend fun currentWorkspace(remembered: WorkspaceSelection? = null): WorkspaceSelection = database.withTransaction {
        val business = remembered?.businessId?.let { dao.getBusiness(it) }?.takeUnless { it.archived }
            ?: dao.getBusinesses().firstOrNull()
            ?: return@withTransaction WorkspaceSelection(null, null)
        ensureDefaultCategories(business.id)
        val projects = dao.getProjects(business.id)
        val project = projects.firstOrNull { it.id == remembered?.projectId } ?: projects.firstOrNull()
        if (project != null) ensureBookPair(project.id)
        WorkspaceSelection(business.id, project?.id)
    }

    /**
     * Creates only the business. It no longer also inserts a general "Umum" project: a unit
     * (branch, field, season) is a real accounting scope with its own two books, and inventing one on the owner's
     * behalf is the same failure as the old starter workspace, one level down. The caller shows an
     * explicit "Tambah Unit Usaha" step instead.
     */
    suspend fun createBusiness(name: String): String = database.withTransaction {
        val cleanName = name.trim().also { require(it.isNotBlank()) { "Nama usaha wajib diisi." } }
        val now = System.currentTimeMillis()
        val business = BusinessEntity(UUID.randomUUID().toString(), cleanName, createdAtEpochMillis = now, profitBasis = "SIMPLE")
        dao.insertBusiness(business)
        ensureDefaultCategories(business.id)
        business.id
    }

    suspend fun setProfitBasis(businessId: String, basis: ProfitBasis) = database.withTransaction {
        val business = requireNotNull(dao.getBusiness(businessId)) { "Usaha tidak ditemukan." }
        dao.updateBusiness(business.copy(profitBasis = basis.name, updatedAtEpochMillis = System.currentTimeMillis()))
    }

    /** A business and its first unit in one transaction: never a business without a unit (DEC-022). */
    suspend fun createBusinessWithUnit(name: String, unitName: String): Pair<String, String> = database.withTransaction {
        val businessId = createBusiness(name)
        businessId to createProject(businessId, unitName)
    }

    suspend fun createProject(businessId: String, name: String): String = database.withTransaction {
        createProjectInternal(
            businessId = businessId,
            name = name.trim().also { require(it.isNotBlank()) { "Nama proyek wajib diisi." } },
            isGeneral = false,
        ).id
    }

    suspend fun renameBusiness(id: String, name: String) = database.withTransaction {
        val cleanName = name.trim().also { require(it.isNotBlank()) { "Nama usaha wajib diisi." } }
        val business = dao.getBusiness(id) ?: error("Usaha tidak ditemukan.")
        dao.updateBusiness(business.copy(name = cleanName, updatedAtEpochMillis = System.currentTimeMillis()))
    }

    suspend fun renameProject(id: String, name: String) = database.withTransaction {
        val cleanName = name.trim().also { require(it.isNotBlank()) { "Nama unit wajib diisi." } }
        val project = dao.getProject(id) ?: error("Unit tidak ditemukan.")
        dao.updateProject(project.copy(name = cleanName, updatedAtEpochMillis = System.currentTimeMillis()))
    }

    /**
     * Edits the whole field, not just its name.
     *
     * `description` and the two season dates were columns the schema has always carried and the UI
     * never wrote — a field could be named but not described or dated. The web equivalent
     * (`FinanceProject`) has always had a season label and a start/end date, so this closes a gap
     * rather than inventing a new concept.
     */
    suspend fun updateProjectDetails(
        id: String,
        name: String,
        description: String,
        startDate: LocalDate?,
        endDate: LocalDate?,
    ) = database.withTransaction {
        val cleanName = name.trim().also { require(it.isNotBlank()) { "Nama unit wajib diisi." } }
        require(startDate == null || endDate == null || !endDate.isBefore(startDate)) {
            "Tanggal selesai tidak boleh mendahului tanggal mulai."
        }
        val project = dao.getProject(id) ?: error("Unit tidak ditemukan.")
        dao.updateProject(
            project.copy(
                name = cleanName,
                description = description.trim(),
                startDateEpochDay = startDate?.toEpochDay(),
                endDateEpochDay = endDate?.toEpochDay(),
                updatedAtEpochMillis = System.currentTimeMillis(),
            ),
        )
    }

    /**
     * Removes a scope in the only way that is safe for each case, and says which it did.
     *
     * A scope the owner created by mistake and never used carries no history, so deleting it
     * outright is what they mean by "remove" and leaves nothing behind. A scope with records is a
     * different thing: every posted journal entry hangs off a book under a field under a business,
     * and deleting those rows would tear a hole in the audit trail the product is built on — so it
     * is archived instead, and the caller tells the owner that is what happened. Deciding here
     * rather than in the UI keeps the rule in one place and means no screen has to count rows to
     * know which button to draw.
     */
    suspend fun removeProject(id: String): ScopeRemoval = database.withTransaction {
        val project = dao.getProject(id) ?: error("Unit tidak ditemukan.")
        if (projectIsEmpty(project.id)) {
            dao.deleteProject(project.id)
            // Its products' production went with it (cascade); so does their use of shared materials.
            stockDao.deleteOrphanConsumption()
            ScopeRemoval.DELETED
        } else {
            dao.archiveProject(project.id, System.currentTimeMillis())
            ScopeRemoval.ARCHIVED
        }
    }

    suspend fun removeBusiness(id: String): ScopeRemoval = database.withTransaction {
        require(dao.getBusinesses().size > 1) { "Usaha terakhir tidak dapat dihapus." }
        val projects = dao.getProjects(id)
        return@withTransaction if (projects.all { projectIsEmpty(it.id) }) {
            dao.deleteBusiness(id)
            stockDao.deleteOrphanConsumption()
            ScopeRemoval.DELETED
        } else {
            val now = System.currentTimeMillis()
            dao.archiveProjectsOfBusiness(id, now)
            dao.archiveBusiness(id, now)
            ScopeRemoval.ARCHIVED
        }
    }

    private suspend fun projectIsEmpty(projectId: String): Boolean =
        dao.countEventsForProject(projectId) == 0 && dao.countBudgetItemsForProject(projectId) == 0 &&
            stockDao.countStockItemsOfProject(projectId) == 0 && dao.countSalesForProject(projectId) == 0 &&
            dao.countConsignmentsForProject(projectId) == 0

    suspend fun createCategory(
        businessId: String,
        name: String,
        role: CategoryRole,
        aliases: List<String> = emptyList(),
        costNature: CostNature? = null,
    ): String = database.withTransaction {
        val cleanName = name.trim().also { require(it.isNotBlank()) { "Nama kategori wajib diisi." } }
        // (business, role, normalizedName) is unique and archiving keeps the row, so re-adding an
        // archived name — by hand or from a workbook RAB — used to die on a raw constraint error.
        dao.findCategory(businessId, role.name, normalize(cleanName))?.let { existing ->
            require(!existing.active) { "Kategori \"$cleanName\" sudah ada." }
            dao.reactivateCategory(existing.id)
            return@withTransaction existing.id
        }
        val id = UUID.randomUUID().toString()
        dao.insertCategory(
            CategoryEntity(
                id = id,
                businessId = businessId,
                role = role.name,
                name = cleanName,
                normalizedName = normalize(cleanName),
                aliases = aliases.map(String::trim).filter(String::isNotBlank).distinct().joinToString("|"),
                createdAtEpochMillis = System.currentTimeMillis(),
                // Expenses default to fixed until the owner says otherwise (overheads are the safe BEP default).
                costNature = (costNature ?: CostNature.FIXED.takeIf { role == CategoryRole.EXPENSE })?.name,
                // A materials category made by hand or by an import starts counted in HPP, as the default one (F2-8).
                includedInHpp = DefaultMasterData.includedInHppByDefault(role, normalize(cleanName)),
            ),
        )
        id
    }

    suspend fun archiveCategory(id: String) = database.withTransaction { dao.archiveCategory(id) }

    suspend fun createBudgetItem(draft: BudgetItemDraft): String = database.withTransaction {
        val cleanName = draft.name.trim().also { require(it.isNotBlank()) { "Nama anggaran wajib diisi." } }
        require(draft.plannedTotalRupiah == null || draft.plannedTotalRupiah > 0) { "Total anggaran harus lebih dari nol." }
        require(draft.unitPriceRupiah == null || draft.unitPriceRupiah >= 0) { "Harga satuan tidak boleh negatif." }

        val book = dao.getBookById(draft.bookId) ?: error("Buku keuangan tidak ditemukan.")
        val project = dao.getProject(book.projectId) ?: error("Proyek tidak ditemukan.")
        val category = dao.getCategory(draft.categoryId) ?: error("Kategori tidak ditemukan.")
        require(category.businessId == project.businessId) { "Kategori dan buku berasal dari usaha yang berbeda." }

        val formulaTotal = calculateFormulaTotal(draft.quantityText, draft.unitPriceRupiah)
        val authoritativeTotal = draft.plannedTotalRupiah ?: formulaTotal
            ?: error("Isi total anggaran atau jumlah dan harga satuan.")
        val difference = if (formulaTotal == null) 0 else authoritativeTotal - formulaTotal
        val id = UUID.randomUUID().toString()
        val sortOrder = dao.getBudgetItems(draft.bookId).size + 1
        dao.insertBudgetItem(
            BudgetItemEntity(
                id = id,
                bookId = draft.bookId,
                categoryId = draft.categoryId,
                name = cleanName,
                normalizedName = normalize(cleanName),
                quantityText = draft.quantityText?.trim()?.ifBlank { null },
                unit = draft.unit?.trim()?.ifBlank { null },
                unitPriceRupiah = draft.unitPriceRupiah,
                plannedTotalRupiah = authoritativeTotal,
                plannedDateEpochDay = draft.plannedDate?.toEpochDay(),
                aliases = draft.aliases.map(String::trim).filter(String::isNotBlank).distinct().joinToString("|"),
                amountSource = if (draft.plannedTotalRupiah != null) "USER_TOTAL" else "QUANTITY_X_UNIT_PRICE",
                formulaDifferenceRupiah = difference,
                sortOrder = sortOrder,
                createdAtEpochMillis = System.currentTimeMillis(),
                costNature = draft.costNature?.name,
                recurrence = draft.recurrence.name,
                usefulLifeMonths = draft.usefulLifeMonths?.also { require(it > 0) { "Umur pakai harus lebih dari nol bulan." } },
            ),
        )
        id
    }

    suspend fun updateBudgetItem(id: String, draft: BudgetItemDraft) = database.withTransaction {
        val current = dao.getBudgetItem(id) ?: error("Item anggaran tidak ditemukan.")
        require(current.bookId == draft.bookId) { "Item anggaran berasal dari buku lain." }
        val cleanName = draft.name.trim().also { require(it.isNotBlank()) { "Nama anggaran wajib diisi." } }
        val category = dao.getCategory(draft.categoryId) ?: error("Kategori tidak ditemukan.")
        val book = dao.getBookById(draft.bookId) ?: error("Buku keuangan tidak ditemukan.")
        val project = dao.getProject(book.projectId) ?: error("Proyek tidak ditemukan.")
        require(category.businessId == project.businessId) { "Kategori dan buku berasal dari usaha yang berbeda." }
        val formulaTotal = calculateFormulaTotal(draft.quantityText, draft.unitPriceRupiah)
        val authoritativeTotal = draft.plannedTotalRupiah ?: formulaTotal
            ?: error("Isi total anggaran atau jumlah dan harga satuan.")
        require(authoritativeTotal > 0) { "Total anggaran harus lebih dari nol." }
        dao.updateBudgetItem(
            current.copy(
                categoryId = draft.categoryId,
                name = cleanName,
                normalizedName = normalize(cleanName),
                quantityText = draft.quantityText?.trim()?.ifBlank { null },
                unit = draft.unit?.trim()?.ifBlank { null },
                unitPriceRupiah = draft.unitPriceRupiah,
                plannedTotalRupiah = authoritativeTotal,
                plannedDateEpochDay = draft.plannedDate?.toEpochDay(),
                aliases = (current.aliases.split('|') + draft.aliases).map(String::trim).filter(String::isNotBlank).distinct().joinToString("|"),
                amountSource = if (draft.plannedTotalRupiah != null) "USER_TOTAL" else "QUANTITY_X_UNIT_PRICE",
                formulaDifferenceRupiah = if (formulaTotal == null) 0 else authoritativeTotal - formulaTotal,
                updatedAtEpochMillis = System.currentTimeMillis(),
                costNature = draft.costNature?.name,
                recurrence = draft.recurrence.name,
                usefulLifeMonths = draft.usefulLifeMonths,
            ),
        )
    }

    suspend fun archiveBudgetItem(id: String) = database.withTransaction {
        dao.archiveBudgetItem(id, System.currentTimeMillis())
    }

    /** A purchase of traded goods: money out, stock in, and the cost of the sales after it (DEC-057, DEC-058). */
    suspend fun recordTradePurchase(productId: String, quantity: BigDecimal, amountRupiah: Long, date: LocalDate): String = database.withTransaction {
        require(quantity.signum() > 0 && amountRupiah > 0) { "Jumlah dan total belanja harus lebih dari nol." }
        val product = requireNotNull(dao.getProduct(productId)) { "Barang tidak ditemukan." }
        require(product.kind == "TRADED" && !product.archived) { "Pilih barang dagangan aktif." }
        val project = requireNotNull(dao.getProject(product.projectId))
        val category = dao.getCategories(project.businessId).firstOrNull { it.active && it.includedInHpp && CategoryRole.parse(it.role) == CategoryRole.EXPENSE }
            ?: error("Aktifkan kategori belanja yang dihitung sebagai modal barang terlebih dahulu.")
        val book = ensureBookPair(project.id).getValue(BookMode.REALIZATION)
        val event = MoneyEvent(UUID.randomUUID().toString(), project.businessId, project.id, FinancialEventType.CASH_EXPENSE, amountRupiah, date,
            "Belanja ${product.name}", category.name, bookId = book.id, categoryId = category.id, quantityText = quantity.stripTrailingZeros().toPlainString(),
            unit = product.unit, productId = product.id)
        insertEventWithJournal(event)
        dao.insertTradePurchase(TradePurchaseEntity(event.id, product.id, quantity.stripTrailingZeros().toPlainString()))
        recostTrade(product.id, date.toEpochDay())
        event.id
    }

    /** Corrects a purchase of traded goods in place; stock and the cost of later sales follow (DEC-058). */
    suspend fun updateTradePurchase(eventId: String, quantity: BigDecimal, amountRupiah: Long, date: LocalDate) = database.withTransaction {
        require(quantity.signum() > 0 && amountRupiah > 0) { "Jumlah dan total belanja harus lebih dari nol." }
        val old = requireNotNull(dao.getEvent(eventId)) { "Transaksi tidak ditemukan." }
        val purchase = requireNotNull(dao.getTradePurchase(eventId)) { "Belanja barang dagangan tidak ditemukan." }
        val quantityText = quantity.stripTrailingZeros().toPlainString()
        replaceEvent(old, old.toDomain().copy(amountRupiah = amountRupiah, date = date, quantityText = quantityText))
        dao.insertTradePurchase(purchase.copy(quantityText = quantityText)) // the old row went with its event
        recostTrade(purchase.productId, minOf(old.dateEpochDay, date.toEpochDay()))
    }

    /** Swaps a stored event for its corrected self: same id and time recorded, journal rebuilt. */
    private suspend fun replaceEvent(old: FinancialEventEntity, event: MoneyEvent) {
        dao.deleteEvent(old.id)
        insertEventAndJournal(event, LedgerPolicy.journalFor(event), old.createdAtEpochMillis)
    }

    /**
     * Records a transaction. Until Task 5 removes the product picker from the income form, a Realisasi
     * sale naming a product becomes a paid one-line note with this event as its payment (DEC-029 M4),
     * so no product sale bypasses notes.
     */
    suspend fun recordEvent(draft: EventDraft): String = database.withTransaction {
        requireValid(draft)
        val event = draft.toEvent().withPurchasePrice()
        insertEventWithAutoNote(event)
        event.id
    }

    /**
     * Corrects a recorded transaction in place (DEC-019): the same id, import batch and creation
     * time, with a journal rebuilt from the corrected values. Only the journal references an
     * event, and it cascades, so this is one atomic swap.
     */
    suspend fun updateEvent(eventId: String, draft: EventDraft) = database.withTransaction {
        require(dao.getTradePurchase(eventId) == null) { "Ubah belanja barang dagangan lewat lembar belanjanya, supaya stoknya ikut." }
        val old = dao.getEvent(eventId) ?: error("Transaksi tidak ditemukan.")
        requireValid(draft)
        // The old form does not carry the phase-2 links (DEC-029); an edit keeps them, so a note payment
        // stays a payment (Kas / Piutang) instead of becoming revenue a second time.
        var event = draft.copy(importBatchId = old.importBatchId).toEvent().withPurchasePrice().copy(
            id = old.id,
            saleId = old.saleId,
            contactId = draft.contactId ?: old.contactId,
            dueDate = if (draft.type == FinancialEventType.CREDIT_PURCHASE) draft.dueDate else old.dueDateEpochDay?.let(LocalDate::ofEpochDay),
            settlesEventId = old.settlesEventId,
            contentText = old.contentText,
            payMethod = old.payMethod,
        )
        if (old.type == FinancialEventType.CREDIT_PURCHASE.name) {
            val paid = dao.getSupplierPayments(old.id).sumOf { it.amountRupiah }
            require(paid == 0L || event.type == FinancialEventType.CREDIT_PURCHASE) { "Belanja tempo ini sudah ada pembayarannya. Hapus pembayarannya dulu untuk mengubah jenisnya." }
            require(event.amountRupiah >= paid) { "Total belanja tidak boleh lebih kecil dari yang sudah dibayar ${rupiah(paid)}." }
        }
        old.settlesEventId?.let { purchaseId ->
            require(event.type == FinancialEventType.CASH_EXPENSE) { "Ini pembayaran utang; jenisnya tetap uang keluar." }
            require(event.bookId == old.bookId && event.projectId == old.projectId) { "Ini pembayaran utang; buku dan unitnya tetap." }
            val purchase = dao.getEvent(purchaseId)
            if (purchase != null) {
                require(event.date.toEpochDay() >= purchase.dateEpochDay) { "Tanggal bayar tidak boleh sebelum tanggal belanja." }
                val left = purchase.amountRupiah - dao.getSupplierPayments(purchaseId).filter { it.id != old.id }.sumOf { it.amountRupiah }
                require(event.amountRupiah <= left) { "Pembayaran ${rupiah(event.amountRupiah)} melebihi sisa utang ${rupiah(left)}." }
            }
        }
        val sale = old.saleId?.let { dao.getSale(it) }
        val autoNote = sale?.takeIf { isAutoPayment(old, it) }
        if (sale != null && autoNote == null) {
            // DEC-029 M3: a payment of a note stays a payment of that note, within what is owed.
            require(event.type == FinancialEventType.CASH_INCOME) { "Ini pembayaran nota; jenisnya tetap uang masuk." }
            require(event.bookId == old.bookId && event.projectId == old.projectId) { "Ini pembayaran nota; buku dan unitnya tetap." }
            require(event.date.toEpochDay() >= sale.dateEpochDay) { "Tanggal bayar tidak boleh sebelum tanggal nota." }
            require(sameSaleFields(old, event)) { "Ini pembayaran nota. Ubah produk dan jumlahnya lewat notanya." }
            val left = saleTotal(sale) - dao.getSalePayments(sale.id).filter { it.id != old.id }.sumOf { it.amountRupiah }
            require(event.amountRupiah <= left) { "Pembayaran ${rupiah(event.amountRupiah)} melebihi sisa tagihan nota ${rupiah(left)}." }
        }
        dao.deleteEvent(old.id)
        if (autoNote != null) {
            // M4: the note follows its payment; it is rebuilt below if this is still a product sale.
            dao.deleteSale(autoNote.id)
            event = event.copy(saleId = null)
        }
        insertEventWithAutoNote(event, createdAtEpochMillis = old.createdAtEpochMillis)
        if (autoNote != null) old.productId?.let { recostTrade(it, old.dateEpochDay) }
    }

    /** Whether an edit leaves a note payment's product, quantity and unit as they were (M3). */
    private fun sameSaleFields(old: FinancialEventEntity, event: MoneyEvent): Boolean {
        val oldQuantity = TransactionCalculation.parseQuantity(old.quantityText)
        val newQuantity = TransactionCalculation.parseQuantity(event.quantityText)
        return old.productId == event.productId &&
            (oldQuantity == null && newQuantity == null || oldQuantity != null && newQuantity != null && oldQuantity.compareTo(newQuantity) == 0) &&
            old.unit.orEmpty().trim().equals(event.unit.orEmpty().trim(), ignoreCase = true)
    }

    private suspend fun requireValid(draft: EventDraft) {
        require(draft.amountRupiah > 0) { "Nominal harus lebih dari nol." }
        val book = dao.getBookById(draft.bookId) ?: error("Buku keuangan tidak ditemukan.")
        val project = dao.getProject(draft.projectId) ?: error("Proyek tidak ditemukan.")
        require(book.projectId == project.id && project.businessId == draft.businessId) {
            "Lingkup usaha, proyek, dan buku tidak konsisten."
        }
        if (draft.categoryId != null) {
            val category = dao.getCategory(draft.categoryId) ?: error("Kategori tidak ditemukan.")
            require(category.businessId == draft.businessId) { "Kategori berasal dari usaha yang berbeda." }
        }
        if (draft.contactId != null) {
            val contact = dao.getContact(draft.contactId)
            require(contact != null && contact.businessId == draft.businessId) { "Kontak tidak ditemukan di usaha ini." }
        }
        require(draft.dueDate == null || draft.type == FinancialEventType.CREDIT_PURCHASE) { "Jatuh tempo hanya untuk belanja yang dibayar nanti." }
        if (draft.type == FinancialEventType.CREDIT_PURCHASE) {
            // F2-5 / DEC-029 §3: a credit purchase is a cost owed to a supplier, in the Realisasi book.
            require(book.mode == BookMode.REALIZATION.name) { "Belanja dibayar nanti hanya dicatat di Realisasi." }
            require(draft.contactId != null) { "Pilih pemasok untuk belanja yang dibayar nanti." }
            draft.categoryId?.let { dao.getCategory(it) }?.let { category ->
                require(CategoryRole.parse(category.role) == CategoryRole.EXPENSE) { "Belanja dibayar nanti hanya untuk kategori biaya." }
            }
            require(draft.dueDate == null || !draft.dueDate.isBefore(draft.date)) { "Jatuh tempo tidak boleh sebelum tanggal belanja." }
        }
        if (draft.stockItemId != null) {
            // A credit purchase prices its material too (DEC-029 §3, spec #20).
            require(draft.type == FinancialEventType.CASH_EXPENSE || draft.type == FinancialEventType.CREDIT_PURCHASE) { "Bahan hanya bisa dipilih untuk belanja (uang keluar)." }
            val material = stockDao.getStockItem(draft.stockItemId)
            require(material != null && material.businessId == draft.businessId) { "Bahan tidak ditemukan di usaha ini." }
            require(TransactionCalculation.parseQuantity(draft.quantityText) != null) { "Isi jumlah ${material.name} yang dibeli." }
        }
        val soldUnit = draft.unit?.trim()?.ifBlank { null }
        if (draft.productId != null && soldUnit != null) {
            val product = dao.getProduct(draft.productId) ?: error("Produk tidak ditemukan.")
            val known = listOf(product.unit) + dao.getProductUnits(product.id).map { it.name }
            require(known.any { it.equals(soldUnit, ignoreCase = true) }) {
                "\"$soldUnit\" bukan satuan jual ${product.name}. Pilih: ${known.distinct().joinToString()}."
            }
        }
    }

    /** A material purchase without a unit price takes amount ÷ quantity, so it can price the material (spec #20). */
    private fun MoneyEvent.withPurchasePrice(): MoneyEvent {
        if (stockItemId == null || unitPriceRupiah != null) return this
        val quantity = TransactionCalculation.parseQuantity(quantityText) ?: return this
        return copy(unitPriceRupiah = TransactionCalculation.derivedUnitPriceRupiah(amountRupiah, quantity))
    }

    /**
     * Materials and goods of a unit. [StockItem.basePriceRupiah] is the newest purchase's unit price
     * (spec #20, DEC-028 §2), else the price entered with the item; deleting that purchase restores it.
     */
    fun stockItems(businessId: String, projectId: String?): Flow<List<StockItem>> = combine(
        stockDao.observeStockItems(businessId, projectId),
        dao.observeMaterialPurchases(businessId),
        dao.observeMaterialStockPurchases(businessId),
        stockDao.observeBusinessMovements(businessId),
    ) { items, prices, purchases, movements ->
        val latest = prices.associate { it.stockItemId to it.unitPriceRupiah }
        // Stock is derived on read (U3, DEC-030 §3): opening + purchases + manual moves + counts − production use.
        val bought = purchases.mapNotNull { p ->
            // As typed: the form writes "2,5" (review C-1); parseQuantity reads both separators.
            TransactionCalculation.parseQuantity(p.quantityText)?.let { q ->
                StockMovement(p.id, p.stockItemId, StockMovementType.PURCHASE, q, LocalDate.ofEpochDay(p.dateEpochDay), p.description, createdAtEpochMillis = p.createdAtEpochMillis)
            }
        }
        val moved = (movements.mapNotNull { it.toDomain() } + bought).groupBy { it.stockItemId }
        items.map { item -> item.toDomain(moved[item.id].orEmpty()).let { it.copy(basePriceRupiah = latest[it.id] ?: it.basePriceRupiah) } }
    }

    suspend fun materialPrice(stockItemId: String): Long? =
        dao.latestPurchasePrice(stockItemId) ?: stockDao.getStockItem(stockItemId)?.basePriceRupiah

    /**
     * A new item belongs to [projectId] (a branch keeps its own stock) unless [shared], in which
     * case every unit of the business sees it. Names are unique among what one unit can see.
     */
    suspend fun createStockItem(
        businessId: String,
        projectId: String?,
        shared: Boolean,
        name: String,
        unit: String,
        basePriceRupiah: Long,
        initialStock: BigDecimal,
        minAlertStock: BigDecimal,
    ): String = database.withTransaction {
        val cleanName = name.trim().also { require(it.isNotBlank()) { "Nama barang wajib diisi." } }
        val cleanUnit = unit.trim().also { require(it.isNotBlank()) { "Satuan barang wajib diisi." } }
        require(basePriceRupiah >= 0) { "Harga beli tidak boleh negatif." }
        require(initialStock.signum() >= 0 && minAlertStock.signum() >= 0) { "Jumlah stok tidak boleh negatif." }
        val owner = projectId.takeUnless { shared }
        val visible = if (owner == null) stockDao.getAllStockItems(businessId) else stockDao.getStockItems(businessId, owner)
        require(visible.none { it.name.equals(cleanName, ignoreCase = true) }) {
            "Barang \"$cleanName\" sudah ada."
        }
        val now = System.currentTimeMillis()
        val item = StockItemEntity(
            id = UUID.randomUUID().toString(),
            businessId = businessId,
            name = cleanName,
            unit = cleanUnit,
            basePriceRupiah = basePriceRupiah,
            initialStockText = initialStock.stripTrailingZeros().toPlainString(),
            minAlertStockText = minAlertStock.stripTrailingZeros().toPlainString(),
            createdAtEpochMillis = now,
            projectId = owner,
        )
        stockDao.insertStockItem(item)
        item.id
    }

    /** A manual material move (Tambah / Pakai / Hitung ulang); the stock is derived from it. */
    suspend fun recordStockMovement(
        stockItemId: String,
        type: StockMovementType,
        quantity: BigDecimal,
        date: LocalDate,
        notes: String,
    ) = database.withTransaction {
        RecordStockMovementUseCase(stockDao).execute(stockItemId, type, quantity, date, notes).getOrThrow()
    }

    // ---- Contacts (F2-2, DEC-029 §9) ----------------------------------------------------------

    /** Active contacts of a business, by name. */
    fun contacts(businessId: String): Flow<List<ContactEntity>> = dao.observeContacts(businessId)

    /**
     * Creates or edits a contact. Names are unique per business whatever their case; at least one role.
     * A new contact with the name of an archived one brings that one back, since it holds the name.
     */
    suspend fun saveContact(businessId: String, id: String?, draft: ContactDraft): String = database.withTransaction {
        val name = draft.name.trim().also { require(it.isNotBlank()) { "Nama kontak wajib diisi." } }
        require(draft.isCustomer || draft.isSupplier) { "Pilih minimal satu peran: pelanggan atau pemasok." }
        requireNotNull(dao.getBusiness(businessId)) { "Usaha tidak ditemukan." }
        val key = normalize(name).ifBlank { name.lowercase(Locale.forLanguageTag("id-ID")) }
        val existing = id?.let { dao.getContact(it) ?: error("Kontak tidak ditemukan.") }
        require(existing == null || existing.businessId == businessId) { "Kontak berasal dari usaha lain." }
        val twin = dao.findContact(businessId, key)
        val now = System.currentTimeMillis()
        fun ContactEntity.filled() = copy(
            name = name,
            normalizedName = key,
            phone = draft.phone.trim().ifBlank { null },
            address = draft.address.trim().ifBlank { null },
            notes = draft.notes.trim().ifBlank { null },
            isCustomer = draft.isCustomer,
            isSupplier = draft.isSupplier,
            archived = false,
            updatedAtEpochMillis = now,
        )
        when {
            existing != null -> {
                require(twin == null || twin.id == existing.id) { "Kontak \"$name\" sudah ada." }
                dao.updateContact(existing.filled())
                existing.id
            }
            twin != null -> {
                require(twin.archived) { "Kontak \"$name\" sudah ada." }
                dao.updateContact(twin.filled())
                twin.id
            }
            else -> UUID.randomUUID().toString().also { newId ->
                dao.insertContact(ContactEntity(id = newId, businessId = businessId, name = name, normalizedName = key, createdAtEpochMillis = now).filled())
            }
        }
    }

    /** Contacts are archived, never deleted: notes and purchases keep naming them (DEC-029 §9). */
    suspend fun archiveContact(id: String) = database.withTransaction {
        require(dao.archiveContact(id, System.currentTimeMillis()) == 1) { "Kontak tidak ditemukan." }
    }

    // ---- Sale notes (spec #17, F2-3, F2-7, DEC-029 §2 §6 §7) ----------------------------------

    /** Notes of a unit, newest first, with lines, payments and customer. */
    fun sales(projectId: String): Flow<List<SaleRecord>> = saleRecords(
        dao.observeSales(projectId),
        dao.observeSaleLinesOfProject(projectId),
        dao.observeSalePayments(projectId),
        dao.observeAllContactsOfProject(projectId),
    )

    /** Notes of every unit of a business: the Kontak page's amounts per contact (DEC-029 §9). */
    fun salesOfBusiness(businessId: String): Flow<List<SaleRecord>> = saleRecords(
        dao.observeSalesOfBusiness(businessId),
        dao.observeSaleLinesOfBusiness(businessId),
        dao.observeSalePaymentsOfBusiness(businessId),
        dao.observeAllContacts(businessId),
    )

    private fun saleRecords(
        salesFlow: Flow<List<SaleEntity>>,
        linesFlow: Flow<List<SaleLineEntity>>,
        paymentsFlow: Flow<List<FinancialEventEntity>>,
        contactsFlow: Flow<List<ContactEntity>>,
    ): Flow<List<SaleRecord>> = combine(salesFlow, linesFlow, paymentsFlow, contactsFlow) { sales, lines, payments, contacts ->
        val linesOf = lines.groupBy { it.saleId }
        val paymentsOf = payments.groupBy { it.saleId }
        val contactOf = contacts.associateBy { it.id }
        sales.map { s -> SaleRecord(s, linesOf[s.id].orEmpty(), paymentsOf[s.id].orEmpty().map { it.toDomain() }, s.contactId?.let(contactOf::get)) }
    }

    /**
     * Creates ([id] null) or edits a note in one transaction. Lines, content and HPP are snapshots; an
     * edit replaces the lines and recomputes HPP at today's cost (§7) and keeps the payments, so
     * [SaleDraft.paidNowRupiah] only applies when creating. A consignment note keeps its store, and
     * its lines stay within what is left at the store.
     */
    suspend fun saveSale(projectId: String, id: String?, draft: SaleDraft): String = database.withTransaction {
        val project = dao.getProject(projectId) ?: error("Unit usaha tidak ditemukan.")
        val existing = id?.let { dao.getSale(it) ?: error("Nota tidak ditemukan.") }
        require(existing == null || existing.projectId == projectId) { "Nota berasal dari unit usaha lain." }
        require(draft.lines.isNotEmpty()) { "Isi minimal satu baris produk." }
        existing?.let { sale ->
            val payments = dao.getSalePayments(sale.id)
            val firstPaid = payments.minOfOrNull { it.dateEpochDay }
            require(firstPaid == null || (firstPaid == sale.dateEpochDay && paymentFollows(sale, draft, payments)) || draft.date.toEpochDay() <= firstPaid) { "Tanggal bayar tidak boleh sebelum tanggal nota. Ubah atau hapus pembayarannya dulu." }
        }
        val consignment = existing?.consignmentId?.let { dao.getConsignment(it) }
        val lines = if (consignment == null) {
            draft.lines.map { noteLine(project, it) }
        } else {
            require(draft.contactId == consignment.contactId) { "Nota titip tetap atas nama toko yang dititipi." }
            val byProduct = dao.getConsignmentLines(consignment.id).associateBy { it.productId }
            draft.lines.map { l ->
                val productId = requireNotNull(l.productId) { "Baris bebas tidak dapat dicatat sebagai penjualan titipan." }
                val sent = byProduct[productId] ?: error("Produk ini tidak ada di titipan toko tersebut.")
                require(l.unitName.trim().equals(sent.unitName, ignoreCase = true)) { "Nota titip memakai satuan titipan: ${sent.unitName}." }
                val quantity = requireNotNull(TransactionCalculation.parseQuantity(l.quantityText)) { "Jumlah ${productName(productId)} harus angka lebih dari nol." }
                require(l.unitPriceRupiah > 0) { "Harga ${productName(productId)} per ${sent.unitName} harus lebih dari nol." }
                NoteLine(productId, productName(productId), sent.unitName, contentOf(sent.contentText), quantity, l.unitPriceRupiah)
            }.also { requireWithinConsignment(consignment, it, exceptSaleId = existing.id) }
        }
        writeSale(project, existing, draft, consignment?.id, lines)
    }

    /** A payment of a note: refused above what is still owed. */
    suspend fun recordSalePayment(saleId: String, amountRupiah: Long, date: LocalDate): String = database.withTransaction {
        val sale = dao.getSale(saleId) ?: error("Nota tidak ditemukan.")
        require(amountRupiah > 0) { "Nominal pembayaran harus lebih dari nol." }
        require(date.toEpochDay() >= sale.dateEpochDay) { "Tanggal bayar tidak boleh sebelum tanggal nota." }
        val outstanding = SalesMath.outstanding(saleTotal(sale), dao.getSalePayments(saleId).sumOf { it.amountRupiah })
        require(outstanding > 0) { "Nota ini sudah lunas." }
        require(amountRupiah <= outstanding) { "Pembayaran ${rupiah(amountRupiah)} melebihi sisa tagihan ${rupiah(outstanding)}." }
        insertSalePayment(sale, amountRupiah, date)
    }

    /**
     * One payment from a customer over their open notes [saleIds], oldest first (U5 "Terima bayar"):
     * each note gets at most what it still owes ([SalesMath.allocate]); notes dated after [date] are
     * left out. Returns the payment ids. All or nothing.
     */
    suspend fun recordCustomerPayment(saleIds: List<String>, amountRupiah: Long, date: LocalDate): List<String> = database.withTransaction {
        require(amountRupiah > 0) { "Nominal pembayaran harus lebih dari nol." }
        val notes = saleIds.map { dao.getSale(it) ?: error("Nota tidak ditemukan.") }
            .filter { it.dateEpochDay <= date.toEpochDay() }
            .sortedWith(compareBy<SaleEntity>({ it.dateEpochDay }, { it.createdAtEpochMillis }))
        val owed = notes.map { SalesMath.outstanding(saleTotal(it), dao.getSalePayments(it.id).sumOf { p -> p.amountRupiah }) }
        require(amountRupiah <= owed.sum()) { "Pembayaran ${rupiah(amountRupiah)} melebihi sisa tagihan ${rupiah(owed.sum())}." }
        notes.zip(SalesMath.allocate(owed, amountRupiah)).filter { it.second > 0 }.map { (sale, share) -> insertSalePayment(sale, share, date) }
    }

    /** Deletes a note with its payments; returns how many payments went with it (the UI names them before). */
    suspend fun deleteSale(id: String): Int = database.withTransaction {
        val sale = dao.getSale(id) ?: error("Nota tidak ditemukan.")
        val productIds = dao.getSaleLines(id).mapNotNull { it.productId }.distinct()
        val payments = dao.getSalePayments(id)
        payments.forEach { dao.deleteEvent(it.id) }
        require(dao.deleteSale(id) == 1) { "Nota tidak ditemukan." }
        productIds.forEach { recostTrade(it, sale.dateEpochDay) }
        payments.size
    }

    /** Deletes one payment and keeps its note, which then owes that amount again. */
    suspend fun deleteSalePayment(eventId: String) = database.withTransaction {
        val saleId = requireNotNull(dao.getEvent(eventId)?.saleId) { "Pembayaran tidak ditemukan." }
        require(dao.getSale(saleId)?.contactId != null) { "Pilih pelanggan di nota ini dulu, supaya jelas siapa yang belum bayar." }
        dao.deleteEvent(eventId)
    }

    /** The one payment of a paid note without a customer is the note's own: amount and date follow it (DEC-058). */
    private suspend fun paymentFollows(sale: SaleEntity, draft: SaleDraft, payments: List<FinancialEventEntity>) =
        SalesMath.paymentFollowsTotal(draft.contactId != null, payments.size, payments.sumOf { it.amountRupiah }, saleTotal(sale))

    private data class NoteLine(val productId: String?, val name: String, val unitName: String, val content: BigDecimal, val quantity: BigDecimal, val unitPriceRupiah: Long)

    private suspend fun productName(productId: String) = dao.getProduct(productId)?.name ?: "produk"

    private fun contentOf(text: String) = TransactionCalculation.parseQuantity(text) ?: BigDecimal.ONE

    /** A line of a regular note: a product of this unit, sold by its base unit or one of its sale units. */
    private suspend fun noteLine(project: ProjectEntity, line: SaleLineDraft): NoteLine {
        val productId = line.productId
        val name = line.name.trim()
        if (productId == null) {
            require(name.isNotBlank()) { "Nama baris harus diisi." }
            val quantity = requireNotNull(TransactionCalculation.parseQuantity(line.quantityText)) { "Jumlah $name harus angka lebih dari nol." }
            require(quantity > BigDecimal.ZERO) { "Jumlah $name harus lebih dari nol." }
            require(line.unitPriceRupiah > 0) { "Harga $name harus lebih dari nol." }
            return NoteLine(null, name, line.unitName.trim(), BigDecimal.ONE, quantity, line.unitPriceRupiah)
        }
        val record = productRecord(productId)
        require(record != null && record.product.projectId == project.id) { "Produk tidak ditemukan di unit usaha ini." }
        val product = record.product
        val known = (listOf(product.unit) + record.units.sortedBy { it.sortOrder }.map { it.name }).distinct()
        val unit = known.firstOrNull { it.equals(line.unitName.trim(), ignoreCase = true) }
            ?: throw IllegalArgumentException("\"${line.unitName.trim()}\" bukan satuan jual ${product.name}. Pilih: ${known.joinToString()}.")
        val quantity = requireNotNull(TransactionCalculation.parseQuantity(line.quantityText)) { "Jumlah ${product.name} harus angka lebih dari nol." }
        require(line.unitPriceRupiah > 0) { "Harga ${product.name} per $unit harus lebih dari nol." }
        return NoteLine(product.id, product.name, unit, record.contentOf(unit), quantity, line.unitPriceRupiah)
    }

    /**
     * Gives every sale of a traded product from [fromDay] on the cost its history now supports
     * (DEC-058). Called after any change to that history, so nothing in it has to be refused. An
     * imported note keeps the cost its file stated while there is no purchase to price it from.
     * ponytail: replays the product's whole history; start from a stored state if that gets slow.
     */
    private suspend fun recostTrade(productId: String, fromDay: Long) {
        val record = productRecord(productId) ?: return
        if (record.product.kind != "TRADED" || record.recipe.isNotEmpty()) return
        val movements = dao.getProductMovements(productId)
        if (dao.tradeSyncEnabled() || dao.countTradeConsignmentLines(productId) > 0 || movements.any { it.movementType != ProductMovementType.ADJUSTMENT.name }) {
            dao.forgetTradeCosts(productId, fromDay)
            return
        }
        val sales = dao.getTradeSaleLines(productId)
        val costs = tradeSaleCosts(
            dao.getTradePurchaseHistory(productId).map { TradeStep(it.id, TradeStepKind.BUY, it.dateEpochDay, it.createdAtEpochMillis, it.quantityText.toBigDecimal(), it.amountRupiah) } +
                movements.map { TradeStep(it.id, TradeStepKind.COUNT, it.dateEpochDay, it.createdAtEpochMillis, it.quantityText.toBigDecimal()) } +
                sales.map { TradeStep(it.id, TradeStepKind.SELL, it.dateEpochDay, it.createdAtEpochMillis, base(it.quantityText, it.contentText)) },
        )
        sales.filter { it.dateEpochDay >= fromDay }.forEach { line ->
            val cost = costs[line.id]
            if (cost == null && line.imported) return@forEach
            if (line.hppRupiah != (cost ?: 0L) || line.costKnown != (cost != null)) dao.setSaleLineCost(line.id, cost ?: 0L, cost != null)
        }
    }

    private suspend fun productRecord(productId: String): ProductRecord? =
        dao.getProduct(productId)?.let { ProductRecord(it, dao.getProductUnits(it.id), dao.getRecipeLines(it.id)) }

    /** Writes a validated note: totals through [SalesMath], HPP per line at today's cost (spec #6), a payment when created paid. */
    private suspend fun writeSale(project: ProjectEntity, existing: SaleEntity?, draft: SaleDraft, consignmentId: String?, lines: List<NoteLine>): String {
        val inputs = lines.map { SaleLineInput(it.productId, it.quantity, it.unitPriceRupiah, 0) }
        val subtotal = SalesMath.subtotal(inputs)
        require(draft.discountRupiah in 0..subtotal) { "Diskon harus antara Rp0 dan subtotal ${rupiah(subtotal)}." }
        val total = SalesMath.total(inputs, draft.discountRupiah)
        val payments = existing?.let { dao.getSalePayments(it.id) }.orEmpty()
        val alreadyPaid = if (existing == null) null else payments.sumOf { it.amountRupiah }
        val paymentFollows = existing != null && paymentFollows(existing, draft, payments)
        if (alreadyPaid == null) {
            require(draft.paidNowRupiah in 0..total) { "Dibayar sekarang harus antara Rp0 dan total ${rupiah(total)}." }
        } else {
            require(paymentFollows || total >= alreadyPaid) { "Total nota ${rupiah(total)} lebih kecil dari yang sudah dibayar ${rupiah(alreadyPaid)}. Hapus pembayarannya dulu." }
        }
        val paid = if (paymentFollows) total else alreadyPaid ?: draft.paidNowRupiah
        val contact = draft.contactId?.let { dao.getContact(it) }
        require(draft.contactId == null || contact?.businessId == project.businessId) { "Pelanggan tidak ditemukan di usaha ini." }
        // F2-3: a note that is not fully paid needs a customer; a paid one may be "Umum".
        require(paid >= total || contact != null) { "Pilih pelanggan untuk nota yang belum lunas." }
        require(draft.dueDate == null || !draft.dueDate.isBefore(draft.date)) { "Jatuh tempo tidak boleh sebelum tanggal nota." }

        val prices = materialPrices(project.businessId)
        val previousLines = existing?.let { dao.getSaleLines(it.id).sortedBy { line -> line.sortOrder } }.orEmpty()
        val unchangedLines = existing != null && previousLines.size == lines.size && previousLines.zip(lines).all { (before, after) ->
            before.productId == after.productId && (after.productId != null || before.name == after.name) && before.unitName.equals(after.unitName, ignoreCase = true) &&
                TransactionCalculation.parseQuantity(before.quantityText)?.compareTo(after.quantity) == 0 && before.unitPriceRupiah == after.unitPriceRupiah
        }
        val tradeIds = (lines.mapNotNull { it.productId } + previousLines.mapNotNull { it.productId }).distinct().filter { dao.getProduct(it)?.kind == "TRADED" }
        val reuseSnapshots = unchangedLines && (tradeIds.isEmpty() || existing?.dateEpochDay == draft.date.toEpochDay())
        val now = System.currentTimeMillis()
        val saleId = existing?.id ?: UUID.randomUUID().toString()
        val sale = SaleEntity(
            id = saleId,
            businessId = project.businessId,
            projectId = project.id,
            contactId = contact?.id,
            dateEpochDay = draft.date.toEpochDay(),
            dueDateEpochDay = draft.dueDate?.toEpochDay(),
            discountRupiah = draft.discountRupiah,
            notes = draft.notes.trim(),
            consignmentId = consignmentId,
            // An edit recomputes HPP at today's cost, so it is no longer the migration's estimate (§7).
            hppEstimated = if (reuseSnapshots) existing?.hppEstimated ?: false else false,
            importBatchId = existing?.importBatchId,
            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
            updatedAtEpochMillis = now,
        )
        val entities = if (reuseSnapshots) previousLines else lines.mapIndexed { index, l ->
            val record = l.productId?.let { productRecord(it) }
            require(l.productId == null || record != null && record.product.projectId == project.id) { "Produk tidak ditemukan di unit usaha ini." }
            val productCost = record?.let { ProductCosting.cost(it.spec, prices) }
            val manual = record?.product?.manualCostRupiah?.takeIf { record.recipe.isEmpty() && record.product.kind != "TRADED" }
            val traded = record?.product?.kind == "TRADED" && record.recipe.isEmpty()
            SaleLineEntity(
                id = UUID.randomUUID().toString(),
                saleId = saleId,
                productId = l.productId,
                unitName = l.unitName,
                contentText = l.content.stripTrailingZeros().toPlainString(),
                quantityText = l.quantity.stripTrailingZeros().toPlainString(),
                unitPriceRupiah = l.unitPriceRupiah,
                totalRupiah = SalesMath.lineTotal(l.quantity, l.unitPriceRupiah),
                hppRupiah = if (traded || record == null) 0 else if (manual != null) TransactionCalculation.computeTotalRupiah(l.content * l.quantity, manual) else ProductCosting.hpp(record.spec, prices, l.content * l.quantity),
                sortOrder = index,
                name = record?.product?.name ?: l.name,
                // A traded line is priced from the product's history below, once it is stored.
                costKnown = !traded && record != null && (manual != null || productCost?.complete == true),
            )
        }
        if (existing == null) {
            dao.insertSale(sale)
        } else {
            dao.updateSale(sale)
            if (!reuseSnapshots) dao.deleteSaleLines(saleId)
            // Edited here, its payments are plain payments: an old-form product sale (DEC-029 M4) stops
            // following its payment, and the payment no longer claims one product and quantity.
            if (!reuseSnapshots) dao.clearSaleFieldsOfPayments(saleId)
        }
        if (!reuseSnapshots) {
            dao.insertSaleLines(entities)
            tradeIds.forEach { recostTrade(it, minOf(existing?.dateEpochDay ?: sale.dateEpochDay, sale.dateEpochDay)) }
        }
        if (paymentFollows) dao.getSalePayments(saleId).single().let { payment ->
            val day = if (payment.dateEpochDay == existing?.dateEpochDay) sale.dateEpochDay else payment.dateEpochDay
            if (total == 0L) dao.deleteEvent(payment.id)
            else if (total != payment.amountRupiah || day != payment.dateEpochDay) {
                replaceEvent(payment, payment.toDomain().copy(amountRupiah = total, date = LocalDate.ofEpochDay(day)))
            }
        }
        if (existing == null && draft.paidNowRupiah > 0) insertSalePayment(sale, draft.paidNowRupiah, draft.date)
        return saleId
    }

    private suspend fun saleTotal(sale: SaleEntity) = dao.getSaleLines(sale.id).sumOf { it.totalRupiah } - sale.discountRupiah

    /** A note payment: uang masuk with the note's id, Kas / Piutang (DEC-029 §2), in the unit's Realisasi book. */
    private suspend fun insertSalePayment(sale: SaleEntity, amountRupiah: Long, date: LocalDate): String {
        val customer = sale.contactId?.let { dao.getContact(it)?.name } ?: "Umum"
        val event = MoneyEvent(
            id = UUID.randomUUID().toString(),
            businessId = sale.businessId,
            projectId = sale.projectId,
            bookId = ensureBookPair(sale.projectId).getValue(BookMode.REALIZATION).id,
            type = FinancialEventType.CASH_INCOME,
            amountRupiah = amountRupiah,
            date = date,
            description = "Bayar nota $customer",
            category = SALE_PAYMENT_CATEGORY,
            saleId = sale.id,
            contactId = sale.contactId,
        )
        insertEventWithJournal(event)
        return event.id
    }

    /**
     * DEC-029 M4: the paid one-line note an old-form product sale becomes (same shape as F2-4, with the
     * HPP at today's cost, not estimated). [event] already carries `saleId = <eventId>-s`.
     */
    private suspend fun insertAutoNote(event: MoneyEvent, createdAtEpochMillis: Long, record: ProductRecord?, materialPrices: Map<String, Long>) {
        val (sale, line) = LegacySaleShape.convert(
            LegacySaleShape.OldSale(
                eventId = event.id,
                businessId = event.businessId,
                projectId = event.projectId,
                productId = requireNotNull(event.productId),
                dateEpochDay = event.date.toEpochDay(),
                createdAtEpochMillis = createdAtEpochMillis,
                amountRupiah = event.amountRupiah,
                quantityText = event.quantityText,
                unit = event.unit,
                unitPriceRupiah = event.unitPriceRupiah,
                importBatchId = event.importBatchId,
            ),
            record,
            materialPrices,
        )
        dao.insertSale(sale.copy(hppEstimated = false))
        dao.insertSaleLines(listOf(line))
    }

    /** An old-form product sale in a Realisasi book (DEC-029 M4); Proyeksi rows never were stock. */
    private suspend fun isProductSale(event: MoneyEvent): Boolean =
        event.type == FinancialEventType.CASH_INCOME && event.productId != null &&
            dao.getBookById(event.bookId)?.mode == BookMode.REALIZATION.name

    /** The payment an M4 note was made for, so the old form's Ubah/Hapus act on the whole sale. */
    private fun isAutoPayment(event: FinancialEventEntity, sale: SaleEntity) =
        sale.id == LegacySaleShape.saleId(event.id) && !sale.hppEstimated && event.productId != null

    /** Inserts [event]; an old-form product sale also gets its note (DEC-029 M4). */
    private suspend fun insertEventWithAutoNote(event: MoneyEvent, createdAtEpochMillis: Long = System.currentTimeMillis()) {
        insertEventLinkingNote(event, createdAtEpochMillis)?.let { linked ->
            val productId = requireNotNull(linked.productId)
            insertAutoNote(linked, createdAtEpochMillis, productRecord(productId), materialPrices(linked.businessId))
            recostTrade(productId, linked.date.toEpochDay())
        }
    }

    /** Inserts [event]; returns it linked to its note-to-be when it is an old-form product sale (M4), else null. */
    private suspend fun insertEventLinkingNote(event: MoneyEvent, createdAtEpochMillis: Long): MoneyEvent? {
        val linked = event.takeIf { it.saleId == null && isProductSale(it) }?.copy(saleId = LegacySaleShape.saleId(event.id))
        val written = linked ?: event
        insertEventAndJournal(written, LedgerPolicy.journalFor(written), createdAtEpochMillis)
        return linked
    }

    // ---- Supplier credit (F2-5, DEC-029 §3) ---------------------------------------------------

    /** Credit purchases of a business with their payments and supplier, newest first. */
    fun payables(businessId: String): Flow<List<PayableRecord>> = combine(
        dao.observeCreditPurchases(businessId),
        dao.observeSupplierPayments(businessId),
        dao.observeAllContacts(businessId),
    ) { purchases, payments, contacts ->
        val paymentsOf = payments.groupBy { it.settlesEventId }
        val contactOf = contacts.associateBy { it.id }
        purchases.map { p -> PayableRecord(p.toDomain(), paymentsOf[p.id].orEmpty().map { it.toDomain() }, p.contactId?.let(contactOf::get)) }
    }

    /** Pays a credit purchase: uang keluar in the purchase's category, Utang / Kas; refused above what is owed. */
    suspend fun recordSupplierPayment(purchaseEventId: String, amountRupiah: Long, date: LocalDate): String = database.withTransaction {
        val purchase = dao.getEvent(purchaseEventId)?.takeIf { it.type == FinancialEventType.CREDIT_PURCHASE.name } ?: error("Belanja tempo tidak ditemukan.")
        require(amountRupiah > 0) { "Nominal pembayaran harus lebih dari nol." }
        require(date.toEpochDay() >= purchase.dateEpochDay) { "Tanggal bayar tidak boleh sebelum tanggal belanja." }
        val outstanding = SalesMath.outstanding(purchase.amountRupiah, dao.getSupplierPayments(purchase.id).sumOf { it.amountRupiah })
        require(outstanding > 0) { "Belanja tempo ini sudah lunas." }
        require(amountRupiah <= outstanding) { "Pembayaran ${rupiah(amountRupiah)} melebihi sisa utang ${rupiah(outstanding)}." }
        val supplier = purchase.contactId?.let { dao.getContact(it)?.name }
        val event = MoneyEvent(
            id = UUID.randomUUID().toString(),
            businessId = purchase.businessId,
            projectId = purchase.projectId,
            bookId = purchase.bookId,
            type = FinancialEventType.CASH_EXPENSE,
            amountRupiah = amountRupiah,
            date = date,
            description = listOfNotNull("Bayar utang", supplier).joinToString(" "),
            category = purchase.category,
            categoryId = purchase.categoryId,
            contactId = purchase.contactId,
            settlesEventId = purchase.id,
        )
        insertEventWithJournal(event)
        event.id
    }

    // ---- Consignment (spec #7, F2-6, DEC-029 §8) ----------------------------------------------

    /** Consignments of a unit with what is left at each store per line; [balances] sums them per store and product. */
    fun consignments(projectId: String): Flow<List<ConsignmentRecord>> = combine(
        dao.observeConsignments(projectId),
        dao.observeConsignmentLinesOfProject(projectId),
        dao.observeConsignmentSoldLines(projectId),
        dao.observeConsignmentReturns(projectId),
        dao.observeAllContactsOfProject(projectId),
    ) { consignments, lines, sold, returns, contacts ->
        val linesOf = lines.groupBy { it.consignmentId }
        val soldOf = sold.groupBy { it.consignmentId to it.line.productId }
        val returnedOf = returns.groupBy { it.consignmentId to it.productId }
        val contactOf = contacts.associateBy { it.id }
        consignments.map { c ->
            ConsignmentRecord(
                consignment = c,
                contact = contactOf[c.contactId],
                lines = linesOf[c.id].orEmpty().map { l ->
                    ConsignmentLineState(
                        line = l,
                        sentBase = base(l.quantityText, l.contentText),
                        soldBase = soldOf[c.id to l.productId].orEmpty().fold(BigDecimal.ZERO) { sum, s -> sum + base(s.line.quantityText, s.line.contentText) },
                        returnedBase = returnedOf[c.id to l.productId].orEmpty().fold(BigDecimal.ZERO) { sum, m -> sum + (TransactionCalculation.parseQuantity(m.quantityText) ?: BigDecimal.ZERO) },
                    )
                },
            )
        }
    }

    private fun base(quantityText: String, contentText: String) =
        (TransactionCalculation.parseQuantity(quantityText) ?: BigDecimal.ZERO) * contentOf(contentText)

    /** Sends products to a store: they leave the warehouse stock and count as consigned (DEC-029 §8). */
    suspend fun sendConsignment(projectId: String, contactId: String, date: LocalDate, lines: List<ConsignmentLineDraft>): String = database.withTransaction {
        val project = dao.getProject(projectId) ?: error("Unit usaha tidak ditemukan.")
        val store = dao.getContact(contactId)
        require(store != null && store.businessId == project.businessId) { "Toko tidak ditemukan di usaha ini." }
        require(lines.isNotEmpty()) { "Isi minimal satu produk yang dititipkan." }
        require(lines.map { it.productId }.distinct().size == lines.size) { "Satu produk cukup satu baris dalam satu titipan." }
        val checked = lines.map { l ->
            require(l.priceRupiah > 0) { "Harga setor ${productName(l.productId)} per ${l.unitName.trim()} harus lebih dari nol." }
            noteLine(project, SaleLineDraft(l.productId, l.unitName, l.quantityText, l.priceRupiah))
        }
        checked.forEach { line ->
            val productId = requireNotNull(line.productId)
            if (dao.getProduct(productId)?.kind == "TRADED") require(dao.countKnownTradeSalesFrom(productId, date.toEpochDay() + 1) == 0) { "Tanggal titip lebih awal dari penjualan yang modalnya sudah dicatat." }
        }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.insertConsignment(ConsignmentEntity(id = id, businessId = project.businessId, projectId = projectId, contactId = store.id, dateEpochDay = date.toEpochDay(), createdAtEpochMillis = now))
        dao.insertConsignmentLines(
            checked.mapIndexed { index, l ->
                ConsignmentLineEntity(
                    id = UUID.randomUUID().toString(),
                    consignmentId = id,
                    productId = requireNotNull(l.productId),
                    unitName = l.unitName,
                    contentText = l.content.stripTrailingZeros().toPlainString(),
                    quantityText = l.quantity.stripTrailingZeros().toPlainString(),
                    priceRupiah = lines[index].priceRupiah,
                    sortOrder = index,
                )
            },
        )
        id
    }

    /**
     * The store reports sold goods: a note to the store with the consignment's prices and today's HPP
     * (F2-6). Its lines do not take stock again. Refused above what is left at the store.
     */
    suspend fun reportConsignmentSold(consignmentId: String, soldLines: List<Pair<String, String>>, date: LocalDate, paidNowRupiah: Long): String = database.withTransaction {
        val consignment = dao.getConsignment(consignmentId) ?: error("Titipan tidak ditemukan.")
        val project = dao.getProject(consignment.projectId) ?: error("Unit usaha tidak ditemukan.")
        val sent = dao.getConsignmentLines(consignmentId).associateBy { it.id }
        val wanted = soldLines.filter { it.second.isNotBlank() }
        require(wanted.isNotEmpty()) { "Isi jumlah yang laku." }
        val lines = wanted.map { (lineId, quantityText) ->
            val line = sent[lineId] ?: error("Baris titipan tidak ditemukan.")
            val quantity = requireNotNull(TransactionCalculation.parseQuantity(quantityText)) { "Jumlah laku ${productName(line.productId)} harus angka lebih dari nol." }
            NoteLine(line.productId, productName(line.productId), line.unitName, contentOf(line.contentText), quantity, line.priceRupiah)
        }
        requireWithinConsignment(consignment, lines, exceptSaleId = "")
        val draft = SaleDraft(consignment.contactId, date, null, 0, "", emptyList(), paidNowRupiah)
        writeSale(project, null, draft, consignment.id, lines)
    }

    /** Goods taken back from the store return to the warehouse stock (CONSIGN_RETURN). */
    suspend fun returnConsignment(consignmentId: String, lineId: String, quantityText: String, date: LocalDate): String = database.withTransaction {
        val consignment = dao.getConsignment(consignmentId) ?: error("Titipan tidak ditemukan.")
        val line = dao.getConsignmentLines(consignmentId).firstOrNull { it.id == lineId } ?: error("Baris titipan tidak ditemukan.")
        if (dao.getProduct(line.productId)?.kind == "TRADED") require(dao.countKnownTradeSalesFrom(line.productId, date.toEpochDay() + 1) == 0) { "Tanggal pengembalian lebih awal dari penjualan yang modalnya sudah dicatat." }
        val quantity = requireNotNull(TransactionCalculation.parseQuantity(quantityText)) { "Jumlah tarik ${productName(line.productId)} harus angka lebih dari nol." }
        val back = quantity * contentOf(line.contentText)
        val left = consignmentLeft(consignment, exceptSaleId = "").getValue(line.productId)
        require(back <= left) { "Tarik ${quantity.toPlainText()} ${line.unitName} ${productName(line.productId)} melebihi sisa titipan ${left.divide(contentOf(line.contentText), 4, RoundingMode.DOWN).toPlainText()} ${line.unitName}." }
        val id = UUID.randomUUID().toString()
        dao.insertProductMovement(
            ProductMovementEntity(
                id = id,
                productId = line.productId,
                movementType = ProductMovementType.CONSIGN_RETURN.name,
                quantityText = back.stripTrailingZeros().toPlainString(),
                dateEpochDay = date.toEpochDay(),
                notes = dao.getContact(consignment.contactId)?.name?.let { "Tarik dari $it" }.orEmpty(),
                createdAtEpochMillis = System.currentTimeMillis(),
                consignmentId = consignment.id,
            ),
        )
        id
    }

    /** Base units still at the store per product of [consignment]: sent − sold − returned; [exceptSaleId] is not counted as sold. */
    private suspend fun consignmentLeft(consignment: ConsignmentEntity, exceptSaleId: String): Map<String, BigDecimal> {
        val left = dao.getConsignmentLines(consignment.id).associate { it.productId to base(it.quantityText, it.contentText) }.toMutableMap()
        dao.getConsignmentSoldLines(consignment.id, exceptSaleId).forEach {
            val productId = requireNotNull(it.productId) { "Baris nota titip harus memiliki produk." }
            left[productId] = left.getOrDefault(productId, BigDecimal.ZERO) - base(it.quantityText, it.contentText)
        }
        dao.getConsignmentReturns(consignment.id).forEach { m -> left[m.productId] = left.getOrDefault(m.productId, BigDecimal.ZERO) - (TransactionCalculation.parseQuantity(m.quantityText) ?: BigDecimal.ZERO) }
        return left
    }

    private suspend fun requireWithinConsignment(consignment: ConsignmentEntity, lines: List<NoteLine>, exceptSaleId: String) {
        val left = consignmentLeft(consignment, exceptSaleId)
        lines.groupBy { requireNotNull(it.productId) }.forEach { (productId, own) ->
            val wanted = own.fold(BigDecimal.ZERO) { sum, l -> sum + l.quantity * l.content }
            val available = left[productId] ?: BigDecimal.ZERO
            val unit = own.first()
            require(wanted <= available) {
                "Laku ${(wanted.divide(unit.content, 4, RoundingMode.DOWN)).toPlainText()} ${unit.unitName} ${productName(productId)} melebihi sisa titipan ${available.divide(unit.content, 4, RoundingMode.DOWN).toPlainText()} ${unit.unitName}."
            }
        }
    }

    private fun BigDecimal.toPlainText() = stripTrailingZeros().toPlainString().replace('.', ',')

    private fun rupiah(amount: Long) = "Rp" + java.text.NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(amount)

    /**
     * "Hapus semua data" (DEC-020): every user table emptied in one transaction, children first.
     * Change capture is off while deleting, then the outbox and sync state are cleared and the
     * device gets a new sync identity, so nothing of the old data is left to push anywhere.
     */
    suspend fun eraseAllData() = database.withTransaction {
        val db = database.openHelper.writableDatabase
        SyncSchema.quietly(db) {
            AppDatabase.DATA_TABLES.asReversed().forEach { table -> db.execSQL("DELETE FROM `$table`") }
        }
        db.execSQL("DELETE FROM sync_outbox")
        db.execSQL("DELETE FROM sync_meta")
        SyncSchema.ensureDeviceId(db)
    }

    /**
     * Hard deletes a transaction (D-042, DEC-019). Journal and postings follow by CASCADE.
     */
    suspend fun deleteEvent(eventId: String) = database.withTransaction {
        val event = dao.getEvent(eventId) ?: return@withTransaction
        val tradePurchase = dao.getTradePurchase(eventId)
        if (event.type == FinancialEventType.CREDIT_PURCHASE.name) {
            val payments = dao.getSupplierPayments(event.id).size
            require(payments == 0) { "Belanja tempo ini punya $payments pembayaran. Hapus pembayarannya dulu." }
        }
        // DEC-029 M3/M4: deleting a note payment leaves the note (now unpaid or partly paid), except the
        // payment an old-form product sale made its note for, which takes the note with it.
        val autoNote = event.saleId?.let { dao.getSale(it) }?.takeIf { isAutoPayment(event, it) }
        if (autoNote != null) deleteSale(autoNote.id) else dao.deleteEvent(eventId)
        if (tradePurchase != null) recostTrade(tradePurchase.productId, event.dateEpochDay)
    }

    /**
     * What committing [preview] into [businessId] would do that the preview alone cannot know:
     * which categories are new, which rows clash with an existing category's role, which stock
     * names already exist, and whether this exact file was imported before (allowed, DEC-012).
     */
    suspend fun reviewImport(businessId: String, projectId: String, preview: WorkbookImportPreview): ImportReview = database.withTransaction {
        val plan = planCategories(businessId, preview)
        val existingStock = stockDao.getStockItems(businessId, projectId).map { normalize(it.name) }.toSet()
        val products = importProductPlan(businessId, projectId, preview)
        ImportReview(
            newCategories = plan.newCategories.map { it.name to it.role },
            conflicts = plan.conflicts + products.conflicts + importNoteConflicts(businessId, projectId, preview) + importBasisConflicts(businessId, preview),
            existingStockNames = preview.stockItems.filter { normalize(it.name) in existingStock }.map { it.name },
            previouslyImported = dao.hasImported(preview.sourceSha256),
            existingProductNames = products.skipped,
            newContactNames = preview.notes.mapNotNull { it.contact }.distinctBy { normalize(it.name) }
                .filter { dao.findContact(businessId, normalize(it.name)) == null }.map { it.name },
            addedRowCount = preview.rowCount - preview.stockItems.size + addableStock(businessId, projectId, preview).size - products.skipped.size,
        )
    }

    /**
     * Commits a template import into the selected unit (DEC-012): transactions to Realisasi, RAB
     * lines to Proyeksi, products with recipes to the unit, stock items to the business. One transaction,
     * one undoable batch, one notice saying what was added.
     */
    suspend fun commitImport(businessId: String, projectId: String, preview: WorkbookImportPreview): Int = database.withTransaction {
        require(preview.canCommit) { "Berkas impor belum bisa disimpan." }
        val plan = planCategories(businessId, preview)
        val productPlan = importProductPlan(businessId, projectId, preview)
        (plan.conflicts + productPlan.conflicts + importNoteConflicts(businessId, projectId, preview) + importBasisConflicts(businessId, preview)).let { conflicts -> require(conflicts.isEmpty()) { conflicts.joinToString("\n") } }
        val books = ensureBookPair(projectId)
        val actual = books.getValue(BookMode.REALIZATION)
        val planBook = books.getValue(BookMode.PROJECTION)
        val batchId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        // The file's plan period fills a unit that has none; a unit's own period is never overwritten.
        val project = requireNotNull(dao.getProject(projectId))
        val periodApplied = preview.planPeriod?.takeIf { project.startDateEpochDay == null || project.endDateEpochDay == null }
        val addedStock = addableStock(businessId, projectId, preview)
        // What the batch, its notice and the caller report: skipped rows were not added.
        val addedRows = preview.rowCount - preview.stockItems.size + addedStock.size - productPlan.skipped.size
        periodApplied?.let { (start, end) ->
            dao.updateProject(
                project.copy(startDateEpochDay = start.atDay(1).toEpochDay(), endDateEpochDay = end.atEndOfMonth().toEpochDay(), updatedAtEpochMillis = now),
            )
        }
        dao.insertImportBatch(
            ImportBatchEntity(
                id = batchId,
                sourceName = preview.sourceName,
                sourceSha256 = preview.sourceSha256,
                importerVersion = "template-${MankeuTemplate.VERSION}",
                state = "COMMITTED",
                committedAtEpochMillis = now,
                businessId = businessId,
                projectId = projectId,
                bookId = actual.id,
                mappingVersion = MankeuTemplate.MARKER,
                recordCount = addedRows,
                totalAmountRupiah = preview.transactions.sumOf { it.amountRupiah } + preview.notes.sumOf { note -> note.payments.sumOf { it.amountRupiah } },
                incomingRupiah = preview.totalIncomeRupiah,
                appliedStartEpochDay = periodApplied?.first?.atDay(1)?.toEpochDay(),
                appliedEndEpochDay = periodApplied?.second?.atEndOfMonth()?.toEpochDay(),
            ),
        )
        val categories = plan.newCategories.associate { draft ->
            draft.normalized to requireNotNull(dao.getCategory(createCategory(businessId, draft.name, draft.role)))
        } + plan.existing
        val materialIds = productPlan.materials.toMutableMap()
        addedStock.forEach { item ->
            val stockId = UUID.randomUUID().toString()
            materialIds[normalize(item.name)] = stockId
            stockDao.insertStockItem(
                StockItemEntity(
                    id = stockId,
                    businessId = businessId,
                    name = item.name.trim(),
                    unit = item.unit.trim(),
                    basePriceRupiah = item.priceRupiah,
                    initialStockText = item.quantityText,
                    minAlertStockText = item.minAlertText,
                    createdAtEpochMillis = now,
                    importBatchId = batchId,
                    // Import is bulk entry into the selected unit (DEC-012), stock included.
                    projectId = projectId,
                    archived = item.archived,
                ),
            )
        }
        val productIds = productPlan.existing.toMutableMap()
        productPlan.added.forEachIndexed { index, item ->
            val productId = UUID.randomUUID().toString()
            dao.insertProduct(
                ProductEntity(
                    id = productId,
                    projectId = projectId,
                    name = item.name.trim(),
                    unit = item.baseUnit.trim(),
                    batchYieldText = item.batchYieldText,
                    targetPerMonthText = item.targetPerMonthText,
                    sellFromMonth = item.sellFromMonth,
                    kind = item.kind, tracksStock = item.tracksStock, manualCostRupiah = item.manualCostRupiah, batchLossText = item.batchLossText,
                    sortOrder = productIds.size + index,
                    createdAtEpochMillis = now,
                    importBatchId = batchId,
                ),
            )
            dao.insertProductUnits(
                item.units.mapIndexed { i, u ->
                    ProductUnitEntity(UUID.randomUUID().toString(), productId, u.name.trim(), u.contentText, u.priceRupiah, i)
                },
            )
            dao.insertRecipeLines(
                item.recipe.mapIndexed { i, line ->
                    ProductRecipeLineEntity(
                        id = UUID.randomUUID().toString(),
                        productId = productId,
                        name = line.materialName?.trim() ?: line.name.trim(),
                        stockItemId = line.materialName?.let { materialIds.getValue(normalize(it)) },
                        quantityText = line.quantityText,
                        amountRupiah = line.amountRupiah,
                        sortOrder = i,
                    )
                },
            )
            productIds[normalize(item.name)] = productId
        }

        // Notes and payments carry explicit file keys; recreate their historical cost snapshots without recomputing them.
        val importedContacts = mutableMapOf<String, String>()
        preview.notes.forEach { note ->
            val contactId = note.contact?.let { contact ->
                val key = normalize(contact.name)
                importedContacts.getOrPut(key) {
                    dao.findContact(businessId, key)?.id ?: UUID.randomUUID().toString().also { id ->
                        dao.insertContact(ContactEntity(id, businessId, contact.name.trim(), key, contact.phone, contact.address, contact.notes,
                            contact.isCustomer, contact.isSupplier, contact.archived, now, importBatchId = batchId))
                    }
                }
            }
            val saleId = UUID.randomUUID().toString()
            val sale = SaleEntity(saleId, businessId, projectId, contactId, note.date.toEpochDay(), note.dueDate?.toEpochDay(),
                note.discountRupiah, note.notes, hppEstimated = note.estimated, importBatchId = batchId, createdAtEpochMillis = now)
            dao.insertSale(sale)
            dao.insertSaleLines(note.lines.mapIndexed { index, line ->
                SaleLineEntity(UUID.randomUUID().toString(), saleId, line.productName?.let { productIds.getValue(normalize(it)) },
                    line.unit, line.content, line.quantity, line.priceRupiah, line.totalRupiah, line.costRupiah, index, line.name, line.costKnown)
            })
            note.payments.forEach { payment ->
                insertEventWithJournal(MoneyEvent(UUID.randomUUID().toString(), businessId, projectId, FinancialEventType.CASH_INCOME,
                    payment.amountRupiah, payment.date, payment.description, SALE_PAYMENT_CATEGORY, bookId = actual.id,
                    importBatchId = batchId, saleId = saleId, contactId = contactId))
            }
        }

        // A sale naming a product becomes a paid note in the batch, so undo removes it (DEC-029 M4). The notes
        // are written after every row, with one cost basis for the whole file, so their HPP does not depend
        // on row order and the prices are read once (review m1).
        val sales = mutableListOf<Pair<MoneyEvent, Long>>()
        preview.transactions.forEach { row ->
            val category = categories.getValue(normalize(row.categoryName))
            val createdAt = System.currentTimeMillis()
            insertEventLinkingNote(
                MoneyEvent(
                    id = UUID.randomUUID().toString(),
                    businessId = businessId,
                    projectId = projectId,
                    bookId = actual.id,
                    type = requireNotNull(CategoryRole.parse(category.role).cashTypeFor(row.incoming)),
                    amountRupiah = row.amountRupiah,
                    date = row.date,
                    description = row.description,
                    category = category.name,
                    categoryId = category.id,
                    importBatchId = batchId,
                    quantityText = row.quantityText,
                    costNature = row.costNature,
                    productId = row.productName?.let { productIds.getValue(normalize(it)) },
                    usefulLifeMonths = row.usefulLifeMonths,
                    unit = row.unit,
                    stockItemId = row.materialName?.let { materialIds.getValue(normalize(it)) },
                    unitPriceRupiah = row.unitPriceRupiah,
                ).withPurchasePrice(),
                createdAt,
            )?.let { sales += it to createdAt }
        }
        if (sales.isNotEmpty()) {
            val prices = materialPrices(businessId)
            val records = mutableMapOf<String, ProductRecord?>()
            sales.forEach { (sale, createdAt) ->
                val productId = requireNotNull(sale.productId)
                insertAutoNote(sale, createdAt, records.getOrPut(productId) { productRecord(productId) }, prices)
            }
        }
        // Production and counts of the added products, after the transactions: on one date a row from
        // Produksi & Stok counts after that day's sales, in file order (DEC-028 §9). Undo removes them
        // with their product (cascade); rows of a product skipped by name are not imported.
        // Material moves and production use too (U3), timed by their sheet row so one day keeps the file's order.
        val movementsFrom = System.currentTimeMillis() + 1
        val addedMovements = productPlan.added.flatMap { p -> p.movements.map { p to it } }
        addedMovements.forEachIndexed { index, (product, m) ->
            val productionId = "$batchId:${UUID.randomUUID()}"
            val createdAt = movementsFrom + if (m.order > 0) m.order else index
            dao.insertProductMovement(
                ProductMovementEntity(
                    // The batch prefix lets undo remove these and keep production recorded later (cleanup P3).
                    id = productionId,
                    productId = productIds.getValue(normalize(product.name)),
                    movementType = m.type.name,
                    quantityText = m.quantityText,
                    batchesText = m.batchesText,
                    dateEpochDay = m.date.toEpochDay(),
                    notes = m.notes,
                    createdAtEpochMillis = createdAt,
                ),
            )
            stockDao.insertStockMovements(
                m.uses.map { u ->
                    consumption(
                        "$batchId:${UUID.randomUUID()}", materialIds.getValue(normalize(u.materialName)), requireNotNull(TransactionCalculation.parseQuantity(u.quantityText)), m.date,
                        product.name.trim(), productionId, if (u.order > 0) movementsFrom + u.order else createdAt,
                    )
                },
            )
        }
        val addedMaterialMoves = addedStock.flatMap { item -> item.movements.map { materialIds.getValue(normalize(item.name)) to it } }
        stockDao.insertStockMovements(
            addedMaterialMoves.mapIndexed { index, (stockItemId, m) ->
                StockMovementEntity(
                    id = "$batchId:${UUID.randomUUID()}",
                    stockItemId = stockItemId,
                    movementType = m.type.name,
                    quantityText = m.quantityText,
                    dateEpochDay = m.date.toEpochDay(),
                    notes = m.notes,
                    createdAtEpochMillis = movementsFrom + if (m.order > 0) m.order else addedMovements.size + index,
                )
            },
        )
        var sortOrder = dao.getBudgetItems(planBook.id).size
        preview.budgetLines.forEach { line ->
            val category = categories.getValue(normalize(line.categoryName))
            dao.insertBudgetItem(
                BudgetItemEntity(
                    id = UUID.randomUUID().toString(),
                    bookId = planBook.id,
                    categoryId = category.id,
                    name = line.name,
                    normalizedName = normalize(line.name),
                    quantityText = line.quantityText,
                    unit = line.unit,
                    unitPriceRupiah = line.unitPriceRupiah,
                    plannedTotalRupiah = line.totalRupiah,
                    plannedDateEpochDay = line.month?.atDay(1)?.toEpochDay(),
                    sortOrder = ++sortOrder,
                    importBatchId = batchId,
                    createdAtEpochMillis = now,
                    costNature = line.costNature?.name,
                    recurrence = line.recurrence.name,
                    usefulLifeMonths = line.usefulLifeMonths,
                ),
            )
        }
        dao.insertNotice(
            ImportNoticeEntity(
                id = UUID.randomUUID().toString(),
                batchId = batchId,
                severity = "IMPORT",
                title = "Impor ${preview.sourceName} tersimpan",
                explanation = buildList {
                    add("${preview.transactions.size} transaksi, ${preview.notes.size} nota, ${preview.budgetLines.size} baris rencana anggaran, ${productPlan.added.size} produk, ${addedMovements.size} catatan produksi & hitung stok, ${addedStock.size} barang stok, ${addedMaterialMoves.size} gerakan bahan.")
                    if (productPlan.skipped.isNotEmpty()) add("Produk dilewati karena namanya sudah ada, beserta produksi dan hitung stoknya: ${productPlan.skipped.joinToString()}.")
                    preview.planPeriod?.let { (start, end) ->
                        add(
                            if (periodApplied != null) "Periode rencana diatur $start s.d. $end."
                            else "Periode rencana di berkas ($start s.d. $end) tidak dipakai karena unit ini sudah punya periode sendiri.",
                        )
                    }
                    if (plan.newCategories.isNotEmpty()) add("Kategori baru: ${plan.newCategories.joinToString { it.name }}.")
                    val skipped = preview.stockItems.size - addedStock.size
                    if (skipped > 0) add("$skipped barang dilewati karena namanya sudah ada.")
                }.joinToString(" "),
                amountRupiah = preview.transactions.sumOf { it.amountRupiah } + preview.notes.sumOf { note -> note.payments.sumOf { it.amountRupiah } },
                sourceEvidence = preview.sourceName,
            ),
        )
        addedRows
    }

    /** Stock rows that would be added: names the unit cannot see yet, first occurrence in the file only. */
    private suspend fun addableStock(businessId: String, projectId: String, preview: WorkbookImportPreview): List<ImportStockItem> {
        val seen = stockDao.getStockItems(businessId, projectId).map { normalize(it.name) }.toMutableSet()
        return preview.stockItems.filter { seen.add(normalize(it.name)) }
    }

    private data class ProductPlan(
        /** Normalized name → id, for products already in the unit. */
        val existing: Map<String, String>,
        /** Normalized name → id, for materials the unit already sees. */
        val materials: Map<String, String>,
        val added: List<ImportProduct>,
        val skipped: List<String>,
        val conflicts: List<String>,
    )

    /**
     * Products in the file are added unless the unit already has one of that name; sales may name either.
     * A material named by a recipe or a purchase must be in the file's Stok Barang or already in the
     * unit; a sale unit must be one of the product's own (an existing product keeps its units).
     */
    private suspend fun importProductPlan(businessId: String, projectId: String, preview: WorkbookImportPreview): ProductPlan {
        val existingProducts = dao.getProducts(projectId)
        val existing = existingProducts.associate { normalize(it.name) to it.id }
        val seen = existing.keys.toMutableSet()
        val added = preview.products.filter { seen.add(normalize(it.name)) }
        val known = existing.keys + added.map { normalize(it.name) }
        val materials = stockDao.getStockItems(businessId, projectId).associate { normalize(it.name) to it.id }
        val materialNames = materials.keys + preview.stockItems.map { normalize(it.name) }
        val unitsOf = added.associate { normalize(it.name) to listOf(it.baseUnit) + it.units.map(com.mankeu.importer.ImportSaleUnit::name) } +
            existingProducts.associate { it.name.let(::normalize) to listOf(it.unit) + dao.getProductUnits(it.id).map { u -> u.name } }
        val conflicts = buildList {
            preview.transactions.forEach { row ->
                if (row.productName != null && normalize(row.productName) !in known) {
                    add("${row.source}: produk \"${row.productName}\" tidak ada di unit usaha ini maupun di lembar Produk.")
                } else if (row.productName != null && row.unit != null && unitsOf[normalize(row.productName)].orEmpty().none { normalize(it) == normalize(row.unit) }) {
                    add("${row.source}: \"${row.unit}\" bukan satuan jual ${row.productName}.")
                }
                if (row.materialName != null && normalize(row.materialName) !in materialNames) add(missingMaterial(row.source, row.materialName))
                if (row.materialName != null && row.incoming) add("${row.source}: kolom Bahan hanya untuk Pengeluaran.")
                if (row.materialName != null && row.quantityText == null) add("${row.source}: isi Jumlah untuk belanja bahan \"${row.materialName}\".")
            }
            added.forEach { p -> p.recipe.forEach { l -> if (l.materialName != null && normalize(l.materialName) !in materialNames) add(missingMaterial(l.source, l.materialName)) } }
            added.forEach { p -> p.movements.flatMap { it.uses }.forEach { u -> if (normalize(u.materialName) !in materialNames) add(missingMaterial(u.source, u.materialName)) } }
        }
        return ProductPlan(existing, materials, added, (preview.products - added.toSet()).map { it.name }, conflicts)
    }

    private fun missingMaterial(source: String, name: String) =
        "$source: bahan \"$name\" tidak ada di lembar Stok Barang maupun di usaha ini."

    private data class CategoryDraft(val name: String, val normalized: String, val role: CategoryRole)
    private data class CategoryPlan(
        val existing: Map<String, CategoryEntity>,
        val newCategories: List<CategoryDraft>,
        val conflicts: List<String>,
    )

    /**
     * Resolves every category name in [preview] against the business. A new name takes the role of
     * the column it first appears in (Pemasukan → REVENUE, Pengeluaran/RAB → EXPENSE); a row whose
     * money direction does not fit its category's role is a conflict, named by sheet and cell.
     */
    private suspend fun planCategories(businessId: String, preview: WorkbookImportPreview): CategoryPlan {
        val existing = dao.getCategories(businessId).filter(CategoryEntity::active).associateBy { it.normalizedName }
        val drafts = linkedMapOf<String, CategoryDraft>()
        val conflicts = mutableListOf<String>()
        val basicRoles = DefaultMasterData.categories.associate { normalize(it.name) to it.role }
        fun roleOf(name: String, fallback: CategoryRole): CategoryRole {
            val key = normalize(name)
            existing[key]?.let { return CategoryRole.parse(it.role) }
            // A basic category name means what the template says it means ("Ambil untuk Pribadi
            // (Prive)" is a drawing even though it sits in the Pengeluaran column).
            return drafts.getOrPut(key) { CategoryDraft(name.trim(), key, basicRoles[key] ?: fallback) }.role
        }
        preview.transactions.forEach { row ->
            val role = roleOf(row.categoryName, if (row.incoming) CategoryRole.REVENUE else CategoryRole.EXPENSE)
            if (role.cashTypeFor(row.incoming) == null) {
                conflicts += "${row.source}: kategori \"${row.categoryName}\" bukan untuk ${if (row.incoming) "Pemasukan" else "Pengeluaran"}."
            }
        }
        preview.budgetLines.forEach { roleOf(it.categoryName, CategoryRole.EXPENSE) }
        return CategoryPlan(existing, drafts.values.toList(), conflicts)
    }

    private suspend fun importBasisConflicts(businessId: String, preview: WorkbookImportPreview): List<String> {
        val basis = preview.profitBasis ?: return emptyList()
        val target = requireNotNull(dao.getBusiness(businessId)).profitBasis
        return if (basis == target) emptyList() else listOf("Cara hitung untung usaha tujuan berbeda dari berkas. Samakan pengaturan usaha sebelum impor.")
    }

    private suspend fun importNoteConflicts(businessId: String, projectId: String, preview: WorkbookImportPreview): List<String> {
        val products = (dao.getProducts(projectId).map { normalize(it.name) } + preview.products.map { normalize(it.name) }).toSet()
        val conflicts = mutableListOf<String>()
        val existingProducts = dao.getProducts(projectId).associateBy { normalize(it.name) }
        val referenced = preview.notes.flatMap { it.lines }.mapNotNull { it.productName }.map(::normalize).toSet()
        preview.products.filter { normalize(it.name) in referenced }.forEach { imported ->
            existingProducts[normalize(imported.name)]?.let { existing ->
                val different = normalize(existing.unit) != normalize(imported.baseUnit) ||
                    existing.kind != imported.kind || existing.tracksStock != imported.tracksStock ||
                    existing.manualCostRupiah != imported.manualCostRupiah ||
                    existing.batchYieldText.replace(',', '.').toBigDecimalOrNull()?.compareTo(imported.batchYieldText.replace(',', '.').toBigDecimalOrNull()) != 0 ||
                    existing.batchLossText.replace(',', '.').toBigDecimalOrNull()?.compareTo(imported.batchLossText.replace(',', '.').toBigDecimalOrNull()) != 0
                if (different) conflicts += "${imported.source}: produk \"${imported.name}\" sudah ada dengan rincian berbeda; samakan produknya sebelum impor nota."
            }
        }
        preview.notes.forEach { note ->
            note.lines.forEach { line ->
                line.productName?.let { name -> if (normalize(name) !in products) conflicts += "${line.source}: produk \"$name\" tidak ada di unit usaha atau lembar Produk." }
            }
            note.contact?.let { contact ->
                val existing = dao.findContact(businessId, normalize(contact.name))
                if (existing != null && (existing.phone.orEmpty().trim() != contact.phone.orEmpty().trim() ||
                    existing.address.orEmpty().trim() != contact.address.orEmpty().trim() || existing.notes.orEmpty().trim() != contact.notes.orEmpty().trim() ||
                    existing.isCustomer != contact.isCustomer || existing.isSupplier != contact.isSupplier || existing.archived != contact.archived)) {
                    conflicts += "${note.source}: kontak \"${contact.name}\" sudah ada dengan rincian berbeda; samakan datanya sebelum impor."
                }
            }
        }
        return conflicts.distinct()
    }

    /**
     * Undoes an import (DEC-019): its transactions are deleted (journals cascade), its plan lines
     * archived, its production rows, stock and products removed. The batch row stays as history, marked undone.
     * An imported product or material that records made after the import use (a sale, production, a
     * purchase, a recipe line, a stock movement) is kept and released from the batch instead, so undo
     * never takes the owner's later records with it (cleanup P3).
     */
    suspend fun undoImportBatch(batchId: String): ImportUndo = database.withTransaction {
        val deletedEvents = dao.deleteEventsForImportBatch(batchId)
        // Payments recorded later on the batch's notes go with their notes (review m3).
        val deletedPayments = dao.deletePaymentsOfImportedNotes(batchId)
        val deletedSales = dao.deleteSalesForImportBatch(batchId)
        val deletedContacts = dao.deleteUnusedImportedContacts(batchId)
        dao.releaseImportedContacts(batchId)
        val now = System.currentTimeMillis()
        val archivedBudgets = dao.getBudgetItemsForImportBatch(batchId)
        archivedBudgets.forEach { item -> dao.archiveBudgetItem(item.id, now) }
        val removedMovements = dao.deleteImportedProductMovements(batchId) + stockDao.deleteImportedMovements(batchId)
        // Products first: a kept product's recipe keeps its materials.
        val keptProducts = dao.getUsedImportedProducts(batchId).also { kept -> if (kept.isNotEmpty()) dao.releaseFromImport(kept.map { it.id }) }
        val keptStock = stockDao.getUsedImportedItems(batchId).also { kept -> if (kept.isNotEmpty()) stockDao.releaseFromImport(kept.map { it.id }) }
        val removedStock = stockDao.deleteImportedItems(batchId)
        val removedProducts = dao.deleteImportedProducts(batchId)
        stockDao.deleteOrphanConsumption()
        // Undo the plan period the import filled in, unless the owner has changed it since.
        val periodCleared = dao.getImportBatch(batchId)?.takeIf { it.appliedStartEpochDay != null }?.let { batch ->
            val unit = batch.projectId?.let { dao.getProject(it) }
            (unit != null && unit.startDateEpochDay == batch.appliedStartEpochDay && unit.endDateEpochDay == batch.appliedEndEpochDay).also { matches ->
                if (matches) dao.updateProject(unit!!.copy(startDateEpochDay = null, endDateEpochDay = null, updatedAtEpochMillis = now))
            }
        } ?: false
        check(dao.markImportBatchUndone(batchId, now) == 1) {
            "Impor ini sudah dibatalkan."
        }
        ImportUndo(deletedEvents + deletedPayments + deletedSales + deletedContacts + archivedBudgets.size + removedMovements + removedStock + removedProducts, periodCleared, keptProducts.map { it.name } + keptStock.map { it.name })
    }

    private suspend fun createProjectInternal(businessId: String, name: String, isGeneral: Boolean): ProjectEntity {
        val now = System.currentTimeMillis()
        val project = ProjectEntity(
            id = UUID.randomUUID().toString(),
            businessId = businessId,
            name = name,
            isGeneral = isGeneral,
            createdAtEpochMillis = now,
        )
        dao.insertProject(project)
        ensureBookPair(project.id)
        return project
    }

    private suspend fun ensureBookPair(projectId: String): Map<BookMode, BookEntity> {
        val existing = dao.getBooks(projectId).associateBy { BookMode.valueOf(it.mode) }.toMutableMap()
        val now = System.currentTimeMillis()
        val missing = BookMode.entries.filterNot(existing::containsKey).map { mode ->
            BookEntity(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                mode = mode.name,
                createdAtEpochMillis = now,
            )
        }
        if (missing.isNotEmpty()) dao.insertBooks(missing)
        missing.forEach { existing[BookMode.valueOf(it.mode)] = it }
        return existing
    }

    /**
     * A new business gets the whole basic list. An existing one only gets a default for each
     * non-operating role it has no active category for: a business created before DEC-011 has no
     * "Prive" or asset category, and without one the owner cannot record those at all.
     */
    private suspend fun ensureDefaultCategories(businessId: String) {
        val existing = dao.getCategories(businessId)
        val activeRoles = existing.filter { it.active }.map { CategoryRole.parse(it.role) }.toSet()
        val missing = if (existing.isEmpty()) {
            DefaultMasterData.categories
        } else {
            DefaultMasterData.categories.filter {
                it.role in NON_OPERATING_ROLES && it.role !in activeRoles &&
                    dao.findCategory(businessId, it.role.name, normalize(it.name)) == null
            }
        }
        val now = System.currentTimeMillis()
        missing.forEach { category ->
            dao.insertCategory(
                CategoryEntity(
                    id = UUID.randomUUID().toString(),
                    businessId = businessId,
                    role = category.role.name,
                    name = category.name,
                    normalizedName = normalize(category.name),
                    templateOrigin = "DEFAULT",
                    createdAtEpochMillis = now,
                    costNature = category.costNature?.name,
                    includedInHpp = category.includedInHpp,
                ),
            )
        }
    }

    private suspend fun insertEventWithJournal(event: MoneyEvent) {
        insertEventAndJournal(event, LedgerPolicy.journalFor(event))
    }

    private suspend fun insertEventAndJournal(event: MoneyEvent, journal: JournalEntry, createdAtEpochMillis: Long = System.currentTimeMillis()) {
        // Fail fast, at the last point before the rows are written.
        //
        // `JournalEntry.requireBalanced()` exists and every construction path is supposed to call
        // it, but "supposed to" is not a guarantee: this is the single funnel every posted event
        // goes through, and an unbalanced pair written here is silent, permanent, and only shows
        // up much later as a report that does not add up. The whole call is inside
        // `database.withTransaction`, so throwing here rolls back the event with it.
        val debitTotal = journal.postings.filter { it.side == PostingSide.DEBIT }.sumOf { it.amountRupiah }
        val creditTotal = journal.postings.filter { it.side == PostingSide.CREDIT }.sumOf { it.amountRupiah }
        require(journal.postings.isNotEmpty()) {
            "Jurnal untuk \"${event.description}\" tidak memiliki posting."
        }
        require(journal.postings.all { it.amountRupiah > 0 }) {
            "Setiap posting harus bernilai rupiah bulat positif."
        }
        require(debitTotal == creditTotal) {
            "Jurnal tidak seimbang untuk \"${event.description}\": debit Rp$debitTotal berbeda dari kredit Rp$creditTotal."
        }

        dao.insertEvent(event.toEntity(createdAtEpochMillis))
        dao.insertJournal(
            JournalEntryEntity(
                id = journal.id,
                sourceEventId = journal.sourceEventId,
                dateEpochDay = journal.date.toEpochDay(),
                description = journal.description,
            ),
        )
        dao.insertPostings(journal.postings.mapIndexed { index, posting ->
            PostingEntity(
                id = "${journal.id}-$index",
                journalId = journal.id,
                account = posting.account.name,
                side = posting.side.name,
                amountRupiah = posting.amountRupiah,
            )
        })
    }

    private fun EventDraft.toEvent(): MoneyEvent = MoneyEvent(
        id = UUID.randomUUID().toString(),
        businessId = businessId,
        projectId = projectId,
        bookId = bookId,
        type = type,
        amountRupiah = amountRupiah,
        date = date,
        // A blank description takes the category's name, so "jualan hari ini" can be one tap (2026-10-22).
        description = description.trim().ifBlank { category.trim().ifBlank { defaultCategory(type) } },
        category = category.trim().ifBlank { defaultCategory(type) },
        categoryId = categoryId,
        reference = reference?.trim()?.ifBlank { null },
        quantityText = quantityText?.trim()?.ifBlank { null },
        unit = unit?.trim()?.ifBlank { null },
        unitPriceRupiah = unitPriceRupiah,
        budgetItemId = budgetItemId,
        importBatchId = importBatchId,
        costNature = costNature,
        productId = productId,
        usefulLifeMonths = usefulLifeMonths,
        stockItemId = stockItemId,
        contactId = contactId,
        dueDate = dueDate,
    )

    private fun FinancialEventEntity.toDomain() = MoneyEvent(
        id = id,
        businessId = businessId,
        projectId = projectId,
        bookId = bookId,
        type = FinancialEventType.valueOf(type),
        amountRupiah = amountRupiah,
        date = LocalDate.ofEpochDay(dateEpochDay),
        description = description,
        category = category,
        categoryId = categoryId,
        reference = reference,
        quantityText = quantityText,
        unit = unit,
        unitPriceRupiah = unitPriceRupiah,
        budgetItemId = budgetItemId,
        importBatchId = importBatchId,
        cashFlowRole = CashFlowRole.valueOf(cashFlowRole),
        costNature = PlanAssembly.nature(costNature),
        productId = productId,
        usefulLifeMonths = usefulLifeMonths,
        stockItemId = stockItemId,
        saleId = saleId,
        contactId = contactId,
        dueDate = dueDateEpochDay?.let(LocalDate::ofEpochDay),
        settlesEventId = settlesEventId,
        contentText = contentText,
        payMethod = payMethod,
    )

    private fun MoneyEvent.toEntity(createdAtEpochMillis: Long = System.currentTimeMillis()) = FinancialEventEntity(
        id = id,
        businessId = businessId,
        projectId = projectId,
        bookId = bookId,
        type = type.name,
        amountRupiah = amountRupiah,
        dateEpochDay = date.toEpochDay(),
        description = description,
        category = category,
        categoryId = categoryId,
        reference = reference,
        quantityText = quantityText,
        unit = unit,
        unitPriceRupiah = unitPriceRupiah,
        budgetItemId = budgetItemId,
        importBatchId = importBatchId,
        cashFlowRole = cashFlowRole.name,
        createdAtEpochMillis = createdAtEpochMillis,
        costNature = costNature?.name,
        productId = productId,
        usefulLifeMonths = usefulLifeMonths,
        stockItemId = stockItemId,
        saleId = saleId,
        contactId = contactId,
        dueDateEpochDay = dueDate?.toEpochDay(),
        settlesEventId = settlesEventId,
        contentText = contentText,
        payMethod = payMethod,
    )

    private fun calculateFormulaTotal(quantityText: String?, unitPriceRupiah: Long?): Long? {
        if (quantityText.isNullOrBlank() || unitPriceRupiah == null || unitPriceRupiah <= 0) return null
        val quantity = TransactionCalculation.parseQuantity(quantityText) ?: error("Jumlah harus berupa angka yang valid dan lebih dari nol.")
        return TransactionCalculation.computeTotalRupiah(quantity, unitPriceRupiah)
    }

    private fun defaultCategory(type: FinancialEventType) = when (type) {
        FinancialEventType.CASH_INCOME -> "Pendapatan"
        FinancialEventType.CASH_EXPENSE -> "Operasional"
        FinancialEventType.ASSET_PURCHASE_CASH -> "Peralatan dan aset"
        FinancialEventType.OWNER_CAPITAL -> "Modal pemilik"
        FinancialEventType.OWNER_DRAWING -> "Pengambilan pemilik"
        FinancialEventType.CREDIT_PURCHASE -> "Operasional"
    }

    private fun normalize(value: String): String = value.lowercase(Locale.forLanguageTag("id-ID"))
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()


    companion object {
        /**
         * How many ledger rows a screen keeps in memory. Two hundred is several screens of
         * scrolling and a small fraction of a busy book; every reported total is computed by the
         * database or from a narrow projection, so this bounds memory without bounding accuracy.
         */
        const val RECENT_EVENT_LIMIT = 200

        private val NON_OPERATING_ROLES = setOf(CategoryRole.CAPITAL_IN, CategoryRole.DRAWING, CategoryRole.ASSET)

        /** Category text of a note payment (brief: "kategori Penjualan"); not a category row, payments are not revenue. */
        const val SALE_PAYMENT_CATEGORY = "Penjualan"
    }
}

/**
 * What undoing an import batch removed: [records] rows, and whether the unit's plan period was cleared.
 * [kept] names imported products and materials that stayed because later records use them (cleanup P3).
 */
data class ImportUndo(val records: Int, val periodCleared: Boolean, val kept: List<String> = emptyList())
