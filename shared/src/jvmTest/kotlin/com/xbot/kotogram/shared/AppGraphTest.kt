package com.xbot.kotogram.shared

import com.xbot.kotogram.core.telegram.ApplicationBindings
import com.xbot.kotogram.core.telegram.account.InitializationArguments
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.core.telegram.extensions.authorizationState
import com.xbot.kotogram.core.telegram.localization.LanguageState
import com.xbot.kotogram.feature.auth.api.AuthRoute
import com.xbot.kotogram.feature.chats.api.ArchiveRoute
import com.xbot.kotogram.feature.chats.api.ChatRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.chats.api.ChatsRoute
import com.xbot.kotogram.feature.settings.api.SettingsRoute
import com.xbot.kotogram.shared.extensions.entryProvider
import dev.zacsweers.metro.createGraphFactory
import io.xbot.tdlib.api.AuthorizationStateWaitPhoneNumber
import io.xbot.tdlib.api.GetOption
import io.xbot.tdlib.api.OptionValueString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class AppGraphTest {
    private val root = Files.createTempDirectory("kotogram-graph").toString()

    @Test
    fun aSignInItsViewModelsAndEveryScreenResolve() = runTest {
        withContext(Dispatchers.Default) {
            withTimeout(45.seconds) {
                val graph = createGraphFactory<TestJvmAppGraph.Factory>()
                    .create(root, testArguments, ApplicationBindings(flowOf(true)))
                try {
                    val auth = checkNotNull(graph.accounts.active.first { it.signIn != null }.signIn)
                    auth.authorizationState.first { it == AuthorizationStateWaitPhoneNumber }
                    val appState = graph.appState.state.filterIsInstance<KotogramAppState.Ready>().first()
                    assertEquals([AccountRoute.SignIn(auth)], appState.routes)
                    assertEquals(LanguageState.Bundled, graph.localization.state.first { it != LanguageState.Loading })
                    assertEquals(
                        OptionValueString("$root/langpack"),
                        graph.appClient.send(GetOption(name = "language_pack_database_path")).getOrNull(),
                    )
                    assertViewModelsResolve(auth)

                    val keys = listOf(
                        AuthRoute,
                        ChatsRoute,
                        ArchiveRoute,
                        ChatSearchRoute,
                        ChatRoute(chatId = 1),
                        SettingsRoute,
                    )
                    val entryProvider = graph.entryProvider()
                    keys.forEach { entryProvider(it).hashCode() }
                } finally {
                    graph.accounts.closeAll()
                    graph.close()
                }
            }
        }
    }

    private fun assertViewModelsResolve(graph: AccountGraph) {
        assertTrue(graph.viewModelProviders.isNotEmpty())
        graph.viewModelProviders.values.forEach { it() }
        graph.assistedFactoryProviders.values.forEach { it() }
        graph.manualAssistedFactoryProviders.values.forEach { it() }
    }
}

private val testArguments = InitializationArguments(
    apiId = 1,
    apiHash = "test",
    useTestDc = true,
    systemLanguageCode = "en",
    deviceModel = "kotogram test",
    applicationVersion = "test",
)
