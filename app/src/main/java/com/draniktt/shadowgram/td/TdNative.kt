package com.draniktt.shadowgram.td

import android.util.Log

/**
 * Kotlin side of the JNI shim in `src/main/cpp/tdjson_jni.cpp`.
 *
 * Every method maps 1:1 to an entry point of the stable TDLib JSON API
 * (`td_json_client_*`). The native library is opened lazily, so the app can
 * start (and explain what is missing) when TDLib has not been built yet.
 */
class TdNative private constructor() {

    external fun nativeIsAvailable(): Boolean
    external fun nativeLastError(): String?
    external fun nativeCreate(): Long
    external fun nativeSend(client: Long, request: String)
    external fun nativeReceive(client: Long, timeout: Double): String?
    external fun nativeExecute(client: Long, request: String): String?
    external fun nativeDestroy(client: Long)

    companion object {
        private const val TAG = "TdNative"

        @Volatile
        private var instance: TdNative? = null

        @Volatile
        private var loadError: String? = null

        @Volatile
        private var loaded = false

        /** Returns the bridge or null when the native part cannot be loaded. */
        fun get(): TdNative? {
            if (!loaded) {
                synchronized(this) {
                    if (!loaded) {
                        loaded = true
                        try {
                            System.loadLibrary("shadowgram_td")
                            val bridge = TdNative()
                            if (bridge.nativeIsAvailable()) {
                                instance = bridge
                            } else {
                                loadError = bridge.nativeLastError()
                                    ?: "libtdjson.so was not found next to libshadowgram_td.so"
                            }
                        } catch (error: Throwable) {
                            Log.e(TAG, "Unable to load the JNI bridge", error)
                            loadError = error.message ?: error.javaClass.simpleName
                        }
                    }
                }
            }
            return instance
        }

        fun lastError(): String = loadError ?: "TDLib is not available"
    }
}
