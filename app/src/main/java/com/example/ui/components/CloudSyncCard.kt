package com.example.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.cloud.CloudUiState
import com.example.data.cloud.TaskFreeCloudRepository
import com.example.data.cloud.onGoogleSignInClicked
import com.example.data.cloud.signOutFromCloud
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.local.entity.WithdrawalEntity
import com.example.ui.CloudSyncViewModel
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
import com.example.util.AppLanguage
import com.example.util.SecurityUtils
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private fun getInitializedFirebaseAuth(context: Context): FirebaseAuth? = try {
    if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
} catch (_: Exception) {
    null
}

@Composable
fun CloudSyncCard(
    localUser: UserEntity?,
    currentLanguage: AppLanguage,
    lowDataMode: Boolean,
    wallet: WalletEntity?,
    bankAccounts: List<BankAccountEntity>,
    submissions: List<TaskSubmissionEntity>,
    withdrawals: List<WithdrawalEntity>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val firebaseAuth = remember(context) { getInitializedFirebaseAuth(context) }
    val isHausa = currentLanguage == AppLanguage.HAUSA

    var cloudUser by remember(firebaseAuth) { mutableStateOf<FirebaseUser?>(firebaseAuth?.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                cloudUser = auth.currentUser
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloud_sync_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(
            1.dp,
            if (cloudUser != null) GreenAccent.copy(alpha = 0.45f) else DarkBorder
        )
    ) {
        val activeUser = cloudUser
        if (activeUser == null || activeUser.uid.isBlank()) {
            // Unauthenticated state: NEVER instantiate CloudSyncViewModel or attach Firestore listeners
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(NavySecondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = if (isHausa) "Ajiyar Gajimare" else "Cloud Sync",
                            tint = GreenAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isHausa) "Ajiyar Gajimare (Firebase Cloud)" else "Cloud Backup & Sync (Firebase)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isHausa) {
                                "Haɗa asusunka da Google don adana bayanan banki da ayyuka cikin tsaro."
                            } else {
                                "Sign in with Google to back up your profile, masked banks & submissions securely."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DarkSurface,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isHausa) {
                            "TASK FREE yana ci gaba da aiki a wayarka ko ba tare da shiga Google ba. Ana amfani da Google Sign-In ne kawai don ajiyar gajimare."
                        } else {
                            "Local & Sandbox mode keeps working without signing in. Google Sign-In connects your private Firestore cloud backup."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                authError?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusRejected
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        authError = null
                        isSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isSigningIn = false
                                cloudUser = firebaseAuth?.currentUser
                                Toast.makeText(
                                    context,
                                    if (isHausa) "An haɗa da Google Cloud!" else "Connected to Google Cloud!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onAuthError = { err ->
                                isSigningIn = false
                                authError = err
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isSigningIn = false
                            }
                        )
                    },
                    enabled = !isSigningIn,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GreenAccent,
                        contentColor = NavyPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cloud_google_signin_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = NavyPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isHausa) "Shiga da Google (Cloud Sync)" else "Sign in with Google",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // Authenticated state: Key composition and ViewModel strictly by active Firebase UID
            val uid = activeUser.uid
            key(uid) {
                ConnectedCloudSyncContent(
                    currentUserId = uid,
                    email = activeUser.email ?: "Google Account",
                    displayName = activeUser.displayName,
                    isHausa = isHausa,
                    localUser = localUser,
                    languageCode = currentLanguage.code,
                    lowDataMode = lowDataMode,
                    wallet = wallet,
                    bankAccounts = bankAccounts,
                    submissions = submissions,
                    withdrawals = withdrawals,
                    onSignOut = {
                        signOutFromCloud(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = {
                                cloudUser = null
                                Toast.makeText(
                                    context,
                                    if (isHausa) "An fita daga ajiyar gajimare." else "Signed out of cloud sync.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun ConnectedCloudSyncContent(
    currentUserId: String,
    email: String,
    displayName: String?,
    isHausa: Boolean,
    localUser: UserEntity?,
    languageCode: String,
    lowDataMode: Boolean,
    wallet: WalletEntity?,
    bankAccounts: List<BankAccountEntity>,
    submissions: List<TaskSubmissionEntity>,
    withdrawals: List<WithdrawalEntity>,
    onSignOut: () -> Unit
) {
    val cloudViewModel: CloudSyncViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                CloudSyncViewModel(
                    repository = TaskFreeCloudRepository(firestore),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val cloudStatus by cloudViewModel.cloudStatus.collectAsStateWithLifecycle()
    val isSyncing by cloudViewModel.isSyncing.collectAsStateWithLifecycle()
    val syncMessage by cloudViewModel.syncMessage.collectAsStateWithLifecycle()
    val syncError by cloudViewModel.syncError.collectAsStateWithLifecycle()

    Column(modifier = Modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(GreenAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (cloudStatus is CloudUiState.Error) Icons.Default.CloudOff else Icons.Default.CloudDone,
                        contentDescription = if (isHausa) "An haɗa da gajimare" else "Cloud connected",
                        tint = if (cloudStatus is CloudUiState.Error) StatusRejected else GreenAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isHausa) "An Haɗa da Google Cloud" else "Cloud Sync Connected",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = displayName?.takeIf { it.isNotBlank() }?.let { "$it • $email" } ?: email,
                        style = MaterialTheme.typography.labelSmall,
                        color = GreenAccent
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = GreenAccent.copy(alpha = 0.15f)
            ) {
                Text(
                    text = if (isHausa) "TSARO" else "ACTIVE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = GreenAccent,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (val state = cloudStatus) {
            is CloudUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurface, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = GreenAccent,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isHausa) "Ana karanta bayanan gajimare..." else "Connecting to Firestore cloud...",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
            is CloudUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StatusRejected.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, StatusRejected.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusRejected,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            is CloudUiState.Success -> {
                val counts = state.data
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurface, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isHausa) "Bankuna" else "Banks",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = counts.bankAccountsCount.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isHausa) "Ayyuka" else "Tasks",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = counts.submissionsCount.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isHausa) "Cire Kuɗi" else "Payouts",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = counts.withdrawalsCount.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }

                counts.lastSyncedAtMillis?.let { ts ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isHausa) {
                            "Ajiya ta ƙarshe: ${SecurityUtils.formatDateShort(ts)}"
                        } else {
                            "Last synced: ${SecurityUtils.formatDateShort(ts)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        syncMessage?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = msg,
                style = MaterialTheme.typography.labelSmall,
                color = StatusSuccess
            )
        }

        syncError?.let { err ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = err,
                style = MaterialTheme.typography.labelSmall,
                color = StatusPending
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    cloudViewModel.syncNow(
                        localUser = localUser,
                        languageCode = languageCode,
                        lowDataMode = lowDataMode,
                        wallet = wallet,
                        bankAccounts = bankAccounts,
                        submissions = submissions,
                        withdrawals = withdrawals,
                        isHausa = isHausa
                    )
                },
                enabled = !isSyncing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GreenAccent,
                    contentColor = NavyPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("cloud_sync_now_button")
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = NavyPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isHausa) "Ajiye Yanzu" else "Sync Now",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                enabled = !isSyncing,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("cloud_sign_out_button")
            ) {
                Icon(
                    Icons.Default.Logout,
                    contentDescription = if (isHausa) "Fita daga gajimare" else "Sign out of cloud",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun GoogleCloudSignInCompactButton(
    isHausa: Boolean,
    onSignedIn: () -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = {
            isLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onSignedIn()
                },
                onAuthError = { msg ->
                    isLoading = false
                    onError(msg)
                },
                scope = scope,
                onAuthCancelled = { isLoading = false }
            )
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GreenAccent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("login_google_signin_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = GreenAccent,
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = GreenAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isHausa) "Ci gaba da Google (Cloud Sync)" else "Sign in with Google (Cloud Sync)",
                color = GreenAccent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
