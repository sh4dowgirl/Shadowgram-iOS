package com.draniktt.shadowgram.ui.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draniktt.shadowgram.AppGraph
import com.draniktt.shadowgram.data.TelegramRepository
import com.draniktt.shadowgram.data.model.ChatKind
import com.draniktt.shadowgram.ui.LocalStrings
import com.draniktt.shadowgram.ui.components.Avatar
import com.draniktt.shadowgram.ui.components.DividerLine
import com.draniktt.shadowgram.ui.components.FooterText
import com.draniktt.shadowgram.ui.components.SettingsGroup
import com.draniktt.shadowgram.ui.components.SwitchRow
import com.draniktt.shadowgram.ui.components.TgTopBar
import com.draniktt.shadowgram.ui.components.ValueRow
import com.draniktt.shadowgram.ui.theme.TgTheme

@Composable
fun ProfileScreen(
    graph: AppGraph,
    repository: TelegramRepository,
    chatId: Long,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
) {
    val strings = LocalStrings.current
    val settings by graph.settings.values.collectAsState()
    val chat = repository.chats.collectAsState().value[chatId]
    val peer = chat?.peerUserId?.let { repository.user(it) }
    val files by repository.files.collectAsState()
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        TgTopBar(title = strings.profile, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Avatar(
                    title = chat?.title ?: strings.loading,
                    seed = chatId,
                    size = 96.dp,
                    imagePath = chat?.photoFileId?.let { files[it] },
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = chat?.title ?: strings.loading,
                    color = TgTheme.colors.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                val status = when {
                    peer?.statusKind == "online" -> strings.connectionOnline
                    peer != null && peer.lastSeen > 0 && settings.showExactLastSeen ->
                        strings.lastSeenAt(peer.lastSeen)

                    chat?.kind == ChatKind.Channel && chat.memberCount > 0 ->
                        strings.subscribers(chat.memberCount)

                    chat?.kind == ChatKind.Group && chat.memberCount > 0 ->
                        strings.members(chat.memberCount)

                    else -> ""
                }
                if (status.isNotBlank()) {
                    Text(status, color = TgTheme.colors.textSecondary, fontSize = 14.sp)
                }
                if (settings.isPrivateChat(chatId)) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.privateChat,
                        color = TgTheme.colors.accent,
                        fontSize = 13.sp,
                    )
                }
            }
            DividerLine()

            SettingsGroup(modifier = Modifier.padding(top = 8.dp)) {
                peer?.username?.let { username ->
                    ValueRow(
                        title = strings.usernameLabel,
                        value = if (settings.hideUsernameOnCapture) "•••" else "@$username",
                        onClick = null,
                    )
                    DividerLine(startPadding = 16.dp)
                }
                peer?.phoneNumber?.let { phone ->
                    ValueRow(
                        title = strings.phoneNumber,
                        value = if (settings.hidePhoneOnCapture) "•••" else phone,
                        onClick = {
                            copyToClipboard(context, phone)
                        },
                    )
                    DividerLine(startPadding = 16.dp)
                }
                if (settings.showPeerIds) {
                    val idValue = chat?.peerUserId ?: chatId
                    ValueRow(
                        title = strings.numericId,
                        value = if (settings.hideIdOnCapture) "•••" else idValue.toString(),
                        onClick = {
                            copyToClipboard(context, idValue.toString())
                        },
                    )
                    DividerLine(startPadding = 16.dp)
                }
                SwitchRow(
                    title = if (settings.isPrivateChat(chatId)) strings.unmarkPrivate else strings.markPrivate,
                    checked = settings.isPrivateChat(chatId),
                ) { value ->
                    repository.setPrivateChat(chatId, value)
                }
            }
            FooterText(strings.privateChatFooter)

            SettingsGroup(modifier = Modifier.padding(top = 4.dp)) {
                ValueRow(
                    title = strings.sendMessageHint,
                    value = "",
                    onClick = onOpenChat,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun copyToClipboard(context: Context, value: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    manager.setPrimaryClip(ClipData.newPlainText("Shadowgram", value))
}
