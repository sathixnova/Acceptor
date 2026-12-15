package com.example.acceptor

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AdminScreen(context: Context, onDismiss: () -> Unit) {
    var phoneInput by remember { mutableStateOf("") }
    val db = FirebaseFirestore.getInstance()

    Dialog(onDismissRequest = onDismiss) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1F3C))) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Admin Panel", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = phoneInput,
                    // Force only numbers to be typed
                    onValueChange = { input ->
                        phoneInput = input.filter { it.isDigit() }.take(10)
                    },
                    label = { Text("User Phone Number") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF29B6F6), unfocusedBorderColor = Color(0xFF1E3A5F)
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { activateUser(db, phoneInput, 1, context) }) { Text("+1 Day") }
                    Button(onClick = { activateUser(db, phoneInput, 3, context) }) { Text("+3 Days") }
                    Button(onClick = { activateUser(db, phoneInput, 7, context) }) { Text("+7 Days") }
                }

                Spacer(Modifier.height(16.dp))
                TextButton(onClick = onDismiss) {
                    Text("Close", color = Color(0xFFFF5252))
                }
            }
        }
    }
}

private fun activateUser(db: FirebaseFirestore, phone: String, days: Int, context: Context) {
    if (phone.length != 10) {
        android.widget.Toast.makeText(context, "Enter a valid 10-digit number", android.widget.Toast.LENGTH_SHORT).show()
        return
    }

    val expiryTime = System.currentTimeMillis() + (days * 24 * 60 * 60 * 1000L)

    // Ensure the document ID matches exactly what LicenseManager checks
    db.collection("licenses").document(phone)
        .set(mapOf("expiry" to expiryTime))
        .addOnSuccessListener {
            android.widget.Toast.makeText(context, "Activated for $days days!", android.widget.Toast.LENGTH_SHORT).show()
        }
        .addOnFailureListener {
            android.widget.Toast.makeText(context, "Error. Check internet.", android.widget.Toast.LENGTH_SHORT).show()
        }
}