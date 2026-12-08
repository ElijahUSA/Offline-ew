package com.example.data.local

import android.content.Context
import com.example.data.model.BaseWork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class AssetWorksLoader(private val context: Context) {

    suspend fun loadBaseWorks(): List<BaseWork> = withContext(Dispatchers.IO) {
        val rawJson = context.assets.open("works.json").bufferedReader().use { it.readText() }
        parseBaseWorksJson(rawJson)
    }

    companion object {
        fun parseBaseWorksJson(rawJson: String): List<BaseWork> {
            val array = JSONArray(rawJson)
            val result = ArrayList<BaseWork>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result.add(
                    BaseWork(
                        id = obj.optString("id", ""),
                        referenceCode = obj.optString("reference_code", ""),
                        title = obj.optString("title", ""),
                        series = obj.optString("series", ""),
                        year = if (obj.isNull("year")) null else obj.optInt("year"),
                        medium = obj.optString("medium", ""),
                        dimensions = obj.optString("dimensions", ""),
                        price = if (obj.isNull("price")) null else obj.optDouble("price"),
                        catalogNumber = if (obj.isNull("catalog_number")) null else obj.optInt("catalog_number"),
                        description = obj.optString("description", ""),
                        photoAsset = obj.optString("photo_asset", ""),
                        sortOrder = obj.optInt("sort_order", i),
                    ),
                )
            }
            return result
        }
    }
}
