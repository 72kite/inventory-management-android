package com.example.cs_360assignmen_inv

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.cs_360assignmen_inv.databinding.ActivityAddItemBinding
import kotlinx.coroutines.launch

/**
 * AddItemActivity handles the Create and Update operations for inventory items.
 * It provides a form for users to enter item details and persists them to the Room database.
 */
class AddItemActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddItemBinding
    private var itemId: Int = -1

    // Initialize ViewModel using the factory and application repository
    private val inventoryViewModel: InventoryViewModel by viewModels {
        InventoryViewModelFactory((application as InventoryApplication).inventoryRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Check if we are editing an existing item by checking for an ID in the intent
        itemId = intent.getIntExtra("ITEM_ID", -1)
        if (itemId != -1) {
            setupEditMode()
        }

        setupListeners()
    }

    /**
     * Pre-fills the form with existing item data for editing.
     * Uses a coroutine to fetch the item from the database by ID.
     */
    private fun setupEditMode() {
        // Change button text to indicate update instead of save
        binding.btnSaveItem.text = getString(R.string.btn_edit)
        
        lifecycleScope.launch {
            val item = inventoryViewModel.getItemById(itemId)
            item?.let {
                binding.editNewItemName.setText(it.name)
                binding.editNewSKU.setText(it.sku)
                binding.editNewQuantity.setText(it.quantity.toString())
                binding.editDescription.setText(it.description)
                binding.editCategory.setText(it.category)
                binding.editMinStock.setText(it.minStockLevel.toString())
                binding.switchSmsNotifications.isChecked = it.smsNotificationsEnabled
            }
        }
    }

    /**
     * Sets up click listeners for the save and cancel buttons.
     */
    private fun setupListeners() {
        binding.btnSaveItem.setOnClickListener {
            saveItem()
        }

        binding.btnCancel.setOnClickListener {
            finish() // Return to previous screen without saving
        }
    }

    /**
     * Validates input fields and saves the item (either Insert or Update).
     * If itemId is -1, it performs an Insert. Otherwise, it performs an Update.
     */
    private fun saveItem() {
        val name = binding.editNewItemName.text.toString().trim()
        val sku = binding.editNewSKU.text.toString().trim()
        val quantityStr = binding.editNewQuantity.text.toString().trim()
        val minStockStr = binding.editMinStock.text.toString().trim()
        val description = binding.editDescription.text.toString().trim()
        val category = binding.editCategory.text.toString().trim()
        val smsEnabled = binding.switchSmsNotifications.isChecked

        // Basic validation for required fields
        if (name.isEmpty() || sku.isEmpty() || quantityStr.isEmpty()) {
            binding.errorCard.visibility = View.VISIBLE
            binding.errorMessage.text = getString(R.string.error_please_fix)
            return
        }

        val quantity = quantityStr.toIntOrNull() ?: 0
        val minStock = minStockStr.toIntOrNull() ?: 0

        // Create the InventoryItem object
        val item = InventoryItem(
            id = if (itemId != -1) itemId else 0,
            name = name,
            sku = sku,
            quantity = quantity,
            description = description,
            category = category,
            minStockLevel = minStock,
            smsNotificationsEnabled = smsEnabled
        )

        // Perform database operation via ViewModel
        if (itemId == -1) {
            inventoryViewModel.insert(item)
            Toast.makeText(this, R.string.success_item_added, Toast.LENGTH_SHORT).show()
        } else {
            inventoryViewModel.update(item)
            Toast.makeText(this, R.string.success_item_updated, Toast.LENGTH_SHORT).show()
        }

        finish() // Return to the inventory grid
    }
}
