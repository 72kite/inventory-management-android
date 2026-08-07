package com.example.cs_360assignmen_inv

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests for [UserDao] against a real (in-memory) Room database,
 * covering the account-lookup queries plus the v6 `ssoSubject` unique index
 * added for Sign-In with Google (see [InventoryDatabase.MIGRATION_5_6]).
 */
@RunWith(AndroidJUnit4::class)
class UserDaoTest {

    private lateinit var db: InventoryDatabase
    private lateinit var dao: UserDao

    @Before
    fun createDb() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, InventoryDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.userDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun insertAndGetByUsername_returnsInsertedUser() = runBlocking {
        dao.insertUser(User(username = "alice", passwordHash = "h", passwordSalt = "s"))

        val found = dao.getUserByUsername("alice")

        assertNotNull(found)
        assertEquals("local", found?.authProvider)
    }

    @Test
    fun getUserByUsername_unknownUser_returnsNull() = runBlocking {
        assertNull(dao.getUserByUsername("nobody"))
    }

    @Test
    fun insertUser_duplicateUsername_stillInserts_uniquenessIsARepositoryLayerConcern() = runBlocking {
        val id1 = dao.insertUser(User(username = "dup", passwordHash = "h1", passwordSalt = "s1"))
        val id2 = dao.insertUser(User(username = "dup", passwordHash = "h2", passwordSalt = "s2"))

        assertNotEquals(-1L, id1)
        assertNotEquals(-1L, id2)
        assertNotEquals(id1, id2)
    }

    @Test
    fun insertUser_duplicateSsoSubject_isIgnoredByTheUniqueIndex() = runBlocking {
        val id1 = dao.insertUser(
            User(username = "sso1", passwordHash = "h", passwordSalt = "s", authProvider = "google", ssoSubject = "sub-1")
        )
        val id2 = dao.insertUser(
            User(username = "sso2", passwordHash = "h", passwordSalt = "s", authProvider = "google", ssoSubject = "sub-1")
        )

        assertNotEquals(-1L, id1)
        assertEquals(-1L, id2)
    }

    @Test
    fun insertUser_multipleNullSsoSubjects_areAllAllowed() = runBlocking {
        val id1 = dao.insertUser(User(username = "local1", passwordHash = "h", passwordSalt = "s"))
        val id2 = dao.insertUser(User(username = "local2", passwordHash = "h", passwordSalt = "s"))

        assertNotEquals(-1L, id1)
        assertNotEquals(-1L, id2)
    }

    @Test
    fun getUserBySsoSubject_returnsMatchingUser() = runBlocking {
        dao.insertUser(
            User(username = "sso3", passwordHash = "h", passwordSalt = "s", authProvider = "google", ssoSubject = "sub-3", email = "x@example.com")
        )

        val found = dao.getUserBySsoSubject("sub-3")

        assertEquals("sso3", found?.username)
        assertEquals("x@example.com", found?.email)
    }

    @Test
    fun getUserBySsoSubject_unknownSubject_returnsNull() = runBlocking {
        assertNull(dao.getUserBySsoSubject("does-not-exist"))
    }

    @Test
    fun getUserById_returnsCorrectUser() = runBlocking {
        val id = dao.insertUser(User(username = "byid", passwordHash = "h", passwordSalt = "s")).toInt()

        val found = dao.getUserById(id)

        assertEquals("byid", found?.username)
    }
}
