package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.FixedText
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.InputRichMessage
import io.xbot.tdlib.api.RichMessage
import io.xbot.tdlib.api.TextCompositionStyle
import io.xbot.tdlib.api.TextCompositionStyleExample
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Suppress("TooManyFunctions")
interface AiComposeRepository {
    val textCompositionStyles: StateFlow<List<TextCompositionStyle>>

    fun messageSummary(
        chatId: Long,
        messageId: Long,
        translateToLanguageCode: String,
        tone: String,
    ): Flow<FormattedText?>

    suspend fun summarizeMessage(
        chatId: Long,
        messageId: Long,
        translateToLanguageCode: String,
        tone: String,
    ): Either<TelegramError, FormattedText>

    suspend fun createTextCompositionStyle(
        title: String,
        customEmojiId: Long,
        prompt: String,
        showCreator: Boolean,
    ): Either<TelegramError, TextCompositionStyle>

    suspend fun editTextCompositionStyle(
        name: String,
        title: String,
        customEmojiId: Long,
        prompt: String,
        showCreator: Boolean,
    ): Either<TelegramError, TextCompositionStyle>

    suspend fun deleteTextCompositionStyle(name: String): Either<TelegramError, Unit>

    suspend fun searchTextCompositionStyle(name: String): Either<TelegramError, TextCompositionStyle>

    suspend fun getTextCompositionStyleExample(
        name: String,
        exampleNumber: Int,
    ): Either<TelegramError, TextCompositionStyleExample>

    suspend fun addTextCompositionStyle(name: String): Either<TelegramError, Unit>

    suspend fun removeTextCompositionStyle(name: String): Either<TelegramError, Unit>

    suspend fun composeTextWithAi(
        text: FormattedText,
        translateToLanguageCode: String,
        styleName: String,
        addEmojis: Boolean,
    ): Either<TelegramError, FormattedText>

    suspend fun composeRichMessageWithAi(
        message: InputRichMessage,
        translateToLanguageCode: String,
        styleName: String,
        customPrompt: String,
        addEmojis: Boolean,
    ): Either<TelegramError, RichMessage>

    suspend fun createRichMessageWithAi(
        prompt: String,
        languageCode: String,
        addEmojis: Boolean,
    ): Either<TelegramError, RichMessage>

    suspend fun fixTextWithAi(text: FormattedText): Either<TelegramError, FixedText>

    suspend fun fixRichMessageWithAi(message: InputRichMessage): Either<TelegramError, RichMessage>

    suspend fun fixRecognizedTextWithAi(text: FormattedText): Either<TelegramError, FormattedText>

    suspend fun fixRecognizedRichMessageWithAi(message: InputRichMessage): Either<TelegramError, RichMessage>
}
