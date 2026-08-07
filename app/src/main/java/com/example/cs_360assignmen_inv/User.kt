package com.example.cs_360assignmen_inv

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity representing a user in the application for authentication.
 * Passwords are never stored in plaintext: [passwordHash] is a PBKDF2WithHmacSHA256
 * digest of the password combined with the per-user [passwordSalt] (see [com.example.cs_360assignmen_inv.security.PasswordHasher]).
 *
 * [authProvider] is `"local"` for username/password accounts or `"google"` for
 * accounts created via Sign-In with Google (see [UserRepository.findOrCreateSsoUser]).
 * SSO accounts still carry a [passwordHash]/[passwordSalt] pair (a random value
 * the user never sees, satisfying the NOT NULL columns) but [UserRepository.authenticate]
 * refuses to log them in by password — only [authProvider] == `"local"` accounts can.
 * [ssoSubject] is the provider's stable per-account identifier (e.g. Google's `sub`
 * claim), unique per non-null value, used to find-or-create the local record on
 * every sign-in without trusting the (mutable) email address as an identity key.
 */
@Entity(tableName = "users", indices = [Index(value = ["ssoSubject"], unique = true)])
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val username: String,
    @ColumnInfo(name = "password") val passwordHash: String,
    val passwordSalt: String,
    val authProvider: String = "local",
    val ssoSubject: String? = null,
    val email: String? = null
)
