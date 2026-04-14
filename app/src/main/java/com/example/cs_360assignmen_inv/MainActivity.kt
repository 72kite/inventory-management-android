package com.example.cs_360assignmen_inv

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.cs_360assignmen_inv.databinding.ActivityLoginBinding

/**
 * MainActivity handles the login and account creation logic.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    
    // Initialize ViewModel using the factory and application repository
    private val userViewModel: UserViewModel by viewModels {
        UserViewModelFactory((application as InventoryApplication).userRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install Splash Screen
        installSplashScreen()

        super.onCreate(savedInstanceState)
        
        // Use ViewBinding for easier UI interaction
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupObservers()
        setupListeners()
    }

    /**
     * Sets up LiveData observers for login and registration results.
     */
    private fun setupObservers() {
        userViewModel.loginResult.observe(this) { success ->
            binding.progressBar.visibility = View.GONE
            if (success) {
                Toast.makeText(this, R.string.success_login, Toast.LENGTH_SHORT).show()
                navigateToInventory()
            } else {
                binding.errorMessage.visibility = View.VISIBLE
                binding.errorMessage.text = getString(R.string.error_invalid_credentials)
            }
        }

        userViewModel.registrationResult.observe(this) { success ->
            binding.progressBar.visibility = View.GONE
            if (success) {
                Toast.makeText(this, "Account created! You can now login.", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, R.string.error_database, Toast.LENGTH_SHORT).show()
            }
        }

        userViewModel.usernameTaken.observe(this) { taken ->
            if (taken) {
                binding.progressBar.visibility = View.GONE
                binding.errorMessage.visibility = View.VISIBLE
                binding.errorMessage.text = "Username already exists."
            }
        }
    }

    /**
     * Sets up click listeners for the login and create account buttons.
     */
    private fun setupListeners() {
        binding.btnLogin.setOnClickListener {
            val username = binding.editUsername.text.toString().trim()
            val password = binding.editPassword.text.toString().trim()

            if (validateInput(username, password)) {
                binding.errorMessage.visibility = View.GONE
                binding.progressBar.visibility = View.VISIBLE
                userViewModel.login(username, password)
            }
        }

        binding.btnCreateAccount.setOnClickListener {
            val username = binding.editUsername.text.toString().trim()
            val password = binding.editPassword.text.toString().trim()

            if (validateInput(username, password)) {
                if (password.length < 6) {
                    binding.errorMessage.visibility = View.VISIBLE
                    binding.errorMessage.text = getString(R.string.error_password_length)
                    return@setOnClickListener
                }
                binding.errorMessage.visibility = View.GONE
                binding.progressBar.visibility = View.VISIBLE
                userViewModel.register(username, password)
            }
        }
    }

    /**
     * Basic validation for username and password fields.
     */
    private fun validateInput(username: String, password: String): Boolean {
        if (username.isEmpty()) {
            binding.usernameLayout.error = getString(R.string.error_username_required)
            return false
        } else {
            binding.usernameLayout.error = null
        }

        if (password.isEmpty()) {
            binding.passwordLayout.error = getString(R.string.error_password_required)
            return false
        } else {
            binding.passwordLayout.error = null
        }

        return true
    }

    /**
     * Navigates to the Inventory Grid screen upon successful login.
     */
    private fun navigateToInventory() {
        val intent = Intent(this, InventoryGridActivity::class.java)
        startActivity(intent)
        finish() // Close login activity
    }
}
