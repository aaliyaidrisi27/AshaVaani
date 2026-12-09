package com.example.ashavaani

import java.io.File

/**
 * Locates files in the repo. Android unit tests run with the module directory
 * (app/) as the working directory, so walk up until the requested path exists.
 */
internal fun repoFile(relativePath: String): File {
    var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
    while (dir != null) {
        val candidate = File(dir, relativePath)
        if (candidate.isFile) return candidate
        dir = dir.parentFile
    }
    error("Cannot find '$relativePath' starting from ${System.getProperty("user.dir")}")
}

internal fun rulesJson(): String = repoFile("app/src/main/assets/danger_signs.json").readText(Charsets.UTF_8)

internal fun romanKeywordsJson(): String =
    repoFile("app/src/main/assets/roman_keywords.json").readText(Charsets.UTF_8)
