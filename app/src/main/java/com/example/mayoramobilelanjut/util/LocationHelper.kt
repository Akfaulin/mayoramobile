package com.example.mayoramobilelanjut.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.core.content.ContextCompat

object LocationHelper {

    // Default coordinates: PSDKU Polinema Kediri / Mayora Distribution Hub Kediri
    const val DEFAULT_LAT = -7.8166
    const val DEFAULT_LNG = 112.0116

    data class LatLng(val latitude: Double, val longitude: Double)

    fun getLastKnownLocation(context: Context): LatLng {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            return LatLng(DEFAULT_LAT, DEFAULT_LNG)
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return LatLng(DEFAULT_LAT, DEFAULT_LNG)

        var bestLocation: Location? = null
        val providers = lm.getProviders(true)
        for (provider in providers) {
            try {
                val l = lm.getLastKnownLocation(provider) ?: continue
                if (bestLocation == null || l.accuracy < bestLocation.accuracy) {
                    bestLocation = l
                }
            } catch (e: SecurityException) {
                // ignore
            }
        }

        return if (bestLocation != null) {
            LatLng(bestLocation.latitude, bestLocation.longitude)
        } else {
            LatLng(DEFAULT_LAT, DEFAULT_LNG)
        }
    }
}
