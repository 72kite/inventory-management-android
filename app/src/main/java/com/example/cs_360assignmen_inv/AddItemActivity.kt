package com.example.cs_360assignmen_inv

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.cs_360assignmen_inv.databinding.ActivityAddItemBinding
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File

/**
 * AddItemActivity handles the Create and Update operations for inventory items.
 * It provides a form for users to enter item details and persists them to the Room database.
 */
class AddItemActivity : SecuredActivity() {

    private lateinit var binding: ActivityAddItemBinding
    private var itemId: Int = -1

    // Path (in app-private storage) of the photo attached to this item, if any.
    // Set either by loading an existing item's imagePath or by copyImageToInternalStorage().
    private var currentImagePath: String? = null

    // Initialize ViewModel using the factory and application repository
    private val inventoryViewModel: InventoryViewModel by viewModels {
        InventoryViewModelFactory((application as InventoryApplication).inventoryRepository, Session.getCurrentUserId(this))
    }

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val savedPath = copyImageToInternalStorage(uri)
            if (savedPath != null) {
                currentImagePath = savedPath
                ImageUtils.loadInto(binding.imageItemPhoto, savedPath)
            } else {
                Toast.makeText(this, R.string.error_image_load_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Session.getCurrentUserId(this) == Session.NO_USER) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        binding = ActivityAddItemBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupCategoryDropdown()
        ImageUtils.loadInto(binding.imageItemPhoto, currentImagePath)

        // Check if we are editing an existing item by checking for an ID in the intent
        itemId = intent.getIntExtra("ITEM_ID", -1)
        val duplicateFromId = intent.getIntExtra("DUPLICATE_FROM_ID", -1)
        val prefillSku = intent.getStringExtra("PREFILL_SKU")
        if (itemId != -1) {
            setupEditMode()
        } else if (duplicateFromId != -1) {
            prefillFromDuplicate(duplicateFromId)
        } else if (!prefillSku.isNullOrBlank()) {
            // Reached from the grid's "scan to restock" when the scanned code
            // didn't match an existing item — save the user re-typing it.
            binding.editNewSKU.setText(prefillSku)
        }

        setupListeners()
    }

    /**
     * Prefills the form from an existing item for a "duplicate" action, but
     * leaves [itemId] at -1 (so Save inserts a new row) and leaves SKU blank,
     * since SKUs must be unique and copying it verbatim would just trip the
     * duplicate-SKU check in [saveItem].
     */
    private fun prefillFromDuplicate(sourceId: Int) {
        lifecycleScope.launch {
            val item = inventoryViewModel.getItemById(sourceId)
            item?.let {
                binding.editNewItemName.setText(getString(R.string.duplicate_name_suffix, it.name))
                binding.editNewQuantity.setText(it.quantity.toString())
                binding.editDescription.setText(it.description)
                binding.editCategory.setText(it.category.orEmpty(), false)
                binding.editMinStock.setText(it.minStockLevel.toString())
                binding.editUnitPrice.setText(if (it.unitPrice > 0.0) it.unitPrice.toString() else "")
                binding.switchSmsNotifications.isChecked = it.smsNotificationsEnabled

                currentImagePath = it.imagePath
                ImageUtils.loadInto(binding.imageItemPhoto, it.imagePath)
            }
        }
    }

    /**
     * Populates the category field with an extensive predefined list while still
     * allowing free-text entry for anything not on the list (matches the field's
     * "Select or create a category" helper text).
     */
    private fun setupCategoryDropdown() {
        val categories = resources.getStringArray(R.array.inventory_categories)
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories)
        binding.editCategory.setAdapter(adapter)
        binding.editCategory.threshold = 0
        binding.editCategory.setOnClickListener { binding.editCategory.showDropDown() }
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
                binding.editCategory.setText(it.category.orEmpty(), false)
                binding.editMinStock.setText(it.minStockLevel.toString())
                binding.editUnitPrice.setText(if (it.unitPrice > 0.0) it.unitPrice.toString() else "")
                binding.switchSmsNotifications.isChecked = it.smsNotificationsEnabled

