package com.xbot.kotogram.feature.chats.api

import com.xbot.kotogram.core.navigation.NavKey
import com.xbot.kotogram.core.navigation.TopLevelNavKey
import kotlinx.serialization.Serializable

@Serializable
data object ChatsRoute : TopLevelNavKey

@Serializable
data object ChatSearchRoute : TopLevelNavKey

@Serializable
data object ArchiveRoute : NavKey

@Serializable
data class ChatRoute(
    val chatId: Long,
) : NavKey
