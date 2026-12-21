package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aurexDataStore by preferencesDataStore(name = "aurex_prefs")

class AppPreferences(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val SELECTED_DISTRICT = stringPreferencesKey("selected_district")
        val LANGUAGE = stringPreferencesKey("language")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val RECENTLY_VIEWED = stringPreferencesKey("recently_viewed")
    }

    val onboardingDone: Flow<Boolean> = context.aurexDataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }
    val darkMode: Flow<Boolean> = context.aurexDataStore.data.map { it[Keys.DARK_MODE] ?: false }
    val selectedDistrict: Flow<String> = context.aurexDataStore.data.map { it[Keys.SELECTED_DISTRICT] ?: "Colombo" }
    val language: Flow<String> = context.aurexDataStore.data.map { it[Keys.LANGUAGE] ?: "en" }

    val recentSearches: Flow<List<String>> = context.aurexDataStore.data.map { prefs ->
        prefs[Keys.RECENT_SEARCHES]?.split("|")?.filter { it.isNotBlank() } ?: emptyList()
    }

    val recentlyViewedIds: Flow<List<String>> = context.aurexDataStore.data.map { prefs ->
        prefs[Keys.RECENTLY_VIEWED]?.split("|")?.filter { it.isNotBlank() } ?: emptyList()
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.aurexDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.aurexDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setDistrict(district: String) {
        context.aurexDataStore.edit { it[Keys.SELECTED_DISTRICT] = district }
    }

    suspend fun setLanguage(langCode: String) {
        context.aurexDataStore.edit { it[Keys.LANGUAGE] = langCode }
    }

    suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        context.aurexDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]?.split("|")?.filter { it.isNotBlank() } ?: emptyList()
            val updated = (listOf(trimmed) + current.filterNot { it.equals(trimmed, true) }).take(8)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("|")
        }
    }

    suspend fun clearRecentSearches() {
        context.aurexDataStore.edit { it[Keys.RECENT_SEARCHES] = "" }
    }

    suspend fun recordProductView(productId: String) {
        if (productId.isBlank()) return
        context.aurexDataStore.edit { prefs ->
            val current = prefs[Keys.RECENTLY_VIEWED]?.split("|")?.filter { it.isNotBlank() } ?: emptyList()
            val updated = (listOf(productId) + current.filterNot { it == productId }).take(10)
            prefs[Keys.RECENTLY_VIEWED] = updated.joinToString("|")
        }
    }
}
