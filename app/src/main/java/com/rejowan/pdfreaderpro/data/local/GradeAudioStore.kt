package com.rejowan.pdfreaderpro.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

private val Context.gradeAudioDataStore by preferencesDataStore(name = "grade_audio_prefs")

@Serializable
data class GradeAudioSlot(
    val gradeKey: String,
    val displayName: String,
    val filePath: String,
    val durationMs: Long = 0L,
    val updatedAt: Long = 0L
) {
    val fileExists: Boolean
        get() = filePath.isNotBlank() && File(filePath).let { it.exists() && it.length() > 0L }

    val formattedDuration: String
        get() {
            if (durationMs <= 0L) return ""
            val totalSeconds = (durationMs / 1000L).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return if (minutes > 0) {
                "%d:%02d".format(minutes, seconds)
            } else {
                "%d সেকেন্ড".format(seconds.coerceAtLeast(1))
            }
        }
}

data class GradeAudioConfig(
    val slots: Map<String, GradeAudioSlot> = emptyMap(),
    val autoPlayOnResult: Boolean = true,
    val fallbackToBuiltInTone: Boolean = true
) {
    fun slotFor(gradeKey: String): GradeAudioSlot? {
        val slot = slots[gradeKey] ?: return null
        return if (slot.fileExists) slot else null
    }

    val configuredCount: Int
        get() = GradeAudioStore.GRADE_KEYS.count { slotFor(it) != null }
}

sealed interface GradeAudioImportResult {
    data class Success(val slot: GradeAudioSlot) : GradeAudioImportResult
    data class Error(val messageBn: String) : GradeAudioImportResult
}

/**
 * Offline DataStore + internal file storage for per-grade custom teacher/feedback audio clips.
 * Uses Android's zero-permission document picker URIs copied into app-private filesDir so
 * playback works permanently offline without READ_MEDIA_AUDIO permissions.
 */
class GradeAudioStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val keySlotsJson = stringPreferencesKey("grade_audio_slots_json")
    private val keyAutoPlay = booleanPreferencesKey("grade_audio_auto_play")
    private val keyFallbackTone = booleanPreferencesKey("grade_audio_fallback_tone")

    private val audioDir: File
        get() = File(context.filesDir, AUDIO_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    val configFlow: Flow<GradeAudioConfig> = context.gradeAudioDataStore.data.map { prefs ->
        val rawJson = prefs[keySlotsJson].orEmpty()
        val parsed = if (rawJson.isNotBlank()) {
            runCatching { json.decodeFromString<Map<String, GradeAudioSlot>>(rawJson) }
                .getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        // Only keep slots whose copied file still exists on disk
        val validSlots = parsed.filterValues { it.fileExists }
        GradeAudioConfig(
            slots = validSlots,
            autoPlayOnResult = prefs[keyAutoPlay] ?: true,
            fallbackToBuiltInTone = prefs[keyFallbackTone] ?: true
        )
    }

    suspend fun importAudioFromUri(gradeKey: String, uri: Uri): GradeAudioImportResult =
        withContext(Dispatchers.IO) {
            if (gradeKey !in GRADE_KEYS) {
                return@withContext GradeAudioImportResult.Error("অবৈধ গ্রেড নির্বাচন করা হয়েছে।")
            }

            val resolver = context.contentResolver
            val displayName = resolveDisplayName(uri) ?: "grade_${safeKey(gradeKey)}.mp3"
            val declaredSize = resolveFileSize(uri)
            if (declaredSize > MAX_AUDIO_BYTES) {
                return@withContext GradeAudioImportResult.Error("ফাইলটি ২৫ MB-এর বেশি বড়। অনুগ্রহ করে ছোট অডিও ফাইল নির্বাচন করুন।")
            }

            val ext = resolveExtension(uri, displayName)
            val safe = safeKey(gradeKey)
            val targetFile = File(audioDir, "grade_${safe}_${System.currentTimeMillis()}.$ext")
            val tempFile = File(audioDir, "tmp_${safe}.$ext")

            try {
                var totalCopied = 0L
                val inputStream = resolver.openInputStream(uri)
                    ?: return@withContext GradeAudioImportResult.Error("অডিও ফাইলটি পড়া যায়নি।")

                inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalCopied += read
                            if (totalCopied > MAX_AUDIO_BYTES) {
                                tempFile.delete()
                                return@withContext GradeAudioImportResult.Error(
                                    "ফাইলটি ২৫ MB-এর বেশি বড়। অনুগ্রহ করে ছোট অডিও ফাইল দিন।"
                                )
                            }
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }

                if (totalCopied == 0L) {
                    tempFile.delete()
                    return@withContext GradeAudioImportResult.Error("নির্বাচিত ফাইলটি খালি।")
                }

                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                val durationMs = extractDurationMs(targetFile.absolutePath)

                // Delete any previous file for this grade slot
                val previousPath = readCurrentSlotPath(gradeKey)
                if (!previousPath.isNullOrBlank() && previousPath != targetFile.absolutePath) {
                    runCatching { File(previousPath).delete() }
                }

                val newSlot = GradeAudioSlot(
                    gradeKey = gradeKey,
                    displayName = displayName,
                    filePath = targetFile.absolutePath,
                    durationMs = durationMs,
                    updatedAt = System.currentTimeMillis()
                )

                context.gradeAudioDataStore.edit { prefs ->
                    val current = parseSlots(prefs[keySlotsJson].orEmpty()).toMutableMap()
                    current[gradeKey] = newSlot
                    prefs[keySlotsJson] = json.encodeToString(current)
                }

                GradeAudioImportResult.Success(newSlot)
            } catch (e: Exception) {
                runCatching { tempFile.delete() }
                runCatching { targetFile.delete() }
                GradeAudioImportResult.Error(
                    "অডিও সংরক্ষণ করা যায়নি: ${e.localizedMessage ?: "অজানা ত্রুটি"}"
                )
            }
        }

    suspend fun clearGrade(gradeKey: String) = withContext(Dispatchers.IO) {
        val previousPath = readCurrentSlotPath(gradeKey)
        context.gradeAudioDataStore.edit { prefs ->
            val current = parseSlots(prefs[keySlotsJson].orEmpty()).toMutableMap()
            current.remove(gradeKey)
            prefs[keySlotsJson] = json.encodeToString(current)
        }
        if (!previousPath.isNullOrBlank()) {
            runCatching { File(previousPath).delete() }
        }
    }

    suspend fun setAutoPlay(enabled: Boolean) {
        context.gradeAudioDataStore.edit { prefs ->
            prefs[keyAutoPlay] = enabled
        }
    }

    suspend fun setFallbackTone(enabled: Boolean) {
        context.gradeAudioDataStore.edit { prefs ->
            prefs[keyFallbackTone] = enabled
        }
    }

    private fun parseSlots(rawJson: String): Map<String, GradeAudioSlot> {
        if (rawJson.isBlank()) return emptyMap()
        return runCatching { json.decodeFromString<Map<String, GradeAudioSlot>>(rawJson) }
            .getOrDefault(emptyMap())
    }

    private var cachedLastPath: String? = null
    private suspend fun readCurrentSlotPath(gradeKey: String): String? {
        var found: String? = null
        context.gradeAudioDataStore.edit { prefs ->
            found = parseSlots(prefs[keySlotsJson].orEmpty())[gradeKey]?.filePath
        }
        cachedLastPath = found
        return found
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun resolveFileSize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else -1L
                    } else -1L
                }
        }.getOrNull() ?: -1L
    }

    private fun resolveExtension(uri: Uri, displayName: String): String {
        val fromName = displayName.substringAfterLast('.', "").lowercase()
            .filter { it.isLetterOrDigit() }
        if (fromName in ALLOWED_EXTENSIONS) return fromName
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            ?.lowercase()?.filter { it.isLetterOrDigit() }
        if (!fromMime.isNullOrBlank() && fromMime in ALLOWED_EXTENSIONS) return fromMime
        return "mp3"
    }

    private fun extractDurationMs(path: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    companion object {
        const val AUDIO_DIR_NAME = "grade_audio"
        const val MAX_AUDIO_BYTES = 25L * 1024L * 1024L // 25 MB safety limit
        val GRADE_KEYS = listOf("A+", "A", "A-", "B", "C", "D", "F")
        private val ALLOWED_EXTENSIONS = setOf("mp3", "m4a", "wav", "ogg", "aac", "flac", "3gp", "amr", "opus", "webm")

        fun safeKey(gradeKey: String): String = when (gradeKey) {
            "A+" -> "a_plus"
            "A-" -> "a_minus"
            else -> gradeKey.lowercase()
        }

        fun gradeRangeLabel(gradeKey: String): String = when (gradeKey) {
            "A+" -> "৮০% – ১০০%"
            "A" -> "৭০% – ৭৯%"
            "A-" -> "৬০% – ৬৯%"
            "B" -> "৫০% – ৫৯%"
            "C" -> "৪০% – ৪৯%"
            "D" -> "৩৩% – ৩৯%"
            else -> "০% – ৩২%"
        }
    }
}
