package com.example.cs_360assignmen_inv

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.telephony.SmsManager
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import android.widget.PopupMenu
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cs_360assignmen_inv.databinding.ActivityInventoryGridBinding
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * InventoryGridActivity displays the inventory items in a list/grid format.
 * It handles the Read, Delete, and Update (via Intent) operations.
 */
class InventoryGridActivity : SecuredActivity() {

    private lateinit var binding: ActivityInventoryGridBinding
    private lateinit var adapter: InventoryAdapter
    private val SMS_PERMISSION_CODE = 100
    private var checkedSortOptionId = R.id.sort_name

    private val inventoryViewModel: InventoryViewModel by viewModels {
        InventoryViewModelFactory((application as InventoryApplication).inventoryRepository, Session.getCurrentUserId(this))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Session.getCurrentUserId(this) == Session.NO_USER) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        binding = ActivityInventoryGridBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        restoreSortMode()
        setupObservers()
        setupListeners()
        setupSearch()
        setupNavHeader()
        checkSmsPermission()
    }

    /** Sort choice is saved per-device in Settings prefs so it survives app restarts. */
    private fun restoreSortMode() {
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        val mode = try {
            SortMode.valueOf(prefs.getString("sort_mode", SortMode.NAME.name) ?: SortMode.NAME.name)
        } catch (e: IllegalArgumentException) {
            SortMode.NAME
        }
        checkedSortOptionId = when (mode) {
            SortMode.QUANTITY_ASC -> R.id.sort_quantity_asc
            SortMode.QUANTITY_DESC -> R.id.sort_quantity_desc
            SortMode.CATEGORY -> R.id.sort_category
            SortMode.NAME -> R.id.sort_name
        }
        inventoryViewModel.setSortMode(mode)
    }

    private fun setupNavHeader() {
        val usernameView = binding.navigationView.getHeaderView(0)
            .findViewById<android.widget.TextView>(R.id.navHeaderUsername)
        lifecycleScope.launch {
            val user = (application as InventoryApplication).userRepository.getUserById(Session.getCurrentUserId(this@InventoryGridActivity))
            usernameView.text = getString(R.string.nav_header_signed_in_as, user?.username.orEmpty())
        }
    }

    /**
     * Sets up the RecyclerView with the InventoryAdapter.
     */
    private fun setupRecyclerView() {
        adapter = InventoryAdapter(
            onItemClick = { item -> /* Handle item click if needed */ },
            onEditClick = { item -> navigateToEditItem(item.id) },
            onDeleteClick = { item -> deleteWithUndo(item) },
            onIncrementClick = { item -> inventoryViewModel.adjustQuantity(item, +1) },
            onDecrementClick = { item -> inventoryViewModel.adjustQuantity(item, -1) },
            onDuplicateClick = { item -> navigateToDuplicateItem(item) },
            onSelectionChanged = { count -> binding.selectionCountText.text = getString(R.string.selection_count, count) }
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
            val totalValue = items.sumOf { it.quantity * it.unitPrice }
            binding.totalValueValue.text = getString(R.string.currency_format, totalValue)

            // Check for low stock alerts (Trigger for SMS)
            checkLowStockAlerts(items)
        }
    }

    private fun setupListeners() {
        binding.fabAddItem.setOnClickListener {
            val intent = Intent(this, AddItemActivity::class.java)
            startActivity(intent)
        }

        binding.toolbar.setNavigationOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        binding.toolbar.inflateMenu(R.menu.sort_menu)
        binding.toolbar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_sort -> {
                    showSortMenu()
                    true
                }
                R.id.action_scan_restock -> {
                    launchRestockScanner()
                    true
                }
                R.id.action_select_mode -> {
                    setSelectionMode(true)
                    true
                }
                else -> false
            }
        }

        binding.btnCancelSelection.setOnClickListener { setSelectionMode(false) }
        binding.btnBulkDelete.setOnClickListener { confirmBulkDelete() }

        binding.filterChipAll.setOnClickListener { inventoryViewModel.setStockFilter(StockFilter.ALL) }
        binding.filterChipLowStock.setOnClickListener { inventoryViewModel.setStockFilter(StockFilter.LOW_STOCK) }
        binding.filterChipOutOfStock.setOnClickListener { inventoryViewModel.setStockFilter(StockFilter.OUT_OF_STOCK) }

        binding.navigationView.setNavigationItemSelectedListener { menuItem ->
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            when (menuItem.itemId) {
                R.id.nav_inventory -> true // Already here.
                R.id.nav_history -> {
                    startActivity(Intent(this, HistoryActivity::class.java))
                    true
                }
                R.id.nav_insights -> {
                    startActivity(Intent(this, InsightsActivity::class.java))
                    true
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    true
                }
                R.id.nav_logout -> {
                    confirmLogout()
                    true
                }
                else -> false
            }
        }
    }

    /** Swaps the toolbar and the bulk action bar — they occupy the same slot in appBarLayout. */
    private fun setSelectionMode(enabled: Boolean) {
        adapter.setSelectionMode(enabled)
        binding.toolbar.visibility = if (enabled) View.GONE else View.VISIBLE
        binding.bulkActionBar.visibility = if (enabled) View.VISIBLE else View.GONE
    }

    private fun confirmBulkDelete() {
        val selected = adapter.getSelectedItems()
        if (selected.isEmpty()) return

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.bulk_delete_confirm_title, selected.size))
            .setMessage(R.string.bulk_delete_confirm_message)
            .setPositiveButton(R.string.dialog_yes) { _, _ ->
                selected.forEach { inventoryViewModel.delete(it) }
                Toast.makeText(this, getString(R.string.bulk_delete_success, selected.size), Toast.LENGTH_SHORT).show()
                setSelectionMode(false)
            }
            .setNegativeButton(R.string.dialog_no, null)
            .show()
    }

    private fun launchRestockScanner() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(BarcodeFormats.INVENTORY.first(), *BarcodeFormats.INVENTORY.drop(1).toIntArray())
            .build()
        GmsBarcodeScanning.getClient(this, options).startScan()
            .addOnSuccessListener { barcode -> barcode.rawValue?.let { handleRestockScan(it) } }
            .addOnFailureListener { e ->
                Timber.e(e, "Restock scan failed")
                Toast.makeText(this, R.string.error_scanner_unavailable, Toast.LENGTH_LONG).show()
            }
    }

    /**
     * Looks the scanned code up by SKU. A match opens a quick quantity-update
     * dialog right here (no navigation); no match hands off to Add Item with
     * the SKU pre-filled so the user doesn't have to retype it.
     */
    private fun handleRestockScan(code: String) {
        lifecycleScope.launch {
            val item = inventoryViewModel.findBySku(code)
            if (item != null) {
                showQuantityUpdateDialog(item)
            } else {
                Toast.makeText(this@InventoryGridActivity, getString(R.string.scan_restock_not_found, code), Toast.LENGTH_LONG).show()
                val intent = Intent(this@InventoryGridActivity, AddItemActivity::class.java)
                intent.putExtra("PREFILL_SKU", code)
                startActivity(intent)
            }
        }
    }

    private fun showQuantityUpdateDialog(item: InventoryItem) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(item.quantity.toString())
            setSelection(text.length)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.scan_restock_dialog_title)
            .setMessage(item.name)
            .setView(input)
            .setPositiveButton(R.string.scan_restock_update) { _, _ ->
                val newQuantity = input.text.toString().toIntOrNull()
                if (newQuantity != null) {
                    inventoryViewModel.update(item.copy(quantity = newQuantity))
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showSortMenu() {
        val anchor = binding.toolbar.findViewById<View>(R.id.action_sort) ?: binding.toolbar
        val popup = PopupMenu(this, anchor)
        popup.menuInflater.inflate(R.menu.sort_options_menu, popup.menu)
        popup.menu.findItem(checkedSortOptionId)?.isChecked = true

        popup.setOnMenuItemClickListener { item ->
            checkedSortOptionId = item.itemId
            val mode = when (item.itemId) {
                R.id.sort_quantity_asc -> SortMode.QUANTITY_ASC
                R.id.sort_quantity_desc -> SortMode.QUANTITY_DESC
                R.id.sort_category -> SortMode.CATEGORY
                else -> SortMode.NAME
            }
            inventoryViewModel.setSortMode(mode)
            getSharedPreferences("settings", MODE_PRIVATE).edit().putString("sort_mode", mode.name).apply()
            true
        }
        popup.show()
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_logout_title)
            .setMessage(R.string.dialog_logout_message)
            .setPositiveButton(R.string.btn_logout) { _, _ ->
                Session.clear(this)
                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .setNegativeButton(R.string.dialog_no, null)
            .show()
    }

    /**
     * Wires the search box to the ViewModel's Trie-backed prefix search.
     * Results come back through [InventoryViewModel.searchResults] and are
     * pushed straight into the adapter.
     */
    private fun setupSearch() {
        binding.searchLayout.visibility = View.VISIBLE

        inventoryViewModel.searchResults.observe(this) { results ->
            adapter.submitList(results)
        }

        binding.searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                inventoryViewModel.search(s?.toString().orEmpty())
            }
        })
    }

    /**
     * Deletes immediately rather than confirming first, and offers a Snackbar
     * Undo instead — non-blocking, and just as safe since re-inserting the
     * same [InventoryItem] (id included) restores it exactly as it was.
     */
    private fun deleteWithUndo(item: InventoryItem) {
        inventoryViewModel.delete(item)
        Snackbar.make(binding.root, getString(R.string.success_item_deleted), Snackbar.LENGTH_LONG)
            .setAnchorView(binding.fabAddItem)
            .setAction(R.string.action_undo) {
                inventoryViewModel.insert(item)
            }
            .show()
    }

    private fun navigateToEditItem(itemId: Int) {
        val intent = Intent(this, AddItemActivity::class.java)
        intent.putExtra("ITEM_ID", itemId)
        startActivity(intent)
    }

    /** Long-pressing a row jumps to Add Item pre-filled from that item (see [AddItemActivity.prefillFromDuplicate]). */
    private fun navigateToDuplicateItem(item: InventoryItem) {
        Toast.makeText(this, getString(R.string.duplicating_item_toast, item.name), Toast.LENGTH_SHORT).show()
        val intent = Intent(this, AddItemActivity::class.java)
        intent.putExtra("DUPLICATE_FROM_ID", item.id)
        startActivity(intent)
    }

    /**
     * Logic for checking low stock and sending SMS notifications if permission is granted.
     */
    private fun checkLowStockAlerts(items: List<InventoryItem>) {
        val alertsEnabled = getSharedPreferences("settings", MODE_PRIVATE).getBoolean("low_stock_alert", true)
        if (!alertsEnabled) return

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
            val message = getString(R.string.notification_low_stock, item.name, item.quantity)
            val destinationNumber = getSharedPreferences("settings", MODE_PRIVATE)
                .getString("sms_destination_number", null)

            if (destinationNumber.isNullOrBlank()) {
                // No number configured in Settings yet — preview what would be sent
                // instead of silently doing nothing.
                Toast.makeText(this, "SMS Alert (no number set): $message", Toast.LENGTH_LONG).show()
                return
            }

            val smsManager = ContextCompat.getSystemService(this, SmsManager::class.java)
            smsManager?.sendTextMessage(destinationNumber, null, message, null, null)
            Toast.makeText(this, "SMS Alert sent: $message", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Timber.e(e, "Failed to send low-stock SMS alert for item id=%d", item.id)
            Toast.makeText(this, "Failed to send SMS alert: ${e.message}", Toast.LENGTH_LONG).show()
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
