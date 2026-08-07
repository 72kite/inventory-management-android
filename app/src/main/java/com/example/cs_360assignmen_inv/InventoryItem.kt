package com.example.cs_360assignmen_inv

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * [ownerId] scopes every row to the [User] who created it (enforced by the
 * foreign key below), so one account can never read or modify another
 * account's inventory.
 */
@Entity(
    tableName = "inventory_items",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["ownerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ownerId")]
)
data class InventoryItem @JvmOverloads constructor(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val ownerId: Int,
    val name: String,
    val sku: String,
    val quantity: Int,
    val description: String? = null,
    val category: String? = null,
    val minStockLevel: Int = 0,
    val smsNotificationsEnabled: Boolean = false,
    /** Absolute path to a photo of this item in app-private storage, if one was added. */
    val imagePath: String? = null,
    /** Cost per unit; used only to compute the grid's Total Value stat and chart. */
    val unitPrice: Double = 0.0
)

enum class StockStatus { IN_STOCK, LOW_STOCK, OUT_OF_STOCK }

/** Single source of truth for stock status, shared by the row's chip and the grid's filter. */
val InventoryItem.stockStatus: StockStatus
    get() = when {
        quantity <= 0 -> StockStatus.OUT_OF_STOCK
        quantity <= minStockLevel -> StockStatus.LOW_STOCK
        else -> StockStatus.IN_STOCK
    }
