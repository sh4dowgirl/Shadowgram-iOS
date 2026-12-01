package com.draniktt.shadowgram.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draniktt.shadowgram.AppGraph
import com.draniktt.shadowgram.data.model.AuthState
import com.draniktt.shadowgram.ui.LocalStrings
import com.draniktt.shadowgram.ui.components.InfoScreen
import com.draniktt.shadowgram.ui.components.LoadingScreen
import com.draniktt.shadowgram.ui.theme.TgTheme
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun TdlibMissingScreen(error: String) {
    val strings = LocalStrings.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        InfoScreen(
            title = strings.tdlibMissingTitle,
            message = strings.tdlibMissingBody + "\n\n" + error,
        )
    }
}

@Composable
fun SetupScreen(onSave: (Int, String) -> Unit) {
    val strings = LocalStrings.current
    var apiId by rememberSaveable { mutableStateOf("") }
    var apiHash by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(40.dp))
        Text(
            text = "Shadowgram",
            color = TgTheme.colors.textPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = strings.setupBody,
            color = TgTheme.colors.textSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = apiId,
            onValueChange = { apiId = it.filter { char -> char.isDigit() } },
            label = { Text(strings.apiIdLabel) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = apiHash,
            onValueChange = { apiHash = it.trim() },
            label = { Text(strings.apiHashLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error!!, color = TgTheme.colors.destructive, fontSize = 13.sp)
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val id = apiId.toIntOrNull()
                if (id == null) {
                    error = strings.invalidCredentials
                } else if (apiHash.isBlank()) {
                    error = strings.invalidCredentials
                } else {
                    onSave(id, apiHash)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = TgTheme.colors.accent),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(strings.save, fontSize = 16.sp)
        }
    }
}

@Composable
fun AuthScreen(graph: AppGraph, authState: AuthState) {
    val strings = LocalStrings.current
    val repository by graph.repository.collectAsState()
    val repo = repository
    val errorFlow = remember(repo) { repo?.error ?: MutableStateFlow<String?>(null) }
    val error by errorFlow.collectAsState()

    var value by rememberSaveable(authState::class.simpleName) { mutableStateOf("") }

    Box(Modifier.fillMaxSize()) {
        when (authState) {
            AuthState.Booting, AuthState.WaitTdlibParameters -> LoadingScreen(
                text = strings.connectionConnecting,
                details = error,
            )

            AuthState.WaitPhoneNumber -> AuthForm(
                title = strings.phoneTitle,
                subtitle = strings.setupBody,
                value = value,
                onValueChange = { value = it },
                placeholder = strings.phoneHint,
                keyboardType = KeyboardType.Phone,
                actionLabel = strings.continueLabel,
                error = error,
                onAction = {
                    repo?.clearError()
                    repo?.submitPhoneNumber(value)
                },
            )

            is AuthState.WaitCode -> AuthForm(
                title = strings.codeTitle,
                subtitle = listOfNotNull(
                    authState.hint?.let { "${strings.codeSentTo} $it" },
                    strings.hintLabel,
                ).firstOrNull(),
                value = value,
                onValueChange = { value = it.filter { char -> char.isDigit() } },
                placeholder = strings.codeHint,
                keyboardType = KeyboardType.NumberPassword,
                actionLabel = strings.signIn,
                error = error,
                onAction = { repo?.submitCode(value) },
            )

            is AuthState.WaitPassword -> AuthForm(
                title = strings.passwordTitle,
                subtitle = authState.hint?.let { "${strings.hintLabel}: $it" },
                value = value,
                onValueChange = { value = it },
                placeholder = strings.passwordHint,
                keyboardType = KeyboardType.Password,
                isPassword = true,
                actionLabel = strings.signIn,
                error = error,
                onAction = { repo?.submitPassword(value) },
            )

            AuthState.WaitRegistration -> InfoScreen(
                title = strings.phoneTitle,
                message = strings.setupBody,
            )

            AuthState.WaitOtherDevice -> LoadingScreen(strings.connectionConnecting)

            is AuthState.Failed -> InfoScreen(
                title = strings.errorPrefix,
                message = authState.message,
            )

            is AuthState.Closed -> InfoScreen(
                title = strings.logOut,
                message = authState.message ?: strings.connectionOffline,
            )

            AuthState.Ready -> LoadingScreen(strings.loading)
        }
    }
}

@Composable
private fun AuthForm(
    title: String,
    subtitle: String?,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    actionLabel: String,
    error: String?,
    onAction: () -> Unit,
    isPassword: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            color = TgTheme.colors.textPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                color = TgTheme.colors.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            singleLine = true,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error, color = TgTheme.colors.destructive, fontSize = 13.sp)
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onAction,
            enabled = value.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = TgTheme.colors.accent),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(actionLabel, fontSize = 16.sp)
        }
    }
}
