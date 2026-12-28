package dev.sumukh.simplephone.data.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import android.util.Log
import dev.sumukh.simplephone.core.LocationGateway
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** One-shot location lookup with a timeout; optional and permission-gated. */
class AndroidLocationGateway(
    private val context: Context,
    private val hasLocationPermission: () -> Boolean = {
        context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    },
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
) : LocationGateway {
    override suspend fun currentLocation(): String? {
        if (!hasLocationPermission()) return null
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val provider =
            locationManager?.let { manager ->
                when {
                    manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                    manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                    else -> null
                }
            }
        val location =
            if (locationManager != null && provider != null) {
                withTimeoutOrNull(timeoutMs) { requestLocation(locationManager, provider) }
            } else {
                null
            }
        return location?.let { "${it.latitude},${it.longitude}" }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestLocation(
        locationManager: LocationManager,
        provider: String,
    ): Location? =
        if (Build.VERSION.SDK_INT >= 30) {
            suspendCancellableCoroutine { continuation ->
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                locationManager.getCurrentLocation(
                    provider,
                    signal,
                    context.mainExecutor,
                ) { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
            }
        } else {
            suspendCancellableCoroutine { continuation ->
                val listener =
                    object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            if (continuation.isActive) continuation.resume(location)
                        }

                        override fun onProviderEnabled(provider: String) = Unit

                        override fun onProviderDisabled(provider: String) = Unit

                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(
                            provider: String?,
                            status: Int,
                            extras: Bundle?,
                        ) = Unit
                    }
                continuation.invokeOnCancellation { runCatching { locationManager.removeUpdates(listener) } }
                try {
                    @Suppress("DEPRECATION")
                    locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                } catch (t: SecurityException) {
                    Log.w(TAG, "location permission denied", t)
                    if (continuation.isActive) continuation.resume(null)
                } catch (t: IllegalArgumentException) {
                    Log.w(TAG, "location provider unavailable", t)
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }

    companion object {
        private const val TAG = "SimplePhoneLocation"
        private const val DEFAULT_TIMEOUT_MS = 5_000L
    }
}
