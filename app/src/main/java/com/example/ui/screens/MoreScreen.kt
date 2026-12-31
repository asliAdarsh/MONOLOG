package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.remote.AppUpdateUiState
import com.example.data.remote.UpdateDownloadState
import com.example.data.remote.CloudinaryUploader
import com.example.data.model.AddonPlatform
import com.example.data.model.ByokProvider
import com.example.data.model.OpenCodePlan
import com.example.data.model.DiscussionComment
import com.example.data.model.DiscussionThread
import com.example.data.model.DuplicateStrategy
import com.example.data.model.ImportPreview
import com.example.data.model.JsonImportPreview
import com.example.data.model.LibrarySnapshot
import com.example.data.model.MediaEntry
import com.example.data.model.MonologThemeMode
import com.example.data.model.PlaylistCollection
import com.example.data.model.ProfileFrameStyle
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import com.example.ui.components.ByokConfigSheet
import com.example.ui.components.ChangePasswordDialog
import com.example.ui.components.HairlineBadge
import com.example.ui.components.headerSwipe
import com.example.ui.components.MonogramAvatar
import com.example.ui.components.ProfileBannerImage
import com.example.ui.theme.LocalMonologColors
import com.example.ui.theme.themeSwatchColors
import kotlinx.coroutines.launch
import java.util.Locale

private enum class PendingDocumentReadKind { JSON_BACKUP, ADDON_IMPORT }

private enum class MorePage(val label: String) {
    PROFILE("Profile"),
    ACCOUNT("Account"),
    APPEARANCE("Appearance"),
    AI("AI & Providers"),
    IMPORT_EXPORT("Import / Export"),
    ABOUT("About"),
}

