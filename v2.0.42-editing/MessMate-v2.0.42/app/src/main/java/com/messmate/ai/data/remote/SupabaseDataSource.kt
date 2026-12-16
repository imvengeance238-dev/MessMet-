package com.messmate.ai.data.remote

import com.messmate.ai.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

object SupabaseTables {
    const val USERS = "users"
    const val MESSES = "messes"
    const val MEMBERS = "members"
    const val ATTENDANCE = "attendance"
    const val MEAL_REQUESTS = "meal_requests"
    const val MARKET_PURCHASES = "market_purchases"
    const val GAS_CONFIGS = "gas_configs"
    const val RENT_CONFIGS = "rent_configs"
    const val EXPENSES = "expenses"
    const val PAYMENTS = "payments"
    const val MONTHLY_BILLS = "monthly_bills"
    const val MONTHLY_SNAPSHOTS = "monthly_snapshots"
    const val CONVERSATIONS = "conversations"
    const val MESSAGES = "messages"
    const val AUDIT_LOGS = "audit_logs"
}

@Singleton
class SupabaseDataSource @Inject constructor(
    private val supabase: SupabaseClient
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun awaitAuthSession(): Boolean {
        runCatching { supabase.auth.awaitInitialization() }
        return supabase.auth.currentSessionOrNull() != null
    }

    suspend fun upsertJson(table: String, jsonPayload: String) {
        awaitAuthSession()
        val rawObj = json.parseToJsonElement(jsonPayload).jsonObject
        val obj = if (table == SupabaseTables.MARKET_PURCHASES) {
            val paid = rawObj["paid_by_uid"]?.jsonPrimitive?.contentOrNull
            if (paid.isNullOrBlank() || paid == "MESS_FUND") {
                JsonObject(rawObj.toMutableMap().apply { put("paid_by_uid", JsonNull) })
            } else rawObj
        } else rawObj
        supabase.postgrest[table].upsert(obj)
    }

    suspend fun deleteById(table: String, idColumn: String = "id", idValue: String) {
        awaitAuthSession()
        supabase.postgrest[table].delete {
            filter { eq(idColumn, idValue) }
        }
    }

    suspend fun getByColumn(table: String, column: String, value: String): List<JsonObject> {
        awaitAuthSession()
        return supabase.postgrest[table]
            .select { filter { eq(column, value) } }
            .decodeList<JsonObject>()
    }

    suspend fun markThreadMessagesReadRemote(messId: String, conversationId: String, readerUid: String) {
        runCatching {
            awaitAuthSession()
            val rpcParams = buildJsonObject {
                put("p_mess_id", messId)
                put("p_conversation_id", conversationId)
            }
            val rpcOk = runCatching {
                supabase.postgrest.rpc("mark_thread_messages_read", rpcParams)
            }.isSuccess
            if (!rpcOk) {
                supabase.postgrest[SupabaseTables.MESSAGES].update({
                    set("is_read", true)
                }) {
                    filter {
                        eq("conversation_id", conversationId)
                        neq("sender_uid", readerUid)
                        eq("is_read", false)
                    }
                }
            }
        }
    }

    suspend fun registerFcmToken(uid: String, messId: String, token: String) {
        if (uid.isBlank() || messId.isBlank() || token.isBlank()) return
        runCatching {
            awaitAuthSession()
            val fcmEndpoint = "fcm:$token"
            val rpcParams = buildJsonObject {
                put("p_mess_id", messId)
                put("p_endpoint", fcmEndpoint)
                put("p_p256dh", "fcm")
                put("p_auth", "android")
            }
            val rpcOk = runCatching {
                supabase.postgrest.rpc("register_push_subscription", rpcParams)
            }.isSuccess
            if (!rpcOk) {
                val payload = buildJsonObject {
                    put("user_uid", uid)
                    put("mess_id", messId)
                    put("endpoint", fcmEndpoint)
                    put("p256dh", "fcm")
                    put("auth", "android")
                }
                supabase.postgrest["push_subscriptions"].upsert(payload)
            }
        }
    }

    suspend fun sendWebPush(recipientUid: String, messId: String, title: String, body: String) {
        if (recipientUid.isBlank() || messId.isBlank()) return
        runCatching {
            awaitAuthSession()
            val token = supabase.auth.currentAccessTokenOrNull() ?: return
            val payload = buildJsonObject {
                put("recipient_uid", recipientUid)
                put("mess_id", messId)
                put("title", title.take(180))
                put("body", body.take(900))
            }.toString()
            val url = URL("${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/send-push")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 5000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", BuildConfig.SUPABASE_ANON_KEY)
                setRequestProperty("Authorization", "Bearer $token")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            conn.responseCode
            conn.disconnect()
        }
    }

    suspend fun transferMessAdminRpc(messId: String, targetUid: String) {
        awaitAuthSession()
        val params = buildJsonObject {
            put("p_mess_id", messId)
            put("p_target_uid", targetUid)
        }
        supabase.postgrest.rpc("transfer_mess_admin", params)
    }

    suspend fun joinMessByInviteCodeRpc(inviteCode: String): JsonObject {
        awaitAuthSession()
        val params = buildJsonObject { put("p_invite_code", inviteCode.trim().uppercase()) }
        val result: JsonElement = supabase.postgrest.rpc("join_mess_by_invite_code", params).decodeAs()
        return result.jsonObject
    }
}
