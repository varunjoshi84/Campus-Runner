package com.InfiniteStack.campusrunner.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

interface LocationProvider {
    suspend fun getCurrentLocation(): LocationResult
    fun hasLocationPermission(): Boolean
    fun isGpsEnabled(): Boolean
}

open class LocationClient(private val context: Context) : LocationProvider {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    override fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    override fun isGpsEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): LocationResult {
        if (!hasLocationPermission()) {
            return LocationResult.PermissionDenied
        }
        if (!isGpsEnabled()) {
            return LocationResult.GpsDisabled
        }

        return suspendCancellableCoroutine { continuation ->
            val cts = CancellationTokenSource()
            continuation.invokeOnCancellation { cts.cancel() }

            try {
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { location ->
                        if (!continuation.isActive) return@addOnSuccessListener
                        if (location != null) {
                            continuation.resume(LocationResult.Success(location.latitude, location.longitude))
                        } else {
                            fusedLocationClient.lastLocation
                                .addOnSuccessListener { lastLoc ->
                                    if (!continuation.isActive) return@addOnSuccessListener
                                    if (lastLoc != null) {
                                        continuation.resume(LocationResult.Success(lastLoc.latitude, lastLoc.longitude))
                                    } else {
                                        continuation.resume(LocationResult.Error("Unable to determine GPS location. Try moving outdoors or enabling high-accuracy location."))
                                    }
                                }
                                .addOnFailureListener { err ->
                                    if (continuation.isActive) {
                                        continuation.resume(LocationResult.Error(err.localizedMessage ?: "Location unavailable"))
                                    }
                                }
                        }
                    }
                    .addOnFailureListener { err ->
                        if (continuation.isActive) {
                            continuation.resume(LocationResult.Error(err.localizedMessage ?: "Location lookup failed"))
                        }
                    }
            } catch (e: SecurityException) {
                if (continuation.isActive) continuation.resume(LocationResult.PermissionDenied)
            } catch (e: Exception) {
                if (continuation.isActive) {
                    continuation.resume(LocationResult.Error(e.localizedMessage ?: "Location error"))
                }
            }
        }
    }
}

sealed class LocationResult {
    data class Success(val lat: Double, val lng: Double) : LocationResult()
    data object PermissionDenied : LocationResult()
    data object GpsDisabled : LocationResult()
    data class Error(val message: String) : LocationResult()
}
