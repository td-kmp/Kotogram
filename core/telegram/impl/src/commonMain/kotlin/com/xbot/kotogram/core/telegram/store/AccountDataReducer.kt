package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAccentColors
import io.xbot.tdlib.api.UpdateProfileAccentColors
import io.xbot.tdlib.api.UpdateTermsOfService

internal val AccountDataReducer = reducer(AccountState::accountData, { copy(accountData = it) }) {
    on<UpdateAccentColors> { copy(accentColors = it) }

    on<UpdateProfileAccentColors> { copy(profileAccentColors = it) }

    on<UpdateTermsOfService> { copy(termsOfService = it) }

    on<AccountDataAction.DefaultEmojiStatusesLoaded> { copy(defaultEmojiStatusIds = it.customEmojiIds) }
    on<AccountDataAction.ThemedEmojiStatusesLoaded> { copy(themedEmojiStatusIds = it.customEmojiIds) }
    on<AccountDataAction.RecentEmojiStatusesLoaded> { copy(recentEmojiStatuses = it.emojiStatuses) }
    // Adapted from TelegramCore's RecentEmojiStatuses: a set status goes first, once per kind.
    on<AccountDataAction.EmojiStatusSet> { set ->
        copy(recentEmojiStatuses = [set.emojiStatus] + recentEmojiStatuses.filter { it.type != set.emojiStatus.type })
    }
    on<AccountDataAction.RecentEmojiStatusesCleared> { copy(recentEmojiStatuses = []) }
    on<AccountDataAction.TermsOfServiceAccepted> { accepted ->
        if (termsOfService?.termsOfServiceId == accepted.termsOfServiceId) copy(termsOfService = null) else this
    }
}
