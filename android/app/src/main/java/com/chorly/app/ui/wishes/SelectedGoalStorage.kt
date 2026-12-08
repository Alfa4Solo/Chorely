
package com.chorly.app.data.wishes

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private val Context.selectedGoalDataStore by preferencesDataStore(
    name = "selected_goal"
)

@Singleton
class SelectedGoalStorage @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private fun goalKey(userId: Long) =
        longPreferencesKey("selected_goal_$userId")

    suspend fun saveGoal(userId: Long, wishId: Long) {
        context.selectedGoalDataStore.edit { preferences ->
            preferences[goalKey(userId)] = wishId
        }
    }

    suspend fun getGoal(userId: Long): Long? {
        return context.selectedGoalDataStore.data.first()[goalKey(userId)]
    }

    suspend fun clearGoal(userId: Long) {
        context.selectedGoalDataStore.edit { preferences ->
            preferences.remove(goalKey(userId))
        }
    }
}
