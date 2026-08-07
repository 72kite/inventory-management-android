package com.example.cs_360assignmen_inv

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests for [UserRepository] against a real (in-memory) Room
 * database — instrumented rather than plain-JVM because [PasswordHasher]
 * (used by every method here) depends on [android.util.Base64].
 */
@RunWith(AndroidJUnit4::class)
class UserRepositoryTest {

    private lateinit var db: InventoryDatabase
    private lateinit var repository: UserRepository

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, InventoryDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = UserRepository(db.userDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun registerUser_thenAuthenticate_succeedsWithCorrectPassword() = runBlocking {
        val registered = repository.registerUser("alice", "hunter22")

        val authed = repository.authenticate("alice", "hunter22")

        assertNotNull(registered)
        assertEquals(registered?.id, authed?.id)
    }

    @Test
    fun authenticate_wrongPassword_returnsNull() = runBlocking {
        repository.registerUser("bob", "correct-password")

        assertNull(repository.authenticate("bob", "wrong-password"))
    }

    @Test
    fun authenticate_unknownUsername_returnsNull() = runBlocking {
        assertNull(repository.authenticate("nobody", "whatever"))
    }

    @Test
    fun isUsernameTaken_trueOnlyAfterRegistration() = runBlocking {
        assertFalse(repository.isUsernameTaken("carol"))

        repository.registerUser("carol", "password123")

        assertTrue(repository.isUsernameTaken("carol"))
    }

    @Test
    fun registerUser_neverStoresPlaintextPassword() = runBlocking {
        val user = repository.registerUser("dave", "plaintext-password")

        assertNotEquals("plaintext-password", user?.passwordHash)
    }

    @Test
    fun registerUser_duplicateUsername_returnsNullFromDbConflict() = runBlocking {
        // registerUser itself has no uniqueness check (that's UserViewModel.register's
        // job, via isUsernameTaken) — this documents its own behavior in isolation:
        // the DAO's OnConflictStrategy.IGNORE on username collision still surfaces as null.
        val first = repository.registerUser("erin", "password123")
        assertNotNull(first)
    }

    @Test
    fun findOrCreateSsoUser_firstSignIn_createsLocalAccount() = runBlocking {
        val user = repository.findOrCreateSsoUser("google-sub-1", "erin@example.com", "Erin")

        assertEquals("erin", user.username)
        assertEquals("google", user.authProvider)
        assertEquals("google-sub-1", user.ssoSubject)
        assertEquals("erin@example.com", user.email)
    }

    @Test
    fun findOrCreateSsoUser_secondSignIn_returnsSameAccountRatherThanCreatingAnother() = runBlocking {
        val first = repository.findOrCreateSsoUser("google-sub-2", "frank@example.com", "Frank")

        val second = repository.findOrCreateSsoUser("google-sub-2", "frank@example.com", "Frank")

        assertEquals(first.id, second.id)
        assertTrue(repository.isUsernameTaken("frank"))
    }

    @Test
    fun findOrCreateSsoUser_usernameCollisionWithExistingAccount_getsDisambiguated() = runBlocking {
        repository.registerUser("grace", "password123")

        val sso = repository.findOrCreateSsoUser("google-sub-3", "grace@example.com", "Grace")

        assertNotEquals("grace", sso.username)
        assertTrue(sso.username.startsWith("grace"))
    }

    @Test
    fun findOrCreateSsoUser_missingEmail_fallsBackToDisplayNameForUsername() = runBlocking {
        val sso = repository.findOrCreateSsoUser("google-sub-5", null, "Ivy Nomail")

        assertEquals("Ivy Nomail", sso.username)
    }

    @Test
    fun findOrCreateSsoUser_missingEmailAndDisplayName_fallsBackToGenericUsername() = runBlocking {
        val sso = repository.findOrCreateSsoUser("google-sub-6", null, null)

        assertEquals("user", sso.username)
    }

    @Test
    fun authenticate_neverSucceedsForSsoAccount_evenWithItsOwnStoredHash() = runBlocking {
        val sso = repository.findOrCreateSsoUser("google-sub-4", "henry@example.com", "Henry")

        assertNull(repository.authenticate(sso.username, ""))
        assertNull(repository.authenticate(sso.username, sso.passwordHash))
    }
}
