package com.example.cs_360assignmen_inv

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests [UserViewModel] against a real (in-memory) Room-backed [UserRepository] —
 * instrumented rather than plain-JVM (unlike [InventoryViewModelTest], which uses
 * a JVM-only fake) because [UserRepository] takes a concrete [UserDao] and its
 * [com.example.cs_360assignmen_inv.security.PasswordHasher] dependency needs
 * [android.util.Base64].
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class UserViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var db: InventoryDatabase
    private lateinit var viewModel: UserViewModel

    private val noopUserObserver = Observer<User?> {}
    private val noopBooleanObserver = Observer<Boolean> {}

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, InventoryDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        viewModel = UserViewModel(UserRepository(db.userDao()))

        viewModel.loginResult.observeForever(noopUserObserver)
        viewModel.registrationResult.observeForever(noopBooleanObserver)
        viewModel.usernameTaken.observeForever(noopBooleanObserver)
        viewModel.ssoResult.observeForever(noopUserObserver)
    }

    @After
    fun tearDown() {
        viewModel.loginResult.removeObserver(noopUserObserver)
        viewModel.registrationResult.removeObserver(noopBooleanObserver)
        viewModel.usernameTaken.removeObserver(noopBooleanObserver)
        viewModel.ssoResult.removeObserver(noopUserObserver)
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun register_thenLogin_succeeds() = runTest(testDispatcher) {
        viewModel.register("newuser", "password123")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(true, viewModel.registrationResult.value)

        viewModel.login("newuser", "password123")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.loginResult.value)
        assertEquals("newuser", viewModel.loginResult.value?.username)
    }

    @Test
    fun login_wrongPassword_postsNull() = runTest(testDispatcher) {
        viewModel.register("someone", "correct-pass")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.login("someone", "wrong-pass")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.loginResult.value)
    }

    @Test
    fun register_duplicateUsername_postsUsernameTakenInsteadOfRegistering() = runTest(testDispatcher) {
        viewModel.register("dupuser", "password123")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.register("dupuser", "password456")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(true, viewModel.usernameTaken.value)
    }

    @Test
    fun signInWithGoogle_postsFoundOrCreatedUserAsSsoResult() = runTest(testDispatcher) {
        viewModel.signInWithGoogle("sub-99", "person@example.com", "Person")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("person", viewModel.ssoResult.value?.username)
        assertEquals("google", viewModel.ssoResult.value?.authProvider)
    }

    @Test
    fun signInWithGoogle_secondCallForSameSubject_returnsSameAccount() = runTest(testDispatcher) {
        viewModel.signInWithGoogle("sub-100", "repeat@example.com", "Repeat")
        testDispatcher.scheduler.advanceUntilIdle()
        val firstId = viewModel.ssoResult.value?.id

        viewModel.signInWithGoogle("sub-100", "repeat@example.com", "Repeat")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(firstId, viewModel.ssoResult.value?.id)
    }
}
