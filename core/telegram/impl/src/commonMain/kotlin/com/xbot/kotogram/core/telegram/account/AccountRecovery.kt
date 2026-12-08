package com.xbot.kotogram.core.telegram.account

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.extensions.isLoginStep
import com.xbot.kotogram.core.telegram.extensions.isSignedIn
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AuthorizationStateClosed
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

// Adapted from Unigram's LifetimeService: a directory goes only after TDLib has opened it and said it isn't signed in.
@Inject
@SingleIn(AppScope::class)
class AccountRecovery(
    private val directories: AccountDirectories,
    private val instances: TdlibInstances,
    private val accountManager: AccountManager,
) {
    suspend fun recover(records: AccountRecords) {
        val named = records.records.mapTo(HashSet()) { it.id } + listOfNotNull(records.currentAuth?.id)
        val signedIn = coroutineScope {
            (directories.existing() - named).map { id -> async { id.takeIf { isSignedIn(id) } } }.awaitAll()
        }.filterNotNull()
        if (signedIn.isNotEmpty()) accountManager.transaction { signedIn.forEach(::adoptAccount) }
    }

    private suspend fun isSignedIn(id: AccountRecordId): Boolean {
        val graph = instances.open(id)
        val state = withTimeoutOrNull(SETTLING) {
            graph.client.authorizationState.first { it.isSignedIn || it.isLoginStep || it is AuthorizationStateClosed }
        }
        when {
            state.isSignedIn -> return true

            state.isLoginStep || graph.store.state.value.options.loggedOut -> instances.destroy(id)

            else -> {
                Logger.e { "Account ${id.value} isn't in the registry and TDLib couldn't open it, its files stay" }
                instances.releaseClosed(id)
            }
        }
        return false
    }

    private companion object {
        val SETTLING = 30.seconds
    }
}
