package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudSyncCounts
import com.example.data.cloud.CloudSyncResult
import com.example.data.cloud.CloudUiState
import com.example.data.cloud.TaskFreeCloudRepository
import com.example.data.cloud.unwrapFirestoreCause
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.TaskSubmissionEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.local.entity.WithdrawalEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Per-user cloud sync ViewModel scoped strictly by authenticated Firebase UID.
 * Always instantiate via viewModel(key = currentUserId, factory = viewModelFactory { ... }).
 */
class CloudSyncViewModel(
    private val repository: TaskFreeCloudRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _lastSyncAtMillis = MutableStateFlow<Long?>(null)

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _lastResult = MutableStateFlow<CloudSyncResult?>(null)
    val lastResult: StateFlow<CloudSyncResult?> = _lastResult.asStateFlow()

    val cloudStatus: StateFlow<CloudUiState<CloudSyncCounts>> = combine(
        repository.observeProfile(currentUserId),
        repository.observeWalletSnapshot(currentUserId),
        repository.observeBankAccounts(currentUserId),
        repository.observeSubmissions(currentUserId),
        repository.observeWithdrawals(currentUserId)
    ) { profile, wallet, banks, submissions, withdrawals ->
        CloudSyncCounts(
            bankAccountsCount = banks.size,
            submissionsCount = submissions.size,
            withdrawalsCount = withdrawals.size,
            hasProfile = profile != null,
            hasWalletSnapshot = wallet != null,
            lastSyncedAtMillis = _lastSyncAtMillis.value
                ?: wallet?.updatedAt?.toDate()?.time
                ?: profile?.updatedAt?.toDate()?.time
        )
    }
        .map<CloudSyncCounts, CloudUiState<CloudSyncCounts>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreCause(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cloud sync status", rootError)
            emit(CloudUiState.Error(rootError.message ?: "Failed to sync with cloud"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CloudUiState.Loading
        )

    fun syncNow(
        localUser: UserEntity?,
        languageCode: String,
        lowDataMode: Boolean,
        wallet: WalletEntity?,
        bankAccounts: List<BankAccountEntity>,
        submissions: List<TaskSubmissionEntity>,
        withdrawals: List<WithdrawalEntity>,
        isHausa: Boolean
    ) {
        if (_isSyncing.value) return
        _isSyncing.value = true
        _syncError.value = null
        _syncMessage.value = null

        viewModelScope.launch {
            val result = repository.syncLocalSnapshotToCloud(
                userId = currentUserId,
                localUser = localUser,
                languageCode = languageCode,
                lowDataMode = lowDataMode,
                wallet = wallet,
                bankAccounts = bankAccounts,
                submissions = submissions,
                withdrawals = withdrawals
            )
            _isSyncing.value = false
            result.onSuccess { summary ->
                _lastResult.value = summary
                _lastSyncAtMillis.value = System.currentTimeMillis()
                _syncMessage.value = if (isHausa) {
                    "An adana bayanai a gajimare: bankuna ${summary.syncedBankAccounts}, ayyuka ${summary.syncedSubmissions}, cire kuɗi ${summary.syncedWithdrawals}."
                } else {
                    "Synced to cloud: ${summary.syncedBankAccounts} banks, ${summary.syncedSubmissions} submissions, ${summary.syncedWithdrawals} withdrawals."
                }
            }.onFailure { err ->
                _syncError.value = err.localizedMessage ?: if (isHausa) {
                    "Ba a sami nasarar adana bayanai a gajimare ba."
                } else {
                    "Cloud sync failed. Please try again."
                }
            }
        }
    }

    fun clearBanner() {
        _syncMessage.value = null
        _syncError.value = null
    }

    private companion object {
        const val TAG = "CloudSyncVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
