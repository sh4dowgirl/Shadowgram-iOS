package com.draniktt.shadowgram.data

import com.draniktt.shadowgram.data.model.ChatKind
import com.draniktt.shadowgram.data.model.ChatMessage
import com.draniktt.shadowgram.data.model.ChatSummary
import com.draniktt.shadowgram.data.model.MessageContent
import com.draniktt.shadowgram.data.model.UserInfo
import com.draniktt.shadowgram.td.booleanOr
import com.draniktt.shadowgram.td.intOr
import com.draniktt.shadowgram.td.longOr
import com.draniktt.shadowgram.td.obj
import com.draniktt.shadowgram.td.objects
import com.draniktt.shadowgram.td.pathLong
import com.draniktt.shadowgram.td.pathString
import com.draniktt.shadowgram.td.string
import com.draniktt.shadowgram.td.stringOr
import com.draniktt.shadowgram.td.strings
import com.draniktt.shadowgram.td.type
import kotlinx.serialization.json.JsonObject

/** Resolves a display name for a message sender. */
fun interface NameResolver {
    fun name(kind: String, id: Long): String
}

/** Converts TDLib JSON objects (TDLib `master`, see scripts/build-tdlib.sh) into app models. */
object TdMapper {

    fun user(json: JsonObject): UserInfo {
        val status = json.obj("status")
        val statusKind = when (status?.type()) {
            "userStatusOnline" -> "online"
            "userStatusOffline" -> "offline"
            "userStatusRecently" -> "recently"
            "userStatusLastWeek" -> "last_week"
            "userStatusLastMonth" -> "last_month"
            else -> "unknown"
        }
        return UserInfo(
            id = json.longOr("id"),
            firstName = json.stringOr("first_name"),
            lastName = json.stringOr("last_name"),
            usernames = json.obj("usernames")?.strings("active_usernames") ?: emptyList(),
            phoneNumber = json.string("phone_number")?.takeIf { it.isNotBlank() },
            isBot = json.obj("type")?.type() == "userTypeBot",
            isPremium = json.booleanOr("is_premium"),
            isContact = json.booleanOr("is_contact"),
            photoFileId = json.pathLong("profile_photo.small.id")?.toInt()?.takeIf { it != 0 },
            statusKind = statusKind,
            lastSeen = status?.intOr("was_online") ?: 0,
        )
    }

    fun chat(json: JsonObject, existing: ChatSummary? = null): ChatSummary {
        val type = json.obj("type")
        val kind: ChatKind = when (type?.type()) {
            "chatTypePrivate" -> ChatKind.Private
            "chatTypeSecret" -> ChatKind.Secret
            "chatTypeBasicGroup" -> ChatKind.Group
            "chatTypeSupergroup" -> if (type.booleanOr("is_channel")) ChatKind.Channel else ChatKind.Group
            else -> ChatKind.Unknown
        }
        val lastMessage = json.obj("last_message")
        val content = lastMessage?.obj("content")
        val positions = json.objects("positions")
        val mainPosition = positions.firstOrNull { it.obj("list")?.type() == "chatListMain" }
        val archivePosition = positions.firstOrNull { it.obj("list")?.type() == "chatListArchive" }
        val muteFor = json.obj("notification_settings")?.longOr("mute_for") ?: 0L
        val photoFileId = json.pathLong("photo.small.id")?.toInt()?.takeIf { it != 0 }
        return ChatSummary(
            id = json.longOr("id"),
            title = json.stringOr("title").ifBlank { existing?.title.orEmpty() },
            kind = kind,
            photoFileId = photoFileId ?: existing?.photoFileId,
            lastMessageText = content?.let { describeContent(it) } ?: existing?.lastMessageText.orEmpty(),
            lastMessageDate = lastMessage?.intOr("date") ?: existing?.lastMessageDate ?: 0,
            lastMessageIsOutgoing = lastMessage?.booleanOr("is_outgoing") ?: existing?.lastMessageIsOutgoing ?: false,
            unreadCount = json.intOr("unread_count", existing?.unreadCount ?: 0),
            unreadMentionCount = json.intOr("unread_mention_count", 0),
            isPinned = mainPosition?.booleanOr("is_pinned") ?: existing?.isPinned ?: false,
            isMuted = muteFor > 0L,
            isMarkedAsUnread = json.booleanOr("is_marked_as_unread"),
            order = mainPosition?.longOr("order") ?: existing?.order ?: 0L,
            isArchived = archivePosition != null,
            peerUserId = if (kind == ChatKind.Private || kind == ChatKind.Secret) {
                type?.longOr("user_id")?.takeIf { it != 0L }
            } else {
                null
            },
            supergroupId = type?.longOr("supergroup_id")?.takeIf { it != 0L },
            memberCount = existing?.memberCount ?: 0,
            hasProtectedContent = json.booleanOr("has_protected_content"),
        )
    }

