package com.example.ashavaani.speech

import com.example.ashavaani.speech.whisper.Sha256
import com.example.ashavaani.speech.whisper.WhisperModelKind
import com.example.ashavaani.speech.whisper.WhisperModelSpec
import com.example.ashavaani.speech.whisper.WhisperModelState
import com.example.ashavaani.speech.whisper.WhisperModelStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

/**
 * Stage 3b-2: size + SHA-256 validation and the checksum cache. Uses tiny fake model files, so
 * no device, no real ggml model and no network are needed.
 */
class WhisperModelStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val abc = "abc".toByteArray()
    private val abcSha256 = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    private val emptySha256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"

    private fun specFor(bytes: ByteArray) = WhisperModelSpec(
        fileName = "model.bin",
        sizeBytes = bytes.size.toLong(),
        sha256 = abcSha256
    )

    private fun store(
        spec: WhisperModelSpec,
        hasher: (File) -> String = Sha256::ofFile
    ) = WhisperModelStore(
        directory = tempFolder.root,
        specs = mapOf(WhisperModelKind.BASE_Q5_1 to spec),
        sha256 = hasher
    )

    private fun writeModel(bytes: ByteArray): File =
        File(tempFolder.root, "model.bin").apply { writeBytes(bytes) }

    @Test
    fun missingModelIsMissing() {
        val state = store(specFor(abc)).state(WhisperModelKind.BASE_Q5_1)

        assertEquals(WhisperModelState.Missing, state)
    }

    @Test
    fun wrongSizeIsInvalidWithoutHashing() {
        writeModel("abcd".toByteArray())
        var hashCalls = 0
        val state = store(specFor(abc)) {
            hashCalls++
            abcSha256
        }.state(WhisperModelKind.BASE_Q5_1)

        assertTrue(state is WhisperModelState.Invalid)
        assertTrue((state as WhisperModelState.Invalid).reason.contains("expected 3 B"))
        assertEquals(0, hashCalls)
    }

    @Test
    fun checksumMismatchIsInvalid() {
        writeModel("abd".toByteArray())
        val state = store(specFor(abc)).state(WhisperModelKind.BASE_Q5_1)

        assertTrue(state is WhisperModelState.Invalid)
        assertEquals("SHA-256 mismatch", (state as WhisperModelState.Invalid).reason)
    }

    @Test
    fun matchingSizeAndChecksumIsReady() {
        writeModel(abc)
        val state = store(specFor(abc)).state(WhisperModelKind.BASE_Q5_1)

        assertEquals(WhisperModelState.Ready(WhisperModelKind.BASE_Q5_1), state)
    }

    @Test
    fun unreadableFileIsInvalid() {
        writeModel(abc)
        val state = store(specFor(abc)) { throw IOException("boom") }
            .state(WhisperModelKind.BASE_Q5_1)

        assertTrue(state is WhisperModelState.Invalid)
        assertTrue((state as WhisperModelState.Invalid).reason.startsWith("unreadable"))
    }

    @Test
    fun sha256MatchesKnownVectors() {
        assertEquals(abcSha256, Sha256.ofFile(writeModel(abc)))
        assertEquals(emptySha256, Sha256.ofFile(File(tempFolder.root, "empty.bin").apply { writeBytes(ByteArray(0)) }))
    }

    @Test
    fun checksumIsCachedWhileSizeAndModifiedTimeAreUnchanged() {
        val file = writeModel(abc)
        file.setLastModified(FIXED_TIME)
        var hashCalls = 0
        val store = store(specFor(abc)) {
            hashCalls++
            abcSha256
        }

        repeat(3) {
            assertEquals(WhisperModelState.Ready(WhisperModelKind.BASE_Q5_1), store.state(WhisperModelKind.BASE_Q5_1))
        }

        assertEquals(1, hashCalls)
    }

    @Test
    fun cacheIsInvalidatedWhenLastModifiedChanges() {
        val file = writeModel(abc)
        file.setLastModified(FIXED_TIME)
        var hashCalls = 0
        var digest = abcSha256
        val store = store(specFor(abc)) {
            hashCalls++
            digest
        }

        assertEquals(WhisperModelState.Ready(WhisperModelKind.BASE_Q5_1), store.state(WhisperModelKind.BASE_Q5_1))

        // Same length, new bytes and a new timestamp: the checksum must be recomputed.
        file.writeText("abd")
        file.setLastModified(FIXED_TIME + 10_000)
        digest = "0000000000000000000000000000000000000000000000000000000000000000"
        val second = store.state(WhisperModelKind.BASE_Q5_1)

        assertEquals(2, hashCalls)
        assertTrue(second is WhisperModelState.Invalid)
    }

    @Test
    fun sizeIsCheckedOnEveryCallEvenWhenCacheIsWarm() {
        val file = writeModel(abc)
        file.setLastModified(FIXED_TIME)
        var hashCalls = 0
        val store = store(specFor(abc)) {
            hashCalls++
            abcSha256
        }

        store.state(WhisperModelKind.BASE_Q5_1)
        file.appendBytes("d".toByteArray())
        val state = store.state(WhisperModelKind.BASE_Q5_1)

        assertEquals(1, hashCalls)
        assertTrue(state is WhisperModelState.Invalid)
        assertTrue((state as WhisperModelState.Invalid).reason.contains("expected 3 B"))
    }

    @Test
    fun clearCacheForcesRehash() {
        val file = writeModel(abc)
        file.setLastModified(FIXED_TIME)
        var hashCalls = 0
        val store = store(specFor(abc)) {
            hashCalls++
            abcSha256
        }

        store.state(WhisperModelKind.BASE_Q5_1)
        store.clearCache()
        store.state(WhisperModelKind.BASE_Q5_1)

        assertEquals(2, hashCalls)
    }

    private companion object {
        const val FIXED_TIME = 1_600_000_000_000L
    }
}
