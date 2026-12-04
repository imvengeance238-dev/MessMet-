package com.messmate.ai.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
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
        val obj = json.parseToJsonElement(jsonPayload).jsonObject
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

    suspend fun joinMessByInviteCodeRpc(inviteCode: String): JsonObject {
        awaitAuthSession()
        val params = buildJsonObject { put("p_invite_code", inviteCode.trim().uppercase()) }
        val result: JsonElement = supabase.postgrest.rpc("join_mess_by_invite_code", params).decodeAs()
        return result.jsonObject
    }
}
