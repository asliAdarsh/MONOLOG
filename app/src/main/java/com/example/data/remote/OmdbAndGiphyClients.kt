package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.max

data class OmdbRatings(
    val imdbId: String = "",
    val imdbRating: String = "",
    val rottenTomatoesScore: String = "",
    val metacriticScore: String = "",
)

data class GiphyGif(
    val id: String,
    val title: String,
    val previewUrl: String,
    val fullUrl: String,
)

fun isSafeExternalMediaUrl(raw: String): Boolean {
    val clean = raw.trim()
    if (clean.isBlank()) return false
    return clean.startsWith("https://", ignoreCase = true) ||
        clean.startsWith("data:image/jpeg;base64,", ignoreCase = true) ||
        clean.startsWith("data:image/png;base64,", ignoreCase = true) ||
        clean.startsWith("data:image/webp;base64,", ignoreCase = true)
}

fun isSafeHttpsUrl(raw: String): Boolean {
    val clean = raw.trim()
    if (clean.isBlank()) return false
    return clean.startsWith("https://", ignoreCase = true) &&
        !clean.contains(" ") &&
        clean.length <= 1024
}

class OmdbClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build(),
) {
    private val apiKey: String
        get() = BuildConfig.OMDB_API_KEY.trim()

    fun isConfigured(): Boolean =
        apiKey.isNotBlank() && apiKey != "MY_OMDB_API_KEY"

    suspend fun fetchRatings(
        imdbId: String?,
        title: String,
        year: Int?,
    ): Result<OmdbRatings> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("OMDB_API_KEY not configured."))
        }
        try {
            val builder = BASE_URL.toHttpUrl().newBuilder()
                .addQueryParameter("apikey", apiKey)
            val cleanImdb = imdbId?.trim().orEmpty()
            if (cleanImdb.startsWith("tt")) {
                builder.addQueryParameter("i", cleanImdb)
            } else {
                val cleanTitle = title.trim()
                if (cleanTitle.isBlank()) return@withContext Result.success(OmdbRatings())
                builder.addQueryParameter("t", cleanTitle)
                if (year != null && year in 1900..2100) {
                    builder.addQueryParameter("y", year.toString())
                }
            }

            val req = Request.Builder().url(builder.build()).get().build()
            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("OMDb HTTP ${res.code}"))
                }
                val root = JSONObject(raw)
                if (root.optString("Response").equals("False", ignoreCase = true)) {
                    return@withContext Result.success(OmdbRatings())
                }
                val imdb = root.optString("imdbRating").takeIf { it.isNotBlank() && it != "N/A" }.orEmpty()
                val metascore = root.optString("Metascore").takeIf { it.isNotBlank() && it != "N/A" }
                    ?.let { "$it/100" }.orEmpty()
                var rt = ""
                val ratingsArr = root.optJSONArray("Ratings") ?: JSONArray()
                for (i in 0 until ratingsArr.length()) {
                    val item = ratingsArr.optJSONObject(i) ?: continue
                    val src = item.optString("Source")
                    val valStr = item.optString("Value")
                    if (src.contains("Rotten Tomatoes", ignoreCase = true) && valStr.isNotBlank() && valStr != "N/A") {
                        rt = valStr
                    }
                }
                Result.success(
                    OmdbRatings(
                        imdbId = root.optString("imdbID").takeIf { it.startsWith("tt") }.orEmpty(),
                        imdbRating = if (imdb.isNotBlank()) "$imdb/10" else "",
                        rottenTomatoesScore = rt,
                        metacriticScore = metascore,
                    ),
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val BASE_URL = "https://www.omdbapi.com/"
    }
}

class GiphyClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build(),
) {
    private val apiKey: String
        get() = BuildConfig.GIPHY_API_KEY.trim()

    fun isConfigured(): Boolean =
        apiKey.isNotBlank() && apiKey != "MY_GIPHY_API_KEY"

    suspend fun searchGifs(query: String, limit: Int = 12): Result<List<GiphyGif>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("GIPHY_API_KEY not configured."))
        }
        try {
            val clean = query.trim()
            val endpoint = if (clean.isBlank()) "$BASE_URL/trending" else "$BASE_URL/search"
            val urlBuilder = endpoint.toHttpUrl().newBuilder()
                .addQueryParameter("api_key", apiKey)
                .addQueryParameter("limit", limit.coerceIn(1, 24).toString())
                .addQueryParameter("rating", "pg-13")
            if (clean.isNotBlank()) {
                urlBuilder.addQueryParameter("q", clean)
            }

            val req = Request.Builder().url(urlBuilder.build()).get().build()
            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("GIPHY HTTP ${res.code}"))
                }
                val data = JSONObject(raw).optJSONArray("data") ?: JSONArray()
                val gifs = buildList {
                    for (i in 0 until data.length()) {
                        val item = data.optJSONObject(i) ?: continue
                        val id = item.optString("id")
                        val images = item.optJSONObject("images") ?: continue
                        val preview = images.optJSONObject("fixed_width_small")?.optString("url")
                            ?.takeIf { it.isNotBlank() }
                            ?: images.optJSONObject("preview_gif")?.optString("url").orEmpty()
                        val full = images.optJSONObject("fixed_width")?.optString("url")
                            ?.takeIf { it.isNotBlank() }
                            ?: images.optJSONObject("original")?.optString("url").orEmpty()
                        if (id.isNotBlank() && isSafeHttpsUrl(full)) {
                            add(
                                GiphyGif(
                                    id = id,
                                    title = item.optString("title").ifBlank { "GIF" },
                                    previewUrl = if (isSafeHttpsUrl(preview)) preview else full,
                                    fullUrl = full,
                                ),
                            )
                        }
                    }
                }
                Result.success(gifs)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val BASE_URL = "https://api.giphy.com/v1/gifs"
    }
}

object MediaEncodingHelper {
    suspend fun compressImageToDataUrl(
        context: Context,
        uri: Uri,
        maxDimension: Int = 720,
        maxBase64Chars: Int = 110_000,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            // decodeStream returns null when inJustDecodeBounds is true, so check the stream itself.
            val boundsStream = resolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Unable to read selected image."))
            boundsStream.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext Result.failure(IllegalStateException("Unsupported or corrupted image format."))
            }

            val largest = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (largest / (sampleSize * 2) >= maxDimension) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@withContext Result.failure(IllegalStateException("Unsupported image format."))

            val scale = if (max(decoded.width, decoded.height) > maxDimension) {
                maxDimension.toFloat() / max(decoded.width, decoded.height).toFloat()
            } else {
                1f
            }
            val bitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true,
                ).also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }

            var quality = 74
            var dataUrl = ""
            while (quality >= 28) {
                val out = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                dataUrl = "data:image/jpeg;base64,$b64"
                if (dataUrl.length <= maxBase64Chars) break
                quality -= 12
            }
            bitmap.recycle()

            if (dataUrl.length > maxBase64Chars) {
                Result.failure(IllegalStateException("Image is too large even after compression. Choose a smaller image."))
            } else {
                Result.success(dataUrl)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
