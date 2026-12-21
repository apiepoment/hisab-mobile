package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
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
    val redLightModeEnabled: Boolean = false,
    val useRefraction: Boolean = true,
    val useTopocentricForMabims: Boolean = true,
    val pressureMbar: Double = 1010.0,
    val temperatureC: Double = 27.0,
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
    val remindPrayers: Boolean = false,
    val remindIjtimak: Boolean = false,
    val remindRashdulQiblat: Boolean = false,
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val RED_LIGHT_MODE = booleanPreferencesKey("red_light_mode")
        val USE_REFRACTION = booleanPreferencesKey("use_refraction")
        val USE_TOPOCENTRIC = booleanPreferencesKey("use_topocentric")
        val PRESSURE_MBAR = doublePreferencesKey("pressure_mbar")
        val TEMPERATURE_C = doublePreferencesKey("temperature_c")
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
        val REMIND_PRAYERS = booleanPreferencesKey("remind_prayers")
        val REMIND_IJTIMAK = booleanPreferencesKey("remind_ijtimak")
        val REMIND_RASHDUL = booleanPreferencesKey("remind_rashdul")
    }

    val preferences: Flow<UserPreferences> = context.hisabDataStore.data.map { p ->
        val methodName = p[Keys.PRAYER_METHOD] ?: PrayerMethod.KEMENAG.name
        val method = PrayerMethod.entries.firstOrNull { it.name == methodName } ?: PrayerMethod.KEMENAG
        UserPreferences(
            darkModeEnabled = p[Keys.DARK_MODE] ?: false,
            redLightModeEnabled = p[Keys.RED_LIGHT_MODE] ?: false,
            useRefraction = p[Keys.USE_REFRACTION] ?: true,
            useTopocentricForMabims = p[Keys.USE_TOPOCENTRIC] ?: true,
            pressureMbar = p[Keys.PRESSURE_MBAR] ?: 1010.0,
            temperatureC = p[Keys.TEMPERATURE_C] ?: 27.0,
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
            remindPrayers = p[Keys.REMIND_PRAYERS] ?: false,
            remindIjtimak = p[Keys.REMIND_IJTIMAK] ?: false,
            remindRashdulQiblat = p[Keys.REMIND_RASHDUL] ?: false,
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.hisabDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setRedLightMode(enabled: Boolean) {
        context.hisabDataStore.edit { it[Keys.RED_LIGHT_MODE] = enabled }
    }

    suspend fun setUseRefraction(enabled: Boolean) {
        context.hisabDataStore.edit { it[Keys.USE_REFRACTION] = enabled }
    }

    suspend fun setUseTopocentric(enabled: Boolean) {
        context.hisabDataStore.edit { it[Keys.USE_TOPOCENTRIC] = enabled }
    }

    suspend fun setAtmosphericParams(pressureMbar: Double, temperatureC: Double) {
        context.hisabDataStore.edit {
            it[Keys.PRESSURE_MBAR] = pressureMbar.coerceIn(850.0, 1080.0)
            it[Keys.TEMPERATURE_C] = temperatureC.coerceIn(-20.0, 55.0)
        }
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

    suspend fun setReminders(prayers: Boolean? = null, ijtimak: Boolean? = null, rashdul: Boolean? = null) {
        context.hisabDataStore.edit {
            if (prayers != null) it[Keys.REMIND_PRAYERS] = prayers
            if (ijtimak != null) it[Keys.REMIND_IJTIMAK] = ijtimak
            if (rashdul != null) it[Keys.REMIND_RASHDUL] = rashdul
        }
    }
}
