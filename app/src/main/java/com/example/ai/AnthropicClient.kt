package com.example.ai

import com.example.data.db.AiMessageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Optional Anthropic Messages API client.
 * NEVER called unless the user explicitly enables the AI Assistant, supplies their own API key,
 * and presses Send. Sends only a compact financial summary and the last 10 exchanges.
 */
object AnthropicClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    sealed class AiResult {
        data class Success(val reply: String) : AiResult()
        data class Error(val message: String) : AiResult()
    }

    suspend fun sendChat(
        apiKey: String,
        model: String,
        financialSummary: String,
        history: List<AiMessageEntity>,
        userPrompt: String,
    ): AiResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext AiResult.Error("Please add your Anthropic API key in AI Assistant settings first.")
        }
        try {
            val messagesArray = JSONArray()
            // Last 10 exchanges (up to 20 alternating messages)
            val recent = history.takeLast(20)
            var lastRole = ""
            for (msg in recent) {
                val role = if (msg.role == "assistant") "assistant" else "user"
                if (messagesArray.length() == 0 && role != "user") continue
                if (role == lastRole) continue
                messagesArray.put(JSONObject().put("role", role).put("content", msg.content))
                lastRole = role
            }
            if (lastRole != "user") {
                messagesArray.put(JSONObject().put("role", "user").put("content", userPrompt))
            }

            val bodyJson = JSONObject()
                .put("model", model.ifBlank { "claude-3-5-sonnet-20241022" })
                .put("max_tokens", 700)
                .put(
                    "system",
                    "You are a calm, practical South African personal finance assistant. " +
                        "Respond concisely in South African Rand (R). Never ask for account numbers or passwords. " +
                        "Use this local summary for context:\n$financialSummary",
                )
                .put("messages", messagesArray)

            val request = Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .addHeader("x-api-key", apiKey.trim())
                .addHeader("anthropic-version", "2023-06-01")
                .addHeader("content-type", "application/json")
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errText = try {
                        JSONObject(raw).optJSONObject("error")?.optString("message")
                    } catch (_: Throwable) { null }
                    return@withContext AiResult.Error(
                        "Anthropic API error (${resp.code}): ${errText ?: "Check your API key and model name."}",
                    )
                }
                val contentArr = JSONObject(raw).optJSONArray("content")
                val reply = buildString {
                    if (contentArr != null) {
                        for (i in 0 until contentArr.length()) {
                            val obj = contentArr.optJSONObject(i)
                            if (obj?.optString("type") == "text") {
                                append(obj.optString("text"))
                            }
                        }
                    }
                }.trim()
                if (reply.isEmpty()) {
                    AiResult.Error("Received an empty response from Anthropic.")
                } else {
                    AiResult.Success(reply)
                }
            }
        } catch (t: Throwable) {
            AiResult.Error("Network error contacting Anthropic: ${t.message ?: "check your connection"}.")
        }
    }
}
