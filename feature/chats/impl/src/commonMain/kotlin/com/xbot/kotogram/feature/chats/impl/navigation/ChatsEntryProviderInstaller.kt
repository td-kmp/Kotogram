package com.xbot.kotogram.feature.chats.impl.navigation

import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.runtime.EntryProviderScope
import com.xbot.kotogram.core.designsystem.component.LocalNavigationSuite
import com.xbot.kotogram.core.navigation.EntryProviderInstaller
import com.xbot.kotogram.core.navigation.ListDetailPanes
import com.xbot.kotogram.core.navigation.LocalNavigator
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.core.navigation.extensions.dropUnlessResumed
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.api.ChatRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.chats.api.extensions.navigateToChat
import com.xbot.kotogram.feature.chats.api.extensions.navigateToChatSearch
import com.xbot.kotogram.feature.chats.impl.screen.chat.ChatPlaceholder
import com.xbot.kotogram.feature.chats.impl.screen.chat.ChatScreen
import com.xbot.kotogram.feature.chats.impl.screen.chat.ChatViewModel
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatListScreen
import com.xbot.kotogram.feature.chats.impl.screen.search.ChatSearchScreen
import com.xbot.kotogram.feature.chats.impl.screen.search.ChatSearchViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Inject
@ContributesIntoSet(AppScope::class)
internal class ChatsEntryProviderInstaller : EntryProviderInstaller {
    override val navKeys: SerializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(ChatListRoute::class)
            subclass(ChatSearchRoute::class)
            subclass(ChatRoute::class)
        }
    }

    override fun EntryProviderScope<NavKey>.install() {
        entry<ChatListRoute>(clazzContentKey = { CHAT_LIST_CONTENT_KEY }, metadata = ListPane) { route ->
            val navigator = LocalNavigator.current
            val lifecycleOwner = LocalLifecycleOwner.current
            val searchInSuite = LocalNavigationSuite.current.search != null
            ChatListScreen(
                viewModel = metroViewModel(),
                list = route.list,
                onFolderSelect = { navigator.navigate(ChatListRoute(it)) },
                onSearchClick = if (searchInSuite) {
                    null
                } else {
                    lifecycleOwner.dropUnlessResumed { navigator.navigateToChatSearch() }
                },
                onChatClick = { chatId ->
                    lifecycleOwner.dropUnlessResumed { navigator.navigateToChat(chatId) }.invoke()
                },
            )
        }

        entry<ChatSearchRoute>(metadata = ListPane) {
            val navigator = LocalNavigator.current
            val lifecycleOwner = LocalLifecycleOwner.current
            ChatSearchScreen(
                viewModel = metroViewModel(),
                onClose = lifecycleOwner.dropUnlessResumed { navigator.navigateBack() },
                onChatClick = { chatId ->
                    lifecycleOwner.dropUnlessResumed { navigator.navigateToChat(chatId) }.invoke()
                },
            )
        }

        entry<ChatRoute>(metadata = ListDetailPanes.detail()) { route ->
            val navigator = LocalNavigator.current
            val lifecycleOwner = LocalLifecycleOwner.current
            ChatScreen(
                viewModel = assistedMetroViewModel<ChatViewModel, ChatViewModel.Factory> { create(route.chatId) },
                onBackClick = lifecycleOwner.dropUnlessResumed { navigator.navigateBack() },
            )
        }
    }
}

// Hack: one entry for every folder, so choosing a folder changes the list's argument instead of making a new screen.
private const val CHAT_LIST_CONTENT_KEY = "ChatList"

private val ListPane: Map<String, Any> = ListDetailPanes.list { ChatPlaceholder() }
