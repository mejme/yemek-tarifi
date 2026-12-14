package com.mejme.yemektarifi.data.ai

import com.mejme.yemektarifi.domain.model.ChatMessage
import com.mejme.yemektarifi.domain.repository.AssistantRepository
import com.mejme.yemektarifi.domain.repository.UserDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Google Gemini yapay zekasına soru gönderir.
 * API anahtarı Ayarlar ekranından girilir ve sadece telefonda saklanır.
 */
class GeminiAssistantRepository(
    private val http: OkHttpClient,
    private val userData: UserDataRepository
) : AssistantRepository {

    override suspend fun ask(systemPrompt: String, history: List<ChatMessage>): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val s = userData.settings.first()
                require(s.apiKey.isNotBlank()) { "Önce Ayarlar ekranından Gemini API anahtarını gir." }

                // İstek gövdesi: sistem talimatı + sohbet geçmişi
                val contents = JSONArray()
                history.forEach { m ->
                    contents.put(
                        JSONObject()
                            .put("role", if (m.fromUser) "user" else "model")
                            .put("parts", JSONArray().put(JSONObject().put("text", m.text)))
                    )
                }
                val body = JSONObject()
                    .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                    .put("contents", contents)
                    .put("generationConfig", JSONObject().put("temperature", 0.6))

                val request = Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models/${s.model.trim()}:generateContent")
                    .header("x-goog-api-key", s.apiKey.trim())
                    .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()

                http.newCall(request).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        // Google'ın hata mesajını okunur şekilde göster
                        val msg = runCatching { JSONObject(text).getJSONObject("error").getString("message") }
                            .getOrDefault("HTTP ${resp.code}")
                        error("Yapay zeka hatası: $msg")
                    }
                    // Cevap: candidates[0].content.parts[*].text
                    val parts = JSONObject(text).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts")
                    buildString {
                        for (i in 0 until parts.length()) append(parts.getJSONObject(i).optString("text"))
                    }.trim().ifEmpty { "Cevap boş geldi, tekrar sorar mısın?" }
                }
            }
        }
}
