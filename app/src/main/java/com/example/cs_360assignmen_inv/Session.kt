package com.example.cs_360assignmen_inv

import android.content.Context

/**
 * Tracks which authenticated user the current process is acting as, so
 * inventory queries can be scoped to that user's own rows instead of a
 * fixed/shared id.
 */
object Session {
    const val NO_USER = -1

    private const val PREFS_NAME = "session_prefs"
    private const val KEY_USER_ID = "current_user_id"

    fun setCurrentUserId(context: Context, userId: Int) {
        prefs(context).edit().putInt(KEY_USER_ID, userId).apply()
    }

    fun getCurrentUserId(context: Context): Int =
        prefs(context).getInt(KEY_USER_ID, NO_USER)

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_USER_ID).apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
