package com.example.cs_360assignmen_inv

import kotlinx.coroutines.flow.Flow

/**
 * Narrow contract for exactly what [InventoryViewModel] needs from the data
 * layer. [InventoryRepository] is the production implementation (backed by
 * Room); a fake implementing this same interface lets the ViewModel be
 * unit-tested on the plain JVM, with no Android framework or real database.
 */
interface InventoryDataSource {
    fun itemsForOwner(ownerId: Int): Flow<List<InventoryItem>>
    fun searchItems(query: String, ownerId: Int): List<InventoryItem>
    suspend fun insert(item: InventoryItem)
    suspend fun update(item: InventoryItem)
    suspend fun delete(item: InventoryItem)
    suspend fun getItemById(id: Int, ownerId: Int): InventoryItem?
    suspend fun getItemBySku(ownerId: Int, sku: String): InventoryItem?
}
