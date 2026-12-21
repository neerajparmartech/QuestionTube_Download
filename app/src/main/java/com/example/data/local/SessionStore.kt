package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLang
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserLocation
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gharseva_prefs")

class SessionStore(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val PHONE = stringPreferencesKey("phone")
        val FULL_NAME = stringPreferencesKey("full_name")
        val ROLE = stringPreferencesKey("role")
        val LANG = stringPreferencesKey("lang")
        val STATE = stringPreferencesKey("state")
        val DISTRICT = stringPreferencesKey("district")
        val TEHSIL = stringPreferencesKey("tehsil")
        val CITY_OR_VILLAGE = stringPreferencesKey("city_or_village")
        val LOCALITY = stringPreferencesKey("locality")
        val PINCODE = stringPreferencesKey("pincode")
        val ADDRESS_LINE = stringPreferencesKey("address_line")
        val LAT = doublePreferencesKey("lat")
        val LNG = doublePreferencesKey("lng")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val VOICE_ALERTS_ENABLED = booleanPreferencesKey("voice_alerts_enabled")
    }

    val langFlow: Flow<AppLang> = context.dataStore.data.map { prefs ->
        if (prefs[Keys.LANG] == AppLang.ENGLISH.code) AppLang.ENGLISH else AppLang.HINDI
    }

    val themePreferenceFlow: Flow<ThemePreference> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.THEME_PREFERENCE]) {
            ThemePreference.LIGHT.name -> ThemePreference.LIGHT
            ThemePreference.DARK.name -> ThemePreference.DARK
            else -> ThemePreference.SYSTEM
        }
    }

    val voiceAlertsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.VOICE_ALERTS_ENABLED] ?: true
    }

    val savedLocationFlow: Flow<UserLocation> = context.dataStore.data.map { prefs ->
        UserLocation(
            state = prefs[Keys.STATE].orEmpty(),
            district = prefs[Keys.DISTRICT].orEmpty(),
            tehsil = prefs[Keys.TEHSIL].orEmpty(),
            cityOrVillage = prefs[Keys.CITY_OR_VILLAGE].orEmpty(),
            locality = prefs[Keys.LOCALITY].orEmpty(),
            pincode = prefs[Keys.PINCODE].orEmpty(),
            addressLine = prefs[Keys.ADDRESS_LINE].orEmpty(),
            latitude = prefs[Keys.LAT],
            longitude = prefs[Keys.LNG],
        )
    }

    val sessionFlow: Flow<UserSession?> = context.dataStore.data.map { prefs ->
        val accessToken = prefs[Keys.ACCESS_TOKEN]
        val userId = prefs[Keys.USER_ID]
        if (accessToken.isNullOrBlank() || userId.isNullOrBlank()) {
            null
        } else {
            val lang = if (prefs[Keys.LANG] == AppLang.ENGLISH.code) AppLang.ENGLISH else AppLang.HINDI
            UserSession(
                userId = userId,
                email = prefs[Keys.EMAIL].orEmpty(),
                phone = prefs[Keys.PHONE].orEmpty(),
                fullName = prefs[Keys.FULL_NAME].orEmpty().ifBlank { "GharSeva User" },
                role = UserRole.fromDb(prefs[Keys.ROLE]),
                preferredLang = lang,
                location = UserLocation(
                    state = prefs[Keys.STATE].orEmpty(),
                    district = prefs[Keys.DISTRICT].orEmpty(),
                    tehsil = prefs[Keys.TEHSIL].orEmpty(),
                    cityOrVillage = prefs[Keys.CITY_OR_VILLAGE].orEmpty(),
                    locality = prefs[Keys.LOCALITY].orEmpty(),
                    pincode = prefs[Keys.PINCODE].orEmpty(),
                    addressLine = prefs[Keys.ADDRESS_LINE].orEmpty(),
                    latitude = prefs[Keys.LAT],
                    longitude = prefs[Keys.LNG],
                ),
                accessToken = accessToken,
                refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty(),
            )
        }
    }

    suspend fun getSession(): UserSession? = sessionFlow.first()

    suspend fun saveSession(session: UserSession) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.PHONE] = session.phone
            prefs[Keys.FULL_NAME] = session.fullName
            prefs[Keys.ROLE] = session.role.dbValue
            prefs[Keys.LANG] = session.preferredLang.code
            writeLocation(prefs, session.location)
        }
    }

    suspend fun saveLocation(location: UserLocation) {
        context.dataStore.edit { prefs ->
            writeLocation(prefs, location)
        }
    }

    suspend fun setLanguage(lang: AppLang) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANG] = lang.code
        }
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = preference.name
        }
    }

    suspend fun setVoiceAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.VOICE_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.PHONE)
            prefs.remove(Keys.FULL_NAME)
            prefs.remove(Keys.ROLE)
        }
    }

    private fun writeLocation(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        location: UserLocation,
    ) {
        prefs[Keys.STATE] = location.state
        prefs[Keys.DISTRICT] = location.district
        prefs[Keys.TEHSIL] = location.tehsil
        prefs[Keys.CITY_OR_VILLAGE] = location.cityOrVillage
        prefs[Keys.LOCALITY] = location.locality
        prefs[Keys.PINCODE] = location.pincode
        prefs[Keys.ADDRESS_LINE] = location.addressLine
        if (location.latitude != null) prefs[Keys.LAT] = location.latitude else prefs.remove(Keys.LAT)
        if (location.longitude != null) prefs[Keys.LNG] = location.longitude else prefs.remove(Keys.LNG)
    }
}
