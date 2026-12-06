package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.OptionValueInteger
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateOption

internal object OptionsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        if (update !is UpdateOption) return state
        val value = (update.value as? OptionValueInteger)?.value ?: 0L
        val options = state.options
        return when (update.name) {
            "my_id" -> state.copy(options = options.copy(myUserId = value))

            "replies_bot_chat_id" -> state.copy(options = options.copy(repliesBotChatId = value))

            "telegram_service_notifications_chat_id" -> state.copy(
                options = options.copy(serviceNotificationsChatId = value),
            )

            "verification_codes_bot_chat_id" -> state.copy(options = options.copy(verificationCodesBotChatId = value))

            "animation_search_bot_username" -> state.copy(
                options = options.copy(
                    animationSearchBotUsername = (update.value as? OptionValueString)?.value.orEmpty(),
                ),
            )

            else -> state
        }
    }
}
