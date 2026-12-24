package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.update.GitHubRepoConfig
import com.example.data.update.InstalledAppVersion
import com.example.data.update.UpdateReleaseInfo
import com.example.data.update.UpdateUiState
import com.example.ui.theme.FredokaFontFamily

@Composable
fun AppUpdateCard(
    installedVersion: InstalledAppVersion,
    repoConfig: GitHubRepoConfig?,
    updateState: UpdateUiState,
    isBuiltInRepo: Boolean,
    onCheckNow: () -> Unit,
    onSaveRepo: (String) -> String?,
    onClearRepo: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showRepoEditor by remember { mutableStateOf(false) }
    var repoInput by remember(repoConfig) { mutableStateOf(repoConfig?.slug.orEmpty()) }
    var inputError by remember { mutableStateOf<String?>(null) }

    val statusText = when (updateState) {
        UpdateUiState.NotConfigured -> "Connect your GitHub repo to enable automatic updates"
        UpdateUiState.Idle -> repoConfig?.let { "Linked to ${it.slug}" } ?: "Ready to check"
        UpdateUiState.Checking -> "Checking GitHub Releases…"
        is UpdateUiState.UpToDate -> "You're on the latest version"
        is UpdateUiState.Available -> if (updateState.isForced) {
            "Required update: v${updateState.info.versionName} (Build ${updateState.info.versionCode})"
        } else {
            "New update: v${updateState.info.versionName} (Build ${updateState.info.versionCode})"
        }
        is UpdateUiState.Downloading -> "Downloading update… ${if (updateState.totalBytes > 0) "${updateState.percent}%" else ""}"
        is UpdateUiState.Verifying -> "Verifying APK integrity & signature…"
        is UpdateUiState.NeedsInstallPermission -> "Allow unknown app install to finish update"
        is UpdateUiState.ReadyToInstall -> "Ready to install v${updateState.info.versionName}"
        is UpdateUiState.Error -> updateState.message
    }

    val statusColor by animateColorAsState(
        targetValue = when (updateState) {
            is UpdateUiState.UpToDate -> Color(0xFF2EE8A5)
            is UpdateUiState.Available -> if (updateState.isForced) Color(0xFFFF5277) else MaterialTheme.colorScheme.primary
            is UpdateUiState.Error -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "update_status_color"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
            .testTag("app_update_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (updateState is UpdateUiState.Checking || updateState is UpdateUiState.Verifying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.4.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (updateState is UpdateUiState.UpToDate) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Up to date",
                            tint = Color(0xFF2EE8A5),
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_shield),
                            contentDescription = "App updates",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "App Updates",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "v${installedVersion.versionName} (${installedVersion.versionCode})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when (updateState) {
                    UpdateUiState.NotConfigured -> Button(
                        onClick = { showRepoEditor = !showRepoEditor },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("configure_update_repo_button")
                    ) {
                        Text("Setup", style = MaterialTheme.typography.labelLarge)
                    }
                    is UpdateUiState.Available,
                    is UpdateUiState.Downloading,
                    is UpdateUiState.NeedsInstallPermission,
                    is UpdateUiState.ReadyToInstall -> Button(
                        onClick = onOpenUpdateDialog,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("open_update_dialog_button")
                    ) {
                        Text("Update", style = MaterialTheme.typography.labelLarge)
                    }
                    else -> OutlinedButton(
                        onClick = onCheckNow,
                        enabled = updateState !is UpdateUiState.Checking,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("check_updates_button")
                    ) {
                        if (updateState is UpdateUiState.Checking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Checking…", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Check updates",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Check", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (repoConfig != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GitHub: ${repoConfig.slug}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (showRepoEditor) "Close" else "Change Repo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                repoInput = repoConfig.slug
                                inputError = null
                                showRepoEditor = !showRepoEditor
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("toggle_repo_editor_text")
                    )
                }
            }

            AnimatedVisibility(visible = showRepoEditor) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = repoInput,
                        onValueChange = {
                            repoInput = it
                            inputError = null
                        },
                        label = { Text("GitHub Repository (owner/repo)") },
                        placeholder = { Text("username/sabita-misha-battery") },
                        singleLine = true,
                        isError = inputError != null,
                        supportingText = inputError?.let { msg -> { Text(msg) } },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("github_repo_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (repoConfig != null && !isBuiltInRepo) {
                            TextButton(onClick = {
                                onClearRepo()
                                repoInput = ""
                                inputError = null
                                showRepoEditor = false
                            }) {
                                Text("Disconnect")
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                val err = onSaveRepo(repoInput)
                                if (err == null) {
                                    inputError = null
                                    showRepoEditor = false
                                } else {
                                    inputError = err
                                }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("save_github_repo_button")
                        ) {
                            Text("Save & Check")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UpdateAvailableDialog(
    state: UpdateUiState,
    installedVersion: InstalledAppVersion,
    onStartDownload: (UpdateReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onOpenInstallPermission: () -> Unit,
    onInstallReadyApk: (UpdateReleaseInfo, java.io.File, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val info: UpdateReleaseInfo? = when (state) {
        is UpdateUiState.Available -> state.info
        is UpdateUiState.Downloading -> state.info
        is UpdateUiState.Verifying -> state.info
        is UpdateUiState.NeedsInstallPermission -> state.info
        is UpdateUiState.ReadyToInstall -> state.info
        is UpdateUiState.Error -> state.info
        else -> null
    }
    if (info == null) return

    val isForced = when (state) {
        is UpdateUiState.Available -> state.isForced
        is UpdateUiState.Downloading -> state.isForced
        is UpdateUiState.Verifying -> state.isForced
        is UpdateUiState.NeedsInstallPermission -> state.isForced
        is UpdateUiState.ReadyToInstall -> state.isForced
        is UpdateUiState.Error -> state.isForced
        else -> false
    }

    val sameVersionBugFix = info.isSameVersionNameBuild(installedVersion.versionName)

    Dialog(
        onDismissRequest = { if (!isForced) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isForced,
            dismissOnClickOutside = !isForced
        )
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            if (isForced) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary
                        )
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
                .testTag("update_available_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header badge + title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        if (isForced) Color(0xFFE53935) else MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_sparkle),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isForced) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = when {
                                    isForced -> "REQUIRED UPDATE"
                                    sameVersionBugFix -> "BUG-FIX UPDATE"
                                    else -> "UPDATE AVAILABLE"
                                },
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (isForced) Color(0xFFC62828) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "Version ${info.versionName} (Build ${info.versionCode})",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Version comparison strip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "v${installedVersion.versionName} (${installedVersion.versionCode}) → v${info.versionName} (${info.versionCode})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (info.apkSizeBytes > 0L) {
                            Text(
                                text = info.formattedSize(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Scrollable Release Notes
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 170.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "What's New",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = info.releaseNotes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (!info.apkSha256.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_shield),
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "SHA-256 integrity & signature verified before install",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }

                // State-specific progress / permission / error UI
                when (state) {
                    is UpdateUiState.Downloading -> {
                        val animProgress by animateFloatAsState(
                            targetValue = if (state.progress >= 0f) state.progress else 0f,
                            animationSpec = spring(stiffness = 220f),
                            label = "download_progress"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (state.progress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { animProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    strokeCap = StrokeCap.Round,
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    strokeCap = StrokeCap.Round
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatBytes(state.bytesDownloaded) +
                                        if (state.totalBytes > 0L) " / ${formatBytes(state.totalBytes)}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (state.totalBytes > 0L) {
                                    Text(
                                        text = "${state.percent}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    is UpdateUiState.Verifying -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "Verifying APK checksum and signing certificate…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    is UpdateUiState.NeedsInstallPermission -> {
                        Text(
                            text = "Allow \"Install unknown apps\" for Sabita&Misha so Android can finish installing this verified update.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    is UpdateUiState.ReadyToInstall -> {
                        Text(
                            text = "APK verified cleanly. Tap Install Now if the Android installer didn't appear automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF2E7D32)
                        )
                    }
                    is UpdateUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    else -> Unit
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (state) {
                        is UpdateUiState.Downloading -> {
                            TextButton(
                                onClick = onCancelDownload,
                                modifier = Modifier.testTag("cancel_update_download_button")
                            ) {
                                Text("Cancel")
                            }
                        }
                        is UpdateUiState.Verifying -> {
                            // Wait cleanly for verification to finish
                        }
                        is UpdateUiState.NeedsInstallPermission -> {
                            if (!isForced) {
                                TextButton(onClick = onDismiss) { Text("Later") }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Button(
                                onClick = onOpenInstallPermission,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("allow_install_permission_button")
                            ) {
                                Text("Allow Install")
                            }
                        }
                        is UpdateUiState.ReadyToInstall -> {
                            if (!isForced) {
                                TextButton(onClick = onDismiss) { Text("Close") }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Button(
                                onClick = { onInstallReadyApk(state.info, state.apkFile, state.isForced) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("install_ready_apk_button")
                            ) {
                                Text("Install Now")
                            }
                        }
                        is UpdateUiState.Error -> {
                            if (!isForced) {
                                TextButton(onClick = onDismiss) { Text("Close") }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            if (state.canRetry) {
                                Button(
                                    onClick = { onStartDownload(info) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("retry_update_button")
                                ) {
                                    Text("Retry Update")
                                }
                            }
                        }
                        is UpdateUiState.Available -> {
                            if (!isForced) {
                                TextButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("update_later_button")
                                ) {
                                    Text("Later")
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Button(
                                onClick = { onStartDownload(info) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isForced) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("update_now_button")
                            ) {
                                Text("Update Now")
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) "%.1f MB".format(mb) else "${(bytes / 1024L).coerceAtLeast(1)} KB"
}
