package com.example.cs_360assignmen_inv

import com.example.cs_360assignmen_inv.algo.InventorySort
import com.example.cs_360assignmen_inv.algo.PrefixTrie
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach

class InventoryRepository(
    private val inventoryDao: InventoryDao,
    private val historyDao: InventoryHistoryDao
) : InventoryDataSource {

    // In-memory Trie kept in sync with the database so lookups by name
    // prefix run in O(k) instead of scanning every row. Scoped to whichever
    // owner's Flow was most recently collected; guarded by indexedOwnerId so
    // a stale index is never searched across a different owner.
    private val searchIndex = PrefixTrie()
    private var indexedOwnerId: Int? = null

    override fun itemsForOwner(ownerId: Int): Flow<List<InventoryItem>> =
        inventoryDao.getAllItems(ownerId).onEach { items -> refreshSearchIndex(ownerId, items) }

    private fun refreshSearchIndex(ownerId: Int, items: List<InventoryItem>) {
        synchronized(searchIndex) {
            searchIndex.clear()
            indexedOwnerId = ownerId
            items.forEach { searchIndex.insert(it.name, it) }
        }
    }

    /**
     * Prefix search via the Trie (O(k)) followed by a stable MergeSort (O(n log n))
     * so results are always returned in a predictable alphabetical order.
     */
    override fun searchItems(query: String, ownerId: Int): List<InventoryItem> {
        val matches = synchronized(searchIndex) {
            if (indexedOwnerId == ownerId) searchIndex.search(query) else emptyList()
        }
        return InventorySort.sortByName(matches)
    }

    override suspend fun insert(item: InventoryItem) {
        inventoryDao.insertItem(item)
        logHistory(item, HistoryAction.CREATED, "Added with quantity ${item.quantity}")
    }

    override suspend fun update(item: InventoryItem) {
        val before = inventoryDao.getItemById(item.id, item.ownerId)
        inventoryDao.updateItem(item)
        if (before != null && before.quantity != item.quantity) {
            logHistory(item, HistoryAction.QUANTITY_CHANGED, "Quantity ${before.quantity} → ${item.quantity}")
        } else {
            logHistory(item, HistoryAction.UPDATED, "Details updated")
        }
    }

    override suspend fun delete(item: InventoryItem) {
        inventoryDao.deleteItem(item)
        logHistory(item, HistoryAction.DELETED, "Removed (had quantity ${item.quantity})")
    }

    override suspend fun getItemById(id: Int, ownerId: Int): InventoryItem? {
        return inventoryDao.getItemById(id, ownerId)
    }

    override suspend fun getItemBySku(ownerId: Int, sku: String): InventoryItem? {
        return inventoryDao.getItemBySku(ownerId, sku)
    }

    fun historyForOwner(ownerId: Int): Flow<List<InventoryHistoryEntry>> =
        historyDao.getHistoryForOwner(ownerId)

    private suspend fun logHistory(item: InventoryItem, action: HistoryAction, detail: String) {
        historyDao.insert(
            InventoryHistoryEntry(
                ownerId = item.ownerId,
                itemId = item.id,
                itemName = item.name,
                action = action.name,
                detail = detail
            )
        )
    }
}

enum class HistoryAction { CREATED, UPDATED, QUANTITY_CHANGED, DELETED }
