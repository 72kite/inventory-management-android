package com.example.cs_360assignmen_inv

/**
 * Tracks whether the app was backgrounded and may need a fresh biometric
 * challenge before showing content again. Deliberately in-memory only: a
 * killed process already forces a real re-login via [Session], so there's
 * nothing to persist here.
 *
 * Set by [InventoryApplication]'s ProcessLifecycleOwner observer on
 * whole-app background; consumed by the first [SecuredActivity] to resume
 * afterward, which decides whether a prompt is actually warranted (setting
 * enabled, user signed in, biometric available).
 */
object AppLock {
    @Volatile
    var pendingUnlock: Boolean = false
}
