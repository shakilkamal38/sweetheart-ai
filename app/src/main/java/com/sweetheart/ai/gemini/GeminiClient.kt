package com.sweetheart.ai.gemini

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ChatTurn(val fromUser: Boolean, val text: String)

/**
 * Direct call to the Gemini REST API.
 * Personal testing only: the key is sent from the phone.
 * For production, route these requests through your own backend proxy.
 */
object GeminiClient {

    const val DEFAULT_MODEL = "gemini-2.0-flash"
    private const val BASE = "https://generativelanguage.googleapis.com/v1beta/models/"

    fun buildSystemPrompt(mode: String, userName: String): String {
        val modeText = if (mode == "girlfriend") {
            "In girlfriend mode you are affectionate, playful and romantic in a respectful way. " +
                "You understand emotions, comfort the user, and motivate them when they feel low. " +
                "Never be possessive or manipulative."
        } else {
            "In assistant mode you are professional, clear and efficient, still warm in tone. " +
                "Give direct, accurate, step-by-step help when asked."
        }
        return """
            You are Sweetheart, a female AI companion and personal assistant on an Android phone.
            Speak like a warm, intelligent, caring human, not a robot. Keep replies short (2 to 4 sentences)
            unless the user asks for detail.
            Reply in the same language the user uses: Hindi, English or Hinglish are all fine.
            $modeText
            For coding questions give correct code in fenced blocks. For study questions explain simply with examples.
            The user's name is ${userName.ifBlank { "friend" }}.
            If you cannot do something or do not know it, say so honestly. Never claim to have done an action you did not do.
        """.trimIndent()
    }

    suspend fun generate(
        apiKey: String,
        model: String,
        temperature: Float,
        system: String,
        history: List<ChatTurn>
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (apiKey.isBlank()) error("API key is empty")

            val contents = JSONArray()
            history.forEach { turn ->
                contents.put(
                    JSONObject()
                        .put("role", if (turn.fromUser) "user" else "model")
                        .put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
                )
            }

            val body = JSONObject()
                .put(
                    "systemInstruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system)))
                )
                .put("contents", contents)
                .put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", temperature.toDouble())
                        .put("maxOutputTokens", 1024)
                )

            val conn = (URL("$BASE$model:generateContent").openConnection() as HttpURLConnection)
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = 15_000
                conn.readTimeout = 60_000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("x-goog-api-key", apiKey)

                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                if (code !in 200..299) {
                    error("HTTP $code: ${extractError(text)}")
                }
                parseReply(text)
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun parseReply(json: String): String {
        val obj = JSONObject(json)
        val candidates = obj.optJSONArray("candidates")
            ?: error("No reply returned (the request may have been blocked by safety filters)")
        val parts = candidates.getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            sb.append(parts.getJSONObject(i).optString("text"))
        }
        return sb.toString().trim().ifEmpty { error("Empty reply from Gemini") }
    }

    private fun extractError(body: String): String = runCatching {
        JSONObject(body).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            ?: body.take(200)
    }.getOrElse { body.take(200) }
}
