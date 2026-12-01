package com.draniktt.shadowgram.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draniktt.shadowgram.AppGraph
import com.draniktt.shadowgram.data.TelegramRepository
import com.draniktt.shadowgram.data.settings.ShadowgramSettings
import com.draniktt.shadowgram.ui.LocalStrings
import com.draniktt.shadowgram.ui.components.Avatar
import com.draniktt.shadowgram.ui.components.DividerLine
import com.draniktt.shadowgram.ui.components.FooterText
import com.draniktt.shadowgram.ui.components.SectionHeader
import com.draniktt.shadowgram.ui.components.SettingsGroup
import com.draniktt.shadowgram.ui.components.SwitchRow
import com.draniktt.shadowgram.ui.components.TgTopBar
import com.draniktt.shadowgram.ui.components.ValueRow
import com.draniktt.shadowgram.ui.theme.TgTheme

/** Number of switches that are on in a category, as the badge on the Extra Settings row. */
fun enabledCount(settings: ShadowgramSettings): Int {
    var count = 0
    settings.let {
        if (it.ghostModeEnabled) count++
        if (it.showExactLastSeen) count++
        if (it.hidePhoneOnCapture) count++
        if (it.hideEmailOnCapture) count++
        if (it.hideIdOnCapture) count++
        if (it.hideUsernameOnCapture) count++
        if (it.saveDeletedMessages) count++
        if (it.keepEditHistory) count++
        if (it.autoReactions.isNotEmpty()) count++
        if (it.messageBlockedUsers) count++
        if (it.bypassCopyProtection) count++
        if (it.bypassViewOnce) count++
        if (it.forwardSelfDestructingMedia) count++
        if (it.groupsFolderEnabled) count++
        if (it.chatListUnreadSortEnabled) count++
        if (it.disableCameraSwipe) count++
        if (it.showPeerIds) count++
        if (it.openByPeerId) count++
        if (it.starsEditingEnabled) count++
        if (it.giftEditingEnabled) count++
        if (it.unlimitedAccounts) count++
        if (it.unlockStoryTools) count++
        if (it.unlockMediaSaving) count++
        if (it.unlockChatTranslation) count++
        if (it.hideAds) count++
        if (it.unlockExtraFolders) count++
    }
    return count
}

@Composable
fun SettingsScreen(
    graph: AppGraph,
    repository: TelegramRepository,
    onBack: () -> Unit,
    onOpenExtraSettings: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenMyProfile: () -> Unit,
) {
    val strings = LocalStrings.current
    val settings by graph.settings.values.collectAsState()
    val me by repository.me.collectAsState()
    val accounts by graph.accounts.state.collectAsState()
    val files by repository.files.collectAsState()

    val avatarPath = me?.photoFileId?.let { files[it] }

    Column(Modifier.fillMaxSize()) {
        TgTopBar(title = strings.settings, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenMyProfile)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(me?.displayName ?: strings.loading, me?.id ?: 0L, 64.dp, imagePath = avatarPath)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = me?.displayName ?: strings.loading,
                        color = TgTheme.colors.textPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val subtitle = listOfNotNull(
                        me?.phoneNumber,
                        me?.username?.let { "@$it" },
                    ).joinToString(" · ")
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, color = TgTheme.colors.textSecondary, fontSize = 14.sp)
                    }
                }
            }
            DividerLine()

            SettingsGroup {
                ValueRow(
                    title = strings.extraSettingsTitle,
                    value = enabledCount(settings).takeIf { it > 0 }?.toString().orEmpty(),
                    onClick = onOpenExtraSettings,
                )
                DividerLine(startPadding = 16.dp)
                ValueRow(
                    title = strings.accounts,
                    value = accounts.accounts.size.toString(),
                    onClick = onOpenAccounts,
                )
            }

            SectionHeader(strings.appearance)
            SettingsGroup {
                SwitchRow(strings.darkThemeToggle, settings.darkTheme) { value ->
                    graph.settings.update { it.copy(darkTheme = value, useSystemTheme = false) }
                }
                DividerLine(startPadding = 16.dp)
                SwitchRow(strings.systemThemeToggle, settings.useSystemTheme) { value ->
                    graph.settings.update { it.copy(useSystemTheme = value) }
                }
            }

            SettingsGroup(modifier = Modifier.padding(top = 12.dp)) {
                ValueRow(
                    title = strings.logOut,
                    value = "",
                    onClick = { repository.logOut() },
                )
            }
            FooterText("${strings.version} ${com.draniktt.shadowgram.BuildConfig.VERSION_NAME} · Shadowgram for Android")
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Small helper for the category screens: a header, a card of rows and a footer. */
@Composable
fun SettingsBlock(
    header: String? = null,
    footer: String? = null,
    content: @Composable () -> Unit,
) {
    if (header != null) SectionHeader(header)
    SettingsGroup { content() }
    if (footer != null) FooterText(footer)
}

@Composable
fun SettingsIconBadge(text: String, background: androidx.compose.ui.graphics.Color) {
    Box(
        Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = androidx.compose.ui.graphics.Color.White, fontSize = 14.sp)
    }
}