private enum class MoreCategorySheet {
    INSIGHTS,
    DISPLAY,
    ACCESSIBILITY,
    AI,
    BYOK,
    SYNC,
    BACKUPS,
    ADDONS,
    UPDATES,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    prefs: UserPreferences,
    catalog: List<MediaEntry>,
    mediaStates: Map<String, UserMediaState>,
    playlists: List<PlaylistCollection>,
    discussions: List<DiscussionThread>,
    comments: List<DiscussionComment>,
    snapshots: List<LibrarySnapshot>,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    importPreview: ImportPreview?,
    jsonImportPreview: JsonImportPreview?,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
    onManualSync: () -> Unit,
    onCreateSnapshot: (String) -> Unit,
    onRestoreSnapshot: (LibrarySnapshot) -> Unit,
    onDeleteSnapshot: (String) -> Unit,
    onBuildFullJson: () -> String,
    onBuildFullCsv: () -> String,
    onBuildAddonExport: (AddonPlatform) -> String,
    onPreviewJsonImport: (String) -> Unit,
    onConfirmJsonImport: () -> Unit,
    onDismissJsonImport: () -> Unit,
    onPreviewAddonImport: (AddonPlatform, String) -> Unit,
    onLookupAniListUsername: (String) -> Unit,
    onConfirmAddonImport: (DuplicateStrategy) -> Unit,
    onDismissAddonImport: () -> Unit,
    onClearLocalCache: () -> Unit,
    onSignOut: () -> Unit,
    onOpenMediaDetail: (String) -> Unit,
    onUpdateProfileLook: (
        displayName: String,
        handleInput: String,
        bio: String,
        favoriteMedium: String,
        avatarDataOrUrl: String,
        bannerDataOrUrl: String,
        frameStyle: ProfileFrameStyle,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, cb -> cb(Result.success(Unit)) },
    onOpenMyPublicProfile: () -> Unit = {},
    configuredByokProviders: Set<ByokProvider> = emptySet(),
    availableByokModels: List<String> = emptyList(),
    isFetchingByokModels: Boolean = false,
    byokModelsStatus: String? = null,
    activeAiProviderLabel: String = "No BYOK provider configured",
    byokTestStatus: Pair<Boolean, String>? = null,
    isTestingByok: Boolean = false,
    onFetchByokModels: (ByokProvider, OpenCodePlan, String, String) -> Unit = { _, _, _, _ -> },
    onClearByokModelsState: () -> Unit = {},
    onSaveByokConfig: (ByokProvider, String, String, String?, OpenCodePlan) -> Unit = { _, _, _, _, _ -> },
    onDeleteByokKey: (ByokProvider) -> Unit = {},
    onTestByokConnection: (ByokProvider, String, String, String, OpenCodePlan) -> Unit = { _, _, _, _, _ -> },
    onClearByokTestStatus: () -> Unit = {},
    openByokSignal: Int = 0,
    appUpdateState: AppUpdateUiState = AppUpdateUiState(),
    onCheckForUpdates: () -> Unit = {},
    onStartDownload: () -> Unit = {},
    onInstallUpdate: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editingProfile by remember { mutableStateOf(false) }
    var draftName by remember(prefs.displayName) { mutableStateOf(prefs.displayName) }
    var draftHandle by remember(prefs.handle) { mutableStateOf(prefs.handle) }
    var draftBio by remember(prefs.bio) { mutableStateOf(prefs.bio) }
    var draftFavMedium by remember(prefs.favoriteMedium) { mutableStateOf(prefs.favoriteMedium) }
    var draftAvatar by remember(prefs.avatarDataOrUrl) { mutableStateOf(prefs.avatarDataOrUrl) }
    var draftBanner by remember(prefs.bannerDataOrUrl) { mutableStateOf(prefs.bannerDataOrUrl) }
    var draftFrameStyle by remember(prefs.profileFrameStyle) { mutableStateOf(prefs.profileFrameStyle) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var mediaUploadError by remember { mutableStateOf<String?>(null) }
    var isSavingProfile by remember { mutableStateOf(false) }
    var isProcessingMedia by remember { mutableStateOf(false) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessingMedia = true
                mediaUploadError = null
                val uploaded = CloudinaryUploader.uploadImage(
                    context = context,
                    uri = uri,
                    folder = CloudinaryUploader.FOLDER_AVATARS,
                    maxDimension = 512,
                )
                isProcessingMedia = false
                uploaded.fold(
                    onSuccess = { secureUrl -> draftAvatar = secureUrl },
                    onFailure = { err ->
                        mediaUploadError = err.localizedMessage ?: "Could not upload avatar image."
                    },
                )
            }
        }
    }

    val bannerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessingMedia = true
                mediaUploadError = null
                val uploaded = CloudinaryUploader.uploadImage(
                    context = context,
                    uri = uri,
                    folder = CloudinaryUploader.FOLDER_BANNERS,
                    maxDimension = 1280,
                )
                isProcessingMedia = false
                uploaded.fold(
                    onSuccess = { secureUrl -> draftBanner = secureUrl },
                    onFailure = { err ->
                        mediaUploadError = err.localizedMessage ?: "Could not upload banner image."
                    },
                )
            }
        }
    }

    var activeSheet by remember { mutableStateOf<MoreCategorySheet?>(null) }
    var activePage by remember { mutableStateOf<MorePage?>(null) }
    androidx.compose.runtime.LaunchedEffect(openByokSignal) {
        if (openByokSignal > 0) {
            activePage = MorePage.AI
            activeSheet = MoreCategorySheet.BYOK
        }
    }
    BackHandler(enabled = activePage != null) { activePage = null }
    var showSnapshotDialog by remember { mutableStateOf(false) }
    var showJsonImportDialog by remember { mutableStateOf(false) }
    var showImportGuides by remember { mutableStateOf(false) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var activeExportPreview by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var activeAddon by remember { mutableStateOf<AddonPlatform?>(null) }

    var pendingWritePayload by remember { mutableStateOf<String?>(null) }
    var pendingReadKind by remember { mutableStateOf<PendingDocumentReadKind?>(null) }
    var pendingReadAddon by remember { mutableStateOf<AddonPlatform?>(null) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { uri: Uri? ->
        val payload = pendingWritePayload
        pendingWritePayload = null
        if (uri != null && payload != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        val kind = pendingReadKind
        val addon = pendingReadAddon
        pendingReadKind = null
        pendingReadAddon = null
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                when (kind) {
                    PendingDocumentReadKind.JSON_BACKUP -> onPreviewJsonImport(content)
                    PendingDocumentReadKind.ADDON_IMPORT -> if (addon != null) onPreviewAddonImport(addon, content)
                    null -> Unit
                }
            }
        }
    }

    val trackedStates = remember(mediaStates) {
        mediaStates.values.filter { it.statusTag != null || it.rating != null || it.reviewText.isNotBlank() }
    }
    val finishedCount = remember(mediaStates) { mediaStates.values.count { it.statusTag == StatusTag.FINISHED } }
    val ratedList = remember(mediaStates) { mediaStates.values.mapNotNull { it.rating } }
    val avgRating = remember(ratedList) {
        if (ratedList.isEmpty()) "—" else String.format(Locale.US, "%.1f", ratedList.average())
    }
    val reviewsCount = remember(mediaStates) { mediaStates.values.count { it.reviewText.isNotBlank() } }
    val statusCounts = remember(mediaStates) {
        StatusTag.entries.associateWith { tag -> mediaStates.values.count { it.statusTag == tag } }
    }
    val topRatedPicks = remember(catalog, mediaStates) {
        catalog.mapNotNull { entry ->
            val r = mediaStates[entry.id]?.rating ?: return@mapNotNull null
            entry to r
        }.sortedByDescending { it.second }.take(6)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .headerSwipe(
                index = activePage?.ordinal ?: 0,
                count = MorePage.entries.size,
                enabled = activePage != null,
                onIndexChange = { activePage = MorePage.entries[it] },
            )
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            if (activePage == null) {
                Text("MORE", style = MaterialTheme.typography.headlineLarge)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { activePage = null }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to More")
                    }
                    Text(activePage!!.label, style = MaterialTheme.typography.headlineLarge)
                }
            }
        }

        if (activePage == null) {
            item {
                MoreSectionCard(title = "SETTINGS") {
                    SettingsNavigationRow(
                        icon = Icons.Outlined.Person,
                        title = "Profile",
                        subtitle = "${prefs.displayName} · ${prefs.handle}",
                        onClick = { activePage = MorePage.PROFILE },
                        testTag = "more_page_profile",
                    )
                    HorizontalDivider(color = ext.hairlineBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.Lock,
                        title = "Account",
                        subtitle = "App updates, password, sync, and sign out",
                        onClick = { activePage = MorePage.ACCOUNT },
                        testTag = "more_page_account",
                    )
                    HorizontalDivider(color = ext.hairlineBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.Tune,
                        title = "Appearance",
                        subtitle = "Theme, layout, accessibility, and privacy",
                        onClick = { activePage = MorePage.APPEARANCE },
                        testTag = "more_page_appearance",
                    )
                    HorizontalDivider(color = ext.hairlineBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.Key,
                        title = "AI & Providers",
                        subtitle = activeAiProviderLabel,
                        onClick = { activePage = MorePage.AI },
                        testTag = "more_page_ai",
                    )
                    HorizontalDivider(color = ext.hairlineBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.Backup,
                        title = "Import / Export",
                        subtitle = "Backups, snapshots, MAL, Letterboxd, IMDb, AniList",
                        onClick = { activePage = MorePage.IMPORT_EXPORT },
                        testTag = "more_page_import_export",
                    )
                    HorizontalDivider(color = ext.hairlineBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.Info,
                        title = "About",
                        subtitle = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        onClick = { activePage = MorePage.ABOUT },
                        testTag = "more_page_about",
                    )
                }
            }
        }

        if (activePage == MorePage.PROFILE) {
        // 1. Compact Editorial Profile Card
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
                modifier = Modifier.fillMaxWidth().testTag("profile_bento_card"),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp),
                    ) {
                        ProfileBannerImage(
                            bannerDataOrUrl = if (editingProfile) draftBanner else prefs.bannerDataOrUrl,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.25f),
                                            Color.Black.copy(alpha = 0.85f),
                                        ),
                                    ),
                                ),
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MonogramAvatar(
                                name = if (editingProfile) draftName.ifBlank { prefs.displayName } else prefs.displayName,
                                imageUrl = if (editingProfile) draftAvatar else prefs.avatarDataOrUrl,
                                frameStyle = if (editingProfile) draftFrameStyle else prefs.profileFrameStyle,
                                size = 52.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (editingProfile) draftName.ifBlank { prefs.displayName } else prefs.displayName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (editingProfile) draftHandle.ifBlank { prefs.handle } else prefs.handle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.8f),
                                    )
                                    HairlineBadge(text = (if (editingProfile) draftFavMedium else prefs.favoriteMedium).uppercase())
                                }
                            }
                            IconButton(
                                onClick = {
                                    if (!editingProfile) {
                                        draftName = prefs.displayName
                                        draftHandle = prefs.handle
                                        draftBio = prefs.bio
                                        draftFavMedium = prefs.favoriteMedium
                                        draftAvatar = prefs.avatarDataOrUrl
                                        draftBanner = prefs.bannerDataOrUrl
                                        draftFrameStyle = prefs.profileFrameStyle
                                        profileError = null
                                    }
                                    editingProfile = !editingProfile
                                },
                                modifier = Modifier.testTag("edit_profile_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit Profile Look",
                                    tint = Color.White,
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (editingProfile) {
                            Text(
                                text = "PROFILE LOOK EDITOR",
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.mutedText,
                            )
                            Text(
                                text = "Avatar Photo",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.mutedText,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        avatarPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    enabled = !isProcessingMedia && !isSavingProfile,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pick_avatar_button"),
                                ) {
                                    Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Choose Avatar")
                                }
                                if (draftAvatar.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { draftAvatar = "" },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("reset_avatar_button"),
                                    ) {
                                        Text("Reset")
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Banner Image or Preset",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.mutedText,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        bannerPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    enabled = !isProcessingMedia && !isSavingProfile,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pick_banner_button"),
                                ) {
                                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Choose Banner")
                                }
                            }
                            if (isProcessingMedia) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "Uploading image to Cloudinary…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText,
                                    )
                                }
                            }
                            if (mediaUploadError != null) {
                                Text(
                                    text = mediaUploadError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            val bannerPresets = remember {
                                listOf(
                                    "" to "Cinema",
                                    "preset:noir" to "Noir",
                                    "preset:crimson" to "Crimson",
                                    "preset:slate" to "Slate",
                                    "preset:olive" to "Olive",
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                bannerPresets.forEach { (presetKey, label) ->
                                    FilterChip(
                                        selected = draftBanner == presetKey,
                                        onClick = { draftBanner = presetKey },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("banner_preset_${label.lowercase()}"),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Avatar Frame Style",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.mutedText,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ProfileFrameStyle.entries.forEach { frame ->
                                    FilterChip(
                                        selected = draftFrameStyle == frame,
                                        onClick = { draftFrameStyle = frame },
                                        label = { Text(frame.label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("frame_style_${frame.name.lowercase()}"),
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = draftName,
                                onValueChange = { draftName = it },
                                label = { Text("Display Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
                            )
                            OutlinedTextField(
                                value = draftHandle,
                                onValueChange = {
                                    draftHandle = it
                                    profileError = null
                                },
                                label = { Text("Username (@handle)") },
                                supportingText = { Text("Unique handle used for sign-in and your public profile.") },
                                singleLine = true,
                                isError = profileError != null,
                                modifier = Modifier.fillMaxWidth().testTag("profile_handle_input"),
                            )
                            OutlinedTextField(
                                value = draftBio,
                                onValueChange = { draftBio = it },
                                label = { Text("Bio") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("profile_bio_input"),
                            )
                            Text("Favorite Medium", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("All", "Movie", "TV Show", "Anime").forEach { m ->
                                    FilterChip(
                                        selected = draftFavMedium == m,
                                        onClick = { draftFavMedium = m },
                                        label = { Text(m, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                            if (profileError != null) {
                                Text(
                                    text = profileError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        editingProfile = false
                                        profileError = null
                                        mediaUploadError = null
                                    },
                                    enabled = !isSavingProfile,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { Text("Cancel") }
                                Button(
                                    enabled = !isProcessingMedia && !isSavingProfile,
                                    onClick = {
                                        isSavingProfile = true
                                        profileError = null
                                        onUpdateProfileLook(
                                            draftName,
                                            draftHandle,
                                            draftBio,
                                            draftFavMedium,
                                            draftAvatar,
                                            draftBanner,
                                            draftFrameStyle,
                                        ) { result ->
                                            isSavingProfile = false
                                            result.fold(
                                                onSuccess = { editingProfile = false },
                                                onFailure = { err ->
                                                    profileError = err.localizedMessage ?: "Could not update profile."
                                                },
                                            )
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("save_profile_button"),
                                ) {
                                    Text(
                                        when {
                                            isProcessingMedia -> "Uploading…"
                                            isSavingProfile -> "Saving…"
                                            else -> "Save Look"
                                        },
                                    )
                                }
                            }
                        } else {
                            if (prefs.bio.isNotBlank()) {
                                Text(
                                    text = prefs.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenMyPublicProfile,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("view_public_profile_button"),
                            ) {
                                Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("View My Public Profile")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MoreStatTile("Tracked", trackedStates.size.toString(), Modifier.weight(1f))
                            MoreStatTile("Finished", finishedCount.toString(), Modifier.weight(1f))
                            MoreStatTile("Avg Score", avgRating, Modifier.weight(1f))
                            MoreStatTile("Collections", playlists.size.toString(), Modifier.weight(1f))
                        }

                        HorizontalDivider(color = ext.hairlineBorder)
                        SettingsNavigationRow(
                            icon = Icons.Outlined.BarChart,
                            title = "Insights & Top Picks",
                            subtitle = "Status breakdown, reviews ($reviewsCount), and highest rated",
                            onClick = { activeSheet = MoreCategorySheet.INSIGHTS },
                            testTag = "open_insights_button",
                        )
                    }
                }
            }
        }
        }

        if (activePage == MorePage.AI) {
        // 2. AI Search (BYOK Provider & Search Preferences)
        item {
            MoreSectionCard(title = "AI SEARCH") {
                val usingByok = prefs.byokProvider in configuredByokProviders
                SettingsNavigationRow(
                    icon = Icons.Outlined.Key,
                    title = "AI Provider & API Key (BYOK)",
                    subtitle = "$activeAiProviderLabel · Encrypted on-device",
                    trailingBadge = if (usingByok) "BYOK" else "CONFIGURE",
                    onClick = { activeSheet = MoreCategorySheet.BYOK },
                    testTag = "open_byok_sheet",
                )
                HorizontalDivider(color = ext.hairlineBorder)
                SettingsNavigationRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Match Threshold & Queue Preferences",
                    subtitle = "${prefs.aiMatchThreshold}% minimum match · ${
                        if (prefs.aiIncludePlanToWatch) "Includes queue" else "Watched only"
                    }",
                    onClick = { activeSheet = MoreCategorySheet.AI },
                    testTag = "open_ai_sheet",
                )
            }
        }
        }

        if (activePage == MorePage.APPEARANCE) {
        // 3. Settings (Appearance, Display & Layout, Accessibility & Privacy)
        item {
            MoreSectionCard(title = "SETTINGS") {
                Text("APPEARANCE & THEME", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(MonologThemeMode.entries, key = { it.name }) { mode ->
                        ThemeSwatchCard(
                            mode = mode,
                            selected = prefs.themeMode == mode,
                            onClick = { onUpdatePreferences { it.copy(themeMode = mode) } },
                            modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
                        )
                    }
                }
                HorizontalDivider(color = ext.hairlineBorder)
                SettingsSwitchItem(
                    title = "Grayscale Artwork",
                    subtitle = "Desaturate all posters into editorial monochrome.",
                    checked = prefs.grayscaleArtwork,
                    onCheckedChange = { c -> onUpdatePreferences { it.copy(grayscaleArtwork = c) } },
                    testTag = "toggle_grayscale",
                )
                HorizontalDivider(color = ext.hairlineBorder)
                SettingsNavigationRow(
                    icon = Icons.Outlined.GridView,
                    title = "Display & Layout",
                    subtitle = buildString {
                        append("${prefs.viewMode.label} view · ${prefs.defaultSort.label}")
                        if (prefs.compactDensity) append(" · Compact")
                    },
                    onClick = { activeSheet = MoreCategorySheet.DISPLAY },
                    testTag = "open_display_sheet",
                )
                HorizontalDivider(color = ext.hairlineBorder)
                SettingsNavigationRow(
                    icon = Icons.Outlined.Tune,
                    title = "Accessibility & Privacy",
                    subtitle = "${String.format(Locale.US, "%.2f", prefs.fontScale)}x font · ${
                        if (prefs.blurSpoilers) "Spoilers blurred" else "Spoilers visible"
                    }",
                    onClick = { activeSheet = MoreCategorySheet.ACCESSIBILITY },
                    testTag = "open_accessibility_sheet",
                )
            }
        }
        }

        if (activePage == MorePage.IMPORT_EXPORT) {
        // 4. Data, Sync & Import Hub
        item {
            MoreSectionCard(title = "DATA, SYNC & IMPORT") {
                SettingsNavigationRow(
                    icon = if (prefs.offlineModeEnabled) Icons.Outlined.CloudOff else Icons.Outlined.CloudDone,
                    title = "Cloud Sync & Offline Mode",
                    subtitle = if (prefs.offlineModeEnabled) {
                        "Offline local mode · $pendingSyncCount pending"
                    } else {
                        "Firestore cloud sync · $pendingSyncCount pending"
                    },
                    trailingBadge = if (isSyncing) "SYNCING" else if (prefs.offlineModeEnabled) "OFFLINE" else "ONLINE",
                    onClick = { activeSheet = MoreCategorySheet.SYNC },
                    testTag = "open_sync_sheet",
                )
                HorizontalDivider(color = ext.hairlineBorder)
                SettingsNavigationRow(
                    icon = Icons.Outlined.Backup,
                    title = "Backups & Snapshots",
                    subtitle = "${snapshots.size} saved snapshots · JSON & CSV export/import",
                    onClick = { activeSheet = MoreCategorySheet.BACKUPS },
                    testTag = "open_backups_sheet",
                )
                HorizontalDivider(color = ext.hairlineBorder)
                SettingsNavigationRow(
                    icon = Icons.Outlined.SwapHoriz,
                    title = "Import & Export Services",
                    subtitle = "MyAnimeList, Letterboxd, IMDb, AniList",
                    onClick = { activeSheet = MoreCategorySheet.ADDONS },
                    testTag = "open_addons_sheet",
                )
                HorizontalDivider(color = ext.hairlineBorder)
                SettingsNavigationRow(
                    icon = Icons.Outlined.SwapHoriz,
                    title = "Import & Export Guides",
                    subtitle = "Step-by-step instructions for Letterboxd, MAL, IMDb, and AniList",
                    onClick = { showImportGuides = true },
                    testTag = "open_import_guides",
                )
            }
        }
        }

        if (activePage == MorePage.ACCOUNT) {
        // 5. Account, Updates & Cache
        item {
            MoreSectionCard(title = "ACCOUNT") {
                val downloadState = appUpdateState.downloadState
                val updateSubtitle = when {
                    appUpdateState.isChecking -> "Checking for updates..."
                    downloadState is UpdateDownloadState.Downloading ->
                        "Downloading update · ${downloadState.progress}%"
                    downloadState is UpdateDownloadState.ReadyToInstall -> "Update ready to install · Tap to review"
                    downloadState is UpdateDownloadState.Error -> "Update check failed · Tap to retry"
                    appUpdateState.updateAvailable -> "Version ${appUpdateState.latestVersionName.ifBlank { BuildConfig.VERSION_NAME }} ready · Tap to download"
                    appUpdateState.hasChecked -> "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · Up to date"
                    else -> "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · Check for updates"
                }
                val updateBadge = when {
                    downloadState is UpdateDownloadState.ReadyToInstall -> "INSTALL"
                    downloadState is UpdateDownloadState.Downloading -> "${downloadState.progress}%"
                    appUpdateState.updateAvailable -> "UPDATE"
                    else -> "v${BuildConfig.VERSION_NAME}"
                }
                SettingsNavigationRow(
                    icon = Icons.Outlined.SystemUpdate,
                    title = "App Updates",
                    subtitle = updateSubtitle,
                    trailingBadge = updateBadge,
                    onClick = { activeSheet = MoreCategorySheet.UPDATES },
                    testTag = "open_updates_sheet",
                )
                HorizontalDivider(color = ext.hairlineBorder)

                SettingsNavigationRow(
                     icon = Icons.Outlined.Lock,
                     title = "Change Password",
                     subtitle = "Update the password for your email sign-in",
                     onClick = { showChangePasswordDialog = true },
                     testTag = "open_change_password_button",
                 )
                 HorizontalDivider(color = ext.hairlineBorder)

                 OutlinedButton(
                     onClick = { showClearCacheConfirm = true },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("clear_cache_button"),
                ) {
                    Text("Clear Local Catalog Cache")
                }

                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.elevatedSurface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
        }

        if (activePage == MorePage.ABOUT) {
            item {
                MoreSectionCard(title = "ABOUT MONOLOG") {
                    Text(
                        "MONOLOG ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "An editorial, offline-first archive for Movies, TV Shows, and Anime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                    HorizontalDivider(color = ext.hairlineBorder)
                    SettingsNavigationRow(
                        icon = Icons.Outlined.SystemUpdate,
                        title = "App Updates",
                        subtitle = "Check for the latest MONOLOG release",
                        onClick = { activeSheet = MoreCategorySheet.UPDATES },
                        testTag = "about_updates_button",
                    )
                    HorizontalDivider(color = ext.hairlineBorder)
                    Text(
                        "Catalog metadata is provided by TMDB, AniList, Jikan, and OMDb. Community media is stored through Cloudinary and GIPHY.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                }
            }
        }
    }

    when (activeSheet) {
        MoreCategorySheet.INSIGHTS -> LibraryInsightsSheet(
            prefs = prefs,
            statusCounts = statusCounts,
            reviewsCount = reviewsCount,
            discussionsCount = discussions.size,
            commentsCount = comments.size,
            topRatedPicks = topRatedPicks,
            onOpenMediaDetail = onOpenMediaDetail,
            onDismiss = { activeSheet = null },
        )
        MoreCategorySheet.DISPLAY -> DisplayPreferencesSheet(
            prefs = prefs,
            onUpdatePreferences = onUpdatePreferences,
            onDismiss = { activeSheet = null },
        )
        MoreCategorySheet.ACCESSIBILITY -> AccessibilityPrivacySheet(
            prefs = prefs,
            onUpdatePreferences = onUpdatePreferences,
            onDismiss = { activeSheet = null },
        )
        MoreCategorySheet.AI -> AiPreferencesSheet(
            prefs = prefs,
            onUpdatePreferences = onUpdatePreferences,
            onDismiss = { activeSheet = null },
        )
        MoreCategorySheet.BYOK -> ByokConfigSheet(
            prefs = prefs,
            configuredProviders = configuredByokProviders,
            availableModels = availableByokModels,
            isFetchingModels = isFetchingByokModels,
            modelsStatus = byokModelsStatus,
            testStatus = byokTestStatus,
            isTesting = isTestingByok,
            onFetchModels = onFetchByokModels,
            onClearModelsState = onClearByokModelsState,
            onSaveConfig = onSaveByokConfig,
            onDeleteKey = onDeleteByokKey,
            onTestConnection = onTestByokConnection,
            onClearTestStatus = onClearByokTestStatus,
            onDismiss = { activeSheet = null },
        )
        MoreCategorySheet.SYNC -> SyncAndCacheSheet(
            prefs = prefs,
            pendingSyncCount = pendingSyncCount,
            isSyncing = isSyncing,
            onUpdatePreferences = onUpdatePreferences,
            onManualSync = onManualSync,
            onRequestClearCache = { showClearCacheConfirm = true },
            onDismiss = { activeSheet = null },
        )
        MoreCategorySheet.BACKUPS -> BackupsSheet(
            snapshots = snapshots,
            onCreateSnapshot = { showSnapshotDialog = true },
            onExportJson = {
                val json = onBuildFullJson()
                activeExportPreview = Triple("MONOLOG Full JSON Backup", "monolog_backup.json", json)
            },
            onExportCsv = {
                val csv = onBuildFullCsv()
                activeExportPreview = Triple("MONOLOG Library CSV", "monolog_library.csv", csv)
            },
            onImportJson = { showJsonImportDialog = true },
            onRestoreSnapshot = onRestoreSnapshot,
            onDeleteSnapshot = onDeleteSnapshot,
            onDismiss = { activeSheet = null },
        )
        MoreCategorySheet.ADDONS -> AddonsHubSheet(
            onSelectAddon = { platform -> activeAddon = platform },
            onDismiss = { activeSheet = null },
        )
        MoreCategorySheet.UPDATES -> AppUpdatesSheet(
            updateState = appUpdateState,
            onCheckForUpdates = onCheckForUpdates,
            onStartDownload = onStartDownload,
            onInstallUpdate = onInstallUpdate,
            onDismiss = { activeSheet = null },
        )
        null -> Unit
    }

    if (showSnapshotDialog) {
        CreateSnapshotDialog(
            onDismiss = { showSnapshotDialog = false },
            onConfirm = onCreateSnapshot,
        )
    }

    activeExportPreview?.let { (title, filename, payload) ->
        ExportPreviewDialog(
            title = title,
            payload = payload,
            onSaveToFile = {
                pendingWritePayload = payload
                activeExportPreview = null
                createDocumentLauncher.launch(filename)
            },
            onDismiss = { activeExportPreview = null },
        )
    }

    if (showImportGuides) {
        ImportGuidesSheet(onDismiss = { showImportGuides = false })
    }

    if (showJsonImportDialog) {
        JsonImportDialog(
            onPickJsonFile = {
                pendingReadKind = PendingDocumentReadKind.JSON_BACKUP
                openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onPreviewPastedJson = onPreviewJsonImport,
            onDismiss = { showJsonImportDialog = false },
        )
    }

    jsonImportPreview?.let { preview ->
        JsonImportConfirmDialog(
            preview = preview,
            onConfirm = onConfirmJsonImport,
            onDismiss = onDismissJsonImport,
        )
    }

    activeAddon?.let { platform ->
        val exportText = remember(platform, mediaStates) { onBuildAddonExport(platform) }
        val extName = when (platform) {
            AddonPlatform.MAL -> "monolog_mal_export.xml"
            AddonPlatform.LETTERBOXD -> "monolog_letterboxd.csv"
            AddonPlatform.IMDB -> "monolog_imdb.csv"
            AddonPlatform.ANILIST -> "monolog_anilist.json"
        }
        AddonWorkspaceDialog(
            platform = platform,
            exportPayload = exportText,
            onSaveExportFile = {
                pendingWritePayload = exportText
                activeAddon = null
                createDocumentLauncher.launch(extName)
            },
            onPickImportFile = {
                pendingReadKind = PendingDocumentReadKind.ADDON_IMPORT
                pendingReadAddon = platform
                openDocumentLauncher.launch(arrayOf("*/*"))
            },
            onPreviewImportText = { raw -> onPreviewAddonImport(platform, raw) },
            onLookupAniListUsername = onLookupAniListUsername,
            onDismiss = { activeAddon = null },
        )
    }

    importPreview?.let { preview ->
        AddonImportPreviewDialog(
            preview = preview,
            onConfirm = onConfirmAddonImport,
            onDismiss = onDismissAddonImport,
        )
    }

     if (showClearCacheConfirm) {
         ClearCacheConfirmDialog(
             onConfirm = onClearLocalCache,
             onDismiss = { showClearCacheConfirm = false },
         )
     }
     if (showChangePasswordDialog) {
         ChangePasswordDialog(onDismiss = { showChangePasswordDialog = false })
     }
 }

@Composable
private fun ThemeSwatchCard(
    mode: MonologThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalMonologColors.current
    val swatch = remember(mode) { themeSwatchColors(mode) }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else ext.hairlineBorder
    val containerColor = if (selected) ext.elevatedSurface else MaterialTheme.colorScheme.surface

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .width(96.dp)
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(swatch.background)
                    .border(1.dp, swatch.border, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(swatch.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "${mode.label} selected",
                            tint = swatch.background,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
            }
            Text(
                text = mode.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MoreSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val ext = LocalMonologColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.hairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
            content()
        }
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null,
    testTag: String? = null,
) {
    val ext = LocalMonologColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = ext.elevatedSurface,
            border = BorderStroke(1.dp, ext.hairlineBorder),
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ext.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailingBadge != null) {
            HairlineBadge(text = trailingBadge)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = ext.mutedText,
            modifier = Modifier.size(20.dp),
        )
    }
}
