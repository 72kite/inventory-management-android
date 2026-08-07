package com.example.cs_360assignmen_inv.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Persists the optional self-hosted backend URL entered on the login screen.
 * Stored the same way as [DatabasePassphraseProvider]'s passphrase — inside
 * [EncryptedSharedPreferences] backed by an Android Keystore master key —
 * since a self-hosted server address is still meaningful data about the
 * user's environment even though it isn't a credential itself.
 *
 * No network client reads this yet: the app remains fully local-first, and
 * this is the persistence layer a future sync client would build on.
 */
object ServerConfigStore {
    private const val PREFS_FILE_NAME = "secure_server_prefs"
    private const val KEY_SERVER_URL = "server_base_url"

    fun getServerUrl(context: Context): String? {
        return encryptedPrefs(context).getString(KEY_SERVER_URL, null)?.takeIf { it.isNotBlank() }
    }

    fun setServerUrl(context: Context, url: String?) {
        val prefs = encryptedPrefs(context)
        if (url.isNullOrBlank()) {
            prefs.edit().remove(KEY_SERVER_URL).apply()
        } else {
            prefs.edit().putString(KEY_SERVER_URL, url).apply()
        }
    }

    private fun encryptedPrefs(context: Context): android.content.SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            context,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
}
