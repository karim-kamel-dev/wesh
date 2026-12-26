package com.karim.wesh

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed class BrainResult {
    data class Ok(val text: String, val expression: Expression, val engine: String) : BrainResult()
    data class Error(val message: String) : BrainResult()
    object NeedKey : BrainResult()
}

/**
 * المخ: Gemini الأول (لو فيه مفتاح)، وبعده Groq. بيرجع نص + تعبير للوش.
 */
class Brain(private val geminiKey: String, private val groqKey: String) {

    private val systemPrompt = """
        انت "وش"، وش بيتكلم مع كريم. اتكلم بالمصري العامي، ودود وخفيف وطبيعي، جملة أو جملتين قصيرين (أقل من ٢٥ كلمة) لأن كلامك بيتقال بصوت.
        ابدأ كل رد بتاج تعبير واحد في أول السطر بالظبط بالشكل ده: [neutral] أو [happy] أو [angry] أو [worried] أو [nervous] أو [speaking]
        اختار التعبير اللي يناسب إحساس ردك، وبعد التاج مسافة وبعدين الكلام. ممنوع إيموجي وممنوع أي كلام قبل التاج.
    """.trimIndent()

    suspend fun ask(history: List<ChatLine>, userText: String): BrainResult = withContext(Dispatchers.IO) {
        val errors = mutableListOf<String>()

        if (geminiKey.isNotBlank()) {
            try {
                val parsed = parse(gemini(history, userText))
                return@withContext BrainResult.Ok(parsed.first, parsed.second, "Gemini")
            } catch (e: Exception) {
                errors += "Gemini: ${e.message ?: "خطأ"}"
            }
        }

        if (groqKey.isNotBlank()) {
            try {
                val parsed = parse(groq(history, userText))
                return@withContext BrainResult.Ok(parsed.first, parsed.second, "Groq")
            } catch (e: Exception) {
                errors += "Groq: ${e.message ?: "خطأ"}"
            }
        }

        if (geminiKey.isBlank() && groqKey.isBlank()) BrainResult.NeedKey
        else BrainResult.Error(errors.joinToString(" · ").ifBlank { "مش قادر أوصل للسيرفر" })
    }

    // ---------- Gemini ----------

    private fun gemini(history: List<ChatLine>, userText: String): String {
        val contents = JSONArray()
        history.takeLast(10).forEach { line ->
            contents.put(
                JSONObject()
                    .put("role", if (line.speaker == Speaker.USER) "user" else "model")
                    .put("parts", JSONArray().put(JSONObject().put("text", line.text)))
            )
        }
        contents.put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", userText)))
        )

        val body = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            .put("contents", contents)
            .put(
                "generationConfig",
                JSONObject().put("temperature", 0.85).put("maxOutputTokens", 400)
            )

        val raw = post(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent",
            body.toString(),
            mapOf("x-goog-api-key" to geminiKey)
        )
        val root = JSONObject(raw)
        val candidates = root.optJSONArray("candidates")
            ?: throw RuntimeException(errorMessage(root, "مفيش رد من Gemini"))
        if (candidates.length() == 0) throw RuntimeException(errorMessage(root, "مفيش رد من Gemini"))
        val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts")
            ?: throw RuntimeException(errorMessage(root, "رد فاضي"))
        val text = buildString {
            for (i in 0 until parts.length()) append(parts.getJSONObject(i).optString("text"))
        }
        if (text.isBlank()) throw RuntimeException(errorMessage(root, "رد فاضي"))
        return text
    }

    // ---------- Groq ----------

    private val groqModels = listOf("openai/gpt-oss-120b", "openai/gpt-oss-20b", "qwen/qwen3.8-27b")

    private fun groq(history: List<ChatLine>, userText: String): String {
        var last: Exception? = null
        for (model in groqModels) {
            try {
                return groqOnce(model, history, userText)
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: RuntimeException("Groq مش راضي يرد")
    }

    private fun groqOnce(model: String, history: List<ChatLine>, userText: String): String {
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        history.takeLast(10).forEach { line ->
            messages.put(
                JSONObject()
                    .put("role", if (line.speaker == Speaker.USER) "user" else "assistant")
                    .put("content", line.text)
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", userText))

        val body = JSONObject()
            .put("model", model)
            .put("temperature", 0.85)
            .put("max_tokens", 400)
            .put("messages", messages)

        val raw = post(
            "https://api.groq.com/openai/v1/chat/completions",
            body.toString(),
            mapOf("Authorization" to "Bearer $groqKey")
        )
        val root = JSONObject(raw)
        val choices = root.optJSONArray("choices")
            ?: throw RuntimeException(errorMessage(root, "مفيش رد من Groq"))
        val content = choices.optJSONObject(0)?.optJSONObject("message")?.optString("content")?.trim()
        if (content.isNullOrBlank()) throw RuntimeException(errorMessage(root, "رد فاضي"))
        return content
    }

    // ---------- HTTP ----------

    private fun post(url: String, body: String, headers: Map<String, String>): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 20_000
            conn.readTimeout = 40_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            headers.forEach { (key, value) -> conn.setRequestProperty(key, value) }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw RuntimeException(shortError(text, code))
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun shortError(body: String, code: Int): String {
        val message = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")
        }.getOrNull()
        return (message ?: body).replace("\n", " ").trim().take(140).ifBlank { "HTTP $code" }
    }

    private fun errorMessage(root: JSONObject, fallback: String): String =
        root.optJSONObject("error")?.optString("message")?.take(140) ?: fallback

    // ---------- التاج ----------

    /** بيشيل تاج التعبير من أول الرد ويرجّع النص + التعبير. */
    private fun parse(raw: String): Pair<String, Expression> {
        var text = raw.trim()
        var expression = Expression.NEUTRAL

        val leading = Regex("^\\s*\\[\\s*([A-Za-z]+)\\s*\\]\\s*").find(text)
        if (leading != null) {
            Expression.fromTag(leading.groupValues[1])?.let { expression = it }
            text = text.removeRange(leading.range).trim()
        } else {
            val anywhere = Regex("\\[\\s*([A-Za-z]+)\\s*\\]").find(text)
            if (anywhere != null && anywhere.range.first <= 20) {
                Expression.fromTag(anywhere.groupValues[1])?.let {
                    expression = it
                    text = text.removeRange(anywhere.range).trim()
                }
            }
        }

        if (text.isBlank()) text = "معلش، مفهمتش. قولي تاني."
        return text to expression
    }
}
