package com.example.data.remote

import com.example.data.NearbyPlace
import com.example.data.PlaceCategory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

interface OverpassApi {
    @POST("api/interpreter")
    suspend fun query(
        @Header("User-Agent") userAgent: String = "SaboHelperAndroid/1.0",
        @Body body: RequestBody
    ): okhttp3.ResponseBody
}

class NearbyPlacesService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val api: OverpassApi = Retrofit.Builder()
        .baseUrl("https://overpass-api.de/")
        .client(client)
        .build()
        .create(OverpassApi::class.java)

    suspend fun fetchNearbyPlaces(
        lat: Double,
        lon: Double,
        radiusMeters: Int = 2500
    ): Result<List<NearbyPlace>> = withContext(Dispatchers.IO) {
        try {
            val query = """
                [out:json][timeout:20];
                (
                  node["shop"](around:$radiusMeters,$lat,$lon);
                  node["tourism"="hotel"](around:$radiusMeters,$lat,$lon);
                  node["tourism"="guest_house"](around:$radiusMeters,$lat,$lon);
                  node["amenity"="restaurant"](around:$radiusMeters,$lat,$lon);
                  node["amenity"="cafe"](around:$radiusMeters,$lat,$lon);
                  node["amenity"="fast_food"](around:$radiusMeters,$lat,$lon);
                  node["amenity"="pharmacy"](around:$radiusMeters,$lat,$lon);
                );
                out body 60;
            """.trimIndent()

            val body = "data=$query".toRequestBody("application/x-www-form-urlencoded".toMediaType())
            val raw = api.query(body = body).use { it.string() }
            val root = JSONObject(raw)
            val elements = root.optJSONArray("elements") ?: return@withContext Result.success(emptyList())

            val places = mutableListOf<NearbyPlace>()
            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                val tags = el.optJSONObject("tags") ?: continue
                val name = tags.optString("name").trim()
                if (name.isBlank()) continue

                val elLat = el.optDouble("lat", Double.NaN)
                val elLon = el.optDouble("lon", Double.NaN)
                if (elLat.isNaN() || elLon.isNaN()) continue

                val shopTag = tags.optString("shop")
                val tourismTag = tags.optString("tourism")
                val amenityTag = tags.optString("amenity")

                val (category, detail) = when {
                    amenityTag == "pharmacy" || shopTag == "chemist" ->
                        PlaceCategory.PHARMACY to "Pharmacy / Medical Store"
                    tourismTag == "hotel" || tourismTag == "guest_house" ->
                        PlaceCategory.HOTEL to if (tourismTag == "guest_house") "Guest House" else "Hotel"
                    amenityTag in listOf("restaurant", "cafe", "fast_food") ->
                        PlaceCategory.FOOD to amenityTag.replace("_", " ").replaceFirstChar { it.uppercase() }
                    else ->
                        PlaceCategory.SHOP to (shopTag.ifBlank { "Shop" }.replace("_", " ").replaceFirstChar { it.uppercase() })
                }

                val street = listOfNotNull(
                    tags.optString("addr:street").takeIf { it.isNotBlank() },
                    tags.optString("addr:suburb").takeIf { it.isNotBlank() },
                    tags.optString("addr:city").takeIf { it.isNotBlank() }
                ).joinToString(", ")

                val phone = tags.optString("phone").ifBlank { tags.optString("contact:phone") }
                val distance = haversineMeters(lat, lon, elLat, elLon)

                places.add(
                    NearbyPlace(
                        id = "${el.optString("type")}_${el.optLong("id")}",
                        name = name,
                        category = category,
                        categoryDetail = detail,
                        latitude = elLat,
                        longitude = elLon,
                        distanceMeters = distance,
                        address = street.ifBlank { "Nearby (${formatDistance(distance)})" },
                        phone = phone
                    )
                )
            }

            Result.success(places.sortedBy { it.distanceMeters })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * asin(sqrt(a))
        return (r * c).roundToInt()
    }
}

fun formatDistance(meters: Int): String =
    if (meters < 1000) "$meters m" else String.format("%.1f km", meters / 1000.0)
