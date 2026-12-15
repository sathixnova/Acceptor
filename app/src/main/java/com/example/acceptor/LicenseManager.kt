package com.example.acceptor

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object LicenseManager {
    private const val PREFS = "rider_prefs"
    private const val KEY_PHONE = "user_phone"
    private const val KEY_GUEST_START_TIME = "guest_start_time"
    private const val GUEST_DURATION_MS = 10 * 60 * 1000L // 10 minutes

    fun getSavedPhone(context: Context): String? {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PHONE, null)
    }

    fun savePhone(context: Context, phone: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PHONE, phone).apply()
    }

    fun isGuest(context: Context): Boolean {
        val user = FirebaseAuth.getInstance().currentUser
        return user != null && user.isAnonymous
    }

    fun startGuestTrialIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val startTime = prefs.getLong(KEY_GUEST_START_TIME, 0L)
        if (startTime == 0L) {
            prefs.edit().putLong(KEY_GUEST_START_TIME, System.currentTimeMillis()).apply()
        }
    }

    fun getGuestRemainingMillis(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val startTime = prefs.getLong(KEY_GUEST_START_TIME, 0L)
        if (startTime == 0L) return GUEST_DURATION_MS
        val elapsed = System.currentTimeMillis() - startTime
        return (GUEST_DURATION_MS - elapsed).coerceAtLeast(0L)
    }

    fun isGuestTrialExpired(context: Context): Boolean {
        if (!isGuest(context)) return false
        return getGuestRemainingMillis(context) <= 0L
    }

    fun clearGuestTrial(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_GUEST_START_TIME).apply()
    }

    suspend fun checkLicense(context: Context): Boolean {
        if (isGuest(context)) {
            return !isGuestTrialExpired(context)
        }

        val identifier = getSavedPhone(context) ?: return false
        if (identifier.isEmpty()) return false

        val docRef = FirebaseFirestore.getInstance().collection("licenses").document(identifier)

        return try {
            val snapshot = kotlinx.coroutines.withTimeoutOrNull(5000L) {
                docRef.get().await()
            }

            val finalSnapshot = if (snapshot == null) {
                android.util.Log.w("LicenseManager", "Firestore timeout, checking cache fallback")
                kotlinx.coroutines.withTimeoutOrNull(2000L) {
                    docRef.get(com.google.firebase.firestore.Source.CACHE).await()
                }
            } else {
                snapshot
            }

            if (finalSnapshot != null && finalSnapshot.exists()) {
                // ✅ USER EXISTS: Read the expiry and DO NOT overwrite the database.
                val expiry = finalSnapshot.getLong("expiry") ?: 0L
                expiry > System.currentTimeMillis()
            } else if (snapshot != null && !snapshot.exists()) {
                // 🟢 NEW USER: Create a 12-hour trial.
                val trialExpiry = System.currentTimeMillis() + (12 * 60 * 60 * 1000L)
                docRef.set(mapOf(
                    "expiry" to trialExpiry,
                    "isTrial" to true,
                    "createdAt" to System.currentTimeMillis(),
                    "planType" to "Free Trial"
                )).await()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("LicenseManager", "Error checking license", e)
            false // Fail safe: if offline or error, deny access (don't reset the trial!)
        }
    }
}
