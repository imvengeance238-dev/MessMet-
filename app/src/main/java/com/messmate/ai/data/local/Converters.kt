package com.messmate.ai.data.local

import androidx.room.TypeConverter
import org.json.JSONArray
import org.json.JSONObject

class Converters {

    @TypeConverter
    fun fromStringList(list: List<String>?): String {
        val arr = JSONArray()
        list?.forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        return List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
    }

    @TypeConverter
    fun fromDoubleMap(map: Map<String, Double>?): String {
        val obj = JSONObject()
        map?.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    @TypeConverter
    fun toDoubleMap(raw: String?): Map<String, Double> {
        if (raw.isNullOrBlank()) return emptyMap()
        val obj = JSONObject(raw)
        val result = mutableMapOf<String, Double>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            result[k] = obj.optDouble(k, 0.0)
        }
        return result
    }
}
