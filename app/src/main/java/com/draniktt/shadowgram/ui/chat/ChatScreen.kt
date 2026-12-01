package com.draniktt.shadowgram.ui.chat

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draniktt.shadowgram.AppGraph
import com.draniktt.shadowgram.data.TelegramRepository
import com.draniktt.shadowgram.data.archive.plainText
import com.draniktt.shadowgram.data.model.ChatKind
import com.draniktt.shadowgram.data.model.ChatMessage
import com.draniktt.shadowgram.data.model.ChatSummary
import com.draniktt.shadowgram.data.model.MessageContent
import com.draniktt.shadowgram.ui.LocalStrings
import com.draniktt.shadowgram.ui.TimeFormat
import com.draniktt.shadowgram.ui.components.Avatar
import com.draniktt.shadowgram.ui.components.ChatPickerDialog
import com.draniktt.shadowgram.ui.components.DividerLine
import com.draniktt.shadowgram.ui.components.FileImage
import com.draniktt.shadowgram.ui.components.ValueRow
import com.draniktt.shadowgram.ui.theme.TgTheme

private sealed interface ChatItem {
    data class Day(val label: String) : ChatItem
    data class Message(val value: ChatMessage) : ChatItem
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    graph: AppGraph,
    repository: TelegramRepository,
    chatId: Long,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenEditHistory: (Long) -> Unit,
) {
    val strings = LocalStrings.current
    val settings by graph.settings.values.collectAsState()
    val chat = repository.chats.collectAsState().value[chatId]
    val allMessages = repository.messages.collectAsState().value[chatId].orEmpty()
    val typing = repository.typing.collectAsState().value[chatId]
    val files by repository.files.collectAsState()
    val peer = chat?.peerUserId?.let { repository.user(it) }

    var input by remember(chatId) { mutableStateOf("") }
    var selected by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardMessage by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState()

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) repository.sendPhoto(chatId, uri)
    }

    LaunchedEffect(chatId) {
        repository.openChat(chatId)
    }
    DisposableEffect(chatId) {
        onDispose { repository.closeChat(chatId) }
    }

    val chatItems = remember(allMessages) {
        val result = ArrayList<ChatItem>(allMessages.size + 4)
        var lastDay = ""
        allMessages.forEach { message ->
            val day = TimeFormat.daySeparator(message.date)
            if (day != lastDay) {
                result += ChatItem.Day(day)
                lastDay = day
            }
            result += ChatItem.Message(message)
        }
        result
    }.asReversed()

    LaunchedEffect(listState.firstVisibleItemIndex, chatItems.size) {
        if (chatItems.isNotEmpty() && listState.firstVisibleItemIndex >= chatItems.size - 4) {
            repository.loadMore(chatId)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        ChatHeader(
            chat = chat,
            avatarPath = chat?.photoFileId?.let { files[it] },
            peerStatus = subtitles(chat, peer, typing, strings),
            onBack = onBack,
            onOpenProfile = onOpenProfile,
        )

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(TgTheme.colors.wallpaperTop, TgTheme.colors.wallpaperBottom),
                    ),
                ),
        ) {
            if (chatItems.isEmpty()) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = TgTheme.colors.accent, strokeWidth = 2.dp)
                }
            } else {
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                ) {
                    items(chatItems.size) { index ->
                        when (val item = chatItems[index]) {
                            is ChatItem.Day -> DaySeparator(item.label)
                            is ChatItem.Message -> MessageRow(
                                message = item.value,
                                chat = chat,
                                shownName = if (item.value.isOutgoing) strings.you else repository.senderName(item.value),
                                showAuthor = chat?.kind == ChatKind.Group || chat?.kind == ChatKind.Channel,
                                imagePath = files[imageFileId(item.value)],
                                showTail = index == 0 || !sameGroup(chatItems[index - 1], item),
                                onLongClick = { selected = item.value },
                                onDownload = { imageFileId(item.value)?.let(repository::downloadFile) },
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TgTheme.colors.header)
                .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            IconButton(onClick = { photoPicker.launch("image/*") }, modifier = Modifier.size(44.dp)) {
                Icon(
                    Icons.Filled.AttachFile,
                    contentDescription = strings.attachPhoto,
                    tint = TgTheme.colors.textSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    repository.sendTyping(chatId)
                },
                placeholder = { Text(strings.sendMessageHint, color = TgTheme.colors.textSecondary) },
                maxLines = 5,
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = TgTheme.colors.secondaryBackground,
                    unfocusedContainerColor = TgTheme.colors.secondaryBackground,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp),
            )
            val canSend = input.isNotBlank()
            Box(
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (canSend) TgTheme.colors.accent else Color.Transparent)
                    .clickable(enabled = canSend) {
                        repository.sendText(chatId, input)
                        input = ""
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = strings.sendMessageHint,
                    tint = if (canSend) Color.White else TgTheme.colors.textSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }

    selected?.let { message ->
        ModalBottomSheet(
            onDismissRequest = { selected = null },
            sheetState = sheetState,
            containerColor = TgTheme.colors.surface,
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Text(
                    text = message.plainText().ifBlank { strings.serviceMessage },
                    color = TgTheme.colors.textSecondary,
                    fontSize = 13.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                if (message.isDeleted) {
                    Text(
                        text = strings.deletedByOther,
                        color = TgTheme.colors.destructive,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
                DividerLine()
                val protectedChat = chat?.hasProtectedContent == true && !settings.bypassCopyProtection
                if (protectedChat) {
                    Text(
                        text = strings.copyProtected,
                        color = TgTheme.colors.textSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
                if (!message.isDeleted) {
                    if (!protectedChat) {
                        ValueRow(strings.copy, "", onClick = {
                            clipboard.setText(AnnotatedString(message.plainText()))
                            selected = null
                        })
                        ValueRow(strings.forward, "", onClick = {
                            forwardMessage = message
                            selected = null
                        })
                    }
                    if (settings.keepEditHistory && graph.archive.hasVersions(chatId, message.id)) {
                        ValueRow(strings.editHistory, "", onClick = {
                            onOpenEditHistory(message.id)
                            selected = null
                        })
                    }
                    ValueRow(strings.delete, "", onClick = {
                        repository.deleteMessages(chatId, listOf(message.id))
                        selected = null
                    })
                }
                DividerLine()
                ValueRow(strings.cancel, "", onClick = { selected = null })
            }
        }
    }

    forwardMessage?.let { message ->
        ChatPickerDialog(
            title = strings.forwardTo,
            chats = repository.chats.value.values.toList(),
            avatarPath = { fileId -> fileId?.let { files[it] } },
            onPick = { target ->
                repository.forwardMessages(target.id, chatId, listOf(message.id))
                forwardMessage = null
            },
            onDismiss = { forwardMessage = null },
        )
    }
}

private fun imageFileId(message: ChatMessage): Int? = when (val content = message.content) {
    is MessageContent.Photo -> content.fileId.takeIf { it != 0 }
    is MessageContent.Video -> content.fileId.takeIf { it != 0 }
    is MessageContent.Sticker -> content.fileId.takeIf { it != 0 }
    else -> null
}

private fun subtitles(
    chat: ChatSummary?,
    peer: com.draniktt.shadowgram.data.model.UserInfo?,
    typing: String?,
    strings: com.draniktt.shadowgram.ui.Strings,
): String {
    if (chat == null) return ""
    if (typing != null) return strings.typing(chat.title)
    return when {
        chat.kind == ChatKind.Channel && chat.memberCount > 0 -> strings.subscribers(chat.memberCount)
        chat.kind == ChatKind.Group && chat.memberCount > 0 -> strings.members(chat.memberCount)
        chat.kind == ChatKind.Private && peer != null -> when (peer.statusKind) {
            "online" -> strings.connectionOnline
            "offline" -> if (peer.lastSeen > 0) strings.lastSeenAt(peer.lastSeen) else strings.connectionOffline
            "recently" -> strings.lastSeenRecently
            "last_week" -> strings.lastSeenWeek
            "last_month" -> strings.lastSeenMonth
            else -> ""
        }

        else -> ""
    }
}

@Composable
private fun ChatHeader(
    chat: ChatSummary?,
    avatarPath: String?,
    peerStatus: String,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val strings = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(TgTheme.colors.header)
            .clickable(onClick = onOpenProfile)
            .padding(end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = TgTheme.colors.accent,
            )
        }
        Avatar(chat?.title.orEmpty(), chat?.id ?: 0L, 38.dp, imagePath = avatarPath)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = chat?.title ?: strings.loading,
                    color = TgTheme.colors.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (chat?.hasProtectedContent == true) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = null,
                        tint = TgTheme.colors.textSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            if (peerStatus.isNotBlank()) {
                Text(peerStatus, color = TgTheme.colors.accent, fontSize = 12.sp, maxLines = 1)
            }
        }
        IconButton(onClick = onOpenProfile) {
            Icon(Icons.Filled.MoreVert, contentDescription = strings.profile, tint = TgTheme.colors.accent)
        }
    }
    DividerLine()
}

@Composable
private fun DaySeparator(label: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x66000000))
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

/** Two messages belong to one visual group when they are from the same side and close in time. */
private fun sameGroup(previous: ChatItem, current: ChatItem.Message): Boolean {
    if (previous !is ChatItem.Message) return false
    val a = previous.value
    val b = current.value
    return a.isOutgoing == b.isOutgoing &&
        a.senderName == b.senderName &&
        kotlin.math.abs(a.date - b.date) <= 300
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageRow(
    message: ChatMessage,
    chat: ChatSummary?,
    shownName: String,
    showAuthor: Boolean,
    imagePath: String?,
    showTail: Boolean,
    onLongClick: () -> Unit,
    onDownload: () -> Unit,
) {
    val strings = LocalStrings.current
    val outgoing = message.isOutgoing
    val shape = bubbleShape(outgoing = outgoing, withTail = showTail)
    val metadataColor = if (outgoing) {
        TgTheme.colors.bubbleOutText.copy(alpha = 0.85f)
    } else {
        TgTheme.colors.textSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .shadow(elevation = 0.5.dp, shape = shape)
                .clip(shape)
                .background(if (outgoing) TgTheme.colors.bubbleOut else TgTheme.colors.bubbleIn)
                .combinedClickable(onClick = {}, onLongClick = onLongClick)
                .padding(
                    start = if (!outgoing && showTail) 18.dp else 12.dp,
                    end = if (outgoing && showTail) 18.dp else 12.dp,
                    top = 7.dp,
                    bottom = 5.dp,
                ),
        ) {
            if (showAuthor && !outgoing) {
                Text(
                    text = shownName,
                    color = TgTheme.colors.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(1.dp))
            }
            MessageBody(
                message = message,
                imagePath = imagePath,
                onDownload = onDownload,
            )
            Row(
                modifier = Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.isDeleted) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = strings.deletedLabel,
                        tint = if (outgoing) metadataColor else TgTheme.colors.destructive,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                }
                if (message.isEdited) {
                    Text(
                        text = strings.edited,
                        color = metadataColor,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
                Text(
                    text = TimeFormat.time(message.date),
                    color = metadataColor,
                    fontSize = 11.sp,
                )
                if (outgoing) {
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        Icons.Filled.DoneAll,
                        contentDescription = null,
                        tint = metadataColor,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

/**
 * Telegram bubble: fully rounded, with the corner next to the tail squared off
 * and a small wedge that points at the message's own side.
 */
@Composable
private fun bubbleShape(outgoing: Boolean, withTail: Boolean): Shape {
    val density = LocalDensity.current
    return remember(outgoing, withTail, density) {
        val corner = with(density) { 17.dp.toPx() }
        val small = with(density) { 6.dp.toPx() }
        val tailWidth = with(density) { 8.dp.toPx() }
        val tailHeight = with(density) { 12.dp.toPx() }
        GenericShape { size, _ ->
            val left = if (withTail && !outgoing) tailWidth else 0f
            val right = if (withTail && outgoing) size.width - tailWidth else size.width
            addRoundRect(
                RoundRect(
                    rect = Rect(left, 0f, right, size.height),
                    topLeft = CornerRadius(corner),
                    topRight = CornerRadius(corner),
                    bottomRight = CornerRadius(if (outgoing) small else corner),
                    bottomLeft = CornerRadius(if (outgoing) corner else small),
                ),
            )
            if (withTail) {
                if (outgoing) {
                    moveTo(right - 1f, size.height - tailHeight)
                    lineTo(size.width, size.height)
                    lineTo(right - 1f, size.height)
                } else {
                    moveTo(left + 1f, size.height - tailHeight)
                    lineTo(0f, size.height)
                    lineTo(left + 1f, size.height)
                }
                close()
            }
        }
    }
}

@Composable
private fun MessageBody(
    message: ChatMessage,
    imagePath: String?,
    onDownload: () -> Unit,
) {
    val strings = LocalStrings.current
    when (val content = message.content) {
        is MessageContent.Text -> Text(
            text = content.text,
            color = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        )

        is MessageContent.Photo -> Column {
            Box(
                Modifier
                    .width(220.dp)
                    .aspectRatio(
                        if (content.width > 0 && content.height > 0) {
                            content.width.toFloat() / content.height.toFloat()
                        } else {
                            4f / 3f
                        },
                    )
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onDownload),
            ) {
                FileImage(imagePath, Modifier.fillMaxSize(), contentDescription = strings.photoLabel)
            }
            if (content.caption.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = content.caption,
                    color = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
                    fontSize = 15.sp,
                )
            }
        }

        is MessageContent.Video -> Column {
            Box(
                Modifier
                    .width(220.dp)
                    .height(130.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF20303F))
                    .clickable(onClick = onDownload),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${strings.videoLabel} · ${content.duration}s",
                    color = Color.White,
                    fontSize = 13.sp,
                )
            }
            if (content.caption.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = content.caption,
                    color = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
                    fontSize = 15.sp,
                )
            }
        }

        is MessageContent.Voice -> Text(
            text = "🎤 ${strings.voiceLabel} · ${content.duration}s",
            color = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
            fontSize = 15.sp,
        )

        is MessageContent.Audio -> Text(
            text = "🎵 ${content.title.ifBlank { content.performer }}",
            color = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
            fontSize = 15.sp,
        )

        is MessageContent.Document -> Text(
            text = "📄 ${content.fileName}",
            color = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
            fontSize = 15.sp,
        )

        is MessageContent.Sticker -> Box(
            Modifier
                .width(120.dp)
                .height(120.dp)
                .clickable(onClick = onDownload),
            contentAlignment = Alignment.Center,
        ) {
            if (imagePath != null) {
                FileImage(imagePath, Modifier.fillMaxSize(), contentDescription = content.emoji)
            } else {
                Text(content.emoji.ifBlank { "🙂" }, fontSize = 56.sp)
            }
        }

        is MessageContent.VideoNote -> Text(
            text = "⭕ ${strings.videoNoteLabel} · ${content.duration}s",
            color = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
            fontSize = 15.sp,
        )

        is MessageContent.Location -> Text(
            text = "📍 ${content.latitude}, ${content.longitude}",
            color = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
            fontSize = 15.sp,
        )

        is MessageContent.Contact -> Text(
            text = "👤 ${content.name} · ${content.phone}",
            color = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
            fontSize = 15.sp,
        )

        is MessageContent.Poll -> Text(
            text = "📊 ${content.question}",
            color = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
            fontSize = 15.sp,
        )

        is MessageContent.ViewOnce -> Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.VisibilityOff,
                    contentDescription = null,
                    tint = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = content.label,
                    color = if (message.isOutgoing) TgTheme.colors.bubbleOutText else TgTheme.colors.textPrimary,
                    fontSize = 15.sp,
                )
            }
            Text(
                text = strings.allowedByShadowgram,
                color = if (message.isOutgoing) {
                    TgTheme.colors.bubbleOutText.copy(alpha = 0.8f)
                } else {
                    TgTheme.colors.accent
                },
                fontSize = 11.sp,
            )
        }

        is MessageContent.Service -> Text(
            text = content.text,
            color = TgTheme.colors.textSecondary,
            fontSize = 13.sp,
        )

        is MessageContent.Unsupported -> Text(
            text = strings.unsupportedContent,
            color = TgTheme.colors.textSecondary,
            fontSize = 13.sp,
        )

        MessageContent.Empty -> Unit
    }
}
