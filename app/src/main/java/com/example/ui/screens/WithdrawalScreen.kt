package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.WithdrawalEntity
import com.example.data.payment.GatewayConfigProvider
import com.example.ui.TaskFreeViewModel
import com.example.ui.components.SearchableBankSelectorDialog
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.LocalizationHelper
import com.example.util.SecurityUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawalScreen(
    viewModel: TaskFreeViewModel,
    onBack: () -> Unit,
    onWithdrawalSubmitted: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val wallet by viewModel.userWallet.collectAsState()
    val userWithdrawals by viewModel.userWithdrawals.collectAsState()
    val userBankAccounts by viewModel.userBankAccounts.collectAsState()
    val supportedBanks by viewModel.supportedBanks.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()

    val banks = if (supportedBanks.isNotEmpty()) supportedBanks else SecurityUtils.NIGERIAN_BANKS
    val defaultBank = userBankAccounts.firstOrNull { it.isDefault } ?: userBankAccounts.firstOrNull()

    var selectedSavedAccountId by remember(defaultBank?.id) { mutableStateOf(defaultBank?.id) }
    var selectedBank by remember(defaultBank?.id, banks) {
        val matchingBank = defaultBank?.let { saved ->
            SecurityUtils.findNigerianBank(saved.bankCode, banks)
                ?: banks.firstOrNull { it.name.equals(saved.bankName, ignoreCase = true) }
        }
        mutableStateOf(matchingBank ?: banks.first())
    }
    var showBankSearchDialog by remember { mutableStateOf(false) }

    var amountStr by remember { mutableStateOf("") }
    var accountNumber by remember(defaultBank?.id) { mutableStateOf(defaultBank?.accountNumber ?: "") }
    var resolvedAccountName by remember(defaultBank?.id) { mutableStateOf(defaultBank?.accountName ?: "") }
    var isVerifyingAccount by remember { mutableStateOf(false) }
    var isAccountVerified by remember(defaultBank?.id) { mutableStateOf(defaultBank != null) }
    var saveNewBankAccount by remember { mutableStateOf(true) }
    var isSubmittingWithdrawal by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successWithdrawal by remember { mutableStateOf<WithdrawalEntity?>(null) }

    val systemSettings by viewModel.systemSettings.collectAsState()
    val reAuthRequired by viewModel.reAuthForWithdrawals.collectAsState()
    val currentLaunchMode by viewModel.currentLaunchMode.collectAsState()
    val gatewayConfig = remember { GatewayConfigProvider.currentConfig() }

    var isSandboxTestPayout by remember(currentLaunchMode) { mutableStateOf(false) }
    val sandboxModeActive = currentLaunchMode.allowsSandboxWithdrawals && isSandboxTestPayout

    var showReAuthDialog by remember { mutableStateOf(false) }
    var reAuthPassword by remember { mutableStateOf("") }
    var reAuthError by remember { mutableStateOf<String?>(null) }
    var isVerifyingReAuth by remember { mutableStateOf(false) }
    var pendingWithdrawalAmount by remember { mutableStateOf(0.0) }

    val available = if (sandboxModeActive) (wallet?.sandboxAvailableBalance ?: 0.0) else (wallet?.availableBalance ?: 0.0)
    val minLimit = remember(systemSettings, sandboxModeActive) {
        if (sandboxModeActive) {
            500.0
        } else {
            val raw = systemSettings.firstOrNull { it.key == "min_withdrawal" }?.value
                ?: systemSettings.firstOrNull { it.key == "MIN_WITHDRAWAL_NGN" }?.value
            raw?.toDoubleOrNull()?.coerceAtLeast(500.0) ?: 2000.0
        }
    }

    fun triggerAccountVerification(accNum: String, bankCode: String) {
        if (accNum.length == 10 && accNum.all { it.isDigit() }) {
            isVerifyingAccount = true
            isAccountVerified = false
            errorMessage = null
            viewModel.verifyBankAccount(
                bankCode = bankCode,
                accountNumber = accNum,
                onSuccess = { name ->
                    resolvedAccountName = name
                    isVerifyingAccount = false
                    isAccountVerified = true
                    errorMessage = null
                },
                onError = { err ->
                    isVerifyingAccount = false
                    isAccountVerified = false
                    resolvedAccountName = ""
                    errorMessage = err
                }
            )
        } else {
            isVerifyingAccount = false
            isAccountVerified = false
            resolvedAccountName = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Fixed Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("withdrawal_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = LocalizationHelper.get("withdraw_title", currentLanguage),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = LocalizationHelper.get("withdraw_subtitle", currentLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Payment Provider Integration Status Notice (E14)
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavySecondary,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = if (gatewayConfig.isProductionDisbursementEnabled) GreenAccent else StatusPending,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Payment Gateway (${gatewayConfig.environmentLabel}): ${gatewayConfig.statusSummary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Sandbox Test vs Real Bank Withdrawal Switcher (only shown when sandbox testing is enabled)
            if (currentLaunchMode.allowsSandboxWithdrawals) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (!isSandboxTestPayout) GreenAccent else DarkSurface,
                            border = BorderStroke(1.dp, if (!isSandboxTestPayout) GreenAccent else DarkBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    isSandboxTestPayout = false
                                    errorMessage = null
                                }
                                .testTag("withdrawal_mode_real_tab")
                        ) {
                            Text(
                                text = "Real Bank Payout",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (!isSandboxTestPayout) NavyPrimary else TextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSandboxTestPayout) StatusPending else DarkSurface,
                            border = BorderStroke(1.dp, if (isSandboxTestPayout) StatusPending else DarkBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    isSandboxTestPayout = true
                                    errorMessage = null
                                }
                                .testTag("withdrawal_mode_sandbox_tab")
                        ) {
                            Text(
                                text = "Sandbox Test [TEST ONLY]",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSandboxTestPayout) NavyPrimary else StatusPending,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (sandboxModeActive) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusPending.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StatusPending.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "TEST ONLY: Sandbox payout tests deduct only your simulated Sandbox Balance and never trigger real bank transfers.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusPending,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            // Balance Banner
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, if (sandboxModeActive) StatusPending.copy(alpha = 0.6f) else DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (sandboxModeActive) "Sandbox Balance [TEST ONLY]" else LocalizationHelper.get("available_balance", currentLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sandboxModeActive) StatusPending else TextMuted
                            )
                            Text(
                                text = SecurityUtils.formatNaira(available),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (sandboxModeActive) StatusPending else GreenAccent
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NavySecondary
                        ) {
                            Text(
                                text = "Min: ${SecurityUtils.formatNaira(minLimit)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Payout Request Form
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    border = BorderStroke(1.dp, DarkBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Saved Destination Accounts quick selector
                        if (userBankAccounts.isNotEmpty()) {
                            Text(
                                text = "Saved Destination Accounts",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(userBankAccounts, key = { it.id }) { saved ->
                                    val isChosen = selectedSavedAccountId == saved.id
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isChosen) GreenAccent.copy(alpha = 0.14f) else DarkSurface,
                                        border = BorderStroke(1.dp, if (isChosen) GreenAccent else DarkBorder),
                                        modifier = Modifier
                                            .widthIn(min = 156.dp, max = 210.dp)
                                            .clickable {
                                                selectedSavedAccountId = saved.id
                                                selectedBank = SecurityUtils.findNigerianBank(saved.bankCode, banks)
                                                    ?: banks.firstOrNull { it.name.equals(saved.bankName, ignoreCase = true) }
                                                    ?: banks.first()
                                                accountNumber = saved.accountNumber
                                                resolvedAccountName = saved.accountName
                                                isAccountVerified = true
                                                isVerifyingAccount = false
                                                errorMessage = null
                                            }
                                            .testTag("saved_destination_${saved.id}")
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = saved.bankName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isChosen) GreenAccent else TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (saved.isDefault) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Preferred",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = GreenAccent,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = SecurityUtils.maskAccountNumber(saved.accountNumber),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }

                                item {
                                    val isCustom = selectedSavedAccountId == null
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isCustom) GreenAccent.copy(alpha = 0.14f) else DarkSurface,
                                        border = BorderStroke(1.dp, if (isCustom) GreenAccent else DarkBorder),
                                        modifier = Modifier
                                            .clickable {
                                                selectedSavedAccountId = null
                                                accountNumber = ""
                                                resolvedAccountName = ""
                                                isAccountVerified = false
                                                errorMessage = null
                                                showBankSearchDialog = true
                                            }
                                            .testTag("use_other_bank_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Other Bank",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = GreenAccent
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // Searchable Bank Selector Field
                        Text("Destination Bank", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DarkSurface,
                            border = BorderStroke(1.dp, DarkBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showBankSearchDialog = true }
                                .testTag("bank_selector_field")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.AccountBalance, null, tint = GreenAccent, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = selectedBank.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${selectedBank.category} • Code: ${selectedBank.paystackCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Search",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GreenAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Default.Search, contentDescription = "Search Nigerian banks", tint = GreenAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Account Number Input
                        OutlinedTextField(
                            value = accountNumber,
                            onValueChange = { input ->
                                if (input.length <= 10 && input.all { it.isDigit() }) {
                                    accountNumber = input
                                    selectedSavedAccountId = userBankAccounts.firstOrNull {
                                        it.accountNumber == input &&
                                            SecurityUtils.resolvePaystackBankCode(it.bankCode) == selectedBank.paystackCode
                                    }?.id
                                    triggerAccountVerification(input, selectedBank.code)
                                }
                            },
                            label = { Text("Account Number (10 Digits)", color = TextSecondary) },
                            placeholder = { Text("0123456789", color = TextMuted) },
                            trailingIcon = {
                                if (accountNumber.length == 10 && !isVerifyingAccount) {
                                    TextButton(onClick = { triggerAccountVerification(accountNumber, selectedBank.code) }) {
                                        Text("Verify", color = GreenAccent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdrawal_account_input"),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DarkSurface,
                                unfocusedContainerColor = DarkSurface,
                                focusedBorderColor = GreenAccent,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Bank Account Name Auto-verification State
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isAccountVerified) GreenAccent.copy(alpha = 0.12f) else DarkSurface,
                            border = BorderStroke(1.dp, if (isAccountVerified) GreenAccent else DarkBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isVerifyingAccount) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = GreenAccent
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Verifying with Paystack / NIBSS Gateway...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                } else if (isAccountVerified && resolvedAccountName.isNotBlank()) {
                                    Icon(Icons.Default.CheckCircle, null, tint = GreenAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("Verified Account Holder:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        Text(
                                            text = resolvedAccountName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = GreenAccent
                                        )
                                    }
                                } else {
                                    Icon(Icons.Default.Info, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Enter 10-digit NUBAN number to verify account holder name",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }

                        if (selectedSavedAccountId == null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { saveNewBankAccount = !saveNewBankAccount },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = saveNewBankAccount,
                                    onCheckedChange = { saveNewBankAccount = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = GreenAccent,
                                        checkmarkColor = NavyPrimary,
                                        uncheckedColor = TextMuted
                                    )
                                )
                                Text(
                                    text = "Save verified account for future withdrawals",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Amount Input
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = {
                                amountStr = it
                                errorMessage = null
                            },
                            label = { Text("Withdrawal Amount (₦)", color = TextSecondary) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdrawal_amount_input"),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DarkSurface,
                                unfocusedContainerColor = DarkSurface,
                                focusedBorderColor = GreenAccent,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )

                        // Quick Amount Chips
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = amountStr == minLimit.toInt().toString(),
                                onClick = { amountStr = minLimit.toInt().toString() },
                                label = { Text("${SecurityUtils.formatNaira(minLimit)} (Min)", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(containerColor = DarkSurface, labelColor = TextSecondary)
                            )
                            FilterChip(
                                selected = amountStr == "5000",
                                onClick = { amountStr = "5000" },
                                label = { Text("₦5,000", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(containerColor = DarkSurface, labelColor = TextSecondary)
                            )
                            FilterChip(
                                selected = amountStr == available.toInt().toString(),
                                onClick = { amountStr = available.toInt().toString() },
                                label = { Text("Max Available", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(containerColor = DarkSurface, labelColor = GreenAccent)
                            )
                        }

                        errorMessage?.let { err ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(err, color = StatusRejected, style = MaterialTheme.typography.bodySmall)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Submit Button
                        val inputAmount = amountStr.toDoubleOrNull() ?: 0.0
                        val canSubmit = !isSubmittingWithdrawal && isAccountVerified && inputAmount >= minLimit && inputAmount <= available

                        Button(
                            onClick = {
                                if (isSubmittingWithdrawal) return@Button
                                if (inputAmount < minLimit) {
                                    errorMessage = "Minimum withdrawal limit is ${SecurityUtils.formatNaira(minLimit)}."
                                    return@Button
                                }
                                if (inputAmount > available) {
                                    errorMessage = "Amount exceeds available balance (₦$available)."
                                    return@Button
                                }
                                if (!isAccountVerified || resolvedAccountName.isBlank()) {
                                    errorMessage = "Please enter and verify a valid 10-digit bank account."
                                    return@Button
                                }

                                if (sandboxModeActive) {
                                    isSubmittingWithdrawal = true
                                    viewModel.requestSandboxWithdrawal(
                                        amount = inputAmount,
                                        bankName = selectedBank.name,
                                        accNumber = accountNumber,
                                        accName = resolvedAccountName,
                                        bankCode = selectedBank.code,
                                        onSuccess = { wth ->
                                            isSubmittingWithdrawal = false
                                            successWithdrawal = wth
                                        },
                                        onError = { err ->
                                            isSubmittingWithdrawal = false
                                            errorMessage = err
                                        }
                                    )
                                } else if (reAuthRequired) {
                                    pendingWithdrawalAmount = inputAmount
                                    reAuthPassword = ""
                                    reAuthError = null
                                    showReAuthDialog = true
                                } else {
                                    isSubmittingWithdrawal = true
                                    viewModel.requestWithdrawal(
                                        amount = inputAmount,
                                        bankName = selectedBank.name,
                                        accNumber = accountNumber,
                                        accName = resolvedAccountName,
                                        bankCode = selectedBank.code,
                                        saveBankToProfile = saveNewBankAccount && (selectedSavedAccountId == null),
                                        onSuccess = { wth ->
                                            isSubmittingWithdrawal = false
                                            successWithdrawal = wth
                                        },
                                        onError = { err ->
                                            isSubmittingWithdrawal = false
                                            errorMessage = err
                                        }
                                    )
                                }
                            },
                            enabled = canSubmit,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (sandboxModeActive) StatusPending else GreenAccent,
                                contentColor = NavyPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_withdrawal_button")
                        ) {
                            if (isSubmittingWithdrawal) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NavyPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Submitting...", fontWeight = FontWeight.Bold)
                            } else {
                                Text(
                                    text = if (sandboxModeActive) "Submit Sandbox Withdrawal [TEST ONLY]" else LocalizationHelper.get("submit_payout", currentLanguage),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // History Header
            item {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = LocalizationHelper.get("payout_history", currentLanguage),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            if (userWithdrawals.isEmpty()) {
                item {
                    Text(
                        text = LocalizationHelper.get("no_past_withdrawals", currentLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            } else {
                items(userWithdrawals, key = { it.id }) { wth ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = BorderStroke(1.dp, DarkBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "ID: ${wth.id}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (wth.isSandbox) StatusPending else GreenAccent
                                    )
                                    if (wth.isSandbox) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = StatusPending.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = "TEST ONLY",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = StatusPending,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = when (wth.status) {
                                        "Paid" -> StatusSuccess.copy(alpha = 0.2f)
                                        "Rejected", "Failed" -> StatusRejected.copy(alpha = 0.2f)
                                        else -> StatusPending.copy(alpha = 0.2f)
                                    }
                                ) {
                                    Text(
                                        text = wth.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when (wth.status) {
                                            "Paid" -> StatusSuccess
                                            "Rejected", "Failed" -> StatusRejected
                                            else -> StatusPending
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(SecurityUtils.formatNaira(wth.amount), fontWeight = FontWeight.Bold, color = GreenAccent)
                                    Text(
                                        text = "${wth.bankName} • ${SecurityUtils.maskAccountNumber(wth.accountNumber)} (${wth.accountName})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Text(SecurityUtils.formatDateShort(wth.requestedAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }

                            if (!wth.paymentReference.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (wth.status == "Paid") "Ref: ${wth.paymentReference}" else "Transfer Ref: ${wth.paymentReference} (Awaiting Confirmation)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (wth.status == "Paid") GreenAccent else StatusPending
                                )
                            } else if ((wth.status == "Rejected" || wth.status == "Failed") && !wth.rejectionReason.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Reason: ${wth.rejectionReason} (Auto-refunded)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusRejected
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBankSearchDialog) {
        SearchableBankSelectorDialog(
            banks = banks,
            selectedBank = selectedBank,
            isSyncedWithPaystack = gatewayConfig.hasSecretKey,
            onBankSelected = { chosen ->
                selectedBank = chosen
                selectedSavedAccountId = userBankAccounts.firstOrNull {
                    it.accountNumber == accountNumber &&
                        SecurityUtils.resolvePaystackBankCode(it.bankCode) == chosen.paystackCode
                }?.id
                showBankSearchDialog = false
                if (accountNumber.length == 10 && selectedSavedAccountId == null) {
                    triggerAccountVerification(accountNumber, chosen.code)
                }
            },
            onDismiss = { showBankSearchDialog = false }
        )
    }

    if (showReAuthDialog) {
        AlertDialog(
            onDismissRequest = { if (!isVerifyingReAuth && !isSubmittingWithdrawal) showReAuthDialog = false },
            containerColor = NavyCard,
            title = {
                Text("Confirm Payout Identity", fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your account password to authorize withdrawing ${SecurityUtils.formatNaira(pendingWithdrawalAmount)} to $resolvedAccountName (${selectedBank.name}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = reAuthPassword,
                        onValueChange = {
                            reAuthPassword = it
                            reAuthError = null
                        },
                        label = { Text("Account Password", color = TextSecondary) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkSurface,
                            unfocusedContainerColor = DarkSurface,
                            focusedBorderColor = GreenAccent,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    reAuthError?.let {
                        Text(it, color = StatusRejected, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isVerifyingReAuth || isSubmittingWithdrawal) return@Button
                        if (reAuthPassword.isBlank()) {
                            reAuthError = "Password is required."
                            return@Button
                        }
                        isVerifyingReAuth = true
                        viewModel.verifyWithdrawalPassword(
                            password = reAuthPassword,
                            onVerified = {
                                isVerifyingReAuth = false
                                showReAuthDialog = false
                                isSubmittingWithdrawal = true
                                viewModel.requestWithdrawal(
                                    amount = pendingWithdrawalAmount,
                                    bankName = selectedBank.name,
                                    accNumber = accountNumber,
                                    accName = resolvedAccountName,
                                    bankCode = selectedBank.code,
                                    saveBankToProfile = saveNewBankAccount && (selectedSavedAccountId == null),
                                    onSuccess = { wth ->
                                        isSubmittingWithdrawal = false
                                        successWithdrawal = wth
                                    },
                                    onError = { err ->
                                        isSubmittingWithdrawal = false
                                        errorMessage = err
                                    }
                                )
                            },
                            onError = { err ->
                                isVerifyingReAuth = false
                                reAuthError = err
                            }
                        )
                    },
                    enabled = !isVerifyingReAuth && !isSubmittingWithdrawal,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text(if (isVerifyingReAuth) "Verifying..." else "Authorize Payout", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { if (!isVerifyingReAuth && !isSubmittingWithdrawal) showReAuthDialog = false }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Success Modal showing WD-XXXXX
    successWithdrawal?.let { wth ->
        AlertDialog(
            onDismissRequest = {
                successWithdrawal = null
                onWithdrawalSubmitted()
            },
            containerColor = NavyCard,
            icon = { Icon(Icons.Default.CheckCircle, null, tint = GreenAccent, modifier = Modifier.size(46.dp)) },
            title = { Text("Withdrawal Request Submitted!", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "Your payout request is now in Processing state. Funds are safely escrowed from your available balance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(8.dp), color = NavySecondary, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Withdrawal ID: ${wth.id}", fontWeight = FontWeight.Bold, color = GreenAccent, style = MaterialTheme.typography.bodyMedium)
                            Text("Amount: ${SecurityUtils.formatNaira(wth.amount)}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                            Text("Bank: ${wth.bankName} (${SecurityUtils.maskAccountNumber(wth.accountNumber)})", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                            Text("Account Holder: ${wth.accountName}", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                            Text("Status: ${wth.status}", color = StatusPending, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        successWithdrawal = null
                        onWithdrawalSubmitted()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent, contentColor = NavyPrimary)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
