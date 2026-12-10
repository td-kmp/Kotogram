package com.xbot.kotogram.shared

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.LocalImageLoader
import com.xbot.kotogram.core.designsystem.component.ProvidePlatformComponents
import com.xbot.kotogram.core.navigation.ExternalUriHandler
import com.xbot.kotogram.core.resources.ProvideLocalization
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.shared.di.AppGraph
import com.xbot.kotogram.shared.navigation.KotogramNavGraph
import com.xbot.kotogram.shared.navigation.SignInNavGraph
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel

fun openUri(uri: String) {
    ExternalUriHandler.onNewUri(uri)
}

@Composable
fun KotogramApp(graph: AppGraph) {
    val state by graph.appState.state.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalAppGraph provides graph) {
        KotogramTheme {
            ProvidePlatformComponents {
                when (val current = state) {
                    Loading -> SplashScreen()

                    is Ready -> ProvideLocalization(current.localization) {
                        RootNavGraph(
                            routes = current.routes,
                            onBack = graph.appState::cancelSignIn,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RootNavGraph(
    routes: List<AccountRoute>,
    onBack: () -> Unit,
) {
    NavDisplay(
        backStack = routes,
        modifier = Modifier.fillMaxSize(),
        onBack = onBack,
        entryDecorators = [
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ],
        transitionSpec = { FadeTransition },
        popTransitionSpec = { FadeTransition },
        predictivePopTransitionSpec = { FadeTransition },
        entryProvider = entryProvider {
            entry<AccountRoute.SignedIn>(clazzContentKey = { "signed-in-${it.account.id.value}" }) { route ->
                AccountContent(route.account.graph) { account ->
                    val chatFolders by account.chatFolders.collectAsStateWithLifecycle()
                    KotogramNavGraph(chatFolders = chatFolders)
                }
            }
            entry<AccountRoute.SignIn>(clazzContentKey = { "sign-in-${it.graph.id.value}" }) { route ->
                AccountContent(route.graph) {
                    SignInNavGraph()
                }
            }
        },
    )
}

@Composable
private fun AccountContent(
    graph: AccountGraph,
    content: @Composable (account: AccountViewModel) -> Unit,
) {
    CompositionLocalProvider(LocalMetroViewModelFactory provides graph.metroViewModelFactory) {
        AccountSurface(content = content)
    }
}

@Composable
private fun AccountSurface(
    account: AccountViewModel = metroViewModel(),
    content: @Composable (account: AccountViewModel) -> Unit,
) {
    CompositionLocalProvider(LocalImageLoader provides account.imageLoader) {
        Surface(Modifier.fillMaxSize()) { content(account) }
    }
}

internal val LocalAppGraph: ProvidableCompositionLocal<AppGraph> = staticCompositionLocalOf {
    error("No AppGraph registered")
}

private val FadeTransition: ContentTransform = fadeIn() togetherWith fadeOut()
