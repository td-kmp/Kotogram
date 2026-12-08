package com.xbot.kotogram.core.telegram.account

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.core.telegram.extensions.request
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.api.AuthorizationStateClosed
import io.xbot.tdlib.api.Destroy
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

@Inject
@SingleIn(AppScope::class)
class TdlibInstances(
    private val tdLib: TdLib,
    private val arguments: InitializationArguments,
    private val directories: AccountDirectories,
    private val encryptionKey: DeviceEncryptionKey,
    private val accountGraphs: AccountGraph.Factory,
) {
    private val mutex = Mutex()
    private val opened = mutableMapOf<AccountRecordId, AccountGraph>()

    internal suspend fun open(id: AccountRecordId): AccountGraph = mutex.withLock {
        opened[id] ?: create(id).also { opened[id] = it }
    }

    internal suspend fun destroy(id: AccountRecordId) {
        val graph = mutex.withLock { opened[id] } ?: return
        graph.client.request(Destroy)
        graph.client.authorizationState.first { it is AuthorizationStateClosed }
        releaseClosed(id)
        directories.delete(id)
    }

    internal suspend fun releaseClosed(id: AccountRecordId) {
        mutex.withLock { opened.remove(id) }?.close()
    }

    // Workaround: the desktop JVM crashes if it exits while TDLib waits in td_receive.
    internal suspend fun closeAll() {
        val graphs = mutex.withLock { opened.values.toList() }
        withTimeoutOrNull(CLOSE_ALL_TIMEOUT) {
            coroutineScope { graphs.forEach { launch { it.client.close() } } }
        }
    }

    private suspend fun create(id: AccountRecordId): AccountGraph {
        val graph = accountGraphs.create(id, TdClient.create(tdLib))
        graph.managedOperations.forEach { it.start() }
        graph.coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) { initialize(graph) }
        return graph
    }

    private suspend fun initialize(graph: AccountGraph) {
        graph.instanceOptions.startSending()
        val error = open(graph) ?: return
        Logger.e { "TDLib can't open account ${graph.id.value}, its files stay: $error" }
        graph.client.close()
    }

    // Adapted from Postbox's SqliteValueBox: a wrong key starts the database over, any other failure leaves its files.
    private suspend fun open(graph: AccountGraph): TelegramError? {
        val key = try {
            encryptionKey.getOrCreate()
        } catch (e: StorageCipherException) {
            return TelegramError.Unavailable(e.message.orEmpty())
        }
        val parameters = arguments.parameters(
            databaseDirectory = directories.database(graph.id),
            filesDirectory = directories.files(graph.id),
            encryptionKey = key,
        )
        val error = graph.client.request(parameters).leftOrNull()
        return if (error is TelegramError.Unauthorized) {
            Logger.e { "Account ${graph.id.value} was kept under another key, its data goes" }
            directories.delete(graph.id)
            graph.client.request(parameters).leftOrNull()
        } else {
            error
        }
    }

    private companion object {
        val CLOSE_ALL_TIMEOUT = 3.seconds
    }
}
