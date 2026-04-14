package com.example.cs_360assignmen_inv

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.telephony.SmsManager
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cs_360assignmen_inv.databinding.ActivityInventoryGridBinding

/**
 * InventoryGridActivity displays the inventory items in a list/grid format.
 * It handles the Read, Delete, and Update (via Intent) operations.
 */
class InventoryGridActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInventoryGridBinding
    private lateinit var adapter: InventoryAdapter
    private val SMS_PERMISSION_CODE = 100

    private val inventoryViewModel: InventoryViewModel by viewModels {
        InventoryViewModelFactory((application as InventoryApplication).inventoryRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInventoryGridBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupObservers()
        setupListeners()
        checkSmsPermission()
    }

    /**
     * Sets up the RecyclerView with the InventoryAdapter.
     */
    private fun setupRecyclerView() {
        adapter = InventoryAdapter(
            onItemClick = { item -> /* Handle item click if needed */ },
            onEditClick = { item -> navigateToEditItem(item.id) },
            onDeleteClick = { item -> showDeleteConfirmation(item) }
        )
        binding.recyclerViewInventory.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewInventory.adapter = adapter
    }

    /**
     * Observes the LiveData from ViewModel to update the UI.
     */
    private fun setupObservers() {
        inventoryViewModel.allItems.observe(this) { items ->
            adapter.submitList(items)
            
            // Toggle empty state visibility
            if (items.isEmpty()) {
                binding.emptyStateContainer.visibility = View.VISIBLE
                binding.recyclerViewInventory.visibility = View.GONE
            } else {
                binding.emptyStateContainer.visibility = View.GONE
                binding.recyclerViewInventory.visibility = View.VISIBLE
            }

            // Update stats
            binding.totalItemsValue.text = items.size.toString()
            binding.totalQuantityValue.text = items.sumOf { it.quantity }.toString()

            // Check for low stock alerts (Trigger for SMS)
            checkLowStockAlerts(items)
        }
    }

    private fun setupListeners() {
        binding.fabAddItem.setOnClickListener {
            val intent = Intent(this, AddItemActivity::class.java)
            startActivity(intent)
        }
    }

    /**
     * Shows a confirmation dialog before deleting an item.
     */
    private fun showDeleteConfirmation(item: InventoryItem) {
        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_confirm_delete)
            .setMessage("Are you sure you want to delete ${item.name}?")
            .setPositiveButton(R.string.dialog_yes) { _, _ ->
                inventoryViewModel.delete(item)
                Toast.makeText(this, R.string.success_item_deleted, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.dialog_no, null)
            .show()
    }

    private fun navigateToEditItem(itemId: Int) {
        val intent = Intent(this, AddItemActivity::class.java)
        intent.putExtra("ITEM_ID", itemId)
        startActivity(intent)
    }

    /**
     * Logic for checking low stock and sending SMS notifications if permission is granted.
     */
    private fun checkLowStockAlerts(items: List<InventoryItem>) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
            for (item in items) {
                if (item.quantity <= item.minStockLevel && item.smsNotificationsEnabled) {
                    sendSmsAlert(item)
                }
            }
        }
    }

    private fun sendSmsAlert(item: InventoryItem) {
        try {
            val smsManager = ContextCompat.getSystemService(this, SmsManager::class.java)
            val message = getString(R.string.notification_low_stock, item.name, item.quantity)
            // In a real app, you'd have a destination phone number
            // smsManager?.sendTextMessage("5551234", null, message, null, null)
            // For project purposes, we show a toast to indicate the system would have sent an SMS
            Toast.makeText(this, "SMS Alert: $message", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // --- Permission Handling ---

    private fun checkSmsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.SEND_SMS)) {
                showPermissionRationaleDialog()
            } else {
                requestSmsPermission()
            }
        }
    }

    private fun showPermissionRationaleDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.permission_sms_title)
            .setMessage(R.string.permission_sms_message)
            .setPositiveButton(R.string.permission_grant) { _, _ -> requestSmsPermission() }
            .setNegativeButton(R.string.permission_deny) { dialog, _ ->
                dialog.dismiss()
                Toast.makeText(this, "SMS notifications will be disabled", Toast.LENGTH_LONG).show()
            }
            .show()
    }

    private fun requestSmsPermission() {
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.SEND_SMS), SMS_PERMISSION_CODE)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "SMS Permission Granted", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "SMS Permission Denied. Features will be limited.", Toast.LENGTH_LONG).show()
            }
        }
    }
}
