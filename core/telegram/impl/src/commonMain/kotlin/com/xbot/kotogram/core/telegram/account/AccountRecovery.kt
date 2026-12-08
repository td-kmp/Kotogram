package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStore
import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.core.telegram.extensions.adopted
import com.xbot.kotogram.core.telegram.extensions.authorizationState
import com.xbot.kotogram.core.telegram.extensions.destroy
import com.xbot.kotogram.core.telegram.extensions.isLoginStep
import com.xbot.kotogram.core.telegram.extensions.isSignedIn
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.api.AuthorizationStateClosed
import io.xbot.tdlib.client.TdClient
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
    private val registry: DataStore<AccountRecords>,
    private val tdLib: TdLib,
    private val graphs: AccountGraph.Factory,
    private val directories: AccountDirectories,
) {
    internal suspend fun recover(records: AccountRecords): List<AccountGraph> {
        val named = records.records.mapTo(HashSet()) { it.id } + listOfNotNull(records.currentAuth?.id)
        val adopted = coroutineScope {
            (directories.existing() - named).map { id -> async { adopt(id) } }.awaitAll()
        }.filterNotNull()
        if (adopted.isNotEmpty()) {
            registry.updateData { adopted.fold(it) { current, graph -> current.adopted(graph.id) } }
        }
        return adopted
    }

    private suspend fun adopt(id: AccountRecordId): AccountGraph? {
        val graph = graphs.create(id, TdClient.create(tdLib))
        val state = withTimeoutOrNull(SETTLING) {
            graph.authorizationState.first { it.isSignedIn || it.isLoginStep || it is AuthorizationStateClosed }
        }
        when {
            state.isSignedIn -> return graph

            state.isLoginStep || graph.store.state.value.options.loggedOut -> {
                graph.destroy()
                directories.delete(id)
            }

            else -> {
                Logger.e { "Account ${id.value} isn't in the registry and TDLib couldn't open it, its files stay" }
                graph.close()
            }
        }
        return null
    }

    private companion object {
        val SETTLING = 30.seconds
    }
}
