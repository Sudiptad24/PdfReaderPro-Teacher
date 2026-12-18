package com.rejowan.pdfreaderpro.data.local

import android.content.Context
import com.rejowan.pdfreaderpro.domain.model.McqExamPaper
import com.rejowan.pdfreaderpro.domain.model.McqJsonCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

/**
 * Persists teacher-created and imported MCQ JSON exam papers in app-private storage,
 * combined with built-in starter papers so the exam hub is always ready to present.
 */
class McqExamStore(private val context: Context) {

    private val dir: File by lazy {
        File(context.filesDir, "mcq_exams").apply { if (!exists()) mkdirs() }
    }

    private val _exams = MutableStateFlow<List<McqExamPaper>>(loadAllSync())
    val exams: StateFlow<List<McqExamPaper>> = _exams.asStateFlow()

    suspend fun reload() = withContext(Dispatchers.IO) {
        _exams.value = loadAllSync()
    }

    fun getById(id: String): McqExamPaper? {
        return _exams.value.firstOrNull { it.id == id } ?: loadAllSync().firstOrNull { it.id == id }
    }

    suspend fun save(paper: McqExamPaper): McqExamPaper = withContext(Dispatchers.IO) {
        val cleanPaper = paper.copy(
            updatedAt = System.currentTimeMillis(),
            isBuiltIn = false
        )
        val safeName = cleanPaper.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(dir, "$safeName.json")
        file.writeText(McqJsonCodec.encode(cleanPaper))
        _exams.value = loadAllSync()
        cleanPaper
    }

    suspend fun importJson(raw: String): Result<List<McqExamPaper>> = withContext(Dispatchers.IO) {
        McqJsonCodec.parseAll(raw).map { papers ->
            val saved = papers.map { paper ->
                val clean = paper.copy(updatedAt = System.currentTimeMillis(), isBuiltIn = false)
                val safeName = clean.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                File(dir, "$safeName.json").writeText(McqJsonCodec.encode(clean))
                clean
            }
            _exams.value = loadAllSync()
            saved
        }
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        val safeName = id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        File(dir, "$safeName.json").takeIf { it.exists() }?.delete()
        _exams.value = loadAllSync()
    }

    private fun loadAllSync(): List<McqExamPaper> {
        val saved = dir.listFiles { file -> file.isFile && file.extension.equals("json", ignoreCase = true) }
            .orEmpty()
            .mapNotNull { file ->
                McqJsonCodec.parseSingle(file.readText()).getOrElse { error ->
                    Timber.w(error, "Skipping invalid MCQ exam file: %s", file.name)
                    null
                }
            }
            .sortedByDescending { it.updatedAt }

        val savedIds = saved.map { it.id }.toSet()
        val starters = McqJsonCodec.builtInStarterExams().filterNot { it.id in savedIds }
        return saved + starters
    }

    private val mascotPrefs by lazy {
        context.getSharedPreferences("mcq_mascot_prefs", Context.MODE_PRIVATE)
    }

    fun loadMascotPrefs(): StoredMascotPrefs {
        return StoredMascotPrefs(
            gender = mascotPrefs.getString(KEY_GENDER, "GIRL").orEmpty().ifBlank { "GIRL" },
            palette = mascotPrefs.getString(KEY_PALETTE, "TEAL").orEmpty().ifBlank { "TEAL" },
            studentName = mascotPrefs.getString(KEY_STUDENT_NAME, "").orEmpty(),
            customGreeting = mascotPrefs.getString(KEY_CUSTOM_GREETING, "").orEmpty()
        )
    }

    fun saveMascotPrefs(prefs: StoredMascotPrefs) {
        mascotPrefs.edit()
            .putString(KEY_GENDER, prefs.gender)
            .putString(KEY_PALETTE, prefs.palette)
            .putString(KEY_STUDENT_NAME, prefs.studentName)
            .putString(KEY_CUSTOM_GREETING, prefs.customGreeting)
            .apply()
    }

    companion object {
        private const val KEY_GENDER = "mascot_gender"
        private const val KEY_PALETTE = "mascot_palette"
        private const val KEY_STUDENT_NAME = "student_name"
        private const val KEY_CUSTOM_GREETING = "custom_greeting"
    }
}

data class StoredMascotPrefs(
    val gender: String = "GIRL",
    val palette: String = "TEAL",
    val studentName: String = "",
    val customGreeting: String = ""
)

