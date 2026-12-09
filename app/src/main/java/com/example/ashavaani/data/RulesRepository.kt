package com.example.ashavaani.data

import android.content.Context
import com.example.ashavaani.domain.CombinationRule
import com.example.ashavaani.domain.MiniJson
import com.example.ashavaani.domain.RiskLevel
import com.example.ashavaani.domain.RulesConfig
import com.example.ashavaani.domain.Symptom

/**
 * Loads danger_signs.json (bundled asset, copied from data/danger_signs.json).
 * The JSON is the single source of medical rules; this file does not add any.
 */
class RulesRepository(private val jsonLoader: () -> String) {

    val rules: RulesConfig by lazy { parseRules(jsonLoader()) }

    companion object {
        const val ASSET_NAME = "danger_signs.json"

        fun fromAssets(context: Context): RulesRepository = RulesRepository {
            context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }
}

/** Pure parser so the rules can be loaded in JVM unit tests without Android. */
fun parseRules(json: String): RulesConfig {
    val root = MiniJson.parse(json) as? Map<*, *> ?: error("Rules JSON root must be an object")

    val signs = (root["signs"] as? List<*>).orEmpty().map { raw ->
        val obj = raw as? Map<*, *> ?: error("Sign must be an object")
        val id = obj["id"] as? String ?: error("Sign id missing")
        val level = parseLevel(obj["level"] as? String ?: error("Level missing for $id"))
        val actionKey = obj["actionKey"] as? String
        val keywords = (obj["keywords"] as? Map<*, *>).orEmpty().map { (lang, values) ->
            (lang as? String ?: error("Keyword language missing for $id")) to
                (values as? List<*>).orEmpty().filterIsInstance<String>()
        }.toMap()
        Symptom(id = id, level = level, actionKey = actionKey, keywords = keywords)
    }

    require(signs.distinctBy { it.id }.size == signs.size) { "Duplicate sign ids in rules JSON" }

    val combinations = (root["combination_rules"] as? List<*>).orEmpty().map { raw ->
        val obj = raw as? Map<*, *> ?: error("Combination rule must be an object")
        val ifAll = (obj["ifAll"] as? List<*>).orEmpty().filterIsInstance<String>()
        require(ifAll.isNotEmpty()) { "Combination rule without ifAll" }
        CombinationRule(
            ifAll = ifAll,
            level = parseLevel(obj["level"] as? String ?: error("Combination level missing")),
            actionKey = obj["actionKey"] as? String
        )
    }

    val levels = (root["levels"] as? List<*>).orEmpty().filterIsInstance<String>().map(::parseLevel)
    val defaults = (root["defaults"] as? Map<*, *>).orEmpty()
        .mapNotNull { (k, v) -> (k as? String)?.let { key -> key to (v as? String ?: "") } }
        .toMap()

    return RulesConfig(
        signs = signs,
        combinationRules = combinations,
        levels = levels,
        defaults = defaults
    )
}

private fun parseLevel(raw: String): RiskLevel =
    RiskLevel.entries.firstOrNull { it.name == raw } ?: error("Unknown risk level '$raw'")
