package com.draniktt.shadowgram.ui.edits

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draniktt.shadowgram.AppGraph
import com.draniktt.shadowgram.data.TelegramRepository
import com.draniktt.shadowgram.data.archive.plainText
import com.draniktt.shadowgram.ui.LocalStrings
import com.draniktt.shadowgram.ui.TimeFormat
import com.draniktt.shadowgram.ui.components.FooterText
import com.draniktt.shadowgram.ui.components.SectionHeader
import com.draniktt.shadowgram.ui.components.SettingsGroup
import com.draniktt.shadowgram.ui.components.TgTopBar
import com.draniktt.shadowgram.ui.theme.TgTheme

@Composable
fun EditHistoryScreen(
    graph: AppGraph,
    repository: TelegramRepository,
    chatId: Long,
    messageId: Long,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val messages by repository.messages.collectAsState()
    val current = messages[chatId]?.firstOrNull { it.id == messageId }
    val versions = graph.archive.versions(chatId, messageId)

    Column(Modifier.fillMaxSize()) {
        TgTopBar(title = strings.editHistory, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SectionHeader(strings.editHistoryCurrent)
            SettingsGroup {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        text = current?.plainText()?.ifBlank { strings.editHistoryEmptyText }
                            ?: strings.editHistoryEmptyText,
                        color = TgTheme.colors.textPrimary,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                    )
                    if (current != null) {
                        Text(
                            text = "${strings.editHistoryCurrentVersion} · ${TimeFormat.fullDate(current.date)}",
                            color = TgTheme.colors.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }

            SectionHeader(strings.editHistoryEarlier)
            SettingsGroup {
                if (versions.isEmpty()) {
                    Text(
                        text = strings.editHistoryEmptyText,
                        color = TgTheme.colors.textSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    versions.asReversed().forEachIndexed { index, version ->
                        if (index > 0) {
                            Spacer(Modifier.height(1.dp))
                        }
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                text = version.text.ifBlank { strings.editHistoryEmptyText },
                                color = TgTheme.colors.textPrimary,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                            )
                            Text(
                                text = "${strings.editHistoryVersion} · ${TimeFormat.fullDate(version.date)}",
                                color = TgTheme.colors.textSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
            FooterText(strings.keepEditHistoryFooter)
            Spacer(Modifier.height(24.dp))
        }
    }
}
