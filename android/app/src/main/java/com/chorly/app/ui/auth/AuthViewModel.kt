
package com.chorly.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chorly.app.data.auth.TokenStorage
import com.chorly.app.data.auth.UserProfileResponse
import com.chorly.app.data.remote.AuthApi
import dagger.hilt.android.lifecycle.HiltViewModel
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val isNameSaved: Boolean = false,
    val error: String? = null,
    val sessionChecked: Boolean = false,
    val profile: UserProfileResponse? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authApi: AuthApi,
    private val tokenStorage: TokenStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    // Проверка сохранённой авторизации при запуске приложения
    fun restoreSession() {
        val state = _uiState.value
        if (state.isLoading || (state.sessionChecked && state.error == null)) return

        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)

            try {
                val tokens = tokenStorage.getTokens()

                if (tokens == null) {
                    _uiState.value = AuthUiState(
                        sessionChecked = true
                    )
                    return@launch
                }

                // Если access-токен устарел, Ktor попробует
                // автоматически обновить его через refreshTokens.
                val profile = authApi.getCurrentUser()

                _uiState.value = AuthUiState(
                    sessionChecked = true,
                    profile = profile
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val unauthorized = exception is ClientRequestException &&
                    exception.response.status == HttpStatusCode.Unauthorized
                _uiState.value = AuthUiState(
                    sessionChecked = true,
                    error = if (unauthorized) null else {
                        exception.message ?: "Не удалось восстановить вход"
                    }
                )
            }
        }
    }

    // Отправка письма со ссылкой для входа
    fun sendMagicLink(email: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)

            try {
                val success = authApi.sendMagicLink(email)

                _uiState.value = if (success) {
                    AuthUiState(isSuccess = true)
                } else {
                    AuthUiState(error = "Не удалось отправить письмо")
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = AuthUiState(
                    error = exception.message ?: "Ошибка отправки письма"
                )
            }
        }
    }

    // Сохранение имени пользователя на сервере

    // Сохранение имени пользователя на сервере
    fun saveName(name: String) {
        val normalizedName = name.trim()

        if (normalizedName.isBlank() || _uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                isNameSaved = false,
                error = null
            )

            try {
                val updatedProfile = authApi.updateName(normalizedName)

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isNameSaved = true,
                    error = null,
                    sessionChecked = true,
                    profile = updatedProfile
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isNameSaved = false,
                    error = exception.message ?: "Не удалось сохранить имя"
                )
            }
        }
    }


    fun resetState() {
        _uiState.value = AuthUiState()
    }
}