                currentImagePath = it.imagePath
                ImageUtils.loadInto(binding.imageItemPhoto, it.imagePath)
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

        binding.btnScanBarcode.setOnClickListener {
            launchBarcodeScanner()
        }

        binding.btnAddPhoto.setOnClickListener {
            pickImageLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        binding.btnSearchImage.setOnClickListener {
            searchImageOnGoogle()
        }
    }

    private fun launchBarcodeScanner() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(BarcodeFormats.INVENTORY.first(), *BarcodeFormats.INVENTORY.drop(1).toIntArray())
            .build()
        GmsBarcodeScanning.getClient(this, options).startScan()
            .addOnSuccessListener { barcode -> barcode.rawValue?.let { binding.editNewSKU.setText(it) } }
            .addOnFailureListener { e ->
                Timber.e(e, "Barcode scan failed")
                Toast.makeText(this, R.string.error_scanner_unavailable, Toast.LENGTH_LONG).show()
            }
    }

    /**
     * Opens a Google Images search for the current item name in the browser.
     * There's no programmatic "fetch" here on purpose: pulling images directly
     * from Google Images requires a paid Custom Search API key this project
     * doesn't have, and scraping the results page would violate Google's ToS.
     * The user picks whatever image they find via the actual photo picker.
     */
    private fun searchImageOnGoogle() {
        val query = binding.editNewItemName.text.toString().trim()
        if (query.isEmpty()) {
            Toast.makeText(this, R.string.error_enter_name_for_search, Toast.LENGTH_SHORT).show()
            return
        }
        val url = "https://www.google.com/search?tbm=isch&q=" + Uri.encode(query)
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    /**
     * Copies the picked image into app-private storage so it survives after
     * the picker's content:// URI permission grant expires, and returns the
     * resulting file's absolute path (or null if the copy failed).
     */
    private fun copyImageToInternalStorage(sourceUri: Uri): String? {
        return try {
            val imagesDir = File(filesDir, "item_images").apply { mkdirs() }
            val destFile = File(imagesDir, "img_${System.currentTimeMillis()}.jpg")
            contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            destFile.absolutePath
        } catch (e: Exception) {
            Timber.e(e, "Failed to copy picked image %s into app-private storage", sourceUri)
            null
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
        val unitPriceStr = binding.editUnitPrice.text.toString().trim()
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
        val unitPrice = unitPriceStr.toDoubleOrNull() ?: 0.0

        lifecycleScope.launch {
            // A different item (not this one, when editing) already using this
            // SKU is rejected rather than silently allowed to collide.
            val existing = inventoryViewModel.findBySku(sku)
            if (existing != null && existing.id != itemId) {
                binding.errorCard.visibility = View.VISIBLE
                binding.errorMessage.text = getString(R.string.error_item_exists)
                return@launch
            }
            binding.errorCard.visibility = View.GONE

            // Create the InventoryItem object. ownerId is set here from the active
            // session for clarity, and is re-asserted by InventoryViewModel before
            // the write so a stale/tampered value can never persist.
            val item = InventoryItem(
                id = if (itemId != -1) itemId else 0,
                ownerId = Session.getCurrentUserId(this@AddItemActivity),
                name = name,
                sku = sku,
                quantity = quantity,
                description = description,
                category = category,
                minStockLevel = minStock,
                smsNotificationsEnabled = smsEnabled,
                imagePath = currentImagePath,
                unitPrice = unitPrice
            )

            // Perform database operation via ViewModel
            if (itemId == -1) {
                inventoryViewModel.insert(item)
                Toast.makeText(this@AddItemActivity, R.string.success_item_added, Toast.LENGTH_SHORT).show()
            } else {
                inventoryViewModel.update(item)
                Toast.makeText(this@AddItemActivity, R.string.success_item_updated, Toast.LENGTH_SHORT).show()
            }

            finish() // Return to the inventory grid
        }
    }
}
