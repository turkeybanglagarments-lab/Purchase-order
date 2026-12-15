package com.example.data.remote

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class DailyForecastItem(
    val dateLabel: String,
    val weatherCode: Int,
    val condition: String,
    val minTempC: Double,
    val maxTempC: Double
)

data class LiveWeatherInfo(
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val isGpsResolved: Boolean,
    val accuracyMeters: Float? = null,
    val isLiveTracking: Boolean = false,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val weatherCode: Int,
    val conditionText: String,
    val isDayTime: Boolean,
    val forecast: List<DailyForecastItem>
)

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val data: LiveWeatherInfo) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

class WeatherRepository(private val context: Context) {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val weatherApi: WeatherApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WeatherApiService::class.java)
    }

    private val ipGeoApi: IpGeoApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://ipwho.is/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(IpGeoApiService::class.java)
    }

    private val nominatimApi: NominatimApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://nominatim.openstreetmap.org/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(NominatimApiService::class.java)
    }

    private val fusedClient by lazy {
        runCatching { LocationServices.getFusedLocationProviderClient(context) }.getOrNull()
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isDeviceLocationEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return runCatching { LocationManagerCompat.isLocationEnabled(lm) }.getOrDefault(false)
    }

    suspend fun fetchLiveWeatherAndLocation(): WeatherUiState = withContext(Dispatchers.IO) {
        try {
            val resolvedLoc = resolveLocation()
            val response = weatherApi.getForecast(
                latitude = resolvedLoc.lat,
                longitude = resolvedLoc.lon
            )
            val current = response.current ?: return@withContext WeatherUiState.Error("Weather data unavailable")
            val dailyList = buildForecastList(response.daily)

            WeatherUiState.Success(
                LiveWeatherInfo(
                    locationName = resolvedLoc.label,
                    latitude = resolvedLoc.lat,
                    longitude = resolvedLoc.lon,
                    isGpsResolved = resolvedLoc.fromDeviceGps,
                    accuracyMeters = resolvedLoc.accuracyMeters,
                    isLiveTracking = resolvedLoc.fromDeviceGps && hasLocationPermission(),
                    temperatureC = current.temperature2m,
                    feelsLikeC = current.apparentTemperature,
                    humidityPercent = current.relativeHumidity2m,
                    windSpeedKmh = current.windSpeed10m,
                    weatherCode = current.weatherCode,
                    conditionText = mapWmoCode(current.weatherCode),
                    isDayTime = current.isDay == 1,
                    forecast = dailyList
                )
            )
        } catch (e: Exception) {
            WeatherUiState.Error(e.localizedMessage ?: "Unable to load live weather")
        }
    }

    /**
     * Emits an immediate best snapshot and then stays subscribed to high-accuracy live GPS updates
     * (FusedLocationProviderClient + LocationManager fallback) so street/area/city and accuracy update in real time.
     */
    fun observeLiveWeatherAndLocation(): Flow<WeatherUiState> = channelFlow {
        val initial = fetchLiveWeatherAndLocation()
        send(initial)

        if (!hasLocationPermission()) return@channelFlow

        var lastWeatherInfo: LiveWeatherInfo? = (initial as? WeatherUiState.Success)?.data
        var lastWeatherFetchedAtMs = if (lastWeatherInfo != null) System.currentTimeMillis() else 0L
        var lastGeocodedLat: Double? = lastWeatherInfo?.latitude
        var lastGeocodedLon: Double? = lastWeatherInfo?.longitude
        var lastAccuracy: Float? = lastWeatherInfo?.accuracyMeters
        var lastResolvedLabel: String? = lastWeatherInfo?.locationName

        liveDeviceLocationsFlow()
            .distinctUntilChanged { old, new ->
                distanceBetweenMeters(old.latitude, old.longitude, new.latitude, new.longitude) < 5f &&
                    kotlin.math.abs((old.accuracy - new.accuracy)) < 5f
            }
            .collect { fix ->
                val prevLat = lastGeocodedLat
                val prevLon = lastGeocodedLon
                val movedMeters = if (prevLat != null && prevLon != null) {
                    distanceBetweenMeters(prevLat, prevLon, fix.latitude, fix.longitude)
                } else {
                    Float.MAX_VALUE
                }

                // Avoid downgrading an accurate GPS lock to a noisy 400m+ cell-tower jump
                val prevAcc = lastAccuracy
                val isWorseJump = prevAcc != null &&
                    prevAcc <= 60f &&
                    fix.hasAccuracy() &&
                    fix.accuracy > 250f &&
                    movedMeters < 500f
                if (isWorseJump) return@collect

                val accuracyImprovedSignificantly = prevAcc == null ||
                    (fix.hasAccuracy() && fix.accuracy < prevAcc * 0.65f && prevAcc > 40f)
                val wasNotGps = lastWeatherInfo?.isGpsResolved != true

                if (wasNotGps || movedMeters >= 15f || accuracyImprovedSignificantly) {
                    val exactPlace = withContext(Dispatchers.IO) {
                        resolveExactAddress(fix.latitude, fix.longitude)
                    } ?: lastResolvedLabel ?: String.format(
                        Locale.ENGLISH,
                        "%.5f°, %.5f°",
                        fix.latitude,
                        fix.longitude
                    )

                    lastGeocodedLat = fix.latitude
                    lastGeocodedLon = fix.longitude
                    lastAccuracy = if (fix.hasAccuracy()) fix.accuracy else null
                    lastResolvedLabel = exactPlace

                    val now = System.currentTimeMillis()
                    val shouldRefreshWeather = lastWeatherInfo == null ||
                        movedMeters >= 300f ||
                        wasNotGps ||
                        (now - lastWeatherFetchedAtMs) > 10 * 60 * 1000L

                    if (shouldRefreshWeather) {
                        val updatedWeather = withContext(Dispatchers.IO) {
                            runCatching {
                                val resp = weatherApi.getForecast(
                                    latitude = fix.latitude,
                                    longitude = fix.longitude
                                )
                                val current = resp.current ?: return@runCatching null
                                LiveWeatherInfo(
                                    locationName = exactPlace,
                                    latitude = fix.latitude,
                                    longitude = fix.longitude,
                                    isGpsResolved = true,
                                    accuracyMeters = if (fix.hasAccuracy()) fix.accuracy else null,
                                    isLiveTracking = true,
                                    temperatureC = current.temperature2m,
                                    feelsLikeC = current.apparentTemperature,
                                    humidityPercent = current.relativeHumidity2m,
                                    windSpeedKmh = current.windSpeed10m,
                                    weatherCode = current.weatherCode,
                                    conditionText = mapWmoCode(current.weatherCode),
                                    isDayTime = current.isDay == 1,
                                    forecast = buildForecastList(resp.daily)
                                )
                            }.getOrNull()
                        }
                        if (updatedWeather != null) {
                            lastWeatherInfo = updatedWeather
                            lastWeatherFetchedAtMs = now
                            send(WeatherUiState.Success(updatedWeather))
                            return@collect
                        }
                    }

                    lastWeatherInfo?.let { existing ->
                        val updated = existing.copy(
                            locationName = exactPlace,
                            latitude = fix.latitude,
                            longitude = fix.longitude,
                            isGpsResolved = true,
                            accuracyMeters = if (fix.hasAccuracy()) fix.accuracy else existing.accuracyMeters,
                            isLiveTracking = true
                        )
                        lastWeatherInfo = updated
                        send(WeatherUiState.Success(updated))
                    }
                }
            }
    }

    @SuppressLint("MissingPermission")
    private fun liveDeviceLocationsFlow(): Flow<Location> = callbackFlow {
        val fused = fusedClient
        var fusedCallback: LocationCallback? = null

        if (fused != null) {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
                .setMinUpdateIntervalMillis(2500L)
                .setMinUpdateDistanceMeters(10f)
                .setGranularity(Granularity.GRANULARITY_FINE)
                .setWaitForAccurateLocation(false)
                .build()

            val cb = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val best = result.locations
                        .filterNotNull()
                        .minByOrNull { if (it.hasAccuracy()) it.accuracy else Float.MAX_VALUE }
                        ?: result.lastLocation
                    if (best != null) {
                        trySend(best)
                    }
                }
            }
            fusedCallback = cb
            runCatching {
                fused.requestLocationUpdates(request, cb, Looper.getMainLooper())
            }
        }

        // Also register LocationManager GPS/Network updates as resilient fallback/companion
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val lmListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                trySend(location)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        if (lm != null) {
            launch(Dispatchers.Main) {
                if (hasFineLocationPermission() &&
                    runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
                ) {
                    runCatching {
                        lm.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER,
                            5000L,
                            10f,
                            lmListener,
                            Looper.getMainLooper()
                        )
                    }
                }
                if (runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                    runCatching {
                        lm.requestLocationUpdates(
                            LocationManager.NETWORK_PROVIDER,
                            8000L,
                            20f,
                            lmListener,
                            Looper.getMainLooper()
                        )
                    }
                }
            }
        }

        awaitClose {
            fusedCallback?.let { cb ->
                runCatching { fused?.removeLocationUpdates(cb) }
            }
            if (lm != null) {
                runCatching { lm.removeUpdates(lmListener) }
            }
        }
    }

    private data class ResolvedCoordinates(
        val lat: Double,
        val lon: Double,
        val label: String,
        val fromDeviceGps: Boolean,
        val accuracyMeters: Float? = null
    )

    @SuppressLint("MissingPermission")
    private suspend fun resolveLocation(): ResolvedCoordinates {
        val hasFine = hasFineLocationPermission()
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            val fusedFresh = fetchFusedCurrentLocation(hasFine)
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val lmFresh = if (fusedFresh == null && lm != null) {
                fetchFreshDeviceLocation(lm, hasFine)
            } else {
                null
            }
            val fusedLast = if (fusedFresh == null && lmFresh == null) fetchFusedLastLocation() else null
            val lmCached = if (fusedFresh == null && lmFresh == null && lm != null) {
                getBestLastKnownLocation(lm)
            } else {
                null
            }

            val chosenLocation = listOfNotNull(fusedFresh, lmFresh, fusedLast, lmCached)
                .firstOrNull { loc ->
                    // Prefer fresh locations (< 15 min) or accurate fixes
                    (System.currentTimeMillis() - loc.time) < 15 * 60 * 1000L || fusedFresh != null || lmFresh != null
                } ?: fusedLast ?: lmCached

            if (chosenLocation != null) {
                val lat = chosenLocation.latitude
                val lon = chosenLocation.longitude
                val exactPlace = resolveExactAddress(lat, lon)
                    ?: String.format(Locale.ENGLISH, "%.5f°, %.5f°", lat, lon)
                return ResolvedCoordinates(
                    lat = lat,
                    lon = lon,
                    label = exactPlace,
                    fromDeviceGps = true,
                    accuracyMeters = if (chosenLocation.hasAccuracy()) chosenLocation.accuracy else null
                )
            }
        }

        // Fallback to IP-based location only when GPS permission is missing or location is off
        val ipGeo = runCatching { ipGeoApi.getIpLocation() }.getOrNull()
        if (ipGeo != null && ipGeo.success && ipGeo.latitude != null && ipGeo.longitude != null) {
            val cityParts = listOfNotNull(ipGeo.city, ipGeo.region, ipGeo.country)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
            val label = if (cityParts.isNotEmpty()) cityParts.take(2).joinToString(", ") else "Detected Area"
            return ResolvedCoordinates(ipGeo.latitude, ipGeo.longitude, label, fromDeviceGps = false)
        }

        return ResolvedCoordinates(23.8103, 90.4125, "Dhaka, Bangladesh", fromDeviceGps = false)
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedCurrentLocation(hasFine: Boolean): Location? {
        val client = fusedClient ?: return null
        return withTimeoutOrNull(6500L) {
            suspendCancellableCoroutine { cont ->
                val priority = if (hasFine) {
                    Priority.PRIORITY_HIGH_ACCURACY
                } else {
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY
                }
                val req = CurrentLocationRequest.Builder()
                    .setPriority(priority)
                    .setGranularity(if (hasFine) Granularity.GRANULARITY_FINE else Granularity.GRANULARITY_COARSE)
                    .setMaxUpdateAgeMillis(15_000L)
                    .setDurationMillis(6_000L)
                    .build()
                val cts = com.google.android.gms.tasks.CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                runCatching {
                    client.getCurrentLocation(req, cts.token)
                        .addOnSuccessListener { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedLastLocation(): Location? {
        val client = fusedClient ?: return null
        return withTimeoutOrNull(1500L) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    client.lastLocation
                        .addOnSuccessListener { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFreshDeviceLocation(lm: LocationManager, hasFine: Boolean): Location? {
        val preferredProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                runCatching { lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
            ) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (hasFine && runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }
        if (preferredProviders.isEmpty()) return null

        for (provider in preferredProviders) {
            val loc = withTimeoutOrNull(4500L) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    suspendCancellableCoroutine { cont ->
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        runCatching {
                            lm.getCurrentLocation(
                                provider,
                                signal,
                                context.mainExecutor
                            ) { location ->
                                if (cont.isActive) cont.resume(location)
                            }
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    suspendCancellableCoroutine { cont ->
                        val listener = object : LocationListener {
                            override fun onLocationChanged(location: Location) {
                                lm.removeUpdates(this)
                                if (cont.isActive) cont.resume(location)
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                            override fun onProviderEnabled(provider: String) {}
                            override fun onProviderDisabled(provider: String) {}
                        }
                        cont.invokeOnCancellation {
                            runCatching { lm.removeUpdates(listener) }
                        }
                        runCatching {
                            lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
            }
            if (loc != null) return loc
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(lm: LocationManager): Location? {
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        var bestLocation: Location? = null
        for (provider in providers) {
            runCatching {
                if (lm.isProviderEnabled(provider)) {
                    val loc = lm.getLastKnownLocation(provider)
                    if (loc != null && (bestLocation == null || loc.time > bestLocation!!.time)) {
                        bestLocation = loc
                    }
                }
            }
        }
        return bestLocation
    }

    private suspend fun resolveExactAddress(lat: Double, lon: Double): String? {
        val androidResult = reverseGeocodeAndroid(lat, lon)
        val androidPartsCount = androidResult?.split(",")?.size ?: 0

        // If Android Geocoder gave a rich pinpoint address (>= 3 parts, e.g., Road, Area, City), return it directly.
        // Otherwise check OpenStreetMap Nominatim zoom=18 for exact house/road/neighbourhood detail.
        if (!androidResult.isNullOrBlank() && androidPartsCount >= 3) {
            return androidResult
        }

        val osmResult = runCatching {
            val res = nominatimApi.reverseGeocode(lat = lat, lon = lon)
            formatNominatimAddress(res)
        }.getOrNull()

        val osmPartsCount = osmResult?.split(",")?.size ?: 0
        return when {
            !osmResult.isNullOrBlank() && osmPartsCount > androidPartsCount -> osmResult
            !androidResult.isNullOrBlank() -> androidResult
            !osmResult.isNullOrBlank() -> osmResult
            else -> null
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeAndroid(lat: Double, lon: Double): String? {
        return runCatching {
            if (!Geocoder.isPresent()) return null
            val geocoder = Geocoder(context, Locale.ENGLISH)
            val addresses: List<Address>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(3000L) {
                    suspendCancellableCoroutine { cont ->
                        runCatching {
                            geocoder.getFromLocation(lat, lon, 1) { list ->
                                if (cont.isActive) cont.resume(list)
                            }
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
            } else {
                geocoder.getFromLocation(lat, lon, 1)
            }
            val addr = addresses?.firstOrNull() ?: return null
            formatAndroidAddress(addr)
        }.getOrNull()
    }

    private fun formatAndroidAddress(addr: Address): String? {
        val parts = mutableListOf<String>()
        fun addUnique(raw: String?) {
            val clean = raw?.trim().orEmpty()
            if (clean.isNotBlank() &&
                !clean.contains("+") &&
                !clean.equals("Unnamed Road", ignoreCase = true) &&
                parts.none { it.equals(clean, ignoreCase = true) || it.contains(clean, ignoreCase = true) }
            ) {
                parts.add(clean)
            }
        }
        val street = listOfNotNull(
            addr.subThoroughfare?.takeIf { it.isNotBlank() && !it.contains("+") },
            addr.thoroughfare?.takeIf { it.isNotBlank() && !it.contains("+") }
        ).joinToString(" ").trim()
        addUnique(street)
        if (street.isBlank()) {
            addUnique(addr.featureName?.takeIf { it.length > 2 && !it.all(Char::isDigit) })
        }
        addUnique(addr.subLocality)
        addUnique(addr.locality ?: addr.subAdminArea)
        if (parts.size < 2) {
            addUnique(addr.adminArea)
        }
        if (parts.size < 3) {
            addUnique(addr.countryName)
        }

        return if (parts.isNotEmpty()) parts.take(3).joinToString(", ") else null
    }

    private fun formatNominatimAddress(res: NominatimReverseResponse): String? {
        val a = res.address
        if (a != null) {
            val parts = mutableListOf<String>()
            fun addUnique(raw: String?) {
                val clean = raw?.trim().orEmpty()
                if (clean.isNotBlank() &&
                    !clean.equals("Unnamed Road", ignoreCase = true) &&
                    parts.none { it.equals(clean, ignoreCase = true) || it.contains(clean, ignoreCase = true) }
                ) {
                    parts.add(clean)
                }
            }
            val houseAndRoad = listOfNotNull(
                a.houseNumber?.takeIf { it.isNotBlank() },
                a.road?.takeIf { it.isNotBlank() }
            ).joinToString(" ").trim()
            if (houseAndRoad.isNotBlank()) {
                addUnique(houseAndRoad)
            } else {
                addUnique(a.building ?: a.amenity ?: a.shop ?: a.residential ?: a.commercial ?: a.industrial)
            }
            addUnique(a.neighbourhood ?: a.quarter ?: a.suburb ?: a.hamlet)
            addUnique(a.town ?: a.village ?: a.city ?: a.cityDistrict ?: a.stateDistrict)
            if (parts.size < 2) {
                addUnique(a.state)
            }
            if (parts.size < 3) {
                addUnique(a.country)
            }
            if (parts.isNotEmpty()) return parts.take(3).joinToString(", ")
        }
        return res.displayName?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.take(3)?.joinToString(", ")
            ?.takeIf { it.isNotBlank() }
    }

    private fun distanceBetweenMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, results)
        return results[0]
    }

    private fun buildForecastList(daily: DailyWeatherDto?): List<DailyForecastItem> {
        if (daily == null) return emptyList()
        val count = minOf(
            daily.time.size,
            daily.weatherCode.size,
            daily.temperature2mMax.size,
            daily.temperature2mMin.size
        )
        return (0 until count).map { idx ->
            val rawDate = daily.time[idx]
            val shortDate = if (idx == 0) "Today" else rawDate.takeLast(5)
            val code = daily.weatherCode[idx]
            DailyForecastItem(
                dateLabel = shortDate,
                weatherCode = code,
                condition = mapWmoCode(code),
                minTempC = daily.temperature2mMin[idx],
                maxTempC = daily.temperature2mMax[idx]
            )
        }
    }

    private fun mapWmoCode(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing Rain"
        71, 73, 75 -> "Snowfall"
        80, 81, 82 -> "Rain Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Fair"
    }
}

fun formatAccuracyLabel(accuracyMeters: Float?): String {
    if (accuracyMeters == null || accuracyMeters <= 0f) return "LIVE GPS"
    val rounded = accuracyMeters.roundToInt().coerceAtLeast(1)
    return "LIVE ±${rounded}m"
}
