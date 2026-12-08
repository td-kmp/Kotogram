package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.AuthorizationStateLoggingOut
import io.xbot.tdlib.api.OptionValueBoolean
import io.xbot.tdlib.api.OptionValueInteger
import io.xbot.tdlib.api.OptionValueString
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateAuthorizationState
import io.xbot.tdlib.api.UpdateOption

internal fun AccountState.reduceOptions(update: Update): AccountState {
    val reduced = options.reduce(update)
    return if (reduced === options) this else copy(options = reduced)
}

private fun AccountOptions.reduce(update: Update): AccountOptions = when (update) {
    is UpdateOption -> {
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

            "suggested_language_pack_id" -> copy(
                suggestedLanguagePackId = (update.value as? OptionValueString)?.value.orEmpty(),
            )

            "authentication_token" -> copy(authenticationToken = (update.value as? OptionValueString)?.value.orEmpty())

            else -> this
        }
    }

    // Adapted from TelegramCore's Account.loggedOut: it stays once TDLib has begun to log out, however fast it closes.
    is UpdateAuthorizationState -> {
        if (update.authorizationState is AuthorizationStateLoggingOut && !loggedOut) copy(loggedOut = true) else this
    }

    else -> this
}
