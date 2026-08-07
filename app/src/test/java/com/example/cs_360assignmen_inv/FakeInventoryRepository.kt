package com.example.cs_360assignmen_inv

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory stand-in for [InventoryRepository], used to unit-test
 * [InventoryViewModel] without Room or an Android device/emulator.
 */
class FakeInventoryRepository : InventoryDataSource {
    private val itemsByOwner = mutableMapOf<Int, MutableStateFlow<List<InventoryItem>>>()
    private var nextId = 1

    private fun flowFor(ownerId: Int) = itemsByOwner.getOrPut(ownerId) { MutableStateFlow(emptyList()) }

    override fun itemsForOwner(ownerId: Int): Flow<List<InventoryItem>> = flowFor(ownerId)

    override fun searchItems(query: String, ownerId: Int): List<InventoryItem> =
        flowFor(ownerId).value.filter { it.name.startsWith(query, ignoreCase = true) }

    override suspend fun insert(item: InventoryItem) {
        val flow = flowFor(item.ownerId)
        val withId = if (item.id == 0) item.copy(id = nextId++) else item
        flow.value = flow.value + withId
    }

    override suspend fun update(item: InventoryItem) {
        val flow = flowFor(item.ownerId)
        flow.value = flow.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun delete(item: InventoryItem) {
        val flow = flowFor(item.ownerId)
        flow.value = flow.value.filterNot { it.id == item.id }
    }

    override suspend fun getItemById(id: Int, ownerId: Int): InventoryItem? =
        flowFor(ownerId).value.find { it.id == id }

    override suspend fun getItemBySku(ownerId: Int, sku: String): InventoryItem? =
        flowFor(ownerId).value.find { it.sku.equals(sku, ignoreCase = true) }
}
