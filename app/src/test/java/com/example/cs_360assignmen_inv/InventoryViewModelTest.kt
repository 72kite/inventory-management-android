package com.example.cs_360assignmen_inv

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Unit tests for [InventoryViewModel] against [FakeInventoryRepository] — no
 * Room, no device/emulator, runs on the plain JVM. Complements the
 * instrumented [InventoryDaoTest] and [InventoryDatabaseMigrationTest],
 * which exercise the real database instead.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class InventoryViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeInventoryRepository
    private lateinit var viewModel: InventoryViewModel
    private val ownerId = 1

    // allItems (Flow.asLiveData()) only starts collecting once it has an
    // active observer, so every test needs one attached even if unused.
    private val noopObserver = Observer<List<InventoryItem>> {}

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeInventoryRepository()
        viewModel = InventoryViewModel(repository, ownerId)
        viewModel.allItems.observeForever(noopObserver)
    }

    @After
    fun tearDown() {
        viewModel.allItems.removeObserver(noopObserver)
        Dispatchers.resetMain()
    }

    private fun item(name: String, quantity: Int, category: String? = null, minStock: Int = 0, sku: String = "$name-SKU") =
        InventoryItem(ownerId = ownerId, name = name, sku = sku, quantity = quantity, category = category, minStockLevel = minStock)

    @Test
    fun insert_addsItemToOwnerList() = runTest(testDispatcher) {
        viewModel.insert(item("Widget", 10))
        testDispatcher.scheduler.advanceUntilIdle()

        val items = viewModel.allItems.value
        assertEquals(1, items?.size)
        assertEquals("Widget", items?.first()?.name)
    }

    @Test
    fun adjustQuantity_neverGoesNegative() = runTest(testDispatcher) {
        viewModel.insert(item("Widget", 2))
        testDispatcher.scheduler.advanceUntilIdle()
        val inserted = viewModel.allItems.value!!.first()

        viewModel.adjustQuantity(inserted, -5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, viewModel.allItems.value?.first()?.quantity)
    }

    @Test
    fun setSortMode_quantityAscending_ordersLowestFirst() = runTest(testDispatcher) {
        viewModel.insert(item("B", 30))
        viewModel.insert(item("A", 10))
        viewModel.insert(item("C", 20))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.setSortMode(SortMode.QUANTITY_ASC)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(10, 20, 30), viewModel.allItems.value?.map { it.quantity })
    }

    @Test
    fun setStockFilter_lowStock_onlyReturnsItemsAtOrBelowMinStock() = runTest(testDispatcher) {
        viewModel.insert(item("Healthy", 20, minStock = 5))
        viewModel.insert(item("Low", 4, minStock = 5))
        viewModel.insert(item("Out", 0, minStock = 5))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.setStockFilter(StockFilter.LOW_STOCK)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("Low"), viewModel.allItems.value?.map { it.name })
    }

    @Test
    fun delete_removesItemFromList() = runTest(testDispatcher) {
        viewModel.insert(item("Widget", 10))
        testDispatcher.scheduler.advanceUntilIdle()
        val inserted = viewModel.allItems.value!!.first()

        viewModel.delete(inserted)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, viewModel.allItems.value?.size)
    }

    @Test
    fun findBySku_isCaseInsensitive() = runTest(testDispatcher) {
        viewModel.insert(item("Widget", 10, sku = "ABC-123"))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Widget", viewModel.findBySku("abc-123")?.name)
        assertNull(viewModel.findBySku("nonexistent"))
    }
}
