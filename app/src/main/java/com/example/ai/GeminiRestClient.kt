package com.example.ai

import com.example.model.GoalCreationStage
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class GeminiApiException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

/**
 * Lightweight HTTPS client for the official Gemini Developer API (v1beta).
 * Uses Moshi for pure-JVM JSON serialization/parsing and sends the user's own API key
 * exclusively via the x-goog-api-key header (never in URLs or logs).
 */
object GeminiRestClient {

    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val PRIMARY_READ_TIMEOUT_MS = 25_000
    private const val FALLBACK_READ_TIMEOUT_MS = 35_000

    private val moshi: Moshi = Moshi.Builder().build()
    private val mapAdapter: JsonAdapter<Map<String, Any?>> = moshi.adapter(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    data class RestMessage(
        val role: String, // "user" or "model"
        val text: String
    )

    data class RestResult(
        val rawText: String,
        val modelUsed: String
    )

    /**
     * Generates a structured JSON turn for «مدرب أهدافي الذكي» with automatic failover
     * from gemini-4-hydrogen (LOW thinking) to gemini-3.5-flash-lite (MINIMAL thinking).
     */
    suspend fun generateCoachTurn(
        apiKey: String,
        systemInstruction: String,
        history: List<RestMessage>,
        userMessage: String,
        onModelActive: ((String) -> Unit)? = null
    ): RestResult {
        val cleanKey = apiKey.trim()
        require(cleanKey.isNotEmpty()) { "Missing Gemini API key" }

        val primaryModel = GoalCoachConfig.PRIMARY_MODEL_NAME
        val fallbackModel = GoalCoachConfig.FALLBACK_MODEL_NAME

        try {
            onModelActive?.invoke(primaryModel)
            val body = buildCoachRequestJson(
                systemInstruction = systemInstruction,
                history = history,
                userMessage = userMessage,
                thinkingLevel = "LOW",
                maxOutputTokens = GoalCoachConfig.MAX_OUTPUT_TOKENS
            )
            val raw = withTimeout(GoalCoachConfig.PRIMARY_TIMEOUT_MS) {
                executeGenerateContent(
                    modelName = primaryModel,
                    apiKey = cleanKey,
                    requestBody = body,
                    readTimeoutMs = PRIMARY_READ_TIMEOUT_MS
                )
            }
            return RestResult(rawText = raw, modelUsed = primaryModel)
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            // TimeoutCancellationException falls through to fallback; external cancellation rethrows
        } catch (e: GeminiApiException) {
            if (!isTransientStatus(e.statusCode, e.message)) {
                throw e
            }
        } catch (_: IOException) {
            // Transient network hiccup; try fast fallback once
        }

        onModelActive?.invoke(fallbackModel)
        val fallbackBody = buildCoachRequestJson(
            systemInstruction = systemInstruction,
            history = history,
            userMessage = userMessage,
            thinkingLevel = "MINIMAL",
            maxOutputTokens = GoalCoachConfig.MAX_OUTPUT_TOKENS
        )
        val fallbackRaw = withTimeout(GoalCoachConfig.FALLBACK_TIMEOUT_MS) {
            executeGenerateContent(
                modelName = fallbackModel,
                apiKey = cleanKey,
                requestBody = fallbackBody,
                readTimeoutMs = FALLBACK_READ_TIMEOUT_MS
            )
        }
        return RestResult(rawText = fallbackRaw, modelUsed = fallbackModel)
    }

    /**
     * Tests the user's API key with a minimal prompt and no extra overhead.
     * Returns the responding model name on success.
     */
    suspend fun testApiKey(apiKey: String): String {
        val cleanKey = apiKey.trim()
        require(cleanKey.isNotEmpty()) { "Missing Gemini API key" }

        val testModel = GoalCoachConfig.FALLBACK_MODEL_NAME
        val payload = mapOf(
            "contents" to listOf(
                mapOf(
                    "role" to "user",
                    "parts" to listOf(mapOf("text" to "Reply with OK."))
                )
            ),
            "generationConfig" to mapOf(
                "maxOutputTokens" to 16,
                "thinkingConfig" to mapOf("thinkingLevel" to "MINIMAL")
            )
        )
        val body = mapAdapter.toJson(payload)

        withTimeout(20_000L) {
            executeGenerateContent(
                modelName = testModel,
                apiKey = cleanKey,
                requestBody = body,
                readTimeoutMs = 18_000
            )
        }
        return testModel
    }

    internal fun buildCoachRequestJson(
        systemInstruction: String,
        history: List<RestMessage>,
        userMessage: String,
        thinkingLevel: String,
        maxOutputTokens: Int
    ): String {
        val contents = buildList<Map<String, Any?>> {
            history.forEach { msg ->
                add(
                    mapOf(
                        "role" to msg.role,
                        "parts" to listOf(mapOf("text" to msg.text))
                    )
                )
            }
            add(
                mapOf(
                    "role" to "user",
                    "parts" to listOf(mapOf("text" to userMessage))
                )
            )
        }

        val payload = mapOf(
            "system_instruction" to mapOf(
                "parts" to listOf(mapOf("text" to systemInstruction))
            ),
            "contents" to contents,
            "generationConfig" to mapOf(
                "responseMimeType" to "application/json",
                "responseSchema" to buildCoachResponseSchemaMap(),
                "maxOutputTokens" to maxOutputTokens,
                "thinkingConfig" to mapOf("thinkingLevel" to thinkingLevel)
            )
        )
        return mapAdapter.toJson(payload)
    }

    internal fun buildCoachResponseSchemaMap(): Map<String, Any?> {
        val stageEnum = GoalCreationStage.entries.map { it.name }
        val properties = linkedMapOf<String, Any?>(
            "replyMessage" to mapOf(
                "type" to "STRING",
                "description" to "Concise coach reply with AT MOST ONE question."
            ),
            "nextStage" to mapOf(
                "type" to "STRING",
                "enum" to stageEnum
            ),
            "completedStages" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf("type" to "STRING", "enum" to stageEnum)
            ),
            "stageSummaries" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf(
                    "type" to "OBJECT",
                    "properties" to mapOf(
                        "stage" to mapOf("type" to "STRING", "enum" to stageEnum),
                        "summary" to mapOf("type" to "STRING")
                    ),
                    "required" to listOf("stage", "summary")
                )
            ),
            "draftTitle" to mapOf("type" to "STRING", "nullable" to true),
            "draftDescription" to mapOf("type" to "STRING", "nullable" to true),
            "draftMotivation" to mapOf("type" to "STRING", "nullable" to true),
            "draftDesiredOutcome" to mapOf("type" to "STRING", "nullable" to true),
            "draftTargetDateIso" to mapOf("type" to "STRING", "nullable" to true),
            "draftDailyPlan" to mapOf("type" to "STRING", "nullable" to true),
            "draftWeeklyPlan" to mapOf("type" to "STRING", "nullable" to true),
            "draftObstaclesAndSolutions" to mapOf("type" to "STRING", "nullable" to true),
            "draftFirstStep20Min" to mapOf("type" to "STRING", "nullable" to true),
            "draftAdditionalNotes" to mapOf("type" to "STRING", "nullable" to true),
            "collectedGoals" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf("type" to "STRING")
            ),
            "ifThenRules" to mapOf(
                "type" to "ARRAY",
                "items" to mapOf(
                    "type" to "OBJECT",
                    "properties" to mapOf(
                        "trigger" to mapOf("type" to "STRING"),
                        "action" to mapOf("type" to "STRING")
                    ),
                    "required" to listOf("trigger", "action")
                )
            ),
            "readyForApproval" to mapOf("type" to "BOOLEAN")
        )

        return mapOf(
            "type" to "OBJECT",
            "properties" to properties,
            "required" to listOf("replyMessage", "nextStage", "completedStages", "readyForApproval")
        )
    }

    @Suppress("UNCHECKED_CAST")
    internal fun extractTextFromResponseJson(responseJson: String): String {
        val root = runCatching { mapAdapter.fromJson(responseJson) }.getOrNull()
            ?: throw IOException("Invalid JSON returned by Gemini API.")
        val candidates = root["candidates"] as? List<*>
            ?: throw IOException("No candidates returned by Gemini API.")
        val first = candidates.firstOrNull() as? Map<*, *>
            ?: throw IOException("Empty candidate list returned by Gemini API.")
        val content = first["content"] as? Map<*, *>
            ?: throw IOException("Candidate content missing.")
        val parts = content["parts"] as? List<*>
            ?: throw IOException("Candidate parts missing.")

        val sb = StringBuilder()
        for (rawPart in parts) {
            val part = rawPart as? Map<*, *> ?: continue
            // Skip internal thought parts if present
            if (part["thought"] == true) continue
            val text = part["text"] as? String ?: ""
            if (text.isNotEmpty()) sb.append(text)
        }
        val result = sb.toString().trim()
        if (result.isEmpty()) {
            val finishReason = (first["finishReason"] as? String).orEmpty()
            throw IOException(
                if (finishReason.isNotBlank()) "Empty response ($finishReason)."
                else "Gemini returned an empty response."
            )
        }
        return result
    }

    private fun extractApiErrorMessage(errorBody: String, statusCode: Int): String {
        val parsed = runCatching {
            val root = mapAdapter.fromJson(errorBody)
            val errObj = root?.get("error") as? Map<*, *>
            (errObj?.get("message") as? String).orEmpty()
        }.getOrDefault("")
        return parsed.takeIf { it.isNotBlank() } ?: "HTTP $statusCode"
    }

    private fun isTransientStatus(code: Int, message: String): Boolean {
        if (code == 429 || code == 500 || code == 503 || code == 504) return true
        if (code == 400 || code == 401 || code == 403 || code == 404) return false
        val lower = message.lowercase()
        return "overloaded" in lower || "unavailable" in lower || "rate limit" in lower || "quota" in lower
    }

    private suspend fun executeGenerateContent(
        modelName: String,
        apiKey: String,
        requestBody: String,
        readTimeoutMs: Int
    ): String = withContext(Dispatchers.IO) {
        val endpoint = "$BASE_URL/$modelName:generateContent"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection)
        suspendCancellableCoroutine<String> { cont ->
            cont.invokeOnCancellation {
                runCatching { conn.disconnect() }
            }
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = CONNECT_TIMEOUT_MS
                conn.readTimeout = readTimeoutMs
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                // Never pass the API key in the query string — use the header exclusively
                conn.setRequestProperty("x-goog-api-key", apiKey)

                conn.outputStream.use { out ->
                    out.write(requestBody.toByteArray(Charsets.UTF_8))
                }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val rawBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

                if (code !in 200..299) {
                    val errMsg = extractApiErrorMessage(rawBody, code)
                    if (cont.isActive) {
                        cont.resumeWithException(GeminiApiException(code, errMsg))
                    }
                    return@suspendCancellableCoroutine
                }

                val extracted = extractTextFromResponseJson(rawBody)
                if (cont.isActive) {
                    cont.resume(extracted)
                }
            } catch (e: Exception) {
                if (cont.isActive) {
                    cont.resumeWithException(e)
                }
            } finally {
                runCatching { conn.disconnect() }
            }
        }
    }
}
