package com.draniktt.shadowgram.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Persists [ShadowgramSettings] as one JSON blob, so adding a switch never needs a
 * migration: unknown fields are ignored and missing ones fall back to the defaults.
 */
class SettingsStore(
    private val dataStore: DataStore<Preferences>,
    private val scope: CoroutineScope,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val settingsKey = stringPreferencesKey("settings_json")

    private val state: StateFlow<ShadowgramSettings> = dataStore.data
        .map { preferences -> decode(preferences[settingsKey]) }
        .stateIn(scope, SharingStarted.Eagerly, ShadowgramSettings.Default)

    val values: StateFlow<ShadowgramSettings> = state

    /** Synchronous read for call sites that decide whether to talk to the network. */
    val current: ShadowgramSettings get() = state.value

    fun update(transform: (ShadowgramSettings) -> ShadowgramSettings) {
        scope.launch {
            dataStore.edit { preferences ->
                val next = transform(decode(preferences[settingsKey]))
                preferences[settingsKey] = json.encodeToString(ShadowgramSettings.serializer(), next)
            }
        }
    }

    private fun decode(raw: String?): ShadowgramSettings {
        if (raw.isNullOrBlank()) return ShadowgramSettings.Default
        return runCatching { json.decodeFromString(ShadowgramSettings.serializer(), raw) }
            .getOrDefault(ShadowgramSettings.Default)
    }
}
