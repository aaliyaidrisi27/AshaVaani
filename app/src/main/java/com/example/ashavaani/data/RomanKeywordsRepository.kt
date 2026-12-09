package com.example.ashavaani.data

import android.content.Context
import com.example.ashavaani.domain.MiniJson

/**
 * Loads roman_keywords.json (bundled asset, copied from data/roman_keywords.json).
 * It only adds spelling variants for sign ids that already exist in danger_signs.json.
 * Levels and actions still come from danger_signs.json alone.
 */
class RomanKeywordsRepository(private val jsonLoader: () -> String) {

    val keywords: Map<String, Map<String, List<String>>> by lazy { parseRomanKeywords(jsonLoader()) }

    companion object {
        const val ASSET_NAME = "roman_keywords.json"

        fun fromAssets(context: Context): RomanKeywordsRepository = RomanKeywordsRepository {
            context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }
}

/**
 * Pure parser so the roman keyword variants can be loaded in JVM unit tests.
 * Expected shape: { "hi": { "<sign_id>": ["spelling", ...] }, "mr": { ... } }.
 */
fun parseRomanKeywords(json: String): Map<String, Map<String, List<String>>> {
    val root = MiniJson.parse(json) as? Map<*, *> ?: error("Roman keywords root must be an object")
    return root.mapNotNull { (rawLanguage, rawSigns) ->
        val language = rawLanguage as? String ?: return@mapNotNull null
        if (language.startsWith("_")) return@mapNotNull null
        val signs = rawSigns as? Map<*, *> ?: return@mapNotNull null
        val bySign = signs.mapNotNull { (rawId, rawKeywords) ->
            val id = rawId as? String ?: return@mapNotNull null
            if (id.startsWith("_")) return@mapNotNull null
            id to (rawKeywords as? List<*>).orEmpty().filterIsInstance<String>()
        }.toMap()
        language to bySign
    }.toMap()
}
