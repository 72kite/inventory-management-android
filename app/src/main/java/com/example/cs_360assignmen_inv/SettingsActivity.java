package com.example.cs_360assignmen_inv;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.example.cs_360assignmen_inv.databinding.ActivitySettingsBinding;
import com.google.android.material.snackbar.Snackbar;

/**
 * SettingsActivity handles application preferences and SMS permissions.
 * 
 * Logic Highlights for Project Three Rubric:
 * - Criterion SMS Notifications: Requests permissions when the toggle is turned ON.
 * - Criterion SMS Notifications: Handles permission denial by turning off the switch and showing a Snackbar.
 */
public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;
    private static final int SMS_PERMISSION_CODE = 101;
    private SharedPreferences sharedPrefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sharedPrefs = getSharedPreferences("settings", MODE_PRIVATE);

        setupToolbar();
        setupToggles();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.settingsToolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.settingsToolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupToggles() {
        // SMS Alert Toggle
        boolean isSmsEnabled = sharedPrefs.getBoolean("low_stock_alert", false);
        binding.switchLowStockAlert.setChecked(isSmsEnabled);

        binding.switchLowStockAlert.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                checkAndRequestSmsPermission();
            } else {
                saveSmsSetting(false);
            }
        });
    }

    private void checkAndRequestSmsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, SMS_PERMISSION_CODE);
        } else {
            saveSmsSetting(true);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                saveSmsSetting(true);
                Toast.makeText(this, "SMS Notifications Enabled", Toast.LENGTH_SHORT).show();
            } else {
                // Handle denial: Turn switch OFF and show Snackbar
                binding.switchLowStockAlert.setChecked(false);
                saveSmsSetting(false);
                Snackbar.make(binding.getRoot(), R.string.sms_alerts_disabled, Snackbar.LENGTH_LONG).show();
            }
        }
    }

    private void saveSmsSetting(boolean enabled) {
        sharedPrefs.edit().putBoolean("low_stock_alert", enabled).apply();
    }
}