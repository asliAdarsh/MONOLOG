package com.example.data.remote

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale
import java.util.concurrent.TimeUnit

const val EXTRA_OPEN_UPDATE_PROMPT = "com.example.extra.OPEN_UPDATE_PROMPT"

/** JSON manifest contract consumed from [BuildConfig.UPDATE_MANIFEST_URL]. */
data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String = "",
)

fun parseUpdateManifest(rawJson: String): Result<UpdateManifest> = runCatching {
    val root = JSONObject(rawJson)
    val versionCode = root.optInt("versionCode", 0)
    val versionName = root.optString("versionName").trim()
    val apkUrl = root.optString("apkUrl").trim()
    val notes = root.optString("notes").trim()
    if (versionCode <= 0) {
        throw IllegalArgumentException("Update manifest is missing a valid versionCode.")
    }
    if (versionName.isBlank()) {
        throw IllegalArgumentException("Update manifest is missing versionName.")
    }
    if (!apkUrl.startsWith("https://", ignoreCase = true)) {
        throw IllegalArgumentException("Update manifest apkUrl must be an HTTPS URL.")
    }
    UpdateManifest(
        versionCode = versionCode,
        versionName = versionName,
        apkUrl = apkUrl,
        notes = notes,
    )
}

fun isUpdateNewer(remoteVersionCode: Int, currentVersionCode: Int): Boolean =
    remoteVersionCode > currentVersionCode

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState

    data class Downloading(
        val progress: Int,
        val downloadedMb: Double,
        val totalMb: Double,
    ) : UpdateDownloadState

    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState

    data class Error(val message: String) : UpdateDownloadState
}

data class AppUpdateUiState(
    val isChecking: Boolean = false,
    val updateAvailable: Boolean = false,
    val latestVersionName: String = "",
    val latestVersionCode: Int = 0,
    val apkDownloadUrl: String = "",
    val changelog: String = "",
    val showPopup: Boolean = false,
    val downloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    val hasChecked: Boolean = false,
)

/**
 * Single source of truth for in-app APK updates.
 *
 * Security note: in-place APK updates only succeed when the downloaded APK is signed with the
 * exact same signing key as the currently installed MONOLOG build. Never commit keystores, `.env`,
 * or Firebase config files.
 */
