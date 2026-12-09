package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.PagedContext
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.core.telegram.di.NonWebTelegramBindings
import com.xbot.kotogram.core.telegram.extensions.authorizationState
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierHost
import dev.zacsweers.metro.createGraphFactory
import io.xbot.tdlib.TdLib
import io.xbot.tdlib.api.AuthorizationStateWaitPhoneNumber
import io.xbot.tdlib.api.DeviceToken
import io.xbot.tdlib.api.NetworkType
import io.xbot.tdlib.api.NetworkTypeWiFi
import io.xbot.tdlib.api.OptionValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.time.Duration.Companion.seconds

internal class TelegramTestRuntime(
    val graph: TestAppGraph,
    private val tdLib: FakeTdLib,
    private val root: String,
    val foreground: MutableStateFlow<Boolean>,
    val networkTypes: MutableSharedFlow<NetworkType>,
) {
    val accounts = graph.accounts
    val registration = graph.deviceTokenRegistration
    val registry = graph.registry

    suspend fun awaitAuth(): AccountGraph {
        val auth = checkNotNull(accounts.active.first { it.signIn != null }.signIn)
        auth.authorizationState.first { it == AuthorizationStateWaitPhoneNumber }
        return auth
    }

    suspend fun signIn(
        userId: Long,
        isPremium: Boolean = false,
    ): Account {
        if (accounts.active.value.signIn == null) accounts.beginNewAuth()
        val auth = awaitAuth()
        tdLib.authorize(clientOf(auth.id), userId, isPremium)
        return accounts.active.first { active -> active.accounts.any { it.userId == userId } }
            .accounts.first { it.userId == userId }
    }

    fun clientOf(id: AccountRecordId): Int =
        checkNotNull(tdLib.clientOf("${directoryOf(id)}/db")) { "No TDLib client opened ${directoryOf(id)}" }

    fun directoryOf(id: AccountRecordId) = "$root/account-${id.value}"

    fun <T, P> PagedContext<T, P>.viewed(): ViewedContext<T, P> = ViewedContext(this, graph.appScope)

    suspend fun awaitCondition(condition: () -> Boolean) {
        while (!condition()) delay(10)
    }

    suspend fun <T> watching(
        view: Flow<T>,
        test: suspend (StateFlow<T?>) -> Unit,
    ) = coroutineScope {
        val latest = MutableStateFlow<T?>(null)
        val job = launch(start = CoroutineStart.UNDISPATCHED) { view.collect { latest.value = it } }
        test(latest)
        job.cancel()
    }
}

internal fun runTelegram(
    tdLib: FakeTdLib,
    root: String,
    options: Map<String, OptionValue> = emptyMap(),
    networkType: NetworkType = NetworkTypeWiFi,
    webProxyCarrierHost: WebProxyCarrierHost? = null,
    notificationToken: Flow<DeviceToken?> = flowOf(null),
    before: AccountRecords.() -> AccountRecords = { this },
    test: suspend TelegramTestRuntime.() -> Unit,
) = runTest {
    withContext(Dispatchers.Default) {
        withTimeout(20.seconds) {
            val foreground = MutableStateFlow(true)
            val networkTypes = MutableSharedFlow<NetworkType>(replay = 1).apply { tryEmit(networkType) }
            val storageScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val registry: DataStore<AccountRecords> =
                DataStoreFactory.create(
                    storage = NonWebTelegramBindings.accountRecordsStorage(FileSystem.SYSTEM, root),
                    scope = storageScope,
                )
            registry.updateData(before)
            // Workaround: DataStore holds its file until its scope ends, so a restart in one process needs its own scope.
            val preferences = PreferenceDataStoreFactory.createWithPath(scope = storageScope) {
                "$root/app.preferences_pb".toPath()
            }
            val graph = createGraphFactory<TestAppGraph.Factory>().create(
                tdLib = tdLib,
                root = root,
                arguments = testArguments,
                bindings = ApplicationBindings(foreground, webProxyCarrierHost, notificationToken),
                networkTypes = networkTypes,
                registry = registry,
                preferences = preferences,
                cipher = FakeStorageCipher(),
                options = TestOptions(options),
            )
            val runtime = TelegramTestRuntime(graph, tdLib, root, foreground, networkTypes)
            try {
                runtime.test()
            } finally {
                withContext(NonCancellable) {
                    runtime.accounts.closeAll()
                    graph.appScope.cancel()
                    storageScope.coroutineContext.job.cancelAndJoin()
                    graph.close()
                }
            }
        }
    }
}

internal class TestOptions(
    options: Map<String, OptionValue>,
) : TdlibOptions {
    override val options = flowOf(options)
}

private val testArguments = InitializationArguments(
    apiId = 1,
    apiHash = "test",
    useTestDc = true,
    systemLanguageCode = "en",
    deviceModel = "kotogram test",
    systemVersion = "jvm",
    applicationVersion = "test",
)
