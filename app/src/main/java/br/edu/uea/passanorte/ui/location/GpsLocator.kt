package br.edu.uea.passanorte.ui.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class FixedPosition(val latitude: Double, val longitude: Double, val accuracyM: Float?)

/** Localização única para o check-in por proximidade (backend valida haversine <= tolerance_radius_m). */
object GpsLocator {

    fun hasPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    private fun bestProvider(lm: LocationManager): String {
        val candidates = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )
        return candidates.firstOrNull { provider ->
            runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
        } ?: LocationManager.PASSIVE_PROVIDER
    }

    /** Posição atual (suspend). Null quando sem permissão ou sem provedor. */
    suspend fun current(context: Context): FixedPosition? {
        if (!hasPermission(context)) return null
        val lm =
            context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return null
        val provider = bestProvider(lm)
        val last = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()

        // Sempre pede um fix fresco para o geofence (fallback: último known).
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            awaitCurrentLocationR(lm, provider, executor = ContextCompat.getMainExecutor(context))
                ?: last?.let { FixedPosition(it.latitude, it.longitude, it.accuracy) }
        } else {
            awaitSingleUpdateLegacy(lm, provider) ?: last?.let { FixedPosition(it.latitude, it.longitude, it.accuracy) }
        }
    }

    private suspend fun awaitCurrentLocationR(
        lm: LocationManager,
        provider: String,
        executor: java.util.concurrent.Executor,
    ): FixedPosition? =
        suspendCancellableCoroutine { cont ->
            try {
                val signal = CancellationSignal()
                lm.getCurrentLocation(
                    provider,
                    signal,
                    executor,
                    java.util.function.Consumer { location: Location? ->
                        cont.resume(location?.let { FixedPosition(it.latitude, it.longitude, it.accuracy) })
                    },
                )
            } catch (e: Exception) {
                cont.resume(null)
            }
        }

    @Suppress("DEPRECATION")
    private suspend fun awaitSingleUpdateLegacy(lm: LocationManager, provider: String): FixedPosition? =
        suspendCancellableCoroutine { cont ->
            try {
                val listener = LocationListener { location ->
                    cont.resume(FixedPosition(location.latitude, location.longitude, location.accuracy))
                }
                cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
                lm.requestSingleUpdate(provider, listener, null)
            } catch (e: Exception) {
                cont.resumeWithException(e)
            }
        }
}
