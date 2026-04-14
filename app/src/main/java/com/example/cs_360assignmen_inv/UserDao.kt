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
     * Inserts a new user into the database.
     * Used during the account creation process.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUser(user: User): Long
}
