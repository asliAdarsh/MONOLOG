package com.example.data.remote

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.BuildConfig
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallException
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallErrorCode
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class UpToDate(
        val versionName: String,
        val versionCode: Int,
    ) : AppUpdateUiState

    data class UpdateAvailable(
        val availableVersionCode: Int,
        val isFlexibleAllowed: Boolean,
        val isImmediateAllowed: Boolean,
        val info: AppUpdateInfo,
    ) : AppUpdateUiState

    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytesToDownload: Long,
    ) : AppUpdateUiState {
        val progressFraction: Float?
            get() = if (totalBytesToDownload > 0L) {
                (bytesDownloaded.toFloat() / totalBytesToDownload.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }
    }

    data object Downloaded : AppUpdateUiState

    data class PlayStoreUnavailable(
        val message: String,
    ) : AppUpdateUiState

    data class Error(
        val message: String,
    ) : AppUpdateUiState
}

class MonologAppUpdateController(context: Context) {
    private val appContext = context.applicationContext
    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(appContext)

    private val _state = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    private var listenerRegistered = false

    private val installListener = InstallStateUpdatedListener { installState ->
        when (installState.installStatus()) {
            InstallStatus.PENDING -> {
                _state.value = AppUpdateUiState.Downloading(0L, 0L)
            }
            InstallStatus.DOWNLOADING -> {
                _state.value = AppUpdateUiState.Downloading(
                    bytesDownloaded = installState.bytesDownloaded(),
                    totalBytesToDownload = installState.totalBytesToDownload(),
                )
            }
            InstallStatus.DOWNLOADED -> {
                _state.value = AppUpdateUiState.Downloaded
            }
            InstallStatus.INSTALLED -> {
                unregisterListener()
                _state.value = AppUpdateUiState.UpToDate(
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                )
            }
            InstallStatus.FAILED -> {
                unregisterListener()
                _state.value = AppUpdateUiState.Error("Update download failed. Please try again.")
            }
            InstallStatus.CANCELED -> {
                unregisterListener()
                _state.value = AppUpdateUiState.Idle
            }
            else -> Unit
        }
    }

    fun checkForUpdates(
        silent: Boolean = false,
        resumedLauncher: ActivityResultLauncher<IntentSenderRequest>? = null,
    ) {
        if (!silent) {
            _state.value = AppUpdateUiState.Checking
        }

        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                when {
                    info.installStatus() == InstallStatus.DOWNLOADED -> {
                        _state.value = AppUpdateUiState.Downloaded
                    }
                    info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                        if (resumedLauncher != null && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                            launchUpdateFlow(resumedLauncher, info, AppUpdateType.IMMEDIATE)
                        }
                    }
                    info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE -> {
                        val flexAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                        val immAllowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
                        if (flexAllowed || immAllowed) {
                            _state.value = AppUpdateUiState.UpdateAvailable(
                                availableVersionCode = info.availableVersionCode(),
                                isFlexibleAllowed = flexAllowed,
                                isImmediateAllowed = immAllowed,
                                info = info,
                            )
                        } else if (!silent) {
                            _state.value = AppUpdateUiState.UpToDate(
                                versionName = BuildConfig.VERSION_NAME,
                                versionCode = BuildConfig.VERSION_CODE,
                            )
                        }
                    }
                    !silent -> {
                        _state.value = AppUpdateUiState.UpToDate(
                            versionName = BuildConfig.VERSION_NAME,
                            versionCode = BuildConfig.VERSION_CODE,
                        )
                    }
                }
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Play in-app update check failed: ${error.localizedMessage}")
                if (!silent) {
                    val installError = error as? InstallException
                    val code = installError?.errorCode
                    if (code == InstallErrorCode.ERROR_API_NOT_AVAILABLE ||
                        code == InstallErrorCode.ERROR_APP_NOT_OWNED ||
                        code == InstallErrorCode.ERROR_PLAY_STORE_NOT_FOUND
                    ) {
                        _state.value = AppUpdateUiState.PlayStoreUnavailable(
                            "In-app updates become active when MONOLOG is installed via Google Play. Use Google Play below to check for releases.",
                        )
                    } else {
                        _state.value = AppUpdateUiState.Error(
                            error.localizedMessage ?: "Unable to check for updates right now.",
                        )
                    }
                }
            }
    }

    fun startUpdate(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        available: AppUpdateUiState.UpdateAvailable,
    ) {
        val updateType = when {
            available.isFlexibleAllowed -> AppUpdateType.FLEXIBLE
            available.isImmediateAllowed -> AppUpdateType.IMMEDIATE
            else -> return
        }
        launchUpdateFlow(launcher, available.info, updateType)
    }

    private fun launchUpdateFlow(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        info: AppUpdateInfo,
        updateType: Int,
    ) {
        if (updateType == AppUpdateType.FLEXIBLE && !listenerRegistered) {
            appUpdateManager.registerListener(installListener)
            listenerRegistered = true
        }
        val started = runCatching {
            appUpdateManager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.newBuilder(updateType).build(),
            )
        }.getOrDefault(false)

        if (!started) {
            unregisterListener()
            _state.value = AppUpdateUiState.Error("Could not start update flow. Try opening Google Play.")
        }
    }

    fun onActivityResultCancelled() {
        unregisterListener()
        if (_state.value is AppUpdateUiState.Downloading) {
            _state.value = AppUpdateUiState.Idle
        }
    }

    fun completeUpdate() {
        appUpdateManager.completeUpdate()
    }

    fun openPlayStoreListing(context: Context): Boolean {
        val pkg = BuildConfig.APPLICATION_ID
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(marketIntent)
            true
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$pkg"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }.isSuccess
        }
    }

    fun dispose() {
        unregisterListener()
    }

    private fun unregisterListener() {
        if (listenerRegistered) {
            runCatching { appUpdateManager.unregisterListener(installListener) }
            listenerRegistered = false
        }
    }

    companion object {
        private const val TAG = "MonologAppUpdate"
    }
}
