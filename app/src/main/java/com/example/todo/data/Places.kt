package com.example.todo.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * "지금 위치" → "서울 마포구 연남동" 같은 짧은 주소.
 * 구글 플레이 서비스 없이 폰의 위치(LocationManager)와 주소 찾기(Geocoder)만 써요.
 */
object Places {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** 결과: 주소 글자, 또는 실패 이유 */
    sealed class Result {
        data class Found(val place: String) : Result()
        data class Failed(val reason: String) : Result()
    }

    suspend fun here(context: Context): Result {
        if (!hasPermission(context)) return Result.Failed("위치 권한이 없어요")
        val loc = withTimeoutOrNull(12_000) { currentLocation(context) } ?: lastKnown(context)
            ?: return Result.Failed("위치를 찾지 못했어요. 위치(GPS)가 켜져 있는지 확인해 주세요")
        val place = address(context, loc) ?: return Result.Failed("주소를 찾지 못했어요. 직접 적어 주세요")
        return Result.Found(place)
    }

    @SuppressLint("MissingPermission")
    private fun lastKnown(context: Context): Location? {
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        return runCatching {
            lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(context: Context): Location? {
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val enabled = runCatching { lm.getProviders(true) }.getOrDefault(emptyList())
        val provider = listOf("fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .firstOrNull { it in enabled } ?: return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return suspendCancellableCoroutine { cont ->
                val cancel = CancellationSignal()
                cont.invokeOnCancellation { cancel.cancel() }
                runCatching {
                    lm.getCurrentLocation(provider, cancel, ContextCompat.getMainExecutor(context)) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                }.onFailure { if (cont.isActive) cont.resume(null) }
            }
        }
        return suspendCancellableCoroutine { cont ->
            val listener = object : android.location.LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (cont.isActive) cont.resume(location)
                }
                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }
            cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
            runCatching {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, listener, context.mainLooper)
            }.onFailure { if (cont.isActive) cont.resume(null) }
        }
    }

    private suspend fun address(context: Context, loc: Location): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.KOREA)
        val list: List<Address>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(10_000) {
                suspendCancellableCoroutine { cont ->
                    runCatching {
                        geocoder.getFromLocation(loc.latitude, loc.longitude, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses)
                            }
                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }.onFailure { if (cont.isActive) cont.resume(null) }
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                runCatching { geocoder.getFromLocation(loc.latitude, loc.longitude, 1) }.getOrNull()
            }
        }
        val a = list?.firstOrNull() ?: return null
        return shortAddress(a)
    }

    private val provinceShort = mapOf(
        "서울특별시" to "서울", "부산광역시" to "부산", "대구광역시" to "대구", "인천광역시" to "인천",
        "광주광역시" to "광주", "대전광역시" to "대전", "울산광역시" to "울산", "세종특별자치시" to "세종",
        "경기도" to "경기", "강원도" to "강원", "강원특별자치도" to "강원", "충청북도" to "충북", "충청남도" to "충남",
        "전라북도" to "전북", "전북특별자치도" to "전북", "전라남도" to "전남", "경상북도" to "경북", "경상남도" to "경남",
        "제주특별자치도" to "제주",
    )

    /** "서울 마포구 연남동", "강원 강릉시 교동" 처럼 시·도 + 시·군·구 + 동 */
    private fun shortAddress(a: Address): String? {
        val parts = listOfNotNull(
            a.adminArea?.let { provinceShort[it] ?: it },
            a.locality,
            a.subLocality,
            a.thoroughfare,
        ).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            .filterIndexed { i, p -> i == 0 || provinceShort[p] == null }
        if (parts.isNotEmpty()) return parts.joinToString(" ")
        return a.getAddressLine(0)?.takeIf { it.isNotBlank() }
    }
}
