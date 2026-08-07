package com.example.cs_360assignmen_inv

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.cs_360assignmen_inv.security.DatabasePassphraseProvider
import timber.log.Timber

/**
 * Custom Application class to provide a single instance of the database and repositories.
 */
class InventoryApplication : Application() {

    // Lazy initialization of database; the SQLCipher passphrase is generated/retrieved
    // per-device via the Keystore-backed DatabasePassphraseProvider, never hardcoded.
    val database: InventoryDatabase by lazy {
        InventoryDatabase.getDatabase(this, DatabasePassphraseProvider.getOrCreatePassphrase(this))
    }

    // Lazy initialization of repositories
    val inventoryRepository: InventoryRepository by lazy {
        InventoryRepository(database.inventoryDao(), database.historyDao())
    }

    val userRepository: UserRepository by lazy {
        UserRepository(database.userDao())
    }

    override fun onCreate() {
        super.onCreate()

        // Checked via the runtime debuggable flag (not BuildConfig.DEBUG) since
        // this module doesn't otherwise need buildFeatures.buildConfig enabled.
        // Never verbose-logs in a release build — Timber has no planted tree,
        // so every Timber.* call becomes a silent no-op instead.
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            Timber.plant(Timber.DebugTree())
        }

        // Whole-app (not per-Activity) background detection for the optional
        // biometric re-lock — see AppLock and SecuredActivity.
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                AppLock.pendingUnlock = true
            }
        })
    }
}
