package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.NotificationSettingsScope
import io.xbot.tdlib.api.ScopeNotificationSettings
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

// Workaround: plain classes, as StateFlow compares with equals and the DTOs' generated one is deep with a ByteArray hole.
internal class AccountState(
    val peers: PeersState = PeersState(),
    val chatLists: ChatListsState = ChatListsState(),
    val forumTopics: PersistentMap<Long, ForumTopicList> = persistentMapOf(),
    val chatActivities: PersistentMap<Long, PersistentList<ChatActivity>> = persistentMapOf(),
    val activeStories: PersistentMap<Long, ChatActiveStories> = persistentMapOf(),
    val scopeNotificationSettings: PersistentMap<NotificationSettingsScope, ScopeNotificationSettings> =
        persistentMapOf(),
    val options: AccountOptions = AccountOptions(),
) {
    @Suppress("LongParameterList")
    fun copy(
        peers: PeersState = this.peers,
        chatLists: ChatListsState = this.chatLists,
        forumTopics: PersistentMap<Long, ForumTopicList> = this.forumTopics,
        chatActivities: PersistentMap<Long, PersistentList<ChatActivity>> = this.chatActivities,
        activeStories: PersistentMap<Long, ChatActiveStories> = this.activeStories,
        scopeNotificationSettings: PersistentMap<NotificationSettingsScope, ScopeNotificationSettings> =
            this.scopeNotificationSettings,
        options: AccountOptions = this.options,
    ) = AccountState(peers, chatLists, forumTopics, chatActivities, activeStories, scopeNotificationSettings, options)
}
