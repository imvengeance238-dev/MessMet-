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
import android.util.Base64
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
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
    val members: List<AiMemberDto>
)

@Serializable
data class AiAttachmentDto(
    val name: String,
    val mimeType: String,
    val textContent: String? = null,
    val imageBase64: String? = null,
    val remoteFileId: String? = null,
    @kotlinx.serialization.Transient val id: String = java.util.UUID.randomUUID().toString(),
    @kotlinx.serialization.Transient val localUri: String? = null,
    @kotlinx.serialization.Transient val uploadProgress: Float = 1f,
    @kotlinx.serialization.Transient val rawBytes: ByteArray? = null
)

@Serializable
data class AiChatRequestDto(
    val messages: List<AiChatMessageDto>,
    val context: AiContextDto,
    val attachments: List<AiAttachmentDto> = emptyList(),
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

    private val baseWorkerUrl = "https://messmate-ai-worker.imvengeance238.workers.dev"
    private val workerUrl = "$baseWorkerUrl/chat"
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

    suspend fun uploadFileWithProgress(
        userId: String,
        sessionId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        onProgress: (Float) -> Unit
    ): Result<String?> = withContext(Dispatchers.IO) {
        runCatching {
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val jsonObj = kotlinx.serialization.json.buildJsonObject {
                put("userId", kotlinx.serialization.json.JsonPrimitive(userId))
                put("sessionId", kotlinx.serialization.json.JsonPrimitive(sessionId))
                put("fileName", kotlinx.serialization.json.JsonPrimitive(fileName))
                put("mimeType", kotlinx.serialization.json.JsonPrimitive(mimeType))
                put("base64Data", kotlinx.serialization.json.JsonPrimitive(b64))
            }.toString()
            val payloadBytes = jsonObj.toByteArray(Charsets.UTF_8)
            val total = payloadBytes.size.coerceAtLeast(1)
            val progressBody = object : RequestBody() {
                override fun contentType() = "application/json; charset=utf-8".toMediaType()
                override fun contentLength() = total.toLong()
                override fun writeTo(sink: BufferedSink) {
                    var offset = 0
                    val chunk = 8192
                    while (offset < payloadBytes.size) {
                        val len = minOf(chunk, payloadBytes.size - offset)
                        sink.write(payloadBytes, offset, len)
                        offset += len
                        onProgress((offset.toFloat() / total.toFloat()).coerceIn(0.05f, 0.95f))
                    }
                }
            }
            val request = Request.Builder()
                .url("$baseWorkerUrl/files")
                .header("X-MessMate-Secret", appSecret)
                .post(progressBody)
                .build()
            httpClient.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    onProgress(1f)
                    return@runCatching null
                }
                onProgress(1f)
                val root = json.parseToJsonElement(bodyStr).jsonObject
                root["file"]?.jsonObject?.get("id")?.jsonPrimitive?.content
            }
        }
    }

    suspend fun transcribeAudio(
        audioBytes: ByteArray,
        language: String = "multi",
        mimeType: String = "audio/wav"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val b64 = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
            val payload = kotlinx.serialization.json.buildJsonObject {
                put("audioBase64", kotlinx.serialization.json.JsonPrimitive(b64))
                put("language", kotlinx.serialization.json.JsonPrimitive(language))
                put("mimeType", kotlinx.serialization.json.JsonPrimitive(mimeType))
            }.toString()
            val request = Request.Builder()
                .url("$baseWorkerUrl/transcribe")
                .header("X-MessMate-Secret", appSecret)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("ভয়েস ট্রান্সক্রিপশন ব্যর্থ হয়েছে (${resp.code})")
                }
                val root = json.parseToJsonElement(bodyStr).jsonObject
                val text = root["text"]?.jsonPrimitive?.content?.trim().orEmpty()
                if (text.isBlank()) error("কোনো কথা শনাক্ত করা যায়নি, আবার বলুন।")
                text
            }
        }
    }
}
