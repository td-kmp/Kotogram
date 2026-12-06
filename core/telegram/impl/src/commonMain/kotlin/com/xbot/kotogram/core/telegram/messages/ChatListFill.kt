package com.xbot.kotogram.core.telegram.messages

import co.touchlab.kermit.Logger
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.uncountedChatLists
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.AuthorizationStateReady
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.LoadChats
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Adapted from TelegramCore's managedChatListHoles: every list TDLib hasn't counted is loaded once, a list at a time.
internal class ChatListFill(
    private val store: AccountStore,
) : ManagedOperation {
    override fun start(instance: TdlibInstance) {
        instance.scope.launch {
            instance.authorizationState.first { it is AuthorizationStateReady }
            val loaded = mutableSetOf<ChatList>()
            store.state.map { it.uncountedChatLists() }.distinctUntilChanged().collect { lists ->
                for (list in lists - loaded) {
                    loadWhole(instance, list)
                    loaded += list
                }
            }
        }
    }

    private suspend fun loadWhole(
        instance: TdlibInstance,
        list: ChatList,
    ) {
        do {
            val more = instance.client.request(LoadChats(chatList = list, limit = PAGE)).fold(
                ifLeft = { error ->
                    if (error !is TelegramError.NotFound) Logger.e { "Chat list $list wasn't loaded: $error" }
                    false
                },
                ifRight = { true },
            )
        } while (more)
    }

    private companion object {
        const val PAGE = 100
    }
}
