package com.benson.colortool.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    companion object {
        private val KEY_DRY_MODE = booleanPreferencesKey("dry_mode")
        private val KEY_PICKER_RADIUS = intPreferencesKey("picker_radius")
        private val KEY_DRY_WET_FACTOR = floatPreferencesKey("dry_wet_factor")
        private val KEY_WB_R = floatPreferencesKey("wb_r")
        private val KEY_WB_G = floatPreferencesKey("wb_g")
        private val KEY_WB_B = floatPreferencesKey("wb_b")
        private val KEY_WB_CALIBRATED = booleanPreferencesKey("wb_calibrated")
    }

    val dryMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DRY_MODE] ?: false
    }

    val pickerRadius: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_PICKER_RADIUS] ?: 30
    }

    val dryWetFactor: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[KEY_DRY_WET_FACTOR] ?: 0.85f
    }

    val whiteBalanceGains: Flow<Triple<Float, Float, Float>> = context.dataStore.data.map { prefs ->
        Triple(
            prefs[KEY_WB_R] ?: 1f,
            prefs[KEY_WB_G] ?: 1f,
            prefs[KEY_WB_B] ?: 1f
        )
    }

    val isWhiteBalanceCalibrated: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_WB_CALIBRATED] ?: false
    }

    suspend fun setDryMode(isDry: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DRY_MODE] = isDry
        }
    }

    suspend fun setPickerRadius(radius: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PICKER_RADIUS] = radius
        }
    }

    suspend fun setDryWetFactor(factor: Float) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DRY_WET_FACTOR] = factor
        }
    }

    suspend fun setWhiteBalanceGains(gains: Triple<Float, Float, Float>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_WB_R] = gains.first
            prefs[KEY_WB_G] = gains.second
            prefs[KEY_WB_B] = gains.third
            prefs[KEY_WB_CALIBRATED] = true
        }
    }
}
