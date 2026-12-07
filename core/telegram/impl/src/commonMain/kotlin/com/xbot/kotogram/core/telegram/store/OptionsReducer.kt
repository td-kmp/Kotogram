package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.OptionValueInteger
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateOption

internal object OptionsReducer : SliceReducer<AccountOptions>(
    AccountState::options,
    { state, options -> state.copy(options = options) },
) {
    override fun reduce(
        slice: AccountOptions,
        update: Update,
    ): AccountOptions {
        if (update !is UpdateOption) return slice
        val value = (update.value as? OptionValueInteger)?.value ?: 0L
        return when (update.name) {
            "my_id" -> slice.copy(myUserId = value)

            "replies_bot_chat_id" -> slice.copy(repliesBotChatId = value)

            "telegram_service_notifications_chat_id" -> slice.copy(serviceNotificationsChatId = value)

            "verification_codes_bot_chat_id" -> slice.copy(verificationCodesBotChatId = value)

            "animation_search_bot_username" -> slice.copy(
                animationSearchBotUsername = (update.value as? OptionValueString)?.value.orEmpty(),
            )

            else -> slice
        }
    }
}
