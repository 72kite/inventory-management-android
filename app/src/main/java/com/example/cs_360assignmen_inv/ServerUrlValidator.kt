package com.example.cs_360assignmen_inv

import java.net.URI
import java.net.URISyntaxException

/**
 * Validates a self-hosted backend URL entered on the login screen. Kept as a
 * pure function (no Android dependency) so it can run under plain JUnit.
 */
object ServerUrlValidator {

    sealed class Result {
        data class Valid(val normalized: String) : Result()
        data class Invalid(val reason: String) : Result()
    }

    /**
     * Validates [input]. An empty/blank string is treated as "no server
     * configured" (valid) since a self-hosted backend is optional — the app
     * falls back to the local encrypted database.
     */
    fun validate(input: String): Result {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Result.Valid("")

        val uri = try {
            URI(trimmed)
        } catch (e: URISyntaxException) {
            return Result.Invalid("That doesn't look like a valid URL")
        }

        if (uri.scheme?.lowercase() !in setOf("http", "https")) {
            return Result.Invalid("URL must start with http:// or https://")
        }
        if (uri.host.isNullOrBlank()) {
            return Result.Invalid("URL must include a host, e.g. https://myserver.example.com")
        }

        return Result.Valid(trimmed.trimEnd('/'))
    }
}
