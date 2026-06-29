package com.quangthe.vongtron_phi.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "measurement_prefs")

enum class MeasurementUnit(val label: String, val factorToMm: Double) {
    MM("mm", 1.0),
    CM("cm", 10.0),
    INCH("inch", 25.4)
}

class MeasurementDataStore(private val context: Context) {
    companion object {
        val PIXELS_PER_MM = doublePreferencesKey("pixels_per_mm")
        val SELECTED_UNIT = stringPreferencesKey("selected_unit")
    }

    val pixelsPerMm: Flow<Double> = context.dataStore.data.map { preferences ->
        preferences[PIXELS_PER_MM] ?: context.resources.displayMetrics.ydpi / 25.4
    }

    val selectedUnit: Flow<MeasurementUnit> = context.dataStore.data.map { preferences ->
        val unitName = preferences[SELECTED_UNIT] ?: MeasurementUnit.MM.name
        MeasurementUnit.valueOf(unitName)
    }

    suspend fun savePixelsPerMm(value: Double) {
        context.dataStore.edit { preferences ->
            preferences[PIXELS_PER_MM] = value
        }
    }

    suspend fun saveSelectedUnit(unit: MeasurementUnit) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_UNIT] = unit.name
        }
    }
}
