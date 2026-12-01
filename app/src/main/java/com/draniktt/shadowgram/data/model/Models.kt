package com.draniktt.shadowgram.data.model

import kotlinx.serialization.Serializable

/** Which kind of entity a Telegram chat is. */
enum class ChatKind { Private, Group, Channel, Secret, SavedMessages, Unknown }

data class UserInfo(
    val id: Long = 0L,
    val firstName: String = "",
    val lastName: String = "",
    val usernames: List<String> = emptyList(),
    val phoneNumber: String? = null,
    val isBot: Boolean = false,
    val isPremium: Boolean = false,
    val isContact: Boolean = false,
    val photoFileId: Int? = null,
    /** One of: online, offline, recently, last_week, last_month, unknown. */
    val statusKind: String = "unknown",
    val lastSeen: Int = 0,
) {
    val displayName: String
        get() = listOf(firstName, lastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { "User $id" }

    val username: String? get() = usernames.firstOrNull()
}

data class ChatSummary(
    val id: Long,
    val title: String,
    val kind: ChatKind = ChatKind.Unknown,
    val photoFileId: Int? = null,
    val lastMessageText: String = "",
    val lastMessageDate: Int = 0,
    val lastMessageIsOutgoing: Boolean = false,
    val lastMessageIsDeleted: Boolean = false,
    val unreadCount: Int = 0,
    val unreadMentionCount: Int = 0,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isMarkedAsUnread: Boolean = false,
    val order: Long = 0L,
    val isArchived: Boolean = false,
    val peerUserId: Long? = null,
    val supergroupId: Long? = null,
    val memberCount: Int = 0,
    val hasProtectedContent: Boolean = false,
)

sealed interface MessageContent {
    data object Empty : MessageContent

    data class Text(val text: String) : MessageContent

    data class Photo(
        val caption: String,
        val fileId: Int,
        val width: Int,
        val height: Int,
    ) : MessageContent

    data class Video(val caption: String, val fileId: Int, val duration: Int) : MessageContent

    data class Voice(val duration: Int, val fileId: Int) : MessageContent

    data class Audio(val title: String, val performer: String, val duration: Int, val fileId: Int) : MessageContent

    data class Document(val fileName: String, val fileId: Int, val size: Long) : MessageContent

    data class Sticker(val emoji: String, val fileId: Int) : MessageContent

    data class Location(val latitude: Double, val longitude: Double) : MessageContent

    data class Contact(val name: String, val phone: String) : MessageContent

    data class Poll(val question: String, val isClosed: Boolean) : MessageContent

    data class VideoNote(val duration: Int, val fileId: Int) : MessageContent

    /** `messageExpiredPhoto` / `messageExpiredVideo`: already viewed, one-time media. */
    data class ViewOnce(val label: String, val isPhoto: Boolean) : MessageContent

    data class Service(val text: String) : MessageContent

    data class Unsupported(val type: String) : MessageContent
}

data class ChatMessage(
    val id: Long,
    val chatId: Long,
    val date: Int,
    val isOutgoing: Boolean,
    val senderId: Long? = null,
    val senderName: String = "",
    val content: MessageContent = MessageContent.Empty,
    val isDeleted: Boolean = false,
    val isEdited: Boolean = false,
    val editDate: Int = 0,
    val canBeSaved: Boolean = true,
    val replyToMessageId: Long? = null,
    val viewCount: Int = 0,
    val authorSignature: String? = null,
)

/** A state of the TDLib authorization state machine. */
sealed interface AuthState {
    data object Booting : AuthState
    data object WaitTdlibParameters : AuthState
    data object WaitPhoneNumber : AuthState
    data class WaitCode(val hint: String?) : AuthState
    data class WaitPassword(val hint: String?, val hasRecovery: Boolean) : AuthState
    data object WaitRegistration : AuthState
    data object WaitOtherDevice : AuthState
    data object Ready : AuthState
    data class Failed(val message: String) : AuthState
    data class Closed(val message: String?) : AuthState
}

@Serializable
data class SavedEditVersion(
    val text: String,
    val date: Int,
)
