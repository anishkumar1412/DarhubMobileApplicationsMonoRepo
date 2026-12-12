package com.darhub.darhubfarmer.ui.common

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** The place names the phone's geocoder knows for the current position. Coordinates are NOT kept or sent anywhere. */
data class GpsPlace(
    val state: String?,
    val district: String?,
    /** Locality and sub-locality names, most specific first; the server tries each as a block / village. */
    val places: List<String>,
    val postalCode: String?
) {
    /** What to show the farmer, e.g. "Gondal, Rajkot, Gujarat". */
    val label: String get() = (places.take(1) + listOfNotNull(district, state)).distinct().joinToString(", ")
}

sealed interface GpsResult {
    data class Found(val place: GpsPlace) : GpsResult
    /** The phone's location switch is off. */
    data object LocationOff : GpsResult
    /** No position could be read in time (indoors, no signal). */
    data object NoFix : GpsResult
    /** A position, but no address for it (no network for the geocoder, or the middle of nowhere). */
    data object NoAddress : GpsResult
}

/**
 * Finds where the phone is and what the place is called, entirely on the device (Play Services location + the
 * platform Geocoder, no API key and no third-party service). The caller must already hold the location permission.
 * Approximate location is enough: only the state, district and village / town names are used.
 */
object CurrentLocationFinder {

    private const val FIX_TIMEOUT_MS = 15_000L
    private const val GEOCODE_TIMEOUT_MS = 10_000L

    suspend fun find(context: Context): GpsResult {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!LocationManagerCompat.isLocationEnabled(manager)) return GpsResult.LocationOff

        val location = currentLocation(appContext) ?: return GpsResult.NoFix
        val addresses = reverseGeocode(appContext, location) ?: return GpsResult.NoAddress
        return placeFrom(addresses)?.let { GpsResult.Found(it) } ?: GpsResult.NoAddress
    }

    /** A fresh balanced-accuracy fix; the last known one when that is all there is. */
    @SuppressLint("MissingPermission")   // the caller checked the permission
    private suspend fun currentLocation(context: Context): Location? {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val fresh = withTimeoutOrNull(FIX_TIMEOUT_MS) {
            suspendCancellableCoroutine<Location?> { cont ->
                val cancel = CancellationTokenSource()
                cont.invokeOnCancellation { cancel.cancel() }
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancel.token)
                    .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
        }
        if (fresh != null) return fresh
        return suspendCancellableCoroutine { cont ->
            client.lastLocation
                .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(context: Context, location: Location): List<Address>? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.ENGLISH)           // English names match the server's lists
        return withTimeoutOrNull(GEOCODE_TIMEOUT_MS) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine<List<Address>?> { cont ->
                        geocoder.getFromLocation(location.latitude, location.longitude, MAX_ADDRESSES, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) { if (cont.isActive) cont.resume(addresses) }
                            override fun onError(errorMessage: String?) { if (cont.isActive) cont.resume(null) }
                        })
                    }
                } else {
                    withContext(Dispatchers.IO) { geocoder.getFromLocation(location.latitude, location.longitude, MAX_ADDRESSES) }
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    private const val MAX_ADDRESSES = 5

    /** The few fields of a geocoder [Address] that are used (so the picking logic can be tested without Android). */
    internal data class RawAddress(
        val adminArea: String?, val subAdminArea: String?, val locality: String?, val subLocality: String?, val postalCode: String?
    )

    private fun Address.raw() = RawAddress(adminArea, subAdminArea, locality, subLocality, postalCode)

    private fun placeFrom(addresses: List<Address>): GpsPlace? = placeFromRaw(addresses.map { it.raw() })

    /** Pure: picks the names out of the geocoder's addresses (several, because the first is often just a street). */
    internal fun placeFromRaw(addresses: List<RawAddress>): GpsPlace? {
        val first = addresses.firstOrNull { !it.adminArea.isNullOrBlank() } ?: return null
        val state = first.adminArea.clean()
        val district = addresses.mapNotNull { it.subAdminArea.clean() }.firstOrNull()
        // Localities only: the district is sent as the district, never as a place (the server must not read it as a block)
        val places = addresses.flatMap { listOf(it.locality, it.subLocality) }
            .mapNotNull { it.clean() }
            .filterNot { it.equals(state, ignoreCase = true) }
            .distinct()
            .take(6)
        val postal = addresses.mapNotNull { it.postalCode?.trim()?.takeIf { p -> p.length == 6 } }.firstOrNull()
        return GpsPlace(state, district, places, postal)
    }

    private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}
