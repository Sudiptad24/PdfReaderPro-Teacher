package com.rejowan.pdfreaderpro.data.local

import android.content.Context
import com.rejowan.pdfreaderpro.domain.model.FlashcardDeck
import com.rejowan.pdfreaderpro.domain.model.FlashcardJsonCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

/**
 * Persists custom and imported Flashcard & Creative Question (CQ) decks in app-private storage,
 * merged with built-in Bengali starter decks so the tool works immediately offline.
 */
class FlashcardStore(private val context: Context) {

    private val dir: File by lazy {
        File(context.filesDir, "flashcard_decks").apply { if (!exists()) mkdirs() }
    }

    private val prefs by lazy {
        context.getSharedPreferences("flashcard_tool_prefs", Context.MODE_PRIVATE)
    }

    private val _decks = MutableStateFlow<List<FlashcardDeck>>(loadAllSync())
    val decks: StateFlow<List<FlashcardDeck>> = _decks.asStateFlow()

    suspend fun reload() = withContext(Dispatchers.IO) {
        _decks.value = loadAllSync()
    }

    fun getById(id: String): FlashcardDeck? {
        return _decks.value.firstOrNull { it.id == id } ?: loadAllSync().firstOrNull { it.id == id }
    }

    suspend fun save(deck: FlashcardDeck): FlashcardDeck = withContext(Dispatchers.IO) {
        val clean = deck.copy(
            updatedAt = System.currentTimeMillis(),
            isBuiltIn = false
        )
        val safeName = clean.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        File(dir, "$safeName.json").writeText(FlashcardJsonCodec.encode(clean))
        _decks.value = loadAllSync()
        clean
    }

    suspend fun importJson(raw: String): Result<List<FlashcardDeck>> = withContext(Dispatchers.IO) {
        FlashcardJsonCodec.parseAll(raw).map { imported ->
            val saved = imported.map { deck ->
                val clean = deck.copy(updatedAt = System.currentTimeMillis(), isBuiltIn = false)
                val safeName = clean.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                File(dir, "$safeName.json").writeText(FlashcardJsonCodec.encode(clean))
                clean
            }
            _decks.value = loadAllSync()
            saved
        }
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        val safeName = id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        File(dir, "$safeName.json").takeIf { it.exists() }?.delete()
        _decks.value = loadAllSync()
    }

    fun loadFontPrefs(): StoredFlashcardFontPrefs {
        return StoredFlashcardFontPrefs(
            questionFontSp = prefs.getFloat(KEY_Q_FONT, 22f).coerceIn(14f, 38f),
            answerFontSp = prefs.getFloat(KEY_A_FONT, 20f).coerceIn(14f, 38f),
            stimulusFontSp = prefs.getFloat(KEY_S_FONT, 17f).coerceIn(12f, 30f),
            isDarkMode = prefs.getBoolean(KEY_DARK_MODE, true),
            answerViewMode = prefs.getString(KEY_ANSWER_VIEW_MODE, "AUTO").orEmpty().ifBlank { "AUTO" },
            tvLandscapeLock = prefs.getBoolean(KEY_TV_LANDSCAPE, true)
        )
    }

    fun saveFontPrefs(fontPrefs: StoredFlashcardFontPrefs) {
        prefs.edit()
            .putFloat(KEY_Q_FONT, fontPrefs.questionFontSp.coerceIn(14f, 38f))
            .putFloat(KEY_A_FONT, fontPrefs.answerFontSp.coerceIn(14f, 38f))
            .putFloat(KEY_S_FONT, fontPrefs.stimulusFontSp.coerceIn(12f, 30f))
            .putBoolean(KEY_DARK_MODE, fontPrefs.isDarkMode)
            .putString(KEY_ANSWER_VIEW_MODE, fontPrefs.answerViewMode)
            .putBoolean(KEY_TV_LANDSCAPE, fontPrefs.tvLandscapeLock)
            .apply()
    }

    private fun loadAllSync(): List<FlashcardDeck> {
        val saved = dir.listFiles { file -> file.isFile && file.extension.equals("json", ignoreCase = true) }
            .orEmpty()
            .mapNotNull { file ->
                FlashcardJsonCodec.parseSingle(file.readText()).getOrElse { error ->
                    Timber.w(error, "Skipping invalid flashcard deck file: %s", file.name)
                    null
                }
            }
            .sortedByDescending { it.updatedAt }

        val savedIds = saved.map { it.id }.toSet()
        val starters = FlashcardJsonCodec.builtInStarterDecks().filterNot { it.id in savedIds }
        return saved + starters
    }

    companion object {
        private const val KEY_Q_FONT = "question_font_sp"
        private const val KEY_A_FONT = "answer_font_sp"
        private const val KEY_S_FONT = "stimulus_font_sp"
        private const val KEY_DARK_MODE = "flashcard_dark_mode"
        private const val KEY_ANSWER_VIEW_MODE = "answer_view_mode"
        private const val KEY_TV_LANDSCAPE = "tv_landscape_lock"
    }
}

data class StoredFlashcardFontPrefs(
    val questionFontSp: Float = 22f,
    val answerFontSp: Float = 20f,
    val stimulusFontSp: Float = 17f,
    val isDarkMode: Boolean = true,
    val answerViewMode: String = "AUTO",
    val tvLandscapeLock: Boolean = true
)
