
package com.chorly.app.data.wishes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chorly.app.data.remote.AuthApi
import com.chorly.app.data.remote.WishApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WishesUiState(
    val isLoading: Boolean = false,
    val userId: Long? = null,
    val familyGroupId: Long? = null,
    val isParent: Boolean = false,
    val wishes: List<WishResponse> = emptyList(),
    val selectedGoal: WishResponse? = null,
    val error: String? = null
)

@HiltViewModel
class WishViewModel @Inject constructor(
    private val wishApi: WishApi,
    private val authApi: AuthApi,
    private val selectedGoalStorage: SelectedGoalStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(WishesUiState())
    val uiState: StateFlow<WishesUiState> = _uiState.asStateFlow()

    fun loadWishes() {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null
            )

            try {
                val profile = authApi.getCurrentUser()
                val familyId = profile.familyGroupId
                    ?: throw IllegalStateException("Ты пока не состоишь в семье")

                val wishes = wishApi.getWishes(familyId)
                val savedGoalId = selectedGoalStorage.getGoal(profile.userId)

                val selectedGoal = wishes.firstOrNull {
                    it.wishId == savedGoalId &&
                            it.status.equals("approved", ignoreCase = true)
                }

                _uiState.value = WishesUiState(
                    userId = profile.userId,
                    familyGroupId = familyId,
                    isParent = profile.role.equals("parent", ignoreCase = true),
                    wishes = wishes,
                    selectedGoal = selectedGoal
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = exception.message ?: "Не удалось загрузить желания"
                )
            }
        }
    }

    fun createWish(
        title: String,
        description: String,
        price: Int,
        onSuccess: () -> Unit = {}
    ) {
        val familyId = _uiState.value.familyGroupId
        if (familyId == null) {
            _uiState.value = _uiState.value.copy(
                error = "Не удалось определить семью. Вернись назад и открой желания ещё раз."
            )
            return
        }

        if (_uiState.value.isLoading) return
        if (title.isBlank() || price !in 1..100000) {
            _uiState.value = _uiState.value.copy(error = "Проверь название и стоимость желания")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null
            )

            try {
                wishApi.createWish(
                    CreateWishRequest(
                        familyGroupId = familyId,
                        title = title.trim(),
                        description = description.trim().ifBlank { null },
                        price = price
                    )
                )
                loadWishesAfterAction()
                onSuccess()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = exception.message ?: "Не удалось создать желание"
                )
            }
        }
    }

    fun updateWish(
        wishId: Long,
        title: String,
        description: String,
        price: Int,
        onSuccess: () -> Unit = {}
    ) {
        val state = _uiState.value
        val userId = state.userId
        val wish = state.wishes.firstOrNull { it.wishId == wishId }

        if (state.isParent || userId == null || wish == null ||
            wish.createdBy != userId ||
            !wish.status.equals("pending", ignoreCase = true)
        ) {
            _uiState.value = state.copy(
                error = "Можно редактировать только своё желание, которое ещё на проверке"
            )
            return
        }

        if (state.isLoading) return
        if (title.isBlank() || price !in 1..100000) {
            _uiState.value = state.copy(error = "Проверь название и стоимость желания")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                wishApi.updateWish(
                    wishId = wishId,
                    request = UpdateWishRequest(
                        title = title.trim(),
                        description = description.trim().ifBlank { null },
                        price = price
                    )
                )
                loadWishesAfterAction()
                onSuccess()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = exception.message ?: "Не удалось сохранить изменения"
                )
            }
        }
    }

    fun approveWish(wishId: Long) {
        performWishAction {
            wishApi.approveWish(wishId)
        }
    }

    fun rejectWish(wishId: Long) {
        performWishAction {
            wishApi.rejectWish(wishId)
        }
    }

    fun selectGoal(wishId: Long, onSelected: () -> Unit = {}) {
        val state = _uiState.value
        val userId = state.userId ?: return

        val wish = state.wishes.firstOrNull {
            it.wishId == wishId &&
                    it.status.equals("approved", ignoreCase = true)
        } ?: return

        viewModelScope.launch {
            try {
                selectedGoalStorage.saveGoal(userId, wishId)
                _uiState.value = _uiState.value.copy(
                    selectedGoal = wish,
                    error = null
                )
                onSelected()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = exception.message ?: "Не удалось сохранить цель"
                )
            }
        }
    }

    fun clearGoal() {
        val userId = _uiState.value.userId ?: return

        viewModelScope.launch {
            try {
                selectedGoalStorage.clearGoal(userId)
                _uiState.value = _uiState.value.copy(
                    selectedGoal = null,
                    error = null
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = exception.message ?: "Не удалось убрать цель"
                )
            }
        }
    }

    private fun performWishAction(
        action: suspend () -> WishResponse
    ) {
        if (_uiState.value.isLoading || !_uiState.value.isParent) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null
            )

            try {
                action()
                loadWishesAfterAction()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = exception.message ?: "Не удалось обновить желание"
                )
            }
        }
    }

    private suspend fun loadWishesAfterAction() {
        val familyId = _uiState.value.familyGroupId ?: return
        val wishes = wishApi.getWishes(familyId)
        val userId = _uiState.value.userId

        val savedGoalId = userId?.let {
            selectedGoalStorage.getGoal(it)
        }

        val selectedGoal = wishes.firstOrNull {
            it.wishId == savedGoalId &&
                    it.status.equals("approved", ignoreCase = true)
        }

        _uiState.value = _uiState.value.copy(
            isLoading = false,
            wishes = wishes,
            selectedGoal = selectedGoal,
            error = null
        )
    }
}
