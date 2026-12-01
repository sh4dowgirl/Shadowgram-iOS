package com.draniktt.shadowgram.data.archive

import android.content.Context
import android.util.Log
import com.draniktt.shadowgram.data.model.ChatMessage
import com.draniktt.shadowgram.data.model.MessageContent
import com.draniktt.shadowgram.data.model.SavedEditVersion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class ArchivedMessageRecord(
    val chatId: Long,
    val messageId: Long,
    val date: Int,
    val senderName: String,
    val outgoing: Boolean,
    val text: String,
)

@Serializable
private data class EditHistoryRecord(
    val chatId: Long,
    val messageId: Long,
    val versions: List<SavedEditVersion>,
)

@Serializable
private data class ArchiveFile(
    val deleted: List<ArchivedMessageRecord> = emptyList(),
    val edits: List<EditHistoryRecord> = emptyList(),
)

private data class MessageKey(val chatId: Long, val messageId: Long)

/**
 * Local memory for the two Shadowgram switches that need data TDLib throws away:
 *
 *  * "Save Deleted Messages" — a snapshot of every message is kept, so when someone
 *    else deletes it the content can stay in the chat with a trash icon;
 *  * "Keep Edit History" — the earlier versions of an edited message.
 *
 * The archive is a small JSON file in the app's private directory; it never leaves
 * the device and is capped so it cannot grow without bound.
 */
class MessageArchive(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val file = File(context.filesDir, "shadowgram_archive.json")

    private val snapshots = LinkedHashMap<MessageKey, ArchivedMessageRecord>()

    private val deleted = LinkedHashMap<MessageKey, ArchivedMessageRecord>()
    private val edits = HashMap<MessageKey, MutableList<SavedEditVersion>>()

    private var persistJob: Job? = null

    init {
        runCatching { load() }.onFailure { Log.e(TAG, "archive load failed", it) }
    }

    /** Remembers the current text of a message so a later deletion can keep it. */
    fun remember(message: ChatMessage) {
        val text = message.plainText()
        if (text.isEmpty()) return
        val key = MessageKey(message.chatId, message.id)
        snapshots[key] = ArchivedMessageRecord(
            chatId = message.chatId,
            messageId = message.id,
            date = message.date,
            senderName = message.senderName,
            outgoing = message.isOutgoing,
            text = text,
        )
        while (snapshots.size > SNAPSHOT_LIMIT) {
            val eldest = snapshots.keys.firstOrNull() ?: break
            snapshots.remove(eldest)
        }
    }

    /**
     * Marks messages as deleted and returns the snapshots that could be kept.
     * Messages without a snapshot (never loaded on this device) are ignored.
     */
    fun markDeleted(chatId: Long, messageIds: List<Long>): List<ArchivedMessageRecord> {
        val kept = ArrayList<ArchivedMessageRecord>(messageIds.size)
        for (id in messageIds) {
            val key = MessageKey(chatId, id)
            val record = snapshots[key] ?: deleted[key] ?: continue
            deleted[key] = record
            kept += record
        }
        if (kept.isNotEmpty()) {
            trimDeleted()
            schedulePersist()
        }
        return kept
    }

    fun isDeleted(chatId: Long, messageId: Long): Boolean =
        deleted.containsKey(MessageKey(chatId, messageId))

    fun deletedRecord(chatId: Long, messageId: Long): ArchivedMessageRecord? =
        deleted[MessageKey(chatId, messageId)]

    fun deletedForChat(chatId: Long): List<ArchivedMessageRecord> =
        deleted.values.filter { it.chatId == chatId }

    fun forget(chatId: Long) {
        snapshots.keys.removeAll { it.chatId == chatId }
        deleted.keys.removeAll { it.chatId == chatId }
        edits.keys.removeAll { it.chatId == chatId }
        schedulePersist()
    }

    /** Stores the text a message had before an edit. */
    fun rememberEdit(chatId: Long, messageId: Long, previousText: String, previousDate: Int) {
        if (previousText.isBlank()) return
        val key = MessageKey(chatId, messageId)
        val list = edits.getOrPut(key) { ArrayList() }
        if (list.lastOrNull()?.text == previousText) return
        list += SavedEditVersion(text = previousText, date = previousDate)
        while (list.size > VERSIONS_PER_MESSAGE) {
            list.removeAt(0)
        }
        schedulePersist()
    }

    fun versions(chatId: Long, messageId: Long): List<SavedEditVersion> =
        edits[MessageKey(chatId, messageId)]?.toList() ?: emptyList()

    fun hasVersions(chatId: Long, messageId: Long): Boolean =
        edits[MessageKey(chatId, messageId)]?.isNotEmpty() == true

    private fun trimDeleted() {
        while (deleted.size > DELETED_LIMIT) {
            val first = deleted.keys.firstOrNull() ?: break
            deleted.remove(first)
        }
    }

    private fun load() {
        if (!file.exists()) return
        val raw = file.readText()
        if (raw.isBlank()) return
        val parsed = json.decodeFromString(ArchiveFile.serializer(), raw)
        parsed.deleted.forEach { record ->
            val key = MessageKey(record.chatId, record.messageId)
            deleted[key] = record
            snapshots[key] = record
        }
        parsed.edits.forEach { record ->
            edits[MessageKey(record.chatId, record.messageId)] = ArrayList(record.versions)
        }
    }

    private fun schedulePersist() {
        if (persistJob?.isActive == true) return
        persistJob = scope.launch(Dispatchers.IO) {
            delay(400)
            persist()
        }
    }

    private fun persist() {
        runCatching {
            val payload = ArchiveFile(
                deleted = deleted.values.toList(),
                edits = edits.map { (key, versions) ->
                    EditHistoryRecord(key.chatId, key.messageId, versions.toList())
                },
            )
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(json.encodeToString(ArchiveFile.serializer(), payload))
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
        }.onFailure { Log.e(TAG, "archive save failed", it) }
    }

    /** Flushes pending changes; used when the app goes to the background. */
    fun flush() {
        runBlocking(Dispatchers.IO) { persist() }
    }

    private companion object {
        const val TAG = "MessageArchive"
        const val SNAPSHOT_LIMIT = 20_000
        const val DELETED_LIMIT = 10_000
        const val VERSIONS_PER_MESSAGE = 20
    }
}

/** The text of a message regardless of its content type. */
fun ChatMessage.plainText(): String = when (val body = content) {
    is MessageContent.Text -> body.text
    is MessageContent.Photo -> body.caption
    is MessageContent.Video -> body.caption
    is MessageContent.Voice -> "[voice ${body.duration}s]"
    is MessageContent.Audio -> "[audio ${body.title}]"
    is MessageContent.Document -> "[file ${body.fileName}]"
    is MessageContent.Sticker -> body.emoji
    is MessageContent.VideoNote -> "[video message]"
    is MessageContent.ViewOnce -> "[${body.label}]"
    is MessageContent.Location -> "[location]"
    is MessageContent.Contact -> "[contact ${body.name}]"
    is MessageContent.Poll -> body.question
    is MessageContent.Service -> body.text
    is MessageContent.Unsupported -> ""
    MessageContent.Empty -> ""
}
