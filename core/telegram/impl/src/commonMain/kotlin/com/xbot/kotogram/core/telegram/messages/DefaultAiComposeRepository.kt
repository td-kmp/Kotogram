package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.di.AccountScope
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.extensions.stateView
import com.xbot.kotogram.core.telegram.extensions.view
import com.xbot.kotogram.core.telegram.store.AccountStore
import com.xbot.kotogram.core.telegram.store.MessageSummaryKey
import com.xbot.kotogram.core.telegram.store.withMessageSummary
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ForScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.xbot.tdlib.api.AddTextCompositionStyle
import io.xbot.tdlib.api.ComposeRichMessageWithAi
import io.xbot.tdlib.api.ComposeTextWithAi
import io.xbot.tdlib.api.CreateRichMessageWithAi
import io.xbot.tdlib.api.CreateTextCompositionStyle
import io.xbot.tdlib.api.DeleteTextCompositionStyle
import io.xbot.tdlib.api.EditTextCompositionStyle
import io.xbot.tdlib.api.FixRecognizedRichMessageWithAi
import io.xbot.tdlib.api.FixRecognizedTextWithAi
import io.xbot.tdlib.api.FixRichMessageWithAi
import io.xbot.tdlib.api.FixTextWithAi
import io.xbot.tdlib.api.FixedText
import io.xbot.tdlib.api.FormattedText
import io.xbot.tdlib.api.GetTextCompositionStyleExample
import io.xbot.tdlib.api.InputRichMessage
import io.xbot.tdlib.api.RemoveTextCompositionStyle
import io.xbot.tdlib.api.RichMessage
import io.xbot.tdlib.api.SearchTextCompositionStyle
import io.xbot.tdlib.api.SummarizeMessage
import io.xbot.tdlib.api.TextCompositionStyle
import io.xbot.tdlib.api.TextCompositionStyleExample
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's Summarize.swift and AiComposeChatStyle.swift, over TDLib's text composition.
@Suppress("TooManyFunctions")
@Inject
@SingleIn(AccountScope::class)
@ContributesBinding(AccountScope::class)
internal class DefaultAiComposeRepository(
    private val store: AccountStore,
    @ForScope(AccountScope::class) private val scope: CoroutineScope,
    private val client: TdClient,
) : AiComposeRepository {
    override val textCompositionStyles: StateFlow<List<TextCompositionStyle>> =
        store.stateView(scope) { it.aiCompose.textCompositionStyles }

    override fun messageSummary(
        chatId: Long,
        messageId: Long,
        translateToLanguageCode: String,
        tone: String,
    ): Flow<FormattedText?> {
        val key = MessageSummaryKey(chatId, messageId, translateToLanguageCode, tone)
        return store.view { it.aiCompose.summaries[key] }
    }

    override suspend fun summarizeMessage(
        chatId: Long,
        messageId: Long,
        translateToLanguageCode: String,
        tone: String,
    ): Either<TelegramError, FormattedText> = client.request(
        SummarizeMessage(
            chatId = chatId,
            messageId = messageId,
            translateToLanguageCode = translateToLanguageCode,
            tone = tone,
        ),
    ).onRight { summary ->
        val key = MessageSummaryKey(chatId, messageId, translateToLanguageCode, tone)
        store.update { state -> state.copy(aiCompose = state.aiCompose.withMessageSummary(key, summary)) }
    }

    override suspend fun createTextCompositionStyle(
        title: String,
        customEmojiId: Long,
        prompt: String,
        showCreator: Boolean,
    ): Either<TelegramError, TextCompositionStyle> = client.request(
        CreateTextCompositionStyle(
            title = title,
            customEmojiId = customEmojiId,
            prompt = prompt,
            showCreator = showCreator,
        ),
    )

    override suspend fun editTextCompositionStyle(
        name: String,
        title: String,
        customEmojiId: Long,
        prompt: String,
        showCreator: Boolean,
    ): Either<TelegramError, TextCompositionStyle> = client.request(
        EditTextCompositionStyle(
            name = name,
            title = title,
            customEmojiId = customEmojiId,
            prompt = prompt,
            showCreator = showCreator,
        ),
    )

    override suspend fun deleteTextCompositionStyle(name: String): Either<TelegramError, Unit> =
        client.request(DeleteTextCompositionStyle(name = name)).map { }

    override suspend fun searchTextCompositionStyle(name: String): Either<TelegramError, TextCompositionStyle> =
        client.request(SearchTextCompositionStyle(name = name))

    override suspend fun getTextCompositionStyleExample(
        name: String,
        exampleNumber: Int,
    ): Either<TelegramError, TextCompositionStyleExample> =
        client.request(GetTextCompositionStyleExample(name = name, exampleNumber = exampleNumber))

    override suspend fun addTextCompositionStyle(name: String): Either<TelegramError, Unit> =
        client.request(AddTextCompositionStyle(name = name)).map { }

    override suspend fun removeTextCompositionStyle(name: String): Either<TelegramError, Unit> =
        client.request(RemoveTextCompositionStyle(name = name)).map { }

    override suspend fun composeTextWithAi(
        text: FormattedText,
        translateToLanguageCode: String,
        styleName: String,
        addEmojis: Boolean,
    ): Either<TelegramError, FormattedText> = client.request(
        ComposeTextWithAi(
            text = text,
            translateToLanguageCode = translateToLanguageCode,
            styleName = styleName,
            addEmojis = addEmojis,
        ),
    )

    override suspend fun composeRichMessageWithAi(
        message: InputRichMessage,
        translateToLanguageCode: String,
        styleName: String,
        customPrompt: String,
        addEmojis: Boolean,
    ): Either<TelegramError, RichMessage> = client.request(
        ComposeRichMessageWithAi(
            message = message,
            translateToLanguageCode = translateToLanguageCode,
            styleName = styleName,
            customPrompt = customPrompt,
            addEmojis = addEmojis,
        ),
    )

    override suspend fun createRichMessageWithAi(
        prompt: String,
        languageCode: String,
        addEmojis: Boolean,
    ): Either<TelegramError, RichMessage> =
        client.request(CreateRichMessageWithAi(prompt = prompt, languageCode = languageCode, addEmojis = addEmojis))

    override suspend fun fixTextWithAi(text: FormattedText): Either<TelegramError, FixedText> =
        client.request(FixTextWithAi(text = text))

    override suspend fun fixRichMessageWithAi(message: InputRichMessage): Either<TelegramError, RichMessage> =
        client.request(FixRichMessageWithAi(message = message))

    override suspend fun fixRecognizedTextWithAi(text: FormattedText): Either<TelegramError, FormattedText> =
        client.request(FixRecognizedTextWithAi(text = text))

    override suspend fun fixRecognizedRichMessageWithAi(message: InputRichMessage): Either<TelegramError, RichMessage> =
        client.request(FixRecognizedRichMessageWithAi(message = message))
}
