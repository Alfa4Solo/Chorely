package com.chorly.app.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chorly.app.data.auth.TokenStorage
import com.chorly.app.data.auth.UserProfileResponse
import com.chorly.app.data.family.FamilyMemberResponse
import com.chorly.app.data.remote.AccountDeletionException
import com.chorly.app.data.remote.AuthApi
import com.chorly.app.data.remote.FamilyApi
import com.chorly.app.data.wishes.SelectedGoalStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.authProvider
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountDeletionState(
    val profile: UserProfileResponse? = null,
    val isOwner: Boolean = false,
    val successors: List<FamilyMemberResponse> = emptyList(),
    val isLoading: Boolean = false,
    val deletedOnServer: Boolean = false,
    val isComplete: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class AccountDeletionViewModel @Inject constructor(
    private val authApi: AuthApi,
    private val familyApi: FamilyApi,
    private val tokenStorage: TokenStorage,
    private val httpClient: HttpClient,
    private val selectedGoalStorage: SelectedGoalStorage,
    @param:ApplicationContext private val appContext: Context
) : ViewModel() {
    private val _state = MutableStateFlow(AccountDeletionState())
    val state = _state.asStateFlow()

    fun loadAccount() {
        if (_state.value.isLoading || _state.value.deletedOnServer) return
        _state.value = AccountDeletionState(isLoading = true)
        viewModelScope.launch {
            try {
                _state.value = fetchAccount()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _state.value = AccountDeletionState(error = "Не удалось загрузить данные аккаунта.")
            }
        }
    }

    fun deleteAccount(successorUserId: Long?) {
        val current = _state.value
        val profile = current.profile ?: return
        if (current.isLoading || current.deletedOnServer) return
        if (current.isOwner && current.successors.none { it.userId == successorUserId }) return
        if (!current.isOwner && successorUserId != null) return

        _state.value = current.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                authApi.deleteAccount(successorUserId)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val conflict = exception is AccountDeletionException && exception.status == HttpStatusCode.Conflict
                val message = if (exception is AccountDeletionException) exception.message
                    else "Не удалось удалить аккаунт. Проверьте подключение и повторите попытку."
                _state.value = if (conflict) {
                    try {
                        fetchAccount().copy(error = message)
                    } catch (refreshError: CancellationException) {
                        throw refreshError
                    } catch (_: Exception) {
                        AccountDeletionState(error = message)
                    }
                } else {
                    current.copy(error = message)
                }
                return@launch
            }

            _state.value = AccountDeletionState(profile = profile, deletedOnServer = true, isLoading = true)
            clearLocalAccount(profile.userId)
        }
    }

    fun retryLocalCleanup() {
        val current = _state.value
        val userId = current.profile?.userId ?: return
        if (!current.deletedOnServer || current.isLoading) return
        _state.value = current.copy(isLoading = true, error = null)
        viewModelScope.launch { clearLocalAccount(userId) }
    }

    private suspend fun clearLocalAccount(userId: Long) {
        try {
            httpClient.authProvider<BearerAuthProvider>()?.clearToken()
            tokenStorage.clearTokens()
            selectedGoalStorage.clearGoal(userId)
            appContext.getSharedPreferences("chorly_profile", Context.MODE_PRIVATE).edit()
                .remove("avatar_$userId")
                .remove("avatar_gallery_$userId")
                .apply()
            _state.value = AccountDeletionState(deletedOnServer = true, isComplete = true)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            _state.value = _state.value.copy(
                isLoading = false,
                error = "Аккаунт удалён. Не удалось очистить данные на устройстве."
            )
        }
    }

    private suspend fun fetchAccount(): AccountDeletionState {
        val profile = authApi.getCurrentUser()
        val familyGroupId = profile.familyGroupId ?: return AccountDeletionState(profile = profile)
        if (familyApi.getFamily(familyGroupId).ownerId != profile.userId) {
            return AccountDeletionState(profile = profile)
        }
        val successors = familyApi.getMembers(familyGroupId)
            .filter { it.role == "parent" && it.userId != profile.userId }
        return AccountDeletionState(profile = profile, isOwner = true, successors = successors)
    }
}
