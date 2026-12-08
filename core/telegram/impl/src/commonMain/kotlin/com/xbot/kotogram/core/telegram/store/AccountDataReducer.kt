package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAccentColors
import io.xbot.tdlib.api.UpdateProfileAccentColors
import io.xbot.tdlib.api.UpdateTermsOfService

internal fun AccountState.reduceAccountData(action: Any): AccountState {
    val reduced = accountData.reduce(action)
    return if (reduced === accountData) this else copy(accountData = reduced)
}

private fun AccountDataState.reduce(action: Any): AccountDataState = when (action) {
    is UpdateAccentColors -> action.let { copy(accentColors = it) }

    is UpdateProfileAccentColors -> action.let { copy(profileAccentColors = it) }

    is UpdateTermsOfService -> action.let { copy(termsOfService = it) }

    is AccountDataAction.DefaultEmojiStatusesLoaded -> action.let { copy(defaultEmojiStatusIds = it.customEmojiIds) }

    is AccountDataAction.ThemedEmojiStatusesLoaded -> action.let { copy(themedEmojiStatusIds = it.customEmojiIds) }

    is AccountDataAction.RecentEmojiStatusesLoaded -> action.let { copy(recentEmojiStatuses = it.emojiStatuses) }

    // Adapted from TelegramCore's RecentEmojiStatuses: a set status goes first, once per kind.
    is AccountDataAction.EmojiStatusSet -> action.let { set ->
        copy(recentEmojiStatuses = [set.emojiStatus] + recentEmojiStatuses.filter { it.type != set.emojiStatus.type })
    }

    is AccountDataAction.RecentEmojiStatusesCleared -> action.let { copy(recentEmojiStatuses = []) }

    is AccountDataAction.TermsOfServiceAccepted -> action.let { accepted ->
        if (termsOfService?.termsOfServiceId == accepted.termsOfServiceId) copy(termsOfService = null) else this
    }

    else -> this
}
