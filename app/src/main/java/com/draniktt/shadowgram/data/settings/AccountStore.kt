package com.draniktt.shadowgram.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
data class AccountRecord(
    val id: Long,
    val title: String = "",
    val phone: String = "",
    val avatarFileId: Int? = null,
)

data class AccountsState(
    val accounts: List<AccountRecord> = emptyList(),
    val activeAccountId: Long = 0L,
    val apiId: Int = 0,
    val apiHash: String = "",
) {
    val activeAccount: AccountRecord?
        get() = accounts.firstOrNull { it.id == activeAccountId } ?: accounts.firstOrNull()

    val hasCredentials: Boolean get() = apiId != 0 && apiHash.isNotBlank()
}

/**
 * Accounts plus the Telegram application credentials.
 *
 * Each account gets its own TDLib database directory, so switching accounts is
 * just "close the client, open another one" — and "unlimited accounts" is a limit
 * enforced by the UI, not by the storage layer.
 */
class AccountStore(
    private val dataStore: DataStore<Preferences>,
    private val scope: CoroutineScope,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false }
    private val accountsSerializer = ListSerializer(AccountRecord.serializer())

    private val accountsKey = stringPreferencesKey("accounts_json")
    private val activeKey = stringPreferencesKey("active_account_id")
    private val apiIdKey = stringPreferencesKey("api_id")
    private val apiHashKey = stringPreferencesKey("api_hash")

    val state: StateFlow<AccountsState> = dataStore.data
        .map { preferences ->
            AccountsState(
                accounts = decodeAccounts(preferences[accountsKey]),
                activeAccountId = preferences[activeKey]?.toLongOrNull() ?: 0L,
                apiId = preferences[apiIdKey]?.toIntOrNull() ?: 0,
                apiHash = preferences[apiHashKey].orEmpty(),
            )
        }
        .stateIn(
            scope,
            SharingStarted.Eagerly,
            AccountsState(accounts = listOf(AccountRecord(id = DEFAULT_ACCOUNT_ID)), activeAccountId = DEFAULT_ACCOUNT_ID),
        )

    val current: AccountsState get() = state.value

    fun setCredentials(apiId: Int, apiHash: String) {
        scope.launch {
            dataStore.edit { preferences ->
                preferences[apiIdKey] = apiId.toString()
                preferences[apiHashKey] = apiHash
            }
        }
    }

    /** Makes sure at least one account slot exists and that one of them is active. */
    fun ensureDefaultAccount() {
        scope.launch {
            dataStore.edit { preferences ->
                val accounts = decodeAccounts(preferences[accountsKey]).toMutableList()
                if (accounts.isEmpty()) {
                    accounts += AccountRecord(id = DEFAULT_ACCOUNT_ID)
                }
                preferences[accountsKey] = json.encodeToString(accountsSerializer, accounts)
                val active = preferences[activeKey]?.toLongOrNull()
                if (active == null || accounts.none { it.id == active }) {
                    preferences[activeKey] = accounts.first().id.toString()
                }
            }
        }
    }

    /** Creates the next free account slot and makes it active. */
    fun addAccount(): Long {
        val nextId = (current.accounts.maxOfOrNull { it.id } ?: 0L) + 1L
        scope.launch {
            dataStore.edit { preferences ->
                val accounts = decodeAccounts(preferences[accountsKey]) + AccountRecord(id = nextId)
                preferences[accountsKey] = json.encodeToString(accountsSerializer, accounts)
                preferences[activeKey] = nextId.toString()
            }
        }
        return nextId
    }

    fun setActive(accountId: Long) {
        scope.launch {
            dataStore.edit { it[activeKey] = accountId.toString() }
        }
    }

    fun removeAccount(accountId: Long) {
        scope.launch {
            dataStore.edit { preferences ->
                val accounts = decodeAccounts(preferences[accountsKey]).filterNot { it.id == accountId }
                val result = accounts.ifEmpty { listOf(AccountRecord(id = DEFAULT_ACCOUNT_ID)) }
                preferences[accountsKey] = json.encodeToString(accountsSerializer, result)
                if (preferences[activeKey]?.toLongOrNull() == accountId) {
                    preferences[activeKey] = result.first().id.toString()
                }
            }
        }
    }

    fun updateAccount(accountId: Long, transform: (AccountRecord) -> AccountRecord) {
        scope.launch {
            dataStore.edit { preferences ->
                val accounts = decodeAccounts(preferences[accountsKey]).map { account ->
                    if (account.id == accountId) transform(account) else account
                }
                preferences[accountsKey] = json.encodeToString(accountsSerializer, accounts)
            }
        }
    }

    private fun decodeAccounts(raw: String?): List<AccountRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString(accountsSerializer, raw) }.getOrDefault(emptyList())
    }

    companion object {
        const val DEFAULT_ACCOUNT_ID = 1L
        /** Accounts beyond the first need the "Unlimited Accounts" switch. */
        const val FREE_ACCOUNT_LIMIT = 1
    }
}
