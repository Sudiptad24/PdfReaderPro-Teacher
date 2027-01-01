package com.rejowan.pdfreaderpro.domain.repository

import com.rejowan.pdfreaderpro.domain.model.GithubRelease

/**
 * Repository for checking GitHub releases and managing update preferences.
 */
interface UpdateRepository {
    /**
     * Fetches the latest release from GitHub.
     * Falls back to pre-releases if no formal "latest" release exists.
     */
    suspend fun getLatestRelease(owner: String, repo: String): Result<GithubRelease?>

    /**
     * Checks if a newer release is available by comparing current version with latest release.
     */
    suspend fun checkForUpdate(
        owner: String,
        repo: String,
        currentVersion: String
    ): Result<GithubRelease?>

    /**
     * Checks both GitHub releases (including pre-releases) and new commits on the default branch.
     * Establishes a baseline commit SHA on first check for a repository so subsequent pushes
     * trigger an update popup card automatically.
     */
    suspend fun checkForUpdateIncludingCommits(
        owner: String,
        repo: String,
        currentVersion: String
    ): Result<GithubRelease?> = checkForUpdate(owner, repo, currentVersion)

    /**
     * Records a commit SHA as seen/skipped for the given repository.
     */
    suspend fun recordSeenCommit(owner: String, repo: String, sha: String) {}

    /**
     * Clears the saved commit baseline (used when switching GitHub repositories).
     */
    suspend fun clearCommitBaseline() {}

    /**
     * Gets the timestamp of the last update check.
     * @return Timestamp in milliseconds, or 0 if never checked
     */
    suspend fun getLastCheckTime(): Long

    /**
     * Sets the timestamp of the last update check.
     * @param time Timestamp in milliseconds
     */
    suspend fun setLastCheckTime(time: Long)

    /**
     * Checks if a specific version should be skipped.
     * @param version The version to check
     * @return True if the version should be skipped
     */
    suspend fun shouldSkipVersion(version: String): Boolean

    /**
     * Marks a version to be skipped.
     * @param version The version to skip
     */
    suspend fun skipVersion(version: String)

    /**
     * Clears all skipped versions.
     */
    suspend fun clearSkippedVersions()
}
