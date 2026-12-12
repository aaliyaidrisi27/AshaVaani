package com.example.ashavaani.speech.whisper

import java.io.File
import java.security.MessageDigest

/**
 * One sideloaded ggml model the app accepts.
 *
 * [sizeBytes] and [sha256] are authoritative, taken from the Hugging Face LFS metadata of
 * `ggerganov/whisper.cpp` (the LFS oid is the SHA-256 of the file bytes):
 * - ggml-base-q5_1.bin: 59,707,625 bytes
 * - ggml-small-q5_1.bin: 190,085,487 bytes
 */
data class WhisperModelSpec(
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String
)

/** Supported sideloaded models. Never tiny; small is the default, base for low-spec devices. */
enum class WhisperModelKind(val spec: WhisperModelSpec) {
    BASE_Q5_1(
        WhisperModelSpec(
            fileName = "ggml-base-q5_1.bin",
            sizeBytes = 59_707_625L,
            sha256 = "422f1ae452ade6f30a004d7e5c6a43195e4433bc370bf23fac9cc591f01a8898"
        )
    ),
    SMALL_Q5_1(
        WhisperModelSpec(
            fileName = "ggml-small-q5_1.bin",
            sizeBytes = 190_085_487L,
            sha256 = "ae85e4a935d7a567bd102fe55afc16bb595bdb618e11b2fc7591bc08120411bb"
        )
    )
}

/** Result of checking one model file. [Ready] implies both size and SHA-256 match. */
sealed interface WhisperModelState {
    data object Missing : WhisperModelState
    data class Invalid(val reason: String) : WhisperModelState
    data class Ready(val kind: WhisperModelKind) : WhisperModelState
}

/**
 * Validates sideloaded ggml models in one configurable directory.
 *
 * Size is checked on every call (a `File.length()` stat is cheap). The SHA-256 is computed at
 * most once per (size, last-modified) pair and cached per model, so repeated loads do not re-hash
 * a 60-190 MB file. Pure JVM code, unit-testable with small fake files.
 */
class WhisperModelStore(
    private val directory: File,
    private val specs: Map<WhisperModelKind, WhisperModelSpec> =
        WhisperModelKind.entries.associateWith { it.spec },
    private val sha256: (File) -> String = Sha256::ofFile
) {

    private data class CachedResult(
        val sizeBytes: Long,
        val lastModified: Long,
        val state: WhisperModelState
    )

    private val cache = HashMap<WhisperModelKind, CachedResult>()

    fun fileFor(kind: WhisperModelKind): File = File(directory, specs.getValue(kind).fileName)

    /**
     * Cheap (one stat, no hashing) check used to pick a model on the UI thread. A true result only
     * means the file is present with the expected size; [state] still has to return
     * [WhisperModelState.Ready] before the model is loaded.
     */
    fun hasExpectedSize(kind: WhisperModelKind): Boolean {
        val file = fileFor(kind)
        return file.isFile && file.length() == specs.getValue(kind).sizeBytes
    }

    /** Missing -> Invalid(size/checksum/unreadable) -> Ready, in that order. */
    fun state(kind: WhisperModelKind): WhisperModelState {
        val spec = specs.getValue(kind)
        val file = File(directory, spec.fileName)
        if (!file.isFile) {
            synchronized(cache) { cache.remove(kind) }
            return WhisperModelState.Missing
        }

        val sizeBytes = file.length()
        val lastModified = file.lastModified()
        synchronized(cache) {
            cache[kind]?.let { cached ->
                if (cached.sizeBytes == sizeBytes && cached.lastModified == lastModified) {
                    return cached.state
                }
            }
        }

        val state = validate(file, spec, kind, sizeBytes)
        synchronized(cache) { cache[kind] = CachedResult(sizeBytes, lastModified, state) }
        return state
    }

    /** Drops all cached checksums (e.g. after copying a model into place). */
    fun clearCache() = synchronized(cache) { cache.clear() }

    private fun validate(
        file: File,
        spec: WhisperModelSpec,
        kind: WhisperModelKind,
        sizeBytes: Long
    ): WhisperModelState {
        if (sizeBytes != spec.sizeBytes) {
            return WhisperModelState.Invalid(
                "size is $sizeBytes B, expected ${spec.sizeBytes} B"
            )
        }
        val digest = runCatching { sha256(file) }.getOrElse { error ->
            return WhisperModelState.Invalid(
                "unreadable (${error.message ?: error.javaClass.simpleName})"
            )
        }
        return if (digest.equals(spec.sha256, ignoreCase = true)) {
            WhisperModelState.Ready(kind)
        } else {
            WhisperModelState.Invalid("SHA-256 mismatch")
        }
    }
}

/** SHA-256 of a file, hex encoded. Pure JVM so it can be unit-tested. */
object Sha256 {

    fun ofFile(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(BUFFER_BYTES)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHex()
    }

    private fun ByteArray.toHex(): String {
        val hex = CharArray(size * 2)
        val digits = "0123456789abcdef"
        forEachIndexed { index, byte ->
            val value = byte.toInt() and 0xFF
            hex[index * 2] = digits[value ushr 4]
            hex[index * 2 + 1] = digits[value and 0x0F]
        }
        return String(hex)
    }

    private const val BUFFER_BYTES = 64 * 1024
}
