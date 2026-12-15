package com.messmate.ai.data.remote

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class AiAttachmentDto(
    val id: String,
    val name: String,
    val mimeType: String = "application/octet-stream",
    val sizeBytes: Long = 0L
)

@Serializable
data class AiSessionSummaryDto(
    val id: String,
    val title: String,
    val messId: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val messageCount: Int = 0
)

data class AiPersistedMessageDto(
    val id: String,
    val role: String,
    val content: String,
    val attachments: List<AiAttachmentDto> = emptyList(),
    val createdAt: Long = 0L
)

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
data class AiChatRequestDto(
    val messages: List<AiChatMessageDto>,
    val context: AiContextDto,
    val attachments: List<AiAttachmentDto> = emptyList()
)

@Serializable
private data class AiFileUploadRequestDto(
    val userId: String,
    val sessionId: String,
    val fileName: String,
    val mimeType: String,
    val base64Data: String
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

    private val baseUrl = "https://messmate-ai-worker.imvengeance238.workers.dev"
    private val appSecret = "imvengeance238.messmate.bangla-ai"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(35, TimeUnit.SECONDS)
            .callTimeout(105, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    suspend fun sendChat(
        messages: List<AiChatMessageDto>,
        context: AiContextDto,
        attachments: List<AiAttachmentDto> = emptyList()
    ): Result<AiWorkerResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(
                AiChatRequestDto.serializer(),
                AiChatRequestDto(messages = messages, context = context, attachments = attachments)
            )
            val request = Request.Builder()
                .url("$baseUrl/chat")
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

    suspend fun listSessions(userId: String): Result<List<AiSessionSummaryDto>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/chats?userId=${enc(userId)}")
                .header("X-MessMate-Secret", appSecret)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("চ্যাট হিস্ট্রি লোড করা যায়নি (${resp.code})")
                val root = json.parseToJsonElement(body).jsonObject
                val arr = root["sessions"]?.jsonArray ?: return@use emptyList()
                arr.map { el ->
                    val o = el.jsonObject
                    AiSessionSummaryDto(
                        id = o["id"]?.jsonPrimitive?.content.orEmpty(),
                        title = o["title"]?.jsonPrimitive?.content ?: "চ্যাট",
                        messId = o["messId"]?.jsonPrimitive?.content.orEmpty(),
                        createdAt = o["createdAt"]?.jsonPrimitive?.longOrNull ?: 0L,
                        updatedAt = o["updatedAt"]?.jsonPrimitive?.longOrNull ?: 0L,
                        messageCount = o["messageCount"]?.jsonPrimitive?.intOrNull ?: 0
                    )
                }
            }
        }
    }

    suspend fun getSessionMessages(
        userId: String,
        sessionId: String
    ): Result<List<AiPersistedMessageDto>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/chats/${enc(sessionId)}?userId=${enc(userId)}")
                .header("X-MessMate-Secret", appSecret)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("চ্যাট লোড করা যায়নি (${resp.code})")
                val root = json.parseToJsonElement(body).jsonObject
                val arr = root["messages"]?.jsonArray ?: return@use emptyList()
                arr.map { el ->
                    val o = el.jsonObject
                    val atts = o["attachments"]?.jsonArray?.map { aEl ->
                        val ao = aEl.jsonObject
                        AiAttachmentDto(
                            id = ao["id"]?.jsonPrimitive?.content.orEmpty(),
                            name = ao["name"]?.jsonPrimitive?.content ?: "file",
                            mimeType = ao["mimeType"]?.jsonPrimitive?.content ?: "application/octet-stream",
                            sizeBytes = ao["sizeBytes"]?.jsonPrimitive?.longOrNull ?: 0L
                        )
                    } ?: emptyList()
                    AiPersistedMessageDto(
                        id = o["id"]?.jsonPrimitive?.content.orEmpty(),
                        role = o["role"]?.jsonPrimitive?.content ?: "user",
                        content = o["content"]?.jsonPrimitive?.content.orEmpty(),
                        attachments = atts,
                        createdAt = o["createdAt"]?.jsonPrimitive?.longOrNull ?: 0L
                    )
                }
            }
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/chats/${enc(sessionId)}?userId=${enc(userId)}")
                .header("X-MessMate-Secret", appSecret)
                .delete()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("চ্যাট ডিলিট করা যায়নি (${resp.code})")
            }
        }
    }

    suspend fun uploadFile(
        userId: String,
        sessionId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<AiAttachmentDto> = withContext(Dispatchers.IO) {
        runCatching {
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val payload = json.encodeToString(
                AiFileUploadRequestDto.serializer(),
                AiFileUploadRequestDto(
                    userId = userId,
                    sessionId = sessionId,
                    fileName = fileName,
                    mimeType = mimeType,
                    base64Data = b64
                )
            )
            val req = Request.Builder()
                .url("$baseUrl/files")
                .header("X-MessMate-Secret", appSecret)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching { json.parseToJsonElement(body).jsonObject["error"]?.jsonPrimitive?.content }.getOrNull()
                    error(errMsg ?: "ফাইল আপলোড ব্যর্থ (${resp.code})")
                }
                val fObj = json.parseToJsonElement(body).jsonObject["file"]?.jsonObject
                    ?: error("ফাইল মেটাডাটা পাওয়া যায়নি")
                AiAttachmentDto(
                    id = fObj["id"]?.jsonPrimitive?.content.orEmpty(),
                    name = fObj["name"]?.jsonPrimitive?.content ?: fileName,
                    mimeType = fObj["mimeType"]?.jsonPrimitive?.content ?: mimeType,
                    sizeBytes = fObj["sizeBytes"]?.jsonPrimitive?.longOrNull ?: bytes.size.toLong()
                )
            }
        }
    }

    fun saveFileLocally(
        context: Context,
        fileId: String,
        fileName: String,
        bytes: ByteArray
    ): File {
        val dir = File(context.filesDir, "ai_attachments").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val target = File(dir, "${fileId}_$safeName")
        target.writeBytes(bytes)
        return target
    }

    suspend fun downloadFileToCache(
        context: Context,
        userId: String,
        attachment: AiAttachmentDto
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "ai_attachments").apply { mkdirs() }
            val safeName = attachment.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val target = File(dir, "${attachment.id}_$safeName")
            if (target.exists() && target.length() > 0L) return@runCatching target

            val req = Request.Builder()
                .url("$baseUrl/files/${enc(attachment.id)}?userId=${enc(userId)}")
                .header("X-MessMate-Secret", appSecret)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("ফাইল ডাউনলোড করা যায়নি (${resp.code})")
                val bodyBytes = resp.body?.bytes() ?: error("খালি ফাইল")
                target.writeBytes(bodyBytes)
            }
            target
        }
    }

    suspend fun transcribeAudio(
        audioBytes: ByteArray,
        mimeType: String = "audio/mp4",
        language: String = "bn"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val b64 = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
            val payload = kotlinx.serialization.json.buildJsonObject {
                put("audioBase64", kotlinx.serialization.json.JsonPrimitive(b64))
                put("mimeType", kotlinx.serialization.json.JsonPrimitive(mimeType))
                put("language", kotlinx.serialization.json.JsonPrimitive(language))
            }
            val req = Request.Builder()
                .url("$baseUrl/transcribe")
                .header("X-MessMate-Secret", appSecret)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("ভয়েস ট্রান্সক্রাইব ব্যর্থ হয়েছে (${resp.code})")
                val obj = json.parseToJsonElement(raw).jsonObject
                obj["text"]?.jsonPrimitive?.content?.trim().orEmpty()
            }
        }
    }
}
