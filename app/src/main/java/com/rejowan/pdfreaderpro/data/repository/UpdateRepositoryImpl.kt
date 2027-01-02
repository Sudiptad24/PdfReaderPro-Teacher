package com.rejowan.pdfreaderpro.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.rejowan.pdfreaderpro.domain.model.GithubRelease
import com.rejowan.pdfreaderpro.domain.repository.UpdateRepository
import com.rejowan.pdfreaderpro.util.VersionUtils
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import timber.log.Timber

/**
 * Implementation of UpdateRepository using Ktor for GitHub API calls and DataStore for preferences.
 * Checks formal releases, pre-releases, and new commits on the default branch.
 */
class UpdateRepositoryImpl(
    private val httpClient: HttpClient,
    private val dataStore: DataStore<Preferences>
) : UpdateRepository {

    companion object {
        private const val TAG = "UpdateChecker"
        private const val USER_AGENT = "PDFReaderPro-Sudipta-Android"
    }

    private fun buildRateOrForbiddenMessage(response: io.ktor.client.statement.HttpResponse): String {
        val remaining = response.headers["X-RateLimit-Remaining"]
        return if (response.status == HttpStatusCode.TooManyRequests || remaining == "0") {
            "GitHub rate limit reached. Please try again later."
        } else {
            "GitHub access denied (403). Make sure the repository is public."
        }
    }

    private object Keys {
        val LAST_CHECK_TIME = longPreferencesKey("update_last_check_time")
        val SKIPPED_VERSIONS = stringSetPreferencesKey("update_skipped_versions")
        val LAST_SEEN_COMMIT = stringPreferencesKey("update_last_seen_commit_sha")
    }

    @Serializable
    private data class GithubCommitResponse(
        @SerialName("sha")
        val sha: String = "",
        @SerialName("html_url")
        val htmlUrl: String = "",
        @SerialName("commit")
        val commit: CommitPayload = CommitPayload()
    )

    @Serializable
    private data class CommitPayload(
        @SerialName("message")
        val message: String = "",
        @SerialName("author")
        val author: CommitAuthor? = null,
        @SerialName("committer")
        val committer: CommitAuthor? = null
    )

    @Serializable
    private data class CommitAuthor(
        @SerialName("name")
        val name: String = "",
        @SerialName("date")
        val date: String = ""
    )

    override suspend fun getLatestRelease(owner: String, repo: String): Result<GithubRelease?> {
        return try {
            val latestUrl = "https://api.github.com/repos/$owner/$repo/releases/latest"
            Timber.tag(TAG).d("GET $latestUrl")

            val response = httpClient.get(latestUrl) {
                header("Accept", "application/vnd.github.v3+json")
                header("User-Agent", USER_AGENT)
            }

            when (response.status) {
                HttpStatusCode.OK -> {
                    val release = response.body<GithubRelease>()
                    Timber.tag(TAG).d("Release tag: ${release.tagName}, assets: ${release.assets.size}")
                    Result.success(release)
                }
                HttpStatusCode.NotFound -> {
                    Timber.tag(TAG).d("No formal latest release (404), trying /releases list")
                    fetchFirstNonDraftRelease(owner, repo)
                }
                HttpStatusCode.Forbidden, HttpStatusCode.TooManyRequests -> {
                    val msg = buildRateOrForbiddenMessage(response)
                    Timber.tag(TAG).e("GitHub API ${response.status.value}: $msg")
                    Result.failure(Exception(msg))
                }
                else -> {
                    Timber.tag(TAG).e("Unexpected status: ${response.status}")
                    Result.failure(Exception("GitHub API returned ${response.status.value}"))
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "API Error: ${e.message}")
            Result.failure(e)
        }
    }

    private suspend fun fetchFirstNonDraftRelease(owner: String, repo: String): Result<GithubRelease?> {
        return try {
            val listUrl = "https://api.github.com/repos/$owner/$repo/releases?per_page=5"
            val response = httpClient.get(listUrl) {
                header("Accept", "application/vnd.github.v3+json")
                header("User-Agent", USER_AGENT)
            }
            when (response.status) {
                HttpStatusCode.OK -> {
                    val releases = response.body<List<GithubRelease>>()
                    val pick = releases.firstOrNull { !it.isDraft }
                    Result.success(pick)
                }
                HttpStatusCode.NotFound -> Result.success(null)
                else -> Result.success(null)
            }
        } catch (e: Exception) {
            Timber.tag(TAG).w(e, "Fallback /releases list parse skipped")
            Result.success(null)
        }
    }

    private suspend fun fetchLatestCommit(owner: String, repo: String): Result<GithubCommitResponse?> {
        return try {
            val commitsUrl = "https://api.github.com/repos/$owner/$repo/commits?per_page=1"
            Timber.tag(TAG).d("GET $commitsUrl")
            val response = httpClient.get(commitsUrl) {
                header("Accept", "application/vnd.github.v3+json")
                header("User-Agent", USER_AGENT)
            }
            when (response.status) {
                HttpStatusCode.OK -> {
                    val list = response.body<List<GithubCommitResponse>>()
                    Result.success(list.firstOrNull { it.sha.isNotBlank() })
                }
                HttpStatusCode.NotFound, HttpStatusCode.Conflict -> {
                    // Empty repo or no commits yet.
                    Result.success(null)
                }
                HttpStatusCode.Forbidden, HttpStatusCode.TooManyRequests -> {
                    val msg = buildRateOrForbiddenMessage(response)
                    Result.failure(Exception(msg))
                }
                else -> Result.failure(Exception("GitHub API returned ${response.status.value}"))
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Commit check failed: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun checkForUpdate(
        owner: String,
        repo: String,
        currentVersion: String
    ): Result<GithubRelease?> {
        return getLatestRelease(owner, repo).map { release ->
            if (release != null && VersionUtils.isNewerVersion(release.version, currentVersion)) {
                release
            } else {
                null
            }
        }
    }

    override suspend fun checkForUpdateIncludingCommits(
        owner: String,
        repo: String,
        currentVersion: String
    ): Result<GithubRelease?> {
        val repoKey = "$owner/$repo".lowercase()

        // 1. Check Releases (including pre-releases) first.
        val releaseResult = getLatestRelease(owner, repo)
        val latestRelease = releaseResult.getOrNull()
        if (latestRelease != null && VersionUtils.isNewerVersion(latestRelease.version, currentVersion)) {
            Timber.tag(TAG).d("Newer release detected: ${latestRelease.version}")
            return Result.success(latestRelease)
        }
        // Avoid burning extra requests when GitHub already returned rate-limit / forbidden.
        val releaseErrorMsg = releaseResult.exceptionOrNull()?.message.orEmpty()
        if (releaseResult.isFailure && (releaseErrorMsg.contains("rate limit", ignoreCase = true) || releaseErrorMsg.contains("403"))) {
            return Result.failure(releaseResult.exceptionOrNull()!!)
        }

        // 2. Check latest commit on default branch.
        val commitResult = fetchLatestCommit(owner, repo)
        commitResult.onSuccess { latestCommit ->
            if (latestCommit != null && latestCommit.sha.isNotBlank()) {
                val savedEntry = dataStore.data.first()[Keys.LAST_SEEN_COMMIT].orEmpty()
                val (savedRepo, savedSha) = savedEntry.split("|", limit = 2).let { parts ->
                    if (parts.size == 2) parts[0] to parts[1] else "" to ""
                }

                if (savedRepo != repoKey || savedSha.isBlank()) {
                    // Establish baseline SHA for this repository so future commits trigger the pop-card.
                    recordSeenCommit(owner, repo, latestCommit.sha)
                    Timber.tag(TAG).d("Baseline commit recorded for $repoKey: ${latestCommit.sha.take(7)}")
                } else if (savedSha != latestCommit.sha) {
                    val shortSha = latestCommit.sha.take(7)
                    val authorName = latestCommit.commit.author?.name
                        ?: latestCommit.commit.committer?.name
                        ?: owner
                    val commitDate = latestCommit.commit.committer?.date
                        ?: latestCommit.commit.author?.date
                        ?: ""
                    val message = latestCommit.commit.message.trim().ifBlank { "New changes pushed to GitHub" }
                    val formattedBody = buildString {
                        appendLine("### Latest Commit ($shortSha)")
                        appendLine(message)
                        if (authorName.isNotBlank()) {
                            appendLine()
                            append("Author: $authorName")
                        }
                    }

                    // Attach latest APK asset if the repo already publishes one under the same version.
                    val apkAssets = latestRelease?.assets?.filter { it.isApk }.orEmpty()
                    val commitUpdate = GithubRelease(
                        tagName = "${GithubRelease.COMMIT_TAG_PREFIX}${latestCommit.sha}",
                        name = "New Commit ($shortSha)",
                        body = formattedBody,
                        publishedAt = commitDate,
                        htmlUrl = latestCommit.htmlUrl.ifBlank { "https://github.com/$owner/$repo/commit/${latestCommit.sha}" },
                        assets = apkAssets
                    )
                    Timber.tag(TAG).d("New commit detected for $repoKey: $savedSha -> ${latestCommit.sha}")
                    return Result.success(commitUpdate)
                }
            }
        }

        // Preserve any real network/rate-limit error if both checks failed.
        if (releaseResult.isFailure && commitResult.isFailure) {
            return Result.failure(releaseResult.exceptionOrNull() ?: commitResult.exceptionOrNull()!!)
        }
        return Result.success(null)
    }

    override suspend fun recordSeenCommit(owner: String, repo: String, sha: String) {
        val repoKey = "$owner/$repo".lowercase()
        dataStore.edit { prefs ->
            prefs[Keys.LAST_SEEN_COMMIT] = "$repoKey|$sha"
        }
    }

    override suspend fun clearCommitBaseline() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.LAST_SEEN_COMMIT)
        }
    }

    override suspend fun getLastCheckTime(): Long {
        return dataStore.data.first()[Keys.LAST_CHECK_TIME] ?: 0L
    }

    override suspend fun setLastCheckTime(time: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_CHECK_TIME] = time
        }
    }

    override suspend fun shouldSkipVersion(version: String): Boolean {
        val skipped = dataStore.data.first()[Keys.SKIPPED_VERSIONS] ?: emptySet()
        return version in skipped
    }

    override suspend fun skipVersion(version: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.SKIPPED_VERSIONS] ?: emptySet()
            prefs[Keys.SKIPPED_VERSIONS] = current + version
        }
    }

    override suspend fun clearSkippedVersions() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.SKIPPED_VERSIONS)
        }
    }
}
