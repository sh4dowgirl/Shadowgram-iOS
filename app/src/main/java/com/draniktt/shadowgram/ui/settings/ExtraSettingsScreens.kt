package com.draniktt.shadowgram.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draniktt.shadowgram.AppGraph
import com.draniktt.shadowgram.data.settings.GroupsFolderPlacement
import com.draniktt.shadowgram.data.settings.RoundVideoCamera
import com.draniktt.shadowgram.data.settings.ShadowgramSettings
import com.draniktt.shadowgram.ui.LocalStrings
import com.draniktt.shadowgram.ui.components.CheckRow
import com.draniktt.shadowgram.ui.components.DividerLine
import com.draniktt.shadowgram.ui.components.FooterText
import com.draniktt.shadowgram.ui.components.SettingsGroup
import com.draniktt.shadowgram.ui.components.SwitchRow
import com.draniktt.shadowgram.ui.components.TgTopBar
import com.draniktt.shadowgram.ui.components.ValueRow
import com.draniktt.shadowgram.ui.theme.TgTheme

private val categories = listOf(
    "privacy" to "🔒",
    "messages" to "💬",
    "restrictions" to "🚫",
    "chatList" to "📁",
    "media" to "🖼",
    "interface" to "🎛",
    "localEdits" to "⭐",
    "premium" to "👑",
)

private val memberSteps = listOf(50, 100, 200, 300, 500, 1000, 2000, 5000, 10000)

@Composable
fun ExtraSettingsRootScreen(
    graph: AppGraph,
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit,
) {
    val strings = LocalStrings.current
    val settings by graph.settings.values.collectAsState()

    Column(Modifier.fillMaxSize()) {
        TgTopBar(title = strings.extraSettingsTitle, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SettingsGroup(modifier = Modifier.padding(top = 8.dp)) {
                categories.forEachIndexed { index, (key, emoji) ->
                    if (index > 0) DividerLine(startPadding = 56.dp)
                    ValueRow(
                        title = strings.extraSettingsCategoryTitle(key),
                        value = "",
                        badge = categoryBadge(key, settings).takeIf { it.isNotEmpty() },
                        icon = { SettingsIconBadge(emoji, categoryColor(key)) },
                        onClick = { onOpenCategory(key) },
                    )
                }
            }
            FooterText(strings.extraSettingsFooter)
        }
    }
}

private fun categoryColor(key: String) = when (key) {
    "privacy" -> androidx.compose.ui.graphics.Color(0xFFF09A37)
    "messages" -> androidx.compose.ui.graphics.Color(0xFF65AADD)
    "restrictions" -> androidx.compose.ui.graphics.Color(0xFFE17076)
    "chatList" -> androidx.compose.ui.graphics.Color(0xFF7BC862)
    "media" -> androidx.compose.ui.graphics.Color(0xFFA695E7)
    "interface" -> androidx.compose.ui.graphics.Color(0xFF6EC9CB)
    "localEdits" -> androidx.compose.ui.graphics.Color(0xFFFAA774)
    else -> androidx.compose.ui.graphics.Color(0xFFEE7AAE)
}

private fun categoryBadge(key: String, values: ShadowgramSettings): String {
    if (key == "privacy" && values.ghostModeEnabled) return "on"
    val enabled = when (key) {
        "privacy" -> listOf(
            values.showExactLastSeen,
            values.hidePhoneOnCapture,
            values.hideEmailOnCapture,
            values.hideIdOnCapture,
            values.hideUsernameOnCapture,
        )

        "messages" -> listOf(
            values.saveDeletedMessages,
            values.keepEditHistory,
            values.autoReactions.isNotEmpty(),
            values.messageBlockedUsers,
        )

        "restrictions" -> listOf(
            values.bypassCopyProtection,
            values.bypassViewOnce,
            values.forwardSelfDestructingMedia,
        )

        "chatList" -> listOf(
            values.groupsFolderEnabled,
            values.chatListUnreadSortEnabled,
            values.disableCameraSwipe,
        )

        "media" -> listOf(
            values.roundVideoCamera == RoundVideoCamera.Back,
            values.pictureInPictureOnBackground,
        )

        "interface" -> listOf(values.showPeerIds, values.openByPeerId)
        "localEdits" -> listOf(values.starsEditingEnabled, values.giftEditingEnabled)
        else -> listOf(
            values.unlimitedAccounts,
            values.unlockStoryTools,
            values.unlockMediaSaving,
            values.unlockChatTranslation,
            values.hideAds,
            values.unlockExtraFolders,
        )
    }
    val count = enabled.count { it }
    return if (count == 0) "" else count.toString()
}

