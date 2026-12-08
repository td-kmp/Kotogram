package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStore
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.core.telegram.extensions.alreadySignedIn
import com.xbot.kotogram.core.telegram.extensions.authorizationState
import com.xbot.kotogram.core.telegram.extensions.destroy
import com.xbot.kotogram.core.telegram.extensions.isLoginStep
import com.xbot.kotogram.core.telegram.extensions.isSignedIn
import com.xbot.kotogram.core.telegram.extensions.logOut
import com.xbot.kotogram.core.telegram.extensions.loggedOut
import com.xbot.kotogram.core.telegram.extensions.removed
import com.xbot.kotogram.core.telegram.extensions.running
import com.xbot.kotogram.core.telegram.extensions.signedIn
import com.xbot.kotogram.core.telegram.extensions.stillSignedIn
import com.xbot.kotogram.core.telegram.extensions.unusedId
import com.xbot.kotogram.core.telegram.extensions.withCurrent
import com.xbot.kotogram.core.telegram.extensions.withLoginToken
import com.xbot.kotogram.core.telegram.extensions.withNewSignIn
import com.xbot.kotogram.core.telegram.extensions.withSignIn
import com.xbot.kotogram.core.telegram.extensions.withoutSignIn
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ExposeImplBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.api.AuthorizationState
import io.xbot.tdlib.api.AuthorizationStateClosed
import io.xbot.tdlib.api.AuthorizationStateLoggingOut
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

