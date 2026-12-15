package com.example.acceptor

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

enum class AppScreen { MAIN, PROFILE, ORDER_TYPES }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppTheme.resolveAndSet(this)
        setContent { AppRoot() }
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    var isLicensed by remember { mutableStateOf<Boolean?>(null) }

    var userPhone by remember { mutableStateOf("") }
    var startTimestamp by remember { mutableLongStateOf(0L) }
    var expiryTimestamp by remember { mutableLongStateOf(0L) }
    var hoursLeft by remember { mutableIntStateOf(0) }

    var refreshTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshTrigger) {
        val savedPhone = LicenseManager.getSavedPhone(context)
        if (savedPhone != null) {
            userPhone = savedPhone
            val active = LicenseManager.checkLicense(context)
            isLicensed = active
            if (!active) {
                FareFilter.setServiceOn(context, false)
            }

            try {
                val doc = kotlinx.coroutines.withTimeoutOrNull(5000L) {
                    FirebaseFirestore.getInstance().collection("licenses")
                        .document(savedPhone).get().await()
                }

                if (doc != null && doc.exists()) {
                    expiryTimestamp = doc.getLong("expiry") ?: 0L
                    startTimestamp = doc.getLong("createdAt") ?: (expiryTimestamp - (12 * 60 * 60 * 1000L))

                    val isTrial = doc.getBoolean("isTrial") == true
                    val prefs = context.getSharedPreferences("user_profile", Context.MODE_PRIVATE)
                    val wasToastShown = prefs.getBoolean("trial_toast_shown", false)
                    if (isTrial && !wasToastShown) {
                        prefs.edit().putBoolean("trial_toast_shown", true).apply()
                        android.widget.Toast.makeText(
                            context,
                            "🎉 12-Hour Free Trial Activated Successfully!",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }

                    val diff = expiryTimestamp - System.currentTimeMillis()
                    hoursLeft = if (diff > 0) (diff / (1000 * 60 * 60)).toInt() else 0
                }

            } catch (e: Exception) {
                // 🟢 FIXED: Do NOT reset the timer to 12 hours if Firestore fails.
                // Just log the error. The UI will remain locked until it can fetch the real data.
                android.util.Log.e("AppRoot", "Failed to fetch Firestore data", e)
            }
        } else {
            isLicensed = false
        }
    }

    when (isLicensed) {
        null -> {
            Box(Modifier.fillMaxSize().background(Color(0xFF09090B)), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF00E5FF))
            }
        }
        false -> {
            LicenseScreen(context = context) {
                refreshTrigger++
            }
        }
        true -> {
            MainAppContent(
                context = context,
                isLicensed = true,
                userPhone = userPhone,
                startTimestamp = startTimestamp,
                expiryTimestamp = expiryTimestamp,
                hoursLeft = hoursLeft,
                onLogout = {
                    isLicensed = false
                    refreshTrigger++
                }
            )
        }
    }
}

@Composable
fun MainAppContent(
    context: Context,
    isLicensed: Boolean,
    userPhone: String,
    startTimestamp: Long,
    expiryTimestamp: Long,
    hoursLeft: Int,
    onLogout: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val systemDark = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    LaunchedEffect(systemDark, configuration.uiMode) {
        AppTheme.cachedSystemDark = systemDark
        AppTheme.resolveAndSet(context)
    }

    var currentScreen by remember { mutableStateOf(AppScreen.MAIN) }
    var selectedTab by remember { mutableIntStateOf(0) }

    BackHandler(enabled = true) {
        when {
            currentScreen != AppScreen.MAIN -> currentScreen = AppScreen.MAIN
            selectedTab != 0 -> selectedTab = 0
            else -> (context as? ComponentActivity)?.finish()
        }
    }

    when (currentScreen) {
        AppScreen.PROFILE -> {
            ProfileScreen(
                context = context,
                isLicenseActive = isLicensed,
                userPhone = userPhone,
                startTimestamp = startTimestamp,
                expiryTimestamp = expiryTimestamp,
                hoursLeft = hoursLeft,
                onBack = { currentScreen = AppScreen.MAIN },
                onLogout = onLogout
            )
        }
        AppScreen.ORDER_TYPES -> {
            OrderTypesScreen(context = context, onBack = { currentScreen = AppScreen.MAIN })
        }
        AppScreen.MAIN -> {
            MainTabsScreen(
                context = context,
                selectedTab = selectedTab,
                onTabChange = { selectedTab = it },
                onOpenProfile = { currentScreen = AppScreen.PROFILE },
                onOpenOrderTypes = { currentScreen = AppScreen.ORDER_TYPES },
                isLicenseActive = isLicensed
            )
        }
    }
}

