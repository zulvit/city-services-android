package ru.course.cityservices.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import ru.course.cityservices.domain.Profile

internal val Context.sessionStore by preferencesDataStore(name = "session")

internal class SessionStore(private val store: DataStore<Preferences>) {
    suspend fun save(profile: Profile) {
        store.edit {
            it.clear()
            it[OWNER] = profile.id
            it[USERNAME] = profile.username
            it[DISPLAY_NAME] = profile.displayName
            it[IS_DEMO] = profile.isDemo
        }
    }

    suspend fun load(): Profile? {
        val prefs = store.data.first()
        val name = prefs[USERNAME] ?: return null
        // В первой версии DataStore хранил числовой user_id из FakeApi.
        val id = prefs[OWNER] ?: prefs[LEGACY_USER_ID]?.let { "demo:$it" } ?: return null
        return Profile(id, name, prefs[DISPLAY_NAME] ?: name, prefs[IS_DEMO] ?: true)
    }

    suspend fun clear() {
        store.edit { it.clear() }
    }

    private companion object {
        val OWNER = stringPreferencesKey("owner_id")
        val USERNAME = stringPreferencesKey("username")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val IS_DEMO = booleanPreferencesKey("is_demo")
        val LEGACY_USER_ID = longPreferencesKey("user_id")
    }
}
