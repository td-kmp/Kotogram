package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.peers.AddressNameRepository
import com.xbot.kotogram.core.telegram.peers.BotInfoRepository
import com.xbot.kotogram.core.telegram.peers.ChatCreationRepository
import com.xbot.kotogram.core.telegram.peers.ChatEventLogRepository
import com.xbot.kotogram.core.telegram.peers.ChatFolderRepository
import com.xbot.kotogram.core.telegram.peers.ChatMemberRepository
import com.xbot.kotogram.core.telegram.peers.ChatSettingsRepository
import com.xbot.kotogram.core.telegram.peers.DefaultAddressNameRepository
import com.xbot.kotogram.core.telegram.peers.DefaultBotInfoRepository
import com.xbot.kotogram.core.telegram.peers.DefaultChatCreationRepository
import com.xbot.kotogram.core.telegram.peers.DefaultChatEventLogRepository
import com.xbot.kotogram.core.telegram.peers.DefaultChatFolderRepository
import com.xbot.kotogram.core.telegram.peers.DefaultChatMemberRepository
import com.xbot.kotogram.core.telegram.peers.DefaultChatSettingsRepository
import com.xbot.kotogram.core.telegram.peers.DefaultForumRepository
import com.xbot.kotogram.core.telegram.peers.DefaultInviteLinkRepository
import com.xbot.kotogram.core.telegram.peers.DefaultNotificationSettingsRepository
import com.xbot.kotogram.core.telegram.peers.DefaultPeerInfoRepository
import com.xbot.kotogram.core.telegram.peers.DefaultPeerRepository
import com.xbot.kotogram.core.telegram.peers.DefaultReportRepository
import com.xbot.kotogram.core.telegram.peers.DefaultSecretChatRepository
import com.xbot.kotogram.core.telegram.peers.ForumRepository
import com.xbot.kotogram.core.telegram.peers.InviteLinkRepository
import com.xbot.kotogram.core.telegram.peers.NotificationSettingsRepository
import com.xbot.kotogram.core.telegram.peers.PeerInfoRepository
import com.xbot.kotogram.core.telegram.peers.PeerRepository
import com.xbot.kotogram.core.telegram.peers.ReportRepository
import com.xbot.kotogram.core.telegram.peers.SecretChatRepository
import com.xbot.kotogram.core.telegram.peers.StringIndexTokenizer
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val peersModule = module {
    single { StringIndexTokenizer(platformStringTransliteration(), platformWordTokenizer()) }
    scope(AccountScope) {
        scopedOf(::DefaultPeerRepository) { bind<PeerRepository>() }
        scopedOf(::DefaultChatFolderRepository) { bind<ChatFolderRepository>() }
        scopedOf(::DefaultForumRepository) { bind<ForumRepository>() }
        scopedOf(::DefaultNotificationSettingsRepository) { bind<NotificationSettingsRepository>() }
        scopedOf(::DefaultSecretChatRepository) { bind<SecretChatRepository>() }
        scopedOf(::DefaultPeerInfoRepository) { bind<PeerInfoRepository>() }
        scopedOf(::DefaultBotInfoRepository) { bind<BotInfoRepository>() }
        scopedOf(::DefaultChatSettingsRepository) { bind<ChatSettingsRepository>() }
        scopedOf(::DefaultChatMemberRepository) { bind<ChatMemberRepository>() }
        scopedOf(::DefaultInviteLinkRepository) { bind<InviteLinkRepository>() }
        scopedOf(::DefaultChatCreationRepository) { bind<ChatCreationRepository>() }
        scopedOf(::DefaultReportRepository) { bind<ReportRepository>() }
        scopedOf(::DefaultAddressNameRepository) { bind<AddressNameRepository>() }
        scopedOf(::DefaultChatEventLogRepository) { bind<ChatEventLogRepository>() }
    }
}
