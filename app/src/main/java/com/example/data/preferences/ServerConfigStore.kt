package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ServerConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.serverConfigDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gobilling_license_config"
)

class ServerConfigStore(private val context: Context) {
    private object Keys {
        val API_BASE_URL = stringPreferencesKey("api_base_url")
        val API_KEY = stringPreferencesKey("api_key")
    }

    val configFlow: Flow<ServerConfig> = context.serverConfigDataStore.data.map { prefs ->
        ServerConfig(
            apiBaseUrl = prefs[Keys.API_BASE_URL].orEmpty(),
            apiKey = prefs[Keys.API_KEY].orEmpty(),
        )
    }

    suspend fun saveConfig(apiBaseUrl: String, apiKey: String) {
        context.serverConfigDataStore.edit { prefs ->
            prefs[Keys.API_BASE_URL] = apiBaseUrl
            prefs[Keys.API_KEY] = apiKey
        }
    }
}
