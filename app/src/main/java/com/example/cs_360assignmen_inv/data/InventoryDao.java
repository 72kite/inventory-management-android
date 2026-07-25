package com.example.cs_360assignmen_inv.data;

import android.database.Cursor;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface InventoryDao {
    @Insert
    long insert(InventoryItem item);

    @Update
    void update(InventoryItem item);

    @Delete
    void delete(InventoryItem item);

    @Query("SELECT * FROM inventory")
    List<InventoryItem> getAllItems();

    @Query("SELECT * FROM inventory")
    Cursor getAllItemsCursor();

    @Query("UPDATE inventory SET quantity = :quantity WHERE id = :id")
    int updateQuantity(int id, int quantity);

    @Query("DELETE FROM inventory WHERE id = :id")
    int deleteById(int id);
}
