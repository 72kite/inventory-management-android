package com.example.cs_360assignmen_inv

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * An audit trail row for one change to one inventory item (create, edit,
 * quantity change, or delete). Deliberately has no foreign key to
 * [InventoryItem]: items get deleted (including via CSV/undo flows), and a
 * "this item was deleted" entry needs to survive that. [itemName] is a
 * snapshot captured at write time so history stays readable even after the
 * source item is gone. Only [ownerId] is a real foreign key, so a user's
 * history is cleaned up if their account ever is.
 */
@Entity(
    tableName = "inventory_history",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["ownerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ownerId"), Index("itemId")]
)
data class InventoryHistoryEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val ownerId: Int,
    val itemId: Int,
    val itemName: String,
    val action: String,
    val detail: String,
    val timestamp: Long = System.currentTimeMillis()
)
