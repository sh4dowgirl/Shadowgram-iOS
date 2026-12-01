package com.draniktt.shadowgram.ui.chatlist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draniktt.shadowgram.AppGraph
import com.draniktt.shadowgram.data.TelegramRepository
import com.draniktt.shadowgram.data.model.ChatKind
import com.draniktt.shadowgram.data.model.ChatSummary
import com.draniktt.shadowgram.ui.LocalStrings
import com.draniktt.shadowgram.ui.TimeFormat
import com.draniktt.shadowgram.ui.components.Avatar
import com.draniktt.shadowgram.ui.components.ChatPickerDialog
import com.draniktt.shadowgram.ui.components.DividerLine
import com.draniktt.shadowgram.ui.components.EmptyState
import com.draniktt.shadowgram.ui.components.ValueRow
import com.draniktt.shadowgram.ui.theme.TgTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatsScreen(
    graph: AppGraph,
    repository: TelegramRepository,
    onOpenChat: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val strings = LocalStrings.current
    val settings by graph.settings.values.collectAsState()
    val chats by repository.chatList.collectAsState()
    val groupsChats by repository.groupsFolderChats.collectAsState()
    val allChats by repository.chats.collectAsState()
    val connection by repository.connection.collectAsState()
    val typing by repository.typing.collectAsState()
    val files by repository.files.collectAsState()

    var searchMode by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var folder by rememberSaveable { mutableStateOf(0) }
    var actionChat by remember { mutableStateOf<ChatSummary?>(null) }
    var showNewMessage by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    val archived = allChats.values.filter { it.isArchived }
    val visibleChats = when (folder) {
        1 -> groupsChats
        2 -> archived
        else -> chats
    }.let { list -> if (query.isBlank()) list else list.filter { it.title.contains(query, true) } }

    val avatarPath: (Int?) -> String? = { fileId -> fileId?.let { files[it] } }

    LaunchedEffect(folder, visibleChats) {
        visibleChats.forEach { chat -> chat.photoFileId?.let(repository::downloadFile) }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Shadowgram",
                        color = TgTheme.colors.textPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = when (connection) {
                            "connectionStateReady" -> strings.connectionOnline
                            "connectionStateUpdating" -> strings.connectionUpdating
                            "connectionStateConnecting" -> strings.connectionConnecting
                            "connectionStateWaitingForNetwork" -> strings.connectionOffline
                            else -> strings.connectionConnecting
                        },
                        color = TgTheme.colors.accent,
                        fontSize = 12.sp,
                    )
                }
                IconButton(onClick = { searchMode = !searchMode; query = "" }) {
                    Icon(Icons.Filled.Search, contentDescription = strings.search, tint = TgTheme.colors.accent)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = strings.settings, tint = TgTheme.colors.accent)
                }
            }
            DividerLine()

            if (searchMode) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchHint) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
                val numericId = query.trim().toLongOrNull()
                if (settings.openByPeerId && numericId != null) {
                    ValueRow(
                        title = "${strings.numericId} $numericId",
                        value = strings.openByPeerId,
                        onClick = {
                            repository.openById(numericId)
                            query = ""
                            searchMode = false
                        },
                    )
                    DividerLine()
                }
            }

            if (settings.groupsFolderEnabled || archived.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    item {
                        FilterChip(
                            selected = folder == 0,
                            onClick = { folder = 0 },
                            label = { Text(strings.allChats) },
                        )
                    }
                    if (settings.groupsFolderEnabled) {
                        item {
                            Spacer(Modifier.width(8.dp))
                            FilterChip(
                                selected = folder == 1,
                                onClick = { folder = 1 },
                                label = { Text(strings.groupsFolderTitle) },
                            )
                        }
                    }
                    if (archived.isNotEmpty()) {
                        item {
                            Spacer(Modifier.width(8.dp))
                            FilterChip(
                                selected = folder == 2,
                                onClick = { folder = 2 },
                                label = { Text(strings.archived) },
                            )
                        }
                    }
                }
            }

            if (visibleChats.isEmpty()) {
                EmptyState(strings.noChats)
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(visibleChats, key = { it.id }) { chat ->
                        ChatRow(
                            chat = chat,
                            subtitle = chatSubtitle(chat, typing[chat.id], strings),
                            avatarPath = avatarPath(chat.photoFileId),
                            isPrivate = settings.isPrivateChat(chat.id),
                            isTyping = typing.containsKey(chat.id),
                            onClick = { onOpenChat(chat.id) },
                            onLongClick = { actionChat = chat },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                val me = repository.me.value
                val saved = allChats.values.firstOrNull { it.kind == ChatKind.SavedMessages }
                    ?: me?.let { allChats.values.firstOrNull { chat -> chat.peerUserId == it.id } }
                if (saved != null) {
                    onOpenChat(saved.id)
                } else {
                    showNewMessage = true
                }
            },
            containerColor = TgTheme.colors.accent,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = strings.sendMessageHint)
        }
    }

    if (showNewMessage) {
        ChatPickerDialog(
            title = strings.chats,
            chats = allChats.values.toList(),
            avatarPath = avatarPath,
            onPick = { chat ->
                showNewMessage = false
                onOpenChat(chat.id)
            },
            onDismiss = { showNewMessage = false },
        )
    }

    actionChat?.let { chat ->
        val isPrivateChat = settings.isPrivateChat(chat.id)
        ModalBottomSheet(
            onDismissRequest = { actionChat = null },
            sheetState = sheetState,
            containerColor = TgTheme.colors.surface,
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                ValueRow(title = chat.title, value = "")
                DividerLine()
                ValueRow(
                    title = if (isPrivateChat) strings.unmarkPrivate else strings.markChatPrivate,
                    value = "",
                    onClick = {
                        repository.setPrivateChat(chat.id, !settings.isPrivateChat(chat.id))
                        actionChat = null
                    },
                )
                ValueRow(
                    title = strings.openChat,
                    value = "",
                    onClick = {
                        actionChat = null
                        onOpenChat(chat.id)
                    },
                )
            }
        }
    }
}

