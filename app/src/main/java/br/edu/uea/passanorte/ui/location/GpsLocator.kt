package br.edu.uea.passanorte.ui.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

data class FixedPosition(
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Float?,
    private val measuredAtNanos: Long,
) {
    fun isRecent(): Boolean =
        SystemClock.elapsedRealtimeNanos() - measuredAtNanos in 0L..60_000_000_000L
}

/** Localização única para o check-in por proximidade (backend valida haversine <= tolerance_radius_m). */
object GpsLocator {

    fun hasPrecisePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    private fun bestProvider(lm: LocationManager): String? {
        val candidates = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
        )
        return candidates.firstOrNull { provider ->
            runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
        }
    }

    /** Posição atual (suspend). Null quando sem permissão ou sem provedor. */
    suspend fun current(context: Context): FixedPosition? {
        if (!hasPermission(context)) return null
        val lm =
            context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return null
        val provider = bestProvider(lm) ?: return null
        val current = withTimeoutOrNull(8_000) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                awaitCurrentLocationR(lm, provider, ContextCompat.getMainExecutor(context))
            } else {
                awaitSingleUpdateLegacy(lm, provider)
            }
        }
        return current ?: runCatching { lm.getLastKnownLocation(provider) }.getOrNull()?.toRecentPosition()
    }

    private fun Location.toRecentPosition(): FixedPosition? {
        val ageNanos = SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos
        if (ageNanos !in 0L..60_000_000_000L) return null
        return FixedPosition(latitude, longitude, accuracy.takeIf { hasAccuracy() }, elapsedRealtimeNanos)
    }

    private suspend fun awaitCurrentLocationR(
        lm: LocationManager,
        provider: String,
        executor: java.util.concurrent.Executor,
    ): FixedPosition? =
        suspendCancellableCoroutine { cont ->
            try {
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                lm.getCurrentLocation(
                    provider,
                    signal,
                    executor,
                    java.util.function.Consumer { location: Location? ->
                        if (cont.isActive) cont.resume(location?.toRecentPosition())
                    },
                )
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @Suppress("DEPRECATION")
    private suspend fun awaitSingleUpdateLegacy(lm: LocationManager, provider: String): FixedPosition? =
        suspendCancellableCoroutine { cont ->
            try {
                val listener = LocationListener { location ->
                    if (cont.isActive) cont.resume(location.toRecentPosition())
                }
                cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
                lm.requestSingleUpdate(provider, listener, null)
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
}
