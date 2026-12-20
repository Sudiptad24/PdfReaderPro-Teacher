package com.rejowan.pdfreaderpro.data.local

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rejowan.pdfreaderpro.presentation.theme.HindSiliguriFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

private val Context.customFontDataStore by preferencesDataStore(name = "custom_font_prefs")

enum class CustomFontLanguage(val key: String) {
    BENGALI("bengali"),
    ENGLISH("english")
}

@Serializable
data class CustomFontSlot(
    val key: String,
    val displayName: String,
    val filePath: String,
    val updatedAt: Long = 0L
) {
    val fileExists: Boolean
        get() = filePath.isNotBlank() && File(filePath).let { it.exists() && it.length() > 0L }
}

data class CustomFontConfig(
    val bengaliSlot: CustomFontSlot? = null,
    val englishSlot: CustomFontSlot? = null,
    val applyGlobally: Boolean = true
) {
    val validBengaliSlot: CustomFontSlot?
        get() = bengaliSlot?.takeIf { it.fileExists }

    val validEnglishSlot: CustomFontSlot?
        get() = englishSlot?.takeIf { it.fileExists }

    val configuredCount: Int
        get() = (if (validBengaliSlot != null) 1 else 0) + (if (validEnglishSlot != null) 1 else 0)

    fun resolveFontFamily(language: CustomFontLanguage): FontFamily {
        val slot = when (language) {
            CustomFontLanguage.BENGALI -> validBengaliSlot
            CustomFontLanguage.ENGLISH -> validEnglishSlot
        } ?: return HindSiliguriFontFamily
        return CustomFontStore.loadFontFamilyCached(slot)
    }
}

sealed interface CustomFontImportResult {
    data class Success(val slot: CustomFontSlot) : CustomFontImportResult
    data class Error(val messageBn: String) : CustomFontImportResult
}

/**
 * Offline DataStore + app-private font storage for separate custom Bengali and English fonts.
 * Copies picked .ttf/.otf documents into filesDir/custom_fonts so fonts remain available
 * permanently across app restarts without broad storage permissions.
 */
class CustomFontStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val keyBengaliJson = stringPreferencesKey("custom_font_bengali_json")
    private val keyEnglishJson = stringPreferencesKey("custom_font_english_json")
    private val keyApplyGlobally = booleanPreferencesKey("custom_font_apply_globally")

    private val fontsDir: File
        get() = File(context.filesDir, FONTS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    val configFlow: Flow<CustomFontConfig> = context.customFontDataStore.data.map { prefs ->
        val bn = prefs[keyBengaliJson]?.let { raw ->
            runCatching { json.decodeFromString<CustomFontSlot>(raw) }.getOrNull()
        }
        val en = prefs[keyEnglishJson]?.let { raw ->
            runCatching { json.decodeFromString<CustomFontSlot>(raw) }.getOrNull()
        }
        val globally = prefs[keyApplyGlobally] ?: true
        CustomFontConfig(
            bengaliSlot = bn,
            englishSlot = en,
            applyGlobally = globally
        )
    }

    suspend fun importFontFromUri(
        language: CustomFontLanguage,
        uri: Uri
    ): CustomFontImportResult = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = resolveDisplayName(uri) ?: "${language.key}_font.ttf"
            val ext = displayName.substringAfterLast('.', missingDelimiterValue = "ttf")
                .lowercase()
                .let { if (it == "otf" || it == "ttf") it else "ttf" }

            val targetFile = File(fontsDir, "custom_${language.key}.$ext")
            val tempFile = File(fontsDir, "custom_${language.key}.tmp")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext CustomFontImportResult.Error("ফন্ট ফাইলটি পড়া যায়নি।")

            if (tempFile.length() < 1024L) {
                tempFile.delete()
                return@withContext CustomFontImportResult.Error("সঠিক .ttf বা .otf ফন্ট ফাইল নির্বাচন করুন।")
            }

            // Validate the font file actually parses as a usable Android Typeface
            val parsedTypeface = runCatching { Typeface.createFromFile(tempFile) }.getOrNull()
            if (parsedTypeface == null || parsedTypeface == Typeface.DEFAULT) {
                tempFile.delete()
                return@withContext CustomFontImportResult.Error("এই ফাইলটি বৈধ ফন্ট ফাইল নয় (.ttf বা .otf দিন)।")
            }

            // Clean old slot files with different extensions
            fontsDir.listFiles { f -> f.name.startsWith("custom_${language.key}.") && f.name != tempFile.name }
                ?.forEach { it.delete() }

            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            val slot = CustomFontSlot(
                key = language.key,
                displayName = displayName,
                filePath = targetFile.absolutePath,
                updatedAt = System.currentTimeMillis()
            )
            // Warm cache immediately
            fontCache.entries.removeIf { it.key.startsWith(targetFile.absolutePath) }
            fontCache["${slot.filePath}:${slot.updatedAt}"] = FontFamily(parsedTypeface)

            val encoded = json.encodeToString(slot)
            context.customFontDataStore.edit { prefs ->
                when (language) {
                    CustomFontLanguage.BENGALI -> prefs[keyBengaliJson] = encoded
                    CustomFontLanguage.ENGLISH -> prefs[keyEnglishJson] = encoded
                }
            }
            CustomFontImportResult.Success(slot)
        }.getOrElse { err ->
            CustomFontImportResult.Error(err.message ?: "ফন্ট যুক্ত করা যায়নি।")
        }
    }

    suspend fun clearSlot(language: CustomFontLanguage) = withContext(Dispatchers.IO) {
        fontsDir.listFiles { f -> f.name.startsWith("custom_${language.key}.") }
            ?.forEach { it.delete() }
        fontCache.entries.removeIf { it.key.contains("custom_${language.key}.") }
        context.customFontDataStore.edit { prefs ->
            when (language) {
                CustomFontLanguage.BENGALI -> prefs.remove(keyBengaliJson)
                CustomFontLanguage.ENGLISH -> prefs.remove(keyEnglishJson)
            }
        }
    }

    suspend fun setApplyGlobally(enabled: Boolean) {
        context.customFontDataStore.edit { prefs ->
            prefs[keyApplyGlobally] = enabled
        }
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
        }.getOrNull()
    }

    companion object {
        private const val FONTS_DIR_NAME = "custom_fonts"
        private val fontCache = ConcurrentHashMap<String, FontFamily>()

        fun loadFontFamilyCached(slot: CustomFontSlot): FontFamily {
            if (!slot.fileExists) return HindSiliguriFontFamily
            val cacheKey = "${slot.filePath}:${slot.updatedAt}"
            return fontCache.getOrPut(cacheKey) {
                runCatching {
                    val tf = Typeface.createFromFile(File(slot.filePath))
                    FontFamily(tf)
                }.getOrElse { HindSiliguriFontFamily }
            }
        }
    }
}
