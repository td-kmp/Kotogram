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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.xbot.kotogram.core.navigation.koinNavSerializersModule
import com.xbot.kotogram.core.navigation.rememberNavigationState
import com.xbot.kotogram.core.navigation.rememberSharedViewModelStoreNavEntryDecorator
import com.xbot.kotogram.core.resources.Res
import com.xbot.kotogram.core.resources.emptypeer_description
import com.xbot.kotogram.core.resources.stringResource
import com.xbot.kotogram.core.telegram.account.AccountRecordId
import com.xbot.kotogram.core.telegram.account.SharedAccountContext
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.settings.api.SettingsRoute
import com.xbot.kotogram.shared.extensions.toRoute
import com.xbot.kotogram.shared.screen.splash.SplashScreen
import io.xbot.tdlib.api.AuthorizationState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import org.koin.compose.currentKoinScope
import org.koin.compose.koinInject
import org.koin.compose.navigation3.koinEntryProvider
import org.koin.compose.scope.UnboundKoinScope
import org.koin.core.annotation.KoinDelicateAPI
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.scope.Scope
import kotlin.reflect.KClass

@Composable
internal fun RootNavigation(modifier: Modifier = Modifier) {
    val context = koinInject<SharedAccountContext>()
    val active by context.active.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    Surface(modifier.fillMaxSize()) {
        val primary = active.primary
        val auth = active.currentAuth
        when {
            primary != null -> Account(
                primary.id,
                primary.koinScope,
                primary.authorizationState,
                covered = auth != null,
            )

            auth == null -> SplashScreen()
        }

        if (auth != null) {
            val onRootBack: (() -> Unit)? = if (primary != null) {
                { scope.launch { context.cancelNewAuth() } }
            } else {
                null
            }
            Account(auth.id, auth.koinScope, auth.authorizationState, covered = false, onRootBack = onRootBack)
        }
    }
}

@OptIn(KoinExperimentalAPI::class, KoinDelicateAPI::class)
@Composable
private fun Account(
    id: AccountRecordId,
    koinScope: Scope,
    authorizationState: StateFlow<AuthorizationState?>,
    covered: Boolean,
    onRootBack: (() -> Unit)? = null,
) {
    key(id) {
        val roots = remember(authorizationState) { authorizationState.mapNotNull { it.toRoute() } }
        val root by roots.collectAsStateWithLifecycle(initialValue = authorizationState.value.toRoute())

        UnboundKoinScope(koinScope) {
            val imageLoader = remember(koinScope) { koinScope.getOrNull<ImageLoader>() }
            CompositionLocalProvider(LocalImageLoader provides (imageLoader ?: LocalImageLoader.current)) {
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