    fun message(json: JsonObject, resolver: NameResolver): ChatMessage {
        val sender = json.obj("sender_id")
        val senderKind = sender?.type().orEmpty()
        val senderNumericId = when (senderKind) {
            "messageSenderUser" -> sender?.longOr("user_id") ?: 0L
            "messageSenderChat" -> sender?.longOr("chat_id") ?: 0L
            else -> 0L
        }
        val content = json.obj("content")
        val replyTo = json.obj("reply_to")
        return ChatMessage(
            id = json.longOr("id"),
            chatId = json.longOr("chat_id"),
            date = json.intOr("date"),
            isOutgoing = json.booleanOr("is_outgoing"),
            senderId = senderNumericId.takeIf { it != 0L },
            senderName = if (senderNumericId != 0L) resolver.name(senderKind, senderNumericId) else "",
            content = content?.let { convertContent(it) } ?: MessageContent.Empty,
            isEdited = json.intOr("edit_date") > 0,
            editDate = json.intOr("edit_date"),
            canBeSaved = json.booleanOr("can_be_saved", true),
            replyToMessageId = if (replyTo?.type() == "messageReplyToMessage") {
                replyTo.longOr("message_id").takeIf { it != 0L }
            } else {
                null
            },
            viewCount = json.obj("interaction_info")?.intOr("view_count") ?: 0,
            authorSignature = json.string("author_signature")?.takeIf { it.isNotBlank() },
        )
    }

    /** Short text for the chat list. */
    fun describeContent(content: JsonObject): String = when (content.type()) {
        "messageText" -> content.pathString("text.text").orEmpty()
        "messagePhoto" -> content.pathString("caption.text")?.takeIf { it.isNotBlank() } ?: "Photo"
        "messageVideo" -> content.pathString("caption.text")?.takeIf { it.isNotBlank() } ?: "Video"
        "messageAnimation" -> "GIF"
        "messageVoiceNote" -> "Voice message"
        "messageVideoNote" -> "Video message"
        "messageAudio" -> "Audio"
        "messageDocument" -> content.pathString("document.file_name")?.takeIf { it.isNotBlank() } ?: "File"
        "messageSticker" -> "Sticker"
        "messageLocation" -> "Location"
        "messageVenue" -> "Venue"
        "messageContact" -> "Contact"
        "messagePoll" -> content.pathString("poll.question.text") ?: "Poll"
        "messageCall" -> "Call"
        "messageExpiredPhoto", "messageExpiredVideo" -> "View-once message"
        "messagePinMessage" -> "Pinned message"
        "messageChatChangeTitle" -> "Chat title changed"
        "messageChatJoinByLink" -> "Joined by link"
        "messageScreenshotTaken" -> "Screenshot taken"
        else -> ""
    }

