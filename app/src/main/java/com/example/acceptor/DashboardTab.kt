package com.example.acceptor

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
fun DashboardTab(
    context: Context,
    isLicenseActive: Boolean,
    onNavigateToOrderTypes: () -> Unit
) {
    var serviceOn by remember { mutableStateOf(FareFilter.isServiceOn(context)) }
    var autoRejectOn by remember { mutableStateOf(FareFilter.isAutoRejectOn(context)) }
    var alertOnAccept by remember { mutableStateOf(FareFilter.isAlertOn(context)) }
    var soundOn by remember { mutableStateOf(FareFilter.isSoundOn(context)) }
    var vibrateOn by remember { mutableStateOf(FareFilter.isVibrateOn(context)) }
    var minFare by remember { mutableStateOf(FareFilter.getMin(context).toString()) }
    var maxFare by remember { mutableStateOf(FareFilter.getMax(context).toString()) }

    var enabledTypes by remember { mutableStateOf(FareFilter.getEnabledOrderTypes(context)) }

    val minVal = minFare.toIntOrNull()
    val maxVal = maxFare.toIntOrNull()
    val isFareValid = minVal != null && maxVal != null && maxVal > minVal
    val fareErrorText: String? = if (minVal != null && maxVal != null && maxVal < minVal) "Enter more than minimum range" else null

    // --- PREMIUM DASHBOARD THEME ---
    val surfaceColor = Color(0xFF141419) // Deep dark card
    val textColor = Color.White
    val textMuted = Color(0xFF8E8E93)
    val borderColor = Color(0xFF2C2C35)
    val accentCyan = Color(0xFF00E5FF)
    val dangerRed = Color(0xFFFF5252)

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        // 1. PREMIUM REVENUE CARD
        PremiumRevenueCard(context)
        Spacer(Modifier.height(24.dp))

        // 2. SERVICE CONTROL SECTION
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Service Control", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                text = "Type: ${enabledTypes.size} Selected ⬇",
                color = accentCyan,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onNavigateToOrderTypes() }
            )
        }
        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isLicenseActive) surfaceColor else surfaceColor.copy(alpha = 0.5f)
            ),
            border = BorderStroke(1.dp, if (isLicenseActive) accentCyan.copy(alpha = 0.4f) else dangerRed.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(20.dp)) {
                if (!isLicenseActive) {
                    Text("Plan Expired", color = dangerRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto Accept", color = if (isLicenseActive) textColor else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.weight(1f))
                    Switch(
                        checked = serviceOn,
                        onCheckedChange = { serviceOn = it; FareFilter.setServiceOn(context, it) },
                        enabled = isLicenseActive,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accentCyan)
                    )
                }

                Divider(color = borderColor, modifier = Modifier.padding(vertical = 12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto Reject Low Fare", color = if (isLicenseActive) textColor else Color.Gray, fontSize = 14.sp)
                    Spacer(Modifier.weight(1f))
                    Switch(
                        checked = autoRejectOn,
                        onCheckedChange = { autoRejectOn = it; FareFilter.setAutoRejectOn(context, it) },
                        enabled = isLicenseActive,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = dangerRed)
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // 3. FARE RANGE SECTION
        Text("Fare Range", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(12.dp))

        Row {
            PremiumFareBox(minFare, false, surfaceColor, accentCyan, borderColor) { minFare = it }
            Spacer(Modifier.width(12.dp))
            PremiumFareBox(maxFare, fareErrorText != null, surfaceColor, accentCyan, borderColor) { maxFare = it }
        }

        if (fareErrorText != null) {
            Spacer(Modifier.height(8.dp))
            Text(fareErrorText, color = dangerRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                val mn = minFare.toIntOrNull() ?: return@Button
                val mx = maxFare.toIntOrNull() ?: return@Button
                FareFilter.save(context, mn, mx)
                Toast.makeText(context, "Fixed Amount (₹$mn – ₹$mx)", Toast.LENGTH_SHORT).show()
            },
            enabled = isLicenseActive && isFareValid,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(25.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accentCyan,
                disabledContainerColor = Color(0xFF2C2C35)
            )
        ) {
            Text("CONFIRM FARE", fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 16.sp)
        }

        Spacer(Modifier.height(24.dp))

        // 4. RIDE ALERT SECTION
        Text("Ride Alert", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(12.dp))

        PremiumAlertCard("Toaster", alertOnAccept, isLicenseActive, surfaceColor, borderColor, accentCyan) {
            alertOnAccept = it; FareFilter.setAlertOn(context, it)
        }
        Spacer(Modifier.height(8.dp))
        PremiumAlertCard("Beep Sound", soundOn, isLicenseActive, surfaceColor, borderColor, accentCyan) {
            soundOn = it; FareFilter.setSoundOn(context, it)
        }
        Spacer(Modifier.height(8.dp))
        PremiumAlertCard("Vibrate", vibrateOn, isLicenseActive, surfaceColor, borderColor, accentCyan) {
            vibrateOn = it; FareFilter.setVibrateOn(context, it)
        }

        Spacer(Modifier.height(24.dp))
    }
}

// ==========================================
// PREMIUM UI COMPONENTS
// ==========================================

@Composable
fun PremiumAlertCard(
    title: String,
    checked: Boolean,
    isEnabled: Boolean,
    bgColor: Color,
    borderColor: Color,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = if (isEnabled) Color.White else Color.Gray, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            Spacer(Modifier.weight(1f))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = isEnabled,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accentColor)
            )
        }
    }
}

@Composable
fun RowScope.PremiumFareBox(
    value: String,
    isError: Boolean,
    bgColor: Color,
    accentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        isError = isError,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = accentColor,
            unfocusedBorderColor = borderColor,
            errorBorderColor = Color(0xFFFF5252),
            cursorColor = accentColor,
            focusedContainerColor = bgColor,
            unfocusedContainerColor = bgColor
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.weight(1f)
    )
}

@Composable
fun PremiumRevenueCard(context: Context) {
    val tick = remember { mutableStateOf(0) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) tick.value++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val todayRides = remember(tick.value) { RideHistory.getTodayRides(context) }
    val todayEarnings = todayRides.sumOf { it.fare }
    val todayCount = todayRides.size

    // Premium Gradient Revenue Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = listOf(Color(0xFF0A1F2A), Color(0xFF050A10))))
                .padding(20.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Today's Earnings", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("₹$todayEarnings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 32.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("$todayCount", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 28.sp)
                    Text("orders", color = Color(0xFF8E8E93), fontSize = 12.sp)
                }
            }
        }
    }
}