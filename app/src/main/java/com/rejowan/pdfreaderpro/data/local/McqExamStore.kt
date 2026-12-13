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
}
