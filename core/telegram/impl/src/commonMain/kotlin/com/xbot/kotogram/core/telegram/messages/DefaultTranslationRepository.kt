package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountClient
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.InputRichMessage
import io.xbot.tdlib.api.RichMessage
import io.xbot.tdlib.api.TranslateMessageRichMessage
import io.xbot.tdlib.api.TranslateMessageText
import io.xbot.tdlib.api.TranslateRichMessage
import io.xbot.tdlib.api.TranslateText

// Adapted from TelegramCore's translate in TelegramEngine.Messages.
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultTranslationRepository(
    private val client: AccountClient,
) : TranslationRepository {
    override suspend fun translateText(
        text: FormattedText,
        toLanguageCode: String,
        tone: String,
    ): Either<TelegramError, FormattedText> =
        client.request(TranslateText(text = text, toLanguageCode = toLanguageCode, tone = tone))

    override suspend fun translateMessageText(
        chatId: Long,
        messageId: Long,
        toLanguageCode: String,
        tone: String,
    ): Either<TelegramError, FormattedText> = client.request(
        TranslateMessageText(chatId = chatId, messageId = messageId, toLanguageCode = toLanguageCode, tone = tone),
    )

    override suspend fun translateRichMessage(
        message: InputRichMessage,
        toLanguageCode: String,
        tone: String,
    ): Either<TelegramError, RichMessage> =
        client.request(TranslateRichMessage(message = message, toLanguageCode = toLanguageCode, tone = tone))

    override suspend fun translateMessageRichMessage(
        chatId: Long,
        messageId: Long,
        toLanguageCode: String,
        tone: String,
    ): Either<TelegramError, RichMessage> = client.request(
        TranslateMessageRichMessage(
            chatId = chatId,
            messageId = messageId,
            toLanguageCode = toLanguageCode,
            tone = tone,
        ),
    )
}
