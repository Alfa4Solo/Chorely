
package com.chorly.app.ui.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chorly.app.data.auth.UserProfileResponse
import com.chorly.app.data.family.FamilyJoinPreviewResponse
import com.chorly.app.data.family.FamilyMemberResponse
import com.chorly.app.data.family.FamilyRatingResponse
import com.chorly.app.data.family.FamilyResponse
import com.chorly.app.data.remote.AuthApi
import com.chorly.app.data.remote.FamilyApi
import com.chorly.app.data.remote.FamilyApiException
import dagger.hilt.android.lifecycle.HiltViewModel
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FamilyUiState(
    val isLoading: Boolean = false,
    val family: FamilyResponse? = null,
    val members: List<FamilyMemberResponse> = emptyList(),
    val ratings: List<FamilyRatingResponse> = emptyList(),
    val currentUserId: Long? = null,
    val familyRemoved: Boolean = false,
    val joinPreview: FamilyJoinPreviewResponse? = null,
    val error: String? = null
)

@HiltViewModel
class FamilyViewModel @Inject constructor(
    private val familyApi: FamilyApi,
    private val authApi: AuthApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(FamilyUiState())
    val uiState: StateFlow<FamilyUiState> = _uiState.asStateFlow()

    fun createFamily(name: String) {
        if (name.isBlank() || _uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = FamilyUiState(isLoading = true)

            try {
                val family = familyApi.createFamily(name.trim())
                loadFamilyData(family)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = FamilyUiState(
                    error = exception.message ?: "Не удалось создать семью"
                )
            }
        }
    }

    fun loadCurrentFamily(knownFamilyId: Long? = null) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = FamilyUiState(isLoading = true)

            try {
                val familyId = knownFamilyId ?: authApi.getCurrentUser().familyGroupId

                if (familyId == null) {
                    _uiState.value = FamilyUiState(
                        error = "Ты пока не состоишь в семье"
                    )
                    return@launch
                }

                val family = familyApi.getFamily(familyId)
                loadFamilyData(family)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = FamilyUiState(
                    error = exception.message ?: "Не удалось загрузить семью"
                )
            }
        }
    }

    fun refreshFamilyDetails() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val profile = authApi.getCurrentUser()
                val familyId = profile.familyGroupId
                if (familyId == null) {
                    _uiState.value = FamilyUiState(error = "Ты пока не состоишь в семье")
                    return@launch
                }

                val current = _uiState.value
                if (current.family != null &&
                    (current.currentUserId != profile.userId || current.family.familyGroupId != familyId)
                ) {
                    _uiState.value = FamilyUiState(isLoading = true, currentUserId = profile.userId)
                }

                val family = familyApi.getFamily(familyId)
                val cached = _uiState.value
                if (cached.family != null) {
                    _uiState.value = cached.copy(family = family)
                }
                loadFamilyData(family, currentUserId = profile.userId)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val status = (exception as? ClientRequestException)?.response?.status
                val cached = when (status) {
                    HttpStatusCode.Unauthorized,
                    HttpStatusCode.Forbidden,
                    HttpStatusCode.NotFound -> FamilyUiState()
                    else -> _uiState.value
                }
                _uiState.value = cached.copy(isLoading = false, error = "Не удалось обновить данные семьи")
            }
        }
    }

    fun checkInviteCode(code: String) {
        val normalizedCode = code.trim().uppercase()

        if (_uiState.value.isLoading) return

        if (normalizedCode.length != 8) {
            _uiState.value = FamilyUiState(
                error = "Код должен состоять из 8 символов"
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = FamilyUiState(isLoading = true)

            try {
                val preview = familyApi.previewJoin(normalizedCode)

                _uiState.value = FamilyUiState(
                    joinPreview = preview
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = FamilyUiState(
                    error = exception.message ?: "Не удалось найти семью"
                )
            }
        }
    }

    fun joinFamily(code: String) {
        val normalizedCode = code.trim().uppercase()

        if (_uiState.value.isLoading) return

        val preview = _uiState.value.joinPreview

        if (preview == null) {
            _uiState.value = FamilyUiState(
                error = "Сначала проверьте код приглашения"
            )
            return
        }

        if (normalizedCode.length != 8) {
            _uiState.value = FamilyUiState(
                error = "Код должен состоять из 8 символов"
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = FamilyUiState(
                isLoading = true,
                joinPreview = preview
            )

            try {
                var alreadyInFamily = false

                try {
                    familyApi.joinFamily(normalizedCode)
                } catch (exception: FamilyApiException) {
                    if (exception.code == "ALREADY_IN_FAMILY") {
                        alreadyInFamily = true
                    } else {
                        throw exception
                    }
                }

                val profile: UserProfileResponse = authApi.getCurrentUser()
                val familyId = profile.familyGroupId
                    ?: throw IllegalStateException(
                        "Не удалось получить данные семьи"
                    )

                if (familyId != preview.familyGroupId) {
                    if (alreadyInFamily) {
                        throw IllegalStateException(
                            "Этот аккаунт уже состоит в другой семье."
                        )
                    }

                    throw IllegalStateException(
                        "Сервер вернул данные другой семьи. Попробуйте ещё раз."
                    )
                }

                // Если аккаунт уже был в этой семье,
                // просто загружаем её вместо повторного вступления.
                val family = familyApi.getFamily(familyId)
                loadFamilyData(family)

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = FamilyUiState(
                    error = exception.message
                        ?: "Не удалось присоединиться к семье"
                )
            }
        }
    }

    private suspend fun loadFamilyData(family: FamilyResponse, currentUserId: Long? = null) {
        val members = familyApi.getMembers(family.familyGroupId)
        val ratings = familyApi.getRating(family.familyGroupId)

        _uiState.value = FamilyUiState(
            family = family,
            members = members,
            ratings = ratings,
            currentUserId = currentUserId
        )
    }
    fun updateMemberRole(userId: Long, role: String) {
        val currentState = _uiState.value
        val family = currentState.family ?: return
        val normalizedRole = role.trim().lowercase()

        if (normalizedRole !in listOf("parent", "child")) return
        if (currentState.isLoading) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null
            )

            try {
                familyApi.updateMemberRole(
                    familyGroupId = family.familyGroupId,
                    userId = userId,
                    role = normalizedRole
                )

                loadFamilyData(family)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = exception.message
                        ?: "Не удалось изменить роль участника"
                )
            }
        }
    }
    fun loadFamilyManagement() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.value = FamilyUiState(isLoading = true)
            try {
                _uiState.value = fetchFamilyManagement()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _uiState.value = FamilyUiState(error = "Не удалось загрузить данные семьи")
            }
        }
    }

    fun leaveFamily(successorUserId: Long?, confirmDeletion: Boolean) {
        removeFromFamily { familyGroupId ->
            familyApi.leaveFamily(familyGroupId, successorUserId, confirmDeletion)
        }
    }

    fun deleteFamily() {
        removeFromFamily(familyApi::deleteFamily)
    }

    fun renameFamily(name: String) {
        val state = _uiState.value
        val family = state.family ?: return
        if (state.isLoading || family.ownerId != state.currentUserId) return

        viewModelScope.launch {
            _uiState.value = state.copy(isLoading = true, error = null)
            try {
                val renamed = familyApi.renameFamily(family.familyGroupId, name.trim())
                _uiState.value = state.copy(family = renamed)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val error = (exception as? FamilyApiException)?.message
                    ?: "Не удалось переименовать семью. Попробуйте ещё раз."
                _uiState.value = state.copy(isLoading = false, error = error)
            }
        }
    }

    private fun removeFromFamily(request: suspend (Long) -> Unit) {
        val state = _uiState.value
        val familyGroupId = state.family?.familyGroupId ?: return
        if (state.isLoading) return

        viewModelScope.launch {
            _uiState.value = state.copy(isLoading = true, error = null)
            try {
                request(familyGroupId)
                _uiState.value = FamilyUiState(familyRemoved = true)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val error = (exception as? FamilyApiException)?.message
                    ?: "Не удалось выполнить действие. Попробуйте ещё раз."
                try {
                    val refreshed = fetchFamilyManagement()
                    _uiState.value = if (refreshed.family == null) {
                        FamilyUiState(familyRemoved = true)
                    } else {
                        refreshed.copy(error = error)
                    }
                } catch (refreshError: CancellationException) {
                    throw refreshError
                } catch (_: Exception) {
                    _uiState.value = state.copy(isLoading = false, error = error)
                }
            }
        }
    }

    private suspend fun fetchFamilyManagement(): FamilyUiState {
        val profile = authApi.getCurrentUser()
        val familyGroupId = profile.familyGroupId ?: return FamilyUiState()
        return FamilyUiState(
            family = familyApi.getFamily(familyGroupId),
            members = familyApi.getMembers(familyGroupId),
            currentUserId = profile.userId
        )
    }

    fun clearState() {
        _uiState.value = FamilyUiState()
    }
}
