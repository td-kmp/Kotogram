package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.CloseBirthdayUser
import io.xbot.tdlib.api.ConnectionState
import io.xbot.tdlib.api.ConnectionStateConnecting
import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.NotificationSettingsScope
import io.xbot.tdlib.api.ReactionNotificationSettings
import io.xbot.tdlib.api.ScopeNotificationSettings
import io.xbot.tdlib.api.SponsoredMessages
import io.xbot.tdlib.api.UpdateSpeechRecognitionTrial
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

internal data class AccountState(
    val peers: PeersState = PeersState(),
    val chatLists: ChatListsState = ChatListsState(),
    val forumTopics: PersistentMap<Long, ForumTopicList> = persistentMapOf(),
    val chatActivities: PersistentMap<Long, PersistentList<ChatActivity>> = persistentMapOf(),
    val activeStories: PersistentMap<Long, ChatActiveStories> = persistentMapOf(),
    val scopeNotificationSettings: PersistentMap<NotificationSettingsScope, ScopeNotificationSettings> =
        persistentMapOf(),
    val reactionNotificationSettings: ReactionNotificationSettings? = null,
    val savedNotificationSoundIds: PersistentList<Long> = persistentListOf(),
    val notifications: NotificationsState = NotificationsState(),
    val stickers: StickersState = StickersState(),
    val activeLiveLocationMessages: PersistentList<Message> = persistentListOf(),
    val closeBirthdayUsers: PersistentList<CloseBirthdayUser> = persistentListOf(),
    val reactions: ReactionsState = ReactionsState(),
    val speechRecognitionTrial: UpdateSpeechRecognitionTrial? = null,
    val onlineMemberCounts: PersistentMap<Long, Int> = persistentMapOf(),
    val chatSearch: ChatSearchState = ChatSearchState(),
    val sponsoredMessages: PersistentMap<Long, SponsoredMessages> = persistentMapOf(),
    val payments: PaymentsState = PaymentsState(),
    val accountData: AccountDataState = AccountDataState(),
    val privacy: PrivacyState = PrivacyState(),
    val themes: ThemesState = ThemesState(),
    val stories: StoriesState = StoriesState(),
    val storyLists: StoryListsState = StoryListsState(),
    val webApps: WebAppsState = WebAppsState(),
    val bots: BotsState = BotsState(),
    val aiCompose: AiComposeState = AiComposeState(),
    val calls: CallsState = CallsState(),
    val groupCalls: GroupCallsState = GroupCallsState(),
    val notices: NoticesState = NoticesState(),
    val wallet: WalletState = WalletState(),
    val options: AccountOptions = AccountOptions(),
    val pendingMessages: PendingMessagesState = PendingMessagesState(),
    val connectionState: ConnectionState = ConnectionStateConnecting,
    val files: FilesState = FilesState(),
) : StoreState()
