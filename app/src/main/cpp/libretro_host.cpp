#include <jni.h>
#include <dlfcn.h>
#include <mutex>
#include <string>
#include <cstddef>
#include <cstdint>

namespace {
std::mutex core_mutex;
void* core_handle = nullptr;
using ApiVersionFn = unsigned (*)();
using VoidFn = void (*)();
using EnvironmentFn = bool (*)(unsigned, void*);
using VideoRefreshFn = void (*)(const void*, unsigned, unsigned, std::size_t);
using AudioSampleFn = void (*)(std::int16_t, std::int16_t);
using AudioBatchFn = std::size_t (*)(const std::int16_t*, std::size_t);
using InputPollFn = void (*)();
using InputStateFn = std::int16_t (*)(unsigned, unsigned, unsigned, unsigned);

ApiVersionFn api_version = nullptr;
VoidFn core_init = nullptr;
VoidFn core_deinit = nullptr;
EnvironmentFn set_environment = nullptr;
using SetEnvironmentFn = void (*)(EnvironmentFn);
using SetVideoFn = void (*)(VideoRefreshFn);
using SetAudioFn = void (*)(AudioSampleFn);
using SetAudioBatchFn = void (*)(AudioBatchFn);
using SetInputPollFn = void (*)(InputPollFn);
using SetInputStateFn = void (*)(InputStateFn);
SetEnvironmentFn core_set_environment = nullptr;
SetVideoFn core_set_video = nullptr;
SetAudioFn core_set_audio = nullptr;
SetAudioBatchFn core_set_audio_batch = nullptr;
SetInputPollFn core_set_input_poll = nullptr;
SetInputStateFn core_set_input_state = nullptr;
bool initialized = false;

// Libretro environment commands from the public Libretro API.
constexpr unsigned kEnvironmentGetCanDupe = 3;
constexpr unsigned kEnvironmentSetPixelFormat = 10;
constexpr unsigned kPixelFormat0Rgb1555 = 0;
constexpr unsigned kPixelFormatXrgb8888 = 1;
constexpr unsigned kPixelFormatRgb565 = 2;

bool environment_callback(unsigned command, void* data) {
    if (data == nullptr) return false;
    if (command == kEnvironmentGetCanDupe) {
        *static_cast<bool*>(data) = true;
        return true;
    }
    if (command == kEnvironmentSetPixelFormat) {
        const auto format = *static_cast<unsigned*>(data);
        return format == kPixelFormat0Rgb1555 ||
               format == kPixelFormatXrgb8888 ||
               format == kPixelFormatRgb565;
    }
    // No filesystem paths, logging interface, hardware rendering, or other
    // environment capabilities are advertised until implemented by the host.
    return false;
}

void video_callback(const void*, unsigned, unsigned, std::size_t) {}
void audio_sample_callback(std::int16_t, std::int16_t) {}
std::size_t audio_batch_callback(const std::int16_t*, std::size_t frames) {
    return frames;
}
void input_poll_callback() {}
std::int16_t input_state_callback(unsigned, unsigned, unsigned, unsigned) {
    return 0;
}

void clear_symbols() {
    api_version = nullptr;
    core_init = nullptr;
    core_deinit = nullptr;
    core_set_environment = nullptr;
    core_set_video = nullptr;
    core_set_audio = nullptr;
    core_set_audio_batch = nullptr;
    core_set_input_poll = nullptr;
    core_set_input_state = nullptr;
    set_environment = nullptr;
    initialized = false;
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

    auto version = reinterpret_cast<ApiVersionFn>(dlsym(handle, "retro_api_version"));
    auto init = reinterpret_cast<VoidFn>(dlsym(handle, "retro_init"));
    auto deinit = reinterpret_cast<VoidFn>(dlsym(handle, "retro_deinit"));
    auto register_environment = reinterpret_cast<SetEnvironmentFn>(dlsym(handle, "retro_set_environment"));
    auto register_video = reinterpret_cast<SetVideoFn>(dlsym(handle, "retro_set_video_refresh"));
    auto register_audio = reinterpret_cast<SetAudioFn>(dlsym(handle, "retro_set_audio_sample"));
    auto register_audio_batch = reinterpret_cast<SetAudioBatchFn>(dlsym(handle, "retro_set_audio_sample_batch"));
    auto register_input_poll = reinterpret_cast<SetInputPollFn>(dlsym(handle, "retro_set_input_poll"));
    auto register_input_state = reinterpret_cast<SetInputStateFn>(dlsym(handle, "retro_set_input_state"));

    if (version == nullptr || init == nullptr || deinit == nullptr ||
        register_environment == nullptr || register_video == nullptr ||
        register_audio == nullptr || register_audio_batch == nullptr ||
        register_input_poll == nullptr || register_input_state == nullptr) {
        dlclose(handle);
        throw_illegal_state(env, "Le cœur ne fournit pas tous les points d'entrée Libretro requis.");
        return 0;
    }
    const unsigned reported_version = version();
    if (reported_version != 1U) {
        dlclose(handle);
        throw_illegal_state(env, "Version de l'API Libretro non prise en charge.");
        return 0;
    }

    core_handle = handle;
    api_version = version;
    core_init = init;
    core_deinit = deinit;
    core_set_environment = register_environment;
    core_set_video = register_video;
    core_set_audio = register_audio;
    core_set_audio_batch = register_audio_batch;
    core_set_input_poll = register_input_poll;
    core_set_input_state = register_input_state;
    return static_cast<jint>(reported_version);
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

    // Register callbacks before retro_init, as required by Libretro.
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
Java_com_mutanda_nexus3x_core_LibretroNativeBridge_nativeClose(
    JNIEnv* /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(core_mutex);
    if (core_handle == nullptr) return JNI_TRUE;
    if (initialized && core_deinit != nullptr) core_deinit();
    dlclose(core_handle);
    core_handle = nullptr;
    clear_symbols();
    return JNI_TRUE;
}
