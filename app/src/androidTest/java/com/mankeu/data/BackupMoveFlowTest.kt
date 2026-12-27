package com.mankeu.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mankeu.backup.EncryptedBackupManager
import com.mankeu.domain.BookMode
import com.mankeu.domain.MonthlySummary
import com.mankeu.domain.SaleUnit
import com.mankeu.sync.SyncSchema
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
class BackupMoveFlowTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: FinanceRepository
    private lateinit var backupFile: File

    @Before fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(SyncSchema.callback)
            .allowMainThreadQueries()
            .build()
        repository = FinanceRepository(database)
        backupFile = File(context.cacheDir, "backup-move-flow-test.aabk")
        val (businessId, projectId) = repository.createBusinessWithUnit("Warung Uji", "Umum")
        val buyerId = repository.saveContact(businessId, null, ContactDraft("Bu Ani"))
        val bookId = repository.books(projectId).first().single { it.mode == BookMode.REALIZATION.name }.id
        val productId = repository.saveProduct(projectId, null, ProductDraft(
            name = "Kopi",
            baseUnit = "gelas",
            batchYieldText = "1",
            units = listOf(SaleUnitDraft(name = "gelas", contentText = "1", priceRupiah = 20_000)),
            recipe = listOf(RecipeLineDraft("Kopi bubuk", amountRupiah = 5_000)),
        ))
        repository.saveSale(projectId, null, SaleDraft(
            contactId = buyerId,
            date = LocalDate.of(2026, 10, 12),
            dueDate = LocalDate.of(2026, 10, 19),
            discountRupiah = 0,
            notes = "Antar sore",
            lines = listOf(SaleLineDraft(productId, "gelas", "1", 20_000)),
            paidNowRupiah = 10_000,
        ))
        val tradedId = repository.saveProduct(projectId, null, ProductDraft("Air", "botol", "1", listOf(SaleUnitDraft(name = "botol", contentText = "1", priceRupiah = 8_000)), emptyList(), kind = com.mankeu.domain.ItemKind.TRADED))
        repository.recordTradePurchase(tradedId, java.math.BigDecimal("10"), 50_000, LocalDate.of(2026, 10, 12))
        // Keep the expected canonical summary and buyer list alongside the fixture for restoration.
        expectedSummary = repository.monthlySummary(bookId, YearMonth.of(2026, 10)).first()
        expectedBuyers = repository.contacts(businessId).first()
    }

    @After fun tearDown() {
        database.close()
        backupFile.delete()
    }

    private lateinit var expectedSummary: MonthlySummary
    private lateinit var expectedBuyers: List<ContactEntity>

    /** DEC-059: every phone works the cost out from the same purchases, so sync no longer makes it unknown. */
    @Test fun restoreWhileSyncIsEnabledKeepsTheCostOfTradedGoods() = runBlocking {
        val business = database.financeDao().getBusinesses().single()
        val project = database.financeDao().getProjects(business.id).single()
        val traded = repository.products(project.id).first().single { it.product.name == "Air" }
        val sale = repository.saveSale(project.id, null, SaleDraft(null, LocalDate.of(2026, 10, 13), null, 0, "", listOf(SaleLineDraft(traded.product.id, "botol", "1", 8_000)), 8_000))
        assertTrue(repository.sales(project.id).first().single { it.sale.id == sale }.lines.single().costKnown)
        val password = "pindah-hp-uji".toCharArray()
        val manager = EncryptedBackupManager(database, backupFile)
        val bytes = manager.create(password)
        com.mankeu.sync.SyncEngine(database).enable()
        manager.restore(manager.prepareRestore(bytes, password), password)
        val line = repository.sales(project.id).first().single { it.sale.id == sale }.lines.single()
        assertEquals(5_000L to true, line.hppRupiah to line.costKnown)
    }

    @Test fun savedFileRestoresTheSameMonthlySummaryAndBuyerListAfterErase() = runBlocking {
        val password = "pindah-hp-uji".toCharArray()
        val manager = EncryptedBackupManager(database, backupFile)
        backupFile.writeBytes(manager.create(password))
        assertTrue(backupFile.length() > 0)

        repository.eraseAllData()
        assertTrue(database.financeDao().getBusinesses().isEmpty())

        val prepared = manager.prepareRestore(backupFile.readBytes(), password)
        manager.restore(prepared, password)

        val businessId = database.financeDao().getBusinesses().single().id
        val projectId = database.financeDao().getProjects(businessId).single().id
        val bookId = repository.books(projectId).first().single { it.mode == BookMode.REALIZATION.name }.id
        assertEquals(expectedSummary, repository.monthlySummary(bookId, YearMonth.of(2026, 10)).first())
        assertEquals(expectedBuyers, repository.contacts(businessId).first())
        val traded = repository.products(projectId).first().single { it.product.name == "Air" }
        assertEquals(0, java.math.BigDecimal("10").compareTo(traded.stock))
        assertEquals(50_000L, traded.purchases.single().amountRupiah)
    }
}
