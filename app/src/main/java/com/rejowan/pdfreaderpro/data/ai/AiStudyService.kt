package com.rejowan.pdfreaderpro.data.ai

import com.rejowan.pdfreaderpro.data.local.AiProvider
import com.rejowan.pdfreaderpro.data.local.AiStudyConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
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
    suspend fun run(config: AiStudyConfig, action: AiStudyAction, sourceText: String): Result<String> {
        val text = sourceText.trim()
        if (text.isEmpty()) return Result.failure(IllegalArgumentException("Empty text"))
        val prompt = buildPrompt(action, text)
        return try {
            val out = when (config.provider) {
                AiProvider.GEMINI -> callGemini(config.geminiApiKey, prompt)
                AiProvider.CUSTOM -> callOpenAiCompatible(config, prompt)
            }
            Result.success(out.trim())
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun buildPrompt(action: AiStudyAction, text: String): String {
        val clipped = text.take(12_000)
        return when (action) {
            AiStudyAction.SUMMARIZE_BN ->
                "তুমি একজন শিক্ষক। নিচের পাঠ্যের সংক্ষিপ্ত সারসংক্ষেপ বাংলায় লেখো। সহজ ভাষা ব্যবহার করো।\n\n$clipped"
            AiStudyAction.KEY_POINTS ->
                "Extract clear bullet key points from the text. Prefer Bangla if the source is Bangla, otherwise English. Keep concise.\n\n$clipped"
            AiStudyAction.EXPLAIN_BN ->
                "নিচের অংশটি একজন স্কুল/কলেজ শিক্ষার্থীর জন্য সহজ বাংলায় বুঝিয়ে ব্যাখ্যা করো।\n\n$clipped"
            AiStudyAction.GENERATE_MCQ ->
                """Create 5 multiple-choice questions from the text.
Use this exact format for each question:
Q1. question
A) option
B) option
C) option
D) option
ANS: X
Explanation: short reason

Prefer Bangla if source is Bangla.

Text:
$clipped"""
        }
    }

    private suspend fun callGemini(apiKey: String, prompt: String): String {
        require(apiKey.isNotBlank()) { "Gemini API key missing. Add it in AI Study settings." }
        val url =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey"
        val body = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", JsonPrimitive(prompt)) })
                    })
                })
            })
        }
        val response = client.post(url) {
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
        val raw = response.bodyAsText()
        val root = json.parseToJsonElement(raw).jsonObject
        root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull?.let {
            throw IllegalStateException(it)
        }
        val candidates = root["candidates"] as? JsonArray
            ?: throw IllegalStateException("No response from Gemini")
        val text = candidates.firstOrNull()
            ?.jsonObject?.get("content")
            ?.jsonObject?.get("parts")
            ?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("text")
            ?.jsonPrimitive?.contentOrNull
        return text ?: throw IllegalStateException("Empty Gemini response")
    }

    private suspend fun callOpenAiCompatible(config: AiStudyConfig, prompt: String): String {
        require(config.customBaseUrl.isNotBlank()) { "Custom API base URL missing." }
        require(config.customApiKey.isNotBlank()) { "Custom API key missing." }
        val base = config.customBaseUrl.trimEnd('/')
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val body = buildJsonObject {
            put("model", JsonPrimitive(config.customModel.ifBlank { "gpt-4o-mini" }))
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    put("content", JsonPrimitive(prompt))
                })
            })
            put("temperature", JsonPrimitive(0.4))
        }
        val response = client.post(url) {
            contentType(ContentType.Application.Json)
            header("Authorization", "Bearer ${config.customApiKey}")
            setBody(body.toString())
        }
        val raw = response.bodyAsText()
        val root = json.parseToJsonElement(raw).jsonObject
        root["error"]?.let {
            val msg = (it as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull ?: it.toString()
            throw IllegalStateException(msg)
        }
        val content = root["choices"]
            ?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("message")
            ?.jsonObject?.get("content")
            ?.jsonPrimitive?.contentOrNull
        return content ?: throw IllegalStateException("Empty custom API response")
    }
}
