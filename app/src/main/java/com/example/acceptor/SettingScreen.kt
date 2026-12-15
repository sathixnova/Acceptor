package com.example.acceptor

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(context: Context, onBack: () -> Unit) {
    val surfaceColor = Color(0xFF141419)
    val textColor = Color.White
    val textMuted = Color(0xFF8E8E93)
    val borderColor = Color(0xFF2C2C35)
    val accentCyan = Color(0xFF00E5FF)
    val accentGold = Color(0xFFFFC107)

    // Check permissions live
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var isAccessibilityEnabled by remember {
        mutableStateOf(OrderAccessibilityService.isAccessibilityServiceEnabled(context))
    }
    var isOverlayEnabled by remember {
        mutableStateOf(Settings.canDrawOverlays(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = OrderAccessibilityService.isAccessibilityServiceEnabled(context)
                isOverlayEnabled = Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val openAccessibilitySettings = {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        context.startActivity(intent)
    }

    val openOverlaySettings = {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        context.startActivity(intent)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Settings & Setup", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Manage permissions & auto-accept controls", color = textMuted, fontSize = 13.sp)
            }
            IconButton(
                onClick = {
                    isAccessibilityEnabled = OrderAccessibilityService.isAccessibilityServiceEnabled(context)
                    isOverlayEnabled = Settings.canDrawOverlays(context)
                },
                modifier = Modifier
                    .size(42.dp)
                    .background(surfaceColor, CircleShape)
                    .border(1.dp, borderColor, CircleShape)
            ) {
                Text("🔄", fontSize = 16.sp)
            }
        }

        // --- STATUS OVERVIEW BANNER ---
        Card(
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, if (isAccessibilityEnabled && isOverlayEnabled) accentCyan.copy(alpha = 0.5f) else Color(0xFFFF5252).copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (isAccessibilityEnabled && isOverlayEnabled) Color(0xFF4CAF50).copy(alpha = 0.2f) else Color(0xFFFF5252).copy(alpha = 0.2f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isAccessibilityEnabled && isOverlayEnabled) "🛡️" else "⚠️", fontSize = 24.sp)
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isAccessibilityEnabled && isOverlayEnabled) "All Systems Operational" else "Permissions Incomplete",
                        color = if (isAccessibilityEnabled && isOverlayEnabled) Color(0xFF4CAF50) else Color(0xFFFF5252),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        if (isAccessibilityEnabled && isOverlayEnabled) "Auto-accept is fully ready for incoming rides." else "Enable required permissions below to start auto-accepting.",
                        color = textMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // --- REQUIRED PERMISSIONS SECTION ---
        Text("Required Permissions", color = accentGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))

        // Accessibility Card
        Card(
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            border = BorderStroke(1.dp, if (isAccessibilityEnabled) Color(0xFF4CAF50).copy(alpha = 0.5f) else Color(0xFFFF5252).copy(alpha = 0.5f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().clickable { openAccessibilitySettings() }
        ) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0xFF2C2C35), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("♿", fontSize = 22.sp)
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Accessibility Service", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (isAccessibilityEnabled) "Active & Running (Auto-Accept ready)" else "Required to read and accept Rapido orders",
                        color = if (isAccessibilityEnabled) Color(0xFF4CAF50) else textMuted,
                        fontSize = 12.sp
                    )
                }
                Surface(
                    color = if (isAccessibilityEnabled) Color(0xFF4CAF50).copy(alpha = 0.15f) else Color(0xFFFF5252).copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isAccessibilityEnabled) "Enabled ✓" else "Turn On ›",
                        color = if (isAccessibilityEnabled) Color(0xFF4CAF50) else Color(0xFFFF5252),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Overlay Permission Card
        Card(
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            border = BorderStroke(1.dp, if (isOverlayEnabled) Color(0xFF4CAF50).copy(alpha = 0.5f) else Color(0xFFFF5252).copy(alpha = 0.5f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().clickable { openOverlaySettings() }
        ) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0xFF2C2C35), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("📱", fontSize = 22.sp)
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Display Over Other Apps", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (isOverlayEnabled) "Active (Overlay popup enabled)" else "Required to show order floating popup",
                        color = if (isOverlayEnabled) Color(0xFF4CAF50) else textMuted,
                        fontSize = 12.sp
                    )
                }
                Surface(
                    color = if (isOverlayEnabled) Color(0xFF4CAF50).copy(alpha = 0.15f) else Color(0xFFFF5252).copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isOverlayEnabled) "Enabled ✓" else "Turn On ›",
                        color = if (isOverlayEnabled) Color(0xFF4CAF50) else Color(0xFFFF5252),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        // --- APP INFO SECTION ---
        Text("About Application", color = accentGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            border = BorderStroke(1.dp, borderColor),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🚀", fontSize = 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Rider Accept Pro", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Version 1.0.0 (Production)", color = textMuted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = borderColor)
                Spacer(Modifier.height(12.dp))
                Text("Optimized for Rapido auto-accept with zero latency and background resilience.", color = textMuted, fontSize = 13.sp)
            }
        }
    }
}