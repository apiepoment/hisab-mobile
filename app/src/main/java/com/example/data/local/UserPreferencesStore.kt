package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.astronomy.PrayerMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hisabDataStore: DataStore<Preferences> by preferencesDataStore(name = "hisab_prefs")

data class UserPreferences(
    val darkModeEnabled: Boolean = false,
    val useRefraction: Boolean = true,
    val useTopocentricForMabims: Boolean = true,
    val activeLocationId: Long = 1L,
    val prayerMethod: PrayerMethod = PrayerMethod.KEMENAG,
    val isHanafiAsr: Boolean = false,
    val hijriOffsetDays: Int = 0,
    val observerDisplayName: String = "Pengamat Falak",
    val onboardingCompleted: Boolean = false,
    val authResolved: Boolean = false,
    val isGuestOffline: Boolean = false,
    val loggedInEmail: String = "",
    val loggedInName: String = "",
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val USE_REFRACTION = booleanPreferencesKey("use_refraction")
        val USE_TOPOCENTRIC = booleanPreferencesKey("use_topocentric")
        val ACTIVE_LOCATION_ID = longPreferencesKey("active_location_id")
        val PRAYER_METHOD = stringPreferencesKey("prayer_method")
        val HANAFI_ASR = booleanPreferencesKey("hanafi_asr")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset")
        val OBSERVER_NAME = stringPreferencesKey("observer_name")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val AUTH_RESOLVED = booleanPreferencesKey("auth_resolved")
        val IS_GUEST_OFFLINE = booleanPreferencesKey("is_guest_offline")
        val LOGGED_IN_EMAIL = stringPreferencesKey("logged_in_email")
        val LOGGED_IN_NAME = stringPreferencesKey("logged_in_name")
    }

    val preferences: Flow<UserPreferences> = context.hisabDataStore.data.map { p ->
        val methodName = p[Keys.PRAYER_METHOD] ?: PrayerMethod.KEMENAG.name
        val method = PrayerMethod.entries.firstOrNull { it.name == methodName } ?: PrayerMethod.KEMENAG
        UserPreferences(
            darkModeEnabled = p[Keys.DARK_MODE] ?: false,
            useRefraction = p[Keys.USE_REFRACTION] ?: true,
            useTopocentricForMabims = p[Keys.USE_TOPOCENTRIC] ?: true,
            activeLocationId = p[Keys.ACTIVE_LOCATION_ID] ?: 1L,
            prayerMethod = method,
            isHanafiAsr = p[Keys.HANAFI_ASR] ?: false,
            hijriOffsetDays = p[Keys.HIJRI_OFFSET] ?: 0,
            observerDisplayName = p[Keys.OBSERVER_NAME] ?: "Pengamat Falak",
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            authResolved = p[Keys.AUTH_RESOLVED] ?: false,
            isGuestOffline = p[Keys.IS_GUEST_OFFLINE] ?: false,
            loggedInEmail = p[Keys.LOGGED_IN_EMAIL] ?: "",
            loggedInName = p[Keys.LOGGED_IN_NAME] ?: "",
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.hisabDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setUseRefraction(enabled: Boolean) {
        context.hisabDataStore.edit { it[Keys.USE_REFRACTION] = enabled }
    }

    suspend fun setUseTopocentric(enabled: Boolean) {
        context.hisabDataStore.edit { it[Keys.USE_TOPOCENTRIC] = enabled }
    }

    suspend fun setActiveLocationId(id: Long) {
        context.hisabDataStore.edit { it[Keys.ACTIVE_LOCATION_ID] = id }
    }

    suspend fun setPrayerMethod(method: PrayerMethod) {
        context.hisabDataStore.edit { it[Keys.PRAYER_METHOD] = method.name }
    }

    suspend fun setHanafiAsr(enabled: Boolean) {
        context.hisabDataStore.edit { it[Keys.HANAFI_ASR] = enabled }
    }

    suspend fun setHijriOffsetDays(offset: Int) {
        context.hisabDataStore.edit { it[Keys.HIJRI_OFFSET] = offset.coerceIn(-2, 2) }
    }

    suspend fun setObserverName(name: String) {
        context.hisabDataStore.edit { it[Keys.OBSERVER_NAME] = name.trim().ifEmpty { "Pengamat Falak" } }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.hisabDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLoggedInSession(email: String, fullName: String) {
        context.hisabDataStore.edit {
            it[Keys.AUTH_RESOLVED] = true
            it[Keys.IS_GUEST_OFFLINE] = false
            it[Keys.LOGGED_IN_EMAIL] = email
            it[Keys.LOGGED_IN_NAME] = fullName
            it[Keys.OBSERVER_NAME] = fullName
        }
    }

    suspend fun setGuestOfflineSession() {
        context.hisabDataStore.edit {
            it[Keys.AUTH_RESOLVED] = true
            it[Keys.IS_GUEST_OFFLINE] = true
            it[Keys.LOGGED_IN_EMAIL] = ""
            it[Keys.LOGGED_IN_NAME] = ""
        }
    }

    suspend fun clearAuthSession() {
        context.hisabDataStore.edit {
            it[Keys.AUTH_RESOLVED] = false
            it[Keys.IS_GUEST_OFFLINE] = false
            it[Keys.LOGGED_IN_EMAIL] = ""
            it[Keys.LOGGED_IN_NAME] = ""
        }
    }
}
