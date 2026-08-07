package com.example.cs_360assignmen_inv

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * Data Access Object for the users table.
 */
@Dao
interface UserDao {
    /**
     * Finds a user by their username.
     * Used during login and to check if a user already exists.
     */
    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): User?

    /**
     * Looks up a user by id. Used to show the signed-in user's name in the
     * nav drawer header without stashing anything beyond the id in [Session].
     */
    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Int): User?

    /**
     * Finds a user by their SSO provider subject id. Used to find-or-create the
     * local account on every Sign-In with Google (see [UserRepository.findOrCreateSsoUser]).
     */
    @Query("SELECT * FROM users WHERE ssoSubject = :ssoSubject LIMIT 1")
    suspend fun getUserBySsoSubject(ssoSubject: String): User?

    /**
     * Inserts a new user into the database.
     * Used during the account creation process.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUser(user: User): Long
}
