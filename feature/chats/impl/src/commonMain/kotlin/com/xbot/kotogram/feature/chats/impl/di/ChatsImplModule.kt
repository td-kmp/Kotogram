package com.xbot.kotogram.feature.chats.impl.di

import androidx.lifecycle.compose.LocalLifecycleOwner
import com.xbot.kotogram.core.designsystem.component.LocalNavigationSuite
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteDestination
import com.xbot.kotogram.core.navigation.ListDetailPanes
import com.xbot.kotogram.core.navigation.LocalNavigator
import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.core.navigation.extensions.dropUnlessResumed
import com.xbot.kotogram.core.navigation.extensions.navigation
import com.xbot.kotogram.core.navigation.polymorphic
import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.feature.chats.api.ChatListRoute
import com.xbot.kotogram.feature.chats.api.ChatRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute
import com.xbot.kotogram.feature.chats.api.extensions.navigateToChat
import com.xbot.kotogram.feature.chats.api.extensions.navigateToChatSearch
import com.xbot.kotogram.feature.chats.impl.navigation.ChatSearchDestination
import com.xbot.kotogram.feature.chats.impl.navigation.ChatsDestination
import com.xbot.kotogram.feature.chats.impl.screen.chat.ChatScreen
import com.xbot.kotogram.feature.chats.impl.screen.chat.ChatViewModel
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatListScreen
import com.xbot.kotogram.feature.chats.impl.screen.list.ChatListViewModel
import com.xbot.kotogram.feature.chats.impl.screen.search.ChatSearchScreen
import com.xbot.kotogram.feature.chats.impl.screen.search.ChatSearchViewModel
import kotlinx.serialization.modules.subclass
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.parameter.parametersOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

@OptIn(KoinExperimentalAPI::class)
val chatsImplModule = module {
    polymorphic<NavKey> {
        subclass(ChatListRoute::class)
        subclass(ChatSearchRoute::class)
        subclass(ChatRoute::class)
    }

    navigation<ChatListRoute>(contentKey = { CHAT_LIST_CONTENT_KEY }, metadata = ListDetailPanes.list()) { route ->
        val navigator = LocalNavigator.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val searchInSuite = LocalNavigationSuite.current.search != null
        ChatListScreen(
            viewModel = koinViewModel(),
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

    navigation<ChatSearchRoute>(metadata = ListDetailPanes.list()) {
        val navigator = LocalNavigator.current
        val lifecycleOwner = LocalLifecycleOwner.current
        ChatSearchScreen(
            viewModel = koinViewModel(),
            onClose = lifecycleOwner.dropUnlessResumed { navigator.navigateBack() },
            onChatClick = { chatId ->
                lifecycleOwner.dropUnlessResumed { navigator.navigateToChat(chatId) }.invoke()
            },
        )
    }

    navigation<ChatRoute>(metadata = ListDetailPanes.detail()) { route ->
        val navigator = LocalNavigator.current
        val lifecycleOwner = LocalLifecycleOwner.current
        ChatScreen(
            viewModel = koinViewModel { parametersOf(route.chatId) },
            onBackClick = lifecycleOwner.dropUnlessResumed { navigator.navigateBack() },
        )
    }

    scope(AccountScope) {
        scoped { ChatsDestination(get()) } bind NavigationSuiteDestination::class
        scoped { ChatSearchDestination() } bind NavigationSuiteDestination::class
        viewModelOf(::ChatListViewModel)
        viewModelOf(::ChatSearchViewModel)
        viewModel { parameters -> ChatViewModel(parameters.get(), get()) }
    }
}

// Hack: one entry for every folder, so choosing a folder changes the list's argument instead of making a new screen.
private const val CHAT_LIST_CONTENT_KEY = "ChatList"
