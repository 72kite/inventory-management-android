package com.example.cs_360assignmen_inv

import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises [GoogleSignInHelper]'s local (unverified) JWT payload decoding —
 * runs instrumented because it depends on [android.util.Base64], which isn't
 * available on the plain JVM unit test runner.
 */
@RunWith(AndroidJUnit4::class)
class GoogleSignInHelperTest {

    private val helper = GoogleSignInHelper(InstrumentationRegistry.getInstrumentation().targetContext)

    private fun fakeJwt(payloadJson: String): String {
        fun segment(s: String) = Base64.encodeToString(
            s.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        return "${segment("{\"alg\":\"none\"}")}.${segment(payloadJson)}.${segment("sig")}"
    }

    @Test
    fun decodeJwtPayload_readsStandardOidcClaims() {
        val jwt = fakeJwt("""{"sub":"12345","email":"user@example.com","name":"Test User"}""")

        val claims = helper.decodeJwtPayload(jwt)

        assertEquals("12345", claims.getString("sub"))
        assertEquals("user@example.com", claims.getString("email"))
        assertEquals("Test User", claims.getString("name"))
    }

    @Test
    fun decodeJwtPayload_missingOptionalClaims_areSafelyAbsent() {
        val jwt = fakeJwt("""{"sub":"12345"}""")

        val claims = helper.decodeJwtPayload(jwt)

        assertEquals("12345", claims.getString("sub"))
        assertEquals("", claims.optString("email"))
        assertEquals("", claims.optString("name"))
    }

    @Test
    fun decodeJwtPayload_tokenWithoutThreeSegments_throws() {
        assertThrows(IllegalArgumentException::class.java) {
            helper.decodeJwtPayload("not-a-jwt")
        }
    }

    @Test
    fun isConfigured_reflectsWhetherAClientIdWasBuiltIn() {
        assertEquals(BuildConfig.GOOGLE_OAUTH_WEB_CLIENT_ID.isNotBlank(), helper.isConfigured())
    }
}
