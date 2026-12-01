package com.draniktt.shadowgram.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.draniktt.shadowgram.data.model.ChatSummary
import com.draniktt.shadowgram.ui.LocalStrings
import com.draniktt.shadowgram.ui.theme.TgTheme

/** Chat chooser used for "New message" and for forwarding. */
@Composable
fun ChatPickerDialog(
    title: String,
    chats: List<ChatSummary>,
    avatarPath: (Int?) -> String?,
    onPick: (ChatSummary) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    var query by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = TgTheme.colors.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                Text(
                    text = title,
                    color = TgTheme.colors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                )
                val filtered = chats.filter {
                    query.isBlank() || it.title.contains(query, ignoreCase = true)
                }
                LazyColumn(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    items(filtered, key = { it.id }) { chat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(chat) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(chat.title, chat.id, 40.dp, imagePath = avatarPath(chat.photoFileId))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = chat.title,
                                color = TgTheme.colors.textPrimary,
                                fontSize = 16.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.padding(bottom = 8.dp))
            }
        }
    }
}
