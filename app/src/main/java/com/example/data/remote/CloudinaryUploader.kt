package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.max

object CloudinaryUploader {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    const val ROOT_FOLDER = "monolog"
    const val FOLDER_POSTS = "$ROOT_FOLDER/posts"
    const val FOLDER_COMMENTS = "$ROOT_FOLDER/comments"
    const val FOLDER_AVATARS = "$ROOT_FOLDER/avatars"
    const val FOLDER_BANNERS = "$ROOT_FOLDER/banners"
    const val FOLDER_UPLOADS = "$ROOT_FOLDER/uploads"

    private val JPEG_MEDIA_TYPE = "image/jpeg".toMediaType()

    private fun isRealValue(raw: String): Boolean {
        val clean = raw.trim()
        return clean.isNotBlank() &&
            !clean.startsWith("YOUR_", ignoreCase = true) &&
            !clean.startsWith("MY_", ignoreCase = true)
    }

    private fun normalizeFolder(rawFolder: String): String {
        val cleaned = rawFolder.trim().trim('/').replace(Regex("/+"), "/")
        return when {
            cleaned.isBlank() -> FOLDER_UPLOADS
            cleaned == ROOT_FOLDER || cleaned.startsWith("$ROOT_FOLDER/") -> cleaned
            else -> "$ROOT_FOLDER/$cleaned"
        }
    }

    fun isConfigured(): Boolean =
        isRealValue(BuildConfig.CLOUDINARY_CLOUD_NAME) &&
            isRealValue(BuildConfig.CLOUDINARY_UPLOAD_PRESET)

    suspend fun uploadImage(
        context: Context,
        uri: Uri,
        folder: String = FOLDER_UPLOADS,
        maxDimension: Int = 1280,
        jpegQuality: Int = 82,
    ): Result<String> = withContext(Dispatchers.IO) {
        val cloudName = BuildConfig.CLOUDINARY_CLOUD_NAME.trim()
        val uploadPreset = BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim()
        if (!isRealValue(cloudName) || !isRealValue(uploadPreset)) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Cloudinary is not configured yet. Add CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET in AI Studio Secrets.",
                ),
            )
        }

        val targetFolder = normalizeFolder(folder)
        val jpegBytes = compressUriToJpeg(context, uri, maxDimension, jpegQuality)
            .getOrElse { return@withContext Result.failure(it) }

        val fileName = "upload_${System.currentTimeMillis()}.jpg"
        runCatching {
            val endpoint = "https://api.cloudinary.com/v1_1/$cloudName/image/upload"
            val primary = executeUpload(
                endpoint = endpoint,
                uploadPreset = uploadPreset,
                targetFolder = targetFolder,
                fileName = fileName,
                jpegBytes = jpegBytes,
                includeAssetFolder = true,
            )
            val result = if (primary.isFailure) {
                val err = primary.exceptionOrNull()?.message.orEmpty()
                if (err.contains("asset_folder", ignoreCase = true) ||
                    err.contains("fixed folder", ignoreCase = true)
                ) {
                    executeUpload(
                        endpoint = endpoint,
                        uploadPreset = uploadPreset,
                        targetFolder = targetFolder,
                        fileName = fileName,
                        jpegBytes = jpegBytes,
                        includeAssetFolder = false,
                    )
                } else {
                    primary
                }
            } else {
                primary
            }
            result.getOrThrow()
        }
    }

    private fun executeUpload(
        endpoint: String,
        uploadPreset: String,
        targetFolder: String,
        fileName: String,
        jpegBytes: ByteArray,
        includeAssetFolder: Boolean,
    ): Result<String> = runCatching {
        val bodyBuilder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", uploadPreset)
            .addFormDataPart("folder", targetFolder)
        if (includeAssetFolder) {
            bodyBuilder.addFormDataPart("asset_folder", targetFolder)
        }
        val body = bodyBuilder
            .addFormDataPart("file", fileName, jpegBytes.toRequestBody(JPEG_MEDIA_TYPE))
            .build()

        val request = Request.Builder()
            .url(endpoint)
            .post(body)
            .build()

        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val rawErr = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() }
                val friendlyErr = when {
                    rawErr?.contains("whitelisted for unsigned", ignoreCase = true) == true ->
                        "Cloudinary preset is set to Signed. In Cloudinary Settings → Upload → Upload presets, change Signing Mode to Unsigned."
                    rawErr?.contains("Upload preset not found", ignoreCase = true) == true ->
                        "Cloudinary upload preset not found. Check CLOUDINARY_UPLOAD_PRESET in Secrets."
                    rawErr != null -> rawErr
                    else -> "Upload failed (HTTP ${resp.code}). Check your Cloudinary preset is set to Unsigned."
                }
                throw IllegalStateException(friendlyErr)
            }
            val secureUrl = JSONObject(raw).optString("secure_url").trim()
            if (!secureUrl.startsWith("https://", ignoreCase = true)) {
                throw IllegalStateException("Cloudinary did not return a valid HTTPS image URL.")
            }
            secureUrl
        }
    }

    private fun compressUriToJpeg(
        context: Context,
        uri: Uri,
        maxDimension: Int,
        jpegQuality: Int,
    ): Result<ByteArray> = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // decodeStream returns null when inJustDecodeBounds is true, so check the stream itself.
        val boundsStream = resolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to read selected image.")
        boundsStream.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalStateException("Unsupported or corrupted image format.")
        }

        val largest = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (largest / (sampleSize * 2) >= maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: throw IllegalStateException("Unsupported or corrupted image format.")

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

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(50, 92), out)
        bitmap.recycle()
        val bytes = out.toByteArray()
        if (bytes.isEmpty()) throw IllegalStateException("Failed to encode image for upload.")
        bytes
    }
}
