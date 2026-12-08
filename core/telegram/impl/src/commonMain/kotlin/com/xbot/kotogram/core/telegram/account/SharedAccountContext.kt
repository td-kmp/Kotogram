package com.xbot.kotogram.core.telegram.account

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.core.telegram.extensions.isLoginStep
import com.xbot.kotogram.core.telegram.extensions.isSignedIn
import com.xbot.kotogram.core.telegram.extensions.view
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.api.AuthorizationStateClosed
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
@Inject
@ExposeImplBinding
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SharedAccountContext(
    @ForScope(AppScope::class) private val appScope: CoroutineScope,
    private val tdLib: TdLib,
    private val accountManager: AccountManager,
    private val instances: TdlibInstances,
    private val cleanup: ManagedCleanupAccounts,
    private val recovery: AccountRecovery,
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
    private val unopened = mutableSetOf<AccountRecordId>()
    private var isLoaded = false
    private var auth: UnauthorizedAccount? = null
    private var authFollower: Job? = null

    fun start() {
        appScope.launch {
            tdLib.routeLogToKermit(TelegramApiConfig.TDLIB_LOG_VERBOSITY)
            recovery.recover(accountManager.records.first())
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
            unopened.remove(id)
        }
        (running - followed.keys).forEach { id -> followed[id] = follow(id) }
        updateAuth(records)
        if (running.isEmpty() && records.currentAuth == null) {
            appScope.launch { accountManager.transaction { if (currentAuth == null) createAuth() } }
        }
        publish()
    }

    private fun follow(id: AccountRecordId): Job = appScope.launch {
        val graph = instances.open(id)
        val self = graph.selfUserOptions
        launch {
            graph.awaitLoggedOut()
            accountManager.transaction { logoutFromAccount(id) }
        }
        graph.client.authorizationState.collect { state ->
            when {
                state.isSignedIn -> {
                    val userId = self.userId.filterNotNull().first()
                    mutex.withLock {
                        if (id in followed && id !in accounts) {
                            accounts[id] = Account(graph, userId, self.isPremium)
                            publish()
                        }
                    }
                }

                state.isLoginStep -> accountManager.transaction { logoutFromAccount(id) }

                state is AuthorizationStateClosed -> mutex.withLock {
                    if (id in followed && id !in accounts && unopened.add(id)) publish()
                }
            }
        }
    }

    // Adapted from TelegramUI's SharedAccountContextImpl: at a cold start the current account first, the rest together.
    private fun publish() {
        val sortOrders = records.records.associate { it.id to it.sortOrder }
        val ordered = accounts.values.sortedBy { sortOrders[it.id] ?: Int.MAX_VALUE }
        if (followed.keys.all { it in accounts || it in unopened }) isLoaded = true
        val currentId = records.currentId
        val isCurrentOpening = currentId != null && currentId in followed && currentId !in unopened
        val primary = currentId?.let(accounts::get) ?: when {
            isCurrentOpening -> active.value.primary?.takeIf { it.id in accounts }
            isLoaded -> ordered.firstOrNull()
            else -> null
        }
        active.value = ActiveAccounts(primary, if (isLoaded) ordered else listOfNotNull(primary), auth)
    }

    private suspend fun AccountGraph.awaitLoggedOut() {
        store.view { it.options.loggedOut }.first { it }
    }

    private suspend fun updateAuth(records: AccountRecords) {
        if (auth?.id == records.currentAuth?.id) return
        val previous = auth
        authFollower?.cancel()
        auth = records.currentAuth?.let { openAuth(it.id) }
        if (previous != null && records.records.none { it.id == previous.id }) {
            appScope.launch { instances.destroy(previous.id) }
        }
    }

    private suspend fun openAuth(id: AccountRecordId): UnauthorizedAccount {
        val graph = instances.open(id)
        authFollower = appScope.launch {
            launch {
                graph.awaitLoggedOut()
                accountManager.transaction { if (currentAuth?.id == id) removeAuth() }
            }
            graph.client.authorizationState.collect { state -> if (state.isSignedIn) authorize(graph) }
        }
        return UnauthorizedAccount(graph)
    }

    private suspend fun authorize(graph: AccountGraph) {
        val userId = graph.selfUserOptions.userId.filterNotNull().first()
        val existing = mutex.withLock { accounts.values.firstOrNull { it.userId == userId }?.id }
        accountManager.transaction {
            if (existing == null) {
                switchToAuthorizedAccount(graph.id)
            } else {
                // Adapted from Telegram X: a user already signed in is switched to, and the new session logs out.
                updateRecord(graph.id) { AccountRecord(graph.id, [AccountRecordAttribute.LoggedOut]) }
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
