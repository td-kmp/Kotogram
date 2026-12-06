package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.CloseBirthdayUser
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

// Workaround: plain classes, as StateFlow compares with equals and the DTOs' generated one is deep with a ByteArray hole.
internal class AccountState(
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
    val peerLists: PeerListsState = PeerListsState(),
    val chatSearch: ChatSearchState = ChatSearchState(),
    val sponsoredMessages: PersistentMap<Long, SponsoredMessages> = persistentMapOf(),
    val payments: PaymentsState = PaymentsState(),
    val accountData: AccountDataState = AccountDataState(),
    val privacy: PrivacyState = PrivacyState(),
    val themes: ThemesState = ThemesState(),
    val stories: StoriesState = StoriesState(),
    val storyLists: StoryListsState = StoryListsState(),
    val storyInteractions: StoryInteractionsState = StoryInteractionsState(),
    val webApps: WebAppsState = WebAppsState(),
    val bots: BotsState = BotsState(),
    val aiCompose: AiComposeState = AiComposeState(),
    val calls: CallsState = CallsState(),
    val groupCalls: GroupCallsState = GroupCallsState(),
    val notices: NoticesState = NoticesState(),
    val wallet: WalletState = WalletState(),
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
        reactionNotificationSettings: ReactionNotificationSettings? = this.reactionNotificationSettings,
        savedNotificationSoundIds: PersistentList<Long> = this.savedNotificationSoundIds,
        notifications: NotificationsState = this.notifications,
        stickers: StickersState = this.stickers,
        activeLiveLocationMessages: PersistentList<Message> = this.activeLiveLocationMessages,
        closeBirthdayUsers: PersistentList<CloseBirthdayUser> = this.closeBirthdayUsers,
        reactions: ReactionsState = this.reactions,
        speechRecognitionTrial: UpdateSpeechRecognitionTrial? = this.speechRecognitionTrial,
        onlineMemberCounts: PersistentMap<Long, Int> = this.onlineMemberCounts,
        peerLists: PeerListsState = this.peerLists,
        chatSearch: ChatSearchState = this.chatSearch,
        sponsoredMessages: PersistentMap<Long, SponsoredMessages> = this.sponsoredMessages,
        payments: PaymentsState = this.payments,
        accountData: AccountDataState = this.accountData,
        privacy: PrivacyState = this.privacy,
        themes: ThemesState = this.themes,
        stories: StoriesState = this.stories,
        storyLists: StoryListsState = this.storyLists,
        storyInteractions: StoryInteractionsState = this.storyInteractions,
        webApps: WebAppsState = this.webApps,
        bots: BotsState = this.bots,
        aiCompose: AiComposeState = this.aiCompose,
        calls: CallsState = this.calls,
        groupCalls: GroupCallsState = this.groupCalls,
        notices: NoticesState = this.notices,
        wallet: WalletState = this.wallet,
        options: AccountOptions = this.options,
    ) = AccountState(
        peers,
        chatLists,
        forumTopics,
        chatActivities,
        activeStories,
        scopeNotificationSettings,
        reactionNotificationSettings,
        savedNotificationSoundIds,
        notifications,
        stickers,
        activeLiveLocationMessages,
        closeBirthdayUsers,
        reactions,
        speechRecognitionTrial,
        onlineMemberCounts,
        peerLists,
        chatSearch,
        sponsoredMessages,
        payments,
        accountData,
        privacy,
        themes,
        stories,
        storyLists,
        storyInteractions,
        webApps,
        bots,
        aiCompose,
        calls,
        groupCalls,
        notices,
        wallet,
        options,
    )
}