private fun chatSubtitle(chat: ChatSummary, typingAction: String?, strings: com.draniktt.shadowgram.ui.Strings): String {
    if (typingAction != null) {
        val name = if (chat.kind == ChatKind.Group || chat.kind == ChatKind.Channel) chat.title else chat.title
        return when (typingAction) {
            "chatActionTyping" -> strings.typing(name)
            "chatActionUploadingPhoto", "chatActionChoosingPhoto" -> strings.sendingPhoto(name)
            "chatActionRecordingVoiceNote", "chatActionRecordingVideoNote" -> strings.recordingVoice(name)
            else -> strings.typing(name)
        }
    }
    val prefix = if (chat.lastMessageIsOutgoing) "${strings.you}: " else ""
    val text = if (chat.lastMessageText.isBlank()) "" else prefix + chat.lastMessageText
    return text
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRow(
    chat: ChatSummary,
    subtitle: String,
    avatarPath: String?,
    isPrivate: Boolean,
    isTyping: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val strings = LocalStrings.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(TgTheme.colors.background)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                Avatar(chat.title, chat.id, 56.dp, imagePath = avatarPath)
                if (isPrivate) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(TgTheme.colors.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = strings.privateChat,
                            tint = TgTheme.colors.textSecondary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = chat.title,
                        color = TgTheme.colors.textPrimary,
                        fontSize = 17.sp,
                        fontWeight = if (chat.unreadCount > 0) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (chat.isMuted) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Filled.NotificationsOff,
                            contentDescription = null,
                            tint = TgTheme.colors.textSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (chat.isPinned) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Filled.PushPin,
                            contentDescription = null,
                            tint = TgTheme.colors.textSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = TimeFormat.chatTime(chat.lastMessageDate),
                        color = when {
                            isTyping -> TgTheme.colors.accent
                            chat.unreadCount > 0 -> TgTheme.colors.accent
                            else -> TgTheme.colors.textSecondary
                        },
                        fontSize = 13.sp,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = subtitle,
                        color = if (isTyping) TgTheme.colors.accent else TgTheme.colors.textSecondary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (chat.unreadCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .heightIn(min = 20.dp)
                                .clip(CircleShape)
                                .background(if (chat.isMuted) TgTheme.colors.mutedBadge else TgTheme.colors.badge)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = chat.unreadCount.toString(),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    } else if (chat.isMarkedAsUnread) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(TgTheme.colors.badge),
                        )
                    }
                }
            }
        }
        DividerLine(startPadding = 80.dp)
    }
}
