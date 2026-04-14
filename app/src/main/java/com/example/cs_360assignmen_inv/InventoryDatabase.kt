package com.example.cs_360assignmen_inv

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The Room database for this app.
 * Includes tables for both inventory items and users.
 */
@Database(entities = [InventoryItem::class, User::class], version = 2, exportSchema = false)
abstract class InventoryDatabase : RoomDatabase() {
    
    abstract fun inventoryDao(): InventoryDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: InventoryDatabase? = null

        /**
         * Gets the singleton instance of the database.
         */
        fun getDatabase(context: Context): InventoryDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    InventoryDatabase::class.java,
                    "inventory_database"
                )
                .fallbackToDestructiveMigration() // Use with caution in production
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
