package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import com.xbot.kotogram.core.telegram.account.TdlibInstance
import com.xbot.kotogram.core.telegram.extensions.request
import com.xbot.kotogram.core.telegram.store.AccountStore
import io.xbot.tdlib.api.RateSpeechRecognition
import io.xbot.tdlib.api.RecognizeSpeech
import io.xbot.tdlib.client.TdClient
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Adapted from TelegramCore's transcribeAudio: TDLib's speech recognition, its text arriving in the message's content.
internal class DefaultTranscriptionRepository(
    store: AccountStore,
    instance: TdlibInstance,
    private val client: TdClient,
) : TranscriptionRepository {
    override val speechRecognitionTrial: StateFlow<SpeechRecognitionTrial?> = store.state
        .map { it.speechRecognitionTrial }
        .distinctUntilChanged { old, new -> old === new }
        .map { trial ->
            trial?.let {
                SpeechRecognitionTrial(it.maxMediaDuration, it.weeklyCount, it.leftCount, it.nextResetDate)
            }
        }
        .stateIn(instance.scope, SharingStarted.Eagerly, null)

    override suspend fun recognizeSpeech(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit> = client.request(RecognizeSpeech(chatId = chatId, messageId = messageId)).map { }

    override suspend fun rateSpeechRecognition(
        chatId: Long,
        messageId: Long,
        isGood: Boolean,
    ): Either<TelegramError, Unit> =
        client.request(RateSpeechRecognition(chatId = chatId, messageId = messageId, isGood = isGood)).map { }
}
