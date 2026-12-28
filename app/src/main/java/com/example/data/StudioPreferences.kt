package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore by preferencesDataStore(name = "coopforge_prefs")

data class StudioSettings(
    val geminiEnabled: Boolean = false,
    val defaultBigEndian: Boolean = true,
    val defaultDynosZip: Boolean = true,
    val compactHdPack: Boolean = true,
    val showViewportGrid: Boolean = true,
    val showViewportAxes: Boolean = true
)

class StudioPreferences(private val context: Context) {
    private object Keys {
        val GEMINI_ENABLED = booleanPreferencesKey("gemini_enabled")
        val BIG_ENDIAN = booleanPreferencesKey("default_big_endian")
        val DYNOS_ZIP = booleanPreferencesKey("default_dynos_zip")
        val COMPACT_HD_PACK = booleanPreferencesKey("compact_hd_pack")
        val SHOW_GRID = booleanPreferencesKey("show_viewport_grid")
        val SHOW_AXES = booleanPreferencesKey("show_viewport_axes")
    }

    val settings: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        StudioSettings(
            geminiEnabled = prefs[Keys.GEMINI_ENABLED] ?: false,
            defaultBigEndian = prefs[Keys.BIG_ENDIAN] ?: true,
            defaultDynosZip = prefs[Keys.DYNOS_ZIP] ?: true,
            compactHdPack = prefs[Keys.COMPACT_HD_PACK] ?: true,
            showViewportGrid = prefs[Keys.SHOW_GRID] ?: true,
            showViewportAxes = prefs[Keys.SHOW_AXES] ?: true
        )
    }

    suspend fun setGeminiEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.GEMINI_ENABLED] = enabled }
    }

    suspend fun setDefaultBigEndian(bigEndian: Boolean) {
        context.studioDataStore.edit { it[Keys.BIG_ENDIAN] = bigEndian }
    }

    suspend fun setDefaultDynosZip(dynosZip: Boolean) {
        context.studioDataStore.edit { it[Keys.DYNOS_ZIP] = dynosZip }
    }

    suspend fun setCompactHdPack(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.COMPACT_HD_PACK] = enabled }
    }

    suspend fun setShowGrid(show: Boolean) {
        context.studioDataStore.edit { it[Keys.SHOW_GRID] = show }
    }

    suspend fun setShowAxes(show: Boolean) {
        context.studioDataStore.edit { it[Keys.SHOW_AXES] = show }
    }
}