@Composable
fun MainTabsScreen(
    context: Context,
    selectedTab: Int,
    onTabChange: (Int) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenOrderTypes: () -> Unit,
    isLicenseActive: Boolean
) {
    val bgColor = Color(0xFF09090B)
    val accentCyan = Color(0xFF00E5FF)

    val isGuestUser = remember { LicenseManager.isGuest(context) }
    var guestRemainingMillis by remember { mutableLongStateOf(LicenseManager.getGuestRemainingMillis(context)) }
    val isGuestExpired = remember(guestRemainingMillis) { isGuestUser && guestRemainingMillis <= 0L }

    if (isGuestUser) {
        LaunchedEffect(Unit) {
            while (true) {
                guestRemainingMillis = LicenseManager.getGuestRemainingMillis(context)
                kotlinx.coroutines.delay(1000L)
            }
        }
    }

    var titleTaps by remember { mutableStateOf(0) }
    var showAdmin by remember { mutableStateOf(false) }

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

    Column(
        modifier = Modifier.fillMaxSize().background(bgColor).padding(16.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Rider Accept",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable {
                    titleTaps++
                    if (titleTaps >= 7) {
                        showAdmin = true
                        titleTaps = 0
                    }
                }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isGuestUser) {
                    val mins = (guestRemainingMillis / 1000) / 60
                    val secs = (guestRemainingMillis / 1000) % 60
                    val timeStr = String.format(java.util.Locale.getDefault(), "%02d:%02d", mins, secs)
                    Surface(
                        color = if (isGuestExpired) Color(0xFFFF5252).copy(alpha = 0.15f) else accentCyan.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isGuestExpired) Color(0xFFFF5252).copy(alpha = 0.5f) else accentCyan.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (isGuestExpired) "Guest Ended" else "Guest: $timeStr",
                            color = if (isGuestExpired) Color(0xFFFF5252) else accentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    SubscriptionBadge(isLicenseActive = isLicenseActive)
                }

                Surface(
                    onClick = { onOpenProfile() },
                    shape = CircleShape,
                    color = Color(0xFF141419),
                    border = BorderStroke(1.dp, accentCyan.copy(alpha = 0.5f))
                ) {
                    Box(
                        modifier = Modifier.size(42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "👤", fontSize = 18.sp)
                    }
                }
            }
        }

        if (showAdmin) {
            AdminScreen(context) { showAdmin = false }
        }

        Spacer(Modifier.height(12.dp))

        // --- GUEST EXPIRED BANNER ---
        if (isGuestExpired) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF331515)),
                border = BorderStroke(1.dp, Color(0xFFFF5252)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("⏰", fontSize = 26.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Guest trial ended", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Sign in with Google to activate a plan and continue auto-accepting.", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                            context.getSharedPreferences("rider_prefs", Context.MODE_PRIVATE).edit().remove("user_phone").apply()
                            LicenseManager.clearGuestTrial(context)
                            val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                            intent?.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Sign In", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // --- MANDATORY PERMISSION WARNING BANNER ---
        if (!isAccessibilityEnabled || !isOverlayEnabled) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF331515)),
                border = BorderStroke(1.dp, Color(0xFFFF5252)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        context.startActivity(intent)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("⚠️", fontSize = 26.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Action Required!", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            if (!isAccessibilityEnabled && !isOverlayEnabled) "Accessibility & Overlay permissions are disabled."
                            else if (!isAccessibilityEnabled) "Accessibility Service is disabled."
                            else "Overlay Permission is disabled.",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                    Surface(
                        color = Color(0xFFFF5252),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            "Turn On",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = accentCyan,
            divider = {}
        ) {
            Tab(selected = selectedTab == 0, onClick = { onTabChange(0) },
                text = { Text("Dashboard", color = if (selectedTab == 0) accentCyan else Color(0xFF8E8E93), fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal) })
            Tab(selected = selectedTab == 1, onClick = { onTabChange(1) },
                text = { Text("History", color = if (selectedTab == 1) accentCyan else Color(0xFF8E8E93), fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal) })
            Tab(selected = selectedTab == 2, onClick = { onTabChange(2) },
                text = { Text("Settings", color = if (selectedTab == 2) accentCyan else Color(0xFF8E8E93), fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal) })
        }

        Spacer(Modifier.height(16.dp))

        when (selectedTab) {
            0 -> DashboardTab(
                context = context,
                isLicenseActive = isLicenseActive,
                onNavigateToOrderTypes = onOpenOrderTypes
            )
            1 -> HistoryTab(context)
            2 -> SettingsScreen(context = context, onBack = { /* No-op in tab mode */ })
        }
    }
}

@Composable
fun SubscriptionBadge(isLicenseActive: Boolean) {
    val accentColor = if (isLicenseActive) Color(0xFF00E5FF) else Color(0xFFFF5252)
    val bgColor = if (isLicenseActive) Color(0xFF00E5FF).copy(alpha = 0.1f) else Color(0xFFFF5252).copy(alpha = 0.1f)

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.size(6.dp).background(accentColor, CircleShape))
            Text(
                text = if (isLicenseActive) "LIVE" else "EXPIRED",
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}