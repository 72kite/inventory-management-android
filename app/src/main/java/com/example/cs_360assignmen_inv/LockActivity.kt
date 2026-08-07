package com.example.cs_360assignmen_inv

import android.os.Bundle
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.example.cs_360assignmen_inv.databinding.ActivityLockBinding

/**
 * Full-screen biometric challenge shown by [SecuredActivity] on resume after
 * the app was backgrounded. Only [finish]es on a real successful
 * authentication; the back gesture/button backgrounds the whole task instead
 * of dismissing this screen, so it can't be bypassed by just pressing back.
 */
class LockActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLockBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLockBinding.inflate(layoutInflater)
        setContentView(binding.root)

        onBackPressedDispatcher.addCallback(this) {
            moveTaskToBack(true)
        }

        binding.btnUnlock.setOnClickListener { showPrompt() }
        showPrompt()
    }

    private fun showPrompt() {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                finish()
            }
            // onAuthenticationFailed (wrong fingerprint, etc.) and onAuthenticationError
            // (user cancelled, etc.) both just leave this screen up so the user can
            // retry via the Unlock button — never fail open.
        })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_prompt_title))
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()

        prompt.authenticate(promptInfo)
    }
}
