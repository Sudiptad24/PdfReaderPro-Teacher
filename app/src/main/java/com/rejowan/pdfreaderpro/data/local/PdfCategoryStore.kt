package com.rejowan.pdfreaderpro.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.categoryDataStore: DataStore<Preferences> by preferencesDataStore(name = "pdf_categories")

/** Number of accent colours the UI cycles through for new categories. */
const val CATEGORY_COLOR_COUNT = 8

/** A user-named collection of PDFs, e.g. "Physics", "Exam notes". */
@Serializable
data class PdfCategory(
    val id: String,
    val name: String,
    val colorIndex: Int = 0,
    val paths: List<String> = emptyList(),
    val createdAt: Long = 0L
)

/**
 * Persists custom PDF categories as a small JSON document in DataStore.
 * PDFs are referenced by path, so removing a category never touches the files themselves.
 */
class PdfCategoryStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val key = stringPreferencesKey("categories_json")
    private val serializer = ListSerializer(PdfCategory.serializer())

    val categories: Flow<List<PdfCategory>> =
        context.categoryDataStore.data.map { prefs -> decode(prefs[key]) }

    private fun decode(raw: String?): List<PdfCategory> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())
    }

    private suspend fun update(transform: (List<PdfCategory>) -> List<PdfCategory>) {
        context.categoryDataStore.edit { prefs ->
            val current = decode(prefs[key])
            prefs[key] = json.encodeToString(serializer, transform(current))
        }
    }

    suspend fun create(name: String): PdfCategory? {
        val clean = name.trim().take(MAX_NAME_LENGTH)
        if (clean.isEmpty()) return null
        var created: PdfCategory? = null
        update { list ->
            val next = PdfCategory(
                id = UUID.randomUUID().toString(),
                name = clean,
                colorIndex = list.size % CATEGORY_COLOR_COUNT,
                paths = emptyList(),
                createdAt = System.currentTimeMillis()
            )
            created = next
            list + next
        }
        return created
    }

    suspend fun rename(id: String, name: String) {
        val clean = name.trim().take(MAX_NAME_LENGTH)
        if (clean.isEmpty()) return
        update { list -> list.map { if (it.id == id) it.copy(name = clean) else it } }
    }

    suspend fun delete(id: String) {
        update { list -> list.filterNot { it.id == id } }
    }

    suspend fun setPaths(id: String, paths: List<String>) {
        update { list -> list.map { if (it.id == id) it.copy(paths = paths.distinct()) else it } }
    }

    suspend fun removePath(id: String, path: String) {
        update { list ->
            list.map { if (it.id == id) it.copy(paths = it.paths.filterNot { p -> p == path }) else it }
        }
    }

    private companion object {
        const val MAX_NAME_LENGTH = 40
    }
}