// Adapted from TelegramUI's SharedAccountContext and TelegramCore's managedCleanupAccounts.
@Suppress("TooManyFunctions")
@Inject
@ExposeImplBinding
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class Accounts(
    @ForScope(AppScope::class) appScope: CoroutineScope,
    private val registry: DataStore<AccountRecords>,
    private val tdLib: TdLib,
    private val graphs: AccountGraph.Factory,
    private val recovery: AccountRecovery,
    private val directories: AccountDirectories,
) : AccountRepository {
    val active: StateFlow<ActiveAccounts>
        field = MutableStateFlow(ActiveAccounts())

    @OptIn(ExperimentalCoroutinesApi::class)
    override val activeAccounts: StateFlow<ActiveAccountsWithInfo> = active
        .flatMapLatest { active ->
            val accounts = active.accounts.map { account ->
                account.graph.selfUserOptions.isPremium.map { AccountWithInfo(account.id, account.userId, it) }
            }
            val withInfo = if (accounts.isEmpty()) flowOf(emptyList()) else combine(accounts) { it.toList() }
            withInfo.map { ActiveAccountsWithInfo(active.primary?.id, it) }
        }
        .stateIn(appScope, SharingStarted.Eagerly, ActiveAccountsWithInfo())

    override val maximumAvailableAccounts: StateFlow<Int> = activeAccounts
        .map { active -> if (active.accounts.any(AccountWithInfo::isPremium)) MAXIMUM_PREMIUM else MAXIMUM }
        .stateIn(appScope, SharingStarted.Eagerly, MAXIMUM)

    private val confined = Dispatchers.Default.limitedParallelism(1)
    private val scope = CoroutineScope(
        appScope.coroutineContext + SupervisorJob(appScope.coroutineContext[Job]) + confined,
    )
    private val opened = HashMap<AccountRecordId, OpenAccount>()
    private val closing = HashSet<AccountGraph>()
    private var records: AccountRecords? = null
    private var isLoaded = false

    fun start() {
        scope.launch {
            tdLib.routeLogToKermit(TelegramApiConfig.TDLIB_LOG_VERBOSITY)
            for (graph in recovery.recover(registry.data.first())) opened[graph.id] = follow(graph)
            registry.data.collect(::reconcile)
        }
    }

    // Workaround: the desktop JVM crashes if it exits while TDLib waits in td_receive.
    suspend fun closeAll() = withContext(confined) {
        scope.coroutineContext.cancelChildren()
        val toClose = opened.values.map(OpenAccount::graph) + closing
        withTimeoutOrNull(CLOSE_ALL_TIMEOUT) {
            coroutineScope { toClose.forEach { launch { it.client.close() } } }
        }
        toClose.forEach(AccountGraph::close)
    }

    // Workaround: TDLib leaves QR sign-in only through a log out, so a sign-in starts over in a new instance.
    override suspend fun restartAuth() {
        registry.updateData { it.withSignIn(it.unusedId()) }
    }

    override suspend fun beginNewAuth(): Either<AccountError, Unit> {
        val accounts = active.value.accounts
        val maximum = if (accounts.any { it.graph.selfUserOptions.isPremium.value }) MAXIMUM_PREMIUM else MAXIMUM
        if (accounts.size >= maximum) return AccountError.LimitReached.left()
        registry.updateData { it.withNewSignIn() }
        return Unit.right()
    }

    override suspend fun cancelNewAuth() {
        if (active.value.accounts.isNotEmpty()) registry.updateData { it.withoutSignIn() }
    }

    override suspend fun switchToAccount(id: AccountRecordId): Either<AccountError, Unit> {
        if (active.value.accounts.none { it.id == id }) return AccountError.NotFound.left()
        registry.updateData { it.withCurrent(id) }
        return Unit.right()
    }

    override suspend fun logoutFromAccount(id: AccountRecordId): Either<AccountError, Unit> {
        val account = active.value.accounts.firstOrNull { it.id == id } ?: return AccountError.NotFound.left()
        account.graph.logOut()
        return Unit.right()
    }

    private suspend fun reconcile(records: AccountRecords) {
        this.records = records
        val ids = records.records.map(AccountRecord::id) + listOfNotNull(records.currentAuth?.id)
        val gone = (opened.keys - ids.toSet()).mapNotNull(opened::remove)
        for (id in ids) {
            if (id !in opened) opened[id] = follow(graphs.create(id, TdClient.create(tdLib)))
        }
        publish()
        gone.forEach(::close)
        beginSignInIfNone()
    }

    private fun follow(graph: AccountGraph): OpenAccount {
        val entry = OpenAccount(graph)
        entry.follower = scope.launch { graph.authorizationState.filterNotNull().collect { onState(entry, it) } }
        return entry
    }

    private suspend fun onState(
        entry: OpenAccount,
        state: AuthorizationState,
    ) {
        val id = entry.graph.id
        val current = registry.data.first()
        val record = current.records.firstOrNull { it.id == id }
        when {
            state.isSignedIn -> onSignedIn(entry)

            state.isLoginStep && record != null -> registry.updateData { it.removed(id) }

            state is AuthorizationStateLoggingOut -> registry.updateData {
                if (it.currentAuth?.id == id) it.withoutSignIn() else it.loggedOut(id)
            }

            state is AuthorizationStateClosed -> onClosed(entry, record)
        }
        beginSignInIfNone()
    }

    private suspend fun onSignedIn(entry: OpenAccount) {
        val graph = entry.graph
        val userId = graph.selfUserOptions.userId.filterNotNull().first()
        val current = registry.data.first()
        val record = current.records.firstOrNull { it.id == graph.id }
        when {
            current.currentAuth?.id == graph.id -> promote(entry, userId, current)

            record != null -> {
                if (record.isLoggedOut) {
                    Logger.w { "Account ${graph.id.value} was marked logged out, but TDLib is signed in, so it stays" }
                    registry.updateData { it.stillSignedIn(graph.id) }
                }
                entry.account = Account(graph, userId)
                publish()
            }
        }
    }

    private suspend fun promote(
        entry: OpenAccount,
        userId: Long,
        current: AccountRecords,
    ) {
        val id = entry.graph.id
        val running = current.running.mapTo(HashSet(), AccountRecord::id)
        val existing = opened.values.firstOrNull { it.account?.userId == userId && it.graph.id in running }
        if (existing == null) entry.account = Account(entry.graph, userId) else entry.graph.logOut()
        registry.updateData {
            when {
                it.currentAuth?.id != id -> it
                existing == null -> it.signedIn(id)
                else -> it.alreadySignedIn(id, existing.graph.id)
            }
        }
    }

    private suspend fun onClosed(
        entry: OpenAccount,
        record: AccountRecord?,
    ) {
        val options = entry.graph.store.state.value.options
        if (record != null && options.loggedOut) {
            registry.updateData { it.withLoginToken(options.authenticationToken).removed(entry.graph.id) }
        } else {
            entry.account = null
            entry.isClosed = true
            publish()
            entry.graph.close()
        }
    }

    private fun beginSignInIfNone() {
        val records = records ?: return
        val isLogOutUnconfirmed = records.records.any { record ->
            val state = opened[record.id]?.graph?.authorizationState?.value
            record.isLoggedOut && state !is AuthorizationStateLoggingOut && state !is AuthorizationStateClosed
        }
        if (records.running.isEmpty() && records.currentAuth == null && !isLogOutUnconfirmed) {
            scope.launch { registry.updateData { if (it.running.isEmpty()) it.withNewSignIn() else it } }
        }
    }

    // Adapted from TelegramUI's SharedAccountContextImpl: at a cold start the current account first, the rest together.
    private fun publish() {
        val records = this.records ?: return
        val running = records.running.sortedBy(AccountRecord::sortOrder)
        val ready = running.mapNotNull { opened[it.id]?.account }
        val isSettled = running.all { record -> opened[record.id]?.let { it.account != null || it.isClosed } == true }
        if (isSettled) isLoaded = true
        val currentId = records.currentId
        val isCurrentOpening = running.any { it.id == currentId } && currentId?.let(opened::get)?.isClosed != true
        val primary = ready.firstOrNull { it.id == currentId } ?: when {
            isCurrentOpening -> active.value.primary?.takeIf { it in ready }
            isLoaded -> ready.firstOrNull()
            else -> null
        }
        val signIn = records.currentAuth?.let { opened[it.id]?.graph }
        active.value = ActiveAccounts(primary, if (isLoaded) ready else listOfNotNull(primary), signIn)
    }

    private fun close(entry: OpenAccount) {
        entry.follower.cancel()
        closing += entry.graph
        scope.launch {
            entry.graph.destroy()
            directories.delete(entry.graph.id)
            closing -= entry.graph
        }
    }

    private companion object {
        // Copied from Telegram for iOS's AccountUtils: maximumNumberOfAccounts, maximumPremiumNumberOfAccounts.
        const val MAXIMUM = 3
        const val MAXIMUM_PREMIUM = 4
        val CLOSE_ALL_TIMEOUT = 3.seconds
    }
}
