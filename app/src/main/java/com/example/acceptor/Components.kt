package com.example.acceptor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsIcon(onClick: () -> Unit) {
    val iconBg = if (AppTheme.isDark.value)
        Color(0xFF1A1A1A) else Color(0xFFE0E6ED)
    val accentColor = AppColors.accent

    Surface(
        color = iconBg,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .size(40.dp)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("⚙", fontSize = 20.sp, color = accentColor)
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        color = AppColors.accent,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
fun RowScope.FareBox(
    value: String,
    showError: Boolean,
    onChange: (String) -> Unit
) {
    val textColor = AppColors.text
    val accentColor = AppColors.accent
    val borderColor = AppColors.border

    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.weight(1f),
        isError = showError,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            focusedBorderColor = if (showError) AppColors.danger else accentColor,
            unfocusedBorderColor = if (showError) AppColors.danger else borderColor,
            errorBorderColor = AppColors.danger,
            errorCursorColor = AppColors.danger,
            cursorColor = accentColor
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@Composable
fun PlaceholderTab(text: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text, color = AppColors.textMuted, fontSize = 14.sp)
    }
}

/** Check if ACCEPTOR's accessibility service is enabled */
fun isAccessibilityServiceEnabled(context: android.content.Context): Boolean {
    val expected = "${context.packageName}/${context.packageName}.OrderAccessibilityService"
    val enabled = android.provider.Settings.Secure.getString(
        context.contentResolver,
        android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    return enabled.split(":").any { it.equals(expected, ignoreCase = true) }
}