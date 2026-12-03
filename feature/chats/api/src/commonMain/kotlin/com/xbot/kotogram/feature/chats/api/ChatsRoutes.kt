package com.xbot.kotogram.feature.chats.api

import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.core.navigation.TopLevelNavKey
import io.xbot.tdlib.api.ChatList
import io.xbot.tdlib.api.ChatListMain
import kotlinx.serialization.Serializable

@Serializable
data class ChatListRoute(
    val list: ChatList = ChatListMain,
) : TopLevelNavKey

@Serializable
data object ChatSearchRoute : TopLevelNavKey

@Serializable
data class ChatRoute(
    val chatId: Long,
) : NavKey
