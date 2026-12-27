package com.mankeu.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mankeu.domain.BookMode
import com.mankeu.domain.ItemKind
import com.mankeu.sync.SyncSchema
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** DEC-058: any record can be corrected or deleted at any time, and stock and cost follow. */
@RunWith(AndroidJUnit4::class)
class CorrectionTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: FinanceRepository
    private lateinit var businessId: String
    private lateinit var unit: String
    private lateinit var book: String
    private lateinit var water: String
    private val today = LocalDate.of(2026, 12, 20)
    private val yesterday = today.minusDays(1)

    @Before fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).addCallback(SyncSchema.callback).build()
        repo = FinanceRepository(db)
        repo.createBusinessWithUnit("Warung Uji", "Umum").let { businessId = it.first; unit = it.second }
        book = repo.books(unit).first().single { it.mode == BookMode.REALIZATION.name }.id
        water = repo.saveProduct(unit, null, ProductDraft("Air", "botol", "1", listOf(SaleUnitDraft(name = "botol", contentText = "1", priceRupiah = 8_000)), emptyList(), kind = ItemKind.TRADED))
    }

    @After fun tearDown() = db.close()

    private suspend fun buy(quantity: String, total: Long, date: LocalDate) = repo.recordTradePurchase(water, BigDecimal(quantity), total, date)
    private suspend fun sell(quantity: Long, date: LocalDate, id: String? = null, contact: String? = null, price: Long = 8_000) =
        repo.saveSale(unit, id, SaleDraft(contact, date, null, 0, "", listOf(SaleLineDraft(water, "botol", quantity.toString(), price)), quantity * price))
    private suspend fun note(id: String) = repo.sales(unit).first().single { it.sale.id == id }
    private suspend fun cost(id: String) = note(id).lines.single().let { if (it.costKnown) it.hppRupiah else null }
    private suspend fun cash() = repo.accountingSummary(book).first().cashBalanceRupiah
    private suspend fun stock() = repo.products(unit).first().single().stock.toInt()

    @Test fun aSaleAndAPurchaseCanBeRecordedLate() = runBlocking {
        val first = sell(1, today)
        assertEquals(null, cost(first))
        val late = sell(2, yesterday)
        buy("24", 120_000, today.minusDays(5))
        assertEquals(listOf(5_000L, 10_000L), listOf(cost(first), cost(late)))
        assertEquals(21, stock())
    }

    @Test fun yesterdaysNoteCanBeEditedAndDeletedAfterTodaysSale() = runBlocking {
        buy("24", 120_000, today.minusDays(5))
        val old = sell(2, yesterday)
        val new = sell(1, today)
        sell(3, yesterday, old, price = 9_000)
        assertEquals(15_000L, cost(old))
        assertEquals(5_000L, cost(new))
        repo.deleteSale(old)
        assertEquals(23, stock())
        assertEquals(-112_000L, cash())
    }

    @Test fun aWrongPurchaseIsCorrectedInPlaceOrDeleted() = runBlocking {
        val purchase = buy("124", 120_000, yesterday)
        val sale = sell(1, today)
        repo.updateTradePurchase(purchase, BigDecimal("24"), 120_000, yesterday)
        assertEquals(5_000L, cost(sale))
        assertEquals(23, stock())
        assertEquals(-112_000L, cash())
        repo.deleteEvent(purchase)
        assertEquals(null, cost(sale))
        assertEquals(-1, stock())
        assertEquals(8_000L, cash())
    }

    @Test fun aWrongStockCountCanBeDeletedAfterASale() = runBlocking {
        buy("10", 50_000, yesterday)
        repo.countProductStock(water, BigDecimal.ZERO, yesterday, "")
        val sale = sell(1, today)
        repo.deleteProductMovement(repo.products(unit).first().single().history.single { it.type == com.mankeu.domain.ProductMovementType.ADJUSTMENT }.id)
        assertEquals(5_000L, cost(sale))
        assertEquals(9, stock())
    }

    @Test fun sellingOneTooManyKeepsTheCost() = runBlocking {
        buy("10", 50_000, yesterday)
        val sale = sell(11, today)
        assertEquals(55_000L, cost(sale))
        buy("24", 120_000, today.plusDays(1))
        assertEquals(5_000L, cost(sell(1, today.plusDays(2))))
    }

    @Test fun aPaidWalkInNoteTakesItsPaymentAlong() = runBlocking {
        buy("24", 120_000, yesterday)
        val sale = sell(2, today)
        sell(3, today, sale)
        assertEquals(24_000L, note(sale).paid)
        sell(1, yesterday, sale)
        assertEquals(8_000L, note(sale).paid)
        assertEquals(yesterday, note(sale).payments.single().date)
        assertEquals(-112_000L, cash())
    }

    @Test fun aCustomersWrongPaymentIsDeletedWithoutTheNote() = runBlocking {
        val customer = repo.saveContact(businessId, null, ContactDraft("Bu Ani"))
        val sale = sell(2, today, contact = customer)
        repo.deleteSalePayment(note(sale).payments.single().id)
        assertEquals(16_000L, note(sale).outstanding)
        assertEquals(0L, cash())
        val walkIn = sell(1, today)
        assertTrue(runCatching { repo.deleteSalePayment(note(walkIn).payments.single().id) }.isFailure)
    }

    /** DEC-059: closing a branch puts it away with everything in it, and it can be opened again. */
    @Test fun aHiddenBranchComesBackWithItsProductsAndRecords() = runBlocking {
        val second = repo.createProject(businessId, "Cabang 2")
        val tea = repo.saveProduct(second, null, ProductDraft("Teh", "gelas", "1", listOf(SaleUnitDraft(name = "gelas", contentText = "1", priceRupiah = 4_000)), emptyList(), kind = ItemKind.TRADED))
        repo.recordTradePurchase(tea, BigDecimal("10"), 20_000, yesterday)
        assertEquals(ScopeRemoval.ARCHIVED, repo.removeProject(second))
        assertEquals(listOf("Umum"), repo.projects(businessId).first().map { it.name })
        assertEquals(listOf("Cabang 2"), repo.archivedProjects.first().map { it.name })

        repo.restoreProject(second)
        assertEquals(emptyList<String>(), repo.archivedProjects.first().map { it.name })
        assertEquals(10, repo.products(second).first().single().stock.toInt())
        val books = repo.books(second).first().single { it.mode == BookMode.REALIZATION.name }.id
        assertEquals(-20_000L, repo.accountingSummary(books).first().cashBalanceRupiah)
    }

    /** A business brings back the branches put away with it, not one that was closed before. */
    @Test fun aHiddenBusinessComesBackWithoutTheBranchClosedEarlier() = runBlocking {
        buy("10", 50_000, yesterday)
        val closed = repo.createProject(businessId, "Cabang tutup")
        repo.saveProduct(closed, null, ProductDraft("Teh", "gelas", "1", listOf(SaleUnitDraft(name = "gelas", contentText = "1", priceRupiah = 4_000)), emptyList(), kind = ItemKind.TRADED))
        repo.removeProject(closed)
        Thread.sleep(5)
        repo.createBusinessWithUnit("Usaha lain", "Umum")
        assertEquals(ScopeRemoval.ARCHIVED, repo.removeBusiness(businessId))
        repo.restoreBusiness(businessId)
        assertEquals(listOf("Umum"), repo.projects(businessId).first().map { it.name })
        assertEquals(10, stock())
    }
}
