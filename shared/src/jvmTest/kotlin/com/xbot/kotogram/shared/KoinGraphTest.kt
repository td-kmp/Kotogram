package com.xbot.kotogram.shared

import androidx.lifecycle.SavedStateHandle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.entryProvider
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.AppClient
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.account.UnauthorizedAccountScope
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.core.telegram.di.TelegramDataDirectory
import com.xbot.kotogram.core.telegram.localization.LanguageState
import com.xbot.kotogram.core.telegram.localization.LocalizationRepository
import com.xbot.kotogram.feature.auth.api.AuthRoute
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.api.ChatRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.shared.di.initKoin
import io.xbot.tdlib.api.AuthorizationStateWaitPhoneNumber
import io.xbot.tdlib.api.GetOption
import io.xbot.tdlib.api.OptionValueString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.koin.compose.navigation3.EntryProviderInstaller
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class KoinGraphTest {
    private val root = Files.createTempDirectory("kotogram-graph").toString()

    @OptIn(KoinInternalApi::class, KoinExperimentalAPI::class)
    @Test
    fun everyDefinitionOfASignInAndAnAccountResolves() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(45.seconds) {
                initKoin(
                    ApplicationBindings(flowOf(true)),
                    koinConfiguration {
                        modules(
                            module {
                                single(TelegramDataDirectory) { root }
                                single { testArguments }
                            },
                        )
                    },
                )
                val koin = KoinPlatform.getKoin()
                val context = koin.get<SharedAccountContext>()
                try {
                    val auth = checkNotNull(context.active.first { it.currentAuth != null }.currentAuth)
                    auth.authorizationState.first { it == AuthorizationStateWaitPhoneNumber }
                    assertEquals(
                        LanguageState.Bundled,
                        koin.get<LocalizationRepository>().state.first { it != LanguageState.Loading },
                    )
                    assertEquals(
                        OptionValueString("$root/langpack"),
                        koin.get<AppClient>().send(GetOption(name = "language_pack_database_path")).getOrNull(),
                    )

                    val scopes = mapOf(
                        AccountScope to auth.instance.koinScope,
                        UnauthorizedAccountScope to auth.koinScope,
                    )
                    scopes.forEach { (key, value) ->
                        val definitions = koin.instanceRegistry.instances.values
                            .map { it.beanDefinition }
                            .filter { it.scopeQualifier == key }
                            .distinct()
                        assertTrue(definitions.size > 2, "only the declared instance and client in $key")
                        definitions.forEach { definition ->
                            value.get<Any>(definition.primaryType) { parametersOf(1L, SavedStateHandle()) }
                        }
                    }

                    val installers = auth.koinScope.getAll<EntryProviderInstaller>()
                    val screens = entryProvider<NavKey> {
                        @Suppress("UNCHECKED_CAST")
                        installers.forEach { (this as EntryProviderScope<Any>).it() }
                    }
                    listOf(AuthRoute, ChatListRoute(), ChatSearchRoute, ChatRoute(chatId = 1)).forEach {
                        screens(it).hashCode()
                    }

                    assertAccountGraphsResolve(koin.get(), auth.instance)
                } finally {
                    context.closeAll()
                    stopKoin()
                }
            }
        }
    }
    private fun assertAccountGraphsResolve(
        graphs: AccountGraph.Factory,
        instance: TdlibInstance,
    ) {
        val first = graphs.create(instance)
        val second = graphs.create(instance)
        assertEquals(1, first.viewModelProviders.size)
        assertEquals(1, first.manualAssistedFactoryProviders.size)
        assertEquals("ChatListViewModel", first.viewModelProviders.values.single()()::class.simpleName)
        val _ = first.manualAssistedFactoryProviders.values.single()()
        first.close()
        assertEquals("ChatListViewModel", second.viewModelProviders.values.single()()::class.simpleName)
        second.close()
    }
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
