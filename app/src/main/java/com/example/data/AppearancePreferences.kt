package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.DuaAccentPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.duaPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "dua_preferences")

class AppearancePreferences(context: Context) {
    private val dataStore = context.applicationContext.duaPrefsDataStore

    val appearanceMode: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_APPEARANCE] ?: "system"
    }

    val accentColor: Flow<String> = dataStore.data.map { prefs ->
        DuaAccentPreset.fromKey(prefs[KEY_ACCENT_COLOR]).key
    }

    val onboardingSeen: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_ONBOARDING_SEEN] ?: false
    }

    val notificationChannelsEnabled: Flow<Set<String>> = dataStore.data.map { prefs ->
        prefs[KEY_NOTIFICATION_TYPES] ?: setOf("tasks", "agents")
    }

    val autoMemoryGroundingEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_AUTO_MEMORY_GROUNDING] ?: true
    }

    suspend fun setAppearanceMode(mode: String) {
        val normalized = when (mode.lowercase()) {
            "light", "dark", "system" -> mode.lowercase()
            else -> "system"
        }
        dataStore.edit { prefs ->
            prefs[KEY_APPEARANCE] = normalized
        }
    }

    suspend fun setAccentColor(accent: String) {
        val normalized = DuaAccentPreset.fromKey(accent).key
        dataStore.edit { prefs ->
            prefs[KEY_ACCENT_COLOR] = normalized
        }
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_SEEN] = seen
        }
    }

    suspend fun toggleNotificationType(type: String) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_NOTIFICATION_TYPES] ?: setOf("tasks", "agents")
            val next = if (type in current) current - type else current + type
            prefs[KEY_NOTIFICATION_TYPES] = next
        }
    }

    fun channelPluginsFlow(channelId: String): Flow<Set<String>> = dataStore.data.map { prefs ->
        prefs[channelPluginsKey(channelId)] ?: DEFAULT_CHANNEL_PLUGINS
    }

    suspend fun toggleChannelPlugin(channelId: String, pluginKey: String) {
        val key = channelPluginsKey(channelId)
        dataStore.edit { prefs ->
            val current = prefs[key] ?: DEFAULT_CHANNEL_PLUGINS
            val next = if (pluginKey in current) current - pluginKey else current + pluginKey
            prefs[key] = next
        }
    }

    suspend fun setAutoMemoryGroundingEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_MEMORY_GROUNDING] = enabled
        }
    }

    private companion object {
        val KEY_APPEARANCE = stringPreferencesKey("appearance_mode")
        val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")
        val KEY_ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        val KEY_NOTIFICATION_TYPES = androidx.datastore.preferences.core.stringSetPreferencesKey("notification_types")
        val KEY_AUTO_MEMORY_GROUNDING = booleanPreferencesKey("auto_memory_grounding")
        val DEFAULT_CHANNEL_PLUGINS = setOf("files_docs", "calendar", "team_chat")

        fun channelPluginsKey(channelId: String) =
            androidx.datastore.preferences.core.stringSetPreferencesKey("channel_plugins_${channelId.ifBlank { "everything" }}")
    }
}
