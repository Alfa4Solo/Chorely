package com.chorly.app.ui.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chorly.app.data.remote.HealthApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
data class HealthUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean? = null,
    val error: String? = null
)


@HiltViewModel
class HealthViewModel @Inject constructor(
    private val healthApi: HealthApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(HealthUiState())

    val uiState: StateFlow<HealthUiState> = _uiState.asStateFlow()

    fun checkHealth() {
        viewModelScope.launch {
            _uiState.value = HealthUiState(isLoading = true)

            try {
                val isHealthy = healthApi.checkHealth()

                _uiState.value = if (isHealthy) {
                    HealthUiState(isSuccess = true)
                } else {
                    HealthUiState(error = "Сервер временно недоступен")
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {
                _uiState.value = HealthUiState(
                    error = exception.message ?: "Не удалось подключиться к серверу"
                )
            }
        }
    }
}