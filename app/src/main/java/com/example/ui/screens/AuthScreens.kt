package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.TaskFreeViewModel
import com.example.ui.components.GoogleCloudSignInCompactButton
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.GreenEmerald
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AppLanguage
import com.example.util.TaskModelValidator
import java.util.Calendar

@Composable
fun LoginScreen(
    viewModel: TaskFreeViewModel,
    onNavigateToRegister: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    var email by remember { mutableStateOf("user@taskfree.ng") }
    var password by remember { mutableStateOf("User123#") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Top Language Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavySecondary,
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                modifier = Modifier
                    .clickable { viewModel.toggleLanguage() }
                    .testTag("login_language_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Language, null, tint = GreenAccent, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (currentLanguage == AppLanguage.HAUSA) "🇳🇬 Hausa (HA)" else "🇬🇧 English (EN)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = GreenAccent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // App Logo
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(GreenAccent, GreenEmerald))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = NavyPrimary,
                modifier = Modifier.size(38.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (currentLanguage == AppLanguage.HAUSA) "Barka da zuwa TASK FREE" else "Welcome to TASK FREE",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = if (currentLanguage == AppLanguage.HAUSA) {
                "Yi ayyuka masu sauƙi ko na ƙwarewa da ke da tallafi idan akwai su"
            } else {
                "Complete funded easy & skill tasks when available"
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = NavyCard),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    label = { Text("Email Address", color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Default.Email, null, tint = GreenAccent) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DarkBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    label = { Text("Password", color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Default.Lock, null, tint = GreenAccent) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface,
                        focusedBorderColor = GreenAccent,
                        unfocusedBorderColor = DarkBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Forgot Password?",
                        color = GreenAccent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { showForgotPasswordDialog = true }
                            .padding(vertical = 4.dp)
                    )
                }

                errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = err,
                        color = StatusRejected,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        isLoading = true
                        viewModel.login(
                            email = email,
                            pass = password,
                            onSuccess = {
                                isLoading = false
                                onNavigateToHome()
                            },
                            onError = { err ->
                                isLoading = false
                                errorMessage = err
                            }
                        )
                    },
                    enabled = !isLoading && email.isNotBlank() && password.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = if (isLoading) "Signing in..." else "Sign In",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                GoogleCloudSignInCompactButton(
                    isHausa = currentLanguage == AppLanguage.HAUSA,
                    onSignedIn = { onNavigateToHome() },
                    onError = { err -> errorMessage = err }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavySecondary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Demo Earner: user@taskfree.ng • User123#",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Don't have an account? ", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Sign Up",
                color = GreenAccent,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.clickable { onNavigateToRegister() }
            )
        }
    }

    if (showForgotPasswordDialog) {
        var resetEmail by remember { mutableStateOf(email) }
        var resetPhone by remember { mutableStateOf("") }
        var challengeIssued by remember { mutableStateOf(false) }
        var issuedCodePreview by remember { mutableStateOf<String?>(null) }
        var maskedDestination by remember { mutableStateOf("") }
        var enteredCode by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        var resetError by remember { mutableStateOf<String?>(null) }
        var resetSuccess by remember { mutableStateOf(false) }
        var isResetting by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isResetting) showForgotPasswordDialog = false },
            containerColor = NavyCard,
            title = {
                Text(
                    text = when {
                        resetSuccess -> "Password Reset Successful"
                        challengeIssued -> "Verify & Set New Password"
                        else -> "Reset Your Password"
                    },
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (resetSuccess) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Your password has been verified and updated securely. Sign in with your new credentials.",
                            color = StatusSuccess,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else if (!challengeIssued) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Verify both your registered email address and phone number to generate a scoped 6-digit reset code.",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )

                        OutlinedTextField(
                            value = resetEmail,
                            onValueChange = {
                                resetEmail = it
                                resetError = null
                            },
                            label = { Text("Account Email", color = TextSecondary) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = GreenAccent,
                                unfocusedBorderColor = DarkBorder
                            )
                        )

                        OutlinedTextField(
                            value = resetPhone,
                            onValueChange = {
                                resetPhone = it
                                resetError = null
                            },
                            label = { Text("Registered Phone Number", color = TextSecondary) },
                            placeholder = { Text("e.g. 08087654321", color = TextMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = GreenAccent,
                                unfocusedBorderColor = DarkBorder
                            )
                        )

                        resetError?.let {
                            Text(it, color = StatusRejected, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = DarkSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Local Security Verification (No external SMS gateway configured)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Text(
                                    text = "Code for $maskedDestination: ${issuedCodePreview ?: "---"} (valid 10 min)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenAccent
                                )
                            }
                        }

                        OutlinedTextField(
                            value = enteredCode,
                            onValueChange = {
                                enteredCode = it
                                resetError = null
                            },
                            label = { Text("6-Digit Verification Code", color = TextSecondary) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = GreenAccent,
                                unfocusedBorderColor = DarkBorder
                            )
                        )

                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = {
                                newPassword = it
                                resetError = null
                            },
                            label = { Text("New Password (Min 6 chars)", color = TextSecondary) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = GreenAccent,
                                unfocusedBorderColor = DarkBorder
                            )
                        )

                        resetError?.let {
                            Text(it, color = StatusRejected, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                when {
                    resetSuccess -> {
                        Button(
                            onClick = {
                                showForgotPasswordDialog = false
                                email = resetEmail
                                password = newPassword
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                        ) {
                            Text("Sign In Now", fontWeight = FontWeight.Bold)
                        }
                    }
                    !challengeIssued -> {
                        Button(
                            onClick = {
                                if (resetEmail.isBlank() || resetPhone.isBlank()) {
                                    resetError = "Enter both your email and registered phone number."
                                    return@Button
                                }
                                isResetting = true
                                viewModel.requestPasswordResetChallenge(
                                    email = resetEmail,
                                    phone = resetPhone,
                                    onCodeIssued = { challenge ->
                                        isResetting = false
                                        issuedCodePreview = challenge.localVerificationCode
                                        maskedDestination = challenge.maskedDestination
                                        challengeIssued = true
                                        resetError = null
                                    },
                                    onError = { err ->
                                        isResetting = false
                                        resetError = err
                                    }
                                )
                            },
                            enabled = !isResetting,
                            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                        ) {
                            Text(if (isResetting) "Verifying..." else "Request Reset Code", fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Button(
                            onClick = {
                                if (enteredCode.isBlank()) {
                                    resetError = "Enter the 6-digit verification code."
                                    return@Button
                                }
                                if (newPassword.length < 6) {
                                    resetError = "New password must be at least 6 characters."
                                    return@Button
                                }
                                isResetting = true
                                viewModel.verifyAndResetPassword(
                                    email = resetEmail,
                                    phone = resetPhone,
                                    code = enteredCode,
                                    newPass = newPassword,
                                    onSuccess = {
                                        isResetting = false
                                        resetSuccess = true
                                    },
                                    onError = { err ->
                                        isResetting = false
                                        resetError = err
                                    }
                                )
                            },
                            enabled = !isResetting,
                            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                        ) {
                            Text(if (isResetting) "Updating..." else "Verify & Reset", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            dismissButton = {
                if (!resetSuccess) {
                    TextButton(onClick = { if (!isResetting) showForgotPasswordDialog = false }) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
            }
        )
    }
}

@Composable
fun RegisterScreen(
    viewModel: TaskFreeViewModel,
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var referralCode by remember { mutableStateOf("") }
    var birthYearStr by remember { mutableStateOf("") }
    var parentalGuardianName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val birthYearInt = birthYearStr.toIntOrNull()
    val enteredAge = birthYearInt?.let { currentYear - it }
    val isUnderMinimumAge = enteredAge != null && enteredAge < TaskModelValidator.MIN_REGISTRATION_AGE
    val isMinorApplicant = enteredAge != null && enteredAge in TaskModelValidator.MIN_REGISTRATION_AGE until TaskModelValidator.MIN_BANK_WITHDRAWAL_AGE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavySecondary,
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                modifier = Modifier
                    .clickable { viewModel.toggleLanguage() }
                    .testTag("register_language_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Language, null, tint = GreenAccent, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (currentLanguage == AppLanguage.HAUSA) "🇳🇬 Hausa (HA)" else "🇬🇧 English (EN)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = GreenAccent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = if (currentLanguage == AppLanguage.HAUSA) "Buɗe Asusu Kyauta" else "Create Free Account",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = if (currentLanguage == AppLanguage.HAUSA) {
                "Shiga TASK FREE kyauta don ayyuka masu sauƙi da na ƙwarewa na gaskiya"
            } else {
                "Join TASK FREE free for verified easy & skill tasks (never pay any fee)"
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = NavyCard),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(if (currentLanguage == AppLanguage.HAUSA) "Cikakken Suna" else "Full Name", color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Default.Person, null, tint = GreenAccent) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(if (currentLanguage == AppLanguage.HAUSA) "Adireshin Imel" else "Email Address", color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Default.Email, null, tint = GreenAccent) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (currentLanguage == AppLanguage.HAUSA) "Lambar Waya" else "Phone Number", color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Default.Phone, null, tint = GreenAccent) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = birthYearStr,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { it.isDigit() }) {
                            birthYearStr = input
                            errorMessage = null
                        }
                    },
                    label = {
                        Text(
                            text = if (currentLanguage == AppLanguage.HAUSA) "Shekarar Haihuwa (Misali 2002 - Zaɓi)" else "Birth Year (e.g. 2002 • Optional)",
                            color = TextSecondary
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Cake, null, tint = GreenAccent) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )

                if (isUnderMinimumAge) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (currentLanguage == AppLanguage.HAUSA) {
                            "Dole sai shekara ${TaskModelValidator.MIN_REGISTRATION_AGE}+ kafin yin rajista."
                        } else {
                            "Minimum age is ${TaskModelValidator.MIN_REGISTRATION_AGE} years to register safely."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusRejected
                    )
                }

                if (isMinorApplicant) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusPending.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StatusPending.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (currentLanguage == AppLanguage.HAUSA) {
                                "Matashi (13–17): Ana buƙatar sunan iyaye ko waliyyi. Cire kuɗin banki yana buƙatar shekara 18+."
                            } else {
                                "Youth Safeguard (13–17): Parent/guardian approval required. Bank withdrawals remain restricted to 18+."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusPending,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = parentalGuardianName,
                        onValueChange = { parentalGuardianName = it },
                        label = {
                            Text(
                                text = if (currentLanguage == AppLanguage.HAUSA) "Sunan Iyaye / Waliyyi *" else "Parent / Guardian Full Name *",
                                color = TextSecondary
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.FamilyRestroom, null, tint = StatusPending) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (currentLanguage == AppLanguage.HAUSA) "Kalmar Sirri (Akalla haruffa 6)" else "Password (Min 6 characters)", color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Default.Lock, null, tint = GreenAccent) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = referralCode,
                    onValueChange = { referralCode = it },
                    label = { Text(if (currentLanguage == AppLanguage.HAUSA) "Lambar Gayyata (Idan akwai)" else "Referral Code (Optional)", color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Default.Share, null, tint = GreenAccent) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )

                errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = err, color = StatusRejected, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        isLoading = true
                        viewModel.register(
                            fullName = fullName,
                            email = email,
                            phone = phone,
                            pass = password,
                            refCode = referralCode.ifBlank { null },
                            birthYear = birthYearInt,
                            parentalGuardianName = parentalGuardianName.ifBlank { null },
                            onSuccess = {
                                isLoading = false
                                onNavigateToHome()
                            },
                            onError = { err ->
                                isLoading = false
                                errorMessage = err
                            }
                        )
                    },
                    enabled = !isLoading && !isUnderMinimumAge && (!isMinorApplicant || parentalGuardianName.isNotBlank()) &&
                        fullName.isNotBlank() && email.isNotBlank() && password.length >= 6,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = if (isLoading) {
                            if (currentLanguage == AppLanguage.HAUSA) "Ana Buɗe Asusu..." else "Creating Account..."
                        } else {
                            if (currentLanguage == AppLanguage.HAUSA) "Buɗe Asusu Kyauta" else "Create Free Account"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Already registered? ", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Sign In",
                color = GreenAccent,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.clickable { onNavigateToLogin() }
            )
        }
    }
}
