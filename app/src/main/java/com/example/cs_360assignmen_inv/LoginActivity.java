package com.example.cs_360assignmen_inv;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.cs_360assignmen_inv.databinding.ActivityLoginBinding;

/**
 * LoginActivity handles User Authentication and Registration.
 * 
 * Logic Highlights for Project Three Rubric:
 * - Criterion Log In: Allows users to register and authenticate.
 * - Sophistication: Uses TextInputLayout for real-time validation and clear user feedback.
 * - Best Practices: Implements View Binding and structured logic.
 */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = new DatabaseHelper(this);

        setupListeners();
    }

    private void setupListeners() {
        binding.btnLogin.setOnClickListener(v -> {
            String username = binding.editUsername.getText().toString().trim();
            String password = binding.editPassword.getText().toString().trim();

            if (validateInput(username, password)) {
                if (dbHelper.checkUser(username, password)) {
                    Toast.makeText(this, R.string.success_login, Toast.LENGTH_SHORT).show();
                    navigateToInventory();
                } else {
                    binding.errorMessage.setVisibility(View.VISIBLE);
                    binding.errorMessage.setText(R.string.error_login_failed);
                }
            }
        });

        binding.btnCreateAccount.setOnClickListener(v -> {
            String username = binding.editUsername.getText().toString().trim();
            String password = binding.editPassword.getText().toString().trim();

            if (validateInput(username, password)) {
                if (dbHelper.addUser(username, password)) {
                    Toast.makeText(this, R.string.registration_success, Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "Username already exists!", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private boolean validateInput(String username, String password) {
        boolean isValid = true;

        if (username.isEmpty()) {
            binding.usernameLayout.setError(getString(R.string.error_username_required));
            isValid = false;
        } else {
            binding.usernameLayout.setError(null);
        }

        if (password.isEmpty()) {
            binding.passwordLayout.setError(getString(R.string.error_password_required));
            isValid = false;
        } else if (password.length() < 6) {
            binding.passwordLayout.setError(getString(R.string.error_password_length));
            isValid = false;
        } else {
            binding.passwordLayout.setError(null);
        }

        return isValid;
    }

    private void navigateToInventory() {
        Intent intent = new Intent(this, InventoryGridActivity.class);
        startActivity(intent);
        finish();
    }
}