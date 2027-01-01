package com.rejowan.pdfreaderpro.util

import android.content.Context
import android.content.Intent
import com.rejowan.pdfreaderpro.BuildConfig
import com.rejowan.pdfreaderpro.domain.model.GithubRelease
import com.rejowan.pdfreaderpro.domain.model.UpdateCheckInterval
import com.rejowan.pdfreaderpro.domain.repository.PreferencesRepository
import com.rejowan.pdfreaderpro.domain.repository.UpdateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File

/**
 * App-wide GitHub release updater shared by MainActivity (automatic launch pop-card)
 * and Settings (manual check & configurable repository).
 */
class AppUpdateController(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val updateRepository: UpdateRepository,
    private val apkDownloadManager: ApkDownloadManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isPopupVisible = MutableStateFlow(false)
    val isPopupVisible: StateFlow<Boolean> = _isPopupVisible.asStateFlow()

    private val _availableRelease = MutableStateFlow<GithubRelease?>(null)
    val availableRelease: StateFlow<GithubRelease?> = _availableRelease.asStateFlow()

    private val _currentVersion = MutableStateFlow(BuildConfig.VERSION_NAME)
    val currentVersion: StateFlow<String> = _currentVersion.asStateFlow()

    private val _downloadState = MutableStateFlow<ApkDownloadManager.DownloadState>(
        ApkDownloadManager.DownloadState.Idle
    )
    val downloadState: StateFlow<ApkDownloadManager.DownloadState> = _downloadState.asStateFlow()

    private val _isChecking = MutableStateFlow(false)
    val isChecking: StateFlow<Boolean> = _isChecking.asStateFlow()

    private var downloadJob: Job? = null
    private var pendingInstallFile: File? = null
    private var autoCheckedThisProcess = false
    private var autoInstallAfterPermission = false

    /**
     * Silently checks GitHub for a newer release once per app launch (unless auto-check is NEVER).
     * Never surfaces offline/rate-limit errors during background launch checks.
     */
    fun checkOnLaunchOnce() {
        if (autoCheckedThisProcess) return
        autoCheckedThisProcess = true
        scope.launch {
            val prefs = preferencesRepository.preferences.first()
            if (prefs.updateCheckInterval == UpdateCheckInterval.NEVER) return@launch
            checkForUpdatesInternal(ignoreSkipped = false, showPopupOnMatch = true)
        }
    }

    /** Manual check invoked from Settings. Re-uses the same global premium popup card. */
    suspend fun checkManually(): Result<GithubRelease?> {
        return checkForUpdatesInternal(ignoreSkipped = true, showPopupOnMatch = true)
    }

    private suspend fun checkForUpdatesInternal(
        ignoreSkipped: Boolean,
        showPopupOnMatch: Boolean
    ): Result<GithubRelease?> {
        if (_isChecking.value) return Result.success(_availableRelease.value)
        _isChecking.value = true
        return try {
            val prefs = preferencesRepository.preferences.first()
            val (owner, repo) = parseGithubRepo(prefs.updateGithubRepo)
                ?: return Result.failure(IllegalArgumentException("Invalid GitHub repository format"))

            val appVersion = BuildConfig.VERSION_NAME
            _currentVersion.value = appVersion
            val result = updateRepository.checkForUpdate(owner, repo, appVersion)
            updateRepository.setLastCheckTime(System.currentTimeMillis())

            result.onSuccess { release ->
                if (release != null && (ignoreSkipped || !updateRepository.shouldSkipVersion(release.version))) {
                    _availableRelease.value = release
                    // Reuse an already-downloaded APK matching this release version if present.
                    val pendingVersion = apkDownloadManager.getPendingApkVersion()
                    val pendingFile = apkDownloadManager.getPendingApk()
                    if (pendingFile != null && pendingVersion != null &&
                        !VersionUtils.isNewerVersion(release.version, pendingVersion)
                    ) {
                        pendingInstallFile = pendingFile
                        _downloadState.value = ApkDownloadManager.DownloadState.Completed(pendingFile)
                    } else {
                        _downloadState.value = ApkDownloadManager.DownloadState.Idle
                    }
                    if (showPopupOnMatch) {
                        _isPopupVisible.value = true
                    }
                }
            }
            result
        } finally {
            _isChecking.value = false
        }
    }

    fun startUpdate() {
        val release = _availableRelease.value ?: return
        val existingReady = pendingInstallFile?.takeIf { it.exists() && it.length() > 0L }
        if (existingReady != null && _downloadState.value is ApkDownloadManager.DownloadState.Completed) {
            triggerInstall(existingReady)
            return
        }

        val apkAsset = release.assets.firstOrNull { it.isApk }
        if (apkAsset == null) {
            _downloadState.value = ApkDownloadManager.DownloadState.Failed("No APK file found in this release")
            return
        }

        downloadJob?.cancel()
        downloadJob = scope.launch {
            apkDownloadManager.downloadApk(apkAsset.downloadUrl, apkAsset.name, release.version)
                .collect { state ->
                    _downloadState.value = state
                    if (state is ApkDownloadManager.DownloadState.Completed) {
                        pendingInstallFile = state.file
                        // Smooth 1-tap update: auto-launch system installer once download finishes.
                        if (apkDownloadManager.canInstallApks()) {
                            autoInstallAfterPermission = false
                            apkDownloadManager.installApk(state.file)
                        } else {
                            autoInstallAfterPermission = true
                        }
                    }
                }
        }
    }

    fun retryUpdate() {
        pendingInstallFile = null
        _downloadState.value = ApkDownloadManager.DownloadState.Idle
        startUpdate()
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        apkDownloadManager.cancelActiveDownload()
        _downloadState.value = ApkDownloadManager.DownloadState.Idle
    }

    fun installNow(): Boolean {
        val file = pendingInstallFile?.takeIf { it.exists() }
            ?: apkDownloadManager.getPendingApk()
            ?: return false
        return triggerInstall(file)
    }

    private fun triggerInstall(file: File): Boolean {
        return if (apkDownloadManager.canInstallApks()) {
            autoInstallAfterPermission = false
            apkDownloadManager.installApk(file)
        } else {
            autoInstallAfterPermission = true
            false
        }
    }

    fun canInstallApks(): Boolean = apkDownloadManager.canInstallApks()

    fun getInstallPermissionIntent(): Intent? = apkDownloadManager.getInstallPermissionIntent()

    /** Called on Activity resume so granting install permission smoothly continues installation. */
    fun onHostResumed() {
        if (autoInstallAfterPermission && apkDownloadManager.canInstallApks()) {
            val file = pendingInstallFile?.takeIf { it.exists() } ?: apkDownloadManager.getPendingApk()
            if (file != null) {
                autoInstallAfterPermission = false
                apkDownloadManager.installApk(file)
            }
        }
    }

    fun dismissPopup() {
        _isPopupVisible.value = false
    }

    fun skipCurrentRelease() {
        val version = _availableRelease.value?.version ?: return
        _isPopupVisible.value = false
        scope.launch {
            updateRepository.skipVersion(version)
            Timber.d("Skipped update version: $version")
        }
    }

    companion object {
        const val DEFAULT_GITHUB_REPO = "ahmmedrejowan/PdfReaderPro"

        /**
         * Parses either "owner/repo" or "https://github.com/owner/repo" into Pair(owner, repo).
         */
        fun parseGithubRepo(raw: String): Pair<String, String>? {
            val cleaned = raw.trim()
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removePrefix("github.com/")
                .removeSuffix(".git")
                .trim('/')
            val parts = cleaned.split('/').filter { it.isNotBlank() }
            if (parts.size < 2) return null
            val owner = parts[0].trim()
            val repo = parts[1].trim()
            val validSegment = Regex("^[A-Za-z0-9._-]+$")
            return if (validSegment.matches(owner) && validSegment.matches(repo)) {
                owner to repo
            } else {
                null
            }
        }
    }
}
