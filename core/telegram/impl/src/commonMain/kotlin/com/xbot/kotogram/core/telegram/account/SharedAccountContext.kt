package com.xbot.kotogram.core.telegram.account

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.xbot.kotogram.core.telegram.extensions.isEnding
import com.xbot.kotogram.core.telegram.extensions.isLoginStep
import com.xbot.kotogram.core.telegram.extensions.isSignedIn
import io.xbot.tdlib.TdLib
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Adapted from TelegramUI's SharedAccountContext.
@Suppress("TooManyFunctions")
class SharedAccountContext internal constructor(
    private val appScope: CoroutineScope,
    private val tdLib: TdLib,
    private val accountManager: AccountManager,
    private val instances: TdlibInstances,
    private val cleanup: ManagedCleanupAccounts,
    private val unusedDirectories: UnusedAccountDirectories,
) : AccountRepository {
    val active: StateFlow<ActiveAccounts>
        field = MutableStateFlow(ActiveAccounts())

    @OptIn(ExperimentalCoroutinesApi::class)
    override val activeAccounts: StateFlow<ActiveAccountsWithInfo> = active
        .flatMapLatest { active ->
            val accounts = active.accounts.map { account ->
                account.isPremium.map { AccountWithInfo(account.id, account.userId, it) }
            }
            val withInfo = if (accounts.isEmpty()) flowOf(emptyList()) else combine(accounts) { it.toList() }
            withInfo.map { ActiveAccountsWithInfo(active.primary?.id, it) }
        }
        .stateIn(appScope, SharingStarted.Eagerly, ActiveAccountsWithInfo())

    override val maximumAvailableAccounts: StateFlow<Int> = activeAccounts
        .map { active -> if (active.accounts.any(AccountWithInfo::isPremium)) MAXIMUM_PREMIUM else MAXIMUM }
        .stateIn(appScope, SharingStarted.Eagerly, MAXIMUM)

    private val mutex = Mutex()
    private var records = AccountRecords()
    private val followed = mutableMapOf<AccountRecordId, Job>()
    private val accounts = mutableMapOf<AccountRecordId, Account>()
    private var auth: UnauthorizedAccount? = null
    private var authFollower: Job? = null

    fun start() {
        appScope.launch {
            tdLib.routeLogToKermit(TelegramApiConfig.TDLIB_LOG_VERBOSITY)
            unusedDirectories.remove(accountManager.records.first())
            cleanup.start()
            accountManager.records.collect { records -> mutex.withLock { reconcile(records) } }
        }
    }

    suspend fun closeAll() = instances.closeAll()

    // Workaround: TDLib leaves QR sign-in only through a log out, so a sign-in starts over in a new instance.
    override suspend fun restartAuth() {
        accountManager.transaction {
            removeAuth()
            createAuth()
        }
    }

    override suspend fun beginNewAuth(): Either<AccountError, Unit> {
        val accounts = active.value.accounts
        val maximum = if (accounts.any { it.isPremium.value }) MAXIMUM_PREMIUM else MAXIMUM
        if (accounts.size >= maximum) return AccountError.LimitReached.left()
        accountManager.transaction { if (currentAuth == null) createAuth() }
        return Unit.right()
    }

    override suspend fun cancelNewAuth() {
        if (active.value.accounts.isEmpty()) return
        accountManager.transaction { removeAuth() }
    }

    override suspend fun switchToAccount(id: AccountRecordId): Either<AccountError, Unit> {
        if (mutex.withLock { id !in accounts }) return AccountError.NotFound.left()
        accountManager.transaction { setCurrentId(id) }
        return Unit.right()
    }

    override suspend fun logoutFromAccount(id: AccountRecordId): Either<AccountError, Unit> {
        if (mutex.withLock { id !in followed }) return AccountError.NotFound.left()
        accountManager.transaction { logoutFromAccount(id) }
        return Unit.right()
    }

    private suspend fun reconcile(records: AccountRecords) {
        this.records = records
        val running = records.records.filterNot(AccountRecord::isLoggedOut).mapTo(HashSet()) { it.id }
        (followed.keys - running).forEach { id ->
            followed.remove(id)?.cancel()
            accounts.remove(id)
        }
        (running - followed.keys).forEach { id -> followed[id] = follow(id) }
        updateAuth(records)
        if (running.isEmpty() && records.currentAuth == null) {
            appScope.launch { accountManager.transaction { if (currentAuth == null) createAuth() } }
        }
        publish()
    }

    private fun follow(id: AccountRecordId): Job = appScope.launch {
        val instance = instances.open(id)
        val self = instance.koinScope.get<SelfUserOptions>()
        instance.authorizationState.collect { state ->
            when {
                state.isSignedIn -> {
                    val userId = self.userId.filterNotNull().first()
                    mutex.withLock {
                        if (id in followed && id !in accounts) {
                            accounts[id] = Account(instance, userId, self.isPremium)
                            publish()
                        }
                    }
                }

                state.isEnding || state.isLoginStep -> accountManager.transaction { logoutFromAccount(id) }
            }
        }
    }

    private fun publish() {
        val sortOrders = records.records.associate { it.id to it.sortOrder }
        val ordered = accounts.values.sortedBy { sortOrders[it.id] ?: Int.MAX_VALUE }
        val primary = records.currentId?.let(accounts::get) ?: ordered.firstOrNull()
        active.value = ActiveAccounts(primary, ordered, auth)
    }

    private suspend fun updateAuth(records: AccountRecords) {
        if (auth?.id == records.currentAuth?.id) return
        val previous = auth
        authFollower?.cancel()
        auth = records.currentAuth?.let { openAuth(it.id) }
        if (previous != null) {
            if (records.records.any { it.id == previous.id }) {
                instances.endSignIn(previous.id)
            } else {
                appScope.launch { instances.destroy(previous.id) }
            }
        }
    }

    private suspend fun openAuth(id: AccountRecordId): UnauthorizedAccount {
        val instance = instances.open(id, signIn = true)
        authFollower = appScope.launch {
            instance.authorizationState.collect { state ->
                when {
                    state.isSignedIn -> authorize(instance)
                    state.isEnding -> accountManager.transaction { if (currentAuth?.id == id) removeAuth() }
                }
            }
        }
        return UnauthorizedAccount(instance, checkNotNull(instances.signInScope(id)))
    }

    private suspend fun authorize(instance: TdlibInstance) {
        val userId = instance.koinScope.get<SelfUserOptions>().userId.filterNotNull().first()
        val existing = mutex.withLock { accounts.values.firstOrNull { it.userId == userId }?.id }
        accountManager.transaction {
            if (existing == null) {
                switchToAuthorizedAccount(instance.id)
            } else {
                // Adapted from Telegram X: a user already signed in is switched to, and the new session logs out.
                updateRecord(instance.id) { AccountRecord(instance.id, [AccountRecordAttribute.LoggedOut]) }
                setCurrentId(existing)
                removeAuth()
            }
        }
    }

    private companion object {
        // Copied from Telegram for iOS's AccountUtils: maximumNumberOfAccounts, maximumPremiumNumberOfAccounts.
        const val MAXIMUM = 3
        const val MAXIMUM_PREMIUM = 4
    }
}
