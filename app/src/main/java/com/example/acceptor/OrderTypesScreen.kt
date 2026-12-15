package com.example.acceptor

import android.content.Context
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ALL_ORDER_TYPES = listOf(
    "Bike Boost", "Bike Metro", "Bike", "Parcel", "Auto", "Cab", "Scooter"
)

@Composable
fun OrderTypesScreen(context: Context, onBack: () -> Unit) {
    var enabledTypes by remember { mutableStateOf(FareFilter.getEnabledOrderTypes(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1628))
            .padding(16.dp)
    ) {
        // Header with Back Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
        ) {
            Text(
                text = "⬅",
                fontSize = 24.sp,
                color = Color(0xFF29B6F6),
                modifier = Modifier.clickable { onBack() }
            )
            Spacer(Modifier.width(16.dp))
            Text("Order Types", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        Text(
            "Only checked types get auto-accepted.",
            color = AppColors.textMuted,
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ALL_ORDER_TYPES.forEach { type ->
                val checked = type in enabledTypes
                Card(
                    colors = CardDefaults.cardColors(containerColor = AppColors.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable {
                            val newSet = if (checked) enabledTypes - type else enabledTypes + type
                            enabledTypes = newSet
                            FareFilter.setEnabledOrderTypes(context, newSet)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (checked) {
                            Box(
                                modifier = Modifier.size(24.dp).background(AppColors.accent, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✓", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Surface(
                                color = Color.Transparent,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, AppColors.border),
                                modifier = Modifier.size(24.dp)
                            ) {}
                        }
                        Spacer(Modifier.width(16.dp))
                        Text(
                            type,
                            color = if (checked) AppColors.text else AppColors.textMuted,
                            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }

        // Save and Close Button
        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.success)
        ) {
            Text("Save & Return", fontWeight = FontWeight.Bold)
        }
    }
}