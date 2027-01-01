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

    private var lastAutoCheckAttemptMs = 0L

    /**
     * Silently checks GitHub for a newer release or commit once per app launch
     * (unless auto-check is NEVER or no GitHub repository has been configured yet).
     */
    fun checkOnLaunchOnce() {
        if (autoCheckedThisProcess) return
        autoCheckedThisProcess = true
        lastAutoCheckAttemptMs = System.currentTimeMillis()
        scope.launch {
            val prefs = preferencesRepository.preferences.first()
            if (prefs.updateCheckInterval == UpdateCheckInterval.NEVER) return@launch
            if (prefs.updateGithubRepo.isBlank()) return@launch
            checkForUpdatesInternal(ignoreSkipped = false, showPopupOnMatch = true)
        }
    }

    /** Manual check invoked from Settings. Re-uses the same global premium popup card. */
    suspend fun checkManually(): Result<GithubRelease?> {
        val prefs = preferencesRepository.preferences.first()
        if (prefs.updateGithubRepo.isBlank()) {
            return Result.failure(IllegalStateException("GitHub repository is not set yet"))
        }
        return checkForUpdatesInternal(ignoreSkipped = true, showPopupOnMatch = true)
    }

    /** Called immediately after the user updates their GitHub repository in Settings. */
    suspend fun checkAfterRepoChanged(): Result<GithubRelease?> {
        updateRepository.clearSkippedVersions()
        updateRepository.clearCommitBaseline()
        _availableRelease.value = null
        _isPopupVisible.value = false
        return checkManually()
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
            val result = updateRepository.checkForUpdateIncludingCommits(owner, repo, appVersion)
            updateRepository.setLastCheckTime(System.currentTimeMillis())

            result.onSuccess { release ->
                val skipKey = release?.let { if (it.isCommitUpdate) it.tagName else it.version }
                if (release != null && (ignoreSkipped || (skipKey != null && !updateRepository.shouldSkipVersion(skipKey)))) {
                    _availableRelease.value = release
                    // Reuse an already-downloaded APK matching this release version if present.
                    val pendingVersion = apkDownloadManager.getPendingApkVersion()
                    val pendingFile = apkDownloadManager.getPendingApk()
                    if (!release.isCommitUpdate && pendingFile != null && pendingVersion != null &&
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
            apkDownloadManager.downloadApk(apkAsset.downloadUrl, apkAsset.name, release.displayVersion)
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

    /** Called on Activity resume so install permission flows resume and stale checks refresh. */
    fun onHostResumed() {
        if (autoInstallAfterPermission && apkDownloadManager.canInstallApks()) {
            val file = pendingInstallFile?.takeIf { it.exists() } ?: apkDownloadManager.getPendingApk()
            if (file != null) {
                autoInstallAfterPermission = false
                apkDownloadManager.installApk(file)
            }
        }

        // Re-check GitHub quietly when returning to the app after 15+ minutes.
        val now = System.currentTimeMillis()
        if (autoCheckedThisProcess && now - lastAutoCheckAttemptMs >= RESUME_RECHECK_MS) {
            lastAutoCheckAttemptMs = now
            scope.launch {
                val prefs = preferencesRepository.preferences.first()
                if (prefs.updateCheckInterval != UpdateCheckInterval.NEVER && prefs.updateGithubRepo.isNotBlank()) {
                    checkForUpdatesInternal(ignoreSkipped = false, showPopupOnMatch = true)
                }
            }
        }
    }

    fun dismissPopup() {
        _isPopupVisible.value = false
    }

    fun skipCurrentRelease() {
        val release = _availableRelease.value ?: return
        _isPopupVisible.value = false
        scope.launch {
            if (release.isCommitUpdate) {
                val prefs = preferencesRepository.preferences.first()
                val pair = parseGithubRepo(prefs.updateGithubRepo)
                val sha = release.tagName.removePrefix(GithubRelease.COMMIT_TAG_PREFIX)
                if (pair != null && sha.isNotBlank()) {
                    updateRepository.recordSeenCommit(pair.first, pair.second, sha)
                }
                updateRepository.skipVersion(release.tagName)
                Timber.d("Marked commit update as seen: $sha")
            } else {
                updateRepository.skipVersion(release.version)
                Timber.d("Skipped update version: ${release.version}")
            }
        }
    }

    companion object {
        const val REPO_PLACEHOLDER = "username/repository"
        private const val RESUME_RECHECK_MS = 15L * 60L * 1000L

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
