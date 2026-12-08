package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.OptionValueBoolean
import io.xbot.tdlib.api.OptionValueInteger
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.UpdateOption

internal fun AccountState.reduceOptions(action: Any): AccountState {
    val reduced = options.reduce(action)
    return if (reduced === options) this else copy(options = reduced)
}

private fun AccountOptions.reduce(action: Any): AccountOptions = when (action) {
    is UpdateOption -> action.let { update ->
        val value = (update.value as? OptionValueInteger)?.value ?: 0L
        when (update.name) {
            "my_id" -> copy(myUserId = value)

            "replies_bot_chat_id" -> copy(repliesBotChatId = value)

            "telegram_service_notifications_chat_id" -> copy(serviceNotificationsChatId = value)

            "verification_codes_bot_chat_id" -> copy(verificationCodesBotChatId = value)

            "is_premium" -> copy(isPremium = (update.value as? OptionValueBoolean)?.value == true)

            "animation_search_bot_username" -> copy(
                animationSearchBotUsername = (update.value as? OptionValueString)?.value.orEmpty(),
            )

            else -> this
        }
    }

    else -> this
}
