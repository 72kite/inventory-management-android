package com.example.cs_360assignmen_inv

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a user in the application for authentication.
 */
@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val username: String,
    val password: String // In a real app, this should be hashed
)
