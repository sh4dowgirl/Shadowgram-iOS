package com.draniktt.shadowgram.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draniktt.shadowgram.AppGraph
import com.draniktt.shadowgram.data.TelegramRepository
import com.draniktt.shadowgram.data.model.ChatKind
import com.draniktt.shadowgram.data.model.ChatSummary
import com.draniktt.shadowgram.data.settings.AutoReactionSetting
import com.draniktt.shadowgram.ui.LocalStrings
import com.draniktt.shadowgram.ui.components.ChatPickerDialog
import com.draniktt.shadowgram.ui.components.DividerLine
import com.draniktt.shadowgram.ui.components.FooterText
import com.draniktt.shadowgram.ui.components.SectionHeader
import com.draniktt.shadowgram.ui.components.SettingsGroup
import com.draniktt.shadowgram.ui.components.SwitchRow
import com.draniktt.shadowgram.ui.components.TgTopBar
import com.draniktt.shadowgram.ui.components.ValueRow
import com.draniktt.shadowgram.ui.theme.TgTheme

private val emojiChoices = listOf(
    "👍", "❤️", "🔥", "😂",
    "🥰", "👏", "😮", "😢",
    "🎉", "🤔", "💯", "⚡",
)

@Composable
fun AutoReactionScreen(
    graph: AppGraph,
    repository: TelegramRepository,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val settings by graph.settings.values.collectAsState()
    val chats by repository.chats.collectAsState()
    val users by repository.users.collectAsState()

    var pickPeer by remember { mutableStateOf(false) }
    var emojiForPeer by remember { mutableStateOf<Long?>(null) }

    fun nameFor(peerId: Long): String {
        users[peerId]?.let { return it.displayName }
        chats[peerId]?.let { return it.title }
        chats.values.firstOrNull { it.peerUserId == peerId }?.let { return it.title }
        return "ID $peerId"
    }

    Column(Modifier.fillMaxSize()) {
        TgTopBar(title = strings.autoReaction, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SectionHeader(strings.autoReactionUsersHeader)
            SettingsGroup {
                if (settings.autoReactions.isEmpty()) {
                    Text(
                        text = strings.autoReactionOff,
                        color = TgTheme.colors.textSecondary,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    settings.autoReactions.forEachIndexed { index, setting ->
                        if (index > 0) DividerLine(startPadding = 16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { emojiForPeer = setting.peerId }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = nameFor(setting.peerId),
                                color = TgTheme.colors.textPrimary,
                                fontSize = 16.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Text(text = setting.emoji, fontSize = 20.sp)
                            IconButton(onClick = {
                                graph.settings.update { values ->
                                    values.copy(
                                        autoReactions = values.autoReactions.filterNot { it == setting },
                                    )
                                }
                            }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = strings.delete,
                                    tint = TgTheme.colors.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
            SettingsGroup(modifier = Modifier.padding(top = 8.dp)) {
                ValueRow(
                    title = strings.autoReactionAddUser,
                    value = "",
                    onClick = { pickPeer = true },
                )
                DividerLine(startPadding = 16.dp)
                SwitchRow(strings.autoReactionInGroups, settings.autoReactionsInGroups) { value ->
                    graph.settings.update { it.copy(autoReactionsInGroups = value) }
                }
            }
            FooterText(strings.autoReactionFooter)
            Spacer(Modifier.size(24.dp))
        }
    }

    if (pickPeer) {
        ChatPickerDialog(
            title = strings.autoReactionSelectUser,
            chats = chats.values.toList(),
            avatarPath = { null },
            onPick = { chat ->
                pickPeer = false
                val peerId = peerIdOf(chat)
                val existing = settings.autoReactions.count { it.peerId == peerId }
                if (existing < 3) {
                    graph.settings.update { values ->
                        values.copy(
                            autoReactions = values.autoReactions +
                                AutoReactionSetting(peerId = peerId, emoji = "👍"),
                        )
                    }
                    emojiForPeer = peerId
                }
            },
            onDismiss = { pickPeer = false },
        )
    }

    emojiForPeer?.let { peerId ->
        AlertDialog(
            onDismissRequest = { emojiForPeer = null },
            title = { Text(strings.autoReaction) },
            text = {
                Column {
                    emojiChoices.chunked(4).forEach { rowEmojis ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            rowEmojis.forEach { emoji ->
                                Text(
                                    text = emoji,
                                    fontSize = 30.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            graph.settings.update { values ->
                                                values.copy(
                                                    autoReactions = values.autoReactions.map {
                                                        if (it.peerId == peerId) it.copy(emoji = emoji) else it
                                                    },
                                                )
                                            }
                                            emojiForPeer = null
                                        }
                                        .padding(6.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { emojiForPeer = null }) { Text(strings.cancel) }
            },
        )
    }
}

private fun peerIdOf(chat: ChatSummary): Long = when (chat.kind) {
    ChatKind.Private, ChatKind.Secret, ChatKind.SavedMessages -> chat.peerUserId ?: chat.id
    else -> -chat.id
}
