package com.example.acceptor

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    context: Context,
    isLicenseActive: Boolean,
    userPhone: String,
    startTimestamp: Long,
    expiryTimestamp: Long,
    hoursLeft: Int,
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    val prefs = remember { context.getSharedPreferences("user_profile", Context.MODE_PRIVATE) }
    var userName by remember { mutableStateOf(prefs.getString("user_name", "Rider Partner") ?: "Rider Partner") }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    // Live Real-time Countdown Timer Logic
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(key1 = expiryTimestamp) {
        while (true) {
            currentTime = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val remainingMillis = remember(currentTime, expiryTimestamp) {
        (expiryTimestamp - currentTime).coerceAtLeast(0L)
    }

    val totalDurationMillis = remember(startTimestamp, expiryTimestamp) {
        val total = expiryTimestamp - startTimestamp
        if (total > 0) total else (12 * 60 * 60 * 1000L) // Default to 12 hours for safety
    }

    val progressFraction = remember(remainingMillis, totalDurationMillis) {
        if (totalDurationMillis > 0) {
            (remainingMillis.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)
        } else 0f
    }

    // Format Countdown HH:MM:SS
    val countdownText = remember(remainingMillis) {
        val secondsTotal = remainingMillis / 1000
        val hrs = secondsTotal / 3600
        val mins = (secondsTotal % 3600) / 60
        val secs = secondsTotal % 60
        String.format(Locale.getDefault(), "%02dh %02dm %02ds", hrs, mins, secs)
    }

    val bgColor = Color(0xFF09090B)
    val surfaceColor = Color(0xFF141419)
    val surfaceBorder = Color(0xFF2C2C35)
    val accentCyan = Color(0xFF00E5FF)
    val accentGold = Color(0xFFFFC107)
    val textMuted = Color(0xFF8E8E93)
    val logoutRed = Color(0xFFFF453A)

    val openPaymentLink: (String) -> Unit = { url ->
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (e: Exception) {
            android.widget.Toast.makeText(context, "Opening link...", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val isGuest = remember { LicenseManager.isGuest(context) }
    var showGuestLoginDialog by remember { mutableStateOf(false) }

    val handlePlanClick: (String) -> Unit = { url ->
        if (isGuest) {
            showGuestLoginDialog = true
        } else {
            openPaymentLink(url)
        }
    }

    // Formatting Dates
    val sdf = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    val startDateStr = remember(startTimestamp) { if (startTimestamp > 0) sdf.format(Date(startTimestamp)) else "Just now" }
    val endDateStr = remember(expiryTimestamp) { if (expiryTimestamp > 0) sdf.format(Date(expiryTimestamp)) else "N/A" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        // --- TOP NAVIGATION & HEADER ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = surfaceColor,
                border = BorderStroke(1.dp, surfaceBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("← Back", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }

            Text("My Profile", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)

            // Logout Button
            Surface(
                onClick = { showLogoutDialog = true },
                shape = CircleShape,
                color = logoutRed.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, logoutRed.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Logout 🚪", color = logoutRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // --- USER INFO CARD ---
        Card(
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, surfaceBorder)
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .background(
                            Brush.linearGradient(listOf(accentCyan.copy(alpha = 0.3f), Color(0xFF2C2C35))),
                            CircleShape
                        )
                        .border(2.dp, accentCyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("👤", fontSize = 32.sp)
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(userName, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(accentCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✓", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when {
                            userPhone.length == 10 && userPhone.all { it.isDigit() } -> "+91 $userPhone"
                            userPhone.contains("_at_") -> "Google Account"
                            else -> userPhone
                        },
                        color = textMuted,
                        fontSize = 13.sp
                    )
                }
                IconButton(
                    onClick = { showEditNameDialog = true },
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color(0xFF2C2C35), CircleShape)
                ) {
                    Text("✏️", fontSize = 14.sp)
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // --- CURRENT ACTIVE PLAN SECTION ---
        Text("Current Active Plan", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, if (isLicenseActive) accentCyan.copy(alpha = 0.5f) else Color(0xFFFF5252).copy(alpha = 0.5f))
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(if (isLicenseActive) Color(0xFF4CAF50) else Color(0xFFFF5252), CircleShape)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isLicenseActive) "Plan is Active" else "Plan Expired",
                            color = if (isLicenseActive) Color(0xFF4CAF50) else Color(0xFFFF5252),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Surface(
                        color = if (isLicenseActive) accentCyan.copy(alpha = 0.15f) else Color.Red.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (isLicenseActive) "PRO ACTIVE" else "EXPIRED",
                            color = if (isLicenseActive) accentCyan else Color.Red,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // LIVE COUNTDOWN TIMER CARD
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF09090B), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Time Remaining", color = textMuted, fontSize = 12.sp)
                        Text(
                            text = if (isLicenseActive) countdownText else "00h 00m 00s",
                            color = if (isLicenseActive) accentCyan else Color.Red,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                    Text("⏱️", fontSize = 28.sp)
                }

                Spacer(Modifier.height(16.dp))

                // LINE LOADING / PROGRESS BAR (Plan Validity Percentage)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Validity Progress", color = textMuted, fontSize = 12.sp)
                        Text("${(progressFraction * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accentCyan,
                        trackColor = Color(0xFF2C2C35)
                    )
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = surfaceBorder)
                Spacer(Modifier.height(16.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Start Date", color = textMuted, fontSize = 12.sp)
                        Text(startDateStr, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("End Date", color = textMuted, fontSize = 12.sp)
                        Text(endDateStr, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        // --- SUBSCRIPTION PLANS SECTION ---
        Text("Your Subscription Plans", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        // 1. FREE TRIAL CARD (First time users start here)
        PlanCard(
            title = "12 Hours Free Trial",
            price = "₹0.00",
            priceSuffix = "/12 hrs",
            subtitle = "First time user free trial",
            badge = if (isLicenseActive) "Current Plan" else "Trial Expired",
            badgeColor = if (isLicenseActive) Color(0xFF2C2C35) else Color(0xFF4A1F1F),
            buttonText = if (isLicenseActive) "Active Trial ($countdownText)" else "Trial Expired",
            buttonColor = if (isLicenseActive) Color(0xFF2C2C35) else Color(0xFF33333D),
            isGradient = false,
            gradientColors = listOf(surfaceColor, surfaceColor),
            buttonTextColor = Color.White,
            features = listOf("12 Hours Auto-Accept Access", "Standard Fare Filters", "Instant Ride Alerts"),
            onButtonClick = { }
        )

        Spacer(Modifier.height(16.dp))

        // 2. 1 DAY PRO
        PlanCard(
            title = "1 Day Pro",
            price = "₹19",
            priceSuffix = "",
            subtitle = "₹19 per day · Try before subscribing",
            badge = "Popular",
            badgeColor = accentCyan,
            buttonText = "Upgrade for 1 Day",
            buttonColor = accentCyan,
            isGradient = true,
            gradientColors = listOf(Color(0xFF0A2636), Color(0xFF05101A)),
            buttonTextColor = Color.Black,
            features = listOf("Full 24 Hours Unlimited Auto-Accept", "Advanced Distance & Fare Filters", "Zero Delay Order Detection"),
            onButtonClick = { handlePlanClick("https://rzp.io/l/YOUR_19_LINK") }
        )

        Spacer(Modifier.height(16.dp))

        // 3. 2 DAYS PRO
        PlanCard(
            title = "2 Days Pro",
            price = "₹29",
            priceSuffix = "",
            subtitle = "₹14.50 per day · Better than 1 day",
            badge = "2 Days Saver",
            badgeColor = Color(0xFFBB86FC),
            buttonText = "Upgrade for 2 Days",
            buttonColor = Color(0xFFBB86FC),
            isGradient = true,
            gradientColors = listOf(Color(0xFF1E1035), Color(0xFF0D061A)),
            buttonTextColor = Color.Black,
            features = listOf("48 Hours Continuous Auto-Accept", "Priority Background Processing", "Saved Settings & Preferences"),
            onButtonClick = { handlePlanClick("https://rzp.io/l/YOUR_29_LINK") }
        )

        Spacer(Modifier.height(16.dp))

        // 4. 7 DAYS ELITE
        PlanCard(
            title = "7 Days Elite",
            price = "₹79",
            priceSuffix = "",
            subtitle = "₹11.29 per day · Strong weekly offer",
            badge = "MOST POPULAR",
            badgeColor = accentGold,
            buttonText = "Upgrade to Elite (7 Days)",
            buttonColor = accentGold,
            isGradient = true,
            gradientColors = listOf(Color(0xFF33260A), Color(0xFF1A1205)),
            buttonTextColor = Color.Black,
            features = listOf("7 Full Days Premium Auto-Accept", "VIP Priority Order Matching", "Dedicated Support & Zero Commission"),
            onButtonClick = { handlePlanClick("https://rzp.io/l/YOUR_79_LINK") }
        )

        Spacer(Modifier.height(16.dp))

        // 5. 30 DAYS MEGA
        PlanCard(
            title = "30 Days Mega",
            price = "₹199",
            priceSuffix = "",
            subtitle = "₹6.63 per day · For regular drivers",
            badge = "BEST MONTHLY DEAL",
            badgeColor = Color(0xFFBB86FC),
            buttonText = "Upgrade for 30 Days",
            buttonColor = Color(0xFFBB86FC),
            isGradient = true,
            gradientColors = listOf(Color(0xFF2A1B3D), Color(0xFF100B1A)),
            buttonTextColor = Color.Black,
            features = listOf("30 Full Days Unlimited Access", "All Advanced Features Unlocked", "Priority 24/7 Driver Support"),
            onButtonClick = { handlePlanClick("https://rzp.io/l/YOUR_199_LINK") }
        )

        Spacer(Modifier.height(16.dp))

        // 6. LIFETIME ACCESS
        PlanCard(
            title = "Lifetime Access",
            price = "₹799",
            priceSuffix = "",
            subtitle = "Permanent access to included Pro features",
            badge = "ONE-TIME PAYMENT",
            badgeColor = Color(0xFFFF5252),
            buttonText = "Buy Lifetime Access",
            buttonColor = Color(0xFFFF5252),
            isGradient = true,
            gradientColors = listOf(Color(0xFF3D1B1B), Color(0xFF1A0B0B)),
            buttonTextColor = Color.White,
            features = listOf("Permanent Lifetime Auto-Accept Access", "All Future Updates Included", "VIP Lifetime Driver Privileges"),
            onButtonClick = { handlePlanClick("https://rzp.io/l/YOUR_799_LINK") }
        )

        Spacer(Modifier.height(32.dp))
    }

    // --- EDIT NAME DIALOG ---
    if (showEditNameDialog) {
        var tempName by remember { mutableStateOf(userName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Edit Profile Name", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tempName,
                    onValueChange = { tempName = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = accentCyan, unfocusedBorderColor = Color(0xFF2C2C35)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        userName = tempName
                        prefs.edit().putString("user_name", tempName).apply()
                        showEditNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentCyan)
                ) {
                    Text("Save", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = surfaceColor
        )
    }

    // --- LOGOUT CONFIRMATION DIALOG ---
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Logout Account", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to log out of ACCEPTOR?", color = textMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        FirebaseAuth.getInstance().signOut()

                        // 🟢 FIX: Completely remove the saved ID, do not save an empty string
                        val prefs = context.getSharedPreferences("rider_prefs", Context.MODE_PRIVATE)
                        prefs.edit().remove("user_phone").apply()

                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = logoutRed)
                ) {
                    Text("Logout", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = surfaceColor
        )
    }

    // --- GUEST LOGIN PROMPT DIALOG ---
    if (showGuestLoginDialog) {
        AlertDialog(
            onDismissRequest = { showGuestLoginDialog = false },
            title = { Text("Sign in Required", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Please sign in with Google to purchase and activate plans.", color = textMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showGuestLoginDialog = false
                        FirebaseAuth.getInstance().signOut()
                        context.getSharedPreferences("rider_prefs", Context.MODE_PRIVATE).edit().remove("user_phone").apply()
                        LicenseManager.clearGuestTrial(context)
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentCyan)
                ) {
                    Text("Sign in with Google", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGuestLoginDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = surfaceColor
        )
    }
}

@Composable
fun PlanCard(
    title: String,
    price: String,
    priceSuffix: String,
    subtitle: String = "",
    badge: String,
    badgeColor: Color,
    buttonText: String,
    buttonColor: Color,
    isGradient: Boolean,
    gradientColors: List<Color>,
    buttonTextColor: Color,
    features: List<String>,
    onButtonClick: () -> Unit
) {
    val bgBrush = if (isGradient) Brush.linearGradient(colors = gradientColors) else Brush.linearGradient(colors = listOf(Color(0xFF141419), Color(0xFF141419)))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, if (isGradient) badgeColor.copy(alpha = 0.4f) else Color(0xFF2C2C35))
    ) {
        Box(modifier = Modifier.fillMaxWidth().background(bgBrush).padding(20.dp)) {
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Surface(color = badgeColor, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            text = badge,
                            color = if (badgeColor == Color(0xFF2C2C35) || badgeColor == Color(0xFF4A1F1F) || badgeColor == Color(0xFF33333D)) Color.White else Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(price, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    if (priceSuffix.isNotEmpty()) {
                        Text(priceSuffix, color = Color(0xFF8E8E93), fontSize = 14.sp, modifier = Modifier.padding(bottom = 6.dp, start = 4.dp))
                    }
                }

                if (subtitle.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(subtitle, color = Color(0xFF8E8E93), fontSize = 12.sp)
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = onButtonClick,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text(buttonText, color = buttonTextColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Spacer(Modifier.height(18.dp))

                features.forEach { feature ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(badgeColor.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✓", color = if (isGradient) badgeColor else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(feature, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                    }
                }
            }
        }
    }
}