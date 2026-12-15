package com.rejowan.pdfreaderpro.data.ai

import android.graphics.Bitmap
import android.util.Base64
import com.rejowan.pdfreaderpro.data.local.AiProvider
import com.rejowan.pdfreaderpro.data.local.AiStudyConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayOutputStream

enum class AiStudyAction {
    SUMMARIZE_BN,
    KEY_POINTS,
    EXPLAIN_BN,
    GENERATE_MCQ
}

class AiStudyService(
    private val client: HttpClient,
    private val json: Json
) {
    suspend fun run(
        config: AiStudyConfig,
        action: AiStudyAction,
        sourceText: String,
        mcqCount: Int = 5,
        images: List<Bitmap> = emptyList()
    ): Result<String> {
        val text = sourceText.trim()
        if (text.isEmpty() && images.isEmpty()) {
            return Result.failure(IllegalArgumentException("No readable text or page image available."))
        }
        val prompt = buildPrompt(action, text, mcqCount)
        return generateText(
            config = config,
            prompt = prompt,
            expectJson = (action == AiStudyAction.GENERATE_MCQ),
            images = images
        )
    }

    suspend fun generateText(
        config: AiStudyConfig,
        prompt: String,
        systemInstruction: String? = null,
        expectJson: Boolean = false,
        images: List<Bitmap> = emptyList()
    ): Result<String> {
        return try {
            val encodedImages = if (images.isNotEmpty()) {
                withContext(Dispatchers.Default) {
                    images.mapNotNull { encodeBitmapToJpegBase64(it) }
                }
            } else {
                emptyList()
            }
            val out = when (config.provider) {
                AiProvider.BUILTIN -> throw IllegalStateException("Use built-in Firebase AI for BUILTIN provider.")
                AiProvider.GEMINI -> callGemini(
                    apiKey = config.geminiApiKey,
                    model = config.geminiModel.ifBlank { "gemini-2.5-flash" },
                    prompt = prompt,
                    systemInstruction = systemInstruction,
                    expectJson = expectJson,
                    base64Images = encodedImages
                )
                AiProvider.CUSTOM -> callOpenAiCompatible(
                    config = config,
                    prompt = prompt,
                    systemInstruction = systemInstruction,
                    base64Images = encodedImages
                )
            }
            Result.success(out.trim())
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun fetchAvailableModels(
        provider: AiProvider,
        geminiApiKey: String,
        customBaseUrl: String,
        customApiKey: String
    ): Result<List<String>> {
        return try {
            val models = when (provider) {
                AiProvider.BUILTIN -> listOf(
                    "gemini-4-hydrogen",
                    "gemini-3.5-flash-lite",
                    "gemini-3.8-flash"
                )
                AiProvider.GEMINI -> fetchGeminiModels(geminiApiKey)
                AiProvider.CUSTOM -> fetchOpenAiModels(customBaseUrl, customApiKey)
            }
            Result.success(models)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private suspend fun fetchGeminiModels(apiKey: String): List<String> {
        val trimmedKey = apiKey.trim()
        require(trimmedKey.isNotBlank()) { "Enter your Gemini API key first to load models." }

        val url = "https://generativelanguage.googleapis.com/v1beta/models?pageSize=100&key=$trimmedKey"
        val response = client.get(url)
        val raw = response.bodyAsText()
        val parsed = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()

        parsed?.get("error")?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull?.let { msg ->
            throw IllegalStateException(msg.ifBlank { "Failed to load Gemini models (HTTP ${response.status.value})" })
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to fetch Gemini models (HTTP ${response.status.value}). Check API key.")
        }

        val modelsArray = parsed?.get("models") as? JsonArray ?: emptyList<JsonObject>()
        val extracted = modelsArray.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val methods = (obj["supportedGenerationMethods"] as? JsonArray)
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                .orEmpty()
            if ("generateContent" !in methods) return@mapNotNull null

            val rawName = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val id = rawName.removePrefix("models/").trim()
            if (id.isBlank()) return@mapNotNull null

            val lower = id.lowercase()
            val excluded = listOf("embedding", "aqa", "bison", "gecko", "imagen", "veo", "tts", "robotics", "computer-use", "pro-vision", "1.0")
            if (excluded.any { it in lower }) return@mapNotNull null
            id
        }.distinct()

        if (extracted.isEmpty()) {
            throw IllegalStateException("No generative models returned for this key.")
        }

        return extracted.sortedWith(
            compareByDescending<String> { modelSortScore(it) }
                .thenBy { it }
        )
    }

    private fun modelSortScore(modelId: String): Int {
        val lower = modelId.lowercase()
        var score = 0
        when {
            "4" in lower -> score += 400
            "3.8" in lower -> score += 380
            "3.5" in lower -> score += 350
            "3" in lower -> score += 300
            "2.5" in lower -> score += 250
            "2.0" in lower -> score += 200
            "1.5" in lower -> score += 100
        }
        if ("flash" in lower) score += 40
        if ("pro" in lower) score += 30
        if ("lite" in lower) score += 10
        if ("latest" in lower) score += 5
        if ("exp" in lower || "preview" in lower) score -= 5
        return score
    }

    private suspend fun fetchOpenAiModels(baseUrl: String, apiKey: String): List<String> {
        val base = baseUrl.trim().trimEnd('/').removeSuffix("/chat/completions")
        val key = apiKey.trim()
        require(base.isNotBlank()) { "Enter Custom API Base URL first." }
        require(key.isNotBlank()) { "Enter Custom API Key first." }

        val url = "$base/models"
        val response = client.get(url) {
            header("Authorization", "Bearer $key")
        }
        val raw = response.bodyAsText()
        val parsed = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()

        parsed?.get("error")?.let { err ->
            val msg = (err as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull ?: err.toString()
            throw IllegalStateException(msg.ifBlank { "Failed to load models (HTTP ${response.status.value})" })
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Failed to fetch models (HTTP ${response.status.value}). Verify Base URL and Key.")
        }

        val dataArray = (parsed?.get("data") as? JsonArray)
            ?: (parsed?.get("models") as? JsonArray)
            ?: emptyList<JsonObject>()

        val models = dataArray.mapNotNull { el ->
            (el as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        }.distinct().sorted()

        if (models.isEmpty()) {
            throw IllegalStateException("No models returned from endpoint.")
        }
        return models
    }

    private fun encodeBitmapToJpegBase64(bitmap: Bitmap): String? {
        if (bitmap.isRecycled) return null
        return runCatching {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, stream)
            val bytes = stream.toByteArray()
            if (bytes.isEmpty()) null else Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun buildPrompt(action: AiStudyAction, text: String, mcqCount: Int): String {
        val clipped = text.take(12_000)
        return when (action) {
            AiStudyAction.SUMMARIZE_BN ->
                "তুমি একজন শিক্ষক। নিচের পাঠ্যের সংক্ষিপ্ত সারসংক্ষেপ বাংলায় লেখো। সহজ ভাষা ব্যবহার করো।\n\n$clipped"
            AiStudyAction.KEY_POINTS ->
                "Extract clear bullet key points from the text. Prefer Bangla if the source is Bangla, otherwise English. Keep concise.\n\n$clipped"
            AiStudyAction.EXPLAIN_BN ->
                "নিচের অংশটি একজন স্কুল/কলেজ শিক্ষার্থীর জন্য সহজ বাংলায় বুঝিয়ে ব্যাখ্যা করো।\n\n$clipped"
            AiStudyAction.GENERATE_MCQ ->
                """Create $mcqCount multiple-choice questions from the material below.
Return strictly a JSON object with this structure:
{
  "questions": [
    {
      "question": "question text",
      "options": ["opt A", "opt B", "opt C", "opt D"],
      "correctIndex": 0,
      "explanation": "short explanation"
    }
  ]
}
Match the language of the source text (Bengali if Bangla, otherwise English).

Text:
$clipped"""
        }
    }

    private suspend fun callGemini(
        apiKey: String,
        model: String,
        prompt: String,
        systemInstruction: String?,
        expectJson: Boolean,
        base64Images: List<String>
    ): String {
        val trimmedKey = apiKey.trim()
        require(trimmedKey.isNotBlank()) { "Gemini API key is missing. Add your API key in Settings -> AI Study & API." }

        val cleanModel = model.trim().ifEmpty { "gemini-2.5-flash" }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$trimmedKey"

        val body = buildJsonObject {
            if (!systemInstruction.isNullOrBlank()) {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", JsonPrimitive(systemInstruction)) })
                    })
                })
            }
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        base64Images.forEach { b64 ->
                            add(buildJsonObject {
                                put("inlineData", buildJsonObject {
                                    put("mimeType", JsonPrimitive("image/jpeg"))
                                    put("data", JsonPrimitive(b64))
                                })
                            })
                        }
                        add(buildJsonObject { put("text", JsonPrimitive(prompt)) })
                    })
                })
            })
            if (expectJson) {
                put("generationConfig", buildJsonObject {
                    put("responseMimeType", JsonPrimitive("application/json"))
                })
            }
        }

        val response = client.post(url) {
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
        val raw = response.bodyAsText()
        val parsed = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()

        parsed?.get("error")?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull?.let { msg ->
            throw IllegalStateException(msg.ifBlank { "Gemini API error (${response.status.value})" })
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Gemini API request failed (HTTP ${response.status.value}). Check API key & model.")
        }

        val candidates = parsed?.get("candidates") as? JsonArray
            ?: throw IllegalStateException("No response received from Gemini.")
        val text = candidates.firstOrNull()
            ?.jsonObject?.get("content")
            ?.jsonObject?.get("parts")
            ?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("text")
            ?.jsonPrimitive?.contentOrNull
        return text?.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Gemini returned an empty response.")
    }

    private suspend fun callOpenAiCompatible(
        config: AiStudyConfig,
        prompt: String,
        systemInstruction: String?,
        base64Images: List<String>
    ): String {
        val base = config.customBaseUrl.trim().trimEnd('/')
        val key = config.customApiKey.trim()
        require(base.isNotBlank()) { "Custom API Base URL is missing. Configure it in AI Study settings." }
        require(key.isNotBlank()) { "Custom API Key is missing. Configure it in AI Study settings." }

        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val body = buildJsonObject {
            put("model", JsonPrimitive(config.customModel.trim().ifBlank { "gpt-4o-mini" }))
            put("messages", buildJsonArray {
                if (!systemInstruction.isNullOrBlank()) {
                    add(buildJsonObject {
                        put("role", JsonPrimitive("system"))
                        put("content", JsonPrimitive(systemInstruction))
                    })
                }
                add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    if (base64Images.isEmpty()) {
                        put("content", JsonPrimitive(prompt))
                    } else {
                        put("content", buildJsonArray {
                            add(buildJsonObject {
                                put("type", JsonPrimitive("text"))
                                put("text", JsonPrimitive(prompt))
                            })
                            base64Images.forEach { b64 ->
                                add(buildJsonObject {
                                    put("type", JsonPrimitive("image_url"))
                                    put("image_url", buildJsonObject {
                                        put("url", JsonPrimitive("data:image/jpeg;base64,$b64"))
                                    })
                                })
                            }
                        })
                    }
                })
            })
            put("temperature", JsonPrimitive(0.4))
        }

        val response = client.post(url) {
            contentType(ContentType.Application.Json)
            header("Authorization", "Bearer $key")
            setBody(body.toString())
        }
        val raw = response.bodyAsText()
        val parsed = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()

        parsed?.get("error")?.let { err ->
            val msg = (err as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull ?: err.toString()
            throw IllegalStateException(msg.ifBlank { "Custom API error (${response.status.value})" })
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Custom API failed (HTTP ${response.status.value}). Verify Base URL, key, and model.")
        }

        val content = parsed?.get("choices")
            ?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("message")
            ?.jsonObject?.get("content")
            ?.jsonPrimitive?.contentOrNull
        return content?.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Custom API returned an empty response.")
    }
}
