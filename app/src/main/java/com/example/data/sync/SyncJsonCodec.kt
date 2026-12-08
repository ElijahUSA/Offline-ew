package com.example.data.sync

import com.example.data.local.WorkEntryEntity
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/**
 * 100% schema-compatible codec for the gallery site's Offline Kit `catalogue-entries.json`.
 */
object SyncJsonCodec {

    fun encodeEntries(entries: List<WorkEntryEntity>): String {
        val array = JSONArray()
        entries
            .filter { it.hasAnyField() }
            .sortedBy { it.referenceCode }
            .forEach { e ->
                val obj = JSONObject()
                obj.put("reference_code", e.referenceCode)
                e.title?.takeIf { it.isNotBlank() }?.let { obj.put("title", it) }
                e.year?.let { obj.put("year", it) }
                e.medium?.takeIf { it.isNotBlank() }?.let { obj.put("medium", it) }
                e.dimensions?.takeIf { it.isNotBlank() }?.let { obj.put("dimensions", it) }
                e.price?.let { obj.put("price", it) }
                e.catalogNumber?.let { obj.put("catalog_number", it) }
                e.description?.takeIf { it.isNotBlank() }?.let { obj.put("description", it) }
                array.put(obj)
            }
        return array.toString(2)
    }

    fun decodeIncomingEntries(rawJson: String): List<IncomingEntry> {
        val parsed = JSONTokener(rawJson.trim()).nextValue()
        val list = mutableListOf<JSONObject>()
        when (parsed) {
            is JSONArray -> {
                for (i in 0 until parsed.length()) {
                    parsed.optJSONObject(i)?.let(list::add)
                }
            }
            is JSONObject -> list.add(parsed)
            else -> throw IllegalArgumentException("Expected a JSON array or object")
        }

        return list.mapNotNull { obj ->
            val ref = obj.optNonBlankString("reference_code") ?: return@mapNotNull null
            val desc = obj.optNonBlankString("description") ?: obj.optNonBlankString("notes")
            IncomingEntry(
                referenceCode = ref,
                title = obj.optNonBlankString("title"),
                year = obj.optNullableInt("year"),
                medium = obj.optNonBlankString("medium"),
                dimensions = obj.optNonBlankString("dimensions"),
                price = obj.optNullableDouble("price"),
                catalogNumber = obj.optNullableInt("catalog_number"),
                description = desc,
            )
        }
    }

    private fun JSONObject.optNonBlankString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key)?.toString()?.trim()
        return raw?.takeIf { it.isNotEmpty() }
    }

    private fun JSONObject.optNullableInt(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        val value = opt(key)
        return when (value) {
            is Number -> value.toInt()
            is String -> value.trim().toDoubleOrNull()?.toInt()
            else -> null
        }
    }

    private fun JSONObject.optNullableDouble(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val value = opt(key)
        return when (value) {
            is Number -> value.toDouble()
            is String -> value.trim().toDoubleOrNull()
            else -> null
        }
    }
}

data class IncomingEntry(
    val referenceCode: String,
    val title: String?,
    val year: Int?,
    val medium: String?,
    val dimensions: String?,
    val price: Double?,
    val catalogNumber: Int?,
    val description: String?,
)
