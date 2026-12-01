package com.draniktt.shadowgram.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Log
import com.draniktt.shadowgram.BuildConfig
import com.draniktt.shadowgram.data.archive.MessageArchive
import com.draniktt.shadowgram.data.archive.plainText
import com.draniktt.shadowgram.data.model.AuthState
import com.draniktt.shadowgram.data.model.ChatKind
import com.draniktt.shadowgram.data.model.ChatMessage
import com.draniktt.shadowgram.data.model.ChatSummary
import com.draniktt.shadowgram.data.model.UserInfo
import com.draniktt.shadowgram.data.settings.SettingsStore
import com.draniktt.shadowgram.data.settings.ShadowgramSettings
import com.draniktt.shadowgram.td.TdClient
import com.draniktt.shadowgram.td.TdException
import com.draniktt.shadowgram.td.booleanOr
import com.draniktt.shadowgram.td.errorMessage
import com.draniktt.shadowgram.td.intOr
import com.draniktt.shadowgram.td.isOk
import com.draniktt.shadowgram.td.longOr
import com.draniktt.shadowgram.td.obj
import com.draniktt.shadowgram.td.objects
import com.draniktt.shadowgram.td.pathLong
import com.draniktt.shadowgram.td.pathString
import com.draniktt.shadowgram.td.string
import com.draniktt.shadowgram.td.stringOr
import com.draniktt.shadowgram.td.tdRequest
import com.draniktt.shadowgram.td.type
import kotlinx.serialization.json.contentOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The single source of truth for everything Telegram-related.
 *
 * It owns one TDLib client, keeps the chats/messages/users the UI renders and
 * applies the Shadowgram switches on the way:
 *
 *  * deleted messages stay with a trash icon instead of disappearing;
 *  * edits keep their previous versions;
 *  * ghost mode suppresses read receipts, typing and the online flag;
 *  * auto reactions are put on new messages;
 *  * "Private" chats are blocked from screenshots by the activity.
 */
