package com.example.core.firebase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudSyncDataState {
    data object Loading : CloudSyncDataState
    data class Success(
        val profile: UserCloudProfile?,
        val cloudAccountCount: Int,
        val cloudTransactionCount: Int,
        val cloudLoanCount: Int,
        val cloudReminderCount: Int
    ) : CloudSyncDataState
    data class Error(val message: String) : CloudSyncDataState
}

/**
 * Auth-scoped ViewModel instantiated strictly inside key(user.uid) while signed in.
 * Guarantees zero Firestore snapshot listeners exist when unauthenticated and clean teardown on sign-out.
 */
class CloudSyncViewModel(
    private val repository: FirebaseSyncRepository,
    val userId: String
) : ViewModel() {

    val cloudState: StateFlow<CloudSyncDataState> = combine(
        repository.observeCloudProfile(userId),
        repository.observeCloudAccounts(userId),
        repository.observeCloudTransactions(userId),
        repository.observeCloudLoans(userId),
        repository.observeCloudReminders(userId)
    ) { profile, accounts, txs, loans, reminders ->
        CloudSyncDataState.Success(
            profile = profile,
            cloudAccountCount = accounts.count { !it.systemAccount },
            cloudTransactionCount = txs.size,
            cloudLoanCount = loans.size,
            cloudReminderCount = reminders.size
        ) as CloudSyncDataState
    }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(CloudSyncDataState.Error(error.message ?: "Unable to connect to cloud sync."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(0),
            initialValue = CloudSyncDataState.Loading
        )

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncResult = MutableStateFlow<CloudSyncSummary?>(null)
    val lastSyncResult: StateFlow<CloudSyncSummary?> = _lastSyncResult.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _hasCompletedInitialSync = MutableStateFlow(false)
    val hasCompletedInitialSync: StateFlow<Boolean> = _hasCompletedInitialSync.asStateFlow()

    fun syncNow(
        displayName: String,
        email: String?,
        languageCode: String,
        currencyCode: String,
        silent: Boolean = false,
        onComplete: (Result<CloudSyncSummary>) -> Unit = {}
    ) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            if (!silent) {
                _syncError.value = null
            }
            val result = repository.syncBidirectional(
                displayName = displayName,
                email = email,
                languageCode = languageCode,
                currencyCode = currencyCode
            )
            _isSyncing.value = false
            result
                .onSuccess { summary ->
                    _lastSyncResult.value = summary
                    _syncError.value = null
                    _hasCompletedInitialSync.value = true
                }
                .onFailure { err ->
                    if (!silent) {
                        _syncError.value = err.message ?: "Cloud sync failed."
                    }
                }
            onComplete(result)
        }
    }

    fun clearError() {
        _syncError.value = null
    }
}
