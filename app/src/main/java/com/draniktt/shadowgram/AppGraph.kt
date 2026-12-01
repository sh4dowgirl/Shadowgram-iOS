package com.draniktt.shadowgram

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.draniktt.shadowgram.data.TelegramRepository
import com.draniktt.shadowgram.data.archive.MessageArchive
import com.draniktt.shadowgram.data.model.AuthState
import com.draniktt.shadowgram.data.settings.AccountStore
import com.draniktt.shadowgram.data.settings.SettingsStore
import com.draniktt.shadowgram.td.TdNative
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ApiCredentials(val apiId: Int, val apiHash: String)

/**
 * Hand-rolled dependency graph: small enough not to need a DI framework.
 *
 * It also owns the TDLib session: exactly one client is alive at a time, for the
 * active account. Switching an account closes that client and opens the next one,
 * which is what makes "unlimited accounts" possible without keeping N sockets open.
 */
class AppGraph(context: Context) {

    private val appContext: Context = context.applicationContext

    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = scope,
        produceFile = { appContext.preferencesDataStoreFile("shadowgram_prefs") },
    )

    val settings = SettingsStore(dataStore, scope)
    val accounts = AccountStore(dataStore, scope)
    val archive = MessageArchive(appContext, scope)

    val tdlibAvailable: Boolean = TdNative.get() != null
    val tdlibError: String = TdNative.lastError()

    private val buildApiId: Int = BuildConfig.TD_API_ID.trim().toIntOrNull() ?: 0
    private val buildApiHash: String = BuildConfig.TD_API_HASH.trim()

    val credentials: StateFlow<ApiCredentials?> = accounts.state
        .map { state ->
            val id = if (buildApiId != 0) buildApiId else state.apiId.takeIf { it != 0 }
            val hash = if (buildApiHash.isNotBlank()) buildApiHash else state.apiHash.takeIf { it.isNotBlank() }
            if (id != null && hash != null) ApiCredentials(id, hash) else null
        }
        .stateIn(scope, SharingStarted.Eagerly, initialCredentials())

    private val _repository = MutableStateFlow<TelegramRepository?>(null)
    val repository: StateFlow<TelegramRepository?> = _repository.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val auth: StateFlow<AuthState> = repository
        .flatMapLatest { repo -> repo?.auth ?: flowOf(AuthState.Booting) }
        .stateIn(scope, SharingStarted.Eagerly, AuthState.Booting)

    private var sessionAccountId: Long = 0L
    private var sessionCredentials: ApiCredentials? = null

    init {
        accounts.ensureDefaultAccount()
        scope.launch {
            combine(credentials, accounts.state) { creds, state -> creds to (state.activeAccount?.id ?: 0L) }
                .distinctUntilChanged()
                .collect { (creds, accountId) -> syncSession(creds, accountId) }
        }
        scope.launch {
            repository.collectLatest { repo ->
                repo ?: return@collectLatest
                repo.me.collect { me ->
                    if (me != null && sessionAccountId != 0L) {
                        accounts.updateAccount(sessionAccountId) { account ->
                            account.copy(
                                title = account.title.ifBlank { me.displayName },
                                phone = me.phoneNumber ?: account.phone,
                                avatarFileId = me.photoFileId ?: account.avatarFileId,
                            )
                        }
                    }
                }
            }
        }
    }

    fun setCredentials(apiId: Int, apiHash: String) {
        accounts.setCredentials(apiId, apiHash)
    }

    fun addAccount(): Long = accounts.addAccount()

    fun switchAccount(accountId: Long) = accounts.setActive(accountId)

    fun removeAccount(accountId: Long) = accounts.removeAccount(accountId)

    fun shutdown() {
        _repository.value?.destroy()
        _repository.value = null
    }

    private fun initialCredentials(): ApiCredentials? =
        if (buildApiId != 0 && buildApiHash.isNotBlank()) {
            ApiCredentials(buildApiId, buildApiHash)
        } else {
            null
        }

    private fun syncSession(creds: ApiCredentials?, accountId: Long) {
        if (!tdlibAvailable || creds == null || accountId == 0L) {
            _repository.value?.destroy()
            _repository.value = null
            sessionAccountId = 0L
            sessionCredentials = null
            return
        }
        if (sessionAccountId == accountId && sessionCredentials == creds && _repository.value != null) return
        _repository.value?.destroy()
        sessionAccountId = accountId
        sessionCredentials = creds
        val repo = TelegramRepository(
            context = appContext,
            scope = scope,
            settings = settings,
            archive = archive,
            apiId = creds.apiId,
            apiHash = creds.apiHash,
            accountId = accountId,
        )
        _repository.value = repo
        repo.start()
    }
}
