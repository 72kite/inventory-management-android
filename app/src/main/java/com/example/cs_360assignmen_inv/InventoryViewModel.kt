package com.example.cs_360assignmen_inv

import com.example.cs_360assignmen_inv.algo.InventorySort
import androidx.lifecycle.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

enum class SortMode { NAME, QUANTITY_ASC, QUANTITY_DESC, CATEGORY }
enum class StockFilter { ALL, LOW_STOCK, OUT_OF_STOCK }

/**
 * [ownerId] is the currently authenticated user's id (see [Session]) — every
 * query this ViewModel makes is scoped to that owner, never a fixed id.
 */
class InventoryViewModel(
    private val repository: InventoryDataSource,
    private val ownerId: Int
) : ViewModel() {

    private val sortMode = MutableStateFlow(SortMode.NAME)
    private val stockFilter = MutableStateFlow(StockFilter.ALL)

    // The DAO query already orders by name at the SQL level, so NAME is a
    // no-op pass-through; the other modes re-sort client-side with the same
    // MergeSort used for search, applied here with a different comparator.
    // Filtering happens before sorting so a sorted-but-filtered list never
    // needs a second pass.
    val allItems: LiveData<List<InventoryItem>> =
        combine(repository.itemsForOwner(ownerId), sortMode, stockFilter) { items, mode, filter ->
            val filtered = when (filter) {
                StockFilter.ALL -> items
                StockFilter.LOW_STOCK -> items.filter { it.stockStatus == StockStatus.LOW_STOCK }
                StockFilter.OUT_OF_STOCK -> items.filter { it.stockStatus == StockStatus.OUT_OF_STOCK }
            }
            when (mode) {
                SortMode.NAME -> filtered
                SortMode.QUANTITY_ASC -> InventorySort.sortByQuantityAscending(filtered)
                SortMode.QUANTITY_DESC -> InventorySort.sortByQuantityDescending(filtered)
                SortMode.CATEGORY -> InventorySort.sortByCategory(filtered)
            }
        }.asLiveData()

    fun setSortMode(mode: SortMode) {
        sortMode.value = mode
    }

    fun setStockFilter(filter: StockFilter) {
        stockFilter.value = filter
    }

    private val _searchResults = MutableLiveData<List<InventoryItem>>()
    val searchResults: LiveData<List<InventoryItem>> = _searchResults

    /**
     * Runs the Trie prefix search + MergeSort off the main thread and posts
     * the results. Passing an empty query is treated as "show everything".
     */
    fun search(query: String) = viewModelScope.launch(Dispatchers.Default) {
        val results = if (query.isBlank()) null else repository.searchItems(query, ownerId)
        _searchResults.postValue(results ?: allItems.value.orEmpty())
    }

    fun insert(item: InventoryItem) = viewModelScope.launch {
        repository.insert(item.copy(ownerId = ownerId))
    }

    fun update(item: InventoryItem) = viewModelScope.launch {
        repository.update(item.copy(ownerId = ownerId))
    }

    /** Used by the grid's inline +/- stepper; never lets quantity go negative. */
    fun adjustQuantity(item: InventoryItem, delta: Int) = viewModelScope.launch {
        val newQuantity = (item.quantity + delta).coerceAtLeast(0)
        if (newQuantity != item.quantity) {
            repository.update(item.copy(quantity = newQuantity, ownerId = ownerId))
        }
    }

    fun delete(item: InventoryItem) = viewModelScope.launch {
        repository.delete(item)
    }

    suspend fun getItemById(id: Int): InventoryItem? {
        return repository.getItemById(id, ownerId)
    }

    suspend fun findBySku(sku: String): InventoryItem? {
        return repository.getItemBySku(ownerId, sku)
    }
}

class InventoryViewModelFactory(
    private val repository: InventoryDataSource,
    private val ownerId: Int
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(InventoryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return InventoryViewModel(repository, ownerId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
