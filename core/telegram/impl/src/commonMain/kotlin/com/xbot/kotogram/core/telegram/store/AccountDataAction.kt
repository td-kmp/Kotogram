package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.EmojiStatus

internal sealed interface AccountDataAction : AccountAction {
    data class DefaultEmojiStatusesLoaded(
        val customEmojiIds: List<Long>,
    ) : AccountDataAction

    data class ThemedEmojiStatusesLoaded(
        val customEmojiIds: List<Long>,
    ) : AccountDataAction

    data class RecentEmojiStatusesLoaded(
        val emojiStatuses: List<EmojiStatus>,
    ) : AccountDataAction

    data class EmojiStatusSet(
        val emojiStatus: EmojiStatus,
    ) : AccountDataAction

    data object RecentEmojiStatusesCleared : AccountDataAction

    data class TermsOfServiceAccepted(
        val termsOfServiceId: String,
    ) : AccountDataAction
}
