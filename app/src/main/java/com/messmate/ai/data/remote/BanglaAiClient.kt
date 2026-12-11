package com.messmate.ai.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
data class AiChatRequestDto(
    val messages: List<AiChatMessageDto>,
    val context: AiContextDto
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

    private val httpClient: HttpClient by lazy {
        HttpClient(OkHttp) {
            engine {
                config {
                    connectTimeout(20, TimeUnit.SECONDS)
                    readTimeout(45, TimeUnit.SECONDS)
                    writeTimeout(20, TimeUnit.SECONDS)
                }
            }
        }
    }

    suspend fun sendChat(
        messages: List<AiChatMessageDto>,
        context: AiContextDto
    ): Result<AiWorkerResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(
                AiChatRequestDto.serializer(),
                AiChatRequestDto(messages = messages, context = context)
            )
            val response = httpClient.post(workerUrl) {
                contentType(ContentType.Application.Json)
                header("X-MessMate-Secret", appSecret)
                setBody(payload)
            }
            val rawBody = response.bodyAsText()
            if (response.status != HttpStatusCode.OK) {
                val parsedErr = runCatching {
                    json.parseToJsonElement(rawBody).jsonObject["text"]?.jsonPrimitive?.content
                }.getOrNull()
                error(parsedErr ?: "AI server error (${response.status.value})")
            }

            val root = json.parseToJsonElement(rawBody).jsonObject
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
