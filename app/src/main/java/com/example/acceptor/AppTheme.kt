package com.example.acceptor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import android.content.Context
import java.util.Calendar

/**
 * Global theme mode state. Screens read from this to get their colors.
 * Updated from MainActivity when the app starts and when settings change.
 */
object AppTheme {
    // 0 = Dark, 1 = Light, 2 = System, 3 = Auto
    val mode = mutableStateOf(0)

    /** The actual resolved theme: true = dark, false = light */
    val isDark = mutableStateOf(true)

    fun resolveAndSet(context: Context) {
        val m = FareFilter.getThemeMode(context)
        mode.value = m
        isDark.value = shouldBeDark(m)
    }

    private fun shouldBeDark(mode: Int): Boolean {
        return when (mode) {
            0 -> true    // Dark
            1 -> false   // Light
            2 -> {       // System
                // Read system UI mode
                val uiMode = android.app.Application::class.java.let { _ ->
                    // We'll use a simpler heuristic — check the current system theme
                    // Android doesn't easily expose this without an Activity,
                    // so we use a stored preference or fallback to dark.
                    // This gets updated by MainActivity with the actual system value.
                    cachedSystemDark
                }
                uiMode
            }
            3 -> {       // Auto (time-based)
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                hour < 6 || hour >= 18    // Dark 6pm–6am
            }
            else -> true
        }
    }

    /** Updated by MainActivity with the actual system state */
    var cachedSystemDark: Boolean = true

    /** Re-resolve with new cached system value */
    fun refresh(context: Context) {
        resolveAndSet(context)
    }
}

/**
 * Color palette — read `AppTheme.isDark.value` to get the right set.
 */
object AppColors {

    // ---------- DARK THEME (current design) ----------
    private val darkBg = Color(0xFF0A1628)
    private val darkSurface = Color(0xFF0D1F3C)
    private val darkSurfaceAlt = Color(0xFF0A1526)
    private val darkBorder = Color(0xFF1E3A5F)
    private val darkText = Color.White
    private val darkTextMuted = Color(0xFF90A4AE)
    private val darkAccent = Color(0xFF29B6F6)

    // ---------- LIGHT THEME ----------
    private val lightBg = Color(0xFFF5F7FA)
    private val lightSurface = Color(0xFFFFFFFF)
    private val lightSurfaceAlt = Color(0xFFEEF2F7)
    private val lightBorder = Color(0xFFD0D8E0)
    private val lightText = Color(0xFF1A1F2A)
    private val lightTextMuted = Color(0xFF6B7280)
    private val lightAccent = Color(0xFF0288D1)

    // ---------- SHARED SEMANTIC COLORS ----------
    val success = Color(0xFF4CAF50)
    val danger = Color(0xFFFF5252)
    val warn = Color(0xFFFFC107)
    val info = Color(0xFF29B6F6)

    // ---------- DYNAMIC ACCESSORS ----------
    val background: Color
        @Composable get() = if (AppTheme.isDark.value) darkBg else lightBg

    val surface: Color
        @Composable get() = if (AppTheme.isDark.value) darkSurface else lightSurface

    val surfaceAlt: Color
        @Composable get() = if (AppTheme.isDark.value) darkSurfaceAlt else lightSurfaceAlt

    val border: Color
        @Composable get() = if (AppTheme.isDark.value) darkBorder else lightBorder

    val text: Color
        @Composable get() = if (AppTheme.isDark.value) darkText else lightText

    val textMuted: Color
        @Composable get() = if (AppTheme.isDark.value) darkTextMuted else lightTextMuted

    val accent: Color
        @Composable get() = if (AppTheme.isDark.value) darkAccent else lightAccent

    // ---------- NON-COMPOSABLE (for use outside @Composable) ----------
    fun backgroundStatic(): Color = if (AppTheme.isDark.value) darkBg else lightBg
    fun surfaceStatic(): Color = if (AppTheme.isDark.value) darkSurface else lightSurface
    fun surfaceAltStatic(): Color = if (AppTheme.isDark.value) darkSurfaceAlt else lightSurfaceAlt
    fun borderStatic(): Color = if (AppTheme.isDark.value) darkBorder else lightBorder
    fun textStatic(): Color = if (AppTheme.isDark.value) darkText else lightText
    fun textMutedStatic(): Color = if (AppTheme.isDark.value) darkTextMuted else lightTextMuted
    fun accentStatic(): Color = if (AppTheme.isDark.value) darkAccent else lightAccent
}