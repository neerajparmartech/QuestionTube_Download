package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "questiontube_prefs")

class SessionStore(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val USERNAME = stringPreferencesKey("username")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val BIO = stringPreferencesKey("bio")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
    }

    val sessionFlow: Flow<UserSession?> = context.dataStore.data.map { prefs ->
        val accessToken = prefs[Keys.ACCESS_TOKEN]
        val userId = prefs[Keys.USER_ID]
        if (accessToken.isNullOrBlank() || userId.isNullOrBlank()) {
            null
        } else {
            val username = prefs[Keys.USERNAME].orEmpty().ifBlank { "user" }
            UserSession(
                userId = userId,
                email = prefs[Keys.EMAIL].orEmpty(),
                username = username,
                displayName = prefs[Keys.DISPLAY_NAME].orEmpty().ifBlank { username },
                bio = prefs[Keys.BIO].orEmpty().ifBlank { "Learning, sharing and growing every day" },
                accessToken = accessToken,
                refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty(),
            )
        }
    }

    val themePreferenceFlow: Flow<ThemePreference> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.THEME_PREFERENCE]) {
            ThemePreference.LIGHT.name -> ThemePreference.LIGHT
            ThemePreference.DARK.name -> ThemePreference.DARK
            else -> ThemePreference.SYSTEM
        }
    }

    suspend fun getSession(): UserSession? = sessionFlow.first()

    suspend fun saveSession(session: UserSession) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.USERNAME] = session.username
            prefs[Keys.DISPLAY_NAME] = session.displayName
            prefs[Keys.BIO] = session.bio
        }
    }

    suspend fun updateProfileDetails(displayName: String, bio: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName
            prefs[Keys.BIO] = bio
        }
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = preference.name
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.USERNAME)
            prefs.remove(Keys.DISPLAY_NAME)
            prefs.remove(Keys.BIO)
        }
    }
}
