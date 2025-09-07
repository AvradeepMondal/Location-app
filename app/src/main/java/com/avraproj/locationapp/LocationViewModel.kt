package com.avraproj.locationapp

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel

class LocationViewModel : ViewModel() {
    private val _location = mutableStateOf<LocationData?>(null)
    val location: State<LocationData?> = _location

    // Pass context to save location
    fun updateLocation(newLocation: LocationData, context:  Context? = null) {
        _location.value = newLocation

        context?.let {
            val prefs = it.getSharedPreferences("location_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putFloat("lat", newLocation.latitude.toFloat())
                .putFloat("lon", newLocation.longitude.toFloat())
                .apply()
        }
    }
}
