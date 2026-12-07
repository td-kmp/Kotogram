package com.xbot.kotogram.core.telegram.account

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.di.TelegramDataDirectory
import com.xbot.kotogram.core.telegram.di.platformAccountRecordsStorage
import com.xbot.kotogram.core.telegram.di.telegramImplModule
import com.xbot.kotogram.core.telegram.network.NetworkTypeManager
import com.xbot.kotogram.core.telegram.network.WebProxyCarrierHost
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
import okio.Path.Companion.toPath
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.time.Duration.Companion.seconds

internal class TelegramTestRuntime(
    val koin: Koin,
    private val tdLib: FakeTdLib,
    private val root: String,
    val foreground: MutableStateFlow<Boolean>,
    val networkTypes: MutableSharedFlow<NetworkType>,
) {
    val context = koin.get<SharedAccountContext>()
    val accountManager = koin.get<AccountManager>()

    suspend fun awaitAuth(): UnauthorizedAccount {
        val auth = checkNotNull(context.active.first { it.currentAuth != null }.currentAuth)
        auth.authorizationState.first { it == AuthorizationStateWaitPhoneNumber }
        return auth
    }

    suspend fun signIn(
        userId: Long,
        isPremium: Boolean = false,
    ): Account {
        if (context.active.value.currentAuth == null) context.beginNewAuth()
        val auth = awaitAuth()
        tdLib.authorize(clientOf(auth.id), userId, isPremium)
        return context.active.first { active -> active.accounts.any { it.userId == userId } }
            .accounts.first { it.userId == userId }
    }

    fun clientOf(id: AccountRecordId): Int =
        checkNotNull(tdLib.clientOf("${directoryOf(id)}/db")) { "No TDLib client opened ${directoryOf(id)}" }

    fun directoryOf(id: AccountRecordId) = "$root/account-${id.value}"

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
    before: AccountManagerModifier.() -> Unit = {},
    test: suspend TelegramTestRuntime.() -> Unit,
) = runTest {
    withContext(Dispatchers.Default) {
        withTimeout(20.seconds) {
            val foreground = MutableStateFlow(true)
            val networkTypes = MutableSharedFlow<NetworkType>(replay = 1).apply { tryEmit(networkType) }
            val storageScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val app = koinApplication {
                modules(
                    telegramImplModule,
                    module {
                        single<TdLib> { tdLib }
                        single(TelegramDataDirectory) { root }
                        single { testArguments }
                        single { ApplicationBindings(foreground, webProxyCarrierHost, notificationToken) }
                        single { NetworkTypeManager(get(AppCoroutineScope), networkTypes) }
                        single<StorageCipher> { FakeStorageCipher() }
                        // Workaround: DataStore holds its file until its scope ends, so a restart in one process needs its own scope.
                        single {
                            AccountManager(
                                DataStoreFactory.create(
                                    storage = platformAccountRecordsStorage(),
                                    scope = storageScope,
                                ),
                            )
                        }
                        single {
                            val preferences = PreferenceDataStoreFactory.createWithPath(scope = storageScope) {
                                "$root/app.preferences_pb".toPath()
                            }
                            AppStorage(tdlibDirectory = root, preferences = preferences)
                        }
                        scope(AccountScope) {
                            scoped<TdlibOptions> { TestOptions(options) }
                        }
                    },
                )
            }
            val runtime = TelegramTestRuntime(app.koin, tdLib, root, foreground, networkTypes)
            runtime.accountManager.transaction(before)
            runtime.context.start()
            try {
                runtime.test()
            } finally {
                withContext(NonCancellable) {
                    runtime.context.closeAll()
                    app.koin.get<CoroutineScope>(AppCoroutineScope).cancel()
                    storageScope.coroutineContext.job.cancelAndJoin()
                    app.close()
                }
            }
        }
    }
}

private class TestOptions(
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
