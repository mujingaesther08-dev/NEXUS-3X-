#include <jni.h>
#include <dlfcn.h>
#include <mutex>
#include <string>

namespace {
std::mutex core_mutex;
void* core_handle = nullptr;
using ApiVersionFn = unsigned (*)();
using VoidFn = void (*)();
ApiVersionFn api_version = nullptr;
VoidFn core_init = nullptr;
VoidFn core_deinit = nullptr;
bool initialized = false;

void throw_illegal_state(JNIEnv* env, const char* message) {
    jclass exception = env->FindClass("java/lang/IllegalStateException");
    if (exception != nullptr) {
        env->ThrowNew(exception, message);
    }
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
    if (version == nullptr || init == nullptr || deinit == nullptr) {
        dlclose(handle);
        throw_illegal_state(env, "La bibliothèque ne fournit pas les symboles Libretro requis.");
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
    core_init();
    initialized = true;
    return JNI_TRUE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_mutanda_nexus3x_core_LibretroNativeBridge_nativeClose(
    JNIEnv* /* env */, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(core_mutex);
    if (core_handle == nullptr) return JNI_TRUE;
    if (initialized && core_deinit != nullptr) {
        core_deinit();
    }
    initialized = false;
    api_version = nullptr;
    core_init = nullptr;
    core_deinit = nullptr;
    dlclose(core_handle);
    core_handle = nullptr;
    return JNI_TRUE;
}
