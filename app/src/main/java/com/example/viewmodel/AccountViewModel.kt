package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.requestGoogleReauthCredential
import com.example.data.AccountStatus
import com.example.data.UserAccountProfile
import com.example.data.UserAccountRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "AccountViewModel"

sealed interface AccountProfileUiState {
    data object Loading : AccountProfileUiState
    data class Success(val profile: UserAccountProfile?) : AccountProfileUiState
    data class Error(val message: String) : AccountProfileUiState
}

class AccountViewModel(
    private val repository: UserAccountRepository,
    private val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<AccountProfileUiState> = repository.observeProfile(currentUserId)
        .map<UserAccountProfile?, AccountProfileUiState> { profile ->
            AccountProfileUiState.Success(profile)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing account profile", rootError)
            emit(AccountProfileUiState.Error(rootError.localizedMessage ?: "Failed to load account profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AccountProfileUiState.Loading
        )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    fun clearFeedback() {
        _actionMessage.value = null
        _actionError.value = null
    }

    fun initializeProfileIfNeeded(
        displayName: String,
        email: String,
        privacyAccepted: Boolean,
        dataSaveEnabled: Boolean,
        preferredLanguage: String,
        preferredMode: String
    ) {
        viewModelScope.launch {
            val result = repository.ensureProfileInitialized(
                displayName = displayName,
                email = email,
                privacyAccepted = privacyAccepted,
                dataSaveEnabled = dataSaveEnabled,
                preferredLanguage = preferredLanguage,
                preferredMode = preferredMode
            )
            result.onFailure { e ->
                _actionError.value = e.localizedMessage ?: "Failed to initialize account"
            }
        }
    }

    fun acceptPolicies(dataSaveEnabled: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            _actionError.value = null
            repository.acceptPolicies(currentUserId, dataSaveEnabled)
                .onFailure { e ->
                    _actionError.value = e.localizedMessage ?: "Failed to save policy consent"
                }
            _isBusy.value = false
        }
    }

    fun setDataSaveEnabled(enabled: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            _actionError.value = null
            repository.updateDataSaveEnabled(currentUserId, enabled)
                .onFailure { e ->
                    _actionError.value = e.localizedMessage ?: "Failed to update data save setting"
                }
            _isBusy.value = false
        }
    }

    fun setAccountStatus(status: AccountStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            _actionError.value = null
            repository.updateAccountStatus(currentUserId, status)
                .onFailure { e ->
                    _actionError.value = e.localizedMessage ?: "Failed to update account status"
                }
            _isBusy.value = false
        }
    }

    fun syncPreferencesIfAllowed(languageCode: String, modeWireName: String) {
        val current = (profileState.value as? AccountProfileUiState.Success)?.profile ?: return
        if (current.accountStatus != AccountStatus.ACTIVE.name || !current.dataSaveEnabled) return
        viewModelScope.launch {
            repository.syncPreferences(currentUserId, languageCode, modeWireName)
        }
    }

    fun signOut(credentialManager: CredentialManager) {
        viewModelScope.launch {
            _isBusy.value = true
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state on sign-out: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                }
            }
            _isBusy.value = false
        }
    }

    fun deleteAccountPermanently(
        activityContext: Context,
        credentialManager: CredentialManager,
        onLocalCleanup: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _actionError.value = null
            val user = Firebase.auth.currentUser
            if (user == null || user.uid != currentUserId) {
                _actionError.value = "No active user session found."
                _isBusy.value = false
                return@launch
            }

            // Delete Firestore profile first while auth token is still valid
            val docDelete = repository.deleteProfileDocument(currentUserId)
            if (docDelete.isFailure) {
                _actionError.value = docDelete.exceptionOrNull()?.localizedMessage
                    ?: "Failed to delete cloud account record"
                _isBusy.value = false
                return@launch
            }

            try {
                user.delete().await()
                finalizeLocalDeletion(credentialManager, onLocalCleanup)
            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                // Re-authenticate with Credential Manager, then finish deleting auth user
                val credResult = requestGoogleReauthCredential(activityContext, credentialManager)
                val credential = credResult.getOrNull()
                if (credential == null) {
                    _actionError.value = credResult.exceptionOrNull()?.localizedMessage
                        ?: "Re-authentication cancelled"
                    _isBusy.value = false
                    return@launch
                }
                try {
                    user.reauthenticate(credential).await()
                    repository.deleteProfileDocument(currentUserId)
                    user.delete().await()
                    finalizeLocalDeletion(credentialManager, onLocalCleanup)
                } catch (reauthErr: CancellationException) {
                    throw reauthErr
                } catch (reauthErr: Exception) {
                    Log.e(TAG, "Re-auth account deletion failed", reauthErr)
                    _actionError.value = reauthErr.localizedMessage ?: "Account deletion failed"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Account deletion failed", e)
                _actionError.value = e.localizedMessage ?: "Account deletion failed"
            } finally {
                _isBusy.value = false
            }
        }
    }

    private suspend fun finalizeLocalDeletion(
        credentialManager: CredentialManager,
        onLocalCleanup: () -> Unit
    ) {
        withContext(NonCancellable) {
            runCatching { onLocalCleanup() }
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state after delete: ${e.message}")
            } finally {
                Firebase.auth.signOut()
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
