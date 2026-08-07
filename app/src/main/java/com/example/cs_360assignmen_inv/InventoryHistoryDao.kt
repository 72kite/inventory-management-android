package com.example.cs_360assignmen_inv

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryHistoryDao {
    @Insert
    suspend fun insert(entry: InventoryHistoryEntry)

    @Query("SELECT * FROM inventory_history WHERE ownerId = :ownerId ORDER BY timestamp DESC")
    fun getHistoryForOwner(ownerId: Int): Flow<List<InventoryHistoryEntry>>
}
