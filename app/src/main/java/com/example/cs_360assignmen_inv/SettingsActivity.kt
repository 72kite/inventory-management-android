package com.example.cs_360assignmen_inv

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.biometric.BiometricManager
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.example.cs_360assignmen_inv.databinding.ActivitySettingsBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SettingsActivity : SecuredActivity() {

    private lateinit var binding: ActivitySettingsBinding

    private val inventoryRepository by lazy {
        (application as InventoryApplication).inventoryRepository
    }

    private val importCsvLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importInventoryFromCsv(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.settingsToolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.settingsToolbar.setNavigationOnClickListener { finish() }

        // Dark Mode Toggle
        val isDarkMode = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES
        binding.switchDarkMode.isChecked = isDarkMode
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        // Low Stock Alert Toggle
        val sharedPrefs = getSharedPreferences("settings", MODE_PRIVATE)
        binding.switchLowStockAlert.isChecked = sharedPrefs.getBoolean("low_stock_alert", true)
        binding.switchLowStockAlert.setOnCheckedChangeListener { _, isChecked ->
            sharedPrefs.edit().putBoolean("low_stock_alert", isChecked).apply()
        }

        // SMS Destination Number
        binding.editSmsNumber.setText(sharedPrefs.getString("sms_destination_number", ""))
        binding.editSmsNumber.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                sharedPrefs.edit().putString("sms_destination_number", s?.toString()?.trim()).apply()
            }
        })

        // Biometric Re-lock Toggle
        binding.switchBiometricLock.isChecked = sharedPrefs.getBoolean("biometric_lock_enabled", false)
        binding.switchBiometricLock.setOnCheckedChangeListener { switchView, isChecked ->
            if (isChecked && !canUseBiometricLock()) {
                switchView.isChecked = false
                Toast.makeText(this, R.string.error_no_biometric_available, Toast.LENGTH_LONG).show()
                return@setOnCheckedChangeListener
            }
            sharedPrefs.edit().putBoolean("biometric_lock_enabled", isChecked).apply()
        }

        binding.btnExportCsv.setOnClickListener {
            exportInventoryToCsv()
        }

        binding.btnImportCsv.setOnClickListener {
            importCsvLauncher.launch(
                arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/csv", "application/vnd.ms-excel", "*/*")
            )
        }
    }

    private fun canUseBiometricLock(): Boolean {
        val result = BiometricManager.from(this).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Snapshots the signed-in user's current inventory, writes it as CSV into
     * app-private cache, and hands it off via a FileProvider share sheet —
     * no storage permission needed since the file never leaves app-private
     * storage until the user picks where to send it.
     */
    private fun exportInventoryToCsv() {
        val ownerId = Session.getCurrentUserId(this)
        if (ownerId == Session.NO_USER) return

        lifecycleScope.launch {
            val items = inventoryRepository.itemsForOwner(ownerId).first()
            if (items.isEmpty()) {
                Toast.makeText(this@SettingsActivity, "No items to export", Toast.LENGTH_SHORT).show()
                return@launch
            }

            try {
                val exportsDir = File(cacheDir, "exports").apply { mkdirs() }
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val csvFile = File(exportsDir, "inventory_export_$timestamp.csv")

                csvFile.bufferedWriter().use { writer ->
                    writer.write("Name,SKU,Quantity,Category,Min Stock Level,Description,Unit Price")
                    writer.newLine()
                    for (item in items) {
                        writer.write(
                            listOf(
                                item.name, item.sku, item.quantity.toString(),
                                item.category.orEmpty(), item.minStockLevel.toString(), item.description.orEmpty(),
                                item.unitPrice.toString()
                            ).joinToString(",") { csvEscape(it) }
                        )
                        writer.newLine()
                    }
                }

                val uri = FileProvider.getUriForFile(this@SettingsActivity, "$packageName.fileprovider", csvFile)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, "Export Inventory CSV"))
            } catch (e: Exception) {
                Timber.e(e, "CSV export failed for ownerId=%d", ownerId)
                Toast.makeText(this@SettingsActivity, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun csvEscape(field: String): String {
        return if (field.any { it == ',' || it == '"' || it == '\n' }) {
            "\"" + field.replace("\"", "\"\"") + "\""
        } else {
            field
        }
    }

    /**
     * One parsed CSV row's outcome, before anything is written to the DB.
     * [imageUrl], if present, is only resolved (downloaded) for rows that
     * survive to the commit step — parsing never hits the network.
     */
    private data class ParsedRow(val item: InventoryItem?, val imageUrl: String?, val displayLine: String)

    /**
     * Parses a CSV (Export writes: Name, SKU, Quantity, Category, Min Stock
     * Level, Description, Unit Price; an optional 8th "Image URL" column is
     * import-only — Export never writes it, since a local imagePath from one
     * device is meaningless on another), skipping a header row if present,
     * and hands the result to a preview dialog — nothing is written to the DB
     * until the user confirms there. A row is flagged (but not written) when
     * a required field is missing or its SKU already exists for this user
     * (checked against the DB *and* earlier rows in the same file).
     */
    private fun importInventoryFromCsv(uri: Uri) {
        val ownerId = Session.getCurrentUserId(this)
        if (ownerId == Session.NO_USER) return

        lifecycleScope.launch {
            try {
                val lines = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readLines() }
                if (lines.isNullOrEmpty()) {
                    Toast.makeText(this@SettingsActivity, R.string.import_csv_empty_file, Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val dataLines = if (lines.first().trim().startsWith("Name,", ignoreCase = true)) {
                    lines.drop(1)
                } else {
                    lines
                }

                val seenSkusInFile = mutableSetOf<String>()
                val parsedRows = mutableListOf<ParsedRow>()

                for ((index, line) in dataLines.withIndex()) {
                    if (line.isBlank()) continue
                    val fields = parseCsvLine(line)
                    val name = fields.getOrNull(0)?.trim().orEmpty()
                    val sku = fields.getOrNull(1)?.trim().orEmpty()
                    val quantity = fields.getOrNull(2)?.trim()?.toIntOrNull()
                    val category = fields.getOrNull(3)?.trim().orEmpty()
                    val minStock = fields.getOrNull(4)?.trim()?.toIntOrNull() ?: 0
                    val description = fields.getOrNull(5)?.trim().orEmpty()
                    val unitPrice = fields.getOrNull(6)?.trim()?.toDoubleOrNull() ?: 0.0
                    val imageUrl = fields.getOrNull(7)?.trim()

                    when {
                        name.isEmpty() || sku.isEmpty() || quantity == null -> {
                            parsedRows.add(ParsedRow(null, null, getString(R.string.import_row_error, index + 1)))
                        }
                        sku in seenSkusInFile || inventoryRepository.getItemBySku(ownerId, sku) != null -> {
                            parsedRows.add(ParsedRow(null, null, getString(R.string.import_row_duplicate, sku)))
                        }
                        else -> {
                            seenSkusInFile.add(sku)
                            val item = InventoryItem(
                                ownerId = ownerId,
                                name = name,
                                sku = sku,
                                quantity = quantity,
                                description = description.ifBlank { null },
                                category = category.ifBlank { null },
                                minStockLevel = minStock,
                                unitPrice = unitPrice
                            )
                            parsedRows.add(ParsedRow(item, imageUrl?.ifBlank { null }, getString(R.string.import_row_ok, name, sku, quantity)))
                        }
                    }
                }

                showImportPreviewDialog(parsedRows)
            } catch (e: Exception) {
                Timber.e(e, "CSV import failed for uri=%s", uri)
                Toast.makeText(this@SettingsActivity, getString(R.string.import_csv_failed, e.message), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showImportPreviewDialog(rows: List<ParsedRow>) {
        val importableRows = rows.filter { it.item != null }
        if (rows.isEmpty()) {
            Toast.makeText(this, R.string.import_csv_empty_file, Toast.LENGTH_SHORT).show()
            return
        }

        val messageView = TextView(this).apply {
            text = rows.joinToString("\n") { it.displayLine }
            setPadding(48, 24, 48, 24)
            textSize = 13f
        }
        val scrollView = android.widget.ScrollView(this).apply { addView(messageView) }

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.import_preview_title, importableRows.size, rows.size))
            .setView(scrollView)
            .setPositiveButton(getString(R.string.import_preview_confirm, importableRows.size)) { _, _ ->
                lifecycleScope.launch {
                    var imagesDownloaded = 0
                    for (row in importableRows) {
                        var item = row.item!!
                        if (!row.imageUrl.isNullOrBlank()) {
                            val imagePath = downloadImageFromUrl(row.imageUrl)
                            if (imagePath != null) {
                                item = item.copy(imagePath = imagePath)
                                imagesDownloaded++
                            }
                        }
                        inventoryRepository.insert(item)
                    }
                    val summary = getString(R.string.import_csv_summary, importableRows.size) +
                        if (imagesDownloaded > 0) getString(R.string.import_csv_summary_images, imagesDownloaded) else ""
                    Toast.makeText(this@SettingsActivity, summary, Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    /** Downloads a direct image URL (from an "Image URL" CSV column) into app-private storage. */
    private suspend fun downloadImageFromUrl(urlString: String): String? = withContext(Dispatchers.IO) {
        try {
            val imagesDir = File(filesDir, "item_images").apply { mkdirs() }
            val destFile = File(imagesDir, "img_${System.currentTimeMillis()}_${(0..9999).random()}.jpg")
            URL(urlString).openStream().use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            Timber.e(e, "Failed to download image from %s", urlString)
            null
        }
    }

    /** Inverse of [csvEscape]: splits one CSV line, honoring quoted fields with embedded commas/quotes. */
    private fun parseCsvLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                inQuotes -> {
                    if (c == '"') {
                        if (i + 1 < line.length && line[i + 1] == '"') {
                            current.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        current.append(c)
                    }
                }
                c == '"' -> inQuotes = true
                c == ',' -> {
                    fields.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        fields.add(current.toString())
        return fields
    }
}