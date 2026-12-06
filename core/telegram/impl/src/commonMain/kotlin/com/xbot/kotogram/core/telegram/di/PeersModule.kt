package com.xbot.kotogram.core.telegram.di

import com.xbot.kotogram.core.telegram.account.AccountScope
import com.xbot.kotogram.core.telegram.peers.ChatFolderRepository
import com.xbot.kotogram.core.telegram.peers.DefaultChatFolderRepository
import com.xbot.kotogram.core.telegram.peers.DefaultForumRepository
import com.xbot.kotogram.core.telegram.peers.DefaultNotificationSettingsRepository
import com.xbot.kotogram.core.telegram.peers.DefaultPeerRepository
import com.xbot.kotogram.core.telegram.peers.DefaultSecretChatRepository
import com.xbot.kotogram.core.telegram.peers.ForumRepository
import com.xbot.kotogram.core.telegram.peers.NotificationSettingsRepository
import com.xbot.kotogram.core.telegram.peers.PeerRepository
import com.xbot.kotogram.core.telegram.peers.SecretChatRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.scopedOf
import org.koin.dsl.module

internal val peersModule = module {
    scope(AccountScope) {
        scopedOf(::DefaultPeerRepository) { bind<PeerRepository>() }
        scopedOf(::DefaultChatFolderRepository) { bind<ChatFolderRepository>() }
        scopedOf(::DefaultForumRepository) { bind<ForumRepository>() }
        scopedOf(::DefaultNotificationSettingsRepository) { bind<NotificationSettingsRepository>() }
        scopedOf(::DefaultSecretChatRepository) { bind<SecretChatRepository>() }
    }
}
