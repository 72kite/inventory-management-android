package com.example.cs_360assignmen_inv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerUrlValidatorTest {

    @Test
    fun blankInput_isValid_meaningNoServerConfigured() {
        val result = ServerUrlValidator.validate("")
        assertTrue(result is ServerUrlValidator.Result.Valid)
        assertEquals("", (result as ServerUrlValidator.Result.Valid).normalized)
    }

    @Test
    fun whitespaceOnlyInput_isTreatedAsBlank() {
        val result = ServerUrlValidator.validate("   ")
        assertTrue(result is ServerUrlValidator.Result.Valid)
        assertEquals("", (result as ServerUrlValidator.Result.Valid).normalized)
    }

    @Test
    fun httpsUrl_isValid() {
        val result = ServerUrlValidator.validate("https://myserver.example.com")
        assertTrue(result is ServerUrlValidator.Result.Valid)
        assertEquals("https://myserver.example.com", (result as ServerUrlValidator.Result.Valid).normalized)
    }

    @Test
    fun httpUrl_isValid() {
        val result = ServerUrlValidator.validate("http://192.168.1.50:8080")
        assertTrue(result is ServerUrlValidator.Result.Valid)
    }

    @Test
    fun trailingSlash_isStripped() {
        val result = ServerUrlValidator.validate("https://myserver.example.com/")
        assertEquals("https://myserver.example.com", (result as ServerUrlValidator.Result.Valid).normalized)
    }

    @Test
    fun leadingAndTrailingWhitespace_isTrimmed() {
        val result = ServerUrlValidator.validate("  https://myserver.example.com  ")
        assertEquals("https://myserver.example.com", (result as ServerUrlValidator.Result.Valid).normalized)
    }

    @Test
    fun missingScheme_isInvalid() {
        val result = ServerUrlValidator.validate("myserver.example.com")
        assertTrue(result is ServerUrlValidator.Result.Invalid)
    }

    @Test
    fun unsupportedScheme_isInvalid() {
        val result = ServerUrlValidator.validate("ftp://myserver.example.com")
        assertTrue(result is ServerUrlValidator.Result.Invalid)
    }

    @Test
    fun schemeWithNoHost_isInvalid() {
        val result = ServerUrlValidator.validate("https://")
        assertTrue(result is ServerUrlValidator.Result.Invalid)
    }

    @Test
    fun malformedUrl_isInvalid() {
        val result = ServerUrlValidator.validate("https://exa mple.com")
        assertTrue(result is ServerUrlValidator.Result.Invalid)
    }

    @Test
    fun javascriptSchemeInjectionAttempt_isRejected() {
        val result = ServerUrlValidator.validate("javascript:alert(1)")
        assertTrue(result is ServerUrlValidator.Result.Invalid)
    }
}
