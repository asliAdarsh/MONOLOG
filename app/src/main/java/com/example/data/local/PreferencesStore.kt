package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccentColor
import com.example.data.model.ByokProvider
import com.example.data.model.MonologThemeMode
import com.example.data.model.OpenCodePlan
import com.example.data.model.ProfileFrameStyle
import com.example.data.model.SortOrder
import com.example.data.model.UserPreferences
import com.example.data.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.monologDataStore: DataStore<Preferences> by preferencesDataStore(name = "monolog_prefs")

class PreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.monologDataStore

    private fun keyPrefix(uid: String) = "${uid}_"

    fun observePreferences(uid: String): Flow<UserPreferences> = dataStore.data.map { prefs ->
        val p = keyPrefix(uid)
        UserPreferences(
            displayName = prefs[stringPreferencesKey("${p}display_name")] ?: "Cinema Archivist",
            handle = prefs[stringPreferencesKey("${p}handle")] ?: "@monolog",
            bio = prefs[stringPreferencesKey("${p}bio")]
                ?: "Personal archive of slow cinema, prestige television, and speculative anime.",
            favoriteMedium = prefs[stringPreferencesKey("${p}favorite_medium")] ?: "All",
            avatarDataOrUrl = prefs[stringPreferencesKey("${p}avatar_data_url")] ?: "",
            bannerDataOrUrl = prefs[stringPreferencesKey("${p}banner_data_url")] ?: "",
            profileFrameStyle = ProfileFrameStyle.fromName(prefs[stringPreferencesKey("${p}profile_frame_style")]),
            themeMode = MonologThemeMode.fromName(prefs[stringPreferencesKey("${p}theme")]),
            accentColor = AccentColor.fromName(prefs[stringPreferencesKey("${p}accent_color")]),
            viewMode = ViewMode.fromName(prefs[stringPreferencesKey("${p}view_mode")]),
            grayscaleArtwork = prefs[booleanPreferencesKey("${p}grayscale_artwork")] ?: false,
            compactDensity = prefs[booleanPreferencesKey("${p}compact_density")] ?: false,
            defaultSort = SortOrder.fromName(prefs[stringPreferencesKey("${p}default_sort")]),
            reduceMotion = prefs[booleanPreferencesKey("${p}reduce_motion")] ?: false,
            fontScale = prefs[floatPreferencesKey("${p}font_scale")] ?: 1.0f,
            blurSpoilers = prefs[booleanPreferencesKey("${p}blur_spoilers")] ?: true,
            hideRatingsOnCards = prefs[booleanPreferencesKey("${p}hide_ratings_cards")] ?: false,
            aiMatchThreshold = prefs[intPreferencesKey("${p}ai_threshold")] ?: 35,
            aiIncludePlanToWatch = prefs[booleanPreferencesKey("${p}ai_include_ptw")] ?: true,
            offlineModeEnabled = prefs[booleanPreferencesKey("${p}offline_mode")] ?: false,
            byokProvider = ByokProvider.fromName(prefs[stringPreferencesKey("${p}byok_provider")]),
            openCodePlan = OpenCodePlan.fromName(prefs[stringPreferencesKey("${p}byok_opencode_plan")]),
            byokModel = prefs[stringPreferencesKey("${p}byok_model")] ?: "",
            byokCustomBaseUrl = prefs[stringPreferencesKey("${p}byok_custom_base_url")] ?: "",
        )
    }

    suspend fun updatePreferences(uid: String, prefsModel: UserPreferences) {
        val p = keyPrefix(uid)
        dataStore.edit { prefs ->
            prefs[stringPreferencesKey("${p}display_name")] = prefsModel.displayName
            prefs[stringPreferencesKey("${p}handle")] = prefsModel.handle
            prefs[stringPreferencesKey("${p}bio")] = prefsModel.bio
            prefs[stringPreferencesKey("${p}favorite_medium")] = prefsModel.favoriteMedium
            prefs[stringPreferencesKey("${p}avatar_data_url")] = prefsModel.avatarDataOrUrl
            prefs[stringPreferencesKey("${p}banner_data_url")] = prefsModel.bannerDataOrUrl
            prefs[stringPreferencesKey("${p}profile_frame_style")] = prefsModel.profileFrameStyle.name
            prefs[stringPreferencesKey("${p}theme")] = prefsModel.themeMode.name
            prefs[stringPreferencesKey("${p}accent_color")] = prefsModel.accentColor.name
            prefs[stringPreferencesKey("${p}view_mode")] = prefsModel.viewMode.name
            prefs[booleanPreferencesKey("${p}grayscale_artwork")] = prefsModel.grayscaleArtwork
            prefs[booleanPreferencesKey("${p}compact_density")] = prefsModel.compactDensity
            prefs[stringPreferencesKey("${p}default_sort")] = prefsModel.defaultSort.name
            prefs[booleanPreferencesKey("${p}reduce_motion")] = prefsModel.reduceMotion
            prefs[floatPreferencesKey("${p}font_scale")] = prefsModel.fontScale
            prefs[booleanPreferencesKey("${p}blur_spoilers")] = prefsModel.blurSpoilers
            prefs[booleanPreferencesKey("${p}hide_ratings_cards")] = prefsModel.hideRatingsOnCards
            prefs[intPreferencesKey("${p}ai_threshold")] = prefsModel.aiMatchThreshold
            prefs[booleanPreferencesKey("${p}ai_include_ptw")] = prefsModel.aiIncludePlanToWatch
            prefs[booleanPreferencesKey("${p}offline_mode")] = prefsModel.offlineModeEnabled
            prefs[stringPreferencesKey("${p}byok_provider")] = prefsModel.byokProvider.name
            prefs[stringPreferencesKey("${p}byok_opencode_plan")] = prefsModel.openCodePlan.name
            prefs[stringPreferencesKey("${p}byok_model")] = prefsModel.byokModel
            prefs[stringPreferencesKey("${p}byok_custom_base_url")] = prefsModel.byokCustomBaseUrl
        }
    }

    fun observeSwipeTutorialCompleted(uid: String): Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[booleanPreferencesKey("${keyPrefix(uid)}swipe_tutorial_completed")] ?: false
    }

    suspend fun setSwipeTutorialCompleted(uid: String, completed: Boolean) {
        dataStore.edit { prefs ->
            prefs[booleanPreferencesKey("${keyPrefix(uid)}swipe_tutorial_completed")] = completed
        }
    }

    fun isSeededFlow(uid: String): Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[booleanPreferencesKey("${keyPrefix(uid)}seeded")] ?: false
    }

    suspend fun markSeeded(uid: String, seeded: Boolean = true) {
        dataStore.edit { prefs ->
            prefs[booleanPreferencesKey("${keyPrefix(uid)}seeded")] = seeded
        }
    }
}