    fun convertContent(content: JsonObject): MessageContent = when (content.type()) {
        "messageText" -> MessageContent.Text(content.pathString("text.text").orEmpty())

        "messagePhoto" -> {
            val sizes = content.obj("photo")?.objects("sizes").orEmpty()
            val largest = sizes.maxByOrNull { it.intOr("width") * it.intOr("height") }
            MessageContent.Photo(
                caption = content.pathString("caption.text").orEmpty(),
                fileId = largest?.pathLong("photo.id")?.toInt() ?: 0,
                width = largest?.intOr("width") ?: 0,
                height = largest?.intOr("height") ?: 0,
            )
        }

        "messageVideo" -> MessageContent.Video(
            caption = content.pathString("caption.text").orEmpty(),
            fileId = content.pathLong("video.video.id")?.toInt() ?: 0,
            duration = content.obj("video")?.intOr("duration") ?: 0,
        )

        "messageAnimation" -> MessageContent.Video(
            caption = content.pathString("caption.text").orEmpty(),
            fileId = content.pathLong("animation.animation.id")?.toInt() ?: 0,
            duration = content.obj("animation")?.intOr("duration") ?: 0,
        )

        "messageVoiceNote" -> MessageContent.Voice(
            duration = content.obj("voice_note")?.intOr("duration") ?: 0,
            fileId = content.pathLong("voice_note.voice.id")?.toInt() ?: 0,
        )

        "messageAudio" -> MessageContent.Audio(
            title = content.obj("audio")?.stringOr("title").orEmpty(),
            performer = content.obj("audio")?.stringOr("performer").orEmpty(),
            duration = content.obj("audio")?.intOr("duration") ?: 0,
            fileId = content.pathLong("audio.audio.id")?.toInt() ?: 0,
        )

        "messageDocument" -> MessageContent.Document(
            fileName = content.obj("document")?.stringOr("file_name").orEmpty().ifBlank { "File" },
            fileId = content.pathLong("document.document.id")?.toInt() ?: 0,
            size = content.obj("document")?.pathLong("document.size") ?: 0L,
        )

        "messageSticker" -> MessageContent.Sticker(
            emoji = content.obj("sticker")?.stringOr("emoji").orEmpty(),
            fileId = content.pathLong("sticker.sticker.id")?.toInt() ?: 0,
        )

        "messageLocation" -> MessageContent.Location(
            latitude = content.pathString("location.latitude")?.toDoubleOrNull() ?: 0.0,
            longitude = content.pathString("location.longitude")?.toDoubleOrNull() ?: 0.0,
        )

        "messageContact" -> MessageContent.Contact(
            name = content.obj("contact")?.let { contact ->
                listOf(contact.stringOr("first_name"), contact.stringOr("last_name"))
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
            }.orEmpty(),
            phone = content.obj("contact")?.stringOr("phone_number").orEmpty(),
        )

        "messagePoll" -> MessageContent.Poll(
            question = content.pathString("poll.question.text").orEmpty(),
            isClosed = content.obj("poll")?.booleanOr("is_closed") ?: false,
        )

        "messageVideoNote" -> MessageContent.VideoNote(
            duration = content.obj("video_note")?.intOr("duration") ?: 0,
            fileId = content.pathLong("video_note.video.id")?.toInt() ?: 0,
        )

        "messageExpiredPhoto" -> MessageContent.ViewOnce("View-once photo", isPhoto = true)

        "messageExpiredVideo" -> MessageContent.ViewOnce("View-once video", isPhoto = false)

        "messageCall" -> MessageContent.Service("Call")

        "messageBasicGroupChatCreate", "messageChatAddMembers", "messageChatJoinByLink",
        "messageChatChangeTitle", "messagePinMessage", "messageScreenshotTaken",
        "messageChatDeleteMember", "messageChatDeletePhoto", "messageChatChangePhoto",
        -> MessageContent.Service(describeService(content))

        else -> MessageContent.Unsupported(content.type())
    }

    private fun describeService(content: JsonObject): String = when (content.type()) {
        "messageBasicGroupChatCreate" -> "Group created"
        "messageChatAddMembers" -> "Members added"
        "messageChatJoinByLink" -> "Joined by link"
        "messageChatChangeTitle" -> "Title changed"
        "messagePinMessage" -> "Message pinned"
        "messageScreenshotTaken" -> "Screenshot taken"
        "messageChatDeleteMember" -> "Member removed"
        "messageChatDeletePhoto" -> "Photo removed"
        "messageChatChangePhoto" -> "Photo updated"
        else -> ""
    }
}
