package com.example.acceptor

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@Composable
fun LicenseScreen(context: Context, onLoginSuccess: () -> Unit) {
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Google Sign-In Logic
    val credentialManager = remember { CredentialManager.create(context) }
    val handleGoogleSignIn = {
        scope.launch {
            isLoading = true
            errorMsg = null
            try {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(context.getString(R.string.default_web_client_id))
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(context, request)
                val credential = result.credential

                if (credential is GoogleIdTokenCredential) {
                    val idToken = credential.idToken
                    val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)

                    FirebaseAuth.getInstance().signInWithCredential(firebaseCredential)
                        .addOnCompleteListener { task ->
                            isLoading = false
                            if (task.isSuccessful) {
                                val user = FirebaseAuth.getInstance().currentUser
                                val rawEmail = user?.email ?: ""
                                val safeEmailId = rawEmail.lowercase().replace("@", "_at_").replace(".", "_")
                                val identifier = if (safeEmailId.isNotEmpty()) safeEmailId else (user?.uid ?: "")

                                LicenseManager.savePhone(context, identifier)
                                onLoginSuccess()
                            } else {
                                errorMsg = "Google Sign-In failed: ${task.exception?.message}"
                            }
                        }
                } else {
                    isLoading = false
                    errorMsg = "Invalid Google credential type."
                }
            } catch (e: Exception) {
                isLoading = false
                errorMsg = "Google Sign-In failed: ${e.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    val bgColor = Color(0xFF09090B)
    val surfaceColor = Color(0xFF141419)
    val accentCyan = Color(0xFF00E5FF)
    val textMuted = Color(0xFF8E8E93)

    Column(
        modifier = Modifier.fillMaxSize().background(bgColor).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🛵", fontSize = 64.sp)
        Spacer(Modifier.height(16.dp))
        Text("Rider Accept", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text("Premium Auto-Accept", color = accentCyan, fontSize = 14.sp, fontWeight = FontWeight.Medium)

        Spacer(Modifier.height(48.dp))

        // --- GOOGLE LOGIN BUTTON ---
        Button(
            onClick = { handleGoogleSignIn() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
            } else {
                Text("G", color = Color(0xFFDB4437), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(Modifier.width(12.dp))
                Text("Continue with Google", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(12.dp))

        // --- CONTINUE AS GUEST BUTTON ---
        OutlinedButton(
            onClick = {
                isLoading = true
                errorMsg = null
                FirebaseAuth.getInstance().signInAnonymously()
                    .addOnCompleteListener { task ->
                        isLoading = false
                        if (task.isSuccessful) {
                            val user = FirebaseAuth.getInstance().currentUser
                            val guestId = user?.uid ?: "guest_${System.currentTimeMillis()}"
                            LicenseManager.clearGuestTrial(context)
                            LicenseManager.startGuestTrialIfNeeded(context)
                            LicenseManager.savePhone(context, guestId)
                            onLoginSuccess()
                        } else {
                            errorMsg = "Guest login failed: ${task.exception?.message}"
                        }
                    }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, accentCyan),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = accentCyan),
            enabled = !isLoading
        ) {
            Text("Continue as guest", color = accentCyan, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        if (errorMsg != null) {
            Spacer(Modifier.height(12.dp))
            Text(errorMsg!!, color = Color(0xFFFF5252), fontSize = 13.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(24.dp))
        Text("OR", color = textMuted, fontSize = 12.sp)
        Spacer(Modifier.height(24.dp))

        // --- PHONE LOGIN SECTION ---
        if (verificationId == null) {
            Text("Enter your mobile number to login", color = textMuted, fontSize = 14.sp)
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = phoneInput,
                onValueChange = { phoneInput = it.filter { char -> char.isDigit() }.take(10); errorMsg = null },
                label = { Text("Mobile Number", color = textMuted) },
                leadingIcon = { Text("🇮🇳 +91", modifier = Modifier.padding(start = 12.dp), color = Color.White, fontWeight = FontWeight.Bold) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = accentCyan, unfocusedBorderColor = Color(0xFF2C2C35),
                    focusedContainerColor = surfaceColor, unfocusedContainerColor = surfaceColor,
                    cursorColor = accentCyan
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    if (phoneInput.length < 10) { errorMsg = "Enter valid 10-digit number"; return@Button }
                    isLoading = true
                    val formattedPhone = "+91$phoneInput"
                    val options = PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
                        .setPhoneNumber(formattedPhone)
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(context as Activity)
                        .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                                isLoading = false
                                signInWithCredential(credential, context, onLoginSuccess, { isLoading = it })
                            }
                            override fun onVerificationFailed(e: FirebaseException) {
                                isLoading = false
                                errorMsg = "Failed: ${e.message}"
                            }
                            override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                                isLoading = false
                                verificationId = id
                            }
                        })
                        .build()
                    PhoneAuthProvider.verifyPhoneNumber(options)
                },
                enabled = !isLoading && phoneInput.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentCyan)
            ) {
                if (isLoading) CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
                else Text("Send OTP", fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 16.sp)
            }
        } else {
            // STEP 2: ENTER OTP
            Text("Enter the 6-digit OTP sent to +91$phoneInput", color = textMuted, fontSize = 14.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))

            OutlinedTextField(
                value = otpInput,
                onValueChange = {
                    otpInput = it.filter { char -> char.isDigit() }.take(6)
                    errorMsg = null
                },
                label = { Text("6-digit OTP", color = textMuted) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = accentCyan, unfocusedBorderColor = Color(0xFF2C2C35),
                    focusedContainerColor = surfaceColor, unfocusedContainerColor = surfaceColor,
                    cursorColor = accentCyan
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
            )

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    if (otpInput.length < 6) { errorMsg = "Enter valid 6-digit OTP"; return@Button }
                    isLoading = true
                    val credential = PhoneAuthProvider.getCredential(verificationId!!, otpInput)
                    signInWithCredential(credential, context, onLoginSuccess, { isLoading = it })
                },
                enabled = !isLoading && otpInput.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentCyan)
            ) {
                if (isLoading) CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
                else Text("Verify & Login", fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 16.sp)
            }

            Spacer(Modifier.height(16.dp))
            TextButton(onClick = { verificationId = null; otpInput = "" }) {
                Text("Change Mobile Number", color = textMuted, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// 🟢 UPDATED HELPER FUNCTION (Passes isLoading setter)
private fun signInWithCredential(
    credential: PhoneAuthCredential,
    context: Context,
    onLoginSuccess: () -> Unit,
    setLoading: (Boolean) -> Unit // <-- Added this
) {
    FirebaseAuth.getInstance().signInWithCredential(credential)
        .addOnCompleteListener { task ->
            setLoading(false) // 🟢 STOP LOADING HERE

            if (task.isSuccessful) {
                val user = FirebaseAuth.getInstance().currentUser
                val phone = user?.phoneNumber?.replace("+91", "") ?: ""

                LicenseManager.savePhone(context, phone)
                onLoginSuccess()
            } else {
                Toast.makeText(context, "Invalid OTP: ${task.exception?.message}", Toast.LENGTH_LONG).show()
            }
        }
}