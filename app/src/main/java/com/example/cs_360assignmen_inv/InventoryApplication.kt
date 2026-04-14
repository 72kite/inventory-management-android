package com.example.cs_360assignmen_inv

import android.app.Application

/**
 * Custom Application class to provide a single instance of the database and repositories.
 */
class InventoryApplication : Application() {
    
    // Lazy initialization of database
    val database: InventoryDatabase by lazy { InventoryDatabase.getDatabase(this) }
    
    // Lazy initialization of repositories
    val inventoryRepository: InventoryRepository by lazy { 
        InventoryRepository(database.inventoryDao()) 
    }
    
    val userRepository: UserRepository by lazy { 
        UserRepository(database.userDao()) 
    }
}
