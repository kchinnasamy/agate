// Agate's on-device dictation: a small C interface over whisper.cpp, shared by Android (JNI)
// and iOS (Kotlin/Native cinterop) so both get the same tuning.
#ifndef AGATE_WHISPER_H
#define AGATE_WHISPER_H

#ifdef __cplusplus
extern "C" {
#endif

/** Opens a ggml model file; null when it can't be read. */
void *agate_whisper_load(const char *model_path);

/**
 * Transcribes 16 kHz mono PCM-16. `language` is an ISO 639-1 code, or "auto" for a multilingual
 * model to detect it. `threads` <= 0 picks a default. Returns UTF-8 text the caller releases with
 * agate_whisper_free_text, or null on failure; an aborted run returns "".
 */
char *agate_whisper_transcribe(void *model, const short *samples, int sample_count, const char *language, int threads, volatile int *abort_flag);

void agate_whisper_free_text(char *text);

void agate_whisper_free(void *model);

#ifdef __cplusplus
}
#endif

#endif
