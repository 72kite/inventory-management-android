package com.example.cs_360assignmen_inv

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip

class HistoryAdapter : ListAdapter<InventoryHistoryEntry, HistoryAdapter.HistoryViewHolder>(HistoryDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_history_row, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class HistoryViewHolder(itemView: android.view.View) : RecyclerView.ViewHolder(itemView) {
        private val actionChip: Chip = itemView.findViewById(R.id.historyActionChip)
        private val timestamp: TextView = itemView.findViewById(R.id.historyTimestamp)
        private val itemName: TextView = itemView.findViewById(R.id.historyItemName)
        private val detail: TextView = itemView.findViewById(R.id.historyDetail)

        fun bind(entry: InventoryHistoryEntry) {
            val context = itemView.context
            itemName.text = entry.itemName
            detail.text = entry.detail
            timestamp.text = DateUtils.getRelativeTimeSpanString(
                entry.timestamp, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
            )

            when (HistoryAction.valueOf(entry.action)) {
                HistoryAction.CREATED -> {
                    actionChip.text = context.getString(R.string.history_action_created)
                    actionChip.setChipBackgroundColorResource(R.color.md_theme_secondary_container)
                }
                HistoryAction.UPDATED -> {
                    actionChip.text = context.getString(R.string.history_action_updated)
                    actionChip.setChipBackgroundColorResource(R.color.md_theme_surface_variant)
                }
                HistoryAction.QUANTITY_CHANGED -> {
                    actionChip.text = context.getString(R.string.history_action_quantity_changed)
                    actionChip.setChipBackgroundColorResource(R.color.md_theme_warning_container)
                }
                HistoryAction.DELETED -> {
                    actionChip.text = context.getString(R.string.history_action_deleted)
                    actionChip.setChipBackgroundColorResource(R.color.md_theme_error_container)
                }
            }
        }
    }

    class HistoryDiffCallback : DiffUtil.ItemCallback<InventoryHistoryEntry>() {
        override fun areItemsTheSame(oldItem: InventoryHistoryEntry, newItem: InventoryHistoryEntry) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: InventoryHistoryEntry, newItem: InventoryHistoryEntry) = oldItem == newItem
    }
}
