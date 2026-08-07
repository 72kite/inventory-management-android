package com.example.cs_360assignmen_inv

import android.os.Bundle
import android.view.View
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cs_360assignmen_inv.databinding.ActivityHistoryBinding
import kotlinx.coroutines.launch

/** Read-only audit trail — see [InventoryRepository.logHistory] for what gets recorded. */
class HistoryActivity : SecuredActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private val adapter = HistoryAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.historyToolbar.setNavigationOnClickListener { finish() }
        binding.recyclerViewHistory.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewHistory.adapter = adapter

        val ownerId = Session.getCurrentUserId(this)
        if (ownerId == Session.NO_USER) return

        lifecycleScope.launch {
            (application as InventoryApplication).inventoryRepository.historyForOwner(ownerId).collect { entries ->
                adapter.submitList(entries)
                binding.historyEmptyState.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
                binding.recyclerViewHistory.visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
            }
        }
    }
}
