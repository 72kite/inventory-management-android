package com.example.cs_360assignmen_inv

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.example.cs_360assignmen_inv.databinding.ActivityLoginBinding
import com.example.cs_360assignmen_inv.security.ServerConfigStore
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * MainActivity handles the login and account creation logic.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    // Initialize ViewModel using the factory and application repository
    private val userViewModel: UserViewModel by viewModels {
        UserViewModelFactory((application as InventoryApplication).userRepository)
    }

    private val googleSignInHelper by lazy { GoogleSignInHelper(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install Splash Screen
        installSplashScreen()

        super.onCreate(savedInstanceState)

        // Use ViewBinding for easier UI interaction
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupObservers()
        setupListeners()
        setupServerUrlSection()
    }

    /**
     * Sets up LiveData observers for login and registration results.
     */
    private fun setupObservers() {
        userViewModel.loginResult.observe(this) { user ->
            binding.progressBar.visibility = View.GONE
            if (user != null) {
                // Log the id only — never the username/password — even in debug builds.
                Timber.i("Login succeeded for userId=%d", user.id)
                Session.setCurrentUserId(this, user.id)
                Toast.makeText(this, R.string.success_login, Toast.LENGTH_SHORT).show()
                navigateToInventory()
            } else {
                Timber.w("Login failed: invalid credentials")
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

        userViewModel.ssoResult.observe(this) { user ->
            binding.progressBar.visibility = View.GONE
            if (user != null) {
                Timber.i("Google sign-in succeeded for userId=%d", user.id)
                Session.setCurrentUserId(this, user.id)
                Toast.makeText(this, R.string.success_login, Toast.LENGTH_SHORT).show()
                navigateToInventory()
            }
        }
    }

    /**
     * Sets up click listeners for the login and account-related buttons.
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

        binding.btnForgotPassword.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.dialog_forgot_password_title)
                .setMessage(R.string.dialog_forgot_password_message)
                .setPositiveButton(R.string.dialog_ok, null)
                .show()
        }

        binding.btnGoogleSignIn.setOnClickListener {
            onGoogleSignInClicked()
        }
    }

    private fun onGoogleSignInClicked() {
        if (!googleSignInHelper.isConfigured()) {
            AlertDialog.Builder(this)
                .setTitle(R.string.dialog_google_not_configured_title)
                .setMessage(R.string.dialog_google_not_configured_message)
                .setPositiveButton(R.string.dialog_ok, null)
                .show()
            return
        }

        binding.errorMessage.visibility = View.GONE
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            when (val outcome = googleSignInHelper.signIn()) {
                is GoogleSignInHelper.Outcome.Success -> {
                    userViewModel.signInWithGoogle(
                        outcome.account.subject,
                        outcome.account.email,
                        outcome.account.displayName
                    )
                }
                is GoogleSignInHelper.Outcome.Cancelled -> {
                    binding.progressBar.visibility = View.GONE
                }
                is GoogleSignInHelper.Outcome.NotConfigured -> {
                    binding.progressBar.visibility = View.GONE
                }
                is GoogleSignInHelper.Outcome.Failure -> {
                    binding.progressBar.visibility = View.GONE
                    binding.errorMessage.visibility = View.VISIBLE
                    binding.errorMessage.text = getString(R.string.error_sso_failed, outcome.message)
                }
            }
        }
    }

    /**
     * Wires the collapsible "self-hosted server" section: pre-fills and expands
     * it when a URL is already saved, and validates/persists on Save via
     * [ServerConfigStore] (nothing here makes a network call — see its doc comment).
     */
    private fun setupServerUrlSection() {
        val savedUrl = ServerConfigStore.getServerUrl(this)
        if (!savedUrl.isNullOrBlank()) {
            binding.editServerUrl.setText(savedUrl)
            expandServerSection()
        }

        binding.btnToggleServerSection.setOnClickListener {
            if (binding.serverUrlLayout.visibility == View.VISIBLE) {
                collapseServerSection()
            } else {
                expandServerSection()
            }
        }

        binding.btnSaveServerUrl.setOnClickListener {
            val input = binding.editServerUrl.text.toString()
            when (val result = ServerUrlValidator.validate(input)) {
                is ServerUrlValidator.Result.Valid -> {
                    binding.serverUrlLayout.error = null
                    ServerConfigStore.setServerUrl(this, result.normalized)
                    val messageRes = if (result.normalized.isEmpty()) {
                        R.string.toast_server_url_cleared
                    } else {
                        R.string.toast_server_url_saved
                    }
                    Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
                }
                is ServerUrlValidator.Result.Invalid -> {
                    binding.serverUrlLayout.error = result.reason
                }
            }
        }
    }

    private fun expandServerSection() {
        binding.serverUrlLayout.visibility = View.VISIBLE
        binding.btnSaveServerUrl.visibility = View.VISIBLE
    }

    private fun collapseServerSection() {
        binding.serverUrlLayout.visibility = View.GONE
        binding.btnSaveServerUrl.visibility = View.GONE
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
