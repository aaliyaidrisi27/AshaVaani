package com.example.ashavaani.speech

/** Result of a runtime microphone permission check, mapped without Android types for tests. */
enum class MicPermissionState { NOT_ASKED, GRANTED, DENIED, PERMANENTLY_DENIED }

/**
 * `showRationale` is `shouldShowRequestPermissionRationale`. It is false both before the first
 * request and after a permanent denial, so a persisted "asked before" flag separates the two.
 */
fun micPermissionState(
    granted: Boolean,
    askedBefore: Boolean,
    showRationale: Boolean
): MicPermissionState = when {
    granted -> MicPermissionState.GRANTED
    !askedBefore -> MicPermissionState.NOT_ASKED
    showRationale -> MicPermissionState.DENIED
    else -> MicPermissionState.PERMANENTLY_DENIED
}