class TelegramRepository(
    private val context: Context,
    private val scope: CoroutineScope,
    private val settings: SettingsStore,
    private val archive: MessageArchive,
    private val apiId: Int,
    private val apiHash: String,
    private val accountId: Long,
) {
    private var client: TdClient? = null
    private var updatesJob: Job? = null

    @Volatile
    private var destroyed = false

    private val _auth = MutableStateFlow<AuthState>(AuthState.Booting)
    val auth: StateFlow<AuthState> = _auth.asStateFlow()

    private val _connection = MutableStateFlow("connectionStateConnecting")
    val connection: StateFlow<String> = _connection.asStateFlow()

    private val _me = MutableStateFlow<UserInfo?>(null)
    val me: StateFlow<UserInfo?> = _me.asStateFlow()

    private val _chats = MutableStateFlow<Map<Long, ChatSummary>>(emptyMap())
    val chats: StateFlow<Map<Long, ChatSummary>> = _chats.asStateFlow()

    private val _messages = MutableStateFlow<Map<Long, List<ChatMessage>>>(emptyMap())
    val messages: StateFlow<Map<Long, List<ChatMessage>>> = _messages.asStateFlow()

    private val _users = MutableStateFlow<Map<Long, UserInfo>>(emptyMap())
    val users: StateFlow<Map<Long, UserInfo>> = _users.asStateFlow()

    private val _files = MutableStateFlow<Map<Int, String>>(emptyMap())
    val files: StateFlow<Map<Int, String>> = _files.asStateFlow()

    private val _typing = MutableStateFlow<Map<Long, String>>(emptyMap())
    val typing: StateFlow<Map<Long, String>> = _typing.asStateFlow()

    private val _currentChatId = MutableStateFlow<Long?>(null)
    val currentChatId: StateFlow<Long?> = _currentChatId.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _supergroupMembers = mutableMapOf<Long, Int>()

    /** Ids deleted from this device: they must really disappear, unlike messages deleted by others. */
    private val ownDeletions = mutableSetOf<Long>()

    /**
     * `setTdlibParameters` is accepted by TDLib only once per client, and both
     * the update and the watchdog may try to send it at the same time — the
     * loser gets "Unexpected setTdlibParameters". The flag is raised before the
     * request is awaited, so at most one caller can ever send it.
     */
    private val tdlibParametersRequested = AtomicBoolean(false)

    val chatList: StateFlow<List<ChatSummary>> =
        combine(_chats, settings.values) { chats, values -> sortChats(chats.values, values, groups = false) }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val groupsFolderChats: StateFlow<List<ChatSummary>> =
        combine(_chats, settings.values) { chats, values ->
            if (values.groupsFolderEnabled) sortChats(chats.values, values, groups = true) else emptyList()
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    // region lifecycle

    fun start() {
        if (client != null || destroyed) return
        scope.launch {
            try {
                val newClient = withContext(Dispatchers.IO) { TdClient() }
                client = newClient
                updatesJob = scope.launch {
                    newClient.updates.collect { update ->
                        runCatching { handleUpdate(update) }
                            .onFailure { Log.e(TAG, "update ${update.type()} failed", it) }
                    }
                }
                _auth.value = AuthState.Booting
                startAuthorizationWatchdog()
            } catch (throwable: Throwable) {
                _auth.value = AuthState.Failed(throwable.message ?: "TDLib is not available")
            }
        }
    }

    /**
     * TDLib reports its first authorization state as an update, and updates can
     * be lost (the client starts before the collector subscribes, a client is
     * recreated, `setTdlibParameters` is refused). Asking for the state
     * explicitly makes a stuck "Connecting…" screen impossible: either the state
     * machine moves on, or the user is shown the real TDLib error.
     */
    private fun startAuthorizationWatchdog() {
        scope.launch {
            var slowPhase = false
            repeat(80) { attempt ->
                val state = _auth.value
                val waiting = state is AuthState.Booting ||
                    state is AuthState.WaitTdlibParameters ||
                    state is AuthState.Failed
                if (!waiting) return@launch
                if (state is AuthState.WaitTdlibParameters && tdlibParametersRequested.get()) {
                    delay(1_500)
                    return@repeat
                }
                runCatching { send(tdRequest("getAuthorizationState")) }
                    .onSuccess { json ->
                        runCatching { handleAuthorizationState(json) }
                            .onFailure { reportAuthorizationFailure(it) }
                    }
                    .onFailure { reportAuthorizationFailure(it) }
                if (!slowPhase && attempt >= 12) {
                    slowPhase = true
                    // Tell the user why nothing happens, but keep trying: a slow
                    // first start (cold file database) recovers on its own.
                    val current = _auth.value
                    if (current is AuthState.Booting || current is AuthState.WaitTdlibParameters) {
                        _auth.value = AuthState.Failed(
                            _error.value ?: "TDLib не отвечает: состояние авторизации не получено",
                        )
                    }
                }
                delay(if (slowPhase) 5_000 else 700)
            }
        }
    }

    private fun reportAuthorizationFailure(error: Throwable) {
        Log.e(TAG, "authorization failed", error)
        val message = error.message ?: error.javaClass.simpleName
        // A duplicate setTdlibParameters is harmless: the first call already put
        // the client into the right state, so do not scare the user with it.
        if (message.contains("setTdlibParameters", ignoreCase = true)) return
        _error.value = message
    }

    /** Switches the auth screen and forgets errors that belonged to the previous one. */
    private fun setAuthState(state: AuthState) {
        if (_auth.value::class != state::class) {
            _error.value = null
        }
        _auth.value = state
    }

    fun destroy() {
        destroyed = true
        updatesJob?.cancel()
        updatesJob = null
        runCatching { client?.close() }
        client = null
    }

    fun clearError() {
        _error.value = null
    }

    // endregion

    // region authorization

    fun submitPhoneNumber(phoneNumber: String) {
        val normalized = phoneNumber.filter { it.isDigit() || it == '+' || it == ' ' }.replace(" ", "")
        sendAsync(
            tdRequest("setAuthenticationPhoneNumber") {
                put("phone_number", normalized)
                put(
                    "settings",
                    tdRequest("phoneNumberAuthenticationSettings") {
                        put("allow_flash_call", false)
                        put("allow_missed_call", false)
                        put("is_current_phone_number", false)
                        put("has_unknown_phone_number", false)
                        put("allow_sms_retriever_api", false)
                        put("firebase_authentication_settings", JsonNull)
                        put("authentication_tokens", JsonArray(emptyList()))
                    },
                )
            },
        ) { _error.value = it }
    }

    fun submitCode(code: String) {
        sendAsync(tdRequest("checkAuthenticationCode") { put("code", code.trim()) }) { _error.value = it }
    }

    fun submitPassword(password: String) {
        sendAsync(tdRequest("checkAuthenticationPassword") { put("password", password) }) { _error.value = it }
    }

    fun logOut() {
        sendAsync(tdRequest("logOut")) { _error.value = it }
    }

    private suspend fun onAuthorized() {
        applyGhostMode()
        runCatching {
            _me.value = TdMapper.user(send(tdRequest("getMe")))
        }
        loadChats()
    }

    /** Pushes the ghost-mode presence switch to TDLib. */
    fun applyGhostMode() {
        val online = settings.current.onlineAllowed
        sendAsync(
            tdRequest("setOption") {
                put("name", "online")
                put("value", tdRequest("optionValueBoolean") { put("value", online) })
            },
        )
    }

    fun loadChats() {
        scope.launch {
            for (list in listOf("chatListMain", "chatListArchive")) {
                repeat(10) {
                    val result = runCatching {
                        send(
                            tdRequest("loadChats") {
                                put("chat_list", tdRequest(list))
                                put("limit", 100)
                            },
                        )
                    }.getOrNull() ?: return@repeat
                    if (!result.isOk()) return@repeat
                }
            }
        }
    }

    // endregion

    // region chats and messages

    fun openChat(chatId: Long) {
        _currentChatId.value = chatId
        sendAsync(tdRequest("openChat") { put("chat_id", chatId) })
        if (_messages.value[chatId].isNullOrEmpty()) {
            loadHistory(chatId, fromMessageId = 0L)
        }
        markChatRead(chatId)
    }

    fun closeChat(chatId: Long) {
        if (_currentChatId.value == chatId) _currentChatId.value = null
        sendAsync(tdRequest("closeChat") { put("chat_id", chatId) })
    }

    fun loadMore(chatId: Long) {
        val oldest = _messages.value[chatId]?.minByOrNull { it.id }?.id ?: return
        loadHistory(chatId, fromMessageId = oldest)
    }

    private fun loadHistory(chatId: Long, fromMessageId: Long) {
        scope.launch {
            runCatching {
                val result = send(
                    tdRequest("getChatHistory") {
                        put("chat_id", chatId)
                        put("from_message_id", fromMessageId)
                        put("offset", 0)
                        put("limit", 50)
                        put("only_local", false)
                    },
                )
                val mapped = result.objects("messages").mapNotNull { messageJson ->
                    runCatching { mapMessage(messageJson) }.getOrNull()
                }
                mergeMessages(chatId, mapped, prepend = fromMessageId != 0L)
            }.onFailure { Log.w(TAG, "history failed", it) }
        }
    }

    fun markChatRead(chatId: Long) {
        val values = settings.current
        val unreadIds = _messages.value[chatId]
            .orEmpty()
            .filter { !it.isOutgoing }
            .map { it.id }
            .takeLast(100)
        if (values.readReceiptsAllowed && unreadIds.isNotEmpty()) {
            sendAsync(
                tdRequest("viewMessages") {
                    put("chat_id", chatId)
                    put("message_ids", JsonArray(unreadIds.map { JsonPrimitive(it) }))
                    put("source", tdRequest("messageSourceChatHistory"))
                    put("force_read", false)
                },
            )
        }
        updateChat(chatId) { it.copy(unreadCount = 0, isMarkedAsUnread = false) }
    }

    fun sendText(chatId: Long, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        sendAsync(
            sendMessageRequest(
                chatId,
                tdRequest("inputMessageText") {
                    put("text", formattedText(trimmed))
                    put(
                        "link_preview_options",
                        tdRequest("linkPreviewOptions") {
                            put("is_disabled", false)
                            put("url", "")
                            put("force_small_media", false)
                            put("force_large_media", false)
                            put("show_above_text", false)
                        },
                    )
                    put("clear_draft", true)
                },
            ),
        ) { _error.value = it }
    }

    fun sendTyping(chatId: Long) {
        if (!settings.current.typingAllowed) return
        client?.fire(
            tdRequest("sendChatAction") {
                put("chat_id", chatId)
                put("topic_id", JsonNull)
                put("business_connection_id", "")
                put("action", tdRequest("chatActionTyping"))
            },
        )
    }

    fun sendPhoto(chatId: Long, uri: Uri) {
        scope.launch {
            runCatching {
                val path = withContext(Dispatchers.IO) { copyToCache(uri) } ?: error("Cannot read the file")
                val bounds = withContext(Dispatchers.IO) {
                    BitmapFactory.Options().apply { inJustDecodeBounds = true }.also {
                        BitmapFactory.decodeFile(path, it)
                    }
                }
                val width = bounds.outWidth.coerceAtLeast(1)
                val height = bounds.outHeight.coerceAtLeast(1)
                send(
                    sendMessageRequest(
                        chatId,
                        tdRequest("inputMessagePhoto") {
                            put(
                                "photo",
                                tdRequest("inputPhoto") {
                                    put("photo", tdRequest("inputFileLocal") { put("path", path) })
                                    put("thumbnail", JsonNull)
                                    put("video", JsonNull)
                                    put("added_sticker_file_ids", JsonArray(emptyList()))
                                    put("width", width)
                                    put("height", height)
                                },
                            )
                            put("caption", formattedText(""))
                            put("show_caption_above_media", false)
                            put("self_destruct_type", JsonNull)
                            put("has_spoiler", false)
                        },
                    ),
                )
            }.onFailure { _error.value = it.message ?: "Cannot send the photo" }
        }
    }

    fun deleteMessages(chatId: Long, messageIds: List<Long>) {
        if (messageIds.isEmpty()) return
        ownDeletions += messageIds
        sendAsync(
            tdRequest("deleteMessages") {
                put("chat_id", chatId)
                put("message_ids", JsonArray(messageIds.map { JsonPrimitive(it) }))
                put("revoke", true)
            },
        ) { _error.value = it }
    }

    fun forwardMessages(targetChatId: Long, sourceChatId: Long, messageIds: List<Long>) {
        if (messageIds.isEmpty()) return
        sendAsync(
            tdRequest("forwardMessages") {
                put("chat_id", targetChatId)
                put("topic_id", JsonNull)
                put("from_chat_id", sourceChatId)
                put("message_ids", JsonArray(messageIds.map { JsonPrimitive(it) }))
                put("options", messageSendOptions())
                put("send_copy", false)
                put("remove_caption", false)
            },
        ) { _error.value = it }
    }

    fun addReaction(chatId: Long, messageId: Long, emoji: String) {
        sendAsync(
            tdRequest("addMessageReaction") {
                put("chat_id", chatId)
                put("message_id", messageId)
                put("reaction_type", tdRequest("reactionTypeEmoji") { put("emoji", emoji) })
                put("is_big", false)
                put("update_recent_reactions", true)
            },
        )
    }

    fun setPrivateChat(chatId: Long, private: Boolean) {
        settings.update { values ->
            val ids = values.privateChatIds.toMutableSet()
            if (private) ids += chatId else ids -= chatId
            values.copy(privateChatIds = ids.toList())
        }
    }

    fun downloadFile(fileId: Int) {
        if (fileId == 0 || _files.value.containsKey(fileId)) return
        sendAsync(
            tdRequest("downloadFile") {
                put("file_id", fileId)
                put("priority", 16)
                put("offset", 0)
                put("limit", 0)
                put("synchronous", false)
            },
        )
    }

    fun filePath(fileId: Int?): String? = fileId?.let { _files.value[it] }

    fun chat(chatId: Long): ChatSummary? = _chats.value[chatId]

    fun user(userId: Long): UserInfo? = _users.value[userId]

    fun senderName(message: ChatMessage): String {
        val senderId = message.senderId ?: return message.senderName
        return _users.value[senderId]?.displayName
            ?: _chats.value[senderId]?.title
            ?: message.senderName
    }

    /** Numeric lookup for the "open by id from search" switch. */
    fun openById(rawId: Long) {
        scope.launch {
            val chatJson = runCatching { send(tdRequest("getChat") { put("chat_id", rawId) }) }.getOrNull()
                ?: runCatching {
                    send(
                        tdRequest("createPrivateChat") {
                            put("user_id", rawId)
                            put("force", false)
                        },
                    )
                }.getOrNull()
            if (chatJson != null) {
                val summary = TdMapper.chat(chatJson, _chats.value[chatJson.longOr("id")])
                _chats.value = _chats.value + (summary.id to summary)
            } else {
                _error.value = "No chat or user with id $rawId"
            }
        }
    }

    fun searchChats(query: String): List<ChatSummary> {
        val values = settings.current
        if (query.isBlank()) return chatList.value
        val numeric = query.trim().toLongOrNull()
        if (values.openByPeerId && numeric != null) {
            _chats.value[numeric]?.let { return listOf(it) }
            openById(numeric)
        }
        val lowered = query.lowercase(Locale.getDefault())
        return chatList.value.filter { it.title.lowercase(Locale.getDefault()).contains(lowered) }
    }

    // endregion

    // region update handling

    private suspend fun handleUpdate(update: JsonObject) {
        when (update.type()) {
            "updateAuthorizationState" -> handleAuthorizationState(update.obj("authorization_state") ?: return)

            "updateConnectionState" -> {
                _connection.value = update.obj("state")?.type() ?: "connectionStateConnecting"
            }

            "updateNewChat" -> {
                val chatJson = update.obj("chat") ?: return
                val mapped = TdMapper.chat(chatJson, _chats.value[chatJson.longOr("id")])
                val withMembers = mapped.supergroupId
                    ?.let { supergroupId -> _supergroupMembers[supergroupId] }
                    ?.let { members -> mapped.copy(memberCount = members) }
                    ?: mapped
                _chats.value = _chats.value + (withMembers.id to withMembers)
            }

            "updateChatTitle" -> updateChat(update.longOr("chat_id")) { it.copy(title = update.stringOr("title")) }

            "updateChatPhoto" -> updateChat(update.longOr("chat_id")) {
                it.copy(photoFileId = update.pathLong("photo.small.id")?.toInt()?.takeIf { id -> id != 0 })
            }

            "updateChatPosition" -> {
                val chatId = update.longOr("chat_id")
                val position = update.obj("position")
                val list = position?.obj("list")?.type()
                val order = position?.longOr("order") ?: 0L
                updateChat(chatId) { chat ->
                    when (list) {
                        "chatListMain" -> chat.copy(
                            order = order,
                            isPinned = position?.booleanOr("is_pinned") ?: chat.isPinned,
                        )

                        "chatListArchive" -> chat.copy(isArchived = order != 0L)
                        else -> chat
                    }
                }
            }

            "updateChatLastMessage" -> {
                val chatId = update.longOr("chat_id")
                val last = update.obj("last_message")
                val content = last?.obj("content")
                updateChat(chatId) { chat ->
                    chat.copy(
                        lastMessageText = content?.let { TdMapper.describeContent(it) } ?: chat.lastMessageText,
                        lastMessageDate = last?.intOr("date") ?: chat.lastMessageDate,
                        lastMessageIsOutgoing = last?.booleanOr("is_outgoing") ?: chat.lastMessageIsOutgoing,
                    )
                }
            }

            "updateChatReadInbox" -> updateChat(update.longOr("chat_id")) {
                it.copy(unreadCount = update.intOr("unread_count"))
            }

            "updateChatIsMarkedAsUnread" -> updateChat(update.longOr("chat_id")) {
                it.copy(isMarkedAsUnread = update.booleanOr("is_marked_as_unread"))
            }

            "updateChatNotificationSettings" -> {
                val muteFor = update.obj("notification_settings")?.longOr("mute_for") ?: 0L
                updateChat(update.longOr("chat_id")) { it.copy(isMuted = muteFor > 0L) }
            }

            "updateChatAction" -> {
                val chatId = update.longOr("chat_id")
                val action = update.obj("action")?.type()
                _typing.value = if (action == null || action == "chatActionCancel") {
                    _typing.value - chatId
                } else {
                    _typing.value + (chatId to action)
                }
            }

            "updateUser" -> {
                val userJson = update.obj("user") ?: return
                val user = TdMapper.user(userJson)
                _users.value = _users.value + (user.id to user)
            }

            "updateSupergroup" -> {
                val supergroup = update.obj("supergroup") ?: return
                val id = supergroup.longOr("id")
                val members = supergroup.intOr("member_count")
                if (id != 0L && members > 0) {
                    _supergroupMembers[id] = members
                    _chats.value.values.filter { it.supergroupId == id }.forEach { chat ->
                        updateChat(chat.id) { it.copy(memberCount = members) }
                    }
                }
            }

            "updateNewMessage" -> handleNewMessage(update.obj("message") ?: return)

            "updateMessageContent" -> handleMessageContent(update)

            "updateMessageEdited" -> {
                updateMessage(update.longOr("chat_id"), update.longOr("message_id")) {
                    it.copy(isEdited = true, editDate = update.intOr("edit_date"))
                }
            }

            "updateMessageSendSucceeded" -> {
                val chatId = update.longOr("chat_id")
                val oldId = update.longOr("old_message_id")
                val messageJson = update.obj("message") ?: return
                val mapped = mapMessage(messageJson)
                updateMessages(chatId) { list ->
                    (list.filterNot { it.id == oldId } + mapped).sortedBy { it.id }
                }
            }

            "updateDeleteMessages" -> handleDeleted(update)

            "updateFile" -> {
                val file = update.obj("file") ?: return
                val path = file.pathString("local.path")
                if (!path.isNullOrBlank()) {
                    _files.value = _files.value + (file.longOr("id").toInt() to path)
                }
            }
        }
    }

    private suspend fun handleAuthorizationState(state: JsonObject) {
        when (state.type()) {
            "authorizationStateWaitTdlibParameters" -> {
                setAuthState(AuthState.WaitTdlibParameters)
                // The update and the watchdog can land here together; TDLib
                // rejects the second request ("Unexpected setTdlibParameters"),
                // so the flag is raised before the first one is awaited.
                if (!tdlibParametersRequested.compareAndSet(false, true)) return
                val databaseDir = File(rootDir, "account-$accountId/db")
                val filesDir = File(rootDir, "account-$accountId/files")
                databaseDir.mkdirs()
                filesDir.mkdirs()
                try {
                    send(
                        tdRequest("setTdlibParameters") {
                            put("use_test_dc", false)
                            put("database_directory", databaseDir.absolutePath)
                            put("files_directory", filesDir.absolutePath)
                            put("database_encryption_key", "")
                            put("use_file_database", true)
                            put("use_chat_info_database", true)
                            put("use_message_database", true)
                            put("use_secret_chats", true)
                            put("api_id", apiId)
                            put("api_hash", apiHash)
                            put("system_language_code", Locale.getDefault().language.ifBlank { "en" })
                            put("device_model", Build.MODEL ?: "Android")
                            put("system_version", "Android ${Build.VERSION.RELEASE}")
                            put("application_version", BuildConfig.VERSION_NAME)
                        },
                    )
                } catch (error: Throwable) {
                    // Let the watchdog retry, but never two requests at once.
                    tdlibParametersRequested.set(false)
                    throw error
                }
            }

            "authorizationStateWaitPhoneNumber" -> setAuthState(AuthState.WaitPhoneNumber)

            "authorizationStateWaitCode" -> setAuthState(
                AuthState.WaitCode(state.obj("code_info")?.string("phone_number")),
            )

            "authorizationStateWaitPassword" -> setAuthState(
                AuthState.WaitPassword(
                    hint = state.string("password_hint")?.takeIf { it.isNotBlank() },
                    hasRecovery = state.booleanOr("has_recovery_email_address"),
                ),
            )

            "authorizationStateWaitRegistration" -> setAuthState(AuthState.WaitRegistration)

            "authorizationStateWaitOtherDeviceConfirmation" -> setAuthState(AuthState.WaitOtherDevice)

            "authorizationStateReady" -> {
                setAuthState(AuthState.Ready)
                onAuthorized()
            }

            "authorizationStateLoggingOut" -> Unit

            "authorizationStateClosing" -> setAuthState(AuthState.Closed(null))

            "authorizationStateClosed" -> setAuthState(AuthState.Closed(null))

            else -> Unit
        }
    }

    private fun handleNewMessage(messageJson: JsonObject) {
        val message = mapMessage(messageJson)
        mergeMessages(message.chatId, listOf(message), prepend = false)
        if (settings.current.saveDeletedMessages) {
            archive.remember(message)
        }
        val preview = messageJson.obj("content")?.let { TdMapper.describeContent(it) }
        updateChat(message.chatId) { chat ->
            chat.copy(
                lastMessageText = preview ?: chat.lastMessageText,
                lastMessageDate = message.date,
                lastMessageIsOutgoing = message.isOutgoing,
                unreadCount = if (message.isOutgoing || _currentChatId.value == message.chatId) {
                    chat.unreadCount
                } else {
                    chat.unreadCount + 1
                },
            )
        }
        if (_currentChatId.value == message.chatId && !message.isOutgoing) {
            markChatRead(message.chatId)
        }
        maybeAutoReact(message)
    }

    private fun handleMessageContent(update: JsonObject) {
        val chatId = update.longOr("chat_id")
        val messageId = update.longOr("message_id")
        val newContent = update.obj("new_content") ?: return
        val existing = _messages.value[chatId]?.firstOrNull { it.id == messageId }
        if (existing != null && settings.current.keepEditHistory) {
            archive.rememberEdit(chatId, messageId, existing.plainText(), existing.date)
        }
        val converted = TdMapper.convertContent(newContent)
        updateMessage(chatId, messageId) {
            it.copy(content = converted, isEdited = true)
        }
    }

    private fun handleDeleted(update: JsonObject) {
        val chatId = update.longOr("chat_id")
        val ids = (update["message_ids"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.toLongOrNull() }
            .orEmpty()
        if (chatId == 0L || ids.isEmpty()) return
        val keepable = ids.filterNot { ownDeletions.remove(it) }
        if (settings.current.saveDeletedMessages && keepable.isNotEmpty()) {
            val keptIds = archive.markDeleted(chatId, keepable).map { it.messageId }.toSet()
            updateMessages(chatId) { list ->
                list.filter { it.id !in ids || it.id in keptIds }
                    .map { if (it.id in keptIds) it.copy(isDeleted = true) else it }
            }
        } else {
            updateMessages(chatId) { list -> list.filterNot { it.id in ids } }
        }
    }

    private fun maybeAutoReact(message: ChatMessage) {
        if (message.isOutgoing) return
        val values = settings.current
        if (values.autoReactions.isEmpty()) return
        val chat = _chats.value[message.chatId]
        val isGroup = chat?.kind == ChatKind.Group || chat?.kind == ChatKind.Channel
        if (isGroup && !values.autoReactionsInGroups) return
        val senderId = message.senderId ?: return
        val rawPeerId = if (isGroup) -senderId else senderId
        values.autoReactions
            .filter { it.peerId == rawPeerId || it.peerId == senderId }
            .map { it.emoji }
            .distinct()
            .take(3)
            .forEach { addReaction(message.chatId, message.id, it) }
    }

    // endregion

    // region request builders

    private fun formattedText(text: String): JsonObject = tdRequest("formattedText") {
        put("text", text)
        put("entities", JsonArray(emptyList()))
    }

    private fun messageSendOptions(disableNotification: Boolean = false): JsonObject =
        tdRequest("messageSendOptions") {
            put("suggested_post_info", JsonNull)
            put("disable_notification", disableNotification)
            put("from_background", false)
            put("protect_content", false)
            put("allow_paid_broadcast", false)
            put("paid_message_star_count", 0)
            put("update_order_of_installed_sticker_sets", false)
            put("scheduling_state", JsonNull)
            put("effect_id", 0L)
            put("sending_id", 0)
            put("only_preview", false)
        }

    private fun sendMessageRequest(chatId: Long, content: JsonObject): JsonObject =
        tdRequest("sendMessage") {
            put("chat_id", chatId)
            put("topic_id", JsonNull)
            put("reply_to", JsonNull)
            put("options", messageSendOptions())
            put("reply_markup", JsonNull)
            put("input_message_content", content)
        }

    // endregion

    // region helpers

    private suspend fun send(request: JsonObject): JsonObject {
        val activeClient = client ?: throw TdException("TDLib client is not started")
        val result = activeClient.send(request)
        if (!result.isOk()) throw TdException(result.errorMessage())
        return result
    }

    private fun sendAsync(request: JsonObject, onError: ((String) -> Unit)? = null) {
        scope.launch {
            runCatching { send(request) }
                .onFailure { error ->
                    Log.w(TAG, "${request.type()} failed: ${error.message}")
                    onError?.invoke(error.message ?: "Request failed")
                }
        }
    }

    private fun mapMessage(json: JsonObject): ChatMessage {
        val message = TdMapper.message(json) { kind, id -> resolveName(kind, id) }
        val sender = json.obj("sender_id")
        if (sender?.type() == "messageSenderUser") {
            val userId = sender.longOr("user_id")
            if (userId != 0L && _users.value[userId] == null) {
                scope.launch {
                    runCatching {
                        val user = TdMapper.user(send(tdRequest("getUser") { put("user_id", userId) }))
                        _users.value = _users.value + (user.id to user)
                    }
                }
            }
        }
        return message
    }

    private fun resolveName(kind: String, id: Long): String = when (kind) {
        "messageSenderUser" -> _users.value[id]?.displayName ?: "User $id"
        "messageSenderChat" -> _chats.value[id]?.title ?: "Chat $id"
        else -> ""
    }

    private fun mergeMessages(chatId: Long, incoming: List<ChatMessage>, prepend: Boolean) {
        if (incoming.isEmpty()) return
        updateMessages(chatId) { existing ->
            val byId = LinkedHashMap<Long, ChatMessage>()
            existing.forEach { byId[it.id] = it }
            incoming.forEach { byId[it.id] = it }
            val merged = byId.values.sortedBy { it.id }
            when {
                merged.size <= MAX_CACHED_MESSAGES -> merged
                // Loading older pages must keep the older end of the list.
                prepend -> merged.take(MAX_CACHED_MESSAGES)
                else -> merged.takeLast(MAX_CACHED_MESSAGES)
            }
        }
    }

    private fun updateMessages(chatId: Long, transform: (List<ChatMessage>) -> List<ChatMessage>) {
        val current = _messages.value[chatId].orEmpty()
        val next = transform(current)
        if (next != current) {
            _messages.value = _messages.value + (chatId to next)
        }
    }

    private fun updateMessage(chatId: Long, messageId: Long, transform: (ChatMessage) -> ChatMessage) {
        updateMessages(chatId) { list -> list.map { if (it.id == messageId) transform(it) else it } }
    }

    private fun updateChat(chatId: Long, transform: (ChatSummary) -> ChatSummary) {
        val chat = _chats.value[chatId] ?: return
        val next = transform(chat)
        if (next != chat) {
            _chats.value = _chats.value + (chatId to next)
        }
    }

    private fun sortChats(
        chats: Collection<ChatSummary>,
        values: ShadowgramSettings,
        groups: Boolean,
    ): List<ChatSummary> {
        val filtered = chats.filter { chat ->
            val inGroupsFolder = values.groupsFolderEnabled &&
                chat.kind == ChatKind.Group &&
                chat.memberCount >= values.groupsFolderMinMembers
            if (groups) inGroupsFolder else !inGroupsFolder
        }
        val order = if (values.chatListOldestFirst) {
            compareBy<ChatSummary> { it.order }
        } else {
            compareByDescending { it.order }
        }
        val unreadFirst = if (values.chatListUnreadSortEnabled) {
            compareByDescending<ChatSummary> { it.unreadCount > 0 || it.isMarkedAsUnread }
        } else {
            compareBy { 0 }
        }
        return filtered.sortedWith(
            compareByDescending<ChatSummary> { it.isPinned }
                .then(unreadFirst)
                .then(order)
                .thenByDescending { it.lastMessageDate },
        )
    }

    private fun copyToCache(uri: Uri): String? = runCatching {
        val target = File(context.cacheDir, "outgoing-${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        target.absolutePath
    }.getOrNull()

    private val rootDir: File get() = File(context.filesDir, "tdlib")

    // endregion

    companion object {
        private const val TAG = "TelegramRepository"
        private const val MAX_CACHED_MESSAGES = 400
    }
}
