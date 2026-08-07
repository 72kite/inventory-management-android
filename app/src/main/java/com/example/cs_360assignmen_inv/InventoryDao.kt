package com.example.cs_360assignmen_inv

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory_items WHERE ownerId = :ownerId ORDER BY name ASC")
    fun getAllItems(ownerId: Int): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE id = :id AND ownerId = :ownerId")
    suspend fun getItemById(id: Int, ownerId: Int): InventoryItem?

    /** Used to catch duplicate SKUs on save; comparison is case-insensitive. */
    @Query("SELECT * FROM inventory_items WHERE ownerId = :ownerId AND sku = :sku COLLATE NOCASE LIMIT 1")
    suspend fun getItemBySku(ownerId: Int, sku: String): InventoryItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: InventoryItem)

    @Update
    suspend fun updateItem(item: InventoryItem)

    @Delete
    suspend fun deleteItem(item: InventoryItem)
}
