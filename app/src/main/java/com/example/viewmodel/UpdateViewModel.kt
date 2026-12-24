package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.update.GitHubRepoConfig
import com.example.data.update.GitHubUpdateRepository
import com.example.data.update.InstalledAppVersion
import com.example.data.update.UpdateCheckResult
import com.example.data.update.UpdateReleaseInfo
import com.example.data.update.UpdateUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class UpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GitHubUpdateRepository(application.applicationContext)
    private var activeJob: Job? = null
    private var pendingInstallAfterPermission: Pair<UpdateReleaseInfo, File>? = null

    val installedVersion: InstalledAppVersion = repository.getInstalledVersion()

    private val _repoConfig = MutableStateFlow(repository.getRepoConfig())
    val repoConfig: StateFlow<GitHubRepoConfig?> = _repoConfig.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(
        if (repository.getRepoConfig() == null) UpdateUiState.NotConfigured else UpdateUiState.Idle
    )
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _lastCheckedMillis = MutableStateFlow(repository.getLastCheckedMillis())
    val lastCheckedMillis: StateFlow<Long> = _lastCheckedMillis.asStateFlow()

    private val _showDialog = MutableStateFlow(false)
    val showDialog: StateFlow<Boolean> = _showDialog.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    val isBuiltInRepo: Boolean get() = repository.isBuiltInRepoConfigured()

    fun clearStatusToast() {
        _statusToast.value = null
    }

    fun autoCheckOnLaunchIfNeeded() {
        val config = repository.getRepoConfig() ?: run {
            _updateState.value = UpdateUiState.NotConfigured
            return
        }
        if (!repository.shouldAutoCheckNow()) return
        checkForUpdates(config = config, userInitiated = false)
    }

    fun checkNow() {
        val config = repository.getRepoConfig()
        if (config == null) {
            _updateState.value = UpdateUiState.NotConfigured
            _statusToast.value = "Please enter your GitHub repository first"
            return
        }
        checkForUpdates(config = config, userInitiated = true)
    }

    fun saveAndCheckRepo(rawSlug: String): String? {
        val parsed = GitHubRepoConfig.parseSlug(rawSlug)
            ?: return "Enter a valid GitHub repo like username/repo-name"
        repository.saveRepoConfig(parsed)
        _repoConfig.value = parsed
        checkForUpdates(config = parsed, userInitiated = true)
        return null
    }

    fun clearRepoConfig() {
        repository.clearRepoOverride()
        val fallback = repository.getRepoConfig()
        _repoConfig.value = fallback
        _updateState.value = if (fallback == null) UpdateUiState.NotConfigured else UpdateUiState.Idle
        _showDialog.value = false
    }

    private fun checkForUpdates(config: GitHubRepoConfig, userInitiated: Boolean) {
        activeJob?.cancel()
        _updateState.value = UpdateUiState.Checking
        activeJob = viewModelScope.launch {
            val result = repository.checkForUpdate(config)
            _lastCheckedMillis.value = repository.getLastCheckedMillis()
            result.onSuccess { outcome ->
                when (outcome) {
                    UpdateCheckResult.UpToDate -> {
                        _updateState.value = UpdateUiState.UpToDate(installedVersion, _lastCheckedMillis.value)
                        _showDialog.value = false
                        if (userInitiated) {
                            _statusToast.value = "Already up to date: v${installedVersion.versionName} (Build ${installedVersion.versionCode})"
                        }
                    }
                    is UpdateCheckResult.UpdateAvailable -> {
                        val info = outcome.info
                        val isForced = info.isMandatoryFor(installedVersion.versionCode)
                        _updateState.value = UpdateUiState.Available(
                            info = info,
                            installed = installedVersion,
                            isForced = isForced
                        )
                        if (userInitiated || isForced || !repository.isOptionalUpdateDismissed(info.versionCode)) {
                            _showDialog.value = true
                        }
                        if (userInitiated) {
                            _statusToast.value = "New update found: v${info.versionName} (Build ${info.versionCode})"
                        }
                    }
                    is UpdateCheckResult.NewerVersionNeedsHigherBuildCode -> {
                        val msg = "New release v${outcome.info.versionName} found on GitHub, but its versionCode (${outcome.info.versionCode}) must be > ${outcome.installed.versionCode} to install."
                        _updateState.value = UpdateUiState.Error(
                            message = msg,
                            info = null,
                            isForced = false,
                            canRetry = true
                        )
                        if (userInitiated) {
                            _statusToast.value = msg
                        }
                    }
                }
            }.onFailure { err ->
                if (userInitiated) {
                    val msg = err.message ?: "Unable to check GitHub for updates."
                    _updateState.value = UpdateUiState.Error(
                        message = msg,
                        info = null,
                        isForced = false,
                        canRetry = true
                    )
                    _statusToast.value = msg
                } else {
                    // Fail silently on background launch check so offline users aren't interrupted
                    _updateState.value = UpdateUiState.Idle
                }
            }
        }
    }

    fun startDownloadAndInstall(info: UpdateReleaseInfo) {
        val isForced = info.isMandatoryFor(installedVersion.versionCode)
        activeJob?.cancel()
        _showDialog.value = true
        _updateState.value = UpdateUiState.Downloading(
            info = info,
            isForced = isForced,
            bytesDownloaded = 0L,
            totalBytes = info.apkSizeBytes
        )

        activeJob = viewModelScope.launch {
            val downloadResult = repository.downloadAndVerifyApk(
                info = info,
                onProgress = { downloaded, total ->
                    _updateState.value = UpdateUiState.Downloading(
                        info = info,
                        isForced = isForced,
                        bytesDownloaded = downloaded,
                        totalBytes = total
                    )
                },
                onVerifying = {
                    _updateState.value = UpdateUiState.Verifying(
                        info = info,
                        isForced = isForced
                    )
                }
            )

            downloadResult.onSuccess { apkFile ->
                proceedToInstall(info, apkFile, isForced)
            }.onFailure { err ->
                _updateState.value = UpdateUiState.Error(
                    message = err.message ?: "Update download failed.",
                    info = info,
                    isForced = isForced,
                    canRetry = true,
                    isInstallFailure = false
                )
            }
        }
    }

    fun proceedToInstall(info: UpdateReleaseInfo, apkFile: File, isForced: Boolean) {
        if (!repository.canRequestPackageInstalls()) {
            pendingInstallAfterPermission = info to apkFile
            _updateState.value = UpdateUiState.NeedsInstallPermission(
                info = info,
                apkFile = apkFile,
                isForced = isForced
            )
            _showDialog.value = true
            return
        }
        pendingInstallAfterPermission = null
        val installResult = repository.launchApkInstaller(apkFile)
        installResult.onSuccess {
            _updateState.value = UpdateUiState.ReadyToInstall(
                info = info,
                apkFile = apkFile,
                isForced = isForced
            )
        }.onFailure { err ->
            _updateState.value = UpdateUiState.Error(
                message = err.message ?: "Failed to launch Android installer.",
                info = info,
                isForced = isForced,
                canRetry = true,
                isInstallFailure = true
            )
        }
    }

    fun onResumeFromSettings() {
        val pending = pendingInstallAfterPermission ?: return
        if (repository.canRequestPackageInstalls()) {
            val (info, file) = pending
            proceedToInstall(info, file, info.isMandatoryFor(installedVersion.versionCode))
        }
    }

    fun openInstallPermissionIntent() = repository.createInstallPermissionIntent()

    fun cancelDownload() {
        activeJob?.cancel()
        val current = _updateState.value
        if (current is UpdateUiState.Downloading && !current.isForced) {
            _updateState.value = UpdateUiState.Available(
                info = current.info,
                installed = installedVersion,
                isForced = false
            )
        } else if (current is UpdateUiState.Downloading) {
            _updateState.value = UpdateUiState.Available(
                info = current.info,
                installed = installedVersion,
                isForced = true
            )
        }
    }

    fun dismissOptionalDialog() {
        val current = _updateState.value
        val forced = when (current) {
            is UpdateUiState.Available -> current.isForced
            is UpdateUiState.Downloading -> current.isForced
            is UpdateUiState.Verifying -> current.isForced
            is UpdateUiState.NeedsInstallPermission -> current.isForced
            is UpdateUiState.ReadyToInstall -> current.isForced
            is UpdateUiState.Error -> current.isForced
            else -> false
        }
        if (forced) return
        if (current is UpdateUiState.Available) {
            repository.dismissOptionalUpdate(current.info.versionCode)
        }
        _showDialog.value = false
    }

    fun reopenAvailableDialog() {
        when (_updateState.value) {
            is UpdateUiState.Available,
            is UpdateUiState.Downloading,
            is UpdateUiState.Verifying,
            is UpdateUiState.NeedsInstallPermission,
            is UpdateUiState.ReadyToInstall -> _showDialog.value = true
            else -> Unit
        }
    }
}
