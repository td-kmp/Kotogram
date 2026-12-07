package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.AppCoroutineScope
import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.account.ManagedOperation
import com.xbot.kotogram.core.telegram.account.StorageCipher
import com.xbot.kotogram.core.telegram.messages.AccountBotStorages
import com.xbot.kotogram.core.telegram.messages.AiComposeRepository
import com.xbot.kotogram.core.telegram.messages.AppSecureStorage
import com.xbot.kotogram.core.telegram.messages.BotStorageRepository
import com.xbot.kotogram.core.telegram.messages.ChatListFill
import com.xbot.kotogram.core.telegram.messages.ChatListRepository
import com.xbot.kotogram.core.telegram.messages.ChatSearchRepository
import com.xbot.kotogram.core.telegram.messages.DefaultAiComposeRepository
import com.xbot.kotogram.core.telegram.messages.DefaultBotStorageRepository
import com.xbot.kotogram.core.telegram.messages.DefaultChatListRepository
import com.xbot.kotogram.core.telegram.messages.DefaultChatSearchRepository
import com.xbot.kotogram.core.telegram.messages.DefaultHistoryImportRepository
import com.xbot.kotogram.core.telegram.messages.DefaultInlineBotRepository
import com.xbot.kotogram.core.telegram.messages.DefaultLiveLocationRepository
import com.xbot.kotogram.core.telegram.messages.DefaultMessageHistoryRepository
import com.xbot.kotogram.core.telegram.messages.DefaultMessageSearchRepository
import com.xbot.kotogram.core.telegram.messages.DefaultMessagesRepository
import com.xbot.kotogram.core.telegram.messages.DefaultPinnedMessageRepository
import com.xbot.kotogram.core.telegram.messages.DefaultPollRepository
import com.xbot.kotogram.core.telegram.messages.DefaultReactionRepository
import com.xbot.kotogram.core.telegram.messages.DefaultScheduledMessageRepository
import com.xbot.kotogram.core.telegram.messages.DefaultSponsoredMessageRepository
import com.xbot.kotogram.core.telegram.messages.DefaultStoryInteractionRepository
import com.xbot.kotogram.core.telegram.messages.DefaultStoryListRepository
import com.xbot.kotogram.core.telegram.messages.DefaultStoryRepository
import com.xbot.kotogram.core.telegram.messages.DefaultTranscriptionRepository
import com.xbot.kotogram.core.telegram.messages.DefaultTranslationRepository
import com.xbot.kotogram.core.telegram.messages.DefaultWebAppRepository
import com.xbot.kotogram.core.telegram.messages.DefaultWebPageRepository
import com.xbot.kotogram.core.telegram.messages.HistoryImportRepository
import com.xbot.kotogram.core.telegram.messages.InlineBotRepository
import com.xbot.kotogram.core.telegram.messages.LiveLocationRepository
import com.xbot.kotogram.core.telegram.messages.ManagedForumTopics
import com.xbot.kotogram.core.telegram.messages.MessageHistoryRepository
import com.xbot.kotogram.core.telegram.messages.MessageSearchRepository
import com.xbot.kotogram.core.telegram.messages.MessagesRepository
import com.xbot.kotogram.core.telegram.messages.OpenedChats
import com.xbot.kotogram.core.telegram.messages.PendingMessages
import com.xbot.kotogram.core.telegram.messages.PinnedMessageRepository
import com.xbot.kotogram.core.telegram.messages.PollRepository
import com.xbot.kotogram.core.telegram.messages.ReactionRepository
import com.xbot.kotogram.core.telegram.messages.ScheduledMessageRepository
import com.xbot.kotogram.core.telegram.messages.SponsoredMessageRepository
import com.xbot.kotogram.core.telegram.messages.StoryInteractionRepository
import com.xbot.kotogram.core.telegram.messages.StoryListRepository
import com.xbot.kotogram.core.telegram.messages.StoryRepository
import com.xbot.kotogram.core.telegram.messages.TranscriptionRepository
import com.xbot.kotogram.core.telegram.messages.TranslationRepository
import com.xbot.kotogram.core.telegram.messages.WebAppRepository
import com.xbot.kotogram.core.telegram.messages.WebPageRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val messagesModule = module {
    single<StorageCipher> { platformStorageCipher() }
    single { AppSecureStorage(get(), platformSecureStorageLocation(), get(AppCoroutineScope)) }

    scope(AccountScope) {
        scopedOf(::DefaultChatListRepository) { bind<ChatListRepository>() }
        scopedOf(::DefaultChatSearchRepository) { bind<ChatSearchRepository>() }
        scopedOf(::ChatListFill) { bind<ManagedOperation>() }
        scopedOf(::ManagedForumTopics) { bind<ManagedOperation>() }
        scopedOf(::OpenedChats)
        scopedOf(::DefaultMessageHistoryRepository) { bind<MessageHistoryRepository>() }
        scopedOf(::PendingMessages)
        scopedOf(::DefaultMessagesRepository) { bind<MessagesRepository>() }
        scopedOf(::DefaultLiveLocationRepository) { bind<LiveLocationRepository>() }
        scopedOf(::DefaultPollRepository) { bind<PollRepository>() }
        scopedOf(::DefaultReactionRepository) { bind<ReactionRepository>() }
        scopedOf(::DefaultPinnedMessageRepository) { bind<PinnedMessageRepository>() }
        scopedOf(::DefaultTranslationRepository) { bind<TranslationRepository>() }
        scopedOf(::DefaultTranscriptionRepository) { bind<TranscriptionRepository>() }
        scopedOf(::DefaultScheduledMessageRepository) { bind<ScheduledMessageRepository>() }
        scopedOf(::DefaultMessageSearchRepository) { bind<MessageSearchRepository>() }
        scopedOf(::DefaultInlineBotRepository) { bind<InlineBotRepository>() }
        scopedOf(::DefaultSponsoredMessageRepository) { bind<SponsoredMessageRepository>() }
        scopedOf(::DefaultWebPageRepository) { bind<WebPageRepository>() }
        scopedOf(::DefaultStoryRepository) {
            bind<StoryRepository>()
            bind<ManagedOperation>()
        }
        scopedOf(::DefaultStoryListRepository) { bind<StoryListRepository>() }
        scopedOf(::DefaultStoryInteractionRepository) { bind<StoryInteractionRepository>() }
        scopedOf(::AccountBotStorages)
        scopedOf(::DefaultBotStorageRepository) { bind<BotStorageRepository>() }
        scopedOf(::DefaultWebAppRepository) {
            bind<WebAppRepository>()
            bind<ManagedOperation>()
        }
        scopedOf(::DefaultAiComposeRepository) { bind<AiComposeRepository>() }
        scopedOf(::DefaultHistoryImportRepository) { bind<HistoryImportRepository>() }
    }
}
