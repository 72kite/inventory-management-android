package com.example.cs_360assignmen_inv

/**
 * Repository to handle user-related database operations.
 */
class UserRepository(private val userDao: UserDao) {

    /**
     * Authenticates a user by checking their username and password.
     * Returns true if the user exists and the password matches.
     */
    suspend fun authenticate(username: String, password: String): Boolean {
        val user = userDao.getUserByUsername(username)
        return user != null && user.password == password
    }

    /**
     * Checks if a username already exists in the database.
     */
    suspend fun isUsernameTaken(username: String): Boolean {
        return userDao.getUserByUsername(username) != null
    }

    /**
     * Registers a new user.
     * Returns true if the user was successfully created.
     */
    suspend fun registerUser(user: User): Boolean {
        return userDao.insertUser(user) != -1L
    }
}