@Composable
fun ExtraSettingsCategoryScreen(
    graph: AppGraph,
    category: String,
    onBack: () -> Unit,
    onOpenGhostMode: () -> Unit,
    onOpenAutoReactions: () -> Unit,
) {
    val strings = LocalStrings.current
    val settings by graph.settings.values.collectAsState()
    var showMemberSteps by remember { mutableStateOf(false) }

    fun update(transform: (ShadowgramSettings) -> ShadowgramSettings) = graph.settings.update(transform)

    Column(Modifier.fillMaxSize()) {
        TgTopBar(title = strings.extraSettingsCategoryTitle(category), onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            when (category) {
                "privacy" -> {
                    SettingsBlock(
                        header = strings.ghostModeHeader,
                        footer = strings.ghostModeSwitchFooter,
                    ) {
                        SwitchRow(strings.ghostMode, settings.ghostModeEnabled) { value ->
                            update { it.copy(ghostModeEnabled = value) }
                        }
                        DividerLine(startPadding = 16.dp)
                        ValueRow(
                            title = strings.ghostMode,
                            value = if (settings.ghostModeEnabled) strings.on else strings.off,
                            onClick = onOpenGhostMode,
                        )
                    }
                    SettingsBlock(footer = strings.showExactLastSeenFooter) {
                        SwitchRow(strings.showExactLastSeen, settings.showExactLastSeen) { value ->
                            update { it.copy(showExactLastSeen = value) }
                        }
                    }
                    SettingsBlock(
                        header = strings.captureHeader,
                        footer = strings.captureFooter,
                    ) {
                        SwitchRow(strings.hidePhoneOnCapture, settings.hidePhoneOnCapture) { value ->
                            update { it.copy(hidePhoneOnCapture = value) }
                        }
                        SwitchRow(strings.hideEmailOnCapture, settings.hideEmailOnCapture) { value ->
                            update { it.copy(hideEmailOnCapture = value) }
                        }
                        SwitchRow(strings.hideIdOnCapture, settings.hideIdOnCapture) { value ->
                            update { it.copy(hideIdOnCapture = value) }
                        }
                        SwitchRow(strings.hideUsernameOnCapture, settings.hideUsernameOnCapture) { value ->
                            update { it.copy(hideUsernameOnCapture = value) }
                        }
                    }
                }

                "messages" -> {
                    SettingsBlock(
                        header = strings.messagesDeletedEditedHeader,
                        footer = strings.saveDeletedMessagesFooter,
                    ) {
                        SwitchRow(strings.saveDeletedMessages, settings.saveDeletedMessages) { value ->
                            update { it.copy(saveDeletedMessages = value) }
                        }
                    }
                    SettingsBlock(footer = strings.keepEditHistoryFooter) {
                        SwitchRow(strings.keepEditHistory, settings.keepEditHistory) { value ->
                            update { it.copy(keepEditHistory = value) }
                        }
                    }
                    SettingsBlock(header = strings.messagesSendingHeader) {
                        ValueRow(
                            title = strings.autoReaction,
                            value = autoReactionSummary(settings, strings),
                            onClick = onOpenAutoReactions,
                        )
                    }
                    SettingsBlock(footer = strings.messageBlockedUsersFooter) {
                        SwitchRow(strings.messageBlockedUsers, settings.messageBlockedUsers) { value ->
                            update { it.copy(messageBlockedUsers = value) }
                        }
                    }
                }

                "restrictions" -> {
                    SettingsBlock(
                        header = strings.restrictionsProtectedHeader,
                        footer = strings.bypassCopyProtectionFooter,
                    ) {
                        SwitchRow(strings.bypassCopyProtection, settings.bypassCopyProtection) { value ->
                            update { it.copy(bypassCopyProtection = value) }
                        }
                    }
                    SettingsBlock(
                        header = strings.restrictionsSelfDestructingHeader,
                        footer = strings.bypassViewOnceFooter,
                    ) {
                        SwitchRow(strings.bypassViewOnce, settings.bypassViewOnce) { value ->
                            update { it.copy(bypassViewOnce = value) }
                        }
                    }
                    SettingsBlock(footer = strings.forwardSelfDestructingMediaFooter) {
                        SwitchRow(
                            strings.forwardSelfDestructingMedia,
                            settings.forwardSelfDestructingMedia,
                        ) { value ->
                            update { it.copy(forwardSelfDestructingMedia = value) }
                        }
                    }
                }

                "chatList" -> {
                    SettingsBlock(
                        header = strings.groupsFolderHeader,
                        footer = strings.groupsFolderFooter,
                    ) {
                        SwitchRow(strings.groupsFolder, settings.groupsFolderEnabled) { value ->
                            update { it.copy(groupsFolderEnabled = value) }
                        }
                        if (settings.groupsFolderEnabled) {
                            DividerLine(startPadding = 16.dp)
                            ValueRow(
                                title = strings.groupsFolderMinMembersHeader,
                                value = strings.memberCountLabel(settings.groupsFolderMinMembers),
                                onClick = { showMemberSteps = true },
                            )
                        }
                    }
                    if (settings.groupsFolderEnabled) {
                        SettingsBlock(header = strings.groupsFolderPlacementHeader) {
                            CheckRow(
                                title = strings.groupsFolderPlacementArchive,
                                checked = settings.groupsFolderPlacement == GroupsFolderPlacement.Archive,
                            ) {
                                update { it.copy(groupsFolderPlacement = GroupsFolderPlacement.Archive) }
                            }
                            CheckRow(
                                title = strings.groupsFolderPlacementTab,
                                checked = settings.groupsFolderPlacement == GroupsFolderPlacement.Tab,
                            ) {
                                update { it.copy(groupsFolderPlacement = GroupsFolderPlacement.Tab) }
                            }
                        }
                    }
                    SettingsBlock(
                        header = strings.chatListSortHeader,
                        footer = strings.chatListUnreadSortFooter,
                    ) {
                        SwitchRow(
                            strings.chatListUnreadSort,
                            settings.chatListUnreadSortEnabled,
                        ) { value ->
                            update { it.copy(chatListUnreadSortEnabled = value) }
                        }
                        if (settings.chatListUnreadSortEnabled) {
                            CheckRow(
                                title = strings.chatListSortNewestFirst,
                                checked = !settings.chatListOldestFirst,
                            ) { update { it.copy(chatListOldestFirst = false) } }
                            CheckRow(
                                title = strings.chatListSortOldestFirst,
                                checked = settings.chatListOldestFirst,
                            ) { update { it.copy(chatListOldestFirst = true) } }
                        }
                    }
                    SettingsBlock(footer = strings.disableCameraSwipeFooter) {
                        SwitchRow(strings.disableCameraSwipe, settings.disableCameraSwipe) { value ->
                            update { it.copy(disableCameraSwipe = value) }
                        }
                    }
                }

                "media" -> {
                    SettingsBlock(header = strings.roundVideoCameraHeader) {
                        CheckRow(
                            title = strings.roundVideoCameraFront,
                            checked = settings.roundVideoCamera == RoundVideoCamera.Front,
                        ) { update { it.copy(roundVideoCamera = RoundVideoCamera.Front) } }
                        CheckRow(
                            title = strings.roundVideoCameraBack,
                            checked = settings.roundVideoCamera == RoundVideoCamera.Back,
                        ) { update { it.copy(roundVideoCamera = RoundVideoCamera.Back) } }
                    }
                    SettingsBlock(
                        header = strings.mediaHeader,
                        footer = strings.pictureInPictureOnBackgroundFooter,
                    ) {
                        SwitchRow(
                            strings.pictureInPictureOnBackground,
                            settings.pictureInPictureOnBackground,
                        ) { value ->
                            update { it.copy(pictureInPictureOnBackground = value) }
                        }
                    }
                }

                "interface" -> {
                    SettingsBlock(
                        header = strings.peerIdsHeader,
                        footer = strings.showPeerIdsFooter,
                    ) {
                        SwitchRow(strings.showPeerIds, settings.showPeerIds) { value ->
                            update { it.copy(showPeerIds = value) }
                        }
                    }
                    SettingsBlock(footer = strings.openByPeerIdFooter) {
                        SwitchRow(strings.openByPeerId, settings.openByPeerId) { value ->
                            update { it.copy(openByPeerId = value) }
                        }
                    }
                }

                "localEdits" -> {
                    SettingsBlock(
                        header = strings.localEditsStarsHeader,
                        footer = strings.starsEditingFooter,
                    ) {
                        SwitchRow(strings.starsEditing, settings.starsEditingEnabled) { value ->
                            update { it.copy(starsEditingEnabled = value) }
                        }
                    }
                    SettingsBlock(
                        header = strings.localEditsGiftsHeader,
                        footer = strings.giftEditingFooter,
                    ) {
                        SwitchRow(strings.giftEditing, settings.giftEditingEnabled) { value ->
                            update { it.copy(giftEditingEnabled = value) }
                        }
                    }
                }

                else -> {
                    SettingsBlock(
                        header = strings.accountsHeader,
                        footer = strings.unlimitedAccountsFooter,
                    ) {
                        SwitchRow(strings.unlimitedAccounts, settings.unlimitedAccounts) { value ->
                            update { it.copy(unlimitedAccounts = value) }
                        }
                    }
                    SettingsBlock(
                        header = strings.premiumUnlocksHeader,
                        footer = strings.premiumUnlocksFooter,
                    ) {
                        SwitchRow(strings.unlockStoryTools, settings.unlockStoryTools) { value ->
                            update { it.copy(unlockStoryTools = value) }
                        }
                        SwitchRow(strings.unlockMediaSaving, settings.unlockMediaSaving) { value ->
                            update { it.copy(unlockMediaSaving = value) }
                        }
                        SwitchRow(strings.unlockChatTranslation, settings.unlockChatTranslation) { value ->
                            update { it.copy(unlockChatTranslation = value) }
                        }
                        SwitchRow(strings.hideAds, settings.hideAds) { value ->
                            update { it.copy(hideAds = value) }
                        }
                        SwitchRow(strings.unlockExtraFolders, settings.unlockExtraFolders) { value ->
                            update { it.copy(unlockExtraFolders = value) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showMemberSteps) {
        AlertDialog(
            onDismissRequest = { showMemberSteps = false },
            title = { Text(strings.groupsFolderMinMembersHeader) },
            text = {
                Column {
                    memberSteps.forEach { step ->
                        Text(
                            text = strings.memberCountLabel(step),
                            fontSize = 16.sp,
                            color = if (step == settings.groupsFolderMinMembers) {
                                TgTheme.colors.accent
                            } else {
                                TgTheme.colors.textPrimary
                            },
                            fontWeight = if (step == settings.groupsFolderMinMembers) {
                                FontWeight.Medium
                            } else {
                                FontWeight.Normal
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    update { it.copy(groupsFolderMinMembers = step) }
                                    showMemberSteps = false
                                }
                                .padding(vertical = 8.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMemberSteps = false }) { Text(strings.close) }
            },
        )
    }
}

private fun autoReactionSummary(
    settings: ShadowgramSettings,
    strings: com.draniktt.shadowgram.ui.Strings,
): String {
    if (settings.autoReactions.isEmpty()) return strings.autoReactionOff
    return settings.autoReactions.map { it.emoji }.distinct().joinToString(" ")
}

@Composable
fun GhostModeScreen(graph: AppGraph, onBack: () -> Unit) {
    val strings = LocalStrings.current
    val settings by graph.settings.values.collectAsState()

    Column(Modifier.fillMaxSize()) {
        TgTopBar(title = strings.ghostMode, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SettingsBlock(footer = strings.ghostModeFooter) {
                SwitchRow(strings.sendReadReceipts, settings.sendReadReceipts) { value ->
                    graph.settings.update { it.copy(sendReadReceipts = value) }
                    graph.repository.value?.applyGhostMode()
                }
                DividerLine(startPadding = 16.dp)
                SwitchRow(strings.sendTyping, settings.sendTyping) { value ->
                    graph.settings.update { it.copy(sendTyping = value) }
                }
                DividerLine(startPadding = 16.dp)
                SwitchRow(strings.sendOnlineStatus, settings.sendOnlineStatus) { value ->
                    graph.settings.update { it.copy(sendOnlineStatus = value) }
                    graph.repository.value?.applyGhostMode()
                }
                DividerLine(startPadding = 16.dp)
                SwitchRow(strings.sendStoryViews, settings.sendStoryViews) { value ->
                    graph.settings.update { it.copy(sendStoryViews = value) }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
