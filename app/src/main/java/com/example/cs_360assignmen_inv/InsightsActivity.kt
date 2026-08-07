package com.example.cs_360assignmen_inv

import android.os.Bundle
import android.view.View
import androidx.lifecycle.lifecycleScope
import com.example.cs_360assignmen_inv.databinding.ActivityInsightsBinding
import kotlinx.coroutines.launch

/** Total inventory value broken down by category — see [CategoryValueChartView]. */
class InsightsActivity : SecuredActivity() {

    private lateinit var binding: ActivityInsightsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInsightsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.insightsToolbar.setNavigationOnClickListener { finish() }

        val ownerId = Session.getCurrentUserId(this)
        if (ownerId == Session.NO_USER) return

        lifecycleScope.launch {
            (application as InventoryApplication).inventoryRepository.itemsForOwner(ownerId).collect { items ->
                val byCategory = items
                    .groupBy { it.category?.takeIf { c -> c.isNotBlank() } ?: getString(R.string.category_uncategorized) }
                    .map { (category, categoryItems) ->
                        CategoryValueChartView.Bar(category, categoryItems.sumOf { it.quantity * it.unitPrice })
                    }
                    .filter { it.value > 0.0 }

                binding.categoryValueChart.setData(byCategory)
                val isEmpty = byCategory.isEmpty()
                binding.categoryValueChart.visibility = if (isEmpty) View.GONE else View.VISIBLE
                binding.insightsEmptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
            }
        }
    }
}
