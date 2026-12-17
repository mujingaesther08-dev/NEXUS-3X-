#include <jni.h>
#include <dlfcn.h>
#include <algorithm>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <deque>
#include <mutex>
#include <string>
#include <unordered_map>
#include <vector>

namespace {
std::mutex core_mutex;
std::mutex data_mutex;
void* core_handle = nullptr;
using VoidFn = void (*)();
struct RetroGameInfo { const char* path; const void* data; std::size_t size; const char* meta; };
using LoadGameFn = bool (*)(const RetroGameInfo*);
using UnloadGameFn = void (*)();
using SetEnvironmentFn = void (*)(bool (*)(unsigned, void*));
using SetVideoFn = void (*)(void (*)(const void*, unsigned, unsigned, std::size_t));
using SetAudioFn = void (*)(void (*)(std::int16_t, std::int16_t));
using SetAudioBatchFn = void (*)(std::size_t (*)(const std::int16_t*, std::size_t));
using SetInputPollFn = void (*)(void (*)());
using SetInputStateFn = void (*)(std::int16_t (*)(unsigned, unsigned, unsigned, unsigned));

VoidFn core_init = nullptr;
VoidFn core_deinit = nullptr;
VoidFn core_run = nullptr;
LoadGameFn core_load_game = nullptr;
UnloadGameFn core_unload_game = nullptr;
SetEnvironmentFn core_set_environment = nullptr;
SetVideoFn core_set_video = nullptr;
SetAudioFn core_set_audio = nullptr;
SetAudioBatchFn core_set_audio_batch = nullptr;
SetInputPollFn core_set_input_poll = nullptr;
SetInputStateFn core_set_input_state = nullptr;
bool initialized = false;
bool game_loaded = false;

constexpr unsigned kEnvironmentGetCanDupe = 3;
constexpr unsigned kEnvironmentSetPixelFormat = 10;
constexpr unsigned kPixelFormatXrgb8888 = 1;
constexpr std::size_t kMaxVideoPixels = 1920U * 1080U;
constexpr std::size_t kMaxAudioFrames = 32768U;

std::vector<std::uint32_t> video_pixels;
unsigned video_width = 0;
unsigned video_height = 0;
std::deque<std::int16_t> audio_samples;
std::unordered_map<std::uint64_t, std::int16_t> input_states;

std::uint64_t input_key(unsigned port, unsigned device, unsigned index, unsigned id) {
    return (static_cast<std::uint64_t>(port & 0xffU) << 24U) |
           (static_cast<std::uint64_t>(device & 0xffU) << 16U) |
           (static_cast<std::uint64_t>(index & 0xffU) << 8U) |
           static_cast<std::uint64_t>(id & 0xffU);
}

bool environment_callback(unsigned command, void* data) {
    if (data == nullptr) return false;
    if (command == kEnvironmentGetCanDupe) {
        *static_cast<bool*>(data) = true;
        return true;
    }
    if (command == kEnvironmentSetPixelFormat) {
        return *static_cast<unsigned*>(data) == kPixelFormatXrgb8888;
    }
    return false;
}

void video_callback(const void* data, unsigned width, unsigned height, std::size_t pitch) {
    if (data == nullptr || width == 0U || height == 0U ||
        static_cast<std::size_t>(width) > kMaxVideoPixels / height ||
        pitch < static_cast<std::size_t>(width) * sizeof(std::uint32_t)) return;

    std::vector<std::uint32_t> frame(static_cast<std::size_t>(width) * height);
    const auto* bytes = static_cast<const std::uint8_t*>(data);
    for (unsigned y = 0; y < height; ++y) {
        std::memcpy(frame.data() + static_cast<std::size_t>(y) * width,
                    bytes + static_cast<std::size_t>(y) * pitch,
                    static_cast<std::size_t>(width) * sizeof(std::uint32_t));
    }
    std::lock_guard<std::mutex> lock(data_mutex);
    video_pixels.swap(frame);
    video_width = width;
    video_height = height;
}

std::size_t audio_batch_callback(const std::int16_t* data, std::size_t frames) {
    if (data == nullptr || frames == 0U) return 0U;
    std::lock_guard<std::mutex> lock(data_mutex);
    const std::size_t max_samples = kMaxAudioFrames * 2U;
    const std::size_t incoming = std::min(frames, kMaxAudioFrames) * 2U;
    while (audio_samples.size() + incoming > max_samples) {
        audio_samples.pop_front();
        if (!audio_samples.empty()) audio_samples.pop_front();
    }
    for (std::size_t i = 0; i < incoming; ++i) audio_samples.push_back(data[i]);
    return incoming / 2U;
}

void audio_sample_callback(std::int16_t left, std::int16_t right) {
    const std::int16_t sample[2] = {left, right};
    (void)audio_batch_callback(sample, 1U);
}

void input_poll_callback() {}

std::int16_t input_state_callback(unsigned port, unsigned device, unsigned index, unsigned id) {
    std::lock_guard<std::mutex> lock(data_mutex);
    const auto found = input_states.find(input_key(port, device, index, id));
    return found == input_states.end() ? 0 : found->second;
}

void clear_symbols() {
    core_init = nullptr;
    core_deinit = nullptr;
    core_run = nullptr;
    core_load_game = nullptr;
    core_unload_game = nullptr;
    core_set_environment = nullptr;
    core_set_video = nullptr;
    core_set_audio = nullptr;
    core_set_audio_batch = nullptr;
    core_set_input_poll = nullptr;
    core_set_input_state = nullptr;
    initialized = false;
    game_loaded = false;
}

void clear_media_state() {
    std::lock_guard<std::mutex> lock(data_mutex);
    video_pixels.clear();
    video_width = 0;
    video_height = 0;
    audio_samples.clear();
    input_states.clear();
}

void throw_illegal_state(JNIEnv* env, const char* message) {
    jclass exception = env->FindClass("java/lang/IllegalStateException");
    if (exception != nullptr) env->ThrowNew(exception, message);
}
}  // namespace

