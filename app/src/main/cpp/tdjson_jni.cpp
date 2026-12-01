//
// Shadowgram — thin JNI shim over the stable C interface of TDLib (tdjson).
//
// The prebuilt libtdjson.so is opened with dlopen() from the app's native
// library directory, so this shim does not have to be linked against it at
// build time. That keeps `./gradlew assembleDebug` working on a machine that
// has not compiled TDLib yet — the app then reports a missing native library
// instead of failing to link.
//
#include <jni.h>

#include <dlfcn.h>

#include <mutex>
#include <string>

namespace {

using td_create_fn = void *(*)();
using td_send_fn = void (*)(void *, const char *);
using td_receive_fn = const char *(*)(void *, double);
using td_execute_fn = const char *(*)(void *, const char *);
using td_destroy_fn = void (*)(void *);

struct TdApi {
    td_create_fn create = nullptr;
    td_send_fn send = nullptr;
    td_receive_fn receive = nullptr;
    td_execute_fn execute = nullptr;
    td_destroy_fn destroy = nullptr;
    bool available = false;
    std::string error = "libtdjson.so has not been loaded";
};

TdApi &api() {
    static TdApi instance;
    static std::once_flag once;
    std::call_once(once, [] {
        const char *names[] = {"libtdjson.so", "tdjson"};
        for (const char *name : names) {
            void *handle = dlopen(name, RTLD_NOW | RTLD_GLOBAL);
            if (handle == nullptr) {
                const char *reason = dlerror();
                if (reason != nullptr) {
                    instance.error = reason;
                }
                continue;
            }
            instance.create = reinterpret_cast<td_create_fn>(dlsym(handle, "td_json_client_create"));
            instance.send = reinterpret_cast<td_send_fn>(dlsym(handle, "td_json_client_send"));
            instance.receive = reinterpret_cast<td_receive_fn>(dlsym(handle, "td_json_client_receive"));
            instance.execute = reinterpret_cast<td_execute_fn>(dlsym(handle, "td_json_client_execute"));
            instance.destroy = reinterpret_cast<td_destroy_fn>(dlsym(handle, "td_json_client_destroy"));
            if (instance.create && instance.send && instance.receive && instance.execute && instance.destroy) {
                instance.available = true;
                instance.error.clear();
                return;
            }
            instance.error = "libtdjson.so is missing the td_json_client_* entry points";
        }
    });
    return instance;
}

jstring to_jstring(JNIEnv *env, const char *value) {
    if (value == nullptr) {
        return nullptr;
    }
    return env->NewStringUTF(value);
}

std::string to_string(JNIEnv *env, jstring value) {
    if (value == nullptr) {
        return std::string();
    }
    const char *chars = env->GetStringUTFChars(value, nullptr);
    if (chars == nullptr) {
        return std::string();
    }
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}

}  // namespace

extern "C" JNIEXPORT jboolean JNICALL
Java_com_draniktt_shadowgram_td_TdNative_nativeIsAvailable(JNIEnv *, jobject) {
    return api().available ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_draniktt_shadowgram_td_TdNative_nativeLastError(JNIEnv *env, jobject) {
    return to_jstring(env, api().error.c_str());
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_draniktt_shadowgram_td_TdNative_nativeCreate(JNIEnv *, jobject) {
    if (!api().available) {
        return 0;
    }
    return reinterpret_cast<jlong>(api().create());
}

extern "C" JNIEXPORT void JNICALL
Java_com_draniktt_shadowgram_td_TdNative_nativeSend(JNIEnv *env, jobject, jlong client, jstring request) {
    if (!api().available || client == 0) {
        return;
    }
    const std::string json = to_string(env, request);
    api().send(reinterpret_cast<void *>(client), json.c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_draniktt_shadowgram_td_TdNative_nativeReceive(JNIEnv *env, jobject, jlong client, jdouble timeout) {
    if (!api().available || client == 0) {
        return nullptr;
    }
    // The returned pointer stays valid only until the next receive on this
    // thread, so it is copied into a Java string right away.
    return to_jstring(env, api().receive(reinterpret_cast<void *>(client), timeout));
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_draniktt_shadowgram_td_TdNative_nativeExecute(JNIEnv *env, jobject, jlong client, jstring request) {
    if (!api().available || client == 0) {
        return nullptr;
    }
    const std::string json = to_string(env, request);
    return to_jstring(env, api().execute(reinterpret_cast<void *>(client), json.c_str()));
}

extern "C" JNIEXPORT void JNICALL
Java_com_draniktt_shadowgram_td_TdNative_nativeDestroy(JNIEnv *, jobject, jlong client) {
    if (!api().available || client == 0) {
        return;
    }
    api().destroy(reinterpret_cast<void *>(client));
}
