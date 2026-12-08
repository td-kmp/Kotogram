package com.xbot.kotogram.core.telegram.account

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.core.telegram.extensions.closeAfterScreens
import com.xbot.kotogram.core.telegram.extensions.request
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.api.AuthorizationStateClosed
import io.xbot.tdlib.api.Close
import io.xbot.tdlib.api.Destroy
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.Koin
import org.koin.core.scope.Scope
import kotlin.time.Duration.Companion.seconds

internal class TdlibInstances(
    private val appScope: CoroutineScope,
    private val tdLib: TdLib,
    private val arguments: InitializationArguments,
    private val directories: AccountDirectories,
    private val encryptionKey: DeviceEncryptionKey,
    private val koin: Koin,
    private val accountGraphs: AccountGraph.Factory,
) {
    private val mutex = Mutex()
    private val opened = mutableMapOf<AccountRecordId, TdlibInstance>()
    private val signInScopes = mutableMapOf<AccountRecordId, Scope>()
    private val graphs = mutableMapOf<AccountRecordId, AccountGraph>()

    suspend fun open(
        id: AccountRecordId,
        signIn: Boolean = false,
    ): TdlibInstance = mutex.withLock {
        opened[id] ?: create(id, signIn).also { opened[id] = it }
    }

    suspend fun signInScope(id: AccountRecordId): Scope? = mutex.withLock { signInScopes[id] }

    suspend fun graph(id: AccountRecordId): AccountGraph = mutex.withLock { graphs.getValue(id) }

    suspend fun endSignIn(id: AccountRecordId) {
        mutex.withLock { signInScopes.remove(id) }?.closeAfterScreens(appScope)
    }

    suspend fun destroy(id: AccountRecordId) {
        val instance = mutex.withLock { opened[id] } ?: return
        instance.client.request(Destroy)
        instance.authorizationState.first { it is AuthorizationStateClosed }
        releaseClosed(id)
        directories.delete(id)
    }

    suspend fun releaseClosed(id: AccountRecordId) {
        val instance: TdlibInstance
        val signInScope: Scope?
        val graph: AccountGraph?
        mutex.withLock {
            instance = opened.remove(id) ?: return
            signInScope = signInScopes.remove(id)
            graph = graphs.remove(id)
        }
        instance.scope.cancel()
        graph?.close()
        instance.koinScope.closeAfterScreens(appScope)
        signInScope?.closeAfterScreens(appScope)
    }

    // Workaround: the desktop JVM crashes if it exits while TDLib waits in td_receive.
    suspend fun closeAll() {
        val instances = mutex.withLock { opened.values.toList() }
        withTimeoutOrNull(CLOSE_ALL_TIMEOUT) {
            coroutineScope { instances.forEach { launch { it.client.close() } } }
        }
    }

    private suspend fun create(
        id: AccountRecordId,
        signIn: Boolean,
    ): TdlibInstance {
        val client = TdClient.create(tdLib)
        val scope = CoroutineScope(
            appScope.coroutineContext + SupervisorJob(appScope.coroutineContext[Job]) +
                CoroutineName("account-${id.value}"),
        )
        val koinScope = koin.createScope("account-${id.value}", AccountScope)
        val signInScope = if (signIn) koin.createScope("sign-in-${id.value}", UnauthorizedAccountScope) else null
        val instance = TdlibInstance(id, client, scope, koinScope)
        val scopes = listOfNotNull(koinScope, signInScope)
        for (each in scopes) {
            each.declare(instance)
            each.declare(client)
        }
        signInScope?.let { signInScopes[id] = it }
        scopes.flatMap { it.getAll<ManagedOperation>() }.forEach { it.start(instance) }
        graphs[id] = accountGraphs.create(instance)
        scope.launch(start = CoroutineStart.UNDISPATCHED) { initialize(instance) }
        return instance
    }

    private suspend fun initialize(instance: TdlibInstance) {
        InstanceOptions(instance.koinScope.getAll()).startSending(instance)
        val error = open(instance) ?: return
        Logger.e { "TDLib can't open account ${instance.id.value}, its files stay: $error" }
        instance.client.close()
    }

    // Adapted from Postbox's SqliteValueBox: a wrong key starts the database over, any other failure leaves its files.
    private suspend fun open(instance: TdlibInstance): TelegramError? {
        val key = try {
            encryptionKey.getOrCreate()
        } catch (e: StorageCipherException) {
            return TelegramError.Unavailable(e.message.orEmpty())
        }
        val parameters = arguments.parameters(
            databaseDirectory = directories.database(instance.id),
            filesDirectory = directories.files(instance.id),
            encryptionKey = key,
        )
        val error = instance.client.request(parameters).leftOrNull()
        return if (error is TelegramError.Unauthorized) {
            Logger.e { "Account ${instance.id.value} was kept under another key, its data goes" }
            directories.delete(instance.id)
            instance.client.request(parameters).leftOrNull()
        } else {
            error
        }
    }

    private companion object {
        val CLOSE_ALL_TIMEOUT = 3.seconds
    }
}
