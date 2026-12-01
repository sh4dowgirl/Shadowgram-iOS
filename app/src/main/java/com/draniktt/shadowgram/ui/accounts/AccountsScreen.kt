package com.draniktt.shadowgram.ui.accounts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draniktt.shadowgram.AppGraph
import com.draniktt.shadowgram.data.settings.AccountRecord
import com.draniktt.shadowgram.ui.LocalStrings
import com.draniktt.shadowgram.ui.components.Avatar
import com.draniktt.shadowgram.ui.components.DividerLine
import com.draniktt.shadowgram.ui.components.FooterText
import com.draniktt.shadowgram.ui.components.SettingsGroup
import com.draniktt.shadowgram.ui.components.TgTopBar
import com.draniktt.shadowgram.ui.components.ValueRow
import com.draniktt.shadowgram.ui.theme.TgTheme

@Composable
fun AccountsScreen(
    graph: AppGraph,
    onBack: () -> Unit,
    accountCount: Int,
) {
    val strings = LocalStrings.current
    val state by graph.accounts.state.collectAsState()
    val settings by graph.settings.values.collectAsState()
    var showLimit by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        TgTopBar(title = strings.accounts, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SettingsGroup(modifier = Modifier.padding(top = 8.dp)) {
                state.accounts.forEachIndexed { index, account ->
                    if (index > 0) DividerLine(startPadding = 68.dp)
                    AccountRow(
                        account = account,
                        active = account.id == (state.activeAccount?.id ?: 0L),
                        canDelete = state.accounts.size > 1,
                        onSelect = { graph.switchAccount(account.id) },
                        onDelete = { graph.removeAccount(account.id) },
                        activeLabel = strings.activeAccount,
                        deleteLabel = strings.deleteAccount,
                        fallbackTitle = "${strings.accounts} #${account.id}",
                    )
                }
            }

            SettingsGroup(modifier = Modifier.padding(top = 8.dp)) {
                ValueRow(
                    title = strings.addAccount,
                    value = "",
                    onClick = {
                        if (!settings.unlimitedAccounts && accountCount >= 1) {
                            showLimit = true
                        } else {
                            graph.addAccount()
                        }
                    },
                )
            }
            FooterText(strings.unlimitedAccountsFooter)
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showLimit) {
        AlertDialog(
            onDismissRequest = { showLimit = false },
            title = { Text(strings.addAccount) },
            text = { Text(strings.unlimitedAccountsNeeded) },
            confirmButton = {
                TextButton(onClick = { showLimit = false }) { Text(strings.close) }
            },
        )
    }
}

@Composable
private fun AccountRow(
    account: AccountRecord,
    active: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    activeLabel: String,
    deleteLabel: String,
    fallbackTitle: String,
) {
    val title = account.title.ifBlank { account.phone.ifBlank { fallbackTitle } }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(title, account.id, 44.dp)
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, color = TgTheme.colors.textPrimary, fontSize = 16.sp)
            if (account.phone.isNotBlank()) {
                Text(text = account.phone, color = TgTheme.colors.textSecondary, fontSize = 13.sp)
            }
        }
        if (active) {
            Icon(
                Icons.Filled.Check,
                contentDescription = activeLabel,
                tint = TgTheme.colors.accent,
                modifier = Modifier.size(20.dp),
            )
        }
        if (canDelete && !active) {
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = deleteLabel,
                    tint = TgTheme.colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
