package com.messmate.ai.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class AiChatMessageDto(
    val role: String,
    val content: String
)

@Serializable
data class AiMemberDto(
    val id: String,
    val name: String,
    val role: String
)

@Serializable
data class AiContextDto(
    val userId: String,
    val userName: String,
    val role: String,
    val messId: String,
    val activeMonth: String,
    val today: String,
    val language: String,
    val sessionId: String,
    val members: List&lt;AiMemberDto&gt;
)

@Serializable
data class AiAttachmentDto(
    val name: String,
    val mimeType: String,
    val textContent: String? = null,
    val imageBase64: String? = null,
    @kotlinx.serialization.Transient val localUri: String? = null
)

@Serializable
data class AiChatRequestDto(
    val messages: List&lt;AiChatMessageDto&gt;,
    val context: AiContextDto,
    val attachments: List&lt;AiAttachmentDto&gt; = emptyList(),
    val attachment: AiAttachmentDto? = null
)

sealed interface AiWorkerResponse {
    data class Message(val text: String) : AiWorkerResponse
    data class ToolCall(
        val tool: String,
        val args: JsonObject,
        val confirmText: String
    ) : AiWorkerResponse
}

@Singleton
class BanglaAiClient @Inject constructor() {

    private val workerUrl = "https://messmate-ai-worker.imvengeance238.workers.dev/chat"
    private val appSecret = "imvengeance238.messmate.bangla-ai"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .callTimeout(100, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    suspend fun sendChat(
        messages: List<AiChatMessageDto>,
        context: AiContextDto,
        attachments: List<AiAttachmentDto> = emptyList()
    ): Result<AiWorkerResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(
                AiChatRequestDto.serializer(),
                AiChatRequestDto(
                    messages = messages,
                    context = context,
                    attachments = attachments,
                    attachment = attachments.firstOrNull()
                )
            )
            val request = Request.Builder()
                .url(workerUrl)
                .header("X-MessMate-Secret", appSecret)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            var lastErr: Exception? = null
            var rawBody: String? = null
            var statusCode = 0

            for (attempt in 1..2) {
                try {
                    httpClient.newCall(request).execute().use { resp ->
                        statusCode = resp.code
                        rawBody = resp.body?.string().orEmpty()
                    }
                    lastErr = null
                    break
                } catch (e: SocketTimeoutException) {
                    lastErr = e
                    if (attempt == 2) {
                        error("নেটওয়ার্ক ধীরগতির কারণে AI সার্ভার থেকে উত্তর আসতে দেরি হচ্ছে। অনুগ্রহ করে আবার চেষ্টা করুন।")
                    }
                } catch (e: Exception) {
                    lastErr = e
                    if (attempt == 2) {
                        error(e.localizedMessage ?: "AI সার্ভারে সংযোগ করা যায়নি।")
                    }
                }
            }

            if (lastErr != null) throw lastErr
            val bodyText = rawBody.orEmpty()

            if (statusCode !in 200..299) {
                val parsedErr = runCatching {
                    json.parseToJsonElement(bodyText).jsonObject["text"]?.jsonPrimitive?.content
                }.getOrNull()
                error(parsedErr ?: "AI সার্ভার ত্রুটি ($statusCode)")
            }

            val root = json.parseToJsonElement(bodyText).jsonObject
            val type = root["type"]?.jsonPrimitive?.content ?: "message"
            if (type == "tool_call") {
                val tool = root["tool"]?.jsonPrimitive?.content ?: ""
                val args = root["args"]?.jsonObject ?: JsonObject(emptyMap())
                val confirmText = root["confirmText"]?.jsonPrimitive?.content
                    ?: "এই কাজটি নিশ্চিত করতে চান?"
                AiWorkerResponse.ToolCall(
                    tool = tool,
                    args = args,
                    confirmText = confirmText
                )
            } else {
                val text = root["text"]?.jsonPrimitive?.content
                    ?: "আমি ঠিক বুঝতে পারিনি, আবার বলবেন?"
                AiWorkerResponse.Message(text = text)
            }
        }
    }
}
