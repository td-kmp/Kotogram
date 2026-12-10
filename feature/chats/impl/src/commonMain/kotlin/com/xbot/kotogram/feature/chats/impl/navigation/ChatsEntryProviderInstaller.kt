package com.xbot.kotogram.feature.chats.impl.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import com.xbot.kotogram.core.designsystem.component.LocalNavigationBar
import com.xbot.kotogram.core.navigation.EntryProviderInstaller
import com.xbot.kotogram.core.navigation.LocalNavigator
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.feature.chats.api.ArchiveRoute
import com.xbot.kotogram.feature.chats.api.ChatRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.chats.api.ChatsRoute
import com.xbot.kotogram.feature.chats.api.extensions.navigateToArchive
import com.xbot.kotogram.feature.chats.api.extensions.navigateToChat
import com.xbot.kotogram.feature.chats.api.extensions.navigateToChatSearch
import com.xbot.kotogram.feature.chats.impl.screen.chat.ChatPlaceholder
import com.xbot.kotogram.feature.chats.impl.screen.chat.ChatScreen
import com.xbot.kotogram.feature.chats.impl.screen.chat.ChatViewModel
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatListScreen
import com.xbot.kotogram.feature.chats.impl.screen.search.ChatSearchScreen
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Inject
@ContributesIntoSet(AppScope::class)
internal class ChatsEntryProviderInstaller : EntryProviderInstaller {
    override val navKeys: SerializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(ChatsRoute::class)
            subclass(ArchiveRoute::class)
            subclass(ChatSearchRoute::class)
            subclass(ChatRoute::class)
        }
    }

    override fun EntryProviderScope<NavKey>.install() {
        entry<ChatsRoute>(metadata = ListPane) { ChatListEntry(archive = false) }

        entry<ArchiveRoute>(metadata = ListPane) { ChatListEntry(archive = true) }

        entry<ChatSearchRoute>(metadata = ListPane) {
            val navigator = LocalNavigator.current
            ChatSearchScreen(
                viewModel = metroViewModel(),
                onClose = dropUnlessResumed { navigator.navigateBack() },
                onChatClick = navigator::navigateToChat,
            )
        }

        entry<ChatRoute>(metadata = ListDetailSceneStrategy.detailPane()) { route ->
            val navigator = LocalNavigator.current
            ChatScreen(
                viewModel = assistedMetroViewModel<ChatViewModel, ChatViewModel.Factory> { create(route.chatId) },
                onBackClick = dropUnlessResumed { navigator.navigateBack() },
            )
        }
    }
}

@Composable
private fun ChatListEntry(archive: Boolean) {
    val navigator = LocalNavigator.current
    val searchInBar = LocalNavigationBar.current.search != null
    ChatListScreen(
        viewModel = metroViewModel(),
        archive = archive,
        onSearchClick = if (searchInBar || archive) null else dropUnlessResumed { navigator.navigateToChatSearch() },
        onArchiveClick = dropUnlessResumed { navigator.navigateToArchive() },
        onChatClick = navigator::navigateToChat,
    )
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private val ListPane: Map<String, Any> = ListDetailSceneStrategy.listPane(detailPlaceholder = { ChatPlaceholder() })
