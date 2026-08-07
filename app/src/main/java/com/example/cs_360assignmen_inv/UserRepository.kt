package com.example.cs_360assignmen_inv

import com.example.cs_360assignmen_inv.security.PasswordHasher

/**
 * Repository to handle user-related database operations.
 */
class UserRepository(private val userDao: UserDao) {

    /**
     * Authenticates a user by checking their username and password against the
     * stored PBKDF2 hash. Returns the matching [User] on success, or null.
     * SSO accounts (`authProvider != "local"`) are never matched here — they have
     * a password hash on record only to satisfy the NOT NULL column, and its value
     * is a random string the user never sees, so this check would always fail for
     * them anyway; the explicit guard makes that intentional rather than incidental.
     */
    suspend fun authenticate(username: String, password: String): User? {
        val user = userDao.getUserByUsername(username) ?: return null
        if (user.authProvider != "local") return null
        return if (PasswordHasher.verify(password, user.passwordSalt, user.passwordHash)) user else null
    }

    /**
     * Checks if a username already exists in the database.
     */
    suspend fun isUsernameTaken(username: String): Boolean {
        return userDao.getUserByUsername(username) != null
    }

    suspend fun getUserById(id: Int): User? {
        return userDao.getUserById(id)
    }

    /**
     * Registers a new user, hashing the password with a freshly generated salt.
     * Returns the created [User] (with its generated id) on success, or null.
     */
    suspend fun registerUser(username: String, password: String): User? {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hash(password, salt)
        val user = User(username = username, passwordHash = hash, passwordSalt = salt)
        val newId = userDao.insertUser(user)
        return if (newId != -1L) user.copy(id = newId.toInt()) else null
    }

    /**
     * Finds the local account for a Google [ssoSubject] (the provider's stable
     * per-account id), creating one on first sign-in. The generated username is
     * derived from [email]/[displayName] and de-duplicated against existing
     * usernames; the account's password hash is a random value the user never
     * sees (see [User]'s doc comment) since [authenticate] refuses SSO accounts.
     */
    suspend fun findOrCreateSsoUser(ssoSubject: String, email: String?, displayName: String?): User {
        userDao.getUserBySsoSubject(ssoSubject)?.let { return it }

        val base = (email?.substringBefore("@") ?: displayName)?.trim()?.ifBlank { null } ?: "user"
        var candidate = base
        var suffix = 1
        while (userDao.getUserByUsername(candidate) != null) {
            candidate = "$base$suffix"
            suffix++
        }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hash(PasswordHasher.generateSalt(), salt)
        val user = User(
            username = candidate,
            passwordHash = hash,
            passwordSalt = salt,
            authProvider = "google",
            ssoSubject = ssoSubject,
            email = email
        )

        val newId = userDao.insertUser(user)
        if (newId != -1L) return user.copy(id = newId.toInt())

        // Lost a race with another insert for the same ssoSubject (unique index
        // conflict) — the row now exists, so look it up instead of failing.
        return userDao.getUserBySsoSubject(ssoSubject)
            ?: error("Failed to create or find SSO user for subject $ssoSubject")
    }
}
