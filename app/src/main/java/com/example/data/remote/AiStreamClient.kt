package com.example.data.remote

import android.os.SystemClock
import com.example.data.local.MessageEntity
import com.example.data.local.ProviderProfileEntity
import com.example.domain.model.AiProviderType
import com.example.domain.model.AppLanguage
import com.example.domain.model.WireProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

sealed class StreamEvent {
    data class Delta(val textDelta: String = "", val reasoningDelta: String = "") : StreamEvent()
    data class Completed(val latencyMs: Long, val tokensPerSec: Double) : StreamEvent()
    data class Error(val message: String) : StreamEvent()
}

data class ConnectionTestResult(
    val isSuccess: Boolean,
    val latencyMs: Long,
    val fetchedModels: List<String> = emptyList(),
    val message: String
)

class AiStreamClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun streamChat(
        profile: ProviderProfileEntity,
        history: List<MessageEntity>,
        streamingEnabled: Boolean,
        language: AppLanguage
    ): Flow<StreamEvent> = flow {
        val provider = AiProviderType.fromId(profile.providerTypeId)
        val trimmedKey = profile.apiKey.trim()
        val trimmedModel = profile.selectedModel.trim().ifEmpty { provider.defaultModel }
        val baseUrl = profile.baseUrl.trim().ifEmpty { provider.defaultBaseUrl }.trimEnd('/')

        if (trimmedKey.isEmpty() && provider != AiProviderType.CUSTOM) {
            emit(
                StreamEvent.Error(
                    if (language == AppLanguage.AR) "يرجى إدخال مفتاح API أولاً."
                    else "Please enter an API key first."
                )
            )
            return@flow
        }

        val startTime = SystemClock.elapsedRealtime()
        var firstTokenTime: Long? = null
        var emittedChars = 0

        try {
            val request = when (provider.wireProtocol) {
                WireProtocol.OPENAI_COMPATIBLE -> buildOpenAiRequest(
                    provider = provider,
                    baseUrl = baseUrl,
                    apiKey = trimmedKey,
                    model = trimmedModel,
                    profile = profile,
                    history = history,
                    streaming = streamingEnabled
                )
                WireProtocol.GEMINI_NATIVE -> buildGeminiRequest(
                    baseUrl = baseUrl,
                    apiKey = trimmedKey,
                    model = trimmedModel,
                    profile = profile,
                    history = history,
                    streaming = streamingEnabled
                )
                WireProtocol.ANTHROPIC_NATIVE -> buildAnthropicRequest(
                    baseUrl = baseUrl,
                    apiKey = trimmedKey,
                    model = trimmedModel,
                    profile = profile,
                    history = history,
                    streaming = streamingEnabled
                )
            }

            val call = client.newCall(request)
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string().orEmpty()
                    emit(StreamEvent.Error(formatHttpError(response.code, errorBody, language)))
                    return@flow
                }

                val body = response.body ?: run {
                    emit(
                        StreamEvent.Error(
                            if (language == AppLanguage.AR) "استجابة فارغة من المزود."
                            else "Empty response from provider."
                        )
                    )
                    return@flow
                }

                if (!streamingEnabled) {
                    val raw = body.string()
                    val (content, reasoning) = parseNonStreamingResponse(provider.wireProtocol, raw)
                    emittedChars = content.length + reasoning.length
                    if (content.isNotEmpty() || reasoning.isNotEmpty()) {
                        emit(StreamEvent.Delta(textDelta = content, reasoningDelta = reasoning))
                    }
                    val elapsed = (SystemClock.elapsedRealtime() - startTime).coerceAtLeast(1L)
                    val estTokens = (emittedChars / 4.0).coerceAtLeast(1.0)
                    emit(StreamEvent.Completed(elapsed, estTokens / (elapsed / 1000.0)))
                    return@flow
                }

                val contentType = response.header("Content-Type").orEmpty()
                if (contentType.contains("application/json", ignoreCase = true) &&
                    !contentType.contains("text/event-stream", ignoreCase = true)
                ) {
                    // Some proxies ignore stream=true and return plain JSON.
                    val raw = body.string()
                    val (content, reasoning) = parseNonStreamingResponse(provider.wireProtocol, raw)
                    emittedChars = content.length + reasoning.length
                    if (content.isNotEmpty() || reasoning.isNotEmpty()) {
                        emit(StreamEvent.Delta(textDelta = content, reasoningDelta = reasoning))
                    }
                    val elapsed = (SystemClock.elapsedRealtime() - startTime).coerceAtLeast(1L)
                    val estTokens = (emittedChars / 4.0).coerceAtLeast(1.0)
                    emit(StreamEvent.Completed(elapsed, estTokens / (elapsed / 1000.0)))
                    return@flow
                }

                BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                    var line: String? = reader.readLine()
                    while (line != null) {
                        currentCoroutineContext().ensureActive()
                        val trimmedLine = line.trim()
                        if (trimmedLine.startsWith("data:")) {
                            val payload = trimmedLine.removePrefix("data:").trim()
                            if (payload == "[DONE]") {
                                break
                            }
                            if (payload.isNotEmpty() && payload.startsWith("{")) {
                                val delta = parseStreamChunk(provider.wireProtocol, payload)
                                if (delta != null) {
                                    if (delta.errorMessage != null) {
                                        emit(StreamEvent.Error(delta.errorMessage))
                                        return@flow
                                    }
                                    if (delta.text.isNotEmpty() || delta.reasoning.isNotEmpty()) {
                                        if (firstTokenTime == null) {
                                            firstTokenTime = SystemClock.elapsedRealtime()
                                        }
                                        emittedChars += delta.text.length + delta.reasoning.length
                                        emit(
                                            StreamEvent.Delta(
                                                textDelta = delta.text,
                                                reasoningDelta = delta.reasoning
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        line = reader.readLine()
                    }
                }

                val totalElapsed = (SystemClock.elapsedRealtime() - startTime).coerceAtLeast(1L)
                val genElapsed = if (firstTokenTime != null) {
                    (SystemClock.elapsedRealtime() - firstTokenTime!!).coerceAtLeast(150L)
                } else {
                    totalElapsed
                }
                val estTokens = (emittedChars / 4.0).coerceAtLeast(0.0)
                val tps = if (estTokens > 0) estTokens / (genElapsed / 1000.0) else 0.0
                emit(StreamEvent.Completed(totalElapsed, tps))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: UnknownHostException) {
            emit(
                StreamEvent.Error(
                    if (language == AppLanguage.AR) "تعذّر الوصول إلى الخادم. تحقق من اتصال الإنترنت وعنوان الرابط."
                    else "Unable to reach the server. Check your internet connection and base URL."
                )
            )
        } catch (e: SocketTimeoutException) {
            emit(
                StreamEvent.Error(
                    if (language == AppLanguage.AR) "انتهت مهلة الاتصال بالمزود. جرّب مرة أخرى."
                    else "Connection timed out while waiting for the provider."
                )
            )
        } catch (e: IOException) {
            emit(
                StreamEvent.Error(
                    if (language == AppLanguage.AR) "خطأ في الشبكة: ${e.localizedMessage ?: "تعذّر الاتصال"}"
                    else "Network error: ${e.localizedMessage ?: "Connection failed"}"
                )
            )
        } catch (e: Exception) {
            emit(
                StreamEvent.Error(
                    e.localizedMessage ?: if (language == AppLanguage.AR) "حدث خطأ غير متوقع." else "Unexpected error."
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    suspend fun testConnectionAndFetchModels(
        provider: AiProviderType,
        apiKey: String,
        baseUrl: String,
        modelId: String,
        language: AppLanguage
    ): ConnectionTestResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanBase = baseUrl.trim().ifEmpty { provider.defaultBaseUrl }.trimEnd('/')
        val cleanModel = modelId.trim().ifEmpty { provider.defaultModel }

        if (!cleanBase.startsWith("https://") && !cleanBase.startsWith("http://")) {
            return@withContext ConnectionTestResult(
                isSuccess = false,
                latencyMs = 0L,
                message = if (language == AppLanguage.AR) "يجب أن يبدأ الرابط بـ https:// أو http://"
                else "Base URL must start with https:// or http://"
            )
        }

        if (cleanKey.isEmpty() && provider != AiProviderType.CUSTOM) {
            return@withContext ConnectionTestResult(
                isSuccess = false,
                latencyMs = 0L,
                message = if (language == AppLanguage.AR) "مفتاح API مطلوب للاتصال بهذا المزود."
                else "An API key is required for this provider."
            )
        }

        val start = SystemClock.elapsedRealtime()
        try {
            val request = when (provider.wireProtocol) {
                WireProtocol.OPENAI_COMPATIBLE -> {
                    val modelsUrl = buildOpenAiModelsUrl(cleanBase)
                    Request.Builder()
                        .url(modelsUrl)
                        .get()
                        .apply {
                            if (cleanKey.isNotEmpty()) {
                                header("Authorization", "Bearer $cleanKey")
                            }
                            if (provider == AiProviderType.OPENROUTER) {
                                header("HTTP-Referer", "https://midad.app")
                                header("X-Title", "Midad")
                            }
                        }
                        .build()
                }
                WireProtocol.GEMINI_NATIVE -> {
                    Request.Builder()
                        .url("$cleanBase/models")
                        .get()
                        .header("x-goog-api-key", cleanKey)
                        .build()
                }
                WireProtocol.ANTHROPIC_NATIVE -> {
                    Request.Builder()
                        .url("$cleanBase/models")
                        .get()
                        .header("x-api-key", cleanKey)
                        .header("anthropic-version", "2023-06-01")
                        .build()
                }
            }

            client.newCall(request).execute().use { response ->
                val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
                val bodyStr = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val models = parseModelsList(provider.wireProtocol, bodyStr)
                    val msg = if (language == AppLanguage.AR) {
                        if (models.isNotEmpty()) "متصل بنجاح · ${models.size} نموذج متاح"
                        else "متصل بنجاح وجاهز للدردشة"
                    } else {
                        if (models.isNotEmpty()) "Connected · ${models.size} models available"
                        else "Connected and ready to chat"
                    }
                    return@withContext ConnectionTestResult(
                        isSuccess = true,
                        latencyMs = elapsed,
                        fetchedModels = models,
                        message = msg
                    )
                }

                // Some OpenAI-compatible proxies do not expose GET /models (404/405). Try minimal chat probe.
                if (provider.wireProtocol == WireProtocol.OPENAI_COMPATIBLE &&
                    (response.code == 404 || response.code == 405)
                ) {
                    return@withContext probeOpenAiChat(
                        provider = provider,
                        baseUrl = cleanBase,
                        apiKey = cleanKey,
                        model = cleanModel,
                        language = language
                    )
                }

                return@withContext ConnectionTestResult(
                    isSuccess = false,
                    latencyMs = elapsed,
                    message = formatHttpError(response.code, bodyStr, language)
                )
            }
        } catch (e: UnknownHostException) {
            ConnectionTestResult(
                isSuccess = false,
                latencyMs = 0L,
                message = if (language == AppLanguage.AR) "تعذّر الوصول إلى الخادم. تحقق من الرابط والإنترنت."
                else "Could not resolve host. Check URL and internet."
            )
        } catch (e: SocketTimeoutException) {
            ConnectionTestResult(
                isSuccess = false,
                latencyMs = 0L,
                message = if (language == AppLanguage.AR) "انتهت مهلة اختبار الاتصال."
                else "Connection test timed out."
            )
        } catch (e: Exception) {
            ConnectionTestResult(
                isSuccess = false,
                latencyMs = 0L,
                message = e.localizedMessage ?: if (language == AppLanguage.AR) "فشل الاتصال." else "Connection failed."
            )
        }
    }

    private fun probeOpenAiChat(
        provider: AiProviderType,
        baseUrl: String,
        apiKey: String,
        model: String,
        language: AppLanguage
    ): ConnectionTestResult {
        val start = SystemClock.elapsedRealtime()
        val payload = JSONObject().apply {
            put("model", model)
            put("max_tokens", 8)
            put("stream", false)
            put(
                "messages",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", "Hi")
                    }
                )
            )
        }
        val request = Request.Builder()
            .url(buildOpenAiChatUrl(baseUrl))
            .post(payload.toString().toRequestBody(jsonMediaType))
            .apply {
                if (apiKey.isNotEmpty()) header("Authorization", "Bearer $apiKey")
                if (provider == AiProviderType.OPENROUTER) {
                    header("HTTP-Referer", "https://midad.app")
                    header("X-Title", "Midad")
                }
            }
            .build()

        client.newCall(request).execute().use { resp ->
            val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
            val bodyStr = resp.body?.string().orEmpty()
            return if (resp.isSuccessful) {
                ConnectionTestResult(
                    isSuccess = true,
                    latencyMs = elapsed,
                    message = if (language == AppLanguage.AR) "تم التحقق من الاتصال بنجاح"
                    else "Connection verified successfully"
                )
            } else {
                ConnectionTestResult(
                    isSuccess = false,
                    latencyMs = elapsed,
                    message = formatHttpError(resp.code, bodyStr, language)
                )
            }
        }
    }

    private fun buildOpenAiRequest(
        provider: AiProviderType,
        baseUrl: String,
        apiKey: String,
        model: String,
        profile: ProviderProfileEntity,
        history: List<MessageEntity>,
        streaming: Boolean
    ): Request {
        val messagesArray = JSONArray()
        if (profile.systemPrompt.isNotBlank()) {
            messagesArray.put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", profile.systemPrompt.trim())
                }
            )
        }
        history.filter { !it.isError && it.content.isNotBlank() }.forEach { msg ->
            messagesArray.put(
                JSONObject().apply {
                    put("role", if (msg.role == "assistant") "assistant" else "user")
                    put("content", msg.content)
                }
            )
        }

        val isReasoningModel = model.startsWith("o1") || model.startsWith("o3") || model.startsWith("o4")
        val payload = JSONObject().apply {
            put("model", model)
            put("messages", messagesArray)
            put("stream", streaming)
            if (!isReasoningModel) {
                put("temperature", profile.temperature.toDouble())
                put("max_tokens", profile.maxTokens)
            } else {
                put("max_completion_tokens", profile.maxTokens)
            }
        }

        return Request.Builder()
            .url(buildOpenAiChatUrl(baseUrl))
            .post(payload.toString().toRequestBody(jsonMediaType))
            .apply {
                if (apiKey.isNotEmpty()) header("Authorization", "Bearer $apiKey")
                if (streaming) header("Accept", "text/event-stream")
                if (provider == AiProviderType.OPENROUTER) {
                    header("HTTP-Referer", "https://midad.app")
                    header("X-Title", "Midad")
                }
            }
            .build()
    }

    private fun buildGeminiRequest(
        baseUrl: String,
        apiKey: String,
        model: String,
        profile: ProviderProfileEntity,
        history: List<MessageEntity>,
        streaming: Boolean
    ): Request {
        val cleanModel = model.removePrefix("models/")
        val action = if (streaming) "streamGenerateContent?alt=sse" else "generateContent"
        val url = "$baseUrl/models/$cleanModel:$action"

        val contentsArray = JSONArray()
        history.filter { !it.isError && it.content.isNotBlank() }.forEach { msg ->
            val geminiRole = if (msg.role == "assistant") "model" else "user"
            contentsArray.put(
                JSONObject().apply {
                    put("role", geminiRole)
                    put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put("text", msg.content)
                        )
                    )
                }
            )
        }

        val payload = JSONObject().apply {
            put("contents", contentsArray)
            if (profile.systemPrompt.isNotBlank()) {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", profile.systemPrompt.trim()))
                    )
                )
            }
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", profile.temperature.toDouble())
                    put("maxOutputTokens", profile.maxTokens)
                }
            )
        }

        return Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .header("x-goog-api-key", apiKey)
            .apply {
                if (streaming) header("Accept", "text/event-stream")
            }
            .build()
    }

    private fun buildAnthropicRequest(
        baseUrl: String,
        apiKey: String,
        model: String,
        profile: ProviderProfileEntity,
        history: List<MessageEntity>,
        streaming: Boolean
    ): Request {
        val messagesArray = JSONArray()
        history.filter { !it.isError && it.content.isNotBlank() }.forEach { msg ->
            messagesArray.put(
                JSONObject().apply {
                    put("role", if (msg.role == "assistant") "assistant" else "user")
                    put("content", msg.content)
                }
            )
        }

        val payload = JSONObject().apply {
            put("model", model)
            put("max_tokens", profile.maxTokens.coerceAtLeast(256))
            put("temperature", profile.temperature.coerceIn(0f, 1f).toDouble())
            put("stream", streaming)
            put("messages", messagesArray)
            if (profile.systemPrompt.isNotBlank()) {
                put("system", profile.systemPrompt.trim())
            }
        }

        val url = if (baseUrl.endsWith("/messages")) baseUrl else "$baseUrl/messages"
        return Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .apply {
                if (streaming) header("Accept", "text/event-stream")
            }
            .build()
    }

    private fun buildOpenAiChatUrl(baseUrl: String): String {
        val clean = baseUrl.trimEnd('/')
        return when {
            clean.endsWith("/chat/completions") -> clean
            clean.endsWith("/v1") -> "$clean/chat/completions"
            clean.contains("deepseek.com") && !clean.contains("/v1") -> "$clean/chat/completions"
            else -> "$clean/chat/completions"
        }
    }

    private fun buildOpenAiModelsUrl(baseUrl: String): String {
        val clean = baseUrl.trimEnd('/')
        return when {
            clean.endsWith("/chat/completions") -> clean.removeSuffix("/chat/completions") + "/models"
            clean.endsWith("/models") -> clean
            else -> "$clean/models"
        }
    }

    private data class ParsedDelta(
        val text: String = "",
        val reasoning: String = "",
        val errorMessage: String? = null
    )

    private fun parseStreamChunk(protocol: WireProtocol, jsonText: String): ParsedDelta? {
        return try {
            val obj = JSONObject(jsonText)
            if (obj.has("error")) {
                val errObj = obj.optJSONObject("error")
                val errMsg = errObj?.optString("message")?.takeIf { it.isNotBlank() }
                    ?: obj.optString("error").takeIf { it.isNotBlank() }
                    ?: "Provider error"
                return ParsedDelta(errorMessage = errMsg)
            }
            when (protocol) {
                WireProtocol.OPENAI_COMPATIBLE -> {
                    val choices = obj.optJSONArray("choices") ?: return null
                    if (choices.length() == 0) return null
                    val first = choices.optJSONObject(0) ?: return null
                    val delta = first.optJSONObject("delta") ?: return null
                    val text = if (delta.isNull("content")) "" else delta.optString("content", "")
                    val reasoning = when {
                        !delta.isNull("reasoning_content") -> delta.optString("reasoning_content", "")
                        !delta.isNull("reasoning") -> delta.optString("reasoning", "")
                        else -> ""
                    }
                    ParsedDelta(text = text, reasoning = reasoning)
                }
                WireProtocol.GEMINI_NATIVE -> {
                    val candidates = obj.optJSONArray("candidates") ?: return null
                    if (candidates.length() == 0) return null
                    val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return null
                    val parts = content.optJSONArray("parts") ?: return null
                    val textBuilder = StringBuilder()
                    val thoughtBuilder = StringBuilder()
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        val partText = part.optString("text", "")
                        if (part.optBoolean("thought", false)) {
                            thoughtBuilder.append(partText)
                        } else {
                            textBuilder.append(partText)
                        }
                    }
                    ParsedDelta(text = textBuilder.toString(), reasoning = thoughtBuilder.toString())
                }
                WireProtocol.ANTHROPIC_NATIVE -> {
                    when (obj.optString("type")) {
                        "content_block_delta" -> {
                            val delta = obj.optJSONObject("delta") ?: return null
                            when (delta.optString("type")) {
                                "text_delta" -> ParsedDelta(text = delta.optString("text", ""))
                                "thinking_delta" -> ParsedDelta(reasoning = delta.optString("thinking", ""))
                                else -> null
                            }
                        }
                        "error" -> {
                            val msg = obj.optJSONObject("error")?.optString("message") ?: "Anthropic stream error"
                            ParsedDelta(errorMessage = msg)
                        }
                        else -> null
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseNonStreamingResponse(protocol: WireProtocol, rawJson: String): Pair<String, String> {
        return try {
            val obj = JSONObject(rawJson)
            when (protocol) {
                WireProtocol.OPENAI_COMPATIBLE -> {
                    val msg = obj.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                    val text = msg?.optString("content", "").orEmpty()
                    val reasoning = msg?.optString("reasoning_content", "").orEmpty()
                    text to reasoning
                }
                WireProtocol.GEMINI_NATIVE -> {
                    val parts = obj.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                    val textBuilder = StringBuilder()
                    val thoughtBuilder = StringBuilder()
                    if (parts != null) {
                        for (i in 0 until parts.length()) {
                            val part = parts.optJSONObject(i) ?: continue
                            val partText = part.optString("text", "")
                            if (part.optBoolean("thought", false)) {
                                thoughtBuilder.append(partText)
                            } else {
                                textBuilder.append(partText)
                            }
                        }
                    }
                    textBuilder.toString() to thoughtBuilder.toString()
                }
                WireProtocol.ANTHROPIC_NATIVE -> {
                    val blocks = obj.optJSONArray("content")
                    val textBuilder = StringBuilder()
                    val thoughtBuilder = StringBuilder()
                    if (blocks != null) {
                        for (i in 0 until blocks.length()) {
                            val block = blocks.optJSONObject(i) ?: continue
                            when (block.optString("type")) {
                                "text" -> textBuilder.append(block.optString("text", ""))
                                "thinking" -> thoughtBuilder.append(block.optString("thinking", ""))
                            }
                        }
                    }
                    textBuilder.toString() to thoughtBuilder.toString()
                }
            }
        } catch (_: Exception) {
            "" to ""
        }
    }

    private fun parseModelsList(protocol: WireProtocol, rawJson: String): List<String> {
        return try {
            val obj = JSONObject(rawJson)
            when (protocol) {
                WireProtocol.OPENAI_COMPATIBLE, WireProtocol.ANTHROPIC_NATIVE -> {
                    val data = obj.optJSONArray("data") ?: return emptyList()
                    val ids = mutableListOf<String>()
                    for (i in 0 until data.length()) {
                        val id = data.optJSONObject(i)?.optString("id")?.trim().orEmpty()
                        if (id.isNotEmpty() &&
                            !id.contains("embedding", ignoreCase = true) &&
                            !id.contains("whisper", ignoreCase = true) &&
                            !id.contains("tts", ignoreCase = true) &&
                            !id.contains("dall-e", ignoreCase = true) &&
                            !id.contains("moderation", ignoreCase = true)
                        ) {
                            ids.add(id)
                        }
                    }
                    ids.distinct().sorted().take(80)
                }
                WireProtocol.GEMINI_NATIVE -> {
                    val models = obj.optJSONArray("models") ?: return emptyList()
                    val ids = mutableListOf<String>()
                    for (i in 0 until models.length()) {
                        val m = models.optJSONObject(i) ?: continue
                        val methods = m.optJSONArray("supportedGenerationMethods")
                        var supportsChat = false
                        if (methods != null) {
                            for (j in 0 until methods.length()) {
                                if (methods.optString(j) == "generateContent") {
                                    supportsChat = true
                                    break
                                }
                            }
                        }
                        if (supportsChat) {
                            val name = m.optString("name", "").removePrefix("models/").trim()
                            if (name.isNotEmpty()) ids.add(name)
                        }
                    }
                    ids.distinct().sortedDescending().take(50)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun formatHttpError(code: Int, rawBody: String, language: AppLanguage): String {
        val extracted = try {
            val json = JSONObject(rawBody)
            json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: json.optString("message").takeIf { it.isNotBlank() }
                ?: json.optString("detail").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }

        val summary = when (code) {
            401 -> if (language == AppLanguage.AR) "مفتاح API غير صالح أو منتهي الصلاحية (401)" else "Invalid or expired API key (401)"
            402 -> if (language == AppLanguage.AR) "الرصيد غير كافٍ لدى المزود (402)" else "Insufficient provider credits (402)"
            403 -> if (language == AppLanguage.AR) "غير مصرح بالوصول إلى هذا النموذج (403)" else "Access forbidden for this model or key (403)"
            404 -> if (language == AppLanguage.AR) "النموذج أو الرابط غير موجود (404)" else "Model or endpoint not found (404)"
            429 -> if (language == AppLanguage.AR) "تم تجاوز حد الطلبات، انتظر قليلاً (429)" else "Rate limit or quota exceeded (429)"
            in 500..599 -> if (language == AppLanguage.AR) "خلل مؤقت في خادم المزود ($code)" else "Provider server error ($code)"
            else -> if (language == AppLanguage.AR) "فشل الطلب برمز ($code)" else "Request failed ($code)"
        }

        return if (!extracted.isNullOrBlank()) {
            "$summary\n${extracted.take(220)}"
        } else {
            summary
        }
    }
}
