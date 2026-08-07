package com.example.cs_360assignmen_inv

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import timber.log.Timber

/**
 * Base class for screens that only make sense once a user is signed in
 * ([InventoryGridActivity], [AddItemActivity], [SettingsActivity]). On
 * resume, if the app was backgrounded since the last check and the user has
 * opted into biometric re-lock in Settings, it hands off to [LockActivity]
 * before letting the screen's own content be interacted with.
 *
 * [LockActivity] itself extends plain [AppCompatActivity], not this class,
 * so it can never re-trigger itself.
 */
abstract class SecuredActivity : AppCompatActivity() {

    override fun onResume() {
        super.onResume()

        if (!AppLock.pendingUnlock) return
        if (Session.getCurrentUserId(this) == Session.NO_USER) return

        val biometricEnabled = getSharedPreferences("settings", MODE_PRIVATE)
            .getBoolean("biometric_lock_enabled", false)
        if (!biometricEnabled) return

        val canAuthenticate = BiometricManager.from(this).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) return

        // Consumed here so only the first Activity to resume after
        // backgrounding triggers a prompt, not every Activity in the stack.
        AppLock.pendingUnlock = false
        Timber.i("Biometric re-lock triggered on resume of %s", this::class.simpleName)
        startActivity(Intent(this, LockActivity::class.java))
    }
}
