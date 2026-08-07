package com.example.cs_360assignmen_inv.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * [PasswordHasher] relies on [android.util.Base64], which isn't available on
 * the plain JVM unit test runner (no Robolectric in this project — see
 * [com.example.cs_360assignmen_inv.InventoryViewModelTest]'s doc comment for
 * why unit tests stay JVM-only elsewhere), so this runs instrumented instead.
 */
@RunWith(AndroidJUnit4::class)
class PasswordHasherTest {

    @Test
    fun hash_isDeterministic_forSameSaltAndPassword() {
        val salt = PasswordHasher.generateSalt()
        assertEquals(PasswordHasher.hash("correct horse battery staple", salt), PasswordHasher.hash("correct horse battery staple", salt))
    }

    @Test
    fun generateSalt_producesUniqueSaltsEachTime() {
        val salts = (1..20).map { PasswordHasher.generateSalt() }
        assertEquals(salts.size, salts.toSet().size)
    }

    @Test
    fun sameSalt_differentPasswords_produceDifferentHashes() {
        val salt = PasswordHasher.generateSalt()
        assertNotEquals(PasswordHasher.hash("password1", salt), PasswordHasher.hash("password2", salt))
    }

    @Test
    fun samePassword_differentSalts_producesDifferentHashes() {
        val salt1 = PasswordHasher.generateSalt()
        val salt2 = PasswordHasher.generateSalt()
        assertNotEquals(PasswordHasher.hash("password", salt1), PasswordHasher.hash("password", salt2))
    }

    @Test
    fun verify_correctPassword_returnsTrue() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hash("s3cr3t!", salt)
        assertTrue(PasswordHasher.verify("s3cr3t!", salt, hash))
    }

    @Test
    fun verify_wrongPassword_returnsFalse() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hash("s3cr3t!", salt)
        assertFalse(PasswordHasher.verify("wrong", salt, hash))
    }

    @Test
    fun verify_isCaseSensitive() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hash("Password1", salt)
        assertFalse(PasswordHasher.verify("password1", salt, hash))
    }

    @Test
    fun verify_handlesUnicodePasswords() {
        val salt = PasswordHasher.generateSalt()
        val password = "pässwörd-日本語-🎉"
        val hash = PasswordHasher.hash(password, salt)
        assertTrue(PasswordHasher.verify(password, salt, hash))
    }

    @Test
    fun verify_emptyPassword_isConsistentButNotEquivalentToAnyPassword() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hash("", salt)
        assertTrue(PasswordHasher.verify("", salt, hash))
        assertFalse(PasswordHasher.verify("a", salt, hash))
    }

    @Test
    fun verify_mismatchedHashLength_returnsFalseRatherThanThrowing() {
        val salt = PasswordHasher.generateSalt()
        assertFalse(PasswordHasher.verify("anything", salt, "short"))
    }
}
