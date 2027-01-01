package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.ByokProvider
import com.example.data.model.OpenCodePlan
import com.example.data.model.UserPreferences
import com.example.ui.theme.LocalMonologColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ByokConfigSheet(
    prefs: UserPreferences,
    configuredProviders: Set<ByokProvider>,
    availableModels: List<String>,
    isFetchingModels: Boolean,
    modelsStatus: String?,
    testStatus: Pair<Boolean, String>?,
    isTesting: Boolean,
    onFetchModels: (provider: ByokProvider, openCodePlan: OpenCodePlan, customBaseUrl: String, apiKeyInput: String) -> Unit,
    onClearModelsState: () -> Unit,
    onSaveConfig: (provider: ByokProvider, model: String, customBaseUrl: String, newApiKeyInput: String?, openCodePlan: OpenCodePlan) -> Unit,
    onDeleteKey: (ByokProvider) -> Unit,
    onTestConnection: (provider: ByokProvider, model: String, customBaseUrl: String, apiKeyInput: String, openCodePlan: OpenCodePlan) -> Unit,
    onClearTestStatus: () -> Unit,
    onDismiss: () -> Unit,
    embedded: Boolean = false,
) {
    val ext = LocalMonologColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val selectableProviders = remember {
        ByokProvider.entries.filter { it != ByokProvider.BUILT_IN }
    }
    val initialProvider = remember(prefs.byokProvider) {
        prefs.byokProvider.takeIf { it in selectableProviders } ?: selectableProviders.first()
    }
    var selectedProvider by remember { mutableStateOf(initialProvider) }
    var selectedOpenCodePlan by remember { mutableStateOf(prefs.openCodePlan) }
    var modelInput by remember {
        mutableStateOf(
            prefs.byokModel.ifBlank {
                initialProvider.effectiveCuratedModels(prefs.openCodePlan).firstOrNull().orEmpty()
            },
        )
    }
    var customBaseUrl by remember {
        mutableStateOf(
            if (initialProvider == ByokProvider.OPENCODE) {
                prefs.byokCustomBaseUrl.takeIf { it.isNotBlank() && it != OpenCodePlan.ZEN.baseUrl && it != OpenCodePlan.GO.baseUrl }
                    ?: prefs.openCodePlan.baseUrl
            } else {
                prefs.byokCustomBaseUrl.ifBlank { initialProvider.defaultBaseUrl }
            },
        )
    }
    var apiKeyInput by remember { mutableStateOf("") }
    var revealKey by remember { mutableStateOf(false) }
    var useCustomModelId by remember { mutableStateOf(false) }
    var pendingDeleteProvider by remember { mutableStateOf<ByokProvider?>(null) }

    val hasSavedKey = selectedProvider in configuredProviders

    val effectiveModelOptions = remember(selectedProvider, selectedOpenCodePlan, availableModels) {
        val base = if (availableModels.isNotEmpty()) {
            availableModels
        } else {
            selectedProvider.effectiveCuratedModels(selectedOpenCodePlan)
        }
        val list = if (modelInput.isNotBlank() && modelInput !in base) listOf(modelInput) + base else base
        list.distinct()
    }

    LaunchedEffect(selectedProvider, selectedOpenCodePlan) {
        onClearTestStatus()
        onFetchModels(selectedProvider, selectedOpenCodePlan, customBaseUrl.trim(), apiKeyInput.trim())
    }

    LaunchedEffect(availableModels) {
        if (availableModels.isNotEmpty() && (modelInput.isBlank() || modelInput !in availableModels)) {
            if (!useCustomModelId) {
                modelInput = availableModels.first()
            }
        }
    }

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (embedded) {
                        Modifier
                    } else {
                        Modifier.verticalScroll(rememberScrollState())
                    },
                )
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("AI Provider & API Key", style = MaterialTheme.typography.headlineSmall)
                HairlineBadge(text = "ENCRYPTED", filled = true)
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.elevatedSurface,
                border = BorderStroke(1.dp, ext.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Keys are encrypted on this device with Android Keystore AES-256 and never synced to cloud or backups. AI Search requires a configured BYOK provider and API key.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText,
                    )
                }
            }

            Text("PROVIDER", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                selectableProviders.forEach { provider ->
                    val selected = selectedProvider == provider
                    val configured = provider in configuredProviders
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedProvider = provider
                            val planForProvider = if (provider == ByokProvider.OPENCODE) selectedOpenCodePlan else OpenCodePlan.ZEN
                            modelInput = if (provider == prefs.byokProvider && prefs.byokModel.isNotBlank()) {
                                prefs.byokModel
                            } else {
                                provider.effectiveCuratedModels(planForProvider).firstOrNull().orEmpty()
                            }
                            customBaseUrl = if (provider == ByokProvider.OPENCODE) {
                                planForProvider.baseUrl
                            } else if (provider == prefs.byokProvider) {
                                prefs.byokCustomBaseUrl.ifBlank { provider.defaultBaseUrl }
                            } else {
                                provider.defaultBaseUrl
                            }
                            apiKeyInput = ""
                            revealKey = false
                            useCustomModelId = false
                        },
                        label = {
                            Text(
                                text = if (configured && provider.requiresKey) "${provider.shortLabel} •" else provider.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.testTag("byok_provider_${provider.name.lowercase()}"),
                    )
                }
            }

            if (selectedProvider == ByokProvider.BUILT_IN) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.elevatedSurface,
                    border = BorderStroke(1.dp, ext.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("Built-in AI (Firebase AI Logic)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Uses MONOLOG's built-in Gemini story search automatically with zero API key setup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                    }
                }
            } else {
                HorizontalDivider(color = ext.hairlineBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (selectedProvider == ByokProvider.OPENCODE) selectedOpenCodePlan.label else selectedProvider.label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    if (hasSavedKey) {
                        HairlineBadge(text = "SAVED ON DEVICE", filled = true)
                    }
                }

                // Single OpenCode provider with Zen / Go plan toggle sharing one encrypted key
                if (selectedProvider == ByokProvider.OPENCODE) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("OPENCODE PLAN", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OpenCodePlan.entries.forEach { plan ->
                                val selected = selectedOpenCodePlan == plan
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else ext.elevatedSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else ext.hairlineBorder,
                                    ),
                                    onClick = {
                                        if (selectedOpenCodePlan != plan) {
                                            selectedOpenCodePlan = plan
                                            customBaseUrl = plan.baseUrl
                                            modelInput = plan.curatedModels.firstOrNull().orEmpty()
                                            useCustomModelId = false
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .testTag("byok_opencode_plan_${plan.name.lowercase()}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = plan.label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = plan.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else ext.mutedText,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = {
                        apiKeyInput = it
                        onClearTestStatus()
                    },
                    label = {
                        Text(
                            if (hasSavedKey) {
                                "Replace ${selectedProvider.shortLabel} API key (optional)"
                            } else {
                                "${selectedProvider.shortLabel} API Key (${selectedProvider.keyHint})"
                            },
                        )
                    },
                    placeholder = { Text(selectedProvider.keyHint) },
                    leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        IconButton(onClick = { revealKey = !revealKey }) {
                            Icon(
                                imageVector = if (revealKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (revealKey) "Hide API key" else "Show API key",
                            )
                        }
                    },
                    visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("byok_api_key_input"),
                )

                if (hasSavedKey) {
                    OutlinedButton(
                        onClick = { pendingDeleteProvider = selectedProvider },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("byok_remove_key_button"),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove Saved ${selectedProvider.shortLabel} Key")
                    }
                }

                // Model Selector Dropdown + Live Refresh
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("MODEL", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                    TextButton(
                        onClick = {
                            onFetchModels(
                                selectedProvider,
                                selectedOpenCodePlan,
                                customBaseUrl.trim(),
                                apiKeyInput.trim(),
                            )
                        },
                        enabled = !isFetchingModels && (hasSavedKey || apiKeyInput.isNotBlank()),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("byok_refresh_models_button"),
                    ) {
                        if (isFetchingModels) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Load Plan Models")
                    }
                }

                if (effectiveModelOptions.isNotEmpty() && !useCustomModelId) {
                    val selectedDisplayModel = modelInput.takeIf { it in effectiveModelOptions }
                        ?: effectiveModelOptions.first()
                    EditorialDropdownField(
                        label = "Select Model",
                        selectedOption = selectedDisplayModel,
                        options = effectiveModelOptions,
                        optionLabel = { it },
                        onSelect = { chosen ->
                            modelInput = chosen
                            onClearTestStatus()
                        },
                        testTag = "byok_model_dropdown",
                    )
                } else {
                    OutlinedTextField(
                        value = modelInput,
                        onValueChange = {
                            modelInput = it
                            onClearTestStatus()
                        },
                        label = { Text("Custom Model ID") },
                        placeholder = {
                            Text(selectedProvider.effectiveCuratedModels(selectedOpenCodePlan).firstOrNull() ?: "gpt-4o-mini")
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("byok_model_input"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    modelsStatus?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText,
                            modifier = Modifier.weight(1f),
                        )
                    } ?: Spacer(modifier = Modifier.weight(1f))
                    if (effectiveModelOptions.isNotEmpty()) {
                        TextButton(
                            onClick = { useCustomModelId = !useCustomModelId },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = if (useCustomModelId) "Use Dropdown" else "Custom ID",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customBaseUrl,
                    onValueChange = {
                        customBaseUrl = it
                        onClearTestStatus()
                    },
                    label = {
                        Text(if (selectedProvider == ByokProvider.CUSTOM) "HTTPS Base URL (Required)" else "Base URL (Optional override)")
                    },
                    placeholder = {
                        Text(selectedProvider.effectiveBaseUrl(selectedOpenCodePlan).ifBlank { "https://api.example.com/v1" })
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("byok_base_url_input"),
                )

                testStatus?.let { (ok, message) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.elevatedSurface,
                        border = BorderStroke(
                            1.dp,
                            if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ok) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        onTestConnection(
                            selectedProvider,
                            modelInput.trim(),
                            customBaseUrl.trim(),
                            apiKeyInput.trim(),
                            selectedOpenCodePlan,
                        )
                    },
                    enabled = !isTesting && (hasSavedKey || apiKeyInput.isNotBlank()) &&
                        (selectedProvider != ByokProvider.CUSTOM || customBaseUrl.trim().startsWith("https://")),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("byok_test_connection_button"),
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Testing Connection...")
                    } else {
                        Text("Test Connection")
                    }
                }
            }

            Button(
                onClick = {
                    val finalModel = modelInput.trim().ifBlank {
                        effectiveModelOptions.firstOrNull().orEmpty()
                    }
                    onSaveConfig(
                        selectedProvider,
                        finalModel,
                        customBaseUrl.trim(),
                        apiKeyInput.trim().takeIf { it.isNotBlank() },
                        selectedOpenCodePlan,
                    )
                    if (!embedded) onDismiss()
                },
                enabled = (hasSavedKey || apiKeyInput.isNotBlank()) &&
                    (selectedProvider != ByokProvider.CUSTOM || customBaseUrl.trim().startsWith("https://")),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("byok_save_button"),
            ) {
                Text(
                    when (selectedProvider) {
                        ByokProvider.OPENCODE -> "Save ${selectedOpenCodePlan.label} Settings"
                        else -> "Save ${selectedProvider.shortLabel} Settings"
                    },
                )
            }
        }
    }

    if (embedded) {
        content()
    } else {
        ModalBottomSheet(
            onDismissRequest = {
                onClearTestStatus()
                onDismiss()
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            content()
        }
    }

    pendingDeleteProvider?.let { provider ->
        ConfirmDeleteDialog(
            title = "Remove API key?",
            message = "The saved ${provider.shortLabel} API key will be deleted from this device.",
            confirmLabel = "Remove Key",
            onConfirm = {
                pendingDeleteProvider = null
                onDeleteKey(provider)
                apiKeyInput = ""
            },
            onDismiss = { pendingDeleteProvider = null },
        )
    }
}
