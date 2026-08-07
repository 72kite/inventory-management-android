package com.example.cs_360assignmen_inv

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip

class InventoryAdapter(
    private val onItemClick: (InventoryItem) -> Unit,
    private val onEditClick: (InventoryItem) -> Unit,
    private val onDeleteClick: (InventoryItem) -> Unit,
    private val onIncrementClick: (InventoryItem) -> Unit,
    private val onDecrementClick: (InventoryItem) -> Unit,
    private val onDuplicateClick: (InventoryItem) -> Unit,
    private val onSelectionChanged: (Int) -> Unit
) : ListAdapter<InventoryItem, InventoryAdapter.InventoryViewHolder>(InventoryDiffCallback()) {

    var selectionMode: Boolean = false
        private set
    private val selectedIds = mutableSetOf<Int>()

    fun setSelectionMode(enabled: Boolean) {
        selectionMode = enabled
        if (!enabled) selectedIds.clear()
        notifyDataSetChanged()
        onSelectionChanged(selectedIds.size)
    }

    fun getSelectedItems(): List<InventoryItem> = currentList.filter { selectedIds.contains(it.id) }

    private fun toggleSelection(item: InventoryItem) {
        if (!selectedIds.add(item.id)) selectedIds.remove(item.id)
        notifyDataSetChanged()
        onSelectionChanged(selectedIds.size)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InventoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_inventory_row, parent, false)
        return InventoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: InventoryViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(
            item, selectionMode, selectedIds.contains(item.id),
            onItemClick, onEditClick, onDeleteClick, onIncrementClick, onDecrementClick, onDuplicateClick
        ) { toggleSelection(item) }
    }

    class InventoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val textName: TextView = itemView.findViewById(R.id.textItemName)
        private val textSKU: TextView = itemView.findViewById(R.id.textItemSKU)
        private val textQuantity: TextView = itemView.findViewById(R.id.textQuantity)
        private val statusChip: Chip = itemView.findViewById(R.id.statusChip)
        private val btnEdit: MaterialButton = itemView.findViewById(R.id.btnEditRow)
        private val btnDelete: MaterialButton = itemView.findViewById(R.id.btnDeleteRow)
        private val btnIncrement: MaterialButton = itemView.findViewById(R.id.btnIncrementQty)
        private val btnDecrement: MaterialButton = itemView.findViewById(R.id.btnDecrementQty)
        private val thumbnail: ImageView = itemView.findViewById(R.id.itemThumbnail)
        private val checkbox: CheckBox = itemView.findViewById(R.id.itemCheckbox)
        private val actionsContainer: View = itemView.findViewById(R.id.actionsContainer)

        fun bind(
            item: InventoryItem,
            selectionMode: Boolean,
            isSelected: Boolean,
            onItemClick: (InventoryItem) -> Unit,
            onEditClick: (InventoryItem) -> Unit,
            onDeleteClick: (InventoryItem) -> Unit,
            onIncrementClick: (InventoryItem) -> Unit,
            onDecrementClick: (InventoryItem) -> Unit,
            onDuplicateClick: (InventoryItem) -> Unit,
            onToggleSelection: () -> Unit
        ) {
            textName.text = item.name
            textSKU.text = item.sku
            textQuantity.text = item.quantity.toString()
            ImageUtils.loadInto(thumbnail, item.imagePath, targetSizePx = 96, placeholderTintColorRes = R.color.md_theme_primary)
            btnDecrement.isEnabled = item.quantity > 0

            // Status badge follows the shared InventoryItem.stockStatus classification
            // so the chip and the grid's stock filter can never disagree.
            when (item.stockStatus) {
                StockStatus.OUT_OF_STOCK -> {
                    statusChip.text = itemView.context.getString(R.string.status_out_of_stock)
                    statusChip.setChipBackgroundColorResource(R.color.md_theme_error_container)
                }
                StockStatus.LOW_STOCK -> {
                    statusChip.text = itemView.context.getString(R.string.status_low_stock)
                    statusChip.setChipBackgroundColorResource(R.color.md_theme_warning_container)
                }
                StockStatus.IN_STOCK -> {
                    statusChip.text = itemView.context.getString(R.string.status_in_stock)
                    statusChip.setChipBackgroundColorResource(R.color.md_theme_secondary_container)
                }
            }

            checkbox.visibility = if (selectionMode) View.VISIBLE else View.GONE
            checkbox.isChecked = isSelected
            // Bulk-selecting and per-row actions (edit/delete/stepper) at the
            // same time invites mis-taps, so the per-row actions step aside.
            actionsContainer.visibility = if (selectionMode) View.GONE else View.VISIBLE
            btnIncrement.isEnabled = !selectionMode
            btnDecrement.isEnabled = !selectionMode && item.quantity > 0

            if (selectionMode) {
                itemView.setOnClickListener { onToggleSelection() }
                itemView.setOnLongClickListener { onToggleSelection(); true }
                checkbox.setOnClickListener { onToggleSelection() }
            } else {
                itemView.setOnClickListener { onItemClick(item) }
                itemView.setOnLongClickListener { onDuplicateClick(item); true }
            }
            btnEdit.setOnClickListener { onEditClick(item) }
            btnDelete.setOnClickListener { onDeleteClick(item) }
            btnIncrement.setOnClickListener { onIncrementClick(item) }
            btnDecrement.setOnClickListener { onDecrementClick(item) }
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
