package com.xbot.kotogram.shared.root

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import coil3.ImageLoader
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.LocalImageLoader
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteDestination
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.navigation.DefaultNavigator
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.core.navigation.NavigationSuiteDisplay
import com.xbot.kotogram.core.navigation.rememberNavigationState
import com.xbot.kotogram.core.navigation.rememberSharedViewModelStoreNavEntryDecorator
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.emptypeer_description
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.core.telegram.account.Account
import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.core.telegram.account.UnauthorizedAccount
import com.xbot.kotogram.core.telegram.di.AccountGraph
import com.xbot.kotogram.core.telegram.extensions.isLoginStep
import com.xbot.kotogram.feature.auth.api.AuthRoute
import com.xbot.kotogram.feature.auth.impl.navigation.authEntries
import com.xbot.kotogram.feature.auth.impl.navigation.authNavKeys
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.chats.impl.navigation.chatsEntries
import com.xbot.kotogram.feature.chats.impl.navigation.chatsNavKeys
import com.xbot.kotogram.feature.settings.api.SettingsRoute
import com.xbot.kotogram.feature.settings.impl.navigation.settingsEntries
import com.xbot.kotogram.feature.settings.impl.navigation.settingsNavKeys
import com.xbot.kotogram.shared.screen.splash.SplashScreen
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.modules.plus

@Composable
internal fun RootNavigation(
    context: SharedAccountContext,
    modifier: Modifier = Modifier,
) {
    val active by context.active.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    Surface(modifier.fillMaxSize()) {
        val primary = active.primary
        val auth = active.currentAuth
        when {
            primary != null -> AuthorizedContext(primary, covered = auth != null)
            auth == null -> SplashScreen()
        }

        if (auth != null) {
            val onRootBack: (() -> Unit)? = if (primary != null) {
                { scope.launch { context.cancelNewAuth() } }
            } else {
                null
            }
            UnauthorizedContext(auth, onRootBack)
        }
    }
}

// Adapted from Telegram for iOS's AuthorizedApplicationContext: an account is shown only once it is signed in.
@Composable
private fun AuthorizedContext(
    account: Account,
    covered: Boolean,
) {
    key(account.id) {
        ProvideAccountGraph(account.graph) { destinations ->
            AccountNavigation(destinations, root = ChatListRoute(), covered = covered, onRootBack = null)
        }
    }
}

// Adapted from Telegram for iOS's UnauthorizedApplicationContext: it holds only the sign-in, to its end.
@Composable
private fun UnauthorizedContext(
    auth: UnauthorizedAccount,
    onRootBack: (() -> Unit)?,
) {
    key(auth.id) {
        val started by produceState(auth.authorizationState.value.isLoginStep, auth) {
            auth.authorizationState.first { it.isLoginStep }
            value = true
        }
        ProvideAccountGraph(auth.graph) { destinations ->
            if (started) {
                AccountNavigation(destinations, root = AuthRoute, covered = false, onRootBack = onRootBack)
            } else {
                SplashScreen()
            }
        }
    }
}

@Composable
private fun ProvideAccountGraph(
    graph: AccountGraph,
    content: @Composable (destinations: List<NavigationSuiteDestination>) -> Unit,
) {
    CompositionLocalProvider(LocalMetroViewModelFactory provides graph.metroViewModelFactory) {
        AccountShell(content = content)
    }
}

@Composable
private fun AccountShell(
    shell: AccountShellViewModel = metroViewModel(viewModelStoreOwner = rememberViewModelStoreOwner()),
    content: @Composable (destinations: List<NavigationSuiteDestination>) -> Unit,
) {
    CompositionLocalProvider(LocalImageLoader provides shell.imageLoader) {
        Surface(Modifier.fillMaxSize()) { content(shell.destinations) }
    }
}

@Composable
private fun AccountNavigation(
    destinations: List<NavigationSuiteDestination>,
    root: NavKey,
    covered: Boolean,
    onRootBack: (() -> Unit)?,
) {
    val state = rememberNavigationState(startRoute = root, serializersModule = AccountNavKeys)
    val navigator = remember(state) { DefaultNavigator(state) }

    if (onRootBack != null) {
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            isBackEnabled = navigator.backStack.size <= 1,
            onBackCompleted = onRootBack,
        )
    }

    val entries = remember {
        entryProvider<NavKey> {
            authEntries()
            chatsEntries()
            settingsEntries()
        }
    }
    NavigationSuiteDisplay(
        state = state,
        navigator = navigator,
        destinations = destinations,
        entryProvider = entries,
        entryDecorators = {
            [rememberSaveableStateHolderNavEntryDecorator(), rememberSharedViewModelStoreNavEntryDecorator()]
        },
        placeholder = { ListDetailPlaceholder() },
        visible = !covered,
    )
}

@Composable
private fun ListDetailPlaceholder() {
    Box(Modifier.fillMaxSize().background(KotogramTheme.colors.surface), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(Res.string.emptypeer_description),
            modifier = Modifier
                .background(KotogramTheme.colors.surfaceContainerHigh, PlaceholderShape)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            color = KotogramTheme.colors.onSurface,
            style = KotogramTheme.typography.bodyMedium,
        )
    }
}

private val PlaceholderShape = RoundedCornerShape(16.dp)

private val AccountNavKeys = authNavKeys + chatsNavKeys + settingsNavKeys
