package com.draniktt.shadowgram.td

import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class TdException(message: String) : Exception(message)

/**
 * One TDLib instance ("client" in TDLib terms) talking the JSON protocol.
 *
 * Every instance has its own database directory, so several of them can back
 * several accounts — which is what the "unlimited accounts" switch uses.
 */
class TdClient {
    private val bridge: TdNative = TdNative.get() ?: throw TdException(TdNative.lastError())
    private val handle: Long = bridge.nativeCreate().also {
        if (it == 0L) throw TdException("TDLib refused to create a client")
    }

    private val requestCounter = AtomicLong()
    private val pending = ConcurrentHashMap<String, CompletableDeferred<JsonObject>>()

    /**
     * Updates are buffered in a [Channel] and not in a replay-less SharedFlow:
     * TDLib pushes the very first `updateAuthorizationState` immediately after
     * the client is created, usually before the repository starts collecting.
     * A SharedFlow would silently drop it and the app would sit on the
     * "Connecting…" screen forever.
     */
    private val updateChannel = Channel<JsonObject>(capacity = 4096)
    val updates: Flow<JsonObject> = updateChannel.receiveAsFlow()

    @Volatile
    private var closed = false

    private val receiveThread = Thread({ receiveLoop() }, "tdlib-receive-${handle}").apply {
        isDaemon = true
        start()
    }

    /** Sends a request and waits for its result. */
    suspend fun send(request: JsonObject, timeoutMillis: Long = 60_000): JsonObject {
        val extra = "sg-${requestCounter.incrementAndGet()}"
        val deferred = CompletableDeferred<JsonObject>()
        pending[extra] = deferred
        val payload = buildJsonObject {
            request.forEach { (key, value) -> put(key, value) }
            put("@extra", extra)
        }
        bridge.nativeSend(handle, payload.toString())
        val result = withTimeoutOrNull(timeoutMillis) { deferred.await() }
        if (result == null) {
            pending.remove(extra)
            throw TdException("TDLib did not answer ${request.type()}")
        }
        return result
    }

    /** Sends a request and drops the answer — for fire-and-forget calls. */
    fun fire(request: JsonObject) {
        val extra = "sg-${requestCounter.incrementAndGet()}"
        val payload = buildJsonObject {
            request.forEach { (key, value) -> put(key, value) }
            put("@extra", extra)
        }
        // No entry in `pending`, so a late answer is simply ignored by the receive loop.
        bridge.nativeSend(handle, payload.toString())
    }

    /** Synchronous TDLib calls (only the marked ones are supported by TDLib). */
    fun execute(request: JsonObject): JsonObject? =
        bridge.nativeExecute(handle, request.toString())?.let { raw ->
            runCatching { TdJson.parseToJsonElement(raw) as? JsonObject }.getOrNull()
        }

    fun close() {
        if (closed) return
        closed = true
        runCatching { bridge.nativeSend(handle, """{"@type":"close"}""") }
        runCatching { receiveThread.join(1500) }
        pending.values.forEach { it.cancel() }
        pending.clear()
        updateChannel.close()
        runCatching { bridge.nativeDestroy(handle) }
    }

    private fun receiveLoop() {
        while (!closed) {
            val raw = try {
                bridge.nativeReceive(handle, 1.0)
            } catch (error: Throwable) {
                if (!closed) Log.e(TAG, "receive failed", error)
                null
            }
            if (raw == null) continue
            val json = runCatching { TdJson.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: continue
            val extra = json.string("@extra")
            if (extra != null) {
                pending.remove(extra)?.complete(json)
            } else if (updateChannel.trySend(json).isFailure) {
                Log.w(TAG, "update ${json.type()} dropped: the buffer is full")
            }
        }
    }

    private companion object {
        const val TAG = "TdClient"
    }
}

/** `true` when TDLib answered something other than an error object. */
fun JsonObject.isOk(): Boolean = type() != "error"

fun JsonObject.errorMessage(): String = stringOr("message", "Unknown TDLib error")