extern "C" JNIEXPORT jint JNICALL
Java_com_mutanda_nexus3x_core_LibretroNativeBridge_nativeLoadCore(
    JNIEnv* env, jobject /* thiz */, jstring path) {
    if (path == nullptr) {
        throw_illegal_state(env, "Le chemin du cœur Libretro est absent.");
        return 0;
    }
    const char* raw_path = env->GetStringUTFChars(path, nullptr);
    if (raw_path == nullptr) return 0;
    std::string library_path(raw_path);
    env->ReleaseStringUTFChars(path, raw_path);

    std::lock_guard<std::mutex> lock(core_mutex);
    if (core_handle != nullptr) {
        throw_illegal_state(env, "Un cœur Libretro est déjà chargé.");
        return 0;
    }
    void* handle = dlopen(library_path.c_str(), RTLD_NOW | RTLD_LOCAL);
    if (handle == nullptr) {
        const char* error = dlerror();
        throw_illegal_state(env, error == nullptr ? "Impossible de charger le cœur natif." : error);
        return 0;
    }

    auto version = reinterpret_cast<unsigned (*)()>(dlsym(handle, "retro_api_version"));
    auto init = reinterpret_cast<VoidFn>(dlsym(handle, "retro_init"));
    auto deinit = reinterpret_cast<VoidFn>(dlsym(handle, "retro_deinit"));
    auto run = reinterpret_cast<VoidFn>(dlsym(handle, "retro_run"));
    auto load_game = reinterpret_cast<LoadGameFn>(dlsym(handle, "retro_load_game"));
    auto unload_game = reinterpret_cast<UnloadGameFn>(dlsym(handle, "retro_unload_game"));
    auto register_environment = reinterpret_cast<SetEnvironmentFn>(dlsym(handle, "retro_set_environment"));
    auto register_video = reinterpret_cast<SetVideoFn>(dlsym(handle, "retro_set_video_refresh"));
    auto register_audio = reinterpret_cast<SetAudioFn>(dlsym(handle, "retro_set_audio_sample"));
    auto register_audio_batch = reinterpret_cast<SetAudioBatchFn>(dlsym(handle, "retro_set_audio_sample_batch"));
    auto register_input_poll = reinterpret_cast<SetInputPollFn>(dlsym(handle, "retro_set_input_poll"));
    auto register_input_state = reinterpret_cast<SetInputStateFn>(dlsym(handle, "retro_set_input_state"));

    if (version == nullptr || init == nullptr || deinit == nullptr || run == nullptr ||\n        load_game == nullptr || unload_game == nullptr ||
        register_environment == nullptr || register_video == nullptr ||
        register_audio == nullptr || register_audio_batch == nullptr ||
        register_input_poll == nullptr || register_input_state == nullptr) {
        dlclose(handle);
        throw_illegal_state(env, "Le cœur ne fournit pas tous les points d'entrée Libretro requis.");
        return 0;
    }
    if (version() != 1U) {
        dlclose(handle);
        throw_illegal_state(env, "Version de l'API Libretro non prise en charge.");
        return 0;
    }

    core_handle = handle;
    core_init = init;
    core_deinit = deinit;
    core_run = run;
    core_load_game = load_game;
    core_unload_game = unload_game;
    core_set_environment = register_environment;
    core_set_video = register_video;
    core_set_audio = register_audio;
    core_set_audio_batch = register_audio_batch;
    core_set_input_poll = register_input_poll;
    core_set_input_state = register_input_state;
    return 1;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_mutanda_nexus3x_core_LibretroNativeBridge_nativeInitialize(
    JNIEnv* env, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(core_mutex);
    if (core_handle == nullptr || core_init == nullptr) {
        throw_illegal_state(env, "Aucun cœur Libretro n'est chargé.");
        return JNI_FALSE;
    }
    if (initialized) return JNI_TRUE;
    core_set_environment(environment_callback);
    core_set_video(video_callback);
    core_set_audio(audio_sample_callback);
    core_set_audio_batch(audio_batch_callback);
    core_set_input_poll(input_poll_callback);
    core_set_input_state(input_state_callback);
    core_init();
    initialized = true;
    return JNI_TRUE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_mutanda_nexus3x_core_LibretroNativeBridge_nativeLoadGame(
    JNIEnv* env, jobject /* thiz */, jstring path) {
    if (path == nullptr) {
        throw_illegal_state(env, "Le chemin du jeu est absent.");
        return JNI_FALSE;
    }
    const char* raw_path = env->GetStringUTFChars(path, nullptr);
    if (raw_path == nullptr) return JNI_FALSE;
    const std::string game_path(raw_path);
    env->ReleaseStringUTFChars(path, raw_path);

    std::lock_guard<std::mutex> lock(core_mutex);
    if (core_handle == nullptr || !initialized || core_load_game == nullptr) {
        throw_illegal_state(env, "Initialise d'abord un cœur Libretro.");
        return JNI_FALSE;
    }
    if (game_loaded) {
        throw_illegal_state(env, "Un jeu Libretro est déjà chargé.");
        return JNI_FALSE;
    }
    RetroGameInfo info{game_path.c_str(), nullptr, 0U, nullptr};
    if (!core_load_game(&info)) return JNI_FALSE;
    game_loaded = true;
    clear_media_state();
    return JNI_TRUE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_mutanda_nexus3x_core_LibretroNativeBridge_nativeRunFrame(
    JNIEnv* env, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(core_mutex);
    if (!initialized || !game_loaded || core_handle == nullptr || core_run == nullptr) {
        throw_illegal_state(env, "Aucun jeu Libretro n'est prêt à être exécuté.");
        return JNI_FALSE;
    }
    // À appeler depuis un thread de travail : retro_run peut bloquer pendant une frame.
    core_run();
    return JNI_TRUE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_mutanda_nexus3x_core_LibretroNativeBridge_nativeUnloadGame(
    JNIEnv* /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(core_mutex);
    if (!game_loaded) return JNI_TRUE;
    if (core_unload_game != nullptr) core_unload_game();
    game_loaded = false;
    clear_media_state();
    return JNI_TRUE;
}

extern "C" JNIEXPORT jintArray JNICALL
Java_com_mutanda_nexus3x_core_LibretroNativeBridge_nativeGetVideoFrame(
    JNIEnv* env, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(data_mutex);
    if (video_pixels.empty()) return env->NewIntArray(0);
    const jsize count = static_cast<jsize>(video_pixels.size() + 2U);
    jintArray result = env->NewIntArray(count);
    if (result == nullptr) return nullptr;
    std::vector<jint> packed(video_pixels.size() + 2U);
    packed[0] = static_cast<jint>(video_width);
    packed[1] = static_cast<jint>(video_height);
    for (std::size_t i = 0; i < video_pixels.size(); ++i) {
        packed[i + 2U] = static_cast<jint>(video_pixels[i]);
    }
    env->SetIntArrayRegion(result, 0, count, packed.data());
    return result;
}

extern "C" JNIEXPORT jshortArray JNICALL
Java_com_mutanda_nexus3x_core_LibretroNativeBridge_nativeReadAudioSamples(
    JNIEnv* env, jobject /* thiz */, jint max_frames) {
    const jint safe_frames = std::clamp(max_frames, 0, 8192);
    std::lock_guard<std::mutex> lock(data_mutex);
    const std::size_t count = std::min(audio_samples.size(),
                                       static_cast<std::size_t>(safe_frames) * 2U);
    jshortArray result = env->NewShortArray(static_cast<jsize>(count));
    if (result == nullptr || count == 0U) return result;
    std::vector<jshort> samples;
    samples.reserve(count);
    for (std::size_t i = 0; i < count; ++i) {
        samples.push_back(audio_samples.front());
        audio_samples.pop_front();
    }
    env->SetShortArrayRegion(result, 0, static_cast<jsize>(count), samples.data());
    return result;
}

extern "C" JNIEXPORT void JNICALL
Java_com_mutanda_nexus3x_core_LibretroNativeBridge_nativeSetInputState(
    JNIEnv* /* env */, jobject /* thiz */, jint port, jint device, jint index, jint id, jint value) {
    if (port < 0 || device < 0 || index < 0 || id < 0) return;
    std::lock_guard<std::mutex> lock(data_mutex);
    input_states[input_key(static_cast<unsigned>(port), static_cast<unsigned>(device),
                           static_cast<unsigned>(index), static_cast<unsigned>(id))] =
        static_cast<std::int16_t>(std::clamp(value, -32768, 32767));
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_mutanda_nexus3x_core_LibretroNativeBridge_nativeClose(
    JNIEnv* /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(core_mutex);
    if (core_handle == nullptr) return JNI_TRUE;
    if (game_loaded && core_unload_game != nullptr) core_unload_game();\n    game_loaded = false;\n    if (initialized && core_deinit != nullptr) core_deinit();
    dlclose(core_handle);
    core_handle = nullptr;
    clear_symbols();
    clear_media_state();
    return JNI_TRUE;
}
