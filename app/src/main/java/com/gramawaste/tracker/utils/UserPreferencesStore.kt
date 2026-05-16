package com.gramawaste.tracker.utils

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userDataStore by preferencesDataStore(name = "grama_user_prefs")

class UserPreferencesStore(private val context: Context) {

    private val keyLang = stringPreferencesKey("app_language")
    private val keyHomeLat = stringPreferencesKey("home_lat")
    private val keyHomeLng = stringPreferencesKey("home_lng")
    private val keyHasHome = stringPreferencesKey("has_home")
    private val keyLastNotify = longPreferencesKey("last_proximity_notify_ms")

    val languageFlow: Flow<String> = context.userDataStore.data.map { prefs ->
        prefs[keyLang] ?: "en"
    }

    suspend fun setLanguage(code: String) {
        context.userDataStore.edit { it[keyLang] = code }
    }

    suspend fun setHome(lat: Double, lng: Double) {
        context.userDataStore.edit { prefs ->
            prefs[keyHomeLat] = lat.toString()
            prefs[keyHomeLng] = lng.toString()
            prefs[keyHasHome] = "1"
        }
    }

    suspend fun clearHome() {
        context.userDataStore.edit { prefs ->
            prefs.remove(keyHomeLat)
            prefs.remove(keyHomeLng)
            prefs.remove(keyHasHome)
        }
    }

    suspend fun snapshotHome(): Pair<Double, Double>? {
        val prefs = context.userDataStore.data.first()
        if (prefs[keyHasHome] != "1") return null
        val lat = prefs[keyHomeLat]?.toDoubleOrNull() ?: return null
        val lng = prefs[keyHomeLng]?.toDoubleOrNull() ?: return null
        return lat to lng
    }

    suspend fun lastNotifyMs(): Long =
        context.userDataStore.data.first()[keyLastNotify] ?: 0L

    suspend fun setLastNotifyMs(time: Long) {
        context.userDataStore.edit { it[keyLastNotify] = time }
    }
}
