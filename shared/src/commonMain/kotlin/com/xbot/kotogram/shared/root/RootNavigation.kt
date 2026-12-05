package com.xbot.kotogram.shared.root

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import coil3.ImageLoader
import com.xbot.kotogram.core.account.AccountManager
import com.xbot.kotogram.core.account.AccountSession
import com.xbot.kotogram.core.designsystem.KotogramTheme
import com.xbot.kotogram.core.designsystem.component.LocalImageLoader
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteDestination
import com.xbot.kotogram.core.designsystem.component.Text
import com.xbot.kotogram.core.navigation.DefaultNavigator
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.core.navigation.NavigationSuiteDisplay
import com.xbot.kotogram.core.navigation.koinNavSerializersModule
import com.xbot.kotogram.core.navigation.rememberNavigationState
import com.xbot.kotogram.core.navigation.rememberSharedViewModelStoreNavEntryDecorator
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.emptypeer_description
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.settings.api.SettingsRoute
import com.xbot.kotogram.shared.extensions.toRoute
import com.xbot.kotogram.shared.screen.splash.SplashScreen
import kotlinx.coroutines.flow.mapNotNull
import org.koin.compose.currentKoinScope
import org.koin.compose.koinInject
import org.koin.compose.navigation3.koinEntryProvider
import org.koin.compose.scope.UnboundKoinScope
import org.koin.core.annotation.KoinDelicateAPI
import org.koin.core.annotation.KoinExperimentalAPI
import kotlin.reflect.KClass

@Composable
internal fun RootNavigation(modifier: Modifier = Modifier) {
    val manager = koinInject<AccountManager>()
    val shown by manager.shown.collectAsStateWithLifecycle()

    Surface(modifier.fillMaxSize()) {
        val active = shown.active
        val adding = shown.adding
        if (active != null) Account(active, covered = adding != null) else SplashScreen()

        if (adding != null) Account(adding, covered = false, onRootBack = manager::cancelAdding)
    }
}

@OptIn(KoinExperimentalAPI::class, KoinDelicateAPI::class)
@Composable
private fun Account(
    session: AccountSession,
    covered: Boolean,
    onRootBack: (() -> Unit)? = null,
) {
    key(session.id) {
        val roots = remember(session) { session.authorizationState.mapNotNull { it.toRoute() } }
        val root by roots.collectAsStateWithLifecycle(
            initialValue = session.authorizationState.value.toRoute(),
        )

        UnboundKoinScope(session.koinScope) {
            CompositionLocalProvider(LocalImageLoader provides koinInject<ImageLoader>()) {
                Surface(Modifier.fillMaxSize()) {
                    val current = root
                    if (current != null) {
                        AccountNavigation(
                            root = current,
                            covered = covered,
                            onRootBack = onRootBack,
                        )
                    } else {
                        SplashScreen()
                    }
                }
            }
        }
    }
}

@OptIn(KoinExperimentalAPI::class)
@Composable
private fun AccountNavigation(
    root: NavKey,
    covered: Boolean,
    onRootBack: (() -> Unit)?,
) {
    val state = rememberNavigationState(startRoute = root, serializersModule = koinNavSerializersModule())
    val navigator = remember(state) { DefaultNavigator(state) }
    LaunchedEffect(navigator, root) {
        navigator.setRoot(root)
    }

    if (onRootBack != null) {
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            isBackEnabled = navigator.backStack.size <= 1,
            onBackCompleted = onRootBack,
        )
    }

    val scope = currentKoinScope()
    val destinations = remember(scope) {
        scope.getAll<NavigationSuiteDestination>().sortedBy { TopLevelOrder.indexOf(it.key::class) }
    }
    NavigationSuiteDisplay(
        state = state,
        navigator = navigator,
        destinations = destinations,
        entryProvider = koinEntryProvider(),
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

private val TopLevelOrder: List<KClass<*>> = [ChatListRoute::class, SettingsRoute::class, ChatSearchRoute::class]

private val PlaceholderShape = RoundedCornerShape(16.dp)
