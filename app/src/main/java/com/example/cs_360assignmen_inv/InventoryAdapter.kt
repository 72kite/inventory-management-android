package com.example.cs_360assignmen_inv

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip

class InventoryAdapter(
    private val onItemClick: (InventoryItem) -> Unit,
    private val onEditClick: (InventoryItem) -> Unit,
    private val onDeleteClick: (InventoryItem) -> Unit
) : ListAdapter<InventoryItem, InventoryAdapter.InventoryViewHolder>(InventoryDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InventoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_inventory_row, parent, false)
        return InventoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: InventoryViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item, onItemClick, onEditClick, onDeleteClick)
    }

    class InventoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val textName: TextView = itemView.findViewById(R.id.textItemName)
        private val textSKU: TextView = itemView.findViewById(R.id.textItemSKU)
        private val textQuantity: TextView = itemView.findViewById(R.id.textQuantity)
        private val statusChip: Chip = itemView.findViewById(R.id.statusChip)
        private val btnEdit: MaterialButton = itemView.findViewById(R.id.btnEditRow)
        private val btnDelete: MaterialButton = itemView.findViewById(R.id.btnDeleteRow)

        fun bind(
            item: InventoryItem,
            onItemClick: (InventoryItem) -> Unit,
            onEditClick: (InventoryItem) -> Unit,
            onDeleteClick: (InventoryItem) -> Unit
        ) {
            textName.text = item.name
            textSKU.text = item.sku
            textQuantity.text = item.quantity.toString()

            // Update status badge based on quantity and minStockLevel
            when {
                item.quantity <= 0 -> {
                    statusChip.text = itemView.context.getString(R.string.status_out_of_stock)
                    statusChip.setChipBackgroundColorResource(R.color.md_theme_error_container)
                }
                item.quantity <= item.minStockLevel -> {
                    statusChip.text = itemView.context.getString(R.string.status_low_stock)
                    statusChip.setChipBackgroundColorResource(R.color.md_theme_warning_container) // Note: Ensure this color exists or use a default
                }
                else -> {
                    statusChip.text = itemView.context.getString(R.string.status_in_stock)
                    statusChip.setChipBackgroundColorResource(R.color.md_theme_secondary_container)
                }
            }

            itemView.setOnClickListener { onItemClick(item) }
            btnEdit.setOnClickListener { onEditClick(item) }
            btnDelete.setOnClickListener { onDeleteClick(item) }
        }
    }

    class InventoryDiffCallback : DiffUtil.ItemCallback<InventoryItem>() {
        override fun areItemsTheSame(oldItem: InventoryItem, newItem: InventoryItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: InventoryItem, newItem: InventoryItem): Boolean {
            return oldItem == newItem
        }
    }
}
