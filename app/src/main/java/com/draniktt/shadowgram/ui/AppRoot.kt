package com.draniktt.shadowgram.ui

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.draniktt.shadowgram.AppGraph
import com.draniktt.shadowgram.data.model.AuthState
import com.draniktt.shadowgram.data.settings.AccountStore
import com.draniktt.shadowgram.ui.accounts.AccountsScreen
import com.draniktt.shadowgram.ui.auth.AuthScreen
import com.draniktt.shadowgram.ui.auth.SetupScreen
import com.draniktt.shadowgram.ui.auth.TdlibMissingScreen
import com.draniktt.shadowgram.ui.chat.ChatScreen
import com.draniktt.shadowgram.ui.chatlist.ChatsScreen
import com.draniktt.shadowgram.ui.components.findActivity
import com.draniktt.shadowgram.ui.edits.EditHistoryScreen
import com.draniktt.shadowgram.ui.profile.ProfileScreen
import com.draniktt.shadowgram.ui.settings.ExtraSettingsCategoryScreen
import com.draniktt.shadowgram.ui.settings.ExtraSettingsRootScreen
import com.draniktt.shadowgram.ui.settings.GhostModeScreen
import com.draniktt.shadowgram.ui.settings.SettingsScreen
import com.draniktt.shadowgram.ui.settings.AutoReactionScreen
import com.draniktt.shadowgram.ui.theme.TgTheme

@Composable
fun AppRoot(graph: AppGraph) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val credentials by graph.credentials.collectAsState()
    val repository by graph.repository.collectAsState()
    val authState = graph.auth.collectAsState().value
    val settings by graph.settings.values.collectAsState()
    val accounts by graph.accounts.state.collectAsState()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val routeChatId = backStackEntry?.arguments?.getLong("chatId") ?: 0L

    val captureProtection = settings.needsCaptureProtection ||
        (routeChatId != 0L && settings.isPrivateChat(routeChatId))

    LaunchedEffect(captureProtection) {
        val window = activity?.window ?: return@LaunchedEffect
        if (captureProtection) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(TgTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        when {
            !graph.tdlibAvailable -> TdlibMissingScreen(graph.tdlibError)

            credentials == null -> SetupScreen(onSave = { apiId, apiHash -> graph.setCredentials(apiId, apiHash) })

            authState !is AuthState.Ready || repository == null -> AuthScreen(
                graph = graph,
                authState = authState,
            )

            else -> {
                val repo = repository ?: return@Box
                NavHost(navController = navController, startDestination = "chats") {
                    composable("chats") {
                        ChatsScreen(
                            graph = graph,
                            repository = repo,
                            onOpenChat = { chatId -> navController.navigate("chat/$chatId") },
                            onOpenSettings = { navController.navigate("settings") },
                        )
                    }

                    composable(
                        route = "chat/{chatId}",
                        arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
                    ) { entry ->
                        val chatId = entry.arguments?.getLong("chatId") ?: return@composable
                        ChatScreen(
                            graph = graph,
                            repository = repo,
                            chatId = chatId,
                            onBack = { navController.popBackStack() },
                            onOpenProfile = { navController.navigate("profile/$chatId") },
                            onOpenEditHistory = { messageId ->
                                navController.navigate("edits/$chatId/$messageId")
                            },
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            graph = graph,
                            repository = repo,
                            onBack = { navController.popBackStack() },
                            onOpenExtraSettings = { navController.navigate("extra") },
                            onOpenAccounts = { navController.navigate("accounts") },
                            onOpenMyProfile = {
                                val me = repo.me.value
                                if (me != null) {
                                    repo.openById(me.id)
                                    navController.navigate("chats")
                                }
                            },
                        )
                    }

                    composable("extra") {
                        ExtraSettingsRootScreen(
                            graph = graph,
                            onBack = { navController.popBackStack() },
                            onOpenCategory = { key -> navController.navigate("extra/$key") },
                        )
                    }

                    composable(
                        route = "extra/{category}",
                        arguments = listOf(navArgument("category") { type = NavType.StringType }),
                    ) { entry ->
                        ExtraSettingsCategoryScreen(
                            graph = graph,
                            category = entry.arguments?.getString("category").orEmpty(),
                            onBack = { navController.popBackStack() },
                            onOpenGhostMode = { navController.navigate("ghost") },
                            onOpenAutoReactions = { navController.navigate("autoReactions") },
                        )
                    }

                    composable("ghost") {
                        GhostModeScreen(graph = graph, onBack = { navController.popBackStack() })
                    }

                    composable("autoReactions") {
                        AutoReactionScreen(
                            graph = graph,
                            repository = repo,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("accounts") {
                        AccountsScreen(
                            graph = graph,
                            onBack = { navController.popBackStack() },
                            accountCount = accounts.accounts.size,
                        )
                    }

                    composable(
                        route = "profile/{chatId}",
                        arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
                    ) { entry ->
                        val chatId = entry.arguments?.getLong("chatId") ?: return@composable
                        ProfileScreen(
                            graph = graph,
                            repository = repo,
                            chatId = chatId,
                            onBack = { navController.popBackStack() },
                            onOpenChat = {
                                navController.navigate("chat/$chatId") {
                                    popUpTo("chats")
                                }
                            },
                        )
                    }

                    composable(
                        route = "edits/{chatId}/{messageId}",
                        arguments = listOf(
                            navArgument("chatId") { type = NavType.LongType },
                            navArgument("messageId") { type = NavType.LongType },
                        ),
                    ) { entry ->
                        EditHistoryScreen(
                            graph = graph,
                            repository = repo,
                            chatId = entry.arguments?.getLong("chatId") ?: 0L,
                            messageId = entry.arguments?.getLong("messageId") ?: 0L,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}

/** Keeps the compiler honest about the unused constant used by the accounts screen. */
internal val defaultAccountId: Long = AccountStore.DEFAULT_ACCOUNT_ID
