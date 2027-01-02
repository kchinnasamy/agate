// JNI for AndroidWhisperEngine: a thin shim over agate_whisper.h.
#include <jni.h>
#include <atomic>
#include "agate_whisper.h"

namespace {
volatile int g_abort = 0;
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_lazydevs_agate_whisper_AndroidWhisperEngine_nativeLoad(JNIEnv *env, jobject, jstring jpath) {
    const char *path = env->GetStringUTFChars(jpath, nullptr);
    if (path == nullptr) return 0;
    void *model = agate_whisper_load(path);
    env->ReleaseStringUTFChars(jpath, path);
    return reinterpret_cast<jlong>(model);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_lazydevs_agate_whisper_AndroidWhisperEngine_nativeTranscribe(JNIEnv *env, jobject, jlong handle, jshortArray jsamples, jstring jlang, jint threads) {
    const jsize n = env->GetArrayLength(jsamples);
    jshort *samples = env->GetShortArrayElements(jsamples, nullptr);
    if (samples == nullptr) return nullptr;
    const char *lang = env->GetStringUTFChars(jlang, nullptr);
    char *text = agate_whisper_transcribe(reinterpret_cast<void *>(handle), samples, n, lang, threads, &g_abort);
    env->ReleaseStringUTFChars(jlang, lang);
    env->ReleaseShortArrayElements(jsamples, samples, JNI_ABORT);
    if (text == nullptr) return nullptr;
    jstring result = env->NewStringUTF(text);
    agate_whisper_free_text(text);
    return result;
}

extern "C" JNIEXPORT void JNICALL
Java_com_lazydevs_agate_whisper_AndroidWhisperEngine_nativeAbort(JNIEnv *, jobject) { g_abort = 1; }

extern "C" JNIEXPORT void JNICALL
Java_com_lazydevs_agate_whisper_AndroidWhisperEngine_nativeFree(JNIEnv *, jobject, jlong handle) {
    agate_whisper_free(reinterpret_cast<void *>(handle));
}
