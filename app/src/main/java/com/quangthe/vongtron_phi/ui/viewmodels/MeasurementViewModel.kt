package com.quangthe.vongtron_phi.ui.viewmodels

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.quangthe.vongtron_phi.data.MeasurementDataStore
import com.quangthe.vongtron_phi.data.MeasurementUnit
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.pow

class MeasurementViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = MeasurementDataStore(application)

    var circleCenter by mutableStateOf(Offset(500f, 500f))
    var circleRadius by mutableFloatStateOf(200f)

    // Position for the Dimension Card (independent dragging)
    var dimensionCardOffset by mutableStateOf(Offset(0f, 600f))

    // Use system DisplayMetrics as default for more accurate initial measurement
    private val systemPixelsPerMm: Double = application.resources.displayMetrics.ydpi / 25.4

    val pixelsPerMm: StateFlow<Double> = dataStore.pixelsPerMm
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), systemPixelsPerMm)

    val selectedUnit: StateFlow<MeasurementUnit> = dataStore.selectedUnit
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MeasurementUnit.MM)

    fun updatePixelsPerMm(knownDimensionMm: Double) {
        val newPixelsPerMm = circleRadius * 2.0 / knownDimensionMm
        viewModelScope.launch {
            dataStore.savePixelsPerMm(newPixelsPerMm)
        }
    }

    fun setUnit(unit: MeasurementUnit) {
        viewModelScope.launch {
            dataStore.saveSelectedUnit(unit)
        }
    }

    fun setDiameterFromDisplayValue(diameterValue: Double, pxPerMm: Double, unit: MeasurementUnit) {
        val diameterMm = diameterValue * (unit.factorToMm / MeasurementUnit.MM.factorToMm)
        val diameterPx = diameterMm * pxPerMm
        circleRadius = (diameterPx / 2.0).toFloat().coerceAtLeast(20f)
    }

    fun resetCircle() {
        circleCenter = Offset(500f, 500f)
        circleRadius = 200f
        dimensionCardOffset = Offset(0f, 0f)
    }

    fun updateDimensionCardOffset(delta: Offset) {
        dimensionCardOffset += delta
    }

    fun handleAvoidance(screenSize: Offset) {
        // Logic to move labels if they overlap with the circle
        // This is a simplified version. For a robust implementation, 
        // we'd need the actual size of the DimensionCard.
        // Assuming a typical card size of 200x150 px for calculations.
        val cardWidth = 300f 
        val cardHeight = 200f
        
        // The card is aligned to TopCenter by default in the UI.
        // So base center position (approximate) is:
        val baseCenterX = screenSize.x / 2
        val baseCenterY = 100f // offset from top
        
        val currentCardCenter = Offset(baseCenterX + dimensionCardOffset.x, baseCenterY + dimensionCardOffset.y)
        
        val distanceToCircle = (currentCardCenter - circleCenter).getDistance()
        val avoidanceBuffer = circleRadius + 150f // radius + half-card-diagonal approx
        
        if (distanceToCircle < avoidanceBuffer) {
            // Calculate avoidance vector (push away from circle center)
            val pushVector = (currentCardCenter - circleCenter)
            val normalizedPush = if (pushVector.getDistance() > 0) pushVector / pushVector.getDistance() else Offset(0f, -1f)
            
            // Move the card out of the circle's "danger zone"
            val moveDistance = avoidanceBuffer - distanceToCircle
            dimensionCardOffset += normalizedPush * moveDistance
        }
    }

    // Calculation Helpers
    fun getDisplayRadius(pxPerMm: Double, unit: MeasurementUnit): Double {
        val mm = circleRadius / pxPerMm
        return mm / (unit.factorToMm / MeasurementUnit.MM.factorToMm)
    }

    fun getDisplayDiameter(pxPerMm: Double, unit: MeasurementUnit): Double {
        val mm = (circleRadius * 2.0) / pxPerMm
        return mm / (unit.factorToMm / MeasurementUnit.MM.factorToMm)
    }

    fun getDisplayCircumference(pxPerMm: Double, unit: MeasurementUnit): Double {
        val mm = (2 * PI * circleRadius) / pxPerMm
        return mm / (unit.factorToMm / MeasurementUnit.MM.factorToMm)
    }

    fun getDisplayArea(pxPerMm: Double, unit: MeasurementUnit): Double {
        val radiusMm = circleRadius / pxPerMm
        val areaMm2 = PI * radiusMm.pow(2.0)
        val unitFactor = unit.factorToMm / MeasurementUnit.MM.factorToMm
        return areaMm2 / unitFactor.pow(2.0)
    }
}
