package com.rejowan.pdfreaderpro.data.local

import android.content.Context
import com.rejowan.pdfreaderpro.domain.model.StudyNote
import com.rejowan.pdfreaderpro.domain.model.StudyNoteType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File

/**
 * Persists saved AI summaries, explanations, quiz exports, and custom user study notes
 * in app-private storage, reactive with StateFlow for instant UI updates.
 */
class StudyNoteStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val dir: File by lazy {
        File(context.filesDir, "study_notes").apply { if (!exists()) mkdirs() }
    }

    private val _notes = MutableStateFlow<List<StudyNote>>(loadAllSync())
    val notes: StateFlow<List<StudyNote>> = _notes.asStateFlow()

    suspend fun reload() = withContext(Dispatchers.IO) {
        _notes.value = loadAllSync()
    }

    fun getById(id: String): StudyNote? {
        return _notes.value.firstOrNull { it.id == id } ?: loadAllSync().firstOrNull { it.id == id }
    }

    suspend fun save(note: StudyNote): StudyNote = withContext(Dispatchers.IO) {
        val clean = note.copy(updatedAt = System.currentTimeMillis())
        val safeName = clean.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(dir, "$safeName.json")
        file.writeText(json.encodeToString(clean))
        _notes.value = loadAllSync()
        clean
    }

    suspend fun updateExportedPdfPath(id: String, pdfPath: String) = withContext(Dispatchers.IO) {
        val current = getById(id) ?: return@withContext
        val updated = current.copy(exportedPdfPath = pdfPath, updatedAt = System.currentTimeMillis())
        val safeName = updated.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        File(dir, "$safeName.json").writeText(json.encodeToString(updated))
        _notes.value = loadAllSync()
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        val safeName = id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        File(dir, "$safeName.json").takeIf { it.exists() }?.delete()
        _notes.value = loadAllSync()
    }

    private fun loadAllSync(): List<StudyNote> {
        return dir.listFiles { file -> file.isFile && file.extension.equals("json", ignoreCase = true) }
            .orEmpty()
            .mapNotNull { file ->
                runCatching {
                    json.decodeFromString<StudyNote>(file.readText())
                }.getOrElse { error ->
                    Timber.w(error, "Skipping corrupted study note file: %s", file.name)
                    null
                }
            }
            .sortedByDescending { it.updatedAt }
    }
}
