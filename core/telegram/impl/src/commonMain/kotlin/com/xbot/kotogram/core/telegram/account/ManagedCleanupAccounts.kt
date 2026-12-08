package com.xbot.kotogram.core.telegram.account

import com.xbot.kotogram.core.telegram.extensions.isLoginStep
import com.xbot.kotogram.core.telegram.extensions.isSignedIn
import com.xbot.kotogram.core.telegram.extensions.request
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AuthorizationStateWaitTdlibParameters
import io.xbot.tdlib.api.Destroy
import io.xbot.tdlib.api.LogOut
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Adapted from TelegramCore's managedCleanupAccounts; TDLib itself resumes a log out after a restart.
@Inject
@SingleIn(AppScope::class)
class ManagedCleanupAccounts(
    @ForScope(AppScope::class) private val appScope: CoroutineScope,
    private val accountManager: AccountManager,
    private val instances: TdlibInstances,
    private val directories: AccountDirectories,
) {
    private val cleaning = mutableSetOf<AccountRecordId>()

    fun start() {
        appScope.launch {
            accountManager.records.collect { records ->
                records.records
                    .filter { it.isLoggedOut && cleaning.add(it.id) }
                    .forEach { record -> appScope.launch { cleanup(record.id) } }
            }
        }
    }

    private suspend fun cleanup(id: AccountRecordId) {
        val graph = instances.open(id)
        val state = graph.client.authorizationState.first { it != null && it !is AuthorizationStateWaitTdlibParameters }
        when {
            state.isSignedIn -> graph.client.request(LogOut)
            state.isLoginStep -> graph.client.request(Destroy)
        }
        graph.futureLoginTokens.awaitClosed()
        instances.releaseClosed(id)
        directories.delete(id)
        accountManager.transaction { updateRecord(id) { null } }
    }
}