class MonologAppUpdateController(
    context: Context,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    private val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    private val currentVersionName: String = BuildConfig.VERSION_NAME,
    private val manifestUrl: String = BuildConfig.UPDATE_MANIFEST_URL,
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.MINUTES)
        .build()

    private val updateDir: File = File(appContext.cacheDir, UPDATES_DIR)
    private val finalApk: File = File(updateDir, APK_FILE_NAME)
    private val partApk: File = File(updateDir, "$APK_FILE_NAME.part")

    private val _state = MutableStateFlow(AppUpdateUiState())
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    private var downloadJob: Job? = null
    private var appInForeground = true
    private var notifyDownload = false
    private var notificationActive = false
    private var dismissedPopupVersionCode: Int? = null
    private var pendingPromptRequest = false

    init {
        ensureNotificationChannel()
        val cachedDownloadedVersion = prefs.getInt(PREF_DOWNLOADED_VERSION, 0)
        if (cachedDownloadedVersion > currentVersionCode && finalApk.exists() && finalApk.length() > 0L) {
            _state.value = AppUpdateUiState(
                updateAvailable = true,
                latestVersionCode = cachedDownloadedVersion,
                downloadState = UpdateDownloadState.ReadyToInstall(finalApk),
            )
        }
    }

    /** Checks the remote manifest. Silent launch checks avoid surfacing network errors as UI errors. */
    fun checkForUpdates(showPopup: Boolean = false, silent: Boolean = false) {
        val snapshot = _state.value
        if (snapshot.isChecking || snapshot.downloadState is UpdateDownloadState.Downloading) return

        _state.update { current ->
            current.copy(
                isChecking = true,
                downloadState = if (!silent && current.downloadState is UpdateDownloadState.Error) {
                    UpdateDownloadState.Idle
                } else {
                    current.downloadState
                },
            )
        }

        scope.launch {
            val result = fetchManifest()
            result.fold(
                onSuccess = { manifest -> applyManifest(manifest, showPopup) },
                onFailure = { error ->
                    Log.w(TAG, "Update check failed: ${error.localizedMessage}")
                    _state.update { current ->
                        when {
                            current.downloadState is UpdateDownloadState.ReadyToInstall ||
                                current.downloadState is UpdateDownloadState.Downloading ->
                                current.copy(isChecking = false)
                            silent -> current.copy(isChecking = false)
                            else -> current.copy(
                                isChecking = false,
                                hasChecked = true,
                                downloadState = UpdateDownloadState.Error(
                                    error.localizedMessage?.takeIf { it.isNotBlank() }
                                        ?: "Unable to check for updates right now.",
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    fun startUpdateDownload() {
        val snapshot = _state.value
        if (snapshot.downloadState is UpdateDownloadState.Downloading) {
            _state.update { it.copy(showPopup = true) }
            return
        }
        if (snapshot.downloadState is UpdateDownloadState.ReadyToInstall) return
        if (!snapshot.updateAvailable || snapshot.apkDownloadUrl.isBlank()) return
        val url = snapshot.apkDownloadUrl.trim()
        if (!url.startsWith("https://", ignoreCase = true)) {
            _state.update {
                it.copy(downloadState = UpdateDownloadState.Error("Update download URL must use HTTPS."))
            }
            return
        }

        downloadJob?.cancel()
        notificationActive = false
        notifyDownload = false
        _state.update {
            it.copy(downloadState = UpdateDownloadState.Downloading(0, 0.0, 0.0))
        }
        val targetVersionCode = snapshot.latestVersionCode
        downloadJob = scope.launch {
            performDownload(url, targetVersionCode)
        }
    }

    /** Dismisses the popup for this session without stopping an active download. */
    fun dismissUpdatePopup() {
        dismissedPopupVersionCode = _state.value.latestVersionCode.takeIf { it > 0 }
        _state.update { it.copy(showPopup = false) }

        if (_state.value.downloadState is UpdateDownloadState.Downloading) {
            notifyDownload = true
            notificationActive = true
            postProgressNotification(_state.value.downloadState as UpdateDownloadState.Downloading)
        }
    }

    /** Opens the update/install prompt. Used by notification taps and explicit requests. */
    fun showUpdatePrompt() {
        val snapshot = _state.value
        val ready = snapshot.downloadState is UpdateDownloadState.ReadyToInstall
        if (!snapshot.updateAvailable && !ready) {
            pendingPromptRequest = true
            return
        }
        dismissedPopupVersionCode = null
        notifyDownload = false
        cancelUpdateNotification()
        _state.update { it.copy(showPopup = true) }
    }

    /** Tracks app foreground state so background downloads post low-friction notifications. */
    fun setAppInForeground(inForeground: Boolean) {
        appInForeground = inForeground
        val snapshot = _state.value
        if (!inForeground) {
            when (val download = snapshot.downloadState) {
                is UpdateDownloadState.Downloading -> {
                    notificationActive = true
                    postProgressNotification(download)
                }
                is UpdateDownloadState.ReadyToInstall -> postReadyNotification()
                else -> Unit
            }
        } else {
            notifyDownload = false
            cancelUpdateNotification()
        }
    }

    fun installReadyUpdate(context: Context): Result<Unit> {
        val ready = _state.value.downloadState as? UpdateDownloadState.ReadyToInstall
            ?: return Result.failure(IllegalStateException("No downloaded update is ready to install."))
        return installApk(context, ready.apkFile)
    }

    fun dispose() {
        downloadJob?.cancel()
        cancelUpdateNotification()
        scope.cancel()
    }

    private suspend fun fetchManifest(): Result<UpdateManifest> = withContext(Dispatchers.IO) {
        runCatching {
            val url = manifestUrl.trim()
            if (!url.startsWith("https://", ignoreCase = true)) {
                throw IllegalStateException("Update manifest URL must use HTTPS.")
            }
            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Update server returned HTTP ${response.code}.")
                }
                val raw = response.body?.string().orEmpty()
                parseUpdateManifest(raw).getOrThrow()
            }
        }
    }

    private fun applyManifest(manifest: UpdateManifest, showPopup: Boolean) {
        val newer = isUpdateNewer(manifest.versionCode, currentVersionCode)
        _state.update { previous ->
            if (newer) {
                val downloadedVersion = prefs.getInt(PREF_DOWNLOADED_VERSION, 0)
                val cachedReady = downloadedVersion == manifest.versionCode &&
                    finalApk.exists() &&
                    finalApk.length() > 0L
                val downloadState = when {
                    cachedReady -> UpdateDownloadState.ReadyToInstall(finalApk)
                    previous.downloadState is UpdateDownloadState.Downloading -> previous.downloadState
                    else -> UpdateDownloadState.Idle
                }
                val forcePrompt = pendingPromptRequest
                if (forcePrompt) pendingPromptRequest = false
                val popupAllowed = when {
                    forcePrompt -> true
                    showPopup -> downloadState !is UpdateDownloadState.ReadyToInstall &&
                        dismissedPopupVersionCode != manifest.versionCode
                    previous.showPopup && dismissedPopupVersionCode != manifest.versionCode ->
                        downloadState !is UpdateDownloadState.ReadyToInstall
                    else -> false
                }
                previous.copy(
                    isChecking = false,
                    hasChecked = true,
                    updateAvailable = true,
                    latestVersionName = manifest.versionName,
                    latestVersionCode = manifest.versionCode,
                    apkDownloadUrl = manifest.apkUrl,
                    changelog = manifest.notes,
                    showPopup = popupAllowed,
                    downloadState = downloadState,
                )
            } else {
                pendingPromptRequest = false
                if (finalApk.exists()) finalApk.delete()
                prefs.edit().remove(PREF_DOWNLOADED_VERSION).apply()
                previous.copy(
                    isChecking = false,
                    hasChecked = true,
                    updateAvailable = false,
                    latestVersionName = manifest.versionName,
                    latestVersionCode = manifest.versionCode,
                    apkDownloadUrl = "",
                    changelog = manifest.notes,
                    showPopup = false,
                    downloadState = UpdateDownloadState.Idle,
                )
            }
        }
    }

    private suspend fun performDownload(url: String, targetVersionCode: Int) {
        withContext(Dispatchers.IO) {
            try {
                if (!updateDir.exists() && !updateDir.mkdirs()) {
                    throw IllegalStateException("Could not create the updates cache directory.")
                }
                if (partApk.exists()) partApk.delete()
                if (finalApk.exists()) finalApk.delete()

                val request = Request.Builder().url(url).get().build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Update download failed (HTTP ${response.code}).")
                    }
                    val body = response.body
                        ?: throw IllegalStateException("Update download returned no data.")
                    val totalBytes = body.contentLength()
                    val totalMb = if (totalBytes > 0L) totalBytes / BYTES_PER_MB else 0.0

                    body.byteStream().use { input ->
                        FileOutputStream(partApk).use { output ->
                            val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                            var downloaded = 0L
                            var lastProgressAt = 0L
                            var lastNotificationAt = 0L
                            while (true) {
                                ensureActive()
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = SystemClock.elapsedRealtime()
                                val finished = totalBytes > 0L && downloaded >= totalBytes
                                if (now - lastProgressAt >= PROGRESS_INTERVAL_MS || finished) {
                                    lastProgressAt = now
                                    val progress = if (totalBytes > 0L) {
                                        ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                    } else {
                                        0
                                    }
                                    val nextState = UpdateDownloadState.Downloading(
                                        progress = progress,
                                        downloadedMb = downloaded / BYTES_PER_MB,
                                        totalMb = totalMb,
                                    )
                                    _state.update { it.copy(downloadState = nextState) }
                                    if (notificationActive && now - lastNotificationAt >= NOTIFICATION_INTERVAL_MS) {
                                        lastNotificationAt = now
                                        postProgressNotification(nextState)
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                }

                if (!partApk.exists() || partApk.length() <= 0L) {
                    throw IllegalStateException("Downloaded update file is empty.")
                }
                if (finalApk.exists()) finalApk.delete()
                val moved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    runCatching {
                        Files.move(
                            partApk.toPath(),
                            finalApk.toPath(),
                            StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING,
                        )
                    }.isSuccess
                } else {
                    partApk.renameTo(finalApk)
                }
                if (!moved) {
                    throw IllegalStateException("Could not finalize the downloaded update.")
                }
                prefs.edit().putInt(PREF_DOWNLOADED_VERSION, targetVersionCode).apply()
                _state.update { it.copy(downloadState = UpdateDownloadState.ReadyToInstall(finalApk)) }
                if (!appInForeground || notifyDownload || notificationActive) {
                    postReadyNotification()
                }
            } catch (e: CancellationException) {
                runCatching { if (partApk.exists()) partApk.delete() }
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update download failed: ${e.localizedMessage}")
                runCatching { if (partApk.exists()) partApk.delete() }
                val message = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Update download failed. Please try again."
                _state.update { it.copy(downloadState = UpdateDownloadState.Error(message)) }
                if (!appInForeground || notifyDownload || notificationActive) {
                    postErrorNotification(message)
                }
            }
        }
    }

    private fun installApk(context: Context, apkFile: File): Result<Unit> {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            val message = "The downloaded update file is missing. Download it again."
            _state.update { it.copy(downloadState = UpdateDownloadState.Error(message)) }
            return Result.failure(IllegalStateException(message))
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
                Result.failure(
                    IllegalStateException(
                        "Allow MONOLOG to install updates, then tap Install Update again.",
                    ),
                )
            } else {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile,
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, APK_MIME_TYPE)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Could not open the package installer.",
                ),
            )
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "App Updates",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "MONOLOG update download progress and install prompts"
            }
            appContext.getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
    }

    private fun canPostNotification(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(appContext).areNotificationsEnabled()
    }

    private fun updatePromptPendingIntent(): PendingIntent? {
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
            ?: return null
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        launchIntent.putExtra(EXTRA_OPEN_UPDATE_PROMPT, true)
        return PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    @SuppressLint("MissingPermission")
    private fun postProgressNotification(download: UpdateDownloadState.Downloading) {
        if (!canPostNotification()) return
        notificationActive = true
        val pendingIntent = updatePromptPendingIntent() ?: return
        val detail = if (download.totalMb > 0.0) {
            String.format(
                Locale.US,
                "%d%% · %.1f / %.1f MB",
                download.progress,
                download.downloadedMb,
                download.totalMb,
            )
        } else {
            String.format(Locale.US, "%d%% · %.1f MB downloaded", download.progress, download.downloadedMb)
        }
        val notification = NotificationCompat.Builder(appContext, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_update_notification)
            .setContentTitle("Downloading MONOLOG update")
            .setContentText(detail)
            .setContentIntent(pendingIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setProgress(100, download.progress.coerceIn(0, 100), download.totalMb <= 0.0)
            .build()
        NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
    }

    @SuppressLint("MissingPermission")
    private fun postReadyNotification() {
        if (!canPostNotification()) return
        notificationActive = true
        val pendingIntent = updatePromptPendingIntent() ?: return
        val versionLabel = _state.value.latestVersionName.ifBlank { "new version" }
        val notification = NotificationCompat.Builder(appContext, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_update_notification)
            .setContentTitle("MONOLOG update ready to install")
            .setContentText("Tap to install $versionLabel")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
        NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
    }

    @SuppressLint("MissingPermission")
    private fun postErrorNotification(message: String) {
        if (!canPostNotification()) return
        val pendingIntent = updatePromptPendingIntent() ?: return
        val notification = NotificationCompat.Builder(appContext, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_update_notification)
            .setContentTitle("MONOLOG update download failed")
            .setContentText(message.take(120))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .build()
        NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
    }

    private fun cancelUpdateNotification() {
        notificationActive = false
        runCatching {
            NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID)
        }
    }

    companion object {
        private const val TAG = "MonologAppUpdate"
        private const val PREFS_NAME = "monolog_update_prefs"
        private const val PREF_DOWNLOADED_VERSION = "downloaded_version_code"
        private const val UPDATES_DIR = "updates"
        private const val APK_FILE_NAME = "monolog-update.apk"
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        private const val NOTIFICATION_CHANNEL_ID = "monolog_app_updates"
        private const val NOTIFICATION_ID = 7101
        private const val DOWNLOAD_BUFFER_BYTES = 16 * 1024
        private const val BYTES_PER_MB = 1024.0 * 1024.0
        private const val PROGRESS_INTERVAL_MS = 80L
        private const val NOTIFICATION_INTERVAL_MS = 1000L
    }
}
