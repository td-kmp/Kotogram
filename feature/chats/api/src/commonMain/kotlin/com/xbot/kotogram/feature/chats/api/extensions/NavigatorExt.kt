package com.xbot.kotogram.feature.chats.api.extensions

import com.xbot.kotogram.core.navigation.Navigator
import com.xbot.kotogram.feature.chats.api.ArchiveRoute
import com.xbot.kotogram.feature.chats.api.ChatRoute
import com.xbot.kotogram.feature.chats.api.ChatSearchRoute

fun Navigator.navigateToArchive() {
    navigate(ArchiveRoute)
}

fun Navigator.navigateToChat(chatId: Long) {
    navigate(ChatRoute(chatId))
}

fun Navigator.navigateToChatSearch() {
    navigate(ChatSearchRoute)
}
