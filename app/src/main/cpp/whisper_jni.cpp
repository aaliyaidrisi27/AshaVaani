// Stage 3b-1: minimal JNI bridge for whisper.cpp.
// Scope: load model from a file path, transcribe 16 kHz mono float PCM with a forced
// language, greedy decoding, configurable threads, an optional initial prompt, return text,
// free the model.
// No auto-detect, no translate, no timestamps.

#include <jni.h>
#include <android/log.h>

#include <string>

#include "whisper.h"

#define LOG_TAG "WhisperJni"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

constexpr int kMinThreads = 1;
constexpr int kMaxThreads = 8;

bool is_supported_language(const std::string & lang) {
    return lang == "mr" || lang == "hi" || lang == "en";
}

std::string to_string(JNIEnv * env, jstring value) {
    if (value == nullptr) {
        return {};
    }
    const char * chars = env->GetStringUTFChars(value, nullptr);
    if (chars == nullptr) {
        return {};
    }
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}

// Shared body of the 4-arg and 5-arg transcribe entry points. [prompt] may be null/empty.
jstring transcribe_impl(
        JNIEnv * env, jlong handle, jfloatArray pcm, jstring language, jint threads,
        jstring prompt) {
    auto * context = reinterpret_cast<whisper_context *>(handle);
    if (context == nullptr || pcm == nullptr) {
        LOGE("transcribe: missing context or PCM");
        return env->NewStringUTF("");
    }

    const std::string lang = to_string(env, language);
    if (!is_supported_language(lang)) {
        LOGE("transcribe: unsupported language '%s' (expected mr/hi/en)", lang.c_str());
        return env->NewStringUTF("");
    }

    // Kept alive for the whole whisper_full call: params.initial_prompt borrows this buffer.
    const std::string promptText = to_string(env, prompt);

    jfloat * samples = env->GetFloatArrayElements(pcm, nullptr);
    if (samples == nullptr) {
        LOGE("transcribe: GetFloatArrayElements failed");
        return env->NewStringUTF("");
    }
    const jsize sampleCount = env->GetArrayLength(pcm);

    whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    params.strategy = WHISPER_SAMPLING_GREEDY;
    params.n_threads = threads < kMinThreads ? kMinThreads
                     : (threads > kMaxThreads ? kMaxThreads : threads);
    params.translate = false;
    params.detect_language = false;
    params.language = lang.c_str();
    if (!promptText.empty()) {
        params.initial_prompt = promptText.c_str();
    }
    params.no_context = true;
    params.no_timestamps = true;
    params.print_special = false;
    params.print_progress = false;
    params.print_realtime = false;
    params.print_timestamps = false;
    params.token_timestamps = false;
    params.temperature = 0.0f;
    params.temperature_inc = 0.0f;  // pure greedy, no sampling fallback
    params.greedy.best_of = 1;
    params.single_segment = false;
    params.suppress_blank = true;

    LOGI("transcribe: %d samples, lang=%s, threads=%d, prompt=%s", sampleCount, lang.c_str(),
         params.n_threads, promptText.empty() ? "(none)" : promptText.c_str());
    const int result = whisper_full(context, params, samples, sampleCount);
    env->ReleaseFloatArrayElements(pcm, samples, JNI_ABORT);

    if (result != 0) {
        LOGE("transcribe: whisper_full failed (%d)", result);
        return env->NewStringUTF("");
    }

    std::string text;
    const int segmentCount = whisper_full_n_segments(context);
    for (int i = 0; i < segmentCount; ++i) {
        const char * segment = whisper_full_get_segment_text(context, i);
        if (segment != nullptr) {
            text += segment;
        }
    }

    LOGI("transcribe: %d segments, %zu bytes of text", segmentCount, text.size());
    return env->NewStringUTF(text.c_str());
}

}  // namespace

extern "C" JNIEXPORT jlong JNICALL
Java_com_example_ashavaani_speech_whisper_WhisperJni_loadModel(
        JNIEnv * env, jobject /* thiz */, jstring modelPath) {
    const std::string path = to_string(env, modelPath);
    if (path.empty()) {
        LOGE("loadModel: empty model path");
        return 0;
    }

    whisper_context_params contextParams = whisper_context_default_params();
    contextParams.use_gpu = false;

    LOGI("loadModel: %s", path.c_str());
    whisper_context * context = whisper_init_from_file_with_params(path.c_str(), contextParams);
    if (context == nullptr) {
        LOGE("loadModel: whisper_init_from_file_with_params failed");
        return 0;
    }
    return reinterpret_cast<jlong>(context);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_ashavaani_speech_whisper_WhisperJni_transcribe(
        JNIEnv * env, jobject /* thiz */, jlong handle, jfloatArray pcm,
        jstring language, jint threads) {
    return transcribe_impl(env, handle, pcm, language, threads, nullptr);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_ashavaani_speech_whisper_WhisperJni_transcribeWithPrompt(
        JNIEnv * env, jobject /* thiz */, jlong handle, jfloatArray pcm,
        jstring language, jint threads, jstring prompt) {
    return transcribe_impl(env, handle, pcm, language, threads, prompt);
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_ashavaani_speech_whisper_WhisperJni_freeModel(
        JNIEnv * /* env */, jobject /* thiz */, jlong handle) {
    auto * context = reinterpret_cast<whisper_context *>(handle);
    if (context != nullptr) {
        whisper_free(context);
    }
}
