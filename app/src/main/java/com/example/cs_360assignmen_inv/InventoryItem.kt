package com.example.cs_360assignmen_inv

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inventory_items")
data class InventoryItem(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val sku: String,
    val quantity: Int,
    val description: String? = null,
    val category: String? = null,
    val minStockLevel: Int = 0,
    val smsNotificationsEnabled: Boolean = false
)
