
package com.chorly.app.ui.points

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chorly.app.data.family.FamilyMemberResponse
import com.chorly.app.data.family.FamilyRatingResponse
import com.chorly.app.data.family.PointsHistoryResponse
import com.chorly.app.data.remote.FamilyApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PointsUiState(
    val isLoading: Boolean = false,
    val ratings: List<FamilyRatingResponse> = emptyList(),
    val history: List<PointsHistoryResponse> = emptyList(),
    val members: List<FamilyMemberResponse> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class PointsViewModel @Inject constructor(
    private val familyApi: FamilyApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(PointsUiState())
    val uiState: StateFlow<PointsUiState> = _uiState.asStateFlow()

    fun load(familyGroupId: Long) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null
            )

            try {
                val ratings = familyApi.getRating(familyGroupId)
                val history = familyApi.getPointsHistory(familyGroupId)
                val members = familyApi.getMembers(familyGroupId)

                _uiState.value = PointsUiState(
                    isLoading = false,
                    ratings = ratings,
                    history = history,
                    members = members
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Не удалось загрузить очки"
                )
            }
        }
    }
}
