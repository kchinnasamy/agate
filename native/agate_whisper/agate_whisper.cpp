// Adapted from wristotle_speech.cpp in the Wristotle companion (AGPL-3.0-only, same author):
// the silence trim, the audio-window tiers and the thread cap, behind a plain C interface.
#include "agate_whisper.h"

#include <cmath>
#include <cstdlib>
#include <cstring>
#include <string>
#include <vector>

#include "whisper.h"

#if defined(__ANDROID__)
#include <android/log.h>
#include <sched.h>
#define AGATE_LOG(...) __android_log_print(ANDROID_LOG_INFO, "AgateWhisper", __VA_ARGS__)
#else
#include <cstdio>
#define AGATE_LOG(...) (std::fprintf(stderr, "AgateWhisper: " __VA_ARGS__), std::fputc('\n', stderr))
#endif

namespace {

constexpr int SAMPLE_RATE = 16000;

// Watch dictation starts and ends with silence (the press before speaking, the wait for the
// watch's silence detector). The encoder runs over all of it, so trimming it saves work, most
// of all when it drops the audio into a smaller window below.
constexpr size_t FRAME_SAMPLES = 160;      // 10 ms
constexpr float RMS_THRESHOLD = 0.015f;    // about -36 dBFS, just above the mic noise floor
constexpr size_t PAD_FRAMES = 32;          // 320 ms kept either side, so no consonant is clipped
constexpr size_t MIN_RESULT_FRAMES = 50;   // never trim to under 500 ms
constexpr size_t SUSTAINED_FRAMES = 5;     // 50 ms of sound before it counts as speech, past the button click

struct Range { size_t start; size_t end; };

Range trim_silence(const float *pcm, size_t n) {
    const size_t frames = n / FRAME_SAMPLES;
    Range whole{0, n};
    if (frames < MIN_RESULT_FRAMES) return whole;
    std::vector<bool> loud(frames, false);
    for (size_t f = 0; f < frames; ++f) {
        double sum = 0.0;
        const float *base = pcm + f * FRAME_SAMPLES;
        for (size_t i = 0; i < FRAME_SAMPLES; ++i) sum += base[i] * base[i];
        loud[f] = std::sqrt(static_cast<float>(sum / FRAME_SAMPLES)) >= RMS_THRESHOLD;
    }
    size_t first = frames;
    for (size_t f = 0, run = 0; f < frames; ++f) {
        run = loud[f] ? run + 1 : 0;
        if (run >= SUSTAINED_FRAMES) { first = f + 1 - SUSTAINED_FRAMES; break; }
    }
    if (first >= frames) return whole;
    size_t last = first;
    for (size_t f = frames, run = 0; f-- > 0;) {
        run = loud[f] ? run + 1 : 0;
        if (run >= SUSTAINED_FRAMES) { last = f + SUSTAINED_FRAMES - 1; break; }
    }
    const size_t start = first > PAD_FRAMES ? first - PAD_FRAMES : 0;
    const size_t end = std::min(last + 1 + PAD_FRAMES, frames);
    if (end - start < MIN_RESULT_FRAMES || start + (frames - end) < 20) return whole;
    return Range{start * FRAME_SAMPLES, end * FRAME_SAMPLES};
}

// Whisper attends over 30 s (1500 frames of 20 ms) however short the audio. Tiny, base and small
// models tolerate a smaller window, which cuts the cost of short dictation several times over;
// medium and larger need the full one.
int audio_window(whisper_context *ctx, float seconds) {
    if (whisper_model_n_audio_state(ctx) > 768) return 0;
    if (seconds <= 5.0f) return 256;
    if (seconds <= 10.0f) return 512;
    if (seconds <= 15.0f) return 768;
    if (seconds <= 20.0f) return 1024;
    return 0;
}

// Android can confine a background process to fewer CPUs than the phone has; more workers
// than that contend instead of helping.
int usable_threads(int wanted) {
#if defined(__ANDROID__)
    cpu_set_t allowed;
    CPU_ZERO(&allowed);
    if (sched_getaffinity(0, sizeof(allowed), &allowed) == 0) {
        const int usable = CPU_COUNT(&allowed);
        if (usable > 0 && usable < wanted) return usable;
    }
#endif
    return wanted;
}

bool should_abort(void *data) {
    auto *flag = static_cast<volatile int *>(data);
    return flag != nullptr && *flag != 0;
}

}  // namespace

extern "C" void *agate_whisper_load(const char *model_path) {
    whisper_context_params params = whisper_context_default_params();
    params.use_gpu = false;
    whisper_context *ctx = whisper_init_from_file_with_params(model_path, params);
    AGATE_LOG("load: %s", ctx != nullptr ? "ok" : "failed");
    return ctx;
}

extern "C" char *agate_whisper_transcribe(void *model, const short *samples, int sample_count, const char *language, int threads, volatile int *abort_flag) {
    auto *ctx = static_cast<whisper_context *>(model);
    if (ctx == nullptr || samples == nullptr || sample_count <= 0) return nullptr;

    std::vector<float> pcm(static_cast<size_t>(sample_count));
    for (int i = 0; i < sample_count; ++i) pcm[i] = static_cast<float>(samples[i]) / 32768.0f;
    const Range range = trim_silence(pcm.data(), pcm.size());
    const int n = static_cast<int>(range.end - range.start);

    // An English-only model can only be asked for English, whatever the caller wanted.
    const bool multilingual = whisper_is_multilingual(ctx) != 0;
    const std::string lang = (!multilingual || language == nullptr || language[0] == '\0') ? "en" : language;
    whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    params.print_progress = false;
    params.print_special = false;
    params.print_realtime = false;
    params.print_timestamps = false;
    params.translate = false;
    params.language = lang.c_str();
    params.detect_language = false;
    params.n_threads = usable_threads(threads > 0 ? threads : 4);
    // One dictation is one utterance: no carry-over, no splitting into segments.
    params.single_segment = true;
    params.no_context = true;
    params.audio_ctx = audio_window(ctx, static_cast<float>(n) / SAMPLE_RATE);
    if (abort_flag != nullptr) *abort_flag = 0;
    params.abort_callback = should_abort;
    params.abort_callback_user_data = const_cast<int *>(abort_flag);

    AGATE_LOG("transcribe: %d samples (%d after trim), lang=%s, threads=%d, window=%d", sample_count, n, lang.c_str(), params.n_threads, params.audio_ctx);
    if (whisper_full(ctx, params, pcm.data() + range.start, n) != 0) {
        if (abort_flag != nullptr && *abort_flag != 0) return strdup("");
        return nullptr;
    }
    std::string text;
    for (int i = 0, segments = whisper_full_n_segments(ctx); i < segments; ++i) {
        const char *segment = whisper_full_get_segment_text(ctx, i);
        if (segment != nullptr) text += segment;
    }
    return strdup(text.c_str());
}

extern "C" void agate_whisper_free_text(char *text) { std::free(text); }

extern "C" void agate_whisper_free(void *model) {
    if (model != nullptr) whisper_free(static_cast<whisper_context *>(model));
}
