package com.draniktt.shadowgram.data.settings

import kotlinx.serialization.Serializable

/** Placement of the "Groups" folder, mirroring the iOS mod. */
@Serializable
enum class GroupsFolderPlacement { Archive, Tab }

@Serializable
enum class RoundVideoCamera { Front, Back }

/**
 * Client-side switches of Shadowgram's Extra Settings.
 *
 * The defaults match `ShadowgramSettingsValues.defaultValues` of the iOS mod, so
 * a user coming from the iOS build finds the same out-of-the-box behaviour.
 */
@Serializable
data class ShadowgramSettings(
    /** Keep messages that someone else deleted, marked with a trash icon. */
    val saveDeletedMessages: Boolean = false,
    /** Allow adding any number of accounts. */
    val unlimitedAccounts: Boolean = false,
    /** Ghost mode as a whole: applies the four switches below. */
    val ghostModeEnabled: Boolean = false,
    /** Ghost mode: send read receipts. When off, chats are read on this device only. */
    val sendReadReceipts: Boolean = true,
    /** Ghost mode: send "typing…" and other input activities. */
    val sendTyping: Boolean = true,
    /** Ghost mode: report the account as online. */
    val sendOnlineStatus: Boolean = true,
    /** Ghost mode: tell the server which stories were viewed. */
    val sendStoryViews: Boolean = true,
    /** Move large groups out of "All" into a folder. */
    val groupsFolderEnabled: Boolean = false,
    val groupsFolderMinMembers: Int = 100,
    /** Show numeric user, group and channel ids in profiles. */
    val showPeerIds: Boolean = false,
    /** Let the chat list search open a user/chat by numeric id. */
    val openByPeerId: Boolean = false,
    /** Keep the previous text of an edited message, so the edit history can be opened. */
    val keepEditHistory: Boolean = false,
    /** Replace the left-swipe camera panel with a plain swipe (no camera on Android anyway). */
    val disableCameraSwipe: Boolean = false,
    val hidePhoneOnCapture: Boolean = false,
    val hideEmailOnCapture: Boolean = false,
    val hideIdOnCapture: Boolean = false,
    val hideUsernameOnCapture: Boolean = false,
    val groupsFolderPlacement: GroupsFolderPlacement = GroupsFolderPlacement.Archive,
    val autoReactions: List<AutoReactionSetting> = emptyList(),
    val chatListOldestFirst: Boolean = false,
    val showExactLastSeen: Boolean = false,
    val bypassCopyProtection: Boolean = false,
    val bypassViewOnce: Boolean = false,
    val roundVideoCamera: RoundVideoCamera = RoundVideoCamera.Front,
    val pictureInPictureOnBackground: Boolean = false,
    val forwardSelfDestructingMedia: Boolean = false,
    val unlockStoryTools: Boolean = false,
    val unlockMediaSaving: Boolean = false,
    val unlockChatTranslation: Boolean = false,
    val hideAds: Boolean = false,
    val unlockExtraFolders: Boolean = false,
    val messageBlockedUsers: Boolean = false,
    val autoReactionsInGroups: Boolean = true,
    val starsEditingEnabled: Boolean = false,
    val giftEditingEnabled: Boolean = false,
    val chatListUnreadSortEnabled: Boolean = false,
    /** Raw chat ids marked as Private: their content is blocked from screenshots. */
    val privateChatIds: List<Long> = emptyList(),
    /** Local Stars balance overrides, keyed by raw peer id. */
    val starsOverrides: Map<Long, Long> = emptyMap(),
    /** Local gift overrides, keyed by raw peer id. */
    val giftOverrides: Map<Long, Long> = emptyMap(),
    val darkTheme: Boolean = false,
    val useSystemTheme: Boolean = true,
) {
    fun isPrivateChat(chatId: Long): Boolean = privateChatIds.contains(chatId)

    /** Ghost mode resolves each switch: with the mode off everything is sent as usual. */
    val readReceiptsAllowed: Boolean get() = !ghostModeEnabled || sendReadReceipts
    val typingAllowed: Boolean get() = !ghostModeEnabled || sendTyping
    val onlineAllowed: Boolean get() = !ghostModeEnabled || sendOnlineStatus
    val storyViewsAllowed: Boolean get() = !ghostModeEnabled || sendStoryViews

    /** Any switch that needs the whole window to be protected from capture. */
    val needsCaptureProtection: Boolean
        get() = hidePhoneOnCapture || hideEmailOnCapture || hideIdOnCapture || hideUsernameOnCapture

    companion object {
        val Default = ShadowgramSettings()
    }
}

@Serializable
data class AutoReactionSetting(
    val peerId: Long,
    val emoji: String,
)
