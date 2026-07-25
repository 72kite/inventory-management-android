package com.example.cs_360assignmen_inv

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.cs_360assignmen_inv.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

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

        binding.btnExportCsv.setOnClickListener {
            // Placeholder for CSV Export logic
            android.widget.Toast.makeText(this, "Exporting to CSV...", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}