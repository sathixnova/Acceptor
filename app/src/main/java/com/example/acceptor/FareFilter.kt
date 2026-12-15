package com.example.acceptor

import android.content.Context

object FareFilter {
    private const val PREFS = "rider_prefs"
    private const val KEY_MIN = "min_fare"
    private const val KEY_MAX = "max_fare"
    private const val KEY_SERVICE = "service_on"
    private const val KEY_ALERT = "alert_on"
    private const val KEY_AUTO_REJECT = "auto_reject"
    private const val KEY_SOUND = "sound_on"
    private const val KEY_VIBRATE = "vibrate_on"
    private const val KEY_ORDER_TYPES = "order_types"
    private const val KEY_THEME = "theme_mode"

    // NEW: Distance filter keys
    private const val KEY_MIN_KM = "min_km"
    private const val KEY_MAX_KM = "max_km"

    private val DEFAULT_ORDER_TYPES = setOf(
        "Bike Boost", "Bike Metro", "Bike", "Parcel", "Auto", "Cab", "Scooter"
    )

    // ---------- Widget update helper ----------
    fun notifyWidgetUpdate(context: Context) {
        val intent = android.content.Intent("com.example.acceptor.WIDGET_UPDATE")
        intent.setPackage(context.packageName)
        context.sendBroadcast(intent)
    }

    // ---------- Theme ----------
    fun getThemeMode(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_THEME, 0)

    fun setThemeMode(context: Context, mode: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_THEME, mode).apply()
    }

    // ---------- NEW: Distance Filter ----------
    fun setKmFilter(context: Context, minKm: Float, maxKm: Float) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_MIN_KM, minKm)
            .putFloat(KEY_MAX_KM, maxKm)
            .apply()
    }

    fun getMinKm(context: Context): Float =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getFloat(KEY_MIN_KM, 0f) // Default: 0 km

    fun getMaxKm(context: Context): Float =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getFloat(KEY_MAX_KM, 20f) // Default: 20 km

    // ---------- Order type filter ----------
    fun getEnabledOrderTypes(context: Context): Set<String> {
        val csv = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ORDER_TYPES, null)
        if (csv == null) return DEFAULT_ORDER_TYPES
        if (csv.isBlank()) return emptySet()
        return csv.split("|").toSet()
    }

    fun setEnabledOrderTypes(context: Context, types: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ORDER_TYPES, types.joinToString("|")).apply()
    }

    // ---------- Fare range ----------
    fun save(context: Context, min: Int, max: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_MIN, min)
            .putInt(KEY_MAX, max)
            .apply()
    }

    fun getMin(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_MIN, 100)

    fun getMax(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_MAX, 1000)

    // ---------- Auto accept ----------
    fun setServiceOn(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SERVICE, on).apply()
        notifyWidgetUpdate(context)
    }

    fun isServiceOn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_SERVICE, false)

    // ---------- Alert (toaster) ----------
    fun setAlertOn(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ALERT, on).apply()
    }

    fun isAlertOn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ALERT, true)

    // ---------- Auto reject ----------
    fun setAutoRejectOn(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AUTO_REJECT, on).apply()
        notifyWidgetUpdate(context)
    }

    fun isAutoRejectOn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_REJECT, false)

    // ---------- Sound ----------
    fun setSoundOn(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SOUND, on).apply()
    }

    fun isSoundOn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_SOUND, true)

    // ---------- Vibration ----------
    fun setVibrateOn(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_VIBRATE, on).apply()
    }

    fun isVibrateOn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_VIBRATE, true)
}