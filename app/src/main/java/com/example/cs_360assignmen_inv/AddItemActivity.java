package com.example.cs_360assignmen_inv;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.cs_360assignmen_inv.databinding.ActivityAddItemBinding;

public class AddItemActivity extends AppCompatActivity {

    private ActivityAddItemBinding binding;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddItemBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = new DatabaseHelper(this);

        setupCategorySpinner();
        setupListeners();
    }

    private void setupCategorySpinner() {
        String[] categories = {"Electronics", "Tools", "Furniture", "Office Supplies", "Other"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categories);
        binding.editCategory.setAdapter(adapter);
    }

    private void setupListeners() {
        binding.btnSaveItem.setOnClickListener(v -> saveItem());
        binding.btnCancel.setOnClickListener(v -> finish());
        
        binding.btnScanBarcode.setOnClickListener(v -> {
            Toast.makeText(this, "Barcode Scanner started...", Toast.LENGTH_SHORT).show();
            // In a real app, this would launch the camera/scanner
        });
    }

    private void saveItem() {
        String name = binding.editNewItemName.getText().toString().trim();
        String qtyStr = binding.editNewQuantity.getText().toString().trim();
        String sku = binding.editNewSKU.getText().toString().trim();
        String description = binding.editDescription.getText().toString().trim();
        String category = binding.editCategory.getText().toString().trim();
        
        if (name.isEmpty()) {
            binding.itemNameLayout.setError(getString(R.string.error_empty_field));
            return;
        }
        
        if (qtyStr.isEmpty()) {
            binding.quantityLayout.setError(getString(R.string.error_empty_field));
            return;
        }

        int qty = Integer.parseInt(qtyStr);
        int minStock = 0; // Default or from an optional field

        long id = dbHelper.addItem(name, qty, sku, description, category, minStock, null);
        
        if (id != -1) {
            Toast.makeText(this, R.string.success_item_added, Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, R.string.error_database, Toast.LENGTH_SHORT).show();
        }
    }
}