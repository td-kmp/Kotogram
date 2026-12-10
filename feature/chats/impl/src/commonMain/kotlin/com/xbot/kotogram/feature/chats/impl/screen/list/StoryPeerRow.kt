package com.xbot.kotogram.feature.chats.impl.screen.list

// Adapted from TelegramCore's EngineStorySubscriptions.Item: a chat with stories, the account's own one without a title.
internal class StoryPeerRow(
    val chatId: Long,
    val title: String?,
    val avatar: AvatarModel,
    val stories: StoriesModel?,
)
